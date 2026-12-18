package com.example.data.repository

import android.net.Uri
import android.util.Log
import com.example.ai.AiMediaIdentification
import com.example.ai.AiRecognitionRepository
import com.example.data.local.FoxDatabase
import com.example.data.local.ImdbEmbeddedDatabase
import com.example.data.local.MatchCacheEntity
import com.example.data.local.MediaFileEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.MediaServerEntity
import com.example.data.local.ScanFolderEntity
import com.example.data.local.SeriesEntity
import com.example.data.local.SeriesWithItems
import com.example.data.local.SettingsDataStore
import com.example.data.local.UserOverrideEntity
import com.example.data.remote.EnrichedArtwork
import com.example.data.remote.EpisodeMetadata
import com.example.data.remote.MediaServerClient
import com.example.data.remote.MediaServerType
import com.example.data.remote.PosterEnrichmentService
import com.example.data.scanner.SafMediaScanner
import com.example.data.scanner.ScannedVideoFile
import com.example.data.scanner.VideoFrameThumbnailer
import com.example.domain.parser.Deduplicator
import com.example.domain.parser.FuzzySeriesMatcher
import com.example.domain.parser.MediaParser
import com.example.domain.parser.MediaRecognitionAlgorithm
import com.example.domain.parser.ParseStatus
import com.example.domain.parser.ParsedMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private const val TAG = "LibraryRepository"

data class ScanProgress(
    val stageLabel: String,
    val processedCount: Int,
    val totalCount: Int,
    val aiWarning: String? = null
)

