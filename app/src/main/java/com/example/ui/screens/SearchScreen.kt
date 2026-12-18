package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DuplicateDisplayMode
import com.example.ui.components.PosterCard
import com.example.ui.theme.FoxTheme
import com.example.ui.viewmodel.HomeUiState

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import com.example.ui.components.AmbientBlurryBackdrop
import com.example.ui.components.FluidGlassCard
import com.example.ui.components.FluidGlassCircleButton

@Composable
fun SearchScreen(
    uiState: HomeUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenMovieDetail: (Long) -> Unit,
    onOpenSeriesDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val q = query.trim().lowercase()
    val showVersionPill = uiState.settings.duplicateMode == DuplicateDisplayMode.CLEAN_PILL

    val matchingSeries = remember(uiState.series, q) {
        if (q.isEmpty() || q == "type:series") {
            uiState.series
        } else if (q == "type:movies" || q == "type:others") {
            emptyList()
        } else {
            val scoreBucket = Regex("^(\\d+)\\s*score$").find(q)?.groupValues?.get(1)?.toIntOrNull()
            val decadeStart = Regex("^(\\d{4})s$").find(q)?.groupValues?.get(1)?.toIntOrNull()
            uiState.series.filter { s ->
                when {
                    scoreBucket != null -> s.series.rating?.toInt() == scoreBucket
                    decadeStart != null -> s.series.year != null && s.series.year in decadeStart..(decadeStart + 9)
                    else -> s.series.canonicalTitle.lowercase().contains(q) ||
                        s.series.genres?.lowercase()?.contains(q) == true ||
                        s.series.certification?.lowercase()?.contains(q) == true ||
                        s.series.country?.lowercase()?.contains(q) == true ||
                        s.series.year?.toString() == q ||
                        s.episodes.any { ep -> ep.files.any { it.fileName.lowercase().contains(q) } }
                }
            }
        }
    }

    val matchingMovies = remember(uiState.movies, uiState.unsortedItems, q) {
        when {
            q.isEmpty() -> uiState.movies
            q == "type:series" -> emptyList()
            q == "type:movies" -> uiState.movies
            q == "type:others" -> uiState.unsortedItems
            else -> {
                val scoreBucket = Regex("^(\\d+)\\s*score$").find(q)?.groupValues?.get(1)?.toIntOrNull()
                val decadeStart = Regex("^(\\d{4})s$").find(q)?.groupValues?.get(1)?.toIntOrNull()
                uiState.movies.filter { m ->
                    when {
                        scoreBucket != null -> m.item.rating?.toInt() == scoreBucket
                        decadeStart != null -> m.item.year != null && m.item.year in decadeStart..(decadeStart + 9)
                        else -> m.item.displayTitle.lowercase().contains(q) ||
                            m.item.genres?.lowercase()?.contains(q) == true ||
                            m.item.certification?.lowercase()?.contains(q) == true ||
                            m.item.country?.lowercase()?.contains(q) == true ||
                            m.item.year?.toString() == q ||
                            m.files.any { it.fileName.lowercase().contains(q) }
                    }
                }
            }
        }
    }

    val foxColors = FoxTheme.colors
    Box(modifier = modifier.fillMaxSize()) {
        AmbientBlurryBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
            ) {
                FluidGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    onClick = onBack,
                    visualSize = 42.dp,
                    iconSize = 24.dp,
                    testTagName = "search_back_button"
                )
                Text(
                    text = "Search Library",
                    style = MaterialTheme.typography.titleLarge,
                    color = foxColors.textPrimary
                )
            }

            FluidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                tintColor = foxColors.glassTint,
                highlightAlpha = 0.28f
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search movies, web series, anime, genres…", color = foxColors.textMuted) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = foxColors.textSecondary)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = foxColors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = foxColors.textPrimary,
                        unfocusedTextColor = foxColors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                )
            }

        if (matchingSeries.isEmpty() && matchingMovies.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FluidGlassCard(
                        modifier = Modifier.size(80.dp),
                        shape = RoundedCornerShape(26.dp),
                        tintColor = foxColors.cardSurface.copy(alpha = 0.72f),
                        highlightAlpha = 0.25f
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = foxColors.textSecondary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (uiState.isEmpty) "Scan a video folder on Home first" else "No matching titles found",
                        style = MaterialTheme.typography.bodyLarge,
                        color = foxColors.textSecondary
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(matchingSeries, key = { "s_${it.series.id}" }) { s ->
                    PosterCard(
                        title = s.series.canonicalTitle,
                        posterUrl = s.series.posterUrl,
                        subtitle = "${s.episodes.size} eps",
                        qualityTag = s.episodes.firstNotNullOfOrNull { it.primaryFile?.resolutionTag },
                        versionCount = s.episodes.maxOfOrNull { it.variantCount } ?: 1,
                        showVersionPill = showVersionPill,
                        isAiRecognized = !s.series.providerId.isNullOrBlank(),
                        cardWidth = 140.dp,
                        testTag = "search_series_${s.series.id}",
                        onClick = { onOpenSeriesDetail(s.series.id) }
                    )
                }
                items(matchingMovies, key = { "m_${it.item.id}" }) { m ->
                    PosterCard(
                        title = m.item.displayTitle,
                        posterUrl = m.item.posterUrl,
                        subtitle = m.item.year?.toString(),
                        rating = m.item.rating,
                        qualityTag = m.primaryFile?.resolutionTag,
                        versionCount = m.variantCount,
                        showVersionPill = showVersionPill,
                        isAiRecognized = m.item.aiRecognized,
                        cardWidth = 140.dp,
                        testTag = "search_movie_${m.item.id}",
                        onClick = { onOpenMovieDetail(m.item.id) }
                    )
                }
            }
        }
        }
    }
}
