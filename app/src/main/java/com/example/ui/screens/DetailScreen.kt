package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.local.MediaFileEntity
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.SeriesWithItems
import com.example.ui.components.AiMatchPill
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.GeneratedCinemaPosterPlaceholder
import com.example.ui.components.QualityBadgePill
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.LocalDynamicMediaPalette
import com.example.ui.theme.rememberAnimatedMediaPalette
import com.example.ui.viewmodel.IdentifyUiState
import java.util.Locale

@Composable
fun MovieDetailScreen(
    movie: MediaItemWithFiles?,
    aiState: IdentifyUiState,
    isFavorite: Boolean,
    isInWatchlist: Boolean,
    onBack: () -> Unit,
    onPlay: (Long, String?) -> Unit,
    onSelectPrimary: (String, Long, MediaFileEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onReIdentifyAi: (Long, String?) -> Unit,
    onClearAiState: () -> Unit
) {
    val foxColors = FoxTheme.colors
    if (movie == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(foxColors.backdropBase),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NetflixCrimson)
        }
        return
    }

    val heroArtUrl = movie.item.backdropUrl ?: movie.item.posterUrl
    val titlePalette = rememberAnimatedMediaPalette(
        imageUrl = heroArtUrl,
        titleSeed = movie.item.displayTitle,
        isDark = foxColors.isDark
    )

    var showHintDialog by remember { mutableStateOf(false) }
    var overviewExpanded by remember { mutableStateOf(false) }
    val primary = movie.primaryFile
    val favKey = movie.item.canonicalKey

    val durationText = movie.item.durationMs.takeIf { it > 0L }?.let { "${it / 60_000L}m" }
    val sizeText = primary?.fileSizeBytes?.takeIf { it > 0L }?.let { formatBytes(it) }
    val resText = primary?.resolutionTag

    CompositionLocalProvider(LocalDynamicMediaPalette provides titlePalette) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(titlePalette.backdropSurface),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            item(key = "movie_hero", contentType = "hero") {
                CinematicDetailHero(
                    title = movie.item.displayTitle,
                    backdropUrl = heroArtUrl,
                    backdropSurface = titlePalette.backdropSurface,
                    rating = movie.item.rating,
                    releaseDateOrYear = movie.item.releaseDate ?: movie.item.year?.toString(),
                    country = movie.item.country,
                    genres = movie.item.genres,
                    certificationBadge = movie.item.certification ?: "MOVIE",
                    subMetaItems = listOfNotNull(durationText, sizeText, resText, primary?.codecTag),
                    onBack = onBack,
                    onMoreClick = { showHintDialog = true }
                )
            }

            item(key = "movie_body", contentType = "body") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ResumeProgressPillButton(
                        resumePositionMs = movie.item.resumePositionMs,
                        durationMs = movie.item.durationMs,
                        pillFill = titlePalette.pillFill,
                        onPillFill = titlePalette.onPillFill,
                        onClick = { onPlay(movie.item.id, primary?.sourcePath) },
                        modifier = Modifier.testTag("detail_play_button")
                    )

                    ActionIconRow(
                        isFavorite = isFavorite,
                        isInWatchlist = isInWatchlist,
                        accentColor = titlePalette.accentColor,
                        onToggleFavorite = { onToggleFavorite(favKey) },
                        onToggleWatchlist = { onToggleWatchlist(favKey) },
                        onAiMatch = { showHintDialog = true }
                    )

                    AiIdentifyStatusCard(aiState = aiState, onDismiss = onClearAiState)

                    if (!movie.item.overview.isNullOrBlank()) {
                        Text(
                            text = movie.item.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.textPrimary.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                            maxLines = if (overviewExpanded) 12 else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { overviewExpanded = !overviewExpanded }
                        )
                    }

                    RatingAndBadgeStrip(
                        rating = movie.item.rating,
                        isAiRecognized = movie.item.aiRecognized,
                        accentColor = titlePalette.accentColor,
                        qualityTags = listOfNotNull(primary?.dynamicRangeTag, primary?.codecTag, primary?.sourceTag)
                    )

                    if (movie.files.isNotEmpty()) {
                        SourcePillRow(
                            files = movie.files,
                            pillBg = titlePalette.backdropDeep,
                            accentGlow = titlePalette.accentColor,
                            onSelectSource = { file ->
                                onSelectPrimary(movie.item.canonicalKey, movie.item.id, file)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showHintDialog) {
        AiHintDialog(
            initialHint = movie.item.displayTitle,
            onDismiss = { showHintDialog = false },
            onConfirm = { hint ->
                onReIdentifyAi(movie.item.id, hint)
                showHintDialog = false
            }
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailScreen(
    seriesWithItems: SeriesWithItems?,
    aiState: IdentifyUiState,
    isFavorite: Boolean,
    isInWatchlist: Boolean,
    onBack: () -> Unit,
    onPlayEpisode: (Long, String?) -> Unit,
    onSelectPrimary: (String, Long, MediaFileEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onReIdentifyAi: (Long, String?) -> Unit,
    onClearAiState: () -> Unit
) {
    val foxColors = FoxTheme.colors
    if (seriesWithItems == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(foxColors.backdropBase),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NetflixCrimson)
        }
        return
    }

    val heroArtUrl = seriesWithItems.series.backdropUrl ?: seriesWithItems.series.posterUrl
    val titlePalette = rememberAnimatedMediaPalette(
        imageUrl = heroArtUrl,
        titleSeed = seriesWithItems.series.canonicalTitle,
        isDark = foxColors.isDark
    )

    val seasons = remember(seriesWithItems.episodes) {
        seriesWithItems.episodes
            .map { it.item.season ?: 1 }
            .distinct()
            .sorted()
    }
    var selectedSeason by remember(seriesWithItems.series.id, seasons) {
        val latestWatchedSeason = seriesWithItems.episodes
            .filter { it.item.lastWatchedAt > 0L }
            .maxByOrNull { it.item.lastWatchedAt }
            ?.item?.season
        mutableStateOf(latestWatchedSeason ?: seasons.firstOrNull() ?: 1)
    }
    val seasonEpisodes = remember(seriesWithItems.episodes, selectedSeason) {
        seriesWithItems.episodes
            .filter { (it.item.season ?: 1) == selectedSeason }
            .sortedBy { it.item.episodeStart ?: 999 }
    }

    val episodeIds = remember(seasonEpisodes) { seasonEpisodes.map { it.item.id } }
    var selectedEpisodeId by remember(selectedSeason, episodeIds) {
        val active = seasonEpisodes.maxByOrNull { it.item.lastWatchedAt }
            ?.takeIf { it.item.lastWatchedAt > 0L }
            ?: seasonEpisodes.firstOrNull()
        mutableStateOf(active?.item?.id)
    }

    val activeEpisode = remember(seasonEpisodes, selectedEpisodeId) {
        seasonEpisodes.firstOrNull { it.item.id == selectedEpisodeId } ?: seasonEpisodes.firstOrNull()
    }
    val activePrimary = activeEpisode?.primaryFile

    var showSeasonMenu by remember { mutableStateOf(false) }
    var showAllEpisodesSheet by remember { mutableStateOf(false) }
    var showHintDialog by remember { mutableStateOf(false) }
    var overviewExpanded by remember { mutableStateOf(false) }

    val favKey = "series:${seriesWithItems.series.slug}"

    val epCountText = "${seasonEpisodes.size} Episode${if (seasonEpisodes.size == 1) "" else "s"}"
    val durationText = activeEpisode?.item?.durationMs?.takeIf { it > 0L }?.let { "${it / 60_000L}m" }
    val sizeText = activePrimary?.fileSizeBytes?.takeIf { it > 0L }?.let { formatBytes(it) }
    val resText = activePrimary?.resolutionTag

    CompositionLocalProvider(LocalDynamicMediaPalette provides titlePalette) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(titlePalette.backdropSurface),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            item(key = "series_hero", contentType = "hero") {
                CinematicDetailHero(
                    title = seriesWithItems.series.canonicalTitle,
                    backdropUrl = heroArtUrl,
                    backdropSurface = titlePalette.backdropSurface,
                    rating = seriesWithItems.series.rating,
                    releaseDateOrYear = seriesWithItems.series.releaseDate ?: seriesWithItems.series.year?.toString(),
                    country = seriesWithItems.series.country,
                    genres = seriesWithItems.series.genres,
                    certificationBadge = seriesWithItems.series.certification
                        ?: if (seriesWithItems.series.mediaType == "anime") "ANIME" else "TV-MA",
                    subMetaItems = listOfNotNull(epCountText, durationText, sizeText, resText),
                    onBack = onBack,
                    onMoreClick = { showHintDialog = true }
                )
            }

            item(key = "series_body", contentType = "body") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ResumeProgressPillButton(
                        resumePositionMs = activeEpisode?.item?.resumePositionMs ?: 0L,
                        durationMs = activeEpisode?.item?.durationMs ?: 0L,
                        pillFill = titlePalette.pillFill,
                        onPillFill = titlePalette.onPillFill,
                        onClick = {
                            if (activeEpisode != null) {
                                onPlayEpisode(activeEpisode.item.id, activePrimary?.sourcePath)
                            }
                        },
                        modifier = Modifier.testTag("series_play_button")
                    )

                    ActionIconRow(
                        isFavorite = isFavorite,
                        isInWatchlist = isInWatchlist,
                        accentColor = titlePalette.accentColor,
                        onToggleFavorite = { onToggleFavorite(favKey) },
                        onToggleWatchlist = { onToggleWatchlist(favKey) },
                        onAiMatch = { showHintDialog = true }
                    )

                    AiIdentifyStatusCard(aiState = aiState, onDismiss = onClearAiState)

                    val synopsisPrefix = if (activeEpisode != null) {
                        "「${seriesWithItems.series.canonicalTitle}·Season $selectedSeason·Episode ${activeEpisode.item.episodeStart ?: 1}」 "
                    } else ""
                    val overviewBody = activeEpisode?.item?.overview ?: seriesWithItems.series.overview.orEmpty()
                    if (overviewBody.isNotBlank() || synopsisPrefix.isNotBlank()) {
                        Text(
                            text = "$synopsisPrefix$overviewBody",
                            style = MaterialTheme.typography.bodyMedium,
                            color = foxColors.textPrimary.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                            maxLines = if (overviewExpanded) 12 else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { overviewExpanded = !overviewExpanded }
                        )
                    }

                    RatingAndBadgeStrip(
                        rating = seriesWithItems.series.rating,
                        isAiRecognized = !seriesWithItems.series.providerId.isNullOrBlank(),
                        accentColor = titlePalette.accentColor,
                        qualityTags = listOfNotNull(activePrimary?.dynamicRangeTag, activePrimary?.codecTag)
                    )

                    if (activeEpisode != null && activeEpisode.files.isNotEmpty()) {
                        SourcePillRow(
                            files = activeEpisode.files,
                            pillBg = titlePalette.backdropDeep,
                            accentGlow = titlePalette.accentColor,
                            onSelectSource = { file ->
                                onSelectPrimary(activeEpisode.item.canonicalKey, activeEpisode.item.id, file)
                            }
                        )
                    }

                    // Season X v   ...   View All >
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showSeasonMenu = true }
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                    .testTag("season_dropdown_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (selectedSeason == 0) "Specials" else "Season $selectedSeason",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = foxColors.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Select season",
                                    tint = foxColors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showSeasonMenu,
                                onDismissRequest = { showSeasonMenu = false },
                                containerColor = if (foxColors.isDark) titlePalette.backdropDeep else foxColors.dialogSurface
                            ) {
                                seasons.forEach { sNum ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (sNum == 0) "Specials" else "Season $sNum",
                                                color = if (sNum == selectedSeason) titlePalette.accentColor else foxColors.textPrimary
                                            )
                                        },
                                        onClick = {
                                            selectedSeason = sNum
                                            showSeasonMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAllEpisodesSheet = true }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                .testTag("view_all_episodes_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "View All",
                                style = MaterialTheme.typography.labelLarge,
                                color = foxColors.textSecondary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "View all episodes",
                                tint = foxColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Horizontal 16:9 Episode Cards (matching reference screenshots)
            item(key = "episodes_shelf", contentType = "episodes_shelf") {
                val context = LocalContext.current
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(seasonEpisodes, key = { it.item.id }) { ep ->
                        val isSelected = ep.item.id == activeEpisode?.item?.id
                        val isCompleted = ep.item.durationMs > 0L &&
                            ep.item.resumePositionMs >= ep.item.durationMs * 0.90f
                        val epNum = ep.item.episodeStart ?: 1
                        val epLabel = "$epNum. ${ep.item.episodeTitle ?: ep.primaryFile?.fileName?.substringBeforeLast('.') ?: "Episode $epNum"}"
                        val thumbUrl = ep.item.backdropUrl
                        val thumbRequest = remember(thumbUrl, context) {
                            thumbUrl?.takeIf { it.isNotBlank() }?.let { url ->
                                ImageRequest.Builder(context)
                                    .data(url)
                                    .size(420, 236)
                                    .precision(Precision.INEXACT)
                                    .build()
                            }
                        }

                        Column(
                            modifier = Modifier
                                .width(204.dp)
                                .clickable {
                                    if (isSelected) {
                                        onPlayEpisode(ep.item.id, ep.primaryFile?.sourcePath)
                                    } else {
                                        selectedEpisodeId = ep.item.id
                                    }
                                }
                                .testTag("episode_row_${ep.item.id}")
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f),
                                shape = RoundedCornerShape(10.dp),
                                color = titlePalette.backdropDeep,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 0.8.dp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.90f) else foxColors.divider
                                )
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (thumbRequest != null) {
                                        AsyncImage(
                                            model = thumbRequest,
                                            contentDescription = epLabel,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        // Clean numbered slate matching Kottukkaali Featurettes screenshot when episode has no still
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(titlePalette.backdropDeep),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = epNum.toString(),
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = foxColors.textPrimary.copy(alpha = 0.88f)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, titlePalette.backdropDeep.copy(alpha = 0.35f))
                                                )
                                            )
                                    )

                                    if (isCompleted) {
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(22.dp),
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.92f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Watched",
                                                    tint = titlePalette.onPillFill,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (ep.item.durationMs > 0L && ep.item.resumePositionMs > 5000L && !isCompleted) {
                                        LinearProgressIndicator(
                                            progress = {
                                                (ep.item.resumePositionMs.toFloat() / ep.item.durationMs.toFloat()).coerceIn(0.03f, 1f)
                                            },
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(3.dp),
                                            color = titlePalette.accentColor,
                                            trackColor = Color.Black.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = epLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = foxColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAllEpisodesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllEpisodesSheet = false },
            containerColor = if (foxColors.isDark) titlePalette.backdropDeep else foxColors.dialogSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (selectedSeason == 0) "Specials" else "Season $selectedSeason Episodes",
                    style = MaterialTheme.typography.titleLarge,
                    color = foxColors.textPrimary
                )
                seasonEpisodes.forEach { ep ->
                    val epNum = ep.item.episodeStart ?: 1
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showAllEpisodesSheet = false
                                onPlayEpisode(ep.item.id, ep.primaryFile?.sourcePath)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = titlePalette.backdropSurface.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, foxColors.divider)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "E%02d".format(epNum),
                                style = MaterialTheme.typography.titleMedium,
                                color = titlePalette.accentColor
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ep.item.episodeTitle ?: ep.primaryFile?.fileName ?: "Episode $epNum",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = foxColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        ep.primaryFile?.resolutionTag,
                                        ep.primaryFile?.fileSizeBytes?.let { formatBytes(it) }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = foxColors.textSecondary
                                )
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = foxColors.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showHintDialog) {
        val targetEp = activeEpisode ?: seriesWithItems.episodes.firstOrNull()
        if (targetEp != null) {
            AiHintDialog(
                initialHint = seriesWithItems.series.canonicalTitle,
                onDismiss = { showHintDialog = false },
                onConfirm = { hint ->
                    onReIdentifyAi(targetEp.item.id, hint)
                    showHintDialog = false
                }
            )
        }
    }
}