class LibraryRepository(
    private val db: FoxDatabase,
    private val scanner: SafMediaScanner,
    private val thumbnailer: VideoFrameThumbnailer,
    private val imdbDb: ImdbEmbeddedDatabase,
    private val aiRepo: AiRecognitionRepository,
    private val posterService: PosterEnrichmentService,
    private val serverClient: MediaServerClient,
    private val settingsDataStore: SettingsDataStore
) {
    private val seriesDao = db.seriesDao()
    private val itemDao = db.mediaItemDao()
    private val fileDao = db.mediaFileDao()
    private val overrideDao = db.userOverrideDao()
    private val matchCacheDao = db.matchCacheDao()
    private val folderDao = db.scanFolderDao()
    private val serverDao = db.mediaServerDao()

    val seriesList: Flow<List<SeriesWithItems>> = seriesDao.observeAllSeriesWithEpisodes()
    val movies: Flow<List<MediaItemWithFiles>> = itemDao.observeMovies()
    val allSortedMedia: Flow<List<MediaItemWithFiles>> = itemDao.observeAllSortedMedia()
    val continueWatching: Flow<List<MediaItemWithFiles>> = itemDao.observeContinueWatching()
    val unsortedItems: Flow<List<MediaItemWithFiles>> = itemDao.observeUnsortedMedia()
    val duplicateItems: Flow<List<MediaItemWithFiles>> = itemDao.observeDuplicateItems()
    val scanFolders: Flow<List<ScanFolderEntity>> = folderDao.observeFolders()
    val mediaServers: Flow<List<MediaServerEntity>> = serverDao.observeServers()

    fun observeSeries(seriesId: Long): Flow<SeriesWithItems?> = seriesDao.observeSeriesWithEpisodes(seriesId)
    fun observeItem(itemId: Long): Flow<MediaItemWithFiles?> = itemDao.observeItemWithFiles(itemId)
    suspend fun getItem(itemId: Long): MediaItemWithFiles? = itemDao.getItemWithFiles(itemId)

    suspend fun scanAndImportFolder(
        treeUri: Uri,
        onProgress: (ScanProgress) -> Unit
    ): ScanProgress = withContext(Dispatchers.IO) {
        onProgress(ScanProgress("Scanning folder files…", 0, 0))
        val (folderName, scanned) = scanner.scanFolderTree(treeUri)
        folderDao.upsertFolder(
            ScanFolderEntity(
                uriString = treeUri.toString(),
                displayName = folderName,
                lastScannedAt = System.currentTimeMillis(),
                fileCount = scanned.size
            )
        )
        ingestScannedFiles(scanned, onProgress)
    }

    suspend fun importPickedFiles(
        uris: List<Uri>,
        onProgress: (ScanProgress) -> Unit
    ): ScanProgress = withContext(Dispatchers.IO) {
        onProgress(ScanProgress("Reading selected videos…", 0, uris.size))
        val scanned = scanner.scanPickedFiles(uris)
        ingestScannedFiles(scanned, onProgress)
    }

    suspend fun rescanAllFolders(onProgress: (ScanProgress) -> Unit): ScanProgress = withContext(Dispatchers.IO) {
        val folders = folderDao.getAllFolders()
        if (folders.isEmpty()) {
            return@withContext ScanProgress("No folders added yet", 0, 0)
        }
        val allScanned = mutableListOf<ScannedVideoFile>()
        folders.forEachIndexed { idx, folder ->
            onProgress(ScanProgress("Scanning ${folder.displayName}…", idx, folders.size))
            val (_, files) = scanner.scanFolderTree(Uri.parse(folder.uriString))
            folderDao.upsertFolder(folder.copy(lastScannedAt = System.currentTimeMillis(), fileCount = files.size))
            allScanned.addAll(files)
        }
        ingestScannedFiles(allScanned, onProgress)
    }

    suspend fun addAndSyncMediaServer(
        serverType: MediaServerType,
        name: String,
        baseUrl: String,
        username: String,
        secret: String,
        onProgress: (ScanProgress) -> Unit
    ): Result<ScanProgress> = withContext(Dispatchers.IO) {
        onProgress(ScanProgress("Connecting to ${serverType.displayName}…", 0, 0))
        val res = serverClient.fetchServerLibrary(serverType, name, baseUrl, username, secret)
        val syncResult = res.getOrElse { return@withContext Result.failure(it) }
        serverDao.upsertServer(syncResult.server)
        val scanResult = ingestScannedFiles(syncResult.videos, onProgress)
        Result.success(scanResult)
    }

    suspend fun syncMediaServer(
        server: MediaServerEntity,
        onProgress: (ScanProgress) -> Unit
    ): Result<ScanProgress> = withContext(Dispatchers.IO) {
        val type = MediaServerType.entries.firstOrNull { it.id == server.serverType } ?: MediaServerType.HTTP
        onProgress(ScanProgress("Syncing ${server.name}…", 0, 0))
        val res = serverClient.fetchServerLibrary(type, server.name, server.baseUrl, server.username, server.secret)
        val syncResult = res.getOrElse { return@withContext Result.failure(it) }
        serverDao.upsertServer(syncResult.server.copy(id = server.id, lastSyncedAt = System.currentTimeMillis()))
        val scanResult = ingestScannedFiles(syncResult.videos, onProgress)
        Result.success(scanResult)
    }

    suspend fun removeMediaServer(serverId: Long) = withContext(Dispatchers.IO) {
        serverDao.deleteServer(serverId)
    }

    suspend fun clearMatchCache() = withContext(Dispatchers.IO) {
        matchCacheDao.clearCache()
    }

    suspend fun getAuthHeadersForUrl(url: String): Map<String, String> = withContext(Dispatchers.IO) {
        val servers = serverDao.getAllServers()
        val matched = servers.firstOrNull { url.startsWith(it.baseUrl, ignoreCase = true) } ?: return@withContext emptyMap()
        if (matched.serverType == MediaServerType.WEBDAV.id && matched.username.isNotBlank()) {
            mapOf("Authorization" to okhttp3.Credentials.basic(matched.username, matched.secret))
        } else if (matched.authToken.isNotBlank() && (matched.serverType == MediaServerType.JELLYFIN.id || matched.serverType == MediaServerType.EMBY.id)) {
            mapOf("X-Emby-Token" to matched.authToken)
        } else {
            emptyMap()
        }
    }

    private suspend fun ingestScannedFiles(
        scanned: List<ScannedVideoFile>,
        onProgress: (ScanProgress) -> Unit
    ): ScanProgress {
        if (scanned.isEmpty()) {
            return ScanProgress("No video files found", 0, 0)
        }

        val settings = settingsDataStore.settingsFlow.first()
        var latestAiWarning: String? = null

        onProgress(ScanProgress("Parsing filenames & filtering samples…", 0, scanned.size))
        val parsed = scanned.map {
            MediaParser.parseMediaPath(it.uriString, it.displayPath, it.fileSizeBytes, it.partialHash)
        }

        val validParsed = parsed.filter { it.status == ParseStatus.PARSED }
        val unsortedParsed = parsed.filter { it.status == ParseStatus.UNSORTED }

        // Save Unsorted clips safely to Needs Review shelf (with real video frame still)
        for (u in unsortedParsed) {
            val key = "unsorted:${u.partialHash.ifBlank { u.uriString.hashCode().toString() }}"
            val existingItem = itemDao.getByCanonicalKey(key)
            val extractedThumb = existingItem?.posterUrl
                ?: thumbnailer.getOrExtractFrameUri(u.uriString, key)
            val itemId = existingItem?.id ?: itemDao.insertMediaItem(
                MediaItemEntity(
                    mediaType = "movie",
                    canonicalKey = key,
                    displayTitle = u.fileName.substringBeforeLast('.'),
                    posterUrl = extractedThumb,
                    backdropUrl = extractedThumb,
                    isUnsorted = true
                )
            )
            upsertFileVariant(itemId, u, isPrimary = true, isHidden = false, confidence = 0.0)
        }

        onProgress(ScanProgress("Clustering series & deduplicating…", 0, validParsed.size))
        val knownSeries = seriesDao.getAllCanonicalTitles()
        val clusters = FuzzySeriesMatcher.clusterSeriesFiles(validParsed, knownSeries)
        val overrides = overrideDao.getAllOverrides().associate { it.canonicalKey to it.forcedPrimaryPath }
        val logicalGroups = Deduplicator.deduplicate(validParsed, clusters, overrides)

        // Cluster-First, Lookup-Once cache per series slug and per movie key
        val seriesLookupResults = mutableMapOf<String, Long?>()
        val seriesEpisodeMaps = mutableMapOf<Long, Map<Pair<Int, Int>, EpisodeMetadata>>()
        val totalGroups = logicalGroups.size

        logicalGroups.forEachIndexed { idx, group ->
            val repVariant = group.variants.first().parsed
            onProgress(
                ScanProgress(
                    stageLabel = "Recognizing ${group.canonicalSeriesTitle ?: group.displayTitle}…",
                    processedCount = idx + 1,
                    totalCount = totalGroups,
                    aiWarning = latestAiWarning
                )
            )

            var resolvedSeriesId: Long? = null
            var resolvedDisplayTitle = group.displayTitle
            var resolvedMediaType = if (group.mediaType == ParsedMediaType.SHOW) "show" else "movie"
            var resolvedYear = group.year
            var resolvedPoster: String? = null
            var resolvedBackdrop: String? = null
            var resolvedOverview: String? = null
            var resolvedGenres: String? = null
            var resolvedRating: Double? = null
            var resolvedCountry: String? = null
            var resolvedReleaseDate: String? = null
            var resolvedCertification: String? = null
            var resolvedEpisodeTitle: String? = null
            var resolvedProviderId: String? = null
            var aiRecognized = false

            if (group.mediaType == ParsedMediaType.SHOW && group.seriesSlug != null) {
                val slug = group.seriesSlug
                if (seriesLookupResults.containsKey(slug)) {
                    resolvedSeriesId = seriesLookupResults[slug]
                    resolvedSeriesId?.let { sid ->
                        seriesDao.getById(sid)?.let { s ->
                            resolvedPoster = s.posterUrl
                            resolvedBackdrop = s.backdropUrl
                            resolvedOverview = s.overview
                            resolvedGenres = s.genres
                            resolvedRating = s.rating
                            resolvedCountry = s.country
                            resolvedReleaseDate = s.releaseDate
                            resolvedCertification = s.certification
                            resolvedYear = s.year ?: resolvedYear
                            resolvedProviderId = s.providerId
                            val sePart = group.displayTitle.substringAfter(" • ", "")
                            if (sePart.isNotBlank()) {
                                resolvedDisplayTitle = "${s.canonicalTitle} • $sePart"
                            }
                        }
                    }
                } else {
                    val existingSeries = seriesDao.getBySlug(slug)
                    if (existingSeries != null && !existingSeries.posterUrl.isNullOrBlank()) {
                        resolvedSeriesId = existingSeries.id
                        seriesLookupResults[slug] = existingSeries.id
                        resolvedPoster = existingSeries.posterUrl
                        resolvedBackdrop = existingSeries.backdropUrl
                        resolvedOverview = existingSeries.overview
                        resolvedGenres = existingSeries.genres
                        resolvedRating = existingSeries.rating
                        resolvedCountry = existingSeries.country
                        resolvedReleaseDate = existingSeries.releaseDate
                        resolvedCertification = existingSeries.certification
                        resolvedYear = existingSeries.year ?: resolvedYear
                        resolvedProviderId = existingSeries.providerId
                    } else {
                        val seriesQuery = group.canonicalSeriesTitle ?: repVariant.rawTitle
                        val matchInfo = resolveTitleAndPoster(
                            queryTitle = seriesQuery,
                            fileName = repVariant.fileName,
                            displayPath = repVariant.displayPath,
                            mediaTypeHint = "show",
                            seasonHint = group.season,
                            episodeHint = group.episodeStart,
                            yearHint = group.year,
                            aiEnabled = settings.aiRecognitionEnabled,
                            tmdbApiKey = settings.tmdbApiKey
                        )
                        if (matchInfo.aiError != null) latestAiWarning = matchInfo.aiError
                        aiRecognized = matchInfo.aiRecognized
                        val finalSlug = MediaParser.toSlug(matchInfo.canonicalTitle)
                        val existingByAiSlug = seriesDao.getBySlug(finalSlug)
                        val seriesId = existingByAiSlug?.id ?: seriesDao.insertSeries(
                            SeriesEntity(
                                slug = finalSlug,
                                canonicalTitle = matchInfo.canonicalTitle,
                                mediaType = matchInfo.mediaType,
                                posterUrl = matchInfo.posterUrl,
                                backdropUrl = matchInfo.backdropUrl,
                                overview = matchInfo.overview,
                                genres = matchInfo.genres,
                                year = matchInfo.year ?: group.year,
                                rating = matchInfo.rating,
                                country = matchInfo.country,
                                releaseDate = matchInfo.releaseDate,
                                certification = matchInfo.certification,
                                providerId = matchInfo.providerId
                            )
                        )
                        if (existingByAiSlug != null && existingByAiSlug.posterUrl.isNullOrBlank() && matchInfo.posterUrl != null) {
                            seriesDao.updateSeries(
                                existingByAiSlug.copy(
                                    posterUrl = matchInfo.posterUrl,
                                    backdropUrl = matchInfo.backdropUrl ?: existingByAiSlug.backdropUrl,
                                    overview = matchInfo.overview ?: existingByAiSlug.overview,
                                    genres = matchInfo.genres ?: existingByAiSlug.genres,
                                    rating = matchInfo.rating ?: existingByAiSlug.rating,
                                    country = matchInfo.country ?: existingByAiSlug.country,
                                    releaseDate = matchInfo.releaseDate ?: existingByAiSlug.releaseDate,
                                    certification = matchInfo.certification ?: existingByAiSlug.certification,
                                    providerId = matchInfo.providerId ?: existingByAiSlug.providerId
                                )
                            )
                        }
                        if (matchInfo.episodeMap.isNotEmpty()) {
                            seriesEpisodeMaps[seriesId] = matchInfo.episodeMap
                        }
                        seriesLookupResults[slug] = seriesId
                        resolvedSeriesId = seriesId
                        resolvedPoster = matchInfo.posterUrl
                        resolvedBackdrop = matchInfo.backdropUrl
                        resolvedOverview = matchInfo.overview
                        resolvedGenres = matchInfo.genres
                        resolvedRating = matchInfo.rating
                        resolvedCountry = matchInfo.country
                        resolvedReleaseDate = matchInfo.releaseDate
                        resolvedCertification = matchInfo.certification
                        resolvedYear = matchInfo.year ?: group.year
                        resolvedEpisodeTitle = matchInfo.episodeTitle
                        resolvedProviderId = matchInfo.providerId
                        val sePart = group.displayTitle.substringAfter(" • ", "")
                        if (sePart.isNotBlank()) {
                            resolvedDisplayTitle = "${matchInfo.canonicalTitle} • $sePart"
                        }
                    }
                }

                // Match specific episode metadata & still frame if available
                val epKey = (group.season ?: 1) to (group.episodeStart ?: 1)
                val epMap = resolvedSeriesId?.let { sid ->
                    seriesEpisodeMaps[sid] ?: posterService.fetchSeasonEpisodes(
                        providerId = resolvedProviderId,
                        season = group.season ?: 1,
                        tmdbApiKey = settings.tmdbApiKey
                    ).also { fetched ->
                        if (fetched.isNotEmpty()) seriesEpisodeMaps[sid] = fetched
                    }
                }.orEmpty()
                val epMeta = epMap[epKey]
                if (epMeta != null) {
                    resolvedEpisodeTitle = epMeta.title ?: resolvedEpisodeTitle
                    if (!epMeta.overview.isNullOrBlank()) resolvedOverview = epMeta.overview
                    if (!epMeta.stillUrl.isNullOrBlank()) resolvedBackdrop = epMeta.stillUrl
                } else {
                    // Extract real video frame still for this episode when provider still isn't available
                    val extractedStill = thumbnailer.getOrExtractFrameUri(
                        sourceUri = repVariant.uriString,
                        cacheKey = group.canonicalKey
                    )
                    if (extractedStill != null) {
                        resolvedBackdrop = extractedStill
                    }
                }
            } else {
                // Movie recognition + poster lookup (check existing item / match cache first)
                val existingItem = itemDao.getByCanonicalKey(group.canonicalKey)
                if (existingItem != null && !existingItem.posterUrl.isNullOrBlank()) {
                    resolvedDisplayTitle = existingItem.displayTitle
                    resolvedPoster = existingItem.posterUrl
                    resolvedBackdrop = existingItem.backdropUrl
                    resolvedOverview = existingItem.overview
                    resolvedGenres = existingItem.genres
                    resolvedRating = existingItem.rating
                    resolvedCountry = existingItem.country
                    resolvedReleaseDate = existingItem.releaseDate
                    resolvedCertification = existingItem.certification
                    resolvedYear = existingItem.year
                    resolvedProviderId = existingItem.providerId
                    aiRecognized = existingItem.aiRecognized
                } else {
                    val matchInfo = resolveTitleAndPoster(
                        queryTitle = repVariant.rawTitle,
                        fileName = repVariant.fileName,
                        displayPath = repVariant.displayPath,
                        mediaTypeHint = "movie",
                        seasonHint = null,
                        episodeHint = null,
                        yearHint = group.year,
                        aiEnabled = settings.aiRecognitionEnabled,
                        tmdbApiKey = settings.tmdbApiKey
                    )
                    if (matchInfo.aiError != null) latestAiWarning = matchInfo.aiError
                    aiRecognized = matchInfo.aiRecognized
                    resolvedDisplayTitle = buildString {
                        append(matchInfo.canonicalTitle)
                        repVariant.partNumber?.let { append(" Part $it") }
                        group.edition?.let { append(" ($it)") }
                    }
                    val localFrameFallback = if (matchInfo.posterUrl == null) {
                        thumbnailer.getOrExtractFrameUri(repVariant.uriString, group.canonicalKey)
                    } else null
                    resolvedPoster = matchInfo.posterUrl ?: localFrameFallback
                    resolvedBackdrop = matchInfo.backdropUrl ?: matchInfo.posterUrl ?: localFrameFallback
                    resolvedOverview = matchInfo.overview
                    resolvedGenres = matchInfo.genres
                    resolvedRating = matchInfo.rating
                    resolvedCountry = matchInfo.country
                    resolvedReleaseDate = matchInfo.releaseDate
                    resolvedCertification = matchInfo.certification
                    resolvedYear = matchInfo.year ?: group.year
                    resolvedProviderId = matchInfo.providerId
                }
            }

            val existingLogical = itemDao.getByCanonicalKey(group.canonicalKey)
            val itemId = if (existingLogical != null) {
                itemDao.updateMediaItem(
                    existingLogical.copy(
                        seriesId = resolvedSeriesId ?: existingLogical.seriesId,
                        displayTitle = resolvedDisplayTitle,
                        episodeTitle = resolvedEpisodeTitle ?: existingLogical.episodeTitle,
                        posterUrl = resolvedPoster ?: existingLogical.posterUrl,
                        backdropUrl = resolvedBackdrop ?: existingLogical.backdropUrl,
                        overview = resolvedOverview ?: existingLogical.overview,
                        genres = resolvedGenres ?: existingLogical.genres,
                        rating = resolvedRating ?: existingLogical.rating,
                        country = resolvedCountry ?: existingLogical.country,
                        releaseDate = resolvedReleaseDate ?: existingLogical.releaseDate,
                        certification = resolvedCertification ?: existingLogical.certification,
                        year = resolvedYear ?: existingLogical.year,
                        aiRecognized = aiRecognized || existingLogical.aiRecognized,
                        providerId = resolvedProviderId ?: existingLogical.providerId,
                        isUnsorted = false
                    )
                )
                existingLogical.id
            } else {
                itemDao.insertMediaItem(
                    MediaItemEntity(
                        mediaType = resolvedMediaType,
                        seriesId = resolvedSeriesId,
                        season = group.season,
                        episodeStart = group.episodeStart,
                        episodeEnd = group.episodeEnd,
                        year = resolvedYear,
                        edition = group.edition,
                        canonicalKey = group.canonicalKey,
                        displayTitle = resolvedDisplayTitle,
                        episodeTitle = resolvedEpisodeTitle,
                        posterUrl = resolvedPoster,
                        backdropUrl = resolvedBackdrop,
                        overview = resolvedOverview,
                        genres = resolvedGenres,
                        rating = resolvedRating,
                        country = resolvedCountry,
                        releaseDate = resolvedReleaseDate,
                        certification = resolvedCertification,
                        aiRecognized = aiRecognized,
                        providerId = resolvedProviderId,
                        isUnsorted = false
                    )
                )
            }

            // Upsert all physical variants + apply primary / hidden flags
            group.variants.forEach { variant ->
                upsertFileVariant(
                    mediaItemId = itemId,
                    parsed = variant.parsed,
                    isPrimary = variant.isPrimary,
                    isHidden = variant.isHidden,
                    confidence = if (aiRecognized) 0.95 else 0.88
                )
            }
        }

        val finalStatus = if (latestAiWarning != null) {
            "Imported ${scanned.size} videos (AI offline fallback used)"
        } else {
            "Library synced: ${scanned.size} videos organized"
        }
        return ScanProgress(finalStatus, totalGroups, totalGroups, latestAiWarning)
    }

    private data class ResolvedMatchInfo(
        val canonicalTitle: String,
        val mediaType: String,
        val year: Int?,
        val posterUrl: String?,
        val backdropUrl: String?,
        val overview: String?,
        val genres: String?,
        val rating: Double?,
        val country: String?,
        val releaseDate: String?,
        val certification: String?,
        val episodeTitle: String?,
        val providerId: String?,
        val episodeMap: Map<Pair<Int, Int>, EpisodeMetadata> = emptyMap(),
        val aiRecognized: Boolean,
        val aiError: String? = null
    )

    private suspend fun resolveTitleAndPoster(
        queryTitle: String,
        fileName: String,
        displayPath: String,
        mediaTypeHint: String,
        seasonHint: Int?,
        episodeHint: Int?,
        yearHint: Int?,
        aiEnabled: Boolean,
        tmdbApiKey: String
    ): ResolvedMatchInfo {
        val normQuery = MediaParser.normalizeTitleForMatching(queryTitle)
            .ifBlank { queryTitle.lowercase() }

        // Check MatchCache first (Cluster-First, Lookup-Once)
        matchCacheDao.getCachedMatch(normQuery)?.let { cached ->
            if (!cached.posterUrl.isNullOrBlank()) {
                return ResolvedMatchInfo(
                    canonicalTitle = cached.canonicalTitle,
                    mediaType = cached.mediaType,
                    year = cached.year ?: yearHint,
                    posterUrl = cached.posterUrl,
                    backdropUrl = cached.backdropUrl,
                    overview = cached.overview,
                    genres = cached.genres,
                    rating = cached.rating,
                    country = cached.country,
                    releaseDate = cached.releaseDate,
                    certification = cached.certification,
                    episodeTitle = null,
                    providerId = cached.providerId,
                    aiRecognized = true
                )
            }
        }

        var canonicalTitle = queryTitle
        var resolvedType = mediaTypeHint
        var resolvedYear = yearHint
        var genres: String? = null
        var overview: String? = null
        var rating: Double? = null
        var country: String? = null
        var certification: String? = null
        var episodeTitle: String? = null
        var posterQuery = queryTitle
        var imdbIdHint = MediaRecognitionAlgorithm.extractImdbId(displayPath, fileName, queryTitle)
        var aiRecognized = false
        var aiError: String? = null

        // Tier 1: Embedded Offline IMDb Catalog + Hybrid AI Title Matching Algorithm
        val embeddedMatch = imdbDb.findBestMatch(
            queryTitle = queryTitle,
            displayPath = displayPath,
            yearHint = yearHint,
            mediaTypeHint = mediaTypeHint
        )
        if (embeddedMatch != null) {
            val e = embeddedMatch.entry
            canonicalTitle = e.title
            resolvedType = e.mediaType
            resolvedYear = e.year ?: resolvedYear
            genres = e.genres ?: genres
            overview = e.overview ?: overview
            rating = e.rating ?: rating
            country = e.country ?: country
            certification = e.certification ?: certification
            posterQuery = e.title
            imdbIdHint = e.imdbId
            aiRecognized = true
        }

        // Tier 2: Gemini AI Disambiguation for ambiguous/cryptic files when offline confidence is below threshold
        if (aiEnabled && (embeddedMatch == null || embeddedMatch.confidence < 0.78)) {
            val aiResult = aiRepo.recognizeMedia(
                fileName = fileName,
                displayPath = displayPath,
                parsedTitleHint = queryTitle,
                mediaTypeHint = mediaTypeHint,
                seasonHint = seasonHint,
                episodeHint = episodeHint,
                yearHint = yearHint
            )
            aiResult.onSuccess { ai ->
                if (ai.isRecognizedEntertainment && ai.canonicalTitle.isNotBlank()) {
                    canonicalTitle = ai.canonicalTitle
                    resolvedType = ai.mediaType
                    resolvedYear = ai.releaseYear ?: yearHint
                    if (ai.genres.isNotEmpty()) genres = ai.genres.joinToString(",")
                    if (ai.synopsis.isNotBlank()) overview = ai.synopsis
                    episodeTitle = ai.episodeTitle
                    posterQuery = ai.posterSearchQuery.ifBlank { ai.canonicalTitle }
                    imdbIdHint = ai.imdbId ?: imdbIdHint
                    aiRecognized = true

                    // Cross-check Gemini result against embedded IMDb catalog to backfill rating/certification/ID
                    val dbVerify = imdbDb.findById(imdbIdHint)
                        ?: imdbDb.findBestMatch(ai.canonicalTitle, displayPath, ai.releaseYear, ai.mediaType)?.entry
                    if (dbVerify != null) {
                        imdbIdHint = imdbIdHint ?: dbVerify.imdbId
                        rating = rating ?: dbVerify.rating
                        country = country ?: dbVerify.country
                        certification = certification ?: dbVerify.certification
                        genres = genres ?: dbVerify.genres
                        overview = overview ?: dbVerify.overview
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "AI recognition unavailable for $queryTitle: ${err.message}")
                aiError = err.localizedMessage ?: "AI recognition unavailable"
            }
        }

        // Tier 3: Live IMDb ID + JSON-LD + IMDb Suggestion + TMDB/TVmaze/AniList/iTunes/Wikipedia poster lookup
        val artwork: EnrichedArtwork? = posterService.lookupArtwork(
            title = posterQuery,
            mediaType = resolvedType,
            year = resolvedYear,
            tmdbApiKey = tmdbApiKey,
            imdbIdHint = imdbIdHint
        )

        val finalTitle = artwork?.canonicalTitle?.takeIf { it.isNotBlank() } ?: canonicalTitle
        val finalPoster = artwork?.posterUrl
        val finalBackdrop = artwork?.backdropUrl ?: finalPoster
        val finalOverview = artwork?.overview ?: overview
        val finalGenres = artwork?.genres ?: genres
        val finalYear = artwork?.year ?: resolvedYear
        val finalRating = artwork?.rating ?: rating
        val finalCountry = artwork?.country ?: country
        val finalReleaseDate = artwork?.releaseDate
        val finalCertification = artwork?.certification ?: certification
        val finalProviderId = artwork?.providerId ?: imdbIdHint?.let { "imdb:$it" }

        if (finalPoster != null || aiRecognized) {
            matchCacheDao.upsertMatch(
                MatchCacheEntity(
                    normalizedQuery = normQuery,
                    canonicalTitle = finalTitle,
                    mediaType = resolvedType,
                    year = finalYear,
                    posterUrl = finalPoster,
                    backdropUrl = finalBackdrop,
                    overview = finalOverview,
                    genres = finalGenres,
                    rating = finalRating,
                    country = finalCountry,
                    releaseDate = finalReleaseDate,
                    certification = finalCertification,
                    providerId = finalProviderId,
                    confidence = if (embeddedMatch != null) embeddedMatch.confidence else if (aiRecognized) 0.94 else 0.80
                )
            )
        }

        return ResolvedMatchInfo(
            canonicalTitle = finalTitle,
            mediaType = resolvedType,
            year = finalYear,
            posterUrl = finalPoster,
            backdropUrl = finalBackdrop,
            overview = finalOverview,
            genres = finalGenres,
            rating = finalRating,
            country = finalCountry,
            releaseDate = finalReleaseDate,
            certification = finalCertification,
            episodeTitle = episodeTitle,
            providerId = finalProviderId,
            episodeMap = artwork?.episodeMap.orEmpty(),
            aiRecognized = aiRecognized,
            aiError = aiError
        )
    }

    suspend fun identifyItemWithAi(
        itemId: Long,
        manualHint: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val itemWithFiles = itemDao.getItemWithFiles(itemId)
            ?: return@withContext Result.failure(IllegalArgumentException("Media item not found"))
        val repFile = itemWithFiles.primaryFile ?: itemWithFiles.files.firstOrNull()
            ?: return@withContext Result.failure(IllegalStateException("No file attached"))
        val settings = settingsDataStore.settingsFlow.first()

        val aiResult = aiRepo.recognizeMedia(
            fileName = repFile.fileName,
            displayPath = repFile.displayPath,
            parsedTitleHint = manualHint?.takeIf { it.isNotBlank() } ?: itemWithFiles.item.displayTitle,
            mediaTypeHint = itemWithFiles.item.mediaType,
            seasonHint = itemWithFiles.item.season,
            episodeHint = itemWithFiles.item.episodeStart,
            yearHint = itemWithFiles.item.year,
            userManualHint = manualHint
        )

        val ai = aiResult.getOrElse { return@withContext Result.failure(it) }
        val embeddedEntry = imdbDb.findById(ai.imdbId)
            ?: imdbDb.findBestMatch(ai.canonicalTitle, repFile.displayPath, ai.releaseYear, ai.mediaType)?.entry
        val imdbHint = ai.imdbId ?: embeddedEntry?.imdbId

        val artwork = posterService.lookupArtwork(
            title = ai.posterSearchQuery.ifBlank { ai.canonicalTitle },
            mediaType = ai.mediaType,
            year = ai.releaseYear,
            tmdbApiKey = settings.tmdbApiKey,
            imdbIdHint = imdbHint
        )

        val finalTitle = artwork?.canonicalTitle?.takeIf { it.isNotBlank() } ?: embeddedEntry?.title ?: ai.canonicalTitle
        val finalPoster = artwork?.posterUrl ?: itemWithFiles.item.posterUrl
        var finalBackdrop = artwork?.backdropUrl ?: finalPoster
        var finalOverview = artwork?.overview ?: ai.synopsis.takeIf { it.isNotBlank() } ?: embeddedEntry?.overview ?: itemWithFiles.item.overview
        val finalGenres = artwork?.genres ?: embeddedEntry?.genres ?: ai.genres.takeIf { it.isNotEmpty() }?.joinToString(",")
        val finalYear = artwork?.year ?: ai.releaseYear ?: embeddedEntry?.year ?: itemWithFiles.item.year
        val finalRating = artwork?.rating ?: embeddedEntry?.rating ?: itemWithFiles.item.rating
        val finalCountry = artwork?.country ?: embeddedEntry?.country ?: itemWithFiles.item.country
        val finalReleaseDate = artwork?.releaseDate ?: itemWithFiles.item.releaseDate
        val finalCertification = artwork?.certification ?: embeddedEntry?.certification ?: itemWithFiles.item.certification

        var seriesId = itemWithFiles.item.seriesId
        val isEpisodic = ai.mediaType == "show" || ai.mediaType == "anime"
        val resolvedSeason = ai.season ?: itemWithFiles.item.season ?: if (isEpisodic) 1 else null
        val resolvedEp = ai.episodeNumber ?: itemWithFiles.item.episodeStart ?: if (isEpisodic) 1 else null
        var resolvedEpTitle = ai.episodeTitle ?: itemWithFiles.item.episodeTitle

        if (isEpisodic) {
            val epMeta = artwork?.episodeMap?.get((resolvedSeason ?: 1) to (resolvedEp ?: 1))
            if (epMeta != null) {
                resolvedEpTitle = epMeta.title ?: resolvedEpTitle
                if (!epMeta.overview.isNullOrBlank()) finalOverview = epMeta.overview
                if (!epMeta.stillUrl.isNullOrBlank()) finalBackdrop = epMeta.stillUrl
            }
            val slug = MediaParser.toSlug(finalTitle)
            val existingSeries = seriesDao.getBySlug(slug)
            seriesId = if (existingSeries != null) {
                seriesDao.updateSeries(
                    existingSeries.copy(
                        canonicalTitle = finalTitle,
                        mediaType = ai.mediaType,
                        posterUrl = finalPoster ?: existingSeries.posterUrl,
                        backdropUrl = artwork?.backdropUrl ?: finalBackdrop ?: existingSeries.backdropUrl,
                        overview = artwork?.overview ?: existingSeries.overview,
                        genres = finalGenres ?: existingSeries.genres,
                        year = finalYear ?: existingSeries.year,
                        rating = finalRating ?: existingSeries.rating,
                        country = finalCountry ?: existingSeries.country,
                        releaseDate = finalReleaseDate ?: existingSeries.releaseDate,
                        certification = finalCertification ?: existingSeries.certification,
                        providerId = artwork?.providerId ?: existingSeries.providerId
                    )
                )
                existingSeries.id
            } else {
                seriesDao.insertSeries(
                    SeriesEntity(
                        slug = slug,
                        canonicalTitle = finalTitle,
                        mediaType = ai.mediaType,
                        posterUrl = finalPoster,
                        backdropUrl = artwork?.backdropUrl ?: finalBackdrop,
                        overview = artwork?.overview ?: finalOverview,
                        genres = finalGenres,
                        year = finalYear,
                        rating = finalRating,
                        country = finalCountry,
                        releaseDate = finalReleaseDate,
                        certification = finalCertification,
                        providerId = artwork?.providerId
                    )
                )
            }
        }

        val displayTitle = if (isEpisodic && resolvedSeason != null && resolvedEp != null) {
            "$finalTitle • S%02dE%02d".format(resolvedSeason, resolvedEp)
        } else {
            finalTitle
        }

        itemDao.updateMediaItem(
            itemWithFiles.item.copy(
                mediaType = if (isEpisodic) "show" else "movie",
                seriesId = seriesId,
                season = resolvedSeason,
                episodeStart = resolvedEp,
                year = finalYear,
                displayTitle = displayTitle,
                episodeTitle = resolvedEpTitle,
                posterUrl = finalPoster,
                backdropUrl = finalBackdrop,
                overview = finalOverview,
                genres = finalGenres,
                rating = finalRating,
                country = finalCountry,
                releaseDate = finalReleaseDate,
                certification = finalCertification,
                isUnsorted = false,
                aiRecognized = true,
                providerId = artwork?.providerId ?: itemWithFiles.item.providerId
            )
        )

        Result.success(displayTitle)
    }

    /**
     * Automatically upgrades existing series, movies, and episode stills in the database if
     * poster URLs or 16:9 episode frames are missing (e.g., after upgrading or initial offline scan).
     */
    suspend fun enrichMissingArtworkBackground() = withContext(Dispatchers.IO) {
        val tmdbKey = settingsDataStore.settingsFlow.first().tmdbApiKey
        val allSeries = seriesDao.observeAllSeriesWithEpisodes().first()
        for (sw in allSeries) {
            val s = sw.series
            val needsSeriesArt = s.posterUrl.isNullOrBlank() || s.country.isNullOrBlank() || s.rating == null
            val needsEpisodeStills = sw.episodes.any { it.item.backdropUrl.isNullOrBlank() }
            if (!needsSeriesArt && !needsEpisodeStills) continue

            val dbEntry = imdbDb.findBestMatch(s.canonicalTitle, yearHint = s.year, mediaTypeHint = s.mediaType)?.entry
            val imdbHint = s.providerId?.takeIf { it.startsWith("imdb:") }?.removePrefix("imdb:") ?: dbEntry?.imdbId
            val art = posterService.lookupArtwork(s.canonicalTitle, s.mediaType, s.year, tmdbKey, imdbIdHint = imdbHint)
            if (art != null || dbEntry != null) {
                seriesDao.updateSeries(
                    s.copy(
                        posterUrl = art?.posterUrl ?: s.posterUrl,
                        backdropUrl = art?.backdropUrl ?: s.backdropUrl,
                        overview = art?.overview ?: dbEntry?.overview ?: s.overview,
                        genres = art?.genres ?: dbEntry?.genres ?: s.genres,
                        rating = art?.rating ?: dbEntry?.rating ?: s.rating,
                        country = art?.country ?: dbEntry?.country ?: s.country,
                        releaseDate = art?.releaseDate ?: s.releaseDate,
                        certification = art?.certification ?: dbEntry?.certification ?: s.certification,
                        providerId = art?.providerId ?: dbEntry?.let { "imdb:${it.imdbId}" } ?: s.providerId
                    )
                )
            }
            val epMap = art?.episodeMap ?: emptyMap()
            for (ep in sw.episodes) {
                if (!ep.item.backdropUrl.isNullOrBlank() && !ep.item.episodeTitle.isNullOrBlank()) continue
                val key = (ep.item.season ?: 1) to (ep.item.episodeStart ?: 1)
                val meta = epMap[key]
                val still = meta?.stillUrl
                    ?: ep.item.backdropUrl
                    ?: ep.primaryFile?.sourcePath?.let {
                        thumbnailer.getOrExtractFrameUri(it, ep.item.canonicalKey)
                    }
                if (still != null || meta != null) {
                    itemDao.updateMediaItem(
                        ep.item.copy(
                            episodeTitle = meta?.title ?: ep.item.episodeTitle,
                            overview = meta?.overview ?: ep.item.overview,
                            backdropUrl = still ?: ep.item.backdropUrl,
                            posterUrl = art?.posterUrl ?: ep.item.posterUrl
                        )
                    )
                }
            }
        }

        val moviesNeedingArt = itemDao.getMoviesNeedingArtwork()
        for (m in moviesNeedingArt) {
            val fullItem = itemDao.getItemWithFiles(m.id) ?: continue
            val cleanQuery = m.displayTitle.substringBefore(" (").substringBefore(" Part ").trim()
            val dbEntry = imdbDb.findBestMatch(cleanQuery, yearHint = m.year, mediaTypeHint = "movie")?.entry
            val imdbHint = m.providerId?.takeIf { it.startsWith("imdb:") }?.removePrefix("imdb:") ?: dbEntry?.imdbId
            val art = posterService.lookupArtwork(cleanQuery, "movie", m.year, tmdbKey, imdbIdHint = imdbHint)
            val fallbackFrame = if (art?.posterUrl == null) {
                fullItem.primaryFile?.sourcePath?.let {
                    thumbnailer.getOrExtractFrameUri(it, m.canonicalKey)
                }
            } else null
            if (art?.posterUrl != null || fallbackFrame != null || dbEntry != null) {
                itemDao.updateMediaItem(
                    m.copy(
                        posterUrl = art?.posterUrl ?: fallbackFrame ?: m.posterUrl,
                        backdropUrl = art?.backdropUrl ?: art?.posterUrl ?: fallbackFrame ?: m.backdropUrl,
                        overview = art?.overview ?: dbEntry?.overview ?: m.overview,
                        genres = art?.genres ?: dbEntry?.genres ?: m.genres,
                        rating = art?.rating ?: dbEntry?.rating ?: m.rating,
                        country = art?.country ?: dbEntry?.country ?: m.country,
                        releaseDate = art?.releaseDate ?: m.releaseDate,
                        certification = art?.certification ?: dbEntry?.certification ?: m.certification,
                        providerId = art?.providerId ?: dbEntry?.let { "imdb:${it.imdbId}" } ?: m.providerId
                    )
                )
            }
        }
    }

    suspend fun refreshAllPosters(tmdbApiKey: String): Int = withContext(Dispatchers.IO) {
        var updated = 0
        val allSeries = seriesDao.observeAllSeriesWithEpisodes().first()
        for (sw in allSeries) {
            val s = sw.series
            val dbEntry = imdbDb.findBestMatch(s.canonicalTitle, yearHint = s.year, mediaTypeHint = s.mediaType)?.entry
            val imdbHint = s.providerId?.takeIf { it.startsWith("imdb:") }?.removePrefix("imdb:") ?: dbEntry?.imdbId
            val art = posterService.lookupArtwork(s.canonicalTitle, s.mediaType, s.year, tmdbApiKey, imdbIdHint = imdbHint)
            if (art?.posterUrl != null || dbEntry != null) {
                seriesDao.updateSeries(
                    s.copy(
                        posterUrl = art?.posterUrl ?: s.posterUrl,
                        backdropUrl = art?.backdropUrl ?: s.backdropUrl,
                        overview = art?.overview ?: dbEntry?.overview ?: s.overview,
                        genres = art?.genres ?: dbEntry?.genres ?: s.genres,
                        rating = art?.rating ?: dbEntry?.rating ?: s.rating,
                        country = art?.country ?: dbEntry?.country ?: s.country,
                        releaseDate = art?.releaseDate ?: s.releaseDate,
                        certification = art?.certification ?: dbEntry?.certification ?: s.certification,
                        providerId = art?.providerId ?: dbEntry?.let { "imdb:${it.imdbId}" } ?: s.providerId
                    )
                )
                updated++
            }
            for (ep in sw.episodes) {
                val key = (ep.item.season ?: 1) to (ep.item.episodeStart ?: 1)
                val meta = art?.episodeMap?.get(key)
                val still = meta?.stillUrl ?: ep.primaryFile?.sourcePath?.let {
                    thumbnailer.getOrExtractFrameUri(it, ep.item.canonicalKey)
                }
                if (still != null || meta != null) {
                    itemDao.updateMediaItem(
                        ep.item.copy(
                            episodeTitle = meta?.title ?: ep.item.episodeTitle,
                            overview = meta?.overview ?: ep.item.overview,
                            backdropUrl = still ?: ep.item.backdropUrl,
                            posterUrl = art?.posterUrl ?: ep.item.posterUrl
                        )
                    )
                }
            }
        }
        val moviesList = itemDao.observeMovies().first()
        for (m in moviesList) {
            val cleanQuery = m.item.displayTitle.substringBefore(" (").substringBefore(" Part ").trim()
            val dbEntry = imdbDb.findBestMatch(cleanQuery, yearHint = m.item.year, mediaTypeHint = "movie")?.entry
            val imdbHint = m.item.providerId?.takeIf { it.startsWith("imdb:") }?.removePrefix("imdb:") ?: dbEntry?.imdbId
            val art = posterService.lookupArtwork(cleanQuery, "movie", m.item.year, tmdbApiKey, imdbIdHint = imdbHint)
            val fallbackFrame = if (art?.posterUrl == null) {
                m.primaryFile?.sourcePath?.let {
                    thumbnailer.getOrExtractFrameUri(it, m.item.canonicalKey)
                }
            } else null
            if (art?.posterUrl != null || fallbackFrame != null || dbEntry != null) {
                itemDao.updateMediaItem(
                    m.item.copy(
                        posterUrl = art?.posterUrl ?: fallbackFrame ?: m.item.posterUrl,
                        backdropUrl = art?.backdropUrl ?: art?.posterUrl ?: fallbackFrame ?: m.item.backdropUrl,
                        overview = art?.overview ?: dbEntry?.overview ?: m.item.overview,
                        genres = art?.genres ?: dbEntry?.genres ?: m.item.genres,
                        rating = art?.rating ?: dbEntry?.rating ?: m.item.rating,
                        country = art?.country ?: dbEntry?.country ?: m.item.country,
                        releaseDate = art?.releaseDate ?: m.item.releaseDate,
                        certification = art?.certification ?: dbEntry?.certification ?: m.item.certification,
                        providerId = art?.providerId ?: dbEntry?.let { "imdb:${it.imdbId}" } ?: m.item.providerId
                    )
                )
                updated++
            }
        }
        updated
    }

    suspend fun overridePrimaryFile(
        canonicalKey: String,
        mediaItemId: Long,
        fileId: Long,
        sourcePath: String
    ) = withContext(Dispatchers.IO) {
        overrideDao.upsertOverride(
            UserOverrideEntity(
                canonicalKey = canonicalKey,
                forcedPrimaryPath = sourcePath
            )
        )
        fileDao.setPrimaryFileForItem(mediaItemId, fileId)
    }

    suspend fun deleteMediaFileVariant(file: MediaFileEntity, deleteFromDevice: Boolean): Boolean = withContext(Dispatchers.IO) {
        var deletedPhysically = true
        if (deleteFromDevice) {
            deletedPhysically = scanner.deleteDocument(file.sourcePath)
        }
        fileDao.deleteFileById(file.id)
        val remaining = fileDao.getFilesForItem(file.mediaItemId)
        if (remaining.isEmpty()) {
            itemDao.pruneEmptyMediaItems()
            seriesDao.pruneOrphanSeries()
        } else if (remaining.none { it.isPrimary }) {
            val best = remaining.maxByOrNull { it.qualityScore }!!
            fileDao.setPrimaryFileForItem(file.mediaItemId, best.id)
        }
        deletedPhysically
    }

    suspend fun removeFolder(uriString: String) = withContext(Dispatchers.IO) {
        folderDao.deleteFolder(uriString)
    }

    suspend fun updateWatchProgress(itemId: Long, positionMs: Long, durationMs: Long) = withContext(Dispatchers.IO) {
        itemDao.updateWatchProgress(itemId, positionMs, durationMs, System.currentTimeMillis())
    }

    private suspend fun upsertFileVariant(
        mediaItemId: Long,
        parsed: com.example.domain.parser.ParsedMediaFile,
        isPrimary: Boolean,
        isHidden: Boolean,
        confidence: Double
    ) {
        val existing = fileDao.getBySourcePath(parsed.uriString)
        val entity = MediaFileEntity(
            id = existing?.id ?: 0,
            mediaItemId = mediaItemId,
            sourcePath = parsed.uriString,
            displayPath = parsed.displayPath,
            fileName = parsed.fileName,
            fileSizeBytes = parsed.fileSizeBytes,
            partialHash = parsed.partialHash,
            qualityScore = parsed.quality.score,
            resolutionTag = parsed.quality.resolutionTag,
            dynamicRangeTag = parsed.quality.dynamicRangeTag,
            codecTag = parsed.quality.codecTag,
            sourceTag = parsed.quality.sourceTag,
            audioTag = parsed.quality.audioTag,
            isPrimary = isPrimary,
            isHidden = isHidden,
            matchMethod = parsed.matchMethod,
            matchConfidence = confidence
        )
        fileDao.insertMediaFile(entity)
    }
}
