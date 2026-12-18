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
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.ObsidianGlass

@Composable
fun QualityBadgePill(
    label: String,
    accentColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = ObsidianGlass,
        border = BorderStroke(0.8.dp, BorderHairline)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accentColor,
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
        color = FoxAmber.copy(alpha = 0.92f)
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color(0xCC0D2318),
        border = BorderStroke(0.8.dp, AiSparkEmerald.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "AI recognized",
                tint = AiSparkEmerald,
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = "AI",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AiSparkEmerald
            )
        }
    }
}

/**
 * FoxPlayer icon mark with integrated Play button triangle badge.
 */
@Composable
fun FoxPlayLogoMark(
    size: Dp = 40.dp,
    isCircular: Boolean = true,
    modifier: Modifier = Modifier
) {
    val shape = if (isCircular) CircleShape else RoundedCornerShape(18.dp)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            color = Color(0xFF14151B),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            shadowElevation = 6.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.ic_foxplayer_logo_1797542030179),
                    contentDescription = "FoxPlayer logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )
                // Crisp bottom-right crimson-amber Play button overlay on the logo
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding((size * 0.05f))
                        .size((size * 0.40f).coerceAtLeast(15.dp)),
                    shape = CircleShape,
                    color = NetflixCrimson,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
                    shadowElevation = 3.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size((size * 0.27f).coerceAtLeast(10.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FoxWordmark(
    showBadge: Boolean = true,
    fontScale: Float = 1f,
    modifier: Modifier = Modifier
) {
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
                color = Color.White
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
                color = FoxAmber
            )
        }
    }
}
