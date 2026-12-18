package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.MediaItemWithFiles
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.HeroBillboard
import com.example.ui.components.PosterCard
import com.example.ui.theme.AiSparkEmerald
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.IdentifyUiState
import com.example.ui.viewmodel.LibraryFilter
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onSelectFilter: (LibraryFilter) -> Unit,
    onAddFolderClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onRescanClick: () -> Unit,
    onDismissScanBanner: () -> Unit,
    onPlayMediaItem: (Long) -> Unit,
    onOpenMovieDetail: (Long) -> Unit,
    onOpenSeriesDetail: (Long) -> Unit,
    onIdentifyItemWithAi: (Long, String?) -> Unit,
    onClearIdentifyState: () -> Unit,
    modifier: Modifier = Modifier
) {
    var unsortedExpanded by remember { mutableStateOf(false) }
    var identifyDialogItem by remember { mutableStateOf<MediaItemWithFiles?>(null) }
    var manualHintText by remember { mutableStateOf("") }

    val showVersionPill = uiState.settings.duplicateMode == DuplicateDisplayMode.CLEAN_PILL

    val filteredSeries = remember(uiState.series, uiState.activeFilter) {
        when (uiState.activeFilter) {
            LibraryFilter.ALL -> uiState.series
            LibraryFilter.SERIES -> uiState.series.filter { it.series.mediaType != "anime" }
            LibraryFilter.ANIME -> uiState.series.filter { it.series.mediaType == "anime" }
            LibraryFilter.MOVIES -> emptyList()
        }
    }

    val filteredMovies = remember(uiState.movies, uiState.activeFilter) {
        when (uiState.activeFilter) {
            LibraryFilter.ALL, LibraryFilter.MOVIES -> uiState.movies
            LibraryFilter.SERIES, LibraryFilter.ANIME -> emptyList()
        }
    }

    // Featured Hero item: latest continue-watching, or top series, or top movie
    val heroResume = uiState.continueWatching.firstOrNull()
    val heroSeries = filteredSeries.firstOrNull()
    val heroMovie = filteredMovies.firstOrNull()

    val heroTitle = when {
        heroResume != null -> heroResume.item.displayTitle
        heroSeries != null -> heroSeries.series.canonicalTitle
        heroMovie != null -> heroMovie.item.displayTitle
        else -> null
    }
    val heroBackdrop = heroResume?.item?.backdropUrl
        ?: heroResume?.item?.posterUrl
        ?: heroSeries?.series?.backdropUrl
        ?: heroSeries?.series?.posterUrl
        ?: heroMovie?.item?.backdropUrl
        ?: heroMovie?.item?.posterUrl
    val heroGenres = heroResume?.item?.genres ?: heroSeries?.series?.genres ?: heroMovie?.item?.genres
    val heroYear = heroResume?.item?.year ?: heroSeries?.series?.year ?: heroMovie?.item?.year
    val heroRating = heroResume?.item?.rating ?: heroSeries?.series?.rating ?: heroMovie?.item?.rating
    val heroOverview = heroResume?.item?.overview ?: heroSeries?.series?.overview ?: heroMovie?.item?.overview
    val heroAi = heroResume?.item?.aiRecognized ?: (heroSeries != null) || (heroMovie?.item?.aiRecognized == true)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                HeroBillboard(
                    title = heroTitle,
                    backdropUrl = heroBackdrop,
                    genres = heroGenres,
                    year = heroYear,
                    rating = heroRating,
                    overview = heroOverview,
                    isResume = heroResume != null,
                    isAiRecognized = heroAi,
                    hasContent = !uiState.isEmpty && heroTitle != null,
                    isScanning = uiState.isScanning,
                    onPlayClick = {
                        when {
                            heroResume != null -> onPlayMediaItem(heroResume.item.id)
                            heroSeries != null -> {
                                val firstEp = heroSeries.episodes.minWithOrNull(
                                    compareBy<MediaItemWithFiles> { it.item.season ?: 999 }
                                        .thenBy { it.item.episodeStart ?: 999 }
                                )
                                if (firstEp != null) onPlayMediaItem(firstEp.item.id)
                            }
                            heroMovie != null -> onPlayMediaItem(heroMovie.item.id)
                        }
                    },
                    onInfoClick = {
                        when {
                            heroResume != null && heroResume.item.seriesId != null ->
                                onOpenSeriesDetail(heroResume.item.seriesId)
                            heroResume != null -> onOpenMovieDetail(heroResume.item.id)
                            heroSeries != null -> onOpenSeriesDetail(heroSeries.series.id)
                            heroMovie != null -> onOpenMovieDetail(heroMovie.item.id)
                        }
                    },
                    onAddFolderClick = onAddFolderClick,
                    onPickVideosClick = onPickVideosClick,
                    onRescanClick = onRescanClick
                )
            }

            // Live Scan Progress / AI Notice Banner
            if (uiState.isScanning || uiState.scanProgress != null) {
                item {
                    val prog = uiState.scanProgress
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(0.8.dp, BorderHairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (uiState.isScanning) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = NetflixCrimson
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = AiSparkEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = prog?.stageLabel ?: "Scanning library…",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!uiState.isScanning) {
                                    IconButton(onClick = onDismissScanBanner) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Dismiss status",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (uiState.isScanning && prog != null && prog.totalCount > 0) {
                                LinearProgressIndicator(
                                    progress = { prog.processedCount.toFloat() / prog.totalCount.toFloat() },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = NetflixCrimson,
                                    trackColor = ObsidianSurface
                                )
                            } else if (uiState.isScanning) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = NetflixCrimson,
                                    trackColor = ObsidianSurface
                                )
                            }
                            if (!prog?.aiWarning.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = FoxAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = prog?.aiWarning.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FoxAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Identify feedback banner
            if (uiState.identifyState !is IdentifyUiState.Idle) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(
                            0.8.dp,
                            when (uiState.identifyState) {
                                is IdentifyUiState.Error -> NetflixCrimson
                                is IdentifyUiState.Success -> AiSparkEmerald
                                else -> FoxAmber
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            when (val st = uiState.identifyState) {
                                is IdentifyUiState.Identifying -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = AiSparkEmerald
                                        )
                                        Text(
                                            text = "Gemini AI is recognizing title & fetching poster…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                                is IdentifyUiState.Success -> {
                                    Text(
                                        text = "Identified: ${st.resolvedTitle}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = AiSparkEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onClearIdentifyState) {
                                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                                    }
                                }
                                is IdentifyUiState.Error -> {
                                    Text(
                                        text = st.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NetflixCrimson,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onClearIdentifyState) {
                                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                                    }
                                }
                                IdentifyUiState.Idle -> Unit
                            }
                        }
                    }
                }
            }

            // Category Filter Chips + Quick Import Row
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(LibraryFilter.entries) { filter ->
                        val selected = uiState.activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NetflixCrimson,
                                selectedLabelColor = Color.White,
                                containerColor = ObsidianSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderHairline,
                                selectedBorderColor = NetflixCrimson
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase(Locale.ROOT)}")
                        )
                    }

                    if (!uiState.isEmpty) {
                        item {
                            OutlinedButton(
                                onClick = onPickVideosClick,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, BorderHairline),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("quick_pick_videos_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VideoFile,
                                    contentDescription = null,
                                    tint = FoxAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Add Videos",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Continue Watching Rail
            if (uiState.continueWatching.isNotEmpty() && uiState.activeFilter == LibraryFilter.ALL) {
                item {
                    SectionHeader(title = stringResource(R.string.section_continue_watching))
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.continueWatching, key = { it.item.id }) { media ->
                            val dur = media.item.durationMs.coerceAtLeast(1L)
                            val frac = media.item.resumePositionMs.toFloat() / dur.toFloat()
                            val remMins = ((dur - media.item.resumePositionMs).coerceAtLeast(0L) / 60_000L)
                            ContinueWatchingCard(
                                title = media.series?.canonicalTitle ?: media.item.displayTitle,
                                subtitle = if (media.item.season != null && media.item.episodeStart != null) {
                                    "S%02dE%02d • %s".format(
                                        media.item.season,
                                        media.item.episodeStart,
                                        media.item.episodeTitle ?: media.primaryFile?.resolutionTag ?: "Local"
                                    )
                                } else {
                                    media.primaryFile?.resolutionTag ?: "Movie"
                                },
                                posterUrl = media.item.backdropUrl ?: media.item.posterUrl ?: media.series?.posterUrl,
                                progressFraction = frac,
                                remainingText = "${remMins}m left",
                                testTag = "continue_card_${media.item.id}",
                                onPlayClick = { onPlayMediaItem(media.item.id) }
                            )
                        }
                    }
                }
            }

            // Web Series & Anime Poster Rail
            if (filteredSeries.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = when (uiState.activeFilter) {
                            LibraryFilter.ANIME -> "Anime Series"
                            LibraryFilter.SERIES -> "Web Series"
                            else -> stringResource(R.string.section_series)
                        },
                        count = filteredSeries.size
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredSeries, key = { it.series.id }) { seriesWithItems ->
                            val maxVariants = seriesWithItems.episodes.maxOfOrNull { it.variantCount } ?: 1
                            val bestRes = seriesWithItems.episodes
                                .mapNotNull { it.primaryFile?.resolutionTag }
                                .firstOrNull()
                            PosterCard(
                                title = seriesWithItems.series.canonicalTitle,
                                posterUrl = seriesWithItems.series.posterUrl,
                                subtitle = "${seriesWithItems.episodes.size} ep${if (seriesWithItems.episodes.size == 1) "" else "s"}",
                                qualityTag = bestRes,
                                versionCount = maxVariants,
                                showVersionPill = showVersionPill,
                                isAiRecognized = !seriesWithItems.series.providerId.isNullOrBlank() ||
                                    seriesWithItems.episodes.any { it.item.aiRecognized },
                                testTag = "series_poster_${seriesWithItems.series.id}",
                                onClick = { onOpenSeriesDetail(seriesWithItems.series.id) }
                            )
                        }
                    }
                }
            }

            // Movies Poster Rail
            if (filteredMovies.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.section_movies),
                        count = filteredMovies.size
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredMovies, key = { it.item.id }) { movie ->
                            val primary = movie.primaryFile
                            PosterCard(
                                title = movie.item.displayTitle,
                                posterUrl = movie.item.posterUrl,
                                subtitle = movie.item.year?.toString() ?: primary?.codecTag,
                                qualityTag = primary?.resolutionTag,
                                versionCount = movie.variantCount,
                                showVersionPill = showVersionPill,
                                isAiRecognized = movie.item.aiRecognized,
                                testTag = "movie_poster_${movie.item.id}",
                                onClick = { onOpenMovieDetail(movie.item.id) }
                            )
                        }
                    }
                }
            }

            // Collapsible Unsorted / Needs Review Shelf (Stage 06 Safe Fallback)
            if (uiState.unsortedItems.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(0.8.dp, BorderHairline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { unsortedExpanded = !unsortedExpanded }
                                    .testTag("unsorted_shelf_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${stringResource(R.string.section_unsorted)} (${uiState.unsortedItems.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FoxAmber
                                    )
                                    Text(
                                        text = "Clips safely isolated from series matching",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (unsortedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = "Toggle unsorted shelf",
                                    tint = Color.White
                                )
                            }

                            AnimatedVisibility(visible = unsortedExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    uiState.unsortedItems.forEach { unsorted ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(ObsidianElevated, RoundedCornerShape(8.dp))
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = unsorted.primaryFile?.fileName ?: unsorted.item.displayTitle,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = unsorted.primaryFile?.displayPath ?: "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        manualHintText = ""
                                                        identifyDialogItem = unsorted
                                                    },
                                                    modifier = Modifier.testTag("ai_identify_${unsorted.item.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = AiSparkEmerald,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("AI Identify", color = AiSparkEmerald)
                                                }
                                                IconButton(
                                                    onClick = { onPlayMediaItem(unsorted.item.id) },
                                                    modifier = Modifier.testTag("play_unsorted_${unsorted.item.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PlayArrow,
                                                        contentDescription = "Play clip",
                                                        tint = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Library Source Quick Footer when empty or single item
            if (!uiState.isEmpty && uiState.scanFolders.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.scanFolders.size} connected folder${if (uiState.scanFolders.size == 1) "" else "s"} • Offline cached",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        TextButton(
                            onClick = onAddFolderClick,
                            modifier = Modifier.testTag("footer_add_folder_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CreateNewFolder,
                                contentDescription = null,
                                tint = FoxAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Add Folder", color = FoxAmber)
                        }
                    }
                }
            }
        }
    }

    identifyDialogItem?.let { target ->
        AlertDialog(
            onDismissRequest = { identifyDialogItem = null },
            containerColor = ObsidianElevated,
            title = {
                Text(
                    text = "AI Identify Video",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "File: ${target.primaryFile?.fileName ?: target.item.displayTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = manualHintText,
                        onValueChange = { manualHintText = it },
                        label = { Text("Optional movie/series hint") },
                        placeholder = { Text("e.g. Solo Leveling S02E01") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onIdentifyItemWithAi(target.item.id, manualHintText.ifBlank { null })
                        identifyDialogItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson)
                ) {
                    Text("Recognize with AI")
                }
            },
            dismissButton = {
                TextButton(onClick = { identifyDialogItem = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )
        if (count != null) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = FoxAmber
            )
        }
    }
}
