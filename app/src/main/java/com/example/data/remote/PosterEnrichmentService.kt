package com.example.data.remote

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "PosterEnrichment"

data class EnrichedArtwork(
    val canonicalTitle: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val overview: String?,
    val genres: String?,
    val year: Int?,
    val rating: Double?,
    val providerId: String?
)

class PosterEnrichmentService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun lookupArtwork(
        title: String,
        mediaType: String, // "movie" | "show" | "anime"
        year: Int?,
        tmdbApiKey: String
    ): EnrichedArtwork? = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext null

        // 1. If user provided an optional TMDB key in Settings, prefer TMDB first for movies & TV
        if (tmdbApiKey.isNotBlank() && mediaType != "anime") {
            fetchFromTmdb(title, mediaType, year, tmdbApiKey)?.let { return@withContext it }
        }

        // 2. For Anime, AniList GraphQL gives accurate seasons (e.g., Solo Leveling S2) without an API key
        if (mediaType == "anime") {
            fetchFromAniList(title)?.let { return@withContext it }
        }

        // 3. For TV / Web Series, keyless TVmaze API returns official high-res posters and summaries
        if (mediaType == "show") {
            fetchFromTvMaze(title)?.let { return@withContext it }
        }

        // 4. For Movies without TMDB key, keyless iTunes Search API returns official theatrical movie posters
        if (mediaType == "movie") {
            fetchFromItunesMovies(title, year)?.let { return@withContext it }
        }

        // 5. Cross-fallback (AniList also catches animated films; TVmaze catches misclassified series)
        if (mediaType != "anime") {
            fetchFromAniList(title)?.let { return@withContext it }
        }
        null
    }

    private fun fetchFromTmdb(
        title: String,
        mediaType: String,
        year: Int?,
        apiKey: String
    ): EnrichedArtwork? {
        return try {
            val encoded = URLEncoder.encode(title, "UTF-8")
            val endpoint = if (mediaType == "movie") "search/movie" else "search/tv"
            val yearParam = when {
                year == null -> ""
                mediaType == "movie" -> "&year=$year"
                else -> "&first_air_date_year=$year"
            }
            val isBearer = apiKey.trim().length > 40
            val url = if (isBearer) {
                "https://api.themoviedb.org/3/$endpoint?query=$encoded$yearParam&include_adult=false"
            } else {
                "https://api.themoviedb.org/3/$endpoint?api_key=${apiKey.trim()}&query=$encoded$yearParam&include_adult=false"
            }
            val reqBuilder = Request.Builder().url(url).get()
            if (isBearer) {
                reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                val results = JSONObject(body).optJSONArray("results") ?: return null
                if (results.length() == 0) return null
                val first = results.getJSONObject(0)
                val posterPath = first.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
                val backdropPath = first.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }
                val resolvedTitle = first.optString("title").ifBlank { first.optString("name", title) }
                val dateStr = first.optString("release_date").ifBlank { first.optString("first_air_date") }
                val parsedYear = dateStr.take(4).toIntOrNull() ?: year
                val tmdbId = first.optInt("id")

                EnrichedArtwork(
                    canonicalTitle = resolvedTitle,
                    posterUrl = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                    backdropUrl = backdropPath?.let { "https://image.tmdb.org/t/p/w1280$it" },
                    overview = first.optString("overview").takeIf { it.isNotBlank() },
                    genres = null,
                    year = parsedYear,
                    rating = first.optDouble("vote_average").takeIf { !it.isNaN() && it > 0.0 },
                    providerId = "tmdb:$tmdbId"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "TMDB lookup failed for $title", e)
            null
        }
    }

    private fun fetchFromTvMaze(title: String): EnrichedArtwork? {
        return try {
            val encoded = URLEncoder.encode(title, "UTF-8")
            val request = Request.Builder()
                .url("https://api.tvmaze.com/singlesearch/shows?q=$encoded")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val imageObj = json.optJSONObject("image")
                val poster = imageObj?.optString("original")?.takeIf { it.isNotBlank() }
                    ?: imageObj?.optString("medium")?.takeIf { it.isNotBlank() }
                val rawSummary = json.optString("summary", "")
                    .replace(Regex("<[^>]*>"), "")
                    .trim()
                val genresArr = json.optJSONArray("genres")
                val genres = if (genresArr != null && genresArr.length() > 0) {
                    (0 until genresArr.length()).joinToString(", ") { genresArr.getString(it) }
                } else null
                val ratingObj = json.optJSONObject("rating")
                val rating = ratingObj?.optDouble("average")?.takeIf { !it.isNaN() && it > 0.0 }
                val year = json.optString("premiered").take(4).toIntOrNull()
                val id = json.optInt("id")

                EnrichedArtwork(
                    canonicalTitle = json.optString("name", title),
                    posterUrl = poster,
                    backdropUrl = poster,
                    overview = rawSummary.takeIf { it.isNotBlank() },
                    genres = genres,
                    year = year,
                    rating = rating,
                    providerId = "tvmaze:$id"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "TVmaze lookup failed for $title", e)
            null
        }
    }

    private fun fetchFromAniList(title: String): EnrichedArtwork? {
        return try {
            val query = """
                query (${'$'}search: String) {
                  Media(search: ${'$'}search, type: ANIME, sort: POPULARITY_DESC) {
                    id
                    title { english romaji }
                    coverImage { extraLarge large }
                    bannerImage
                    description(asHtml: false)
                    genres
                    seasonYear
                    averageScore
                  }
                }
            """.trimIndent()
            val payload = JSONObject().apply {
                put("query", query)
                put("variables", JSONObject().put("search", title))
            }
            val request = Request.Builder()
                .url("https://graphql.anilist.co")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val data = JSONObject(resp.body?.string().orEmpty()).optJSONObject("data") ?: return null
                val media = data.optJSONObject("Media") ?: return null
                val titleObj = media.optJSONObject("title")
                val english = titleObj?.optString("english")?.takeIf { it.isNotBlank() && it != "null" }
                val romaji = titleObj?.optString("romaji")?.takeIf { it.isNotBlank() && it != "null" }
                val coverObj = media.optJSONObject("coverImage")
                val poster = coverObj?.optString("extraLarge")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: coverObj?.optString("large")?.takeIf { it.isNotBlank() && it != "null" }
                val banner = media.optString("bannerImage").takeIf { it.isNotBlank() && it != "null" }
                val desc = media.optString("description")
                    .replace(Regex("<[^>]*>"), "")
                    .trim()
                    .takeIf { it.isNotBlank() && it != "null" }
                val genresArr = media.optJSONArray("genres")
                val genres = if (genresArr != null && genresArr.length() > 0) {
                    (0 until minOf(3, genresArr.length())).joinToString(", ") { genresArr.getString(it) }
                } else null
                val score = media.optDouble("averageScore").takeIf { !it.isNaN() && it > 0 }?.div(10.0)
                val year = media.optInt("seasonYear").takeIf { it > 1950 }
                val id = media.optInt("id")

                EnrichedArtwork(
                    canonicalTitle = english ?: romaji ?: title,
                    posterUrl = poster,
                    backdropUrl = banner ?: poster,
                    overview = desc,
                    genres = genres,
                    year = year,
                    rating = score,
                    providerId = "anilist:$id"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "AniList lookup failed for $title", e)
            null
        }
    }

    private fun fetchFromItunesMovies(title: String, year: Int?): EnrichedArtwork? {
        return try {
            val encoded = URLEncoder.encode(title, "UTF-8")
            val request = Request.Builder()
                .url("https://itunes.apple.com/search?term=$encoded&media=movie&entity=movie&limit=5")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val results = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results") ?: return null
                if (results.length() == 0) return null

                var best = results.getJSONObject(0)
                if (year != null) {
                    for (i in 0 until results.length()) {
                        val item = results.getJSONObject(i)
                        val rYear = item.optString("releaseDate").take(4).toIntOrNull()
                        if (rYear == year) {
                            best = item
                            break
                        }
                    }
                }
                val artwork = best.optString("artworkUrl100")
                    .takeIf { it.isNotBlank() }
                    ?.replace("100x100bb", "600x900bb")
                val resolvedTitle = best.optString("trackName", title)
                val desc = best.optString("longDescription").ifBlank { best.optString("shortDescription") }
                val genre = best.optString("primaryGenreName").takeIf { it.isNotBlank() }
                val rYear = best.optString("releaseDate").take(4).toIntOrNull() ?: year
                val trackId = best.optLong("trackId")

                EnrichedArtwork(
                    canonicalTitle = resolvedTitle,
                    posterUrl = artwork,
                    backdropUrl = artwork,
                    overview = desc.takeIf { it.isNotBlank() },
                    genres = genre,
                    year = rYear,
                    rating = null,
                    providerId = "itunes:$trackId"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "iTunes movie lookup failed for $title", e)
            null
        }
    }
}
