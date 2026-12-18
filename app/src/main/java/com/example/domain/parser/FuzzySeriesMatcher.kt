package com.example.domain.parser

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class FuzzyMatchResult(
    val canonicalTitle: String,
    val score: Double,
    val method: String // "Exact" | "Folder" | "Acronym" | "Fuzzy" | "Cluster"
)

data class SeriesCluster(
    val canonicalSlug: String,
    var canonicalTitle: String,
    val members: MutableList<ParsedMediaFile>,
    var matchMethod: String,
    var confidence: Double
)

object FuzzySeriesMatcher {

    const val AUTO_MERGE_THRESHOLD = 0.82
    const val VERIFY_THRESHOLD = 0.65

    // Built-in well-known canonical aliases & acronyms for instant offline matching
    private val KNOWN_ACRONYMS = mapOf(
        "bb" to "Breaking Bad",
        "bcs" to "Better Call Saul",
        "got" to "Game of Thrones",
        "hotd" to "House of the Dragon",
        "aot" to "Attack on Titan",
        "snk" to "Shingeki no Kyojin",
        "jjk" to "Jujutsu Kaisen",
        "mha" to "My Hero Academia",
        "opm" to "One Punch Man",
        "tlou" to "The Last of Us",
        "himym" to "How I Met Your Mother",
        "tbbt" to "The Big Bang Theory",
        "lotr" to "The Lord of the Rings",
        "sl" to "Solo Leveling",
        "ds" to "Demon Slayer"
    )

    /**
     * Weighted Similarity Formula from OpenHub Specification:
     * Score = 0.40 * TokenSetJaccard + 0.35 * NormalizedLevenshtein +
     *         0.15 * AcronymMatch + 0.10 * FolderContextAgreement
     */
    fun computeSimilarity(
        queryTitle: String,
        candidateTitle: String,
        folderHint: String? = null
    ): FuzzyMatchResult {
        val normQuery = MediaParser.normalizeTitleForMatching(queryTitle)
        val normCandidate = MediaParser.normalizeTitleForMatching(candidateTitle)

        if (normQuery.isBlank() || normCandidate.isBlank()) {
            return FuzzyMatchResult(candidateTitle, 0.0, "Fuzzy")
        }

        if (normQuery == normCandidate) {
            return FuzzyMatchResult(candidateTitle, 1.0, "Exact")
        }

        val queryTokens = normQuery.split(" ").filter { it.isNotBlank() }.toSet()
        val candidateTokens = normCandidate.split(" ").filter { it.isNotBlank() }.toSet()

        val matchedCount = queryTokens.count { qt ->
            candidateTokens.any { ct ->
                qt == ct ||
                    (qt.length >= 4 && ct.length >= 4 && levenshtein(qt, ct) <= 1) ||
                    (qt.length >= 2 && ct.length >= 2 && consonantSkeleton(qt) == consonantSkeleton(ct))
            }
        }.toDouble()
        val union = (queryTokens.size + candidateTokens.size - matchedCount).coerceAtLeast(1.0)
        val jaccard = (matchedCount / union).coerceIn(0.0, 1.0)

        val editDistance = levenshtein(normQuery, normCandidate)
        val maxLen = max(normQuery.length, normCandidate.length).coerceAtLeast(1)
        val normLevenshtein = (1.0 - editDistance.toDouble() / maxLen.toDouble()).coerceIn(0.0, 1.0)

        val candidateAcronym = buildAcronym(candidateTitle)
        val queryNoSpace = normQuery.replace(" ", "")
        val acronymHit = if (
            (queryNoSpace.length in 2..6 && queryNoSpace == candidateAcronym) ||
            KNOWN_ACRONYMS[queryNoSpace]?.equals(candidateTitle, ignoreCase = true) == true
        ) 1.0 else 0.0

        val normFolder = folderHint?.let { MediaParser.normalizeTitleForMatching(it) }
        val folderAgreement = if (!normFolder.isNullOrBlank() &&
            (normFolder == normCandidate || levenshtein(normFolder, normCandidate) <= 2)
        ) 1.0 else 0.0

        // Direct acronym shortcut gets bumped into auto-merge territory
        val score = if (acronymHit == 1.0) {
            max(0.86, 0.40 * jaccard + 0.35 * normLevenshtein + 0.15 * acronymHit + 0.10 * folderAgreement)
        } else {
            (0.40 * jaccard + 0.35 * normLevenshtein + 0.15 * acronymHit + 0.10 * folderAgreement)
                .coerceIn(0.0, 1.0)
        }

        val method = when {
            acronymHit == 1.0 -> "Acronym"
            folderAgreement == 1.0 && normQuery != normCandidate -> "Folder"
            else -> "Fuzzy"
        }

        return FuzzyMatchResult(
            canonicalTitle = candidateTitle,
            score = score,
            method = method
        )
    }

