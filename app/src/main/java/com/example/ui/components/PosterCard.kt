package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import kotlin.math.abs

@Composable
fun PosterCard(
    title: String,
    posterUrl: String?,
    subtitle: String? = null,
    rating: Double? = null,
    qualityTag: String? = null,
    versionCount: Int = 1,
    showVersionPill: Boolean = true,
    isAiRecognized: Boolean = false,
    isSelected: Boolean = false,
    selectedAccent: Color = FoxAmber,
    cardWidth: Dp = 128.dp,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val context = LocalContext.current
    val posterRequest = remember(posterUrl, context) {
        posterUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(300, 450)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    Column(
        modifier = modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
            shape = RoundedCornerShape(12.dp),
            color = if (foxColors.isDark) ObsidianElevated else foxColors.cardSurface,
            border = BorderStroke(
                width = if (isSelected) 2.dp else 0.75.dp,
                color = if (isSelected) selectedAccent else foxColors.divider
            ),
            tonalElevation = 0.dp,
            shadowElevation = if (isSelected) 6.dp else if (foxColors.isDark) 3.dp else 2.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                GeneratedCinemaPosterPlaceholder(title = title, subtitle = subtitle, isLoading = false)
                if (posterRequest != null) {
                    AsyncImage(
                        model = posterRequest,
                        contentDescription = "$title poster",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom vignette
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.85f))
                            )
                        )
                )

                // Top-left compact quality tag (when clean)
                if (!qualityTag.isNullOrBlank()) {
                    QualityBadgePill(
                        label = qualityTag,
                        accentColor = if (qualityTag == "4K" || qualityTag == "HDR" || qualityTag == "DV") {
                            FoxAmber
                        } else {
                            Color.White
                        },
                        onPosterOverlay = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )
                }

                // Top-right Clean Version Pill (2v) or AI pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isAiRecognized && versionCount <= 1) {
                        AiMatchPill()
                    }
                    if (showVersionPill && versionCount > 1) {
                        VersionCountPill(count = versionCount)
                    }
                }

                // Bottom-right frosted score rating pill (matching reference "8.5")
                if (rating != null && rating > 0.0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xA814161E),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", rating),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = foxColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = foxColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 1.dp)
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    title: String,
    subtitle: String?,
    posterUrl: String?,
    progressFraction: Float,
    remainingText: String,
    testTag: String,
    progressAccent: Color = NetflixCrimson,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val context = LocalContext.current
    val thumbRequest = remember(posterUrl, context) {
        posterUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(440, 248)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    FluidGlassCard(
        modifier = modifier
            .width(198.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onPlayClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        tintColor = if (foxColors.isDark) Color(0xAD1A1C24) else foxColors.glassTintElevated,
        accentGlow = progressAccent,
        highlightAlpha = if (foxColors.isDark) 0.24f else 0.92f
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(ObsidianElevated)
            ) {
                GeneratedCinemaPosterPlaceholder(title = title, subtitle = subtitle, isLoading = false)
                if (thumbRequest != null) {
                    AsyncImage(
                        model = thumbRequest,
                        contentDescription = "$title thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.78f))
                            )
                        )
                )

                GlassShadeSurface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(46.dp),
                    shape = CircleShape,
                    tintColor = Color(0x9C1B1D26),
                    highlightAlpha = 0.42f
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Resume $title",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0.02f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = progressAccent,
                trackColor = if (foxColors.isDark) Color(0xFF2D2D3A) else Color(0x28141824)
            )

            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = foxColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = foxColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GeneratedCinemaPosterPlaceholder(
    title: String,
    subtitle: String? = null,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    val paletteIndex = abs(title.hashCode()) % 5
    val gradientColors = when (paletteIndex) {
        0 -> listOf(Color(0xFF2A261E), Color(0xFF1A1814), Color(0xFF12110E))
        1 -> listOf(Color(0xFF252D35), Color(0xFF181E24), Color(0xFF101318))
        2 -> listOf(Color(0xFF331915), Color(0xFF21110E), Color(0xFF130B0A))
        3 -> listOf(Color(0xFF1F222A), Color(0xFF171920), Color(0xFF101116))
        else -> listOf(Color(0xFF2A2B2D), Color(0xFF1E1F21), Color(0xFF141517))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
            .padding(12.dp)
    ) {
        if (!isLoading) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.60f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