@Composable
private fun CinematicDetailHero(
    title: String,
    backdropUrl: String?,
    backdropSurface: Color,
    rating: Double?,
    releaseDateOrYear: String?,
    country: String?,
    genres: String?,
    certificationBadge: String,
    subMetaItems: List<String>,
    onBack: () -> Unit,
    onMoreClick: () -> Unit
) {
    val foxColors = FoxTheme.colors
    val context = LocalContext.current
    val heroRequest = remember(backdropUrl, context) {
        backdropUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(1080, 720)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(432.dp)
    ) {
        if (heroRequest != null) {
            AsyncImage(
                model = heroRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            GeneratedCinemaPosterPlaceholder(title = title)
        }

        // Seamless vertical hero fade directly into the title's extracted backdropSurface color
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.34f),
                        0.36f to Color.Transparent,
                        0.66f to backdropSurface.copy(alpha = 0.72f),
                        0.88f to backdropSurface,
                        1.0f to backdropSurface
                    )
                )
        )

        // Top Floating < and ... Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FluidGlassCircleButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Back",
                onClick = onBack,
                visualSize = 42.dp,
                iconSize = 26.dp,
                tint = Color.White,
                testTagName = "detail_back_button"
            )

            FluidGlassCircleButton(
                icon = Icons.Filled.MoreHoriz,
                contentDescription = "AI Match and options",
                onClick = onMoreClick,
                visualSize = 42.dp,
                iconSize = 24.dp,
                tint = Color.White,
                testTagName = "detail_more_button"
            )
        }

        // Bottom Centered Title & Rich Metadata
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp, lineHeight = 42.sp),
                color = foxColors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Line 1: ★ 8.4 | 12/19/2017 | United Kingdom | Drama,Crime | [TV-MA]
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rating != null && rating > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFF5C518),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", rating),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = foxColors.textPrimary
                        )
                    }
                    MetaPipe()
                }
                if (!releaseDateOrYear.isNullOrBlank()) {
                    Text(
                        text = releaseDateOrYear,
                        style = MaterialTheme.typography.labelMedium,
                        color = foxColors.textPrimary
                    )
                    MetaPipe()
                }
                if (!country.isNullOrBlank()) {
                    Text(
                        text = country,
                        style = MaterialTheme.typography.labelMedium,
                        color = foxColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MetaPipe()
                }
                if (!genres.isNullOrBlank()) {
                    Text(
                        text = genres.split(",").take(2).joinToString(",") { it.trim() },
                        style = MaterialTheme.typography.labelMedium,
                        color = foxColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MetaPipe()
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, foxColors.textPrimary.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = certificationBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = foxColors.textPrimary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }

            // Line 2: 6 Episodes | 57m | 319.60 MB | 720p
            if (subMetaItems.isNotEmpty()) {
                Text(
                    text = subMetaItems.joinToString("  |  "),
                    style = MaterialTheme.typography.labelMedium,
                    color = foxColors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MetaPipe() {
    Text("|", style = MaterialTheme.typography.labelSmall, color = FoxTheme.colors.textSecondary.copy(alpha = 0.6f))
}

@Composable
private fun ResumeProgressPillButton(
    resumePositionMs: Long,
    durationMs: Long,
    pillFill: Color,
    onPillFill: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasResume = resumePositionMs > 5_000L
    val fillFraction = when {
        !hasResume -> 1f
        durationMs > 0L -> (resumePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0.12f, 0.96f)
        else -> 0.85f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = pillFill.copy(alpha = 0.45f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction)
                    .fillMaxHeight()
                    .background(pillFill.copy(alpha = 0.94f))
            )

            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = onPillFill,
                    modifier = Modifier.size(22.dp)
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = if (hasResume) "Resume" else "Play",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = onPillFill
                    )
                    if (hasResume) {
                        Text(
                            text = "Last: ${formatWatchTime(resumePositionMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = onPillFill.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionIconRow(
    isFavorite: Boolean,
    isInWatchlist: Boolean,
    accentColor: Color,
    onToggleFavorite: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onAiMatch: () -> Unit
) {
    val foxColors = FoxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("detail_favorite_button")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) NetflixCrimson else foxColors.textPrimary,
                modifier = Modifier.size(25.dp)
            )
        }

        IconButton(
            onClick = onToggleWatchlist,
            modifier = Modifier.testTag("detail_watchlist_button")
        ) {
            Icon(
                imageVector = if (isInWatchlist) Icons.AutoMirrored.Filled.PlaylistAddCheck else Icons.AutoMirrored.Filled.PlaylistAdd,
                contentDescription = "My List",
                tint = if (isInWatchlist) accentColor else foxColors.textPrimary,
                modifier = Modifier.size(26.dp)
            )
        }

        IconButton(
            onClick = onAiMatch,
            modifier = Modifier.testTag("detail_ai_identify_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "AI Identify",
                tint = foxColors.textPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun RatingAndBadgeStrip(
    rating: Double?,
    isAiRecognized: Boolean,
    accentColor: Color,
    qualityTags: List<String>
) {
    val foxColors = FoxTheme.colors
    if (rating == null && !isAiRecognized && qualityTags.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rating != null && rating > 0.0) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xFFF5C518)
            ) {
                Text(
                    text = "IMDb",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
            Text(
                text = String.format(Locale.US, "%.1f", rating),
                style = MaterialTheme.typography.labelLarge,
                color = foxColors.textPrimary
            )
        }
        if (isAiRecognized) {
            AiMatchPill()
        }
        qualityTags.forEach { tag ->
            QualityBadgePill(label = tag, accentColor = accentColor)
        }
    }
}

@Composable
private fun SourcePillRow(
    files: List<MediaFileEntity>,
    pillBg: Color,
    accentGlow: Color,
    onSelectSource: (MediaFileEntity) -> Unit
) {
    val foxColors = FoxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Source:",
            style = MaterialTheme.typography.titleMedium,
            color = foxColors.textPrimary
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(files.sortedByDescending { it.qualityScore }, key = { it.id }) { file ->
                val ext = file.fileName.substringAfterLast('.', "MKV").uppercase(Locale.ROOT)
                val pillLabel = listOfNotNull(
                    file.resolutionTag ?: ext,
                    file.sourceTag ?: file.codecTag,
                    ext
                ).distinct().joinToString(" • ")

                FluidGlassCard(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectSource(file) }
                        .testTag("source_pill_${file.id}"),
                    shape = RoundedCornerShape(50),
                    tintColor = if (file.isPrimary) pillBg.copy(alpha = 0.85f) else pillBg.copy(alpha = 0.45f),
                    accentGlow = if (file.isPrimary) Color.White else accentGlow,
                    highlightAlpha = if (file.isPrimary) 0.50f else 0.16f,
                    blurRadius = 14.dp
                ) {
                    Text(
                        text = pillLabel.ifBlank { file.fileName },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (file.isPrimary) foxColors.textPrimary else foxColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiIdentifyStatusCard(
    aiState: IdentifyUiState,
    onDismiss: () -> Unit
) {
    val foxColors = FoxTheme.colors
    if (aiState is IdentifyUiState.Idle) return
    FluidGlassCard(
        shape = RoundedCornerShape(14.dp),
        tintColor = if (aiState is IdentifyUiState.Error) NetflixCrimson.copy(alpha = 0.16f) else foxColors.accentEmerald.copy(alpha = 0.16f),
        accentGlow = if (aiState is IdentifyUiState.Error) NetflixCrimson else foxColors.accentEmerald,
        highlightAlpha = 0.34f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (aiState) {
                is IdentifyUiState.Identifying -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = foxColors.accentEmerald)
                        Text("Identifying with Gemini AI…", style = MaterialTheme.typography.bodyMedium, color = foxColors.textPrimary)
                    }
                }
                is IdentifyUiState.Success -> {
                    Text("Matched: ${aiState.resolvedTitle}", style = MaterialTheme.typography.bodyMedium, color = foxColors.accentEmerald)
                    TextButton(onClick = onDismiss) { Text("OK", color = foxColors.textSecondary) }
                }
                is IdentifyUiState.Error -> {
                    Text(aiState.message, style = MaterialTheme.typography.bodyMedium, color = NetflixCrimson, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Dismiss", color = foxColors.textSecondary) }
                }
                IdentifyUiState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun AiHintDialog(
    initialHint: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val foxColors = FoxTheme.colors
    var hint by remember { mutableStateOf(initialHint) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = foxColors.dialogSurface,
        title = { Text("AI Re-Identify Title", color = foxColors.textPrimary) },
        text = {
            OutlinedTextField(
                value = hint,
                onValueChange = { hint = it },
                label = { Text("Title or season hint") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hint) },
                colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson, contentColor = Color.White)
            ) {
                Text("Run AI Match")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = foxColors.textSecondary) }
        }
    )
}

private fun formatWatchTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.2f MB", mb)
    }
}