    /**
     * Cluster-First, Lookup-Once + Cross-Episode Consensus:
     * Groups local messy episodes (e.g., "braking bd s2 e2" + "Breaking Bad S01E01")
     * into canonical series clusters before any AI or remote poster API call.
     */
    fun clusterSeriesFiles(
        files: List<ParsedMediaFile>,
        knownSeriesTitles: List<String> = emptyList()
    ): List<SeriesCluster> {
        val clusters = mutableListOf<SeriesCluster>()
        val showFiles = files.filter { it.status == ParseStatus.PARSED && it.mediaType == ParsedMediaType.SHOW }

        for (file in showFiles) {
            // Check known acronym dictionary first
            val acronymCanonical = KNOWN_ACRONYMS[file.normalizedTitle.replace(" ", "")]
            val effectiveTitle = acronymCanonical ?: file.rawTitle
            val initialMethod = if (acronymCanonical != null) "Acronym" else file.matchMethod

            // 1. Try matching against known cached canonical series
            val bestKnown = knownSeriesTitles
                .map { computeSimilarity(effectiveTitle, it, file.folderShowHint) }
                .maxByOrNull { it.score }

            if (bestKnown != null && bestKnown.score >= AUTO_MERGE_THRESHOLD) {
                val existing = clusters.firstOrNull {
                    it.canonicalSlug == MediaParser.toSlug(bestKnown.canonicalTitle)
                }
                if (existing != null) {
                    existing.members.add(file)
                } else {
                    clusters.add(
                        SeriesCluster(
                            canonicalSlug = MediaParser.toSlug(bestKnown.canonicalTitle),
                            canonicalTitle = bestKnown.canonicalTitle,
                            members = mutableListOf(file),
                            matchMethod = bestKnown.method,
                            confidence = bestKnown.score
                        )
                    )
                }
                continue
            }

            // 2. Match against existing local clusters
            var matchedCluster: SeriesCluster? = null
            var bestScore = 0.0
            var bestMethod = initialMethod

            for (cluster in clusters) {
                val sim = computeSimilarity(effectiveTitle, cluster.canonicalTitle, file.folderShowHint)
                if (sim.score >= AUTO_MERGE_THRESHOLD && sim.score > bestScore) {
                    matchedCluster = cluster
                    bestScore = sim.score
                    bestMethod = sim.method
                }
            }

            if (matchedCluster != null) {
                matchedCluster.members.add(file)
                // Cross-Episode Consensus: prefer longer/cleaner canonical spelling (e.g. "Breaking Bad" over "braking bd")
                if (isCleanerTitle(effectiveTitle, matchedCluster.canonicalTitle)) {
                    matchedCluster.canonicalTitle = effectiveTitle
                }
                matchedCluster.confidence = max(matchedCluster.confidence, bestScore)
            } else {
                clusters.add(
                    SeriesCluster(
                        canonicalSlug = MediaParser.toSlug(effectiveTitle),
                        canonicalTitle = effectiveTitle,
                        members = mutableListOf(file),
                        matchMethod = initialMethod,
                        confidence = if (acronymCanonical != null) 0.90 else 1.0
                    )
                )
            }
        }

        // Cross-Episode Consensus pass: pull smaller typo clusters (>= 0.65 similarity) into dominant clusters
        if (clusters.size > 1) {
            val sorted = clusters.sortedByDescending { it.members.size }.toMutableList()
            val merged = mutableListOf<SeriesCluster>()
            for (candidate in sorted) {
                val host = merged.firstOrNull { dominant ->
                    val sim = computeSimilarity(candidate.canonicalTitle, dominant.canonicalTitle)
                    sim.score >= VERIFY_THRESHOLD && dominant.members.size >= candidate.members.size
                }
                if (host != null) {
                    host.members.addAll(candidate.members)
                    host.matchMethod = "Cluster"
                } else {
                    merged.add(candidate)
                }
            }
            return merged
        }

        return clusters
    }

    private fun isCleanerTitle(candidate: String, current: String): Boolean {
        val cNorm = candidate.trim()
        val curNorm = current.trim()
        if (cNorm.length > curNorm.length + 1 && !cNorm.all { it.isUpperCase() }) return true
        val cHasVowels = cNorm.count { it.lowercaseChar() in "aeiou" }
        val curHasVowels = curNorm.count { it.lowercaseChar() in "aeiou" }
        return cHasVowels > curHasVowels && cNorm.length >= curNorm.length
    }

    private fun consonantSkeleton(token: String): String {
        val stripped = token.lowercase(Locale.ROOT).filter { it !in "aeiou" }
        return stripped.ifEmpty { token.lowercase(Locale.ROOT) }
    }

    private fun buildAcronym(title: String): String {
        return title.lowercase(Locale.ROOT)
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.isNotBlank() }
            .mapNotNull { it.firstOrNull() }
            .joinToString("")
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
