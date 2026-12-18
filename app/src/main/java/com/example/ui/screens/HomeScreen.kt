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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.MediaItemWithFiles
import com.example.data.remote.MediaServerType
import com.example.data.repository.ScanProgress
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.FoxPlayLogoMark
import com.example.ui.components.FoxWordmark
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

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onAddFolderClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onRescanClick: () -> Unit,
    onDismissScanBanner: () -> Unit,
    onOpenSearch: (String?) -> Unit,
    onOpenFiles: () -> Unit,
    onOpenAddStorage: () -> Unit,
    onOpenCleanup: () -> Unit,
    onPlayMediaItem: (Long) -> Unit,
    onOpenMovieDetail: (Long) -> Unit,
    onOpenSeriesDetail: (Long) -> Unit,
    onIdentifyItemWithAi: (Long, String?) -> Unit,
    onClearIdentifyState: () -> Unit,
    onConnectServer: (
        serverType: MediaServerType,
        name: String,
        url: String,
        username: String,
        secret: String,
        onComplete: (Result<ScanProgress>) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var unsortedExpanded by remember { mutableStateOf(false) }
    var identifyDialogItem by remember { mutableStateOf<MediaItemWithFiles?>(null) }
    var manualHintText by remember { mutableStateOf("") }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showServerTypeMenu by remember { mutableStateOf(false) }
    var pendingServerType by remember { mutableStateOf<MediaServerType?>(null) }

    val ambientPosterUrl = remember(uiState.continueWatching, uiState.series, uiState.movies) {
        uiState.continueWatching.firstOrNull()?.item?.posterUrl
            ?: uiState.series.firstOrNull()?.series?.posterUrl
            ?: uiState.movies.firstOrNull()?.item?.posterUrl
    }

    val showVersionPill = uiState.settings.duplicateMode == DuplicateDisplayMode.CLEAN_PILL

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Blurry ambient background behind both Setup & Populated Home screens
        AmbientBlurryBackdrop(posterUrl = ambientPosterUrl)

        if (uiState.isEmpty) {
            // Setup / Empty Home Screen (matches Screenshot 1)
            SetupEmptyHomeContent(
                isScanning = uiState.isScanning,
                scanProgress = uiState.scanProgress,
                onDismissScanBanner = onDismissScanBanner,
                onPickVideosClick = onPickVideosClick,
                onAddFileSourceClick = onOpenAddStorage,
                onAddMediaServerClick = { showServerTypeMenu = true },
                onOpenSearch = { onOpenSearch(null) },
                onOpenFiles = onOpenFiles,
                onOpenCleanup = onOpenCleanup,
                onAddFolderClick = onAddFolderClick
            )
        } else {
            // Clean Blurry Populated Home Screen (matches Screenshot 2)
            PopulatedBlurryHomeContent(
                uiState = uiState,
                showVersionPill = showVersionPill,
                unsortedExpanded = unsortedExpanded,
                onToggleUnsorted = { unsortedExpanded = !unsortedExpanded },
                showMoreMenu = showMoreMenu,
                onShowMoreMenu = { showMoreMenu = it },
                onOpenFiles = onOpenFiles,
                onOpenSearch = onOpenSearch,
                onOpenAddStorage = onOpenAddStorage,
                onOpenCleanup = onOpenCleanup,
                onRescanClick = onRescanClick,
                onDismissScanBanner = onDismissScanBanner,
                onPlayMediaItem = onPlayMediaItem,
                onOpenMovieDetail = onOpenMovieDetail,
                onOpenSeriesDetail = onOpenSeriesDetail,
                onOpenIdentifyDialog = {
                    manualHintText = ""
                    identifyDialogItem = it
                },
                onClearIdentifyState = onClearIdentifyState
            )
        }
    }

    // Centered Frosted Media Server Menu (Screenshot 3 style)
    if (showServerTypeMenu) {
        Dialog(onDismissRequest = { showServerTypeMenu = false }) {
            Surface(
                modifier = Modifier.widthIn(min = 240.dp, max = 300.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xEC2B2B31),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
                shadowElevation = 16.dp
            ) {
                Column {
                    MediaServerType.entries.forEachIndexed { idx, type ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showServerTypeMenu = false
                                    pendingServerType = type
                                }
                                .padding(horizontal = 20.dp, vertical = 15.dp)
                                .testTag("server_menu_${type.id.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                        if (idx < MediaServerType.entries.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        }
                    }
                }
            }
        }
    }

    pendingServerType?.let { serverType ->
        MediaServerConnectDialog(
            serverType = serverType,
            onDismiss = { pendingServerType = null },
            onConnect = { name, url, user, secret, done ->
                onConnectServer(serverType, name, url, user, secret) { res ->
                    done(res)
                    if (res.isSuccess) {
                        pendingServerType = null
                    }
                }
            }
        )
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
private fun SetupEmptyHomeContent(
    isScanning: Boolean,
    scanProgress: ScanProgress?,
    onDismissScanBanner: () -> Unit,
    onPickVideosClick: () -> Unit,
    onAddFileSourceClick: () -> Unit,
    onAddMediaServerClick: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenCleanup: () -> Unit,
    onAddFolderClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Top Floating Icons (Logo Left, Search & More Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onOpenFiles)
            ) {
                FoxPlayLogoMark(size = 42.dp, isCircular = true)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FrostedCircleIconButton(
                    icon = Icons.Filled.Search,
                    contentDescription = "Search",
                    testTag = "home_search_button",
                    onClick = onOpenSearch
                )
                Box {
                    FrostedCircleIconButton(
                        icon = Icons.Filled.MoreHoriz,
                        contentDescription = "More options",
                        testTag = "home_more_button",
                        onClick = { showMenu = true }
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = ObsidianElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Scan Local Folder", color = Color.White) },
                            onClick = { showMenu = false; onAddFolderClick() }
                        )
                        DropdownMenuItem(
                            text = { Text("Storage Cleanup", color = Color.White) },
                            onClick = { showMenu = false; onOpenCleanup() }
                        )
                    }
                }
            }
        }

        // Centered Welcome Hero + 3 Frosted Action Pills (Screenshot 1)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(bottom = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FoxPlayLogoMark(size = 86.dp, isCircular = false)

            Spacer(Modifier.height(22.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Welcome to  ",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                FoxWordmark(showBadge = false, fontScale = 1.2f)
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Media center is empty, please add file source or media server and enjoy.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            if (isScanning || scanProgress != null) {
                Spacer(Modifier.height(16.dp))
                ScanBannerCard(
                    isScanning = isScanning,
                    scanProgress = scanProgress,
                    onDismiss = onDismissScanBanner
                )
            }

            Spacer(Modifier.height(34.dp))

            FrostedSetupPillButton(
                label = "Pick Video Files",
                testTag = "pick_videos_button",
                onClick = onPickVideosClick
            )
            Spacer(Modifier.height(14.dp))
            FrostedSetupPillButton(
                label = "Add File Source",
                testTag = "add_folder_button",
                onClick = onAddFileSourceClick
            )
            Spacer(Modifier.height(14.dp))
            FrostedSetupPillButton(
                label = "Add Media Server",
                testTag = "add_server_button",
                onClick = onAddMediaServerClick
            )
        }
    }
}

