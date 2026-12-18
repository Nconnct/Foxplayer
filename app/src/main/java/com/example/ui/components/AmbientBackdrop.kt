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
import com.example.ui.theme.ObsidianBg

/**
 * Clean, softly blurred ambient cinema backdrop used across Home, Setup, Files, and Servers
 * so the library feels warm, atmospheric, and depth-layered like the reference screens.
 */
@Composable
fun AmbientBlurryBackdrop(
    posterUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .fillMaxSize()
            .blur(58.dp)
            .alpha(0.55f)
    } else {
        Modifier
            .fillMaxSize()
            .alpha(0.24f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E12))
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

        // Soft diffused radial ambient cinema orbs (ensures rich blurry depth even on pre-Android 12)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x456A531E), Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.28f),
                    radius = size.width * 0.78f
                ),
                center = Offset(size.width * 0.25f, size.height * 0.28f),
                radius = size.width * 0.78f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x40541418), Color.Transparent),
                    center = Offset(size.width * 0.75f, size.height * 0.56f),
                    radius = size.width * 0.74f
                ),
                center = Offset(size.width * 0.75f, size.height * 0.56f),
                radius = size.width * 0.74f
            )
        }

        // Smooth dark frosted scrim for crisp poster & text legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.60f),
                        0.45f to Color(0x9A121216),
                        1.0f to ObsidianBg.copy(alpha = 0.90f)
                    )
                )
        )
    }
}
