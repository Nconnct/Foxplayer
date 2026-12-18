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
import com.example.ui.theme.MediaPalette

/**
 * PlayStation-OS style softly blurred ambient cinema backdrop.
 * Dynamically morphs its base color wash, glowing radial orbs, and vertical scrim to match
 * the selected movie or series palette while adapting cleanly between Dark and Light modes.
 */
@Composable
fun AmbientBlurryBackdrop(
    posterUrl: String? = null,
    mediaPalette: MediaPalette? = null,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val palette = mediaPalette ?: FoxTheme.mediaPalette
    val isDark = foxColors.isDark

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .fillMaxSize()
            .blur(64.dp)
            .alpha(if (isDark) 0.50f else 0.24f)
    } else {
        Modifier
            .fillMaxSize()
            .alpha(if (isDark) 0.24f else 0.12f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.backdropSurface)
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

        // Dynamic radial PlayStation-OS ambient light orbs derived from the focused artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentColor.copy(alpha = if (isDark) 0.28f else 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.24f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.22f, size.height * 0.24f),
                radius = size.width * 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondaryOrb.copy(alpha = if (isDark) 0.24f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.56f),
                    radius = size.width * 0.80f
                ),
                center = Offset(size.width * 0.78f, size.height * 0.56f),
                radius = size.width * 0.80f
            )
        }

        // Smooth atmospheric gradient tying artwork into the extracted content surface color
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        Brush.verticalGradient(
                            0.0f to palette.backdropSurface.copy(alpha = 0.42f),
                            0.42f to palette.backdropSurface.copy(alpha = 0.76f),
                            1.0f to palette.backdropDeep.copy(alpha = 0.94f)
                        )
                    } else {
                        Brush.verticalGradient(
                            0.0f to palette.backdropSurface.copy(alpha = 0.60f),
                            0.45f to palette.backdropSurface.copy(alpha = 0.84f),
                            1.0f to palette.backdropDeep.copy(alpha = 0.94f)
                        )
                    }
                )
        )
    }
}
