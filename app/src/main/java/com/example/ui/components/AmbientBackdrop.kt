package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.MediaPalette

/**
 * PlayStation-OS style softly blurred ambient cinema backdrop.
 * Uses a heavily downsampled 120x180 artwork decode + cached hardware layer & radial shaders
 * so foreground scrolling remains locked at 60-120fps.
 */
@Composable
fun AmbientBlurryBackdrop(
    posterUrl: String? = null,
    mediaPalette: MediaPalette? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val foxColors = FoxTheme.colors
    val palette = mediaPalette ?: FoxTheme.mediaPalette
    val isDark = foxColors.isDark

    val blurModifier = remember(isDark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .fillMaxSize()
                .blur(28.dp)
                .alpha(if (isDark) 0.50f else 0.24f)
        } else {
            Modifier
                .fillMaxSize()
                .alpha(if (isDark) 0.24f else 0.12f)
        }
    }

    val backdropRequest = remember(posterUrl, context) {
        posterUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(120, 180)
                .precision(Precision.INEXACT)
                .crossfade(false)
                .build()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { }
            .background(palette.backdropSurface)
    ) {
        if (backdropRequest != null) {
            AsyncImage(
                model = backdropRequest,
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

        // Cached PlayStation-OS ambient light orbs & atmospheric gradient wash
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val accentCenter = Offset(size.width * 0.22f, size.height * 0.24f)
                    val accentRadius = size.width * 0.85f
                    val accentBrush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentColor.copy(alpha = if (isDark) 0.28f else 0.20f),
                            Color.Transparent
                        ),
                        center = accentCenter,
                        radius = accentRadius
                    )

                    val orbCenter = Offset(size.width * 0.78f, size.height * 0.56f)
                    val orbRadius = size.width * 0.80f
                    val orbBrush = Brush.radialGradient(
                        colors = listOf(
                            palette.secondaryOrb.copy(alpha = if (isDark) 0.24f else 0.18f),
                            Color.Transparent
                        ),
                        center = orbCenter,
                        radius = orbRadius
                    )

                    val scrimBrush = if (isDark) {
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

                    onDrawBehind {
                        drawCircle(brush = accentBrush, center = accentCenter, radius = accentRadius)
                        drawCircle(brush = orbBrush, center = orbCenter, radius = orbRadius)
                        drawRect(brush = scrimBrush)
                    }
                }
        )
    }
}
