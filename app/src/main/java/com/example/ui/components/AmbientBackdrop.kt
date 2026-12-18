package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.ObsidianBg

/**
 * Clean, softly blurred ambient cinema backdrop used across Home, Setup, Files, Servers, Search,
 * Cleanup, and Settings. Adapts smoothly between Obsidian Dark and Pearl Light themes.
 */
@Composable
fun AmbientBlurryBackdrop(
    posterUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val isDark = foxColors.isDark

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .fillMaxSize()
            .blur(60.dp)
            .alpha(if (isDark) 0.55f else 0.22f)
    } else {
        Modifier
            .fillMaxSize()
            .alpha(if (isDark) 0.24f else 0.11f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(foxColors.backdropBase)
    ) {
        if (!posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = blurModifier
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_hero_cinema_1797542030713),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = blurModifier
            )
        }

        // Soft diffused radial ambient cinema orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0x456A531E) else Color(0x36FFD1B8),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.28f),
                    radius = size.width * 0.78f
                ),
                center = Offset(size.width * 0.25f, size.height * 0.28f),
                radius = size.width * 0.78f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0x40541418) else Color(0x28DCE6FF),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.75f, size.height * 0.56f),
                    radius = size.width * 0.74f
                ),
                center = Offset(size.width * 0.75f, size.height * 0.56f),
                radius = size.width * 0.74f
            )
        }

        // Smooth frosted scrim for crisp poster & text legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        Brush.verticalGradient(
                            0.0f to ObsidianBg.copy(alpha = 0.60f),
                            0.45f to Color(0x9A121216),
                            1.0f to ObsidianBg.copy(alpha = 0.90f)
                        )
                    } else {
                        Brush.verticalGradient(
                            0.0f to foxColors.backdropBase.copy(alpha = 0.68f),
                            0.45f to Color(0xB8F5F7FC),
                            1.0f to foxColors.backdropBase.copy(alpha = 0.92f)
                        )
                    }
                )
        )
    }
}
