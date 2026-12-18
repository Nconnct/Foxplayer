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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.MediaFileEntity
import com.example.data.local.MediaItemWithFiles
import com.example.data.local.SeriesWithItems
import com.example.ui.components.AiMatchPill
import com.example.ui.components.GeneratedCinemaPosterPlaceholder
import com.example.ui.components.QualityBadgePill
import com.example.ui.components.VersionCountPill
import com.example.ui.theme.AiSparkEmerald
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.IdentifyUiState
import java.util.Locale

@Composable
fun MovieDetailScreen(
    movie: MediaItemWithFiles?,
    aiState: IdentifyUiState,
    onBack: () -> Unit,
    onPlay: (Long, String?) -> Unit,
    onSelectPrimary: (String, Long, MediaFileEntity) -> Unit,
    onReIdentifyAi: (Long, String?) -> Unit,
    onClearAiState: () -> Unit
) {
    if (movie == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NetflixCrimson)
        }
        return
    }

    var showHintDialog by remember { mutableStateOf(false) }
    var hintInput by remember { mutableStateOf("") }
    val primary = movie.primaryFile

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            DetailBackdropHeader(
                title = movie.item.displayTitle,
                backdropUrl = movie.item.backdropUrl ?: movie.item.posterUrl,
                posterUrl = movie.item.posterUrl,
                year = movie.item.year,
                rating = movie.item.rating,
                genres = movie.item.genres,
                isAiRecognized = movie.item.aiRecognized,
                onBack = onBack
            )
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlay(movie.item.id, primary?.sourcePath) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_play_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (movie.item.resumePositionMs > 5000L) "Resume" else "Play",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            hintInput = movie.item.displayTitle
                            showHintDialog = true
                        },
                        border = BorderStroke(1.dp, BorderHairline),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("detail_ai_identify_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = AiSparkEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("AI Match", color = Color.White)
                    }
                }

                AiIdentifyStatusCard(aiState = aiState, onDismiss = onClearAiState)

                if (!movie.item.overview.isNullOrBlank()) {
                    Text(
                        text = movie.item.overview,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }

                Text(
                    text = "File Variants (${movie.files.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        items(movie.files.sortedByDescending { it.qualityScore }, key = { it.id }) { file ->
            VariantFileRow(
                file = file,
                onPlayVariant = { onPlay(movie.item.id, file.sourcePath) },
                onSetPrimary = { onSelectPrimary(movie.item.canonicalKey, movie.item.id, file) },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
    }

    if (showHintDialog) {
        AiHintDialog(
            initialHint = hintInput,
            onDismiss = { showHintDialog = false },
            onConfirm = { hint ->
                onReIdentifyAi(movie.item.id, hint)
                showHintDialog = false
            }
        )
    }
}

@Composable
fun SeriesDetailScreen(
    seriesWithItems: SeriesWithItems?,
    aiState: IdentifyUiState,
    onBack: () -> Unit,
    onPlayEpisode: (Long, String?) -> Unit,
    onSelectPrimary: (String, Long, MediaFileEntity) -> Unit,
    onReIdentifyAi: (Long, String?) -> Unit,
    onClearAiState: () -> Unit
) {
    if (seriesWithItems == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NetflixCrimson)
        }
        return
    }

    val seasons = remember(seriesWithItems.episodes) {
        seriesWithItems.episodes
            .map { it.item.season ?: 1 }
            .distinct()
            .sorted()
    }
    var selectedSeason by remember(seasons) { mutableStateOf(seasons.firstOrNull() ?: 1) }
    val seasonEpisodes = remember(seriesWithItems.episodes, selectedSeason) {
        seriesWithItems.episodes
            .filter { (it.item.season ?: 1) == selectedSeason }
            .sortedBy { it.item.episodeStart ?: 999 }
    }

    var variantSheetEpisode by remember { mutableStateOf<MediaItemWithFiles?>(null) }
    var showHintDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        item {
            DetailBackdropHeader(
                title = seriesWithItems.series.canonicalTitle,
                backdropUrl = seriesWithItems.series.backdropUrl ?: seriesWithItems.series.posterUrl,
                posterUrl = seriesWithItems.series.posterUrl,
                year = seriesWithItems.series.year,
                rating = seriesWithItems.series.rating,
                genres = seriesWithItems.series.genres,
                isAiRecognized = !seriesWithItems.series.providerId.isNullOrBlank(),
                onBack = onBack
            )
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val firstEp = seasonEpisodes.firstOrNull() ?: seriesWithItems.episodes.firstOrNull()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (firstEp != null) {
                                onPlayEpisode(firstEp.item.id, firstEp.primaryFile?.sourcePath)
                            }
                        },
                        enabled = firstEp != null,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("series_play_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (firstEp != null) "Play S%02dE%02d".format(
                                firstEp.item.season ?: 1,
                                firstEp.item.episodeStart ?: 1
                            ) else "Play",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (firstEp != null) {
                        OutlinedButton(
                            onClick = { showHintDialog = true },
                            border = BorderStroke(1.dp, BorderHairline),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("series_ai_match_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = AiSparkEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("AI Match", color = Color.White)
                        }
                    }
                }

                AiIdentifyStatusCard(aiState = aiState, onDismiss = onClearAiState)

                if (!seriesWithItems.series.overview.isNullOrBlank()) {
                    Text(
                        text = seriesWithItems.series.overview,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }

                if (seasons.size > 1 || seasons.contains(0)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasons) { seasonNum ->
                            val label = if (seasonNum == 0) "Specials" else "Season $seasonNum"
                            val isSelected = selectedSeason == seasonNum
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedSeason = seasonNum },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NetflixCrimson,
                                    selectedLabelColor = Color.White,
                                    containerColor = ObsidianSurface,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Text(
                    text = "Episodes (${seasonEpisodes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        items(seasonEpisodes, key = { it.item.id }) { ep ->
            val primary = ep.primaryFile
            val epLabel = if (ep.item.episodeEnd != null && ep.item.episodeEnd != ep.item.episodeStart) {
                "E%02d–E%02d".format(ep.item.episodeStart ?: 1, ep.item.episodeEnd)
            } else {
                "E%02d".format(ep.item.episodeStart ?: 1)
            }
            val progressFrac = if (ep.item.durationMs > 0L) {
                (ep.item.resumePositionMs.toFloat() / ep.item.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onPlayEpisode(ep.item.id, primary?.sourcePath) }
                    .testTag("episode_row_${ep.item.id}"),
                shape = RoundedCornerShape(10.dp),
                color = ObsidianSurface,
                border = BorderStroke(0.8.dp, BorderHairline)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(42.dp)
                                .background(ObsidianElevated, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = epLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = FoxAmber
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ep.item.episodeTitle ?: ep.item.displayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = primary?.fileName ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (ep.variantCount > 1) {
                            VersionCountPill(
                                count = ep.variantCount,
                                modifier = Modifier.clickable { variantSheetEpisode = ep }
                            )
                        }
                        if (!primary?.resolutionTag.isNullOrBlank()) {
                            QualityBadgePill(label = primary!!.resolutionTag!!)
                        }
                        IconButton(
                            onClick = { onPlayEpisode(ep.item.id, primary?.sourcePath) },
                            modifier = Modifier.testTag("play_episode_${ep.item.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play $epLabel", tint = Color.White)
                        }
                    }

                    if (progressFrac > 0.02f) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progressFrac },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = NetflixCrimson,
                            trackColor = ObsidianElevated
                        )
                    }
                }
            }
        }
    }

    variantSheetEpisode?.let { ep ->
        AlertDialog(
            onDismissRequest = { variantSheetEpisode = null },
            containerColor = ObsidianElevated,
            title = {
                Text("Select Version • ${ep.item.displayTitle}", color = Color.White)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ep.files.sortedByDescending { it.qualityScore }.forEach { file ->
                        VariantFileRow(
                            file = file,
                            onPlayVariant = {
                                variantSheetEpisode = null
                                onPlayEpisode(ep.item.id, file.sourcePath)
                            },
                            onSetPrimary = {
                                onSelectPrimary(ep.item.canonicalKey, ep.item.id, file)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { variantSheetEpisode = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    if (showHintDialog) {
        val firstEp = seriesWithItems.episodes.firstOrNull()
        if (firstEp != null) {
            AiHintDialog(
                initialHint = seriesWithItems.series.canonicalTitle,
                onDismiss = { showHintDialog = false },
                onConfirm = { hint ->
                    onReIdentifyAi(firstEp.item.id, hint)
                    showHintDialog = false
                }
            )
        }
    }
}

@Composable
private fun DetailBackdropHeader(
    title: String,
    backdropUrl: String?,
    posterUrl: String?,
    year: Int?,
    rating: Double?,
    genres: String?,
    isAiRecognized: Boolean,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
    ) {
        if (!backdropUrl.isNullOrBlank()) {
            AsyncImage(
                model = backdropUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            GeneratedCinemaPosterPlaceholder(title = title)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.65f),
                        0.55f to ObsidianBg.copy(alpha = 0.55f),
                        1.0f to ObsidianBg
                    )
                )
        )

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(12.dp)
                .background(ObsidianGlass, RoundedCornerShape(50))
                .testTag("detail_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (!posterUrl.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .width(86.dp)
                        .aspectRatio(2f / 3f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BorderHairline)
                ) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = "$title poster",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAiRecognized) AiMatchPill()
                    if (year != null) {
                        Text(year.toString(), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    if (rating != null && rating > 0.0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(String.format(Locale.US, "%.1f", rating), style = MaterialTheme.typography.labelMedium, color = FoxAmber)
                        }
                    }
                }
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!genres.isNullOrBlank()) {
                    Text(
                        text = genres,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VariantFileRow(
    file: MediaFileEntity,
    onPlayVariant: () -> Unit,
    onSetPrimary: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onPlayVariant),
        shape = RoundedCornerShape(10.dp),
        color = ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (file.isPrimary) FoxAmber.copy(alpha = 0.7f) else BorderHairline
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = file.fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Score ${file.qualityScore}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FoxAmber
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOfNotNull(
                    file.resolutionTag,
                    file.dynamicRangeTag,
                    file.codecTag,
                    file.sourceTag,
                    file.audioTag,
                    formatBytes(file.fileSizeBytes)
                ).forEach { tag ->
                    QualityBadgePill(label = tag)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Matched via ${file.matchMethod}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                if (file.isPrimary) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Primary version",
                            tint = AiSparkEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Primary", style = MaterialTheme.typography.labelSmall, color = AiSparkEmerald)
                    }
                } else {
                    TextButton(onClick = onSetPrimary) {
                        Text("Set Primary", color = FoxAmber)
                    }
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
    if (aiState is IdentifyUiState.Idle) return
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianElevated,
        border = BorderStroke(0.8.dp, if (aiState is IdentifyUiState.Error) NetflixCrimson else AiSparkEmerald)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (aiState) {
                is IdentifyUiState.Identifying -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AiSparkEmerald)
                        Text("Identifying with Gemini AI…", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
                is IdentifyUiState.Success -> {
                    Text("Matched: ${aiState.resolvedTitle}", style = MaterialTheme.typography.bodyMedium, color = AiSparkEmerald)
                    TextButton(onClick = onDismiss) { Text("OK", color = TextSecondary) }
                }
                is IdentifyUiState.Error -> {
                    Text(aiState.message, style = MaterialTheme.typography.bodyMedium, color = NetflixCrimson, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Dismiss", color = TextSecondary) }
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
    var hint by remember { mutableStateOf(initialHint) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text("AI Re-Identify Title", color = Color.White) },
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
                colors = ButtonDefaults.buttonColors(containerColor = NetflixCrimson)
            ) {
                Text("Run AI Match")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f MB", mb)
    }
}
