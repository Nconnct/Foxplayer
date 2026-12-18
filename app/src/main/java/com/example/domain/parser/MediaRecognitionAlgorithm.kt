package com.example.domain.parser

import java.text.Normalizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * On-device Hybrid AI Title Recognition & Fuzzy Similarity Engine.
 * Combines explicit IMDb ID detection, acronym/alias resolution, token Jaccard overlap,
 * character n-gram cosine vectorization, and normalized Levenshtein edit similarity.
 */
object MediaRecognitionAlgorithm {

    private val IMDB_ID_REGEX = Regex("""\b(tt\d{7,9})\b""", RegexOption.IGNORE_CASE)
    private val CAMEL_SPLIT_REGEX = Regex("""([a-z])([A-Z])""")
    private val DIACRITICS_REGEX = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val LEADING_ARTICLES = setOf("the", "a", "an")

    fun extractImdbId(vararg inputs: String?): String? {
        for (raw in inputs) {
            if (raw.isNullOrBlank()) continue
            val match = IMDB_ID_REGEX.find(raw)
            if (match != null) {
                return match.groupValues[1].lowercase(Locale.ROOT)
            }
        }
        return null
    }

    fun normalizeForAlgorithm(raw: String, stripLeadingArticle: Boolean = true): String {
        if (raw.isBlank()) return ""
        val camelSeparated = CAMEL_SPLIT_REGEX.replace(raw, "$1 $2")
        val decomposed = Normalizer.normalize(camelSeparated, Normalizer.Form.NFD)
        val ascii = DIACRITICS_REGEX.replace(decomposed, "")
        val cleaned = ascii
            .lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace(Regex("""['’`´]"""), "")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (!stripLeadingArticle || cleaned.isEmpty()) return cleaned
        val words = cleaned.split(" ").filter { it.isNotBlank() }
        val filtered = if (words.size > 1 && words.first() in LEADING_ARTICLES) {
            words.drop(1)
        } else {
            words
        }
        return filtered.joinToString(" ")
    }

    fun buildAcronym(title: String): String {
        val norm = normalizeForAlgorithm(title, stripLeadingArticle = false)
        if (norm.isBlank()) return ""
        val words = norm.split(" ").filter { it.isNotBlank() }
        if (words.size < 2) return ""
        return words.joinToString("") { it.first().toString() }
    }

    fun computeHybridSimilarity(
        query: String,
        candidateTitle: String,
        aliases: List<String> = emptyList(),
        queryYear: Int? = null,
        candidateYear: Int? = null,
        queryMediaType: String? = null,
        candidateMediaType: String? = null
    ): Double {
        val normQuery = normalizeForAlgorithm(query)
        val normQueryWithArticle = normalizeForAlgorithm(query, stripLeadingArticle = false)
        val normCand = normalizeForAlgorithm(candidateTitle)
        if (normQuery.isBlank() || normCand.isBlank()) return 0.0

        var baseScore = when {
            normQuery == normCand -> 0.97
            aliases.any { normalizeForAlgorithm(it) == normQuery || normalizeForAlgorithm(it, false) == normQueryWithArticle } -> 0.94
            else -> {
                val candAcronym = buildAcronym(candidateTitle)
                val candShortAcronym = buildAcronym(normCand)
                if (normQueryWithArticle.length in 2..6 &&
                    (normQueryWithArticle == candAcronym || normQueryWithArticle == candShortAcronym)
                ) {
                    0.85
                } else {
                    val tokenScore = tokenOverlapScore(normQuery, normCand)
                    val trigramScore = trigramCosineSimilarity(normQuery, normCand)
                    val editScore = normalizedLevenshteinSimilarity(normQuery, normCand)
                    val skeletonScore = consonantSkeletonSimilarity(normQuery, normCand)
                    val aliasBest = aliases.maxOfOrNull { alias ->
                        val na = normalizeForAlgorithm(alias)
                        if (na.isBlank()) 0.0
                        else 0.34 * tokenOverlapScore(normQuery, na) +
                            0.22 * trigramCosineSimilarity(normQuery, na) +
                            0.24 * normalizedLevenshteinSimilarity(normQuery, na) +
                            0.20 * consonantSkeletonSimilarity(normQuery, na)
                    } ?: 0.0

                    val weighted = 0.34 * tokenScore + 0.22 * trigramScore + 0.24 * editScore + 0.20 * skeletonScore
                    val phoneticBoost = if (
                        skeletonScore >= 0.88 &&
                        tokenScore >= 0.65 &&
                        editScore >= 0.70 &&
                        normQuery.length >= 6 &&
                        normCand.length >= 6
                    ) {
                        0.84
                    } else {
                        0.0
                    }
                    val titleScore = max(weighted, phoneticBoost)
                    max(titleScore, aliasBest)
                }
            }
        }

        // Year contextual boost / penalty
        if (queryYear != null && candidateYear != null && candidateYear > 1900) {
            val diff = kotlin.math.abs(queryYear - candidateYear)
            baseScore += when {
                diff == 0 -> 0.08
                diff == 1 -> 0.03
                diff >= 4 -> -0.18
                else -> -0.05
            }
        }

        // Media type contextual boost / penalty ("show" and "anime" both represent episodic series)
        if (!queryMediaType.isNullOrBlank() && !candidateMediaType.isNullOrBlank()) {
            val qEpisodic = queryMediaType == "show" || queryMediaType == "anime"
            val cEpisodic = candidateMediaType == "show" || candidateMediaType == "anime"
            baseScore += if (qEpisodic == cEpisodic) 0.04 else -0.09
        }

        return baseScore.coerceIn(0.0, 1.0)
    }

