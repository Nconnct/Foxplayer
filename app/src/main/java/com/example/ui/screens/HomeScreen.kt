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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.local.DuplicateDisplayMode
import com.example.data.local.MediaItemWithFiles
import com.example.data.remote.MediaServerType
import com.example.data.repository.ScanProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FluidGlassPillButton
import com.example.ui.components.FoxPlayLogoMark
import com.example.ui.components.FoxWordmark
import com.example.ui.components.PosterCard
import com.example.ui.theme.AiSparkEmerald
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.IdentifyUiState

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onFocusContent: (titleSeed: String?, artworkUrl: String?) -> Unit = { _, _ -> },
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

    var spotlightKey by remember { mutableStateOf<String?>(null) }
    var spotlightTitle by remember { mutableStateOf<String?>(null) }
    var spotlightUrl by remember { mutableStateOf<String?>(null) }

    val defaultAmbientPosterUrl = remember(uiState.continueWatching, uiState.series, uiState.movies) {
        uiState.continueWatching.firstOrNull()?.let { it.item.backdropUrl ?: it.item.posterUrl ?: it.series?.posterUrl }
            ?: uiState.series.firstOrNull()?.let { it.series.backdropUrl ?: it.series.posterUrl }
            ?: uiState.movies.firstOrNull()?.let { it.item.backdropUrl ?: it.item.posterUrl }
    }

    val showVersionPill = uiState.settings.duplicateMode == DuplicateDisplayMode.CLEAN_PILL

    val foxColors = FoxTheme.colors
    val palette = FoxTheme.mediaPalette

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.backdropDeep)
    ) {
        // PlayStation-OS blurry ambient background synced to currently focused content
        AmbientBlurryBackdrop(
            posterUrl = spotlightUrl ?: defaultAmbientPosterUrl,
            mediaPalette = palette
        )

        if (uiState.isEmpty) {
            // Setup / Empty Home Screen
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
            // PlayStation-OS Clean Blurry Populated Home Screen
            PopulatedBlurryHomeContent(
                uiState = uiState,
                showVersionPill = showVersionPill,
                focusedKey = spotlightKey,
                onFocusEntry = { key, title, artUrl ->
                    spotlightKey = key
                    spotlightTitle = title
                    spotlightUrl = artUrl
                    onFocusContent(title, artUrl)
                },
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

    // Centered Frosted Media Server Menu
    if (showServerTypeMenu) {
        Dialog(onDismissRequest = { showServerTypeMenu = false }) {
            FluidGlassCard(
                modifier = Modifier.widthIn(min = 240.dp, max = 300.dp),
                shape = RoundedCornerShape(20.dp),
                tintColor = foxColors.glassTintElevated,
                highlightAlpha = if (foxColors.isDark) 0.30f else 0.94f,
                blurRadius = 22.dp,
                enableRealBlur = true,
                elevation = if (foxColors.isDark) 14.dp else 8.dp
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
                                color = foxColors.textPrimary
                            )
                        }
                        if (idx < MediaServerType.entries.lastIndex) {
                            HorizontalDivider(color = foxColors.divider)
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
            containerColor = foxColors.dialogSurface,
            title = {
                Text(
                    text = "AI Identify Video",
                    style = MaterialTheme.typography.titleLarge,
                    color = foxColors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "File: ${target.primaryFile?.fileName ?: target.item.displayTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = foxColors.textSecondary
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
                    Text("Recognize with AI", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { identifyDialogItem = null }) {
                    Text("Cancel", color = foxColors.textSecondary)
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
    val foxColors = FoxTheme.colors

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
                        containerColor = foxColors.dialogSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Scan Local Folder", color = foxColors.textPrimary) },
                            onClick = { showMenu = false; onAddFolderClick() }
                        )
                        DropdownMenuItem(
                            text = { Text("Storage Cleanup", color = foxColors.textPrimary) },
                            onClick = { showMenu = false; onOpenCleanup() }
                        )
                    }
                }
            }
        }

        // Centered Welcome Hero + 3 Frosted Action Pills
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(bottom = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FoxPlayLogoMark(size = 90.dp, isCircular = false)

            Spacer(Modifier.height(22.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Welcome to  ",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = foxColors.textPrimary
                )
                FoxWordmark(showBadge = false, fontScale = 1.2f)
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Media center is empty, please add file source or media server and enjoy.",
                style = MaterialTheme.typography.bodyMedium,
                color = foxColors.textSecondary,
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
    FluidGlassPillButton(
        label = label,
        onClick = onClick,
        testTagName = testTag
    )
}

@Composable
private fun FrostedCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    FluidGlassCircleButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        testTagName = testTag
    )
}

@Composable
private fun PopulatedBlurryHomeContent(
    uiState: HomeUiState,
    showVersionPill: Boolean,
    focusedKey: String?,
    onFocusEntry: (key: String, title: String, artUrl: String?) -> Unit,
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
    val palette = FoxTheme.mediaPalette
    val foxColors = FoxTheme.colors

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

    // Active spotlight entry for PlayStation-OS hero showcase
    val activeSpotlight = remember(focusedKey, recentEntries, uiState.series, uiState.movies) {
        recentEntries.firstOrNull { it.key == focusedKey }
            ?: uiState.series.firstOrNull()?.let { RecentShelfEntry.SeriesEntry(it, it.series.createdAt) }
            ?: uiState.movies.firstOrNull()?.let { RecentShelfEntry.MovieEntry(it, it.item.id * 1000L) }
    }

    val seriesStats = remember(uiState.series) {
        uiState.series.associate { s ->
            val seasonsCount = s.episodes.map { it.item.season ?: 1 }.distinct().size
            val maxVars = s.episodes.maxOfOrNull { it.variantCount } ?: 1
            s.series.id to (seasonsCount to maxVars)
        }
    }

    val recentRowState = androidx.compose.foundation.lazy.rememberLazyListState()
    val seriesRowState = androidx.compose.foundation.lazy.rememberLazyListState()
    val moviesRowState = androidx.compose.foundation.lazy.rememberLazyListState()

    // Update PlayStation-OS ambient theme after horizontal shelf scrolling settles so flings stay 60-120fps
    LaunchedEffect(recentRowState, recentEntries) {
        var hasScrolled = false
        snapshotFlow { recentRowState.isScrollInProgress to recentRowState.firstVisibleItemIndex }
            .collectLatest { (scrolling, idx) ->
                if (scrolling) {
                    hasScrolled = true
                } else if (hasScrolled && idx in recentEntries.indices) {
                    delay(90L)
                    when (val entry = recentEntries[idx]) {
                        is RecentShelfEntry.SeriesEntry -> onFocusEntry(
                            entry.key,
                            entry.series.series.canonicalTitle,
                            entry.series.series.backdropUrl ?: entry.series.series.posterUrl
                        )
                        is RecentShelfEntry.MovieEntry -> onFocusEntry(
                            entry.key,
                            entry.movie.item.displayTitle,
                            entry.movie.item.backdropUrl ?: entry.movie.item.posterUrl
                        )
                    }
                }
            }
    }

    LaunchedEffect(seriesRowState, uiState.series) {
        var hasScrolled = false
        snapshotFlow { seriesRowState.isScrollInProgress to seriesRowState.firstVisibleItemIndex }
            .collectLatest { (scrolling, idx) ->
                if (scrolling) {
                    hasScrolled = true
                } else if (hasScrolled && idx in uiState.series.indices) {
                    delay(90L)
                    val s = uiState.series[idx]
                    onFocusEntry(
                        "rs_${s.series.id}",
                        s.series.canonicalTitle,
                        s.series.backdropUrl ?: s.series.posterUrl
                    )
                }
            }
    }

    LaunchedEffect(moviesRowState, uiState.movies) {
        var hasScrolled = false
        snapshotFlow { moviesRowState.isScrollInProgress to moviesRowState.firstVisibleItemIndex }
            .collectLatest { (scrolling, idx) ->
                if (scrolling) {
                    hasScrolled = true
                } else if (hasScrolled && idx in uiState.movies.indices) {
                    delay(90L)
                    val m = uiState.movies[idx]
                    onFocusEntry(
                        "rm_${m.item.id}",
                        m.item.displayTitle,
                        m.item.backdropUrl ?: m.item.posterUrl
                    )
                }
            }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Clean Top Floating Bar ([FoxPlay Logo + Files] ... [Search] [...])
        item(key = "home_top_bar", contentType = "top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FluidGlassCard(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenFiles)
                        .testTag("home_files_pill"),
                    shape = RoundedCornerShape(50),
                    tintColor = if (foxColors.isDark) palette.cardTint else foxColors.glassTintElevated,
                    accentGlow = palette.accentColor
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
                            color = foxColors.textPrimary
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
                            containerColor = if (foxColors.isDark) palette.backdropDeep else foxColors.dialogSurface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Storage / Server", color = foxColors.textPrimary) },
                                onClick = { onShowMoreMenu(false); onOpenAddStorage() }
                            )
                            DropdownMenuItem(
                                text = { Text("Rescan All Folders", color = foxColors.textPrimary) },
                                onClick = { onShowMoreMenu(false); onRescanClick() }
                            )
                            DropdownMenuItem(
                                text = { Text("Storage Cleanup", color = foxColors.textPrimary) },
                                onClick = { onShowMoreMenu(false); onOpenCleanup() }
                            )
                        }
                    }
                }
            }
        }

        // PlayStation-OS Featured Spotlight Card mirroring focused movie/series palette
        if (activeSpotlight != null) {
            item(key = "home_spotlight", contentType = "spotlight") {
                PlayStationSpotlightCard(
                    entry = activeSpotlight,
                    onPlay = {
                        when (activeSpotlight) {
                            is RecentShelfEntry.SeriesEntry -> {
                                val firstEp = activeSpotlight.series.episodes
                                    .sortedWith(compareBy({ it.item.season ?: 1 }, { it.item.episodeStart ?: 1 }))
                                    .firstOrNull()
                                if (firstEp != null) onPlayMediaItem(firstEp.item.id)
                                else onOpenSeriesDetail(activeSpotlight.series.series.id)
                            }
                            is RecentShelfEntry.MovieEntry -> onPlayMediaItem(activeSpotlight.movie.item.id)
                        }
                    },
                    onOpenDetail = {
                        when (activeSpotlight) {
                            is RecentShelfEntry.SeriesEntry -> onOpenSeriesDetail(activeSpotlight.series.series.id)
                            is RecentShelfEntry.MovieEntry -> onOpenMovieDetail(activeSpotlight.movie.item.id)
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Live Scan Progress Banner
        if (uiState.isScanning || uiState.scanProgress != null) {
            item(key = "home_scan_banner", contentType = "banner") {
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
            item(key = "home_identify_banner", contentType = "banner") {
                AiIdentifyBanner(
                    identifyState = uiState.identifyState,
                    onClear = onClearIdentifyState
                )
            }
        }

        // Continue Watching (if active)
        if (uiState.continueWatching.isNotEmpty()) {
            item(key = "shelf_continue_watching", contentType = "continue_shelf") {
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
                            progressAccent = palette.accentColor,
                            testTag = "continue_card_${media.item.id}",
                            onPlayClick = {
                                onFocusEntry(
                                    if (media.series != null) "rs_${media.series.id}" else "rm_${media.item.id}",
                                    media.series?.canonicalTitle ?: media.item.displayTitle,
                                    media.item.backdropUrl ?: media.item.posterUrl ?: media.series?.posterUrl
                                )
                                onPlayMediaItem(media.item.id)
                            }
                        )
                    }
                }
            }
        }

        // Recently Added (with PlayStation-OS horizontal scroll color sync)
        if (recentEntries.isNotEmpty()) {
            item(key = "shelf_recent", contentType = "poster_shelf") {
                CleanSectionHeader(
                    title = "Recently Added",
                    count = recentEntries.size,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    state = recentRowState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentEntries, key = { it.key }) { entry ->
                        when (entry) {
                            is RecentShelfEntry.SeriesEntry -> {
                                val s = entry.series
                                val (seasonsCount, maxVars) = seriesStats[s.series.id] ?: (1 to 1)
                                PosterCard(
                                    title = s.series.canonicalTitle,
                                    posterUrl = s.series.posterUrl,
                                    subtitle = "$seasonsCount Season${if (seasonsCount == 1) "" else "s"}",
                                    rating = s.series.rating,
                                    versionCount = maxVars,
                                    showVersionPill = showVersionPill,
                                    isSelected = focusedKey == entry.key,
                                    selectedAccent = palette.accentColor,
                                    cardWidth = 118.dp,
                                    testTag = "recent_series_${s.series.id}",
                                    onClick = {
                                        onFocusEntry(
                                            entry.key,
                                            s.series.canonicalTitle,
                                            s.series.backdropUrl ?: s.series.posterUrl
                                        )
                                        onOpenSeriesDetail(s.series.id)
                                    }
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
                                    isSelected = focusedKey == entry.key,
                                    selectedAccent = palette.accentColor,
                                    cardWidth = 118.dp,
                                    testTag = "recent_movie_${m.item.id}",
                                    onClick = {
                                        onFocusEntry(
                                            entry.key,
                                            m.item.displayTitle,
                                            m.item.backdropUrl ?: m.item.posterUrl
                                        )
                                        onOpenMovieDetail(m.item.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // TV Shows & Anime
        if (uiState.series.isNotEmpty()) {
            item(key = "shelf_series", contentType = "poster_shelf") {
                CleanSectionHeader(
                    title = "TV Shows",
                    count = uiState.series.size,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    state = seriesRowState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.series, key = { it.series.id }) { s ->
                        val (seasonsCount, maxVars) = seriesStats[s.series.id] ?: (1 to 1)
                        val key = "rs_${s.series.id}"
                        PosterCard(
                            title = s.series.canonicalTitle,
                            posterUrl = s.series.posterUrl,
                            subtitle = "$seasonsCount Season${if (seasonsCount == 1) "" else "s"}",
                            rating = s.series.rating,
                            versionCount = maxVars,
                            showVersionPill = showVersionPill,
                            isSelected = focusedKey == key,
                            selectedAccent = palette.accentColor,
                            cardWidth = 118.dp,
                            testTag = "series_poster_${s.series.id}",
                            onClick = {
                                onFocusEntry(
                                    key,
                                    s.series.canonicalTitle,
                                    s.series.backdropUrl ?: s.series.posterUrl
                                )
                                onOpenSeriesDetail(s.series.id)
                            }
                        )
                    }
                }
            }
        }

        // Movies
        if (uiState.movies.isNotEmpty()) {
            item(key = "shelf_movies", contentType = "poster_shelf") {
                CleanSectionHeader(
                    title = "Movies",
                    count = uiState.movies.size,
                    onAllClick = { onOpenSearch(null) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    state = moviesRowState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.movies, key = { it.item.id }) { m ->
                        val key = "rm_${m.item.id}"
                        PosterCard(
                            title = m.item.displayTitle,
                            posterUrl = m.item.posterUrl,
                            subtitle = m.item.year?.toString() ?: m.primaryFile?.resolutionTag,
                            rating = m.item.rating,
                            versionCount = m.variantCount,
                            showVersionPill = showVersionPill,
                            isSelected = focusedKey == key,
                            selectedAccent = palette.accentColor,
                            cardWidth = 118.dp,
                            testTag = "movie_poster_${m.item.id}",
                            onClick = {
                                onFocusEntry(
                                    key,
                                    m.item.displayTitle,
                                    m.item.backdropUrl ?: m.item.posterUrl
                                )
                                onOpenMovieDetail(m.item.id)
                            }
                        )
                    }
                }
            }
        }

        // Unwatched
        val totalUnwatched = unwatchedSeries.size + unwatchedMovies.size
        if (totalUnwatched > 0) {
            item(key = "shelf_unwatched", contentType = "poster_shelf") {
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
                        val (seasonsCount, maxVars) = seriesStats[s.series.id] ?: (1 to 1)
                        PosterCard(
                            title = s.series.canonicalTitle,
                            posterUrl = s.series.posterUrl,
                            subtitle = "$seasonsCount Season${if (seasonsCount == 1) "" else "s"}",
                            rating = s.series.rating,
                            versionCount = maxVars,
                            showVersionPill = showVersionPill,
                            cardWidth = 118.dp,
                            testTag = "unwatched_series_${s.series.id}",
                            onClick = {
                                onFocusEntry(
                                    "rs_${s.series.id}",
                                    s.series.canonicalTitle,
                                    s.series.backdropUrl ?: s.series.posterUrl
                                )
                                onOpenSeriesDetail(s.series.id)
                            }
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
                            onClick = {
                                onFocusEntry(
                                    "rm_${m.item.id}",
                                    m.item.displayTitle,
                                    m.item.backdropUrl ?: m.item.posterUrl
                                )
                                onOpenMovieDetail(m.item.id)
                            }
                        )
                    }
                }
            }
        }

        // Genres
        if (genresList.isNotEmpty()) {
            item(key = "shelf_genres", contentType = "genres_shelf") {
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
                        FluidGlassCard(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenSearch(genre) },
                            shape = RoundedCornerShape(14.dp),
                            tintColor = if (foxColors.isDark) palette.cardTint else foxColors.glassTint,
                            accentGlow = palette.accentColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = foxColors.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = foxColors.textSecondary,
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
            item(key = "shelf_unsorted", contentType = "unsorted_shelf") {
                val foxColors = FoxTheme.colors
                FluidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    accentGlow = foxColors.accentCoral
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
                                    color = foxColors.accentCoral
                                )
                                Text(
                                    text = "Clips safely isolated from series matching",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = foxColors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = if (unsortedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle unsorted shelf",
                                tint = foxColors.textPrimary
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
                                            .background(foxColors.cardSurface.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = unsorted.primaryFile?.fileName ?: unsorted.item.displayTitle,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = foxColors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = unsorted.primaryFile?.displayPath ?: "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = foxColors.textSecondary,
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
                                                    tint = foxColors.accentEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("AI", color = foxColors.accentEmerald)
                                            }
                                            IconButton(
                                                onClick = { onPlayMediaItem(unsorted.item.id) },
                                                modifier = Modifier.testTag("play_unsorted_${unsorted.item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Play clip",
                                                    tint = foxColors.textPrimary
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

@Composable
private fun PlayStationSpotlightCard(
    entry: RecentShelfEntry,
    onPlay: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FoxTheme.mediaPalette
    val title: String
    val artUrl: String?
    val rating: Double?
    val metaLine: String

    when (entry) {
        is RecentShelfEntry.SeriesEntry -> {
            val s = entry.series.series
            val epCount = entry.series.episodes.size
            title = s.canonicalTitle
            artUrl = s.backdropUrl ?: s.posterUrl
            rating = s.rating
            metaLine = listOfNotNull(
                s.year?.toString(),
                s.genres?.split(",")?.take(2)?.joinToString(" · ") { it.trim() },
                "$epCount Ep${if (epCount == 1) "" else "s"}"
            ).joinToString("  •  ")
        }
        is RecentShelfEntry.MovieEntry -> {
            val m = entry.movie
            title = m.item.displayTitle
            artUrl = m.item.backdropUrl ?: m.item.posterUrl
            rating = m.item.rating
            metaLine = listOfNotNull(
                m.item.year?.toString(),
                m.item.genres?.split(",")?.take(2)?.joinToString(" · ") { it.trim() },
                m.primaryFile?.resolutionTag
            ).joinToString("  •  ")
        }
    }

    val context = LocalContext.current
    val spotlightRequest = remember(artUrl, context) {
        artUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(900, 480)
                .precision(Precision.INEXACT)
                .build()
        }
    }

    FluidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .height(212.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("home_spotlight_card"),
        shape = RoundedCornerShape(22.dp),
        tintColor = palette.cardTint,
        accentGlow = palette.accentColor,
        highlightAlpha = 0.34f,
        elevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (spotlightRequest != null) {
                AsyncImage(
                    model = spotlightRequest,
                    contentDescription = "$title spotlight",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                com.example.ui.components.GeneratedCinemaPosterPlaceholder(title = title)
            }

            // Atmospheric palette gradient wash linking key art seamlessly to the OS background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.42f to palette.backdropSurface.copy(alpha = 0.56f),
                            1.0f to palette.backdropDeep.copy(alpha = 0.94f)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (rating != null && rating > 0.0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.accentColor.copy(alpha = 0.28f),
                            border = BorderStroke(0.8.dp, palette.accentColor.copy(alpha = 0.72f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = FoxAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = String.format(java.util.Locale.US, "%.1f", rating),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onPlay)
                            .testTag("home_spotlight_play"),
                        shape = RoundedCornerShape(50),
                        color = palette.pillFill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = palette.onPillFill,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Play",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.onPillFill
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenDetail),
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Details",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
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
    val foxColors = FoxTheme.colors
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
            color = foxColors.textPrimary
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
                color = foxColors.textSecondary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "View all $title",
                tint = foxColors.textSecondary,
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
    val foxColors = FoxTheme.colors
    FluidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        accentGlow = if (isScanning) NetflixCrimson else foxColors.accentEmerald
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
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = foxColors.accentEmerald, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = scanProgress?.stageLabel ?: "Scanning library…",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = foxColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isScanning) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss status", tint = foxColors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (isScanning && scanProgress != null && scanProgress.totalCount > 0) {
                LinearProgressIndicator(
                    progress = { scanProgress.processedCount.toFloat() / scanProgress.totalCount.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = NetflixCrimson,
                    trackColor = foxColors.divider
                )
            } else if (isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = NetflixCrimson, trackColor = foxColors.divider)
            }
            if (!scanProgress?.aiWarning.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = foxColors.accentCoral, modifier = Modifier.size(14.dp))
                    Text(text = scanProgress?.aiWarning.orEmpty(), style = MaterialTheme.typography.labelSmall, color = foxColors.accentCoral)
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
    val foxColors = FoxTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(10.dp),
        color = foxColors.dialogSurface,
        border = BorderStroke(
            0.8.dp,
            when (identifyState) {
                is IdentifyUiState.Error -> NetflixCrimson
                is IdentifyUiState.Success -> foxColors.accentEmerald
                else -> foxColors.accentCoral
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
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = foxColors.accentEmerald)
                        Text("Gemini AI is recognizing title & fetching poster…", style = MaterialTheme.typography.bodyMedium, color = foxColors.textPrimary)
                    }
                }
                is IdentifyUiState.Success -> {
                    Text(
                        text = "Identified: ${identifyState.resolvedTitle}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = foxColors.accentEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = foxColors.textSecondary)
                    }
                }
                is IdentifyUiState.Error -> {
                    Text(identifyState.message, style = MaterialTheme.typography.bodyMedium, color = NetflixCrimson, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = foxColors.textSecondary)
                    }
                }
                IdentifyUiState.Idle -> Unit
            }
        }
    }
}
