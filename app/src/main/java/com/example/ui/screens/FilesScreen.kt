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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton
import com.example.ui.components.FoxPlayLogoMark
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.viewmodel.HomeUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class BrowseCategoryBucket(
    val label: String,
    val searchQuery: String,
    val count: Int,
    val posterUrls: List<String>
)

private data class MediaEntrySummary(
    val title: String,
    val posterUrl: String?,
    val genres: List<String>,
    val rating: Double?,
    val year: Int?,
    val certification: String?
)

@Composable
fun FilesScreen(
    uiState: HomeUiState,
    onAddStorageClick: () -> Unit,
    onAddFolderClick: () -> Unit,
    onPickVideosClick: () -> Unit,
    onRescanAllClick: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onOpenCleanup: () -> Unit,
    onOpenSearch: (String?) -> Unit = {}
) {
    val foxColors = FoxTheme.colors
    val palette = FoxTheme.mediaPalette
    val ambientPoster = uiState.series.firstOrNull()?.series?.posterUrl
        ?: uiState.movies.firstOrNull()?.item?.posterUrl

    val entries = remember(uiState.series, uiState.movies) {
        val seriesEntries = uiState.series.map { s ->
            MediaEntrySummary(
                title = s.series.canonicalTitle,
                posterUrl = s.series.posterUrl,
                genres = s.series.genres.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() },
                rating = s.series.rating,
                year = s.series.year,
                certification = s.series.certification?.takeIf { it.isNotBlank() }
            )
        }
        val movieEntries = uiState.movies.map { m ->
            MediaEntrySummary(
                title = m.item.displayTitle,
                posterUrl = m.item.posterUrl,
                genres = m.item.genres.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() },
                rating = m.item.rating,
                year = m.item.year,
                certification = m.item.certification?.takeIf { it.isNotBlank() }
            )
        }
        seriesEntries + movieEntries
    }

    val genreBuckets = remember(entries) {
        entries.flatMap { entry -> entry.genres.map { g -> g to entry } }
            .groupBy { it.first }
            .map { (genre, list) ->
                val unique = list.map { it.second }.distinctBy { it.title }
                BrowseCategoryBucket(
                    label = genre,
                    searchQuery = genre,
                    count = unique.size,
                    posterUrls = unique.mapNotNull { it.posterUrl }.take(3)
                )
            }
            .sortedByDescending { it.count }
    }

    val ratingBuckets = remember(entries) {
        entries.mapNotNull { entry ->
            val r = entry.rating ?: return@mapNotNull null
            if (r <= 0.0) return@mapNotNull null
            r.toInt() to entry
        }
            .groupBy { it.first }
            .entries
            .sortedByDescending { it.key }
            .map { (score, list) ->
                val items = list.map { it.second }
                BrowseCategoryBucket(
                    label = "$score Score",
                    searchQuery = "$score Score",
                    count = items.size,
                    posterUrls = items.mapNotNull { it.posterUrl }.take(3)
                )
            }
    }

    val decadeBuckets = remember(entries) {
        entries.mapNotNull { entry ->
            val y = entry.year ?: return@mapNotNull null
            if (y < 1920) return@mapNotNull null
            ((y / 10) * 10) to entry
        }
            .groupBy { it.first }
            .entries
            .sortedByDescending { it.key }
            .map { (decade, list) ->
                val items = list.map { it.second }
                val label = "${decade}s"
                BrowseCategoryBucket(
                    label = label,
                    searchQuery = label,
                    count = items.size,
                    posterUrls = items.mapNotNull { it.posterUrl }.take(3)
                )
            }
    }

    val certBuckets = remember(entries) {
        entries.mapNotNull { entry ->
            val cert = entry.certification ?: return@mapNotNull null
            cert to entry
        }
            .groupBy { it.first }
            .entries
            .sortedByDescending { it.value.size }
            .map { (cert, list) ->
                val items = list.map { it.second }
                BrowseCategoryBucket(
                    label = cert,
                    searchQuery = cert,
                    count = items.size,
                    posterUrls = items.mapNotNull { it.posterUrl }.take(3)
                )
            }
    }

    val lastScanLabel = remember(uiState.scanFolders) {
        val ts = uiState.scanFolders.maxOfOrNull { it.lastScannedAt } ?: 0L
        if (ts > 0L) {
            SimpleDateFormat("MMMM d, yyyy HH:mm", Locale.getDefault()).format(Date(ts))
        } else {
            "Not scanned yet"
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBlurryBackdrop(posterUrl = ambientPoster, mediaPalette = palette)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top bar matching reference screenshot: Frosted Files pill + Search & Add buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FluidGlassCard(
                    shape = RoundedCornerShape(50),
                    tintColor = if (foxColors.isDark) palette.cardTint else foxColors.glassTintElevated,
                    accentGlow = palette.accentColor
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FoxPlayLogoMark(size = 30.dp)
                        Text(
                            text = "Files",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = foxColors.textPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FluidGlassCircleButton(
                        icon = Icons.Filled.Search,
                        contentDescription = "Search library",
                        onClick = { onOpenSearch(null) },
                        testTagName = "files_search_button"
                    )
                    FluidGlassCircleButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "Add storage",
                        onClick = onAddStorageClick,
                        testTagName = "files_add_storage_button"
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 114.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Stacked 3-Poster Category Shelves matching reference screenshot
                if (genreBuckets.isNotEmpty()) {
                    item(key = "shelf_genres", contentType = "category_shelf") {
                        CategoryShelfSection(
                            title = "Genres",
                            buckets = genreBuckets,
                            onBucketClick = { onOpenSearch(it.searchQuery) },
                            onSeeAllClick = { onOpenSearch(null) }
                        )
                    }
                }

                if (ratingBuckets.isNotEmpty()) {
                    item(key = "shelf_rating", contentType = "category_shelf") {
                        CategoryShelfSection(
                            title = "Rating",
                            buckets = ratingBuckets,
                            onBucketClick = { onOpenSearch(it.searchQuery) },
                            onSeeAllClick = { onOpenSearch(null) }
                        )
                    }
                }

                if (decadeBuckets.isNotEmpty()) {
                    item(key = "shelf_release", contentType = "category_shelf") {
                        CategoryShelfSection(
                            title = "Release Date",
                            buckets = decadeBuckets,
                            onBucketClick = { onOpenSearch(it.searchQuery) },
                            onSeeAllClick = { onOpenSearch(null) }
                        )
                    }
                }

                if (certBuckets.isNotEmpty()) {
                    item(key = "shelf_cert", contentType = "category_shelf") {
                        CategoryShelfSection(
                            title = "Certification",
                            buckets = certBuckets,
                            onBucketClick = { onOpenSearch(it.searchQuery) },
                            onSeeAllClick = { onOpenSearch(null) }
                        )
                    }
                }

                // Bottom Library Summary Tiles (Movies / TV Shows / Others) + Rescan Pill
                item(key = "library_summary", contentType = "summary") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LibrarySummaryTile(
                                label = "Movies",
                                count = uiState.movies.size,
                                icon = Icons.Filled.Movie,
                                accent = Color(0xFF7B7FE8),
                                modifier = Modifier.weight(1f),
                                testTagName = "files_summary_movies",
                                onClick = { onOpenSearch("type:movies") }
                            )
                            LibrarySummaryTile(
                                label = "TV Shows",
                                count = uiState.series.size,
                                icon = Icons.Filled.Tv,
                                accent = Color(0xFF4F9C73),
                                modifier = Modifier.weight(1f),
                                testTagName = "files_summary_series",
                                onClick = { onOpenSearch("type:series") }
                            )
                            LibrarySummaryTile(
                                label = "Others",
                                count = uiState.unsortedItems.size,
                                icon = Icons.Filled.VideoLibrary,
                                accent = Color(0xFFC29B6B),
                                modifier = Modifier.weight(1f),
                                testTagName = "files_summary_others",
                                onClick = { onOpenSearch("type:others") }
                            )
                        }

                        Text(
                            text = "Last update: $lastScanLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = foxColors.textSecondary
                        )

                        FluidGlassCard(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !uiState.isScanning, onClick = onRescanAllClick)
                                .testTag("files_rescan_button"),
                            shape = RoundedCornerShape(50),
                            tintColor = if (foxColors.isDark) palette.pillFill else Color.White,
                            accentGlow = palette.accentColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = if (foxColors.isDark) palette.onPillFill else Color(0xFF14161D),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (uiState.isScanning) "Scanning..." else "Rescan Files",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (foxColors.isDark) palette.onPillFill else Color(0xFF14161D)
                                )
                            }
                        }
                    }
                }

                // Quick Import & Storage Sources Management
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FluidGlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onAddFolderClick)
                                .testTag("files_add_folder_card"),
                            shape = RoundedCornerShape(16.dp),
                            accentGlow = palette.accentColor
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = palette.accentColor)
                                Text("Add Folder", style = MaterialTheme.typography.titleSmall, color = foxColors.textPrimary)
                            }
                        }

                        FluidGlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onPickVideosClick)
                                .testTag("files_pick_videos_card"),
                            shape = RoundedCornerShape(16.dp),
                            accentGlow = Color(0xFF3B82F6)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.VideoFile, contentDescription = null, tint = Color(0xFF3B82F6))
                                Text("Pick Videos", style = MaterialTheme.typography.titleSmall, color = foxColors.textPrimary)
                            }
                        }
                    }
                }

                // Storage Cleanup & Deduplication Card
                item {
                    FluidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenCleanup)
                            .testTag("files_open_cleanup_card"),
                        shape = RoundedCornerShape(18.dp),
                        accentGlow = foxColors.accentEmerald
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CleaningServices,
                                contentDescription = null,
                                tint = foxColors.accentEmerald,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Storage Cleanup & Duplicates",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = foxColors.textPrimary
                                )
                                Text(
                                    text = if (uiState.duplicateItems.isEmpty()) "No duplicate video copies detected"
                                    else "${uiState.duplicateItems.size} duplicate group${if (uiState.duplicateItems.size == 1) "" else "s"} ready to review",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.duplicateItems.isNotEmpty()) foxColors.accentCoral else foxColors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Cleanup",
                                tint = foxColors.textSecondary
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Connected Local Folders (${uiState.scanFolders.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = foxColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                if (uiState.scanFolders.isEmpty()) {
                    item {
                        FluidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = foxColors.textSecondary, modifier = Modifier.size(34.dp))
                                Text("No local folders linked yet", style = MaterialTheme.typography.titleMedium, color = foxColors.textPrimary)
                                Text(
                                    text = "Add a folder from Downloads, Movies, or SD Card to organize episodes & posters.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = foxColors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.scanFolders, key = { it.uriString }) { folder ->
                        FluidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Folder, contentDescription = null, tint = palette.accentColor, modifier = Modifier.size(26.dp))
                                    Column {
                                        Text(
                                            text = folder.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = foxColors.textPrimary
                                        )
                                        Text(
                                            text = "${folder.fileCount} videos scanned",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = foxColors.textSecondary
                                        )
                                    }
                                }
                                IconButton(onClick = { onRemoveFolder(folder.uriString) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove folder", tint = NetflixCrimson)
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
private fun CategoryShelfSection(
    title: String,
    buckets: List<BrowseCategoryBucket>,
    onBucketClick: (BrowseCategoryBucket) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val foxColors = FoxTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = foxColors.textPrimary
            )
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All · ${buckets.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = foxColors.textSecondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "See all $title",
                    tint = foxColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(buckets, key = { "${title}_${it.label}" }) { bucket ->
                StackedCategoryCard(
                    bucket = bucket,
                    onClick = { onBucketClick(bucket) }
                )
            }
        }
    }
}

@Composable
private fun StackedCategoryCard(
    bucket: BrowseCategoryBucket,
    onClick: () -> Unit
) {
    val foxColors = FoxTheme.colors
    val pastelColor = remember(bucket.label, foxColors.isDark) {
        val swatches = if (foxColors.isDark) {
            listOf(
                Color(0xFF423D48),
                Color(0xFF344745),
                Color(0xFF3A4458),
                Color(0xFF444B38),
                Color(0xFF4B3B3B)
            )
        } else {
            listOf(
                Color(0xFFEDE2DE),
                Color(0xFFB5DDD1),
                Color(0xFFC2E0D4),
                Color(0xFFD5E6B8),
                Color(0xFFD0C4F2)
            )
        }
        swatches[abs(bucket.label.hashCode()) % swatches.size]
    }
    val secondaryColor = remember(pastelColor, foxColors.isDark) {
        if (foxColors.isDark) pastelColor.copy(alpha = 0.85f) else pastelColor.copy(alpha = 0.72f)
    }

    Surface(
        modifier = Modifier
            .width(178.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("files_cat_${bucket.label}"),
        shape = RoundedCornerShape(18.dp),
        color = pastelColor,
        border = BorderStroke(
            0.8.dp,
            if (foxColors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)
        ),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(listOf(pastelColor, secondaryColor))
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // 3-Poster Fanned Stack
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.Center
            ) {
                val posters = bucket.posterUrls
                // Render back-left, back-right, and front-center/leftmost priority cleanly like Screenshot 2
                FannedPosterTile(
                    posterUrl = posters.getOrNull(2),
                    modifier = Modifier
                        .offset(x = 38.dp, y = 2.dp)
                        .graphicsLayer { rotationZ = 4.5f }
                        .zIndex(1f)
                )
                FannedPosterTile(
                    posterUrl = posters.getOrNull(1),
                    modifier = Modifier
                        .offset(x = 0.dp, y = 0.dp)
                        .graphicsLayer { rotationZ = 0.5f }
                        .zIndex(2f)
                )
                FannedPosterTile(
                    posterUrl = posters.getOrNull(0),
                    modifier = Modifier
                        .offset(x = (-38).dp, y = 2.dp)
                        .graphicsLayer { rotationZ = (-4.5f) }
                        .zIndex(3f)
                )
            }

            // Bottom label + count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bucket.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (foxColors.isDark) Color.White else Color(0xFF191C24),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                Text(
                    text = bucket.count.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (foxColors.isDark) Color.White.copy(alpha = 0.90f) else Color(0xFF202430)
                )
            }
        }
    }
}

@Composable
private fun FannedPosterTile(
    posterUrl: String?,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val context = LocalContext.current
    val tileRequest = remember(posterUrl, context) {
        posterUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(180, 260)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    Surface(
        modifier = modifier
            .height(82.dp)
            .aspectRatio(0.68f),
        shape = RoundedCornerShape(10.dp),
        color = if (foxColors.isDark) Color(0xFF2E323D) else Color(0xFFF3F4F6),
        shadowElevation = 2.dp,
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (foxColors.isDark) 0.16f else 0.7f))
    ) {
        if (tileRequest != null) {
            AsyncImage(
                model = tileRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Matching reference empty fan placeholder card with soft chevron
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (foxColors.isDark) Color.White.copy(alpha = 0.25f) else Color(0xFFD0D4DC),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun LibrarySummaryTile(
    label: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(14.dp),
        color = accent,
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 6.dp, y = 6.dp)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}
