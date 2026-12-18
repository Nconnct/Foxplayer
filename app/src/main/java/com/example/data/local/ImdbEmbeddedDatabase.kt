package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.domain.parser.MediaRecognitionAlgorithm
import org.json.JSONArray

private const val TAG = "ImdbEmbeddedDB"

data class ImdbCatalogEntry(
    val imdbId: String,
    val title: String,
    val year: Int?,
    val mediaType: String, // "movie" | "show" | "anime"
    val rating: Double?,
    val genres: String?,
    val country: String?,
    val certification: String?,
    val overview: String?,
    val aliases: List<String> = emptyList()
)

data class ImdbMatchResult(
    val entry: ImdbCatalogEntry,
    val confidence: Double,
    val matchSource: String // "ImdbId" | "EmbeddedImdb"
)

/**
 * Embedded offline IMDb recognition catalog backed by assets/imdb_catalog.json.
 * Provides instant offline identification, IMDb tt-ID resolution, aliases/acronyms, ratings,
 * certifications, genres, countries, and synopses without requiring network roundtrips.
 */
class ImdbEmbeddedDatabase(
    private val context: Context? = null,
    private val rawJsonOverride: String? = null
) {

    private val entries: List<ImdbCatalogEntry> by lazy { loadCatalog() }
    private val byIdMap: Map<String, ImdbCatalogEntry> by lazy {
        entries.associateBy { it.imdbId.lowercase() }
    }

    fun size(): Int = entries.size

    fun findById(imdbId: String?): ImdbCatalogEntry? {
        if (imdbId.isNullOrBlank()) return null
        return byIdMap[imdbId.trim().lowercase()]
    }

    fun findBestMatch(
        queryTitle: String,
        displayPath: String = "",
        yearHint: Int? = null,
        mediaTypeHint: String? = null
    ): ImdbMatchResult? {
        // 1. Direct IMDb ID present in filename or folder path (e.g. "Breaking.Bad.tt0903747.mkv")
        val detectedId = MediaRecognitionAlgorithm.extractImdbId(displayPath, queryTitle)
        if (detectedId != null) {
            findById(detectedId)?.let { exact ->
                return ImdbMatchResult(entry = exact, confidence = 1.0, matchSource = "ImdbId")
            }
        }

        if (queryTitle.isBlank()) return null

        var bestEntry: ImdbCatalogEntry? = null
        var bestScore = 0.0

        for (entry in entries) {
            val score = MediaRecognitionAlgorithm.computeHybridSimilarity(
                query = queryTitle,
                candidateTitle = entry.title,
                aliases = entry.aliases,
                queryYear = yearHint,
                candidateYear = entry.year,
                queryMediaType = mediaTypeHint,
                candidateMediaType = entry.mediaType
            )
            if (score > bestScore) {
                bestScore = score
                bestEntry = entry
            }
        }

        // Require high semantic confidence (>= 0.76) to avoid false positives on unrelated local titles
        return if (bestEntry != null && bestScore >= 0.76) {
            ImdbMatchResult(entry = bestEntry, confidence = bestScore, matchSource = "EmbeddedImdb")
        } else {
            null
        }
    }

    private fun loadCatalog(): List<ImdbCatalogEntry> {
        return try {
            val jsonStr = rawJsonOverride ?: context?.assets?.open("imdb_catalog.json")
                ?.bufferedReader()
                ?.use { it.readText() }
            ?: return emptyList()

            val arr = JSONArray(jsonStr)
            val list = ArrayList<ImdbCatalogEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("t").takeIf { it.isNotBlank() } ?: continue
                val aliasesArr = obj.optJSONArray("a")
                val aliases = if (aliasesArr != null) {
                    (0 until aliasesArr.length()).mapNotNull { idx ->
                        aliasesArr.optString(idx).takeIf { it.isNotBlank() }
                    }
                } else {
                    emptyList()
                }
                list.add(
                    ImdbCatalogEntry(
                        imdbId = id,
                        title = title,
                        year = obj.optInt("y", 0).takeIf { it > 1900 },
                        mediaType = obj.optString("m", "movie").ifBlank { "movie" },
                        rating = obj.optDouble("r").takeIf { !it.isNaN() && it > 0.0 },
                        genres = obj.optString("g").takeIf { it.isNotBlank() },
                        country = obj.optString("c").takeIf { it.isNotBlank() },
                        certification = obj.optString("cert").takeIf { it.isNotBlank() },
                        overview = obj.optString("d").takeIf { it.isNotBlank() },
                        aliases = aliases
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load embedded IMDb catalog", e)
            emptyList()
        }
    }
}