    internal fun tokenOverlapScore(a: String, b: String): Double {
        val tokensA = a.split(" ").filter { it.isNotBlank() }
        val tokensB = b.split(" ").filter { it.isNotBlank() }
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0

        var matchedWeightA = 0.0
        for (ta in tokensA) {
            var best = 0.0
            for (tb in tokensB) {
                val sim = if (ta == tb) 1.0 else normalizedLevenshteinSimilarity(ta, tb)
                if (sim > best) best = sim
            }
            if (best >= 0.65) matchedWeightA += best
        }

        var matchedWeightB = 0.0
        for (tb in tokensB) {
            var best = 0.0
            for (ta in tokensA) {
                val sim = if (tb == ta) 1.0 else normalizedLevenshteinSimilarity(tb, ta)
                if (sim > best) best = sim
            }
            if (best >= 0.65) matchedWeightB += best
        }

        val precision = matchedWeightA / tokensA.size.toDouble()
        val recall = matchedWeightB / tokensB.size.toDouble()
        val harmonic = if (precision + recall > 0.0) (2.0 * precision * recall) / (precision + recall) else 0.0
        val containment = max(precision, recall)
        return 0.72 * harmonic + 0.28 * containment
    }

    internal fun trigramCosineSimilarity(a: String, b: String): Double {
        val gramsA = buildTrigrams(a)
        val gramsB = buildTrigrams(b)
        if (gramsA.isEmpty() || gramsB.isEmpty()) return 0.0

        var dot = 0.0
        for ((gram, countA) in gramsA) {
            val countB = gramsB[gram] ?: continue
            dot += countA * countB
        }
        if (dot == 0.0) return 0.0
        val magA = sqrt(gramsA.values.sumOf { (it * it).toDouble() })
        val magB = sqrt(gramsB.values.sumOf { (it * it).toDouble() })
        return dot / (magA * magB)
    }

    private fun buildTrigrams(text: String): Map<String, Int> {
        val padded = "  ${text.replace(" ", "")}  "
        if (padded.length < 3) return emptyMap()
        val map = HashMap<String, Int>(padded.length)
        for (i in 0..(padded.length - 3)) {
            val gram = padded.substring(i, i + 3)
            map[gram] = (map[gram] ?: 0) + 1
        }
        return map
    }

    internal fun normalizedLevenshteinSimilarity(a: String, b: String): Double {
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshteinDistance(a, b)
        return (1.0 - dist.toDouble() / maxLen.toDouble()).coerceAtLeast(0.0)
    }

    private fun levenshteinDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m

        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)

        for (i in 1..m) {
            curr[0] = i
            val ca = a[i - 1]
            for (j in 1..n) {
                val cost = if (ca == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }

    internal fun consonantSkeletonSimilarity(a: String, b: String): Double {
        val skA = buildConsonantSkeleton(a)
        val skB = buildConsonantSkeleton(b)
        if (skA.isBlank() || skB.isBlank()) return 0.0
        return normalizedLevenshteinSimilarity(skA, skB)
    }

    private fun buildConsonantSkeleton(normalized: String): String {
        val vowels = setOf('a', 'e', 'i', 'o', 'u')
        val sb = StringBuilder()
        for (word in normalized.split(" ")) {
            if (word.isBlank()) continue
            var prevChar = '\u0000'
            word.forEachIndexed { idx, ch ->
                if (idx == 0 || ch !in vowels) {
                    if (ch != prevChar) {
                        sb.append(ch)
                        prevChar = ch
                    }
                }
            }
        }
        return sb.toString()
    }
}
