package com.example.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import com.example.data.scanner.VideoFormatCatalog
import com.example.ui.components.FluidGlassCard
import com.example.ui.screens.AddStorageScreen
import com.example.ui.screens.CleanupScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MovieDetailScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.LocalDynamicMediaPalette
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.rememberAnimatedMediaPalette
import com.example.ui.viewmodel.DetailViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.PlayerViewModel
import com.example.ui.viewmodel.SettingsViewModel

private data class TopTab(
    val route: FoxRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_TABS = listOf(
    TopTab(FoxRoute.Home, "Home", Icons.Filled.PlayArrow, Icons.Outlined.PlayArrow, "nav_home"),
    TopTab(FoxRoute.Files, "Files", Icons.Filled.Folder, Icons.Outlined.Folder, "nav_files"),
    TopTab(FoxRoute.Servers, "Servers", Icons.Filled.Dns, Icons.Outlined.Dns, "nav_servers"),
    TopTab(FoxRoute.Settings, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun FoxNavHost() {
    val navController = rememberNavController()
    val libraryViewModel: LibraryViewModel = viewModel()
    val homeUiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by libraryViewModel.searchQuery.collectAsStateWithLifecycle()

    // Focused content drives PlayStation-OS-style app-wide dynamic palette
    var focusedMediaUrl by remember { mutableStateOf<String?>(null) }
    var focusedTitleSeed by remember { mutableStateOf<String?>(null) }

    val defaultLibraryUrl = remember(homeUiState.continueWatching, homeUiState.series, homeUiState.movies) {
        homeUiState.continueWatching.firstOrNull()?.let { it.item.backdropUrl ?: it.item.posterUrl ?: it.series?.posterUrl }
            ?: homeUiState.series.firstOrNull()?.let { it.series.backdropUrl ?: it.series.posterUrl }
            ?: homeUiState.movies.firstOrNull()?.let { it.item.backdropUrl ?: it.item.posterUrl }
    }
    val defaultTitleSeed = remember(homeUiState.continueWatching, homeUiState.series, homeUiState.movies) {
        homeUiState.continueWatching.firstOrNull()?.let { it.series?.canonicalTitle ?: it.item.displayTitle }
            ?: homeUiState.series.firstOrNull()?.series?.canonicalTitle
            ?: homeUiState.movies.firstOrNull()?.item?.displayTitle
    }

    val activePalette = rememberAnimatedMediaPalette(
        imageUrl = focusedMediaUrl ?: defaultLibraryUrl,
        titleSeed = focusedTitleSeed ?: defaultTitleSeed
    )

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            libraryViewModel.scanFolder(treeUri)
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            libraryViewModel.importPickedVideos(uris)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val isTopLevel = TOP_TABS.any { tab ->
        currentDest?.hasRoute(tab.route::class) == true
    }

    CompositionLocalProvider(LocalDynamicMediaPalette provides activePalette) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isTopLevel && useRail) {
                        val foxColors = FoxTheme.colors
                        val palette = FoxTheme.mediaPalette
                        NavigationRail(containerColor = palette.backdropDeep) {
                            TOP_TABS.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = palette.onPillFill,
                                        selectedTextColor = foxColors.textPrimary,
                                        indicatorColor = palette.accentColor,
                                        unselectedIconColor = foxColors.textSecondary,
                                        unselectedTextColor = foxColors.textSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = FoxRoute.Home,
                        enterTransition = { fadeIn(animationSpec = tween(190)) },
                        exitTransition = { fadeOut(animationSpec = tween(150)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(190)) },
                        popExitTransition = { fadeOut(animationSpec = tween(150)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        composable<FoxRoute.Home> {
                            HomeScreen(
                                uiState = homeUiState,
                                onFocusContent = { titleSeed, artworkUrl ->
                                    if (!titleSeed.isNullOrBlank() || !artworkUrl.isNullOrBlank()) {
                                        focusedTitleSeed = titleSeed
                                        focusedMediaUrl = artworkUrl
                                    }
                                },
                                onAddFolderClick = { folderPicker.launch(null) },
                                onPickVideosClick = { videoPicker.launch(VideoFormatCatalog.PICKER_MIME_TYPES) },
                                onRescanClick = libraryViewModel::rescanAll,
                                onDismissScanBanner = libraryViewModel::clearScanBanner,
                                onOpenSearch = { initialQ ->
                                    libraryViewModel.setSearchQuery(initialQ.orEmpty())
                                    navController.navigate(FoxRoute.Search(initialQ))
                                },
                                onOpenFiles = {
                                    navController.navigate(FoxRoute.Files) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenAddStorage = { navController.navigate(FoxRoute.AddStorage) },
                                onOpenCleanup = { navController.navigate(FoxRoute.Cleanup) },
                                onPlayMediaItem = { itemId ->
                                    navController.navigate(FoxRoute.Player(mediaItemId = itemId))
                                },
                                onOpenMovieDetail = { itemId ->
                                    homeUiState.movies.firstOrNull { it.item.id == itemId }?.let { m ->
                                        focusedTitleSeed = m.item.displayTitle
                                        focusedMediaUrl = m.item.backdropUrl ?: m.item.posterUrl
                                    }
                                    navController.navigate(FoxRoute.MovieDetail(mediaItemId = itemId))
                                },
                                onOpenSeriesDetail = { seriesId ->
                                    homeUiState.series.firstOrNull { it.series.id == seriesId }?.let { s ->
                                        focusedTitleSeed = s.series.canonicalTitle
                                        focusedMediaUrl = s.series.backdropUrl ?: s.series.posterUrl
                                    }
                                    navController.navigate(FoxRoute.SeriesDetail(seriesId = seriesId))
                                },
                                onIdentifyItemWithAi = libraryViewModel::identifyItemWithAi,
                                onClearIdentifyState = libraryViewModel::clearIdentifyState,
                                onConnectServer = libraryViewModel::addAndSyncMediaServer
                            )
                        }

                    composable<FoxRoute.Files> {
                        FilesScreen(
                            uiState = homeUiState,
                            onAddStorageClick = { navController.navigate(FoxRoute.AddStorage) },
                            onAddFolderClick = { folderPicker.launch(null) },
                            onPickVideosClick = { videoPicker.launch(VideoFormatCatalog.PICKER_MIME_TYPES) },
                            onRescanAllClick = libraryViewModel::rescanAll,
                            onRemoveFolder = libraryViewModel::removeFolder,
                            onOpenCleanup = { navController.navigate(FoxRoute.Cleanup) },
                            onOpenSearch = { initialQ ->
                                libraryViewModel.setSearchQuery(initialQ.orEmpty())
                                navController.navigate(FoxRoute.Search(initialQ))
                            }
                        )
                    }

                    composable<FoxRoute.Servers> {
                        ServersScreen(
                            uiState = homeUiState,
                            onSyncServer = libraryViewModel::syncMediaServer,
                            onRemoveServer = libraryViewModel::removeMediaServer,
                            onConnectServer = libraryViewModel::addAndSyncMediaServer
                        )
                    }

                    composable<FoxRoute.AddStorage> {
                        AddStorageScreen(
                            onBack = { navController.popBackStack() },
                            onAddFolderClick = { folderPicker.launch(null) },
                            onPickVideosClick = { videoPicker.launch(VideoFormatCatalog.PICKER_MIME_TYPES) },
                            onConnectServer = libraryViewModel::addAndSyncMediaServer
                        )
                    }

                    composable<FoxRoute.Search> { backStackEntry ->
                        val args = backStackEntry.toRoute<FoxRoute.Search>()
                        LaunchedEffect(args.initialQuery) {
                            if (args.initialQuery != null) {
                                libraryViewModel.setSearchQuery(args.initialQuery)
                            }
                        }
                        SearchScreen(
                            uiState = homeUiState,
                            query = searchQuery,
                            onQueryChange = libraryViewModel::setSearchQuery,
                            onBack = { navController.popBackStack() },
                            onOpenMovieDetail = { itemId ->
                                navController.navigate(FoxRoute.MovieDetail(mediaItemId = itemId))
                            },
                            onOpenSeriesDetail = { seriesId ->
                                navController.navigate(FoxRoute.SeriesDetail(seriesId = seriesId))
                            }
                        )
                    }

                    composable<FoxRoute.Cleanup> {
                        CleanupScreen(
                            uiState = homeUiState,
                            onBack = { navController.popBackStack() },
                            onOverridePrimary = libraryViewModel::overridePrimaryVariant,
                            onDeleteVariant = libraryViewModel::deleteVariant,
                            onDuplicateModeChange = libraryViewModel::updateDuplicateMode
                        )
                    }

                    composable<FoxRoute.Settings> {
                        val settingsVm: SettingsViewModel = viewModel()
                        val settings by settingsVm.settings.collectAsStateWithLifecycle()
                        val folders by settingsVm.folders.collectAsStateWithLifecycle()
                        val servers by settingsVm.servers.collectAsStateWithLifecycle()
                        val statusMsg by settingsVm.statusMessage.collectAsStateWithLifecycle()

                        SettingsScreen(
                            settings = settings,
                            folders = folders,
                            servers = servers,
                            duplicateCount = homeUiState.duplicateItems.size,
                            statusMessage = statusMsg,
                            onThemeModeChange = settingsVm::setThemeMode,
                            onDuplicateModeChange = settingsVm::setDuplicateMode,
                            onSaveTmdbKey = settingsVm::saveTmdbApiKey,
                            onToggleAiRecognition = settingsVm::setAiRecognitionEnabled,
                            onSubtitleFontChange = settingsVm::setSubtitleFont,
                            onSubtitleSizeChange = settingsVm::setSubtitleSize,
                            onSubtitleColorChange = settingsVm::setSubtitleColor,
                            onSubtitleBackdropAlphaChange = settingsVm::setSubtitleBackdropAlpha,
                            onDefaultSpeedChange = settingsVm::setDefaultPlaybackSpeed,
                            onToggleGestures = settingsVm::setGesturesEnabled,
                            onToggleClockBattery = settingsVm::setShowPlayerClockBattery,
                            onDefaultAspectChange = settingsVm::setDefaultAspectMode,
                            onHoldSpeedChange = settingsVm::setHoldPlaybackSpeed,
                            onSeekStepChange = settingsVm::setDoubleTapSeekSeconds,
                            onToggleAutoNext = settingsVm::setAutoPlayNextEpisode,
                            onDecoderModeChange = settingsVm::setDecoderMode,
                            onHardwareAccelerationChange = settingsVm::setHardwareAccelerationEnabled,
                            onPictureQualityChange = settingsVm::setPictureQualityMode,
                            onPictureColorProfileChange = settingsVm::setPictureColorProfile,
                            onVolumeBoostChange = settingsVm::setVolumeBoostPercent,
                            onEqualizerEnabledChange = settingsVm::setEqualizerEnabled,
                            onEqualizerPresetChange = settingsVm::setEqualizerPreset,
                            onRefreshPosters = settingsVm::refreshAllPosters,
                            onClearMatchCache = settingsVm::clearMatchCache,
                            onOpenCleanup = { navController.navigate(FoxRoute.Cleanup) },
                            onOpenAddStorage = { navController.navigate(FoxRoute.AddStorage) },
                            onAddFolderClick = { folderPicker.launch(null) },
                            onRemoveFolder = settingsVm::removeFolder,
                            onClearStatus = settingsVm::clearStatus
                        )
                    }

                    composable<FoxRoute.MovieDetail> { backStackEntry ->
                        val args = backStackEntry.toRoute<FoxRoute.MovieDetail>()
                        val detailVm: DetailViewModel = viewModel()
                        LaunchedEffect(args.mediaItemId) {
                            detailVm.setMovieId(args.mediaItemId)
                        }
                        val movie by detailVm.movieState.collectAsStateWithLifecycle()
                        val settings by detailVm.settings.collectAsStateWithLifecycle()
                        val aiState by detailVm.aiActionState.collectAsStateWithLifecycle()
                        val favKey = movie?.item?.canonicalKey.orEmpty()

                        MovieDetailScreen(
                            movie = movie,
                            aiState = aiState,
                            isFavorite = favKey.isNotBlank() && favKey in settings.favoriteKeys,
                            isInWatchlist = favKey.isNotBlank() && favKey in settings.watchlistKeys,
                            onBack = { navController.popBackStack() },
                            onPlay = { id, fileUri ->
                                navController.navigate(FoxRoute.Player(mediaItemId = id, overrideFileUri = fileUri))
                            },
                            onSelectPrimary = detailVm::selectPrimaryVariant,
                            onToggleFavorite = detailVm::toggleFavorite,
                            onToggleWatchlist = detailVm::toggleWatchlist,
                            onReIdentifyAi = detailVm::reIdentifyWithAi,
                            onClearAiState = detailVm::clearAiActionState
                        )
                    }

                    composable<FoxRoute.SeriesDetail> { backStackEntry ->
                        val args = backStackEntry.toRoute<FoxRoute.SeriesDetail>()
                        val detailVm: DetailViewModel = viewModel()
                        LaunchedEffect(args.seriesId) {
                            detailVm.setSeriesId(args.seriesId)
                        }
                        val series by detailVm.seriesState.collectAsStateWithLifecycle()
                        val settings by detailVm.settings.collectAsStateWithLifecycle()
                        val aiState by detailVm.aiActionState.collectAsStateWithLifecycle()
                        val favKey = series?.series?.slug?.let { "series:$it" }.orEmpty()

                        SeriesDetailScreen(
                            seriesWithItems = series,
                            aiState = aiState,
                            isFavorite = favKey.isNotBlank() && favKey in settings.favoriteKeys,
                            isInWatchlist = favKey.isNotBlank() && favKey in settings.watchlistKeys,
                            onBack = { navController.popBackStack() },
                            onPlayEpisode = { id, fileUri ->
                                navController.navigate(FoxRoute.Player(mediaItemId = id, overrideFileUri = fileUri))
                            },
                            onSelectPrimary = detailVm::selectPrimaryVariant,
                            onToggleFavorite = detailVm::toggleFavorite,
                            onToggleWatchlist = detailVm::toggleWatchlist,
                            onReIdentifyAi = detailVm::reIdentifyWithAi,
                            onClearAiState = detailVm::clearAiActionState
                        )
                    }

                    composable<FoxRoute.Player> { backStackEntry ->
                        val args = backStackEntry.toRoute<FoxRoute.Player>()
                        val playerVm: PlayerViewModel = viewModel()
                        val mediaItem by playerVm.mediaItem.collectAsStateWithLifecycle()
                        val prevEpId by playerVm.prevEpisodeId.collectAsStateWithLifecycle()
                        val nextEpId by playerVm.nextEpisodeId.collectAsStateWithLifecycle()
                        val seriesEps by playerVm.seriesEpisodes.collectAsStateWithLifecycle()
                        val authHeaders by playerVm.authHeaders.collectAsStateWithLifecycle()
                        val settings by playerVm.settings.collectAsStateWithLifecycle()

                        LaunchedEffect(args.mediaItemId, args.overrideFileUri) {
                            playerVm.loadMediaItem(args.mediaItemId, args.overrideFileUri)
                        }

                        PlayerScreen(
                            mediaItem = mediaItem,
                            overrideFileUri = args.overrideFileUri,
                            prevEpisodeId = prevEpId,
                            nextEpisodeId = nextEpId,
                            seriesEpisodes = seriesEps,
                            authHeaders = authHeaders,
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onPlayEpisodeId = { nextId ->
                                navController.navigate(FoxRoute.Player(mediaItemId = nextId)) {
                                    popUpTo(FoxRoute.Player(args.mediaItemId, args.overrideFileUri)) {
                                        inclusive = true
                                    }
                                }
                            },
                            onSaveProgress = playerVm::saveProgress,
                            onUpdateSubtitleFont = playerVm::updateSubtitleFont,
                            onUpdateSubtitleSize = playerVm::updateSubtitleSize,
                            onUpdateSubtitleColor = playerVm::updateSubtitleColor,
                            onUpdateSubtitleAlpha = playerVm::updateSubtitleBackdropAlpha,
                            onUpdateHoldSpeed = playerVm::updateHoldPlaybackSpeed,
                            onUpdateSeekStepSeconds = playerVm::updateDoubleTapSeekSeconds,
                            onUpdateAutoNext = playerVm::updateAutoPlayNextEpisode,
                            onUpdateDecoderMode = playerVm::updateDecoderMode,
                            onUpdateHardwareAcceleration = playerVm::updateHardwareAcceleration,
                            onUpdatePictureQualityMode = playerVm::updatePictureQualityMode,
                            onUpdatePictureColorProfile = playerVm::updatePictureColorProfile,
                            onUpdateVolumeBoostPercent = playerVm::updateVolumeBoostPercent,
                            onUpdateEqualizerEnabled = playerVm::updateEqualizerEnabled,
                            onUpdateEqualizerPreset = playerVm::updateEqualizerPreset,
                            onUpdateEqualizerBand = playerVm::updateEqualizerBand
                        )
                    }
                }
            }

            // Floating Frosted Pill Bottom Navigation Bar (matching Screenshots 1, 2, 3, 5)
            if (isTopLevel && !useRail) {
                FloatingPillBottomBar(
                    currentDest = currentDest,
                    duplicateBadgeCount = homeUiState.duplicateItems.size,
                    onSelectTab = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }
        }
    }
}

@Composable
private fun FloatingPillBottomBar(
    currentDest: androidx.navigation.NavDestination?,
    duplicateBadgeCount: Int,
    onSelectTab: (TopTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val palette = FoxTheme.mediaPalette
    FluidGlassCard(
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .height(66.dp),
        shape = RoundedCornerShape(33.dp),
        tintColor = if (foxColors.isDark) palette.backdropDeep.copy(alpha = 0.86f) else foxColors.navDockTint,
        accentGlow = palette.accentColor,
        highlightAlpha = if (foxColors.isDark) 0.30f else 0.94f,
        blurRadius = 22.dp,
        enableRealBlur = true,
        elevation = if (foxColors.isDark) 12.dp else 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TOP_TABS.forEach { tab ->
                val selected = currentDest?.hasRoute(tab.route::class) == true
                val tint by animateColorAsState(
                    targetValue = when {
                        selected && foxColors.isDark -> Color.White
                        selected -> palette.accentColor
                        else -> foxColors.textSecondary
                    },
                    label = "tab_tint"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (selected) {
                        if (foxColors.isDark) palette.accentColor.copy(alpha = 0.22f)
                        else palette.accentColor.copy(alpha = 0.14f)
                    } else Color.Transparent,
                    label = "tab_pill_bg"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(26.dp))
                        .background(pillBg)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 5.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val badgeCount = if (tab.route == FoxRoute.Files) duplicateBadgeCount else 0
                    if (badgeCount > 0) {
                        BadgedBox(badge = {
                            Badge(containerColor = NetflixCrimson) {
                                Text("$badgeCount", color = Color.White)
                            }
                        }) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = tint
                    )
                }
            }
        }
    }
}
