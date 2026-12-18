package com.example.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.example.ui.screens.CleanupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MovieDetailScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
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
    TopTab(FoxRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopTab(FoxRoute.Search, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
    TopTab(FoxRoute.Cleanup, "Cleanup", Icons.Filled.CleaningServices, Icons.Outlined.CleaningServices, "nav_cleanup"),
    TopTab(FoxRoute.Settings, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun FoxNavHost() {
    val navController = rememberNavController()
    val libraryViewModel: LibraryViewModel = viewModel()
    val homeUiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by libraryViewModel.searchQuery.collectAsStateWithLifecycle()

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(containerColor = ObsidianSurface) {
                        TOP_TABS.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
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
                                    val badgeCount = if (tab.route == FoxRoute.Cleanup) homeUiState.duplicateItems.size else 0
                                    if (badgeCount > 0) {
                                        BadgedBox(badge = {
                                            Badge(containerColor = NetflixCrimson) {
                                                Text("$badgeCount", color = Color.White)
                                            }
                                        }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = NetflixCrimson,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isTopLevel && useRail) {
                    NavigationRail(containerColor = ObsidianSurface) {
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
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = NetflixCrimson,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = FoxRoute.Home,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isTopLevel && !useRail) innerPadding.calculateBottomPadding() else 0.dp)
                ) {
                    composable<FoxRoute.Home> {
                        HomeScreen(
                            uiState = homeUiState,
                            onSelectFilter = libraryViewModel::setFilter,
                            onAddFolderClick = { folderPicker.launch(null) },
                            onPickVideosClick = { videoPicker.launch(arrayOf("video/*")) },
                            onRescanClick = libraryViewModel::rescanAll,
                            onDismissScanBanner = libraryViewModel::clearScanBanner,
                            onPlayMediaItem = { itemId ->
                                navController.navigate(FoxRoute.Player(mediaItemId = itemId))
                            },
                            onOpenMovieDetail = { itemId ->
                                navController.navigate(FoxRoute.MovieDetail(mediaItemId = itemId))
                            },
                            onOpenSeriesDetail = { seriesId ->
                                navController.navigate(FoxRoute.SeriesDetail(seriesId = seriesId))
                            },
                            onIdentifyItemWithAi = libraryViewModel::identifyItemWithAi,
                            onClearIdentifyState = libraryViewModel::clearIdentifyState
                        )
                    }

                    composable<FoxRoute.Search> {
                        SearchScreen(
                            uiState = homeUiState,
                            query = searchQuery,
                            onQueryChange = libraryViewModel::setSearchQuery,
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
                            onOverridePrimary = libraryViewModel::overridePrimaryVariant,
                            onDeleteVariant = libraryViewModel::deleteVariant,
                            onDuplicateModeChange = libraryViewModel::updateDuplicateMode
                        )
                    }

                    composable<FoxRoute.Settings> {
                        val settingsVm: SettingsViewModel = viewModel()
                        val settings by settingsVm.settings.collectAsStateWithLifecycle()
                        val folders by settingsVm.folders.collectAsStateWithLifecycle()
                        val statusMsg by settingsVm.statusMessage.collectAsStateWithLifecycle()

                        SettingsScreen(
                            settings = settings,
                            folders = folders,
                            statusMessage = statusMsg,
                            onDuplicateModeChange = settingsVm::setDuplicateMode,
                            onSaveTmdbKey = settingsVm::saveTmdbApiKey,
                            onToggleAiRecognition = settingsVm::setAiRecognitionEnabled,
                            onSubtitleFontChange = settingsVm::setSubtitleFont,
                            onSubtitleSizeChange = settingsVm::setSubtitleSize,
                            onSubtitleColorChange = settingsVm::setSubtitleColor,
                            onRefreshPosters = settingsVm::refreshAllPosters,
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
                        val nextEpId by playerVm.nextEpisodeId.collectAsStateWithLifecycle()
                        val settings by playerVm.settings.collectAsStateWithLifecycle()

                        LaunchedEffect(args.mediaItemId) {
                            playerVm.loadMediaItem(args.mediaItemId)
                        }

                        PlayerScreen(
                            mediaItem = mediaItem,
                            overrideFileUri = args.overrideFileUri,
                            nextEpisodeId = nextEpId,
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onPlayNextEpisode = { nextId ->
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
                            onUpdateSubtitleAlpha = playerVm::updateSubtitleBackdropAlpha
                        )
                    }
                }
            }
        }
    }
}