@Composable
private fun FrostedSetupPillButton(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .widthIn(min = 240.dp, max = 280.dp)
            .fillMaxWidth(0.76f)
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = Color(0xBD3A3A3E),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}

@Composable
private fun FrostedCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = CircleShape,
        color = Color(0x9E2F2F35),
        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun PopulatedBlurryHomeContent(
    uiState: HomeUiState,
    showVersionPill: Boolean,
    unsortedExpanded: Boolean,
    onToggleUnsorted: () -> Unit,
    showMoreMenu: Boolean,
    onShowMoreMenu: (Boolean) -> Unit,
    onOpenFiles: () -> Unit,
    onOpenSearch: (String?) -> Unit,
    onOpenAddStorage: () -> Unit,
    onOpenCleanup: () -> Unit,
    onRescanClick: () -> Unit,
    onDismissScanBanner: () -> Unit,
    onPlayMediaItem: (Long) -> Unit,
    onOpenMovieDetail: (Long) -> Unit,
    onOpenSeriesDetail: (Long) -> Unit,
    onOpenIdentifyDialog: (MediaItemWithFiles) -> Unit,
    onClearIdentifyState: () -> Unit
) {
    // Combine recently added entries cleanly
    val recentEntries = remember(uiState.series, uiState.movies) {
        buildList {
            uiState.series.forEach { s ->
                add(RecentShelfEntry.SeriesEntry(s, s.series.createdAt))
            }
            uiState.movies.forEach { m ->
                add(RecentShelfEntry.MovieEntry(m, m.item.id * 1000L))
            }
        }.sortedByDescending { it.sortKey }
    }

    val unwatchedSeries = remember(uiState.series) {
        uiState.series.filter { s -> s.episodes.all { it.item.resumePositionMs < 5_000L } }
    }
    val unwatchedMovies = remember(uiState.movies) {
        uiState.movies.filter { it.item.resumePositionMs < 5_000L }
    }

    val genresList = remember(uiState.series, uiState.movies) {
        (uiState.series.mapNotNull { it.series.genres } + uiState.movies.mapNotNull { it.item.genres })
            .flatMap { it.split(",") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Clean Top Floating Bar (Screenshot 2: [FoxPlay Logo + Files] ... [Search] [...])
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenFiles)
                        .testTag("home_files_pill"),
                    shape = RoundedCornerShape(50),
                    color = Color(0x9E2F2F35),
                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(start = 5.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FoxPlayLogoMark(size = 32.dp, isCircular = true)
                        Text(
                            text = "Files",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FrostedCircleIconButton(
                        icon = Icons.Filled.Search,
                        contentDescription = "Search library",
                        testTag = "home_search_button",
                        onClick = { onOpenSearch(null) }
                    )
                    Box {
                        FrostedCircleIconButton(
                            icon = Icons.Filled.MoreHoriz,
                            contentDescription = "Library options",
                            testTag = "home_more_button",
                            onClick = { onShowMoreMenu(true) }
                        )
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { onShowMoreMenu(false) },
                            containerColor = ObsidianElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Storage / Server", color = Color.White) },
                                onClick = { onShowMoreMenu(false); onOpenAddStorage() }
                            )
                            DropdownMenuItem(
                                text = { Text("Rescan All Folders", color = Color.White) },
                                onClick = { onShowMoreMenu(false); onRescanClick() }
                            )
                            DropdownMenuItem(
                                text = { Text("Storage Cleanup", color = Color.White) },
                                onClick = { onShowMoreMenu(false); onOpenCleanup() }
                            )
                        }
                    }
                }
            }
        }

        // Live Scan Progress Banner
        if (uiState.isScanning || uiState.scanProgress != null) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ScanBannerCard(
                        isScanning = uiState.isScanning,
                        scanProgress = uiState.scanProgress,
                        onDismiss = onDismissScanBanner
                    )
                }
            }
        }

        // AI Identify Banner
        if (uiState.identifyState !is IdentifyUiState.Idle) {
            item {
                AiIdentifyBanner(
                    identifyState = uiState.identifyState,
                    onClear = onClearIdentifyState
                )
            }
        }

        // Continue Watching (if active)
        if (uiState.continueWatching.isNotEmpty()) {
            item {
                CleanSectionHeader(
                    title = stringResource(R.string.section_continue_watching),
                    count = uiState.continueWatching.size,
                    onAllClick = { onOpenSearch(null) }
                )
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

        // Recently Added (Screenshot 2)
        if (recentEntries.isNotEmpty()) {
            item {
                CleanSectionHeader(
                    title = "Recently Added",
                    count = recentEntries.size,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentEntries, key = { it.key }) { entry ->
                        when (entry) {
                            is RecentShelfEntry.SeriesEntry -> {
                                val s = entry.series
                                val seasonsCount = s.episodes.map { it.item.season ?: 1 }.distinct().size
                                val maxVars = s.episodes.maxOfOrNull { it.variantCount } ?: 1
                                PosterCard(
                                    title = s.series.canonicalTitle,
                                    posterUrl = s.series.posterUrl,
                                    subtitle = "$seasonsCount Season${if (seasonsCount == 1) "" else "s"}",
                                    rating = s.series.rating,
                                    versionCount = maxVars,
                                    showVersionPill = showVersionPill,
                                    cardWidth = 118.dp,
                                    testTag = "recent_series_${s.series.id}",
                                    onClick = { onOpenSeriesDetail(s.series.id) }
                                )
                            }
                            is RecentShelfEntry.MovieEntry -> {
                                val m = entry.movie
                                PosterCard(
                                    title = m.item.displayTitle,
                                    posterUrl = m.item.posterUrl,
                                    subtitle = m.item.year?.toString() ?: m.primaryFile?.resolutionTag,
                                    rating = m.item.rating,
                                    versionCount = m.variantCount,
                                    showVersionPill = showVersionPill,
                                    cardWidth = 118.dp,
                                    testTag = "recent_movie_${m.item.id}",
                                    onClick = { onOpenMovieDetail(m.item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // TV Shows & Anime (Screenshot 2)
        if (uiState.series.isNotEmpty()) {
            item {
                CleanSectionHeader(
                    title = "TV Shows",
                    count = uiState.series.size,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.series, key = { it.series.id }) { s ->
                        val seasonsCount = s.episodes.map { it.item.season ?: 1 }.distinct().size
                        val maxVars = s.episodes.maxOfOrNull { it.variantCount } ?: 1
                        PosterCard(
                            title = s.series.canonicalTitle,
                            posterUrl = s.series.posterUrl,
                            subtitle = "$seasonsCount Season${if (seasonsCount == 1) "" else "s"}",
                            rating = s.series.rating,
                            versionCount = maxVars,
                            showVersionPill = showVersionPill,
                            cardWidth = 118.dp,
                            testTag = "series_poster_${s.series.id}",
                            onClick = { onOpenSeriesDetail(s.series.id) }
                        )
                    }
                }
            }
        }

        // Movies
        if (uiState.movies.isNotEmpty()) {
            item {
                CleanSectionHeader(
                    title = "Movies",
                    count = uiState.movies.size,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.movies, key = { it.item.id }) { m ->
                        PosterCard(
                            title = m.item.displayTitle,
                            posterUrl = m.item.posterUrl,
                            subtitle = m.item.year?.toString() ?: m.primaryFile?.resolutionTag,
                            rating = m.item.rating,
                            versionCount = m.variantCount,
                            showVersionPill = showVersionPill,
                            cardWidth = 118.dp,
                            testTag = "movie_poster_${m.item.id}",
                            onClick = { onOpenMovieDetail(m.item.id) }
                        )
                    }
                }
            }
        }

        // Unwatched (Screenshot 2)
        val totalUnwatched = unwatchedSeries.size + unwatchedMovies.size
        if (totalUnwatched > 0) {
            item {
                CleanSectionHeader(
                    title = "Unwatched",
                    count = totalUnwatched,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(unwatchedSeries, key = { "uw_s_${it.series.id}" }) { s ->
                        val seasonsCount = s.episodes.map { it.item.season ?: 1 }.distinct().size
                        PosterCard(
                            title = s.series.canonicalTitle,
                            posterUrl = s.series.posterUrl,
                            subtitle = "$seasonsCount Season${if (seasonsCount == 1) "" else "s"}",
                            rating = s.series.rating,
                            versionCount = s.episodes.maxOfOrNull { it.variantCount } ?: 1,
                            showVersionPill = showVersionPill,
                            cardWidth = 118.dp,
                            testTag = "unwatched_series_${s.series.id}",
                            onClick = { onOpenSeriesDetail(s.series.id) }
                        )
                    }
                    items(unwatchedMovies, key = { "uw_m_${it.item.id}" }) { m ->
                        PosterCard(
                            title = m.item.displayTitle,
                            posterUrl = m.item.posterUrl,
                            subtitle = m.item.year?.toString() ?: m.primaryFile?.resolutionTag,
                            rating = m.item.rating,
                            versionCount = m.variantCount,
                            showVersionPill = showVersionPill,
                            cardWidth = 118.dp,
                            testTag = "unwatched_movie_${m.item.id}",
                            onClick = { onOpenMovieDetail(m.item.id) }
                        )
                    }
                }
            }
        }

        // Genres (Screenshot 2 bottom)
        if (genresList.isNotEmpty()) {
            item {
                CleanSectionHeader(
                    title = "Genres",
                    count = genresList.size,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(genresList, key = { it }) { genre ->
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenSearch(genre) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x9E2B2B32),
                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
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
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xB81E1E24),
                    border = BorderStroke(0.8.dp, BorderHairline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onToggleUnsorted)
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
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = { onOpenIdentifyDialog(unsorted) },
                                                modifier = Modifier.testTag("ai_identify_${unsorted.item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = AiSparkEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("AI", color = AiSparkEmerald)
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
    }
}

private sealed interface RecentShelfEntry {
    val key: String
    val sortKey: Long

    data class SeriesEntry(val series: com.example.data.local.SeriesWithItems, override val sortKey: Long) : RecentShelfEntry {
        override val key: String = "rs_${series.series.id}"
    }

    data class MovieEntry(val movie: MediaItemWithFiles, override val sortKey: Long) : RecentShelfEntry {
        override val key: String = "rm_${movie.item.id}"
    }
}

@Composable
private fun CleanSectionHeader(
    title: String,
    count: Int,
    onAllClick: () -> Unit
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
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAllClick)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "All · $count",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "View all $title",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ScanBannerCard(
    isScanning: Boolean,
    scanProgress: ScanProgress?,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xCC222228),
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
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NetflixCrimson)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AiSparkEmerald, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = scanProgress?.stageLabel ?: "Scanning library…",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isScanning) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss status", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (isScanning && scanProgress != null && scanProgress.totalCount > 0) {
                LinearProgressIndicator(
                    progress = { scanProgress.processedCount.toFloat() / scanProgress.totalCount.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = NetflixCrimson,
                    trackColor = ObsidianSurface
                )
            } else if (isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NetflixCrimson, trackColor = ObsidianSurface)
            }
            if (!scanProgress?.aiWarning.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(14.dp))
                    Text(text = scanProgress?.aiWarning.orEmpty(), style = MaterialTheme.typography.labelSmall, color = FoxAmber)
                }
            }
        }
    }
}

@Composable
private fun AiIdentifyBanner(
    identifyState: IdentifyUiState,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(10.dp),
        color = ObsidianElevated,
        border = BorderStroke(
            0.8.dp,
            when (identifyState) {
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
            when (identifyState) {
                is IdentifyUiState.Identifying -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AiSparkEmerald)
                        Text("Gemini AI is recognizing title & fetching poster…", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
                is IdentifyUiState.Success -> {
                    Text(
                        text = "Identified: ${identifyState.resolvedTitle}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AiSparkEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
                is IdentifyUiState.Error -> {
                    Text(identifyState.message, style = MaterialTheme.typography.bodyMedium, color = NetflixCrimson, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
                IdentifyUiState.Idle -> Unit
            }
        }
    }
}
