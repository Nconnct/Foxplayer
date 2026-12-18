package com.example.data.remote

import android.util.Log
import com.example.domain.parser.MediaRecognitionAlgorithm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "PosterEnrichment"
private val JSON_LD_REGEX = Regex(
    """<script\s+type=["']application/ld\+json["'][^>]*>(.*?)</script>""",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
)

data class EpisodeMetadata(
    val season: Int,
    val episode: Int,
    val title: String?,
    val overview: String?,
    val stillUrl: String?
)

data class EnrichedArtwork(
    val canonicalTitle: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val overview: String?,
    val genres: String?,
    val year: Int?,
    val rating: Double?,
    val country: String? = null,
    val releaseDate: String? = null,
    val certification: String? = null,
    val providerId: String? = null,
    val episodeMap: Map<Pair<Int, Int>, EpisodeMetadata> = emptyMap()
)

class PosterEnrichmentService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/json")
                .build()
            chain.proceed(req)
        }
        .build()

    suspend fun lookupArtwork(
        title: String,
        mediaType: String, // "movie" | "show" | "anime"
        year: Int?,
        tmdbApiKey: String,
        imdbIdHint: String? = null
    ): EnrichedArtwork? = withContext(Dispatchers.IO) {
        if (title.isBlank() && imdbIdHint.isNullOrBlank()) return@withContext null

        val cleanImdbId = imdbIdHint?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.matches(Regex("^tt\\d{7,9}$")) }

        // 0. Exact IMDb ID match (from filename, embedded IMDb DB, or Gemini AI) -> ultra-reliable IMDb poster & rating + episode stills
        if (cleanImdbId != null) {
            val imdbDirect = fetchImdbById(cleanImdbId, fallbackTitle = title)
            if (imdbDirect != null) {
                if (mediaType != "movie") {
                    val tvSupplement = fetchFromTvMaze(imdbDirect.canonicalTitle.ifBlank { title })
                    if (tvSupplement != null) {
                        return@withContext imdbDirect.copy(
                            backdropUrl = tvSupplement.backdropUrl ?: imdbDirect.backdropUrl ?: imdbDirect.posterUrl,
                            country = imdbDirect.country ?: tvSupplement.country,
                            releaseDate = imdbDirect.releaseDate ?: tvSupplement.releaseDate,
                            certification = imdbDirect.certification ?: tvSupplement.certification,
                            providerId = tvSupplement.providerId ?: imdbDirect.providerId,
                            episodeMap = tvSupplement.episodeMap
                        )
                    }
                }
                if (!imdbDirect.posterUrl.isNullOrBlank()) {
                    return@withContext imdbDirect
                }
            }
        }

        // 1. Optional user-configured TMDB key gives richest posters, backdrops & episode stills
        if (tmdbApiKey.isNotBlank() && mediaType != "anime" && title.isNotBlank()) {
            fetchFromTmdb(title, mediaType, year, tmdbApiKey)?.let { return@withContext it }
        }

        // 2. Anime -> AniList GraphQL (official cover + widescreen banner + genres + score)
        if (mediaType == "anime" && title.isNotBlank()) {
            fetchFromAniList(title)?.let { ani ->
                // Supplement missing still frames from TVmaze if available
                val tvSupplement = fetchFromTvMaze(title)
                return@withContext if (tvSupplement != null) {
                    ani.copy(
                        episodeMap = tvSupplement.episodeMap,
                        releaseDate = ani.releaseDate ?: tvSupplement.releaseDate,
                        certification = ani.certification ?: tvSupplement.certification
                    )
                } else {
                    ani
                }
            }
        }

        // 3. TV / Web Series -> TVmaze + IMDb enrichment (poster + backdrop + IMDb rating/cert + full episode stills)
        if (mediaType == "show" && title.isNotBlank()) {
            val tvMaze = fetchFromTvMaze(title)
            val imdb = fetchFromImdbSuggestion(title, wantSeries = true, year = year)
            if (tvMaze != null) {
                return@withContext tvMaze.copy(
                    posterUrl = imdb?.posterUrl ?: tvMaze.posterUrl,
                    backdropUrl = tvMaze.backdropUrl ?: imdb?.backdropUrl ?: imdb?.posterUrl ?: tvMaze.posterUrl,
                    rating = imdb?.rating ?: tvMaze.rating,
                    certification = imdb?.certification ?: tvMaze.certification,
                    overview = tvMaze.overview ?: imdb?.overview,
                    genres = tvMaze.genres ?: imdb?.genres
                )
            }
            if (imdb != null) return@withContext imdb
        }

        // 4. Movies -> IMDb Public Suggestion + IMDb JSON-LD first (official theatrical posters + ratings worldwide), then iTunes, then Wikipedia
        if (mediaType == "movie" && title.isNotBlank()) {
            val imdb = fetchFromImdbSuggestion(title, wantSeries = false, year = year)
            val itunes = fetchFromItunesMovies(title, year)
            if (imdb != null && !imdb.posterUrl.isNullOrBlank()) {
                return@withContext imdb.copy(
                    overview = imdb.overview ?: itunes?.overview,
                    genres = imdb.genres ?: itunes?.genres,
                    certification = imdb.certification ?: itunes?.certification,
                    country = imdb.country ?: itunes?.country,
                    releaseDate = imdb.releaseDate ?: itunes?.releaseDate
                )
            }
            if (itunes != null) return@withContext itunes
        }

        // 5. Cross-provider fallbacks
        if (title.isNotBlank()) {
            fetchFromImdbSuggestion(title, wantSeries = mediaType != "movie", year = year)
                ?.let { return@withContext it }

            if (mediaType != "anime") {
                fetchFromAniList(title)?.let { return@withContext it }
            }

            fetchFromWikipediaSummary(title)?.let { return@withContext it }
        }

        null
    }

    suspend fun fetchSeasonEpisodes(
        providerId: String?,
        season: Int,
        tmdbApiKey: String
    ): Map<Pair<Int, Int>, EpisodeMetadata> = withContext(Dispatchers.IO) {
        if (providerId.isNullOrBlank()) return@withContext emptyMap()
        if (providerId.startsWith("tvmaze:")) {
            val id = providerId.removePrefix("tvmaze:").toIntOrNull() ?: return@withContext emptyMap()
            return@withContext fetchTvMazeEpisodesById(id)
        }
        if (providerId.startsWith("tmdb:") && tmdbApiKey.isNotBlank()) {
            val id = providerId.removePrefix("tmdb:").toIntOrNull() ?: return@withContext emptyMap()
            return@withContext fetchTmdbSeasonEpisodes(id, season, tmdbApiKey)
        }
        emptyMap()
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
            val url = buildTmdbUrl(endpoint, "query=$encoded$yearParam&include_adult=false", apiKey)
            val req = buildTmdbRequest(url, apiKey)
            client.newCall(req).execute().use { resp ->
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

                val details = fetchTmdbDetails(tmdbId, mediaType, apiKey)
                val episodeMap = if (mediaType != "movie") {
                    val seasonToFetch = details.latestSeason.coerceAtLeast(1)
                    fetchTmdbSeasonEpisodes(tmdbId, 1, apiKey) +
                        if (seasonToFetch > 1) fetchTmdbSeasonEpisodes(tmdbId, seasonToFetch, apiKey) else emptyMap()
                } else emptyMap()

                EnrichedArtwork(
                    canonicalTitle = resolvedTitle,
                    posterUrl = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                    backdropUrl = backdropPath?.let { "https://image.tmdb.org/t/p/w1280$it" },
                    overview = first.optString("overview").takeIf { it.isNotBlank() },
                    genres = details.genres,
                    year = parsedYear,
                    rating = first.optDouble("vote_average").takeIf { !it.isNaN() && it > 0.0 },
                    country = details.country,
                    releaseDate = formatIsoDate(dateStr),
                    certification = details.certification,
                    providerId = "tmdb:$tmdbId",
                    episodeMap = episodeMap
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "TMDB lookup failed for $title", e)
            null
        }
    }

    private data class TmdbExtraDetails(
        val genres: String? = null,
        val country: String? = null,
        val certification: String? = null,
        val latestSeason: Int = 1
    )

    private fun fetchTmdbDetails(tmdbId: Int, mediaType: String, apiKey: String): TmdbExtraDetails {
        return try {
            val typePath = if (mediaType == "movie") "movie" else "tv"
            val append = if (mediaType == "movie") "release_dates" else "content_ratings"
            val url = buildTmdbUrl("$typePath/$tmdbId", "append_to_response=$append", apiKey)
            client.newCall(buildTmdbRequest(url, apiKey)).execute().use { resp ->
                if (!resp.isSuccessful) return TmdbExtraDetails()
                val json = JSONObject(resp.body?.string().orEmpty())
                val genresArr = json.optJSONArray("genres")
                val genres = if (genresArr != null && genresArr.length() > 0) {
                    (0 until minOf(2, genresArr.length())).mapNotNull {
                        genresArr.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() }
                    }.joinToString(",")
                } else null
                val country = json.optJSONArray("production_countries")
                    ?.optJSONObject(0)
                    ?.optString("name")
                    ?.takeIf { it.isNotBlank() }
                    ?: json.optJSONArray("origin_country")?.optString(0)?.takeIf { it.isNotBlank() }

                val cert = if (mediaType == "movie") {
                    val rels = json.optJSONObject("release_dates")?.optJSONArray("results")
                    extractUsCertification(rels, isMovie = true)
                } else {
                    val ratings = json.optJSONObject("content_ratings")?.optJSONArray("results")
                    extractUsCertification(ratings, isMovie = false)
                }
                val numSeasons = json.optInt("number_of_seasons", 1).coerceAtLeast(1)
                TmdbExtraDetails(genres = genres, country = country, certification = cert, latestSeason = numSeasons)
            }
        } catch (_: Exception) {
            TmdbExtraDetails()
        }
    }

    private fun extractUsCertification(arr: JSONArray?, isMovie: Boolean): String? {
        if (arr == null) return null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("iso_3166_1").equals("US", ignoreCase = true)) {
                return if (isMovie) {
                    obj.optJSONArray("release_dates")?.optJSONObject(0)?.optString("certification")?.takeIf { it.isNotBlank() }
                } else {
                    obj.optString("rating").takeIf { it.isNotBlank() }
                }
            }
        }
        return null
    }

    private fun fetchTmdbSeasonEpisodes(
        tmdbId: Int,
        season: Int,
        apiKey: String
    ): Map<Pair<Int, Int>, EpisodeMetadata> {
        return try {
            val url = buildTmdbUrl("tv/$tmdbId/season/$season", "", apiKey)
            client.newCall(buildTmdbRequest(url, apiKey)).execute().use { resp ->
                if (!resp.isSuccessful) return emptyMap()
                val json = JSONObject(resp.body?.string().orEmpty())
                val eps = json.optJSONArray("episodes") ?: return emptyMap()
                val map = mutableMapOf<Pair<Int, Int>, EpisodeMetadata>()
                for (i in 0 until eps.length()) {
                    val ep = eps.optJSONObject(i) ?: continue
                    val epNum = ep.optInt("episode_number", 0)
                    if (epNum <= 0) continue
                    val still = ep.optString("still_path").takeIf { it.isNotBlank() && it != "null" }
                        ?.let { "https://image.tmdb.org/t/p/w780$it" }
                    map[season to epNum] = EpisodeMetadata(
                        season = season,
                        episode = epNum,
                        title = ep.optString("name").takeIf { it.isNotBlank() },
                        overview = ep.optString("overview").takeIf { it.isNotBlank() },
                        stillUrl = still
                    )
                }
                map
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun buildTmdbUrl(path: String, query: String, apiKey: String): String {
        val isBearer = apiKey.trim().length > 40
        val sep = if (query.isBlank()) "" else "$query&"
        return if (isBearer) {
            "https://api.themoviedb.org/3/$path?$query".trimEnd('?')
        } else {
            "https://api.themoviedb.org/3/$path?${sep}api_key=${apiKey.trim()}"
        }
    }

    private fun buildTmdbRequest(url: String, apiKey: String): Request {
        val builder = Request.Builder().url(url).get()
        if (apiKey.trim().length > 40) {
            builder.header("Authorization", "Bearer ${apiKey.trim()}")
        }
        return builder.build()
    }

    private fun fetchFromTvMaze(title: String): EnrichedArtwork? {
        return try {
            val encoded = URLEncoder.encode(title, "UTF-8")
            val request = Request.Builder()
                .url("https://api.tvmaze.com/singlesearch/shows?q=$encoded&embed[]=episodes&embed[]=images")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                parseTvMazeShowJson(json, fallbackTitle = title)
            }
        } catch (e: Exception) {
            Log.w(TAG, "TVmaze lookup failed for $title", e)
            null
        }
    }

    private fun fetchTvMazeEpisodesById(showId: Int): Map<Pair<Int, Int>, EpisodeMetadata> {
        return try {
            val request = Request.Builder()
                .url("https://api.tvmaze.com/shows/$showId/episodes")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return emptyMap()
                val arr = JSONArray(resp.body?.string().orEmpty())
                parseTvMazeEpisodesArray(arr)
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    internal fun parseTvMazeShowJson(json: JSONObject, fallbackTitle: String): EnrichedArtwork {
        val imageObj = json.optJSONObject("image")
        val poster = imageObj?.optString("original")?.takeIf { it.isNotBlank() }
            ?: imageObj?.optString("medium")?.takeIf { it.isNotBlank() }

        val embedded = json.optJSONObject("_embedded")
        val imagesArr = embedded?.optJSONArray("images")
        var backdropUrl: String? = null
        if (imagesArr != null) {
            for (i in 0 until imagesArr.length()) {
                val img = imagesArr.optJSONObject(i) ?: continue
                val imgType = img.optString("type")
                if (imgType == "background" || imgType == "banner") {
                    val orig = img.optJSONObject("resolutions")?.optJSONObject("original")?.optString("url")
                    if (!orig.isNullOrBlank()) {
                        backdropUrl = orig
                        if (imgType == "background") break
                    }
                }
            }
        }

        val rawSummary = json.optString("summary", "")
            .replace(Regex("<[^>]*>"), "")
            .trim()
        val genresArr = json.optJSONArray("genres")
        val genres = if (genresArr != null && genresArr.length() > 0) {
            (0 until minOf(2, genresArr.length())).joinToString(",") { genresArr.getString(it) }
        } else null
        val ratingObj = json.optJSONObject("rating")
        val rating = ratingObj?.optDouble("average")?.takeIf { !it.isNaN() && it > 0.0 }
        val premieredRaw = json.optString("premiered")
        val year = premieredRaw.take(4).toIntOrNull()
        val country = json.optJSONObject("network")?.optJSONObject("country")?.optString("name")
            ?.takeIf { it.isNotBlank() }
            ?: json.optJSONObject("webChannel")?.optJSONObject("country")?.optString("name")
                ?.takeIf { it.isNotBlank() }
        val id = json.optInt("id")
        val epMap = parseTvMazeEpisodesArray(embedded?.optJSONArray("episodes"))

        return EnrichedArtwork(
            canonicalTitle = json.optString("name", fallbackTitle),
            posterUrl = poster,
            backdropUrl = backdropUrl ?: poster,
            overview = rawSummary.takeIf { it.isNotBlank() },
            genres = genres,
            year = year,
            rating = rating,
            country = country,
            releaseDate = formatIsoDate(premieredRaw),
            certification = if (genres?.contains("Crime", true) == true || genres?.contains("Horror", true) == true) "TV-MA" else "TV-14",
            providerId = "tvmaze:$id",
            episodeMap = epMap
        )
    }

    private fun parseTvMazeEpisodesArray(arr: JSONArray?): Map<Pair<Int, Int>, EpisodeMetadata> {
        if (arr == null) return emptyMap()
        val map = mutableMapOf<Pair<Int, Int>, EpisodeMetadata>()
        for (i in 0 until arr.length()) {
            val ep = arr.optJSONObject(i) ?: continue
            val s = ep.optInt("season", 0)
            val n = ep.optInt("number", 0)
            if (s < 0 || n <= 0) continue
            val imgObj = ep.optJSONObject("image")
            val still = imgObj?.optString("original")?.takeIf { it.isNotBlank() }
                ?: imgObj?.optString("medium")?.takeIf { it.isNotBlank() }
            val summary = ep.optString("summary", "")
                .replace(Regex("<[^>]*>"), "")
                .trim()
                .takeIf { it.isNotBlank() }
            map[s to n] = EpisodeMetadata(
                season = s,
                episode = n,
                title = ep.optString("name").takeIf { it.isNotBlank() },
                overview = summary,
                stillUrl = still
            )
        }
        return map
    }

    private fun fetchImdbById(imdbId: String, fallbackTitle: String): EnrichedArtwork? {
        val suggestionArt = try {
            val url = "https://v3.sg.media-imdb.com/suggestion/t/$imdbId.json"
            client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) null
                else {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    parseImdbSuggestionJson(json, fallbackTitle = fallbackTitle.ifBlank { imdbId }, wantSeries = false, year = null, exactImdbId = imdbId)
                }
            }
        } catch (_: Exception) {
            null
        }

        val jsonLdArt = fetchImdbTitleJsonLd(imdbId, fallbackTitle.ifBlank { suggestionArt?.canonicalTitle ?: imdbId })

        if (suggestionArt == null && jsonLdArt == null) return null
        return EnrichedArtwork(
            canonicalTitle = jsonLdArt?.canonicalTitle?.takeIf { it.isNotBlank() }
                ?: suggestionArt?.canonicalTitle
                ?: fallbackTitle,
            posterUrl = jsonLdArt?.posterUrl ?: suggestionArt?.posterUrl,
            backdropUrl = jsonLdArt?.backdropUrl ?: suggestionArt?.backdropUrl ?: jsonLdArt?.posterUrl ?: suggestionArt?.posterUrl,
            overview = jsonLdArt?.overview ?: suggestionArt?.overview,
            genres = jsonLdArt?.genres ?: suggestionArt?.genres,
            year = jsonLdArt?.year ?: suggestionArt?.year,
            rating = jsonLdArt?.rating ?: suggestionArt?.rating,
            country = jsonLdArt?.country ?: suggestionArt?.country,
            releaseDate = jsonLdArt?.releaseDate ?: suggestionArt?.releaseDate,
            certification = jsonLdArt?.certification ?: suggestionArt?.certification,
            providerId = "imdb:$imdbId"
        )
    }

    private fun fetchFromImdbSuggestion(
        title: String,
        wantSeries: Boolean,
        year: Int?
    ): EnrichedArtwork? {
        return try {
            val clean = title.trim()
            if (clean.isEmpty()) return null
            val firstChar = clean.firstOrNull { it.isLetterOrDigit() }?.lowercaseChar() ?: 'x'
            val encoded = URLEncoder.encode(clean.lowercase(Locale.ROOT), "UTF-8").replace("+", "%20")
            val url = "https://v3.sg.media-imdb.com/suggestion/$firstChar/$encoded.json"
            val request = Request.Builder().url(url).get().build()
            val suggestion = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                parseImdbSuggestionJson(json, fallbackTitle = clean, wantSeries = wantSeries, year = year)
            } ?: return null

            val imdbId = suggestion.providerId?.removePrefix("imdb:")
            if (!imdbId.isNullOrBlank()) {
                val jsonLd = fetchImdbTitleJsonLd(imdbId, suggestion.canonicalTitle)
                if (jsonLd != null) {
                    return suggestion.copy(
                        canonicalTitle = jsonLd.canonicalTitle.ifBlank { suggestion.canonicalTitle },
                        posterUrl = suggestion.posterUrl ?: jsonLd.posterUrl,
                        backdropUrl = suggestion.backdropUrl ?: jsonLd.posterUrl,
                        overview = jsonLd.overview ?: suggestion.overview,
                        genres = jsonLd.genres ?: suggestion.genres,
                        rating = jsonLd.rating ?: suggestion.rating,
                        releaseDate = jsonLd.releaseDate ?: suggestion.releaseDate,
                        certification = jsonLd.certification ?: suggestion.certification,
                        year = jsonLd.year ?: suggestion.year
                    )
                }
            }
            suggestion
        } catch (e: Exception) {
            Log.w(TAG, "IMDb suggestion lookup failed for $title", e)
            null
        }
    }

    private fun fetchImdbTitleJsonLd(imdbId: String, fallbackTitle: String): EnrichedArtwork? {
        return try {
            val request = Request.Builder()
                .url("https://www.imdb.com/title/$imdbId/")
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val html = resp.body?.string().orEmpty()
                val match = JSON_LD_REGEX.find(html) ?: return null
                val ldJson = JSONObject(match.groupValues[1].trim())
                parseImdbJsonLdObject(ldJson, imdbId, fallbackTitle)
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseImdbJsonLdObject(
        ldJson: JSONObject,
        imdbId: String,
        fallbackTitle: String
    ): EnrichedArtwork? {
        val rawTitle = ldJson.optString("name").takeIf { it.isNotBlank() } ?: fallbackTitle
        val rawImage = ldJson.optString("image").takeIf { it.isNotBlank() }
        val hiResPoster = rawImage?.let { upgradeImdbImageResolution(it) }

        val aggRating = ldJson.optJSONObject("aggregateRating")
        val rating = aggRating?.optDouble("ratingValue")?.takeIf { !it.isNaN() && it > 0.0 }
        val contentRating = ldJson.optString("contentRating").takeIf { it.isNotBlank() }
        val datePub = ldJson.optString("datePublished").takeIf { it.isNotBlank() }
        val year = datePub?.take(4)?.toIntOrNull()
        val description = ldJson.optString("description").takeIf { it.isNotBlank() }

        val genreRaw = ldJson.opt("genre")
        val genres = when (genreRaw) {
            is JSONArray -> (0 until minOf(3, genreRaw.length()))
                .mapNotNull { genreRaw.optString(it).takeIf { g -> g.isNotBlank() } }
                .joinToString(",")
                .takeIf { it.isNotBlank() }
            is String -> genreRaw.takeIf { it.isNotBlank() }
            else -> null
        }

        return EnrichedArtwork(
            canonicalTitle = rawTitle,
            posterUrl = hiResPoster,
            backdropUrl = hiResPoster,
            overview = description,
            genres = genres,
            year = year,
            rating = rating,
            releaseDate = formatIsoDate(datePub),
            certification = contentRating,
            providerId = "imdb:$imdbId"
        )
    }

    internal fun parseImdbSuggestionJson(
        json: JSONObject,
        fallbackTitle: String,
        wantSeries: Boolean,
        year: Int?,
        exactImdbId: String? = null
    ): EnrichedArtwork? {
        val list = json.optJSONArray("d") ?: return null
        if (list.length() == 0) return null

        var best: JSONObject? = null
        var bestScore = Double.NEGATIVE_INFINITY

        for (i in 0 until list.length()) {
            val candidate = list.optJSONObject(i) ?: continue
            val candId = candidate.optString("id")
            if (exactImdbId != null && candId.equals(exactImdbId, ignoreCase = true)) {
                best = candidate
                break
            }
            val imgUrl = candidate.optJSONObject("i")?.optString("imageUrl")
            if (imgUrl.isNullOrBlank()) continue
            val qid = candidate.optString("qid").lowercase(Locale.ROOT)
            val isSeries = qid.contains("tv") || qid.contains("series") || qid.contains("mini")
            val isMovie = qid == "movie" || qid == "tvmovie" || qid == "video"

            val candTitle = candidate.optString("l")
            val candYear = candidate.optInt("y", 0).takeIf { it in 1900..2099 }
            val candType = when {
                isSeries -> "show"
                isMovie -> "movie"
                else -> null
            }

            var score = MediaRecognitionAlgorithm.computeHybridSimilarity(
                query = fallbackTitle,
                candidateTitle = candTitle,
                queryYear = year,
                candidateYear = candYear,
                queryMediaType = if (wantSeries) "show" else "movie",
                candidateMediaType = candType
            ) * 100.0
            score += (10 - i) * 0.5

            if (score > bestScore) {
                bestScore = score
                best = candidate
            }
        }

        val chosen = best ?: return null
        val rawImageUrl = chosen.optJSONObject("i")?.optString("imageUrl")?.takeIf { it.isNotBlank() }
        val hiResPoster = rawImageUrl?.let { upgradeImdbImageResolution(it) }
        val candYear = chosen.optInt("y", 0).takeIf { it in 1900..2099 } ?: year
        val imdbId = chosen.optString("id").takeIf { it.isNotBlank() }

        return EnrichedArtwork(
            canonicalTitle = chosen.optString("l", fallbackTitle),
            posterUrl = hiResPoster,
            backdropUrl = hiResPoster,
            overview = null,
            genres = null,
            year = candYear,
            rating = null,
            providerId = imdbId?.let { "imdb:$it" }
        )
    }

    private fun upgradeImdbImageResolution(url: String): String {
        // IMDb CDN supports clean width scaling with ._V1_FMjpg_UX1000_.jpg
        val idx = url.indexOf("._V1_")
        return if (idx > 0) {
            url.substring(0, idx) + "._V1_FMjpg_UX1000_.jpg"
        } else {
            url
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
                    countryOfOrigin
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
                    (0 until minOf(2, genresArr.length())).joinToString(",") { genresArr.getString(it) }
                } else null
                val score = media.optDouble("averageScore").takeIf { !it.isNaN() && it > 0 }?.div(10.0)
                val year = media.optInt("seasonYear").takeIf { it > 1950 }
                val origin = media.optString("countryOfOrigin").let {
                    when (it.uppercase(Locale.ROOT)) {
                        "JP" -> "Japan"
                        "KR" -> "South Korea"
                        "CN" -> "China"
                        else -> "Japan"
                    }
                }
                val id = media.optInt("id")

                EnrichedArtwork(
                    canonicalTitle = english ?: romaji ?: title,
                    posterUrl = poster,
                    backdropUrl = banner ?: poster,
                    overview = desc,
                    genres = genres,
                    year = year,
                    rating = score,
                    country = origin,
                    certification = "TV-14",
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
                .url("https://itunes.apple.com/search?term=$encoded&media=movie&entity=movie&limit=6")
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
                // Use reliable square upscale (1000x1000bb) so Apple CDN never returns 404 on portrait crops
                val artwork = best.optString("artworkUrl100")
                    .takeIf { it.isNotBlank() }
                    ?.replace("100x100bb", "1000x1000bb")
                val resolvedTitle = best.optString("trackName", title)
                val desc = best.optString("longDescription").ifBlank { best.optString("shortDescription") }
                val genre = best.optString("primaryGenreName").takeIf { it.isNotBlank() }
                val rawDate = best.optString("releaseDate").take(10)
                val rYear = rawDate.take(4).toIntOrNull() ?: year
                val advisory = best.optString("contentAdvisoryRating").takeIf { it.isNotBlank() }
                val country = best.optString("country").let { if (it == "USA") "United States" else it.takeIf { c -> c.isNotBlank() } }
                val trackId = best.optLong("trackId")

                EnrichedArtwork(
                    canonicalTitle = resolvedTitle,
                    posterUrl = artwork,
                    backdropUrl = artwork,
                    overview = desc.takeIf { it.isNotBlank() },
                    genres = genre,
                    year = rYear,
                    rating = null,
                    country = country,
                    releaseDate = formatIsoDate(rawDate),
                    certification = advisory,
                    providerId = "itunes:$trackId"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "iTunes movie lookup failed for $title", e)
            null
        }
    }

    private fun fetchFromWikipediaSummary(title: String): EnrichedArtwork? {
        return try {
            val encoded = URLEncoder.encode(title.trim().replace(" ", "_"), "UTF-8")
            val request = Request.Builder()
                .url("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val origImg = json.optJSONObject("originalimage")?.optString("source")?.takeIf { it.isNotBlank() }
                    ?: json.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.isNotBlank() }
                    ?: return null
                val extract = json.optString("extract").takeIf { it.isNotBlank() }
                EnrichedArtwork(
                    canonicalTitle = json.optString("title", title),
                    posterUrl = origImg,
                    backdropUrl = origImg,
                    overview = extract,
                    genres = null,
                    year = null,
                    rating = null,
                    providerId = "wiki:${json.optInt("pageid")}"
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun formatIsoDate(raw: String?): String? {
        if (raw.isNullOrBlank() || raw.length < 10) return null
        val parts = raw.take(10).split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return "$m/$d/$y"
    }
}
