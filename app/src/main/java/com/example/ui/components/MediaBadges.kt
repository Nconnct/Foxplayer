package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AiSparkEmerald
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianGlass

@Composable
fun QualityBadgePill(
    label: String,
    accentColor: Color = Color.White,
    onPosterOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val containerColor = if (onPosterOverlay || foxColors.isDark) ObsidianGlass else foxColors.glassTintElevated
    val borderColor = if (onPosterOverlay || foxColors.isDark) BorderHairline else foxColors.divider
    val resolvedAccent = if (!onPosterOverlay && !foxColors.isDark && accentColor == Color.White) {
        foxColors.textPrimary
    } else {
        accentColor
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, borderColor)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = resolvedAccent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun VersionCountPill(
    count: Int,
    modifier: Modifier = Modifier
) {
    if (count <= 1) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = FoxAmber.copy(alpha = 0.94f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Layers,
                contentDescription = "$count file versions",
                tint = Color(0xFF0B0B0F),
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = "${count}v",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF0B0B0F)
            )
        }
    }
}

@Composable
fun AiMatchPill(
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val bgColor = if (foxColors.isDark) Color(0xCC0D2318) else Color(0xE8E7F9EE)
    val fgColor = if (foxColors.isDark) AiSparkEmerald else foxColors.accentEmerald

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.8.dp, fgColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "AI recognized",
                tint = fgColor,
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = "AI",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor
            )
        }
    }
}

/**
 * Updated FoxPlayer logo mark featuring the crimson 3D play triangle & origami fox,
 * automatically switching between the dark glow emblem and light white emblem.
 */
@Composable
fun FoxPlayLogoMark(
    size: Dp = 40.dp,
    isCircular: Boolean = true,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    val shape = if (isCircular) CircleShape else RoundedCornerShape((size.value * 0.24f).dp)
    val logoRes = if (foxColors.isDark) R.drawable.fox_logo_dark else R.drawable.fox_logo_light
    val bgColor = if (foxColors.isDark) Color(0xFF09090B) else Color.White
    val borderColor = if (foxColors.isDark) Color.White.copy(alpha = 0.18f) else Color(0x22141824)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (foxColors.isDark) 6.dp else 4.dp
        ) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = "FoxPlayer logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        }
    }
}

@Composable
fun FoxWordmark(
    showBadge: Boolean = true,
    fontScale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val foxColors = FoxTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (showBadge) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = NetflixCrimson,
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier.size((26f * fontScale).dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "FoxPlayer Play Logo",
                        tint = Color.White,
                        modifier = Modifier.size((18f * fontScale).dp)
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "FOX",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
                    fontSize = MaterialTheme.typography.titleLarge.fontSize * fontScale,
                    letterSpacing = TextUnit(1.5f, TextUnitType.Sp)
                ),
                color = foxColors.textPrimary
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .background(
                        Brush.linearGradient(listOf(NetflixCrimson, FoxAmber)),
                        CircleShape
                    )
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size((11f * fontScale).dp)
                )
            }
            Text(
                text = "PLAYER",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
                    fontSize = MaterialTheme.typography.titleLarge.fontSize * fontScale,
                    letterSpacing = TextUnit(1.8f, TextUnitType.Sp)
                ),
                color = foxColors.accentCoral
            )
        }
    }
}
