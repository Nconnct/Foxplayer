package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AiSparkEmerald
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.NetflixCrimson

/**
 * Smoked frosted-glass container with a soft blurred shade layer underneath and crisp luminous
 * top-left specular border so icons & typography inside stay razor-sharp while the pill itself
 * carries a rich blurry glass depth.
 */
@Composable
fun GlassShadeSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tintColor: Color = Color(0x8A1D1F28),
    highlightAlpha: Float = 0.28f,
    blurRadius: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = highlightAlpha),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.14f)
        )
    )

    Box(
        modifier = modifier
            .shadow(elevation = 12.dp, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
    ) {
        // Blurred smoked-glass inner backdrop layer (does not blur foreground icons)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(blurRadius)
                    } else {
                        Modifier
                    }
                )
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.12f),
                            tintColor,
                            Color(0x99101116)
                        )
                    )
                )
        )

        // Specular frosted rim + crisp foreground slot
        Box(
            modifier = Modifier
                .border(width = 0.85.dp, brush = borderBrush, shape = shape),
            content = content
        )
    }
}

/**
 * Circular frosted blurry-shade icon button enforcing >= 48dp accessible touch target.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    tint: Color = Color.White,
    accentActive: Boolean = false,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val resolvedTint = when {
        !enabled -> Color.White.copy(alpha = 0.34f)
        accentActive -> FoxAmber
        else -> tint
    }
    val shadeTint = if (accentActive) {
        Color(0x883A2116)
    } else {
        Color(0x851D1F28)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassShadeSurface(
            modifier = Modifier.size(visualSize),
            shape = CircleShape,
            tintColor = shadeTint,
            highlightAlpha = if (accentActive) 0.42f else 0.28f
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Soft ambient icon glow halo behind the crisp foreground icon
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedTint.copy(alpha = 0.35f),
                    modifier = Modifier
                        .size(iconSize + 5.dp)
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(6.dp)
                            } else {
                                Modifier.alpha(0.25f)
                            }
                        )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = resolvedTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Compact glass icon button designed to sit cleanly inside a grouped frosted GlassShadeSurface pill.
 */
@Composable
fun GlassGroupIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    tint: Color = Color.White,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val resolvedTint = if (enabled) tint else Color.White.copy(alpha = 0.32f)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle frosted blurry glow under the crisp icon
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedTint.copy(alpha = 0.32f),
            modifier = Modifier
                .size(iconSize + 5.dp)
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(5.dp)
                    } else {
                        Modifier.alpha(0.2f)
                    }
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Top-center frosted glass pill shown while user taps and holds for 2.0x / 1.5x speed playback.
 */
@Composable
fun HoldSpeedGlassPill(
    visible: Boolean,
    activeSpeed: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hold_speed_chevrons")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hold_pulse"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier
    ) {
        GlassShadeSurface(
            shape = RoundedCornerShape(50),
            tintColor = Color(0xA6191B24),
            highlightAlpha = 0.42f
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FastForward,
                    contentDescription = null,
                    tint = FoxAmber.copy(alpha = pulseAlpha),
                    modifier = Modifier.size(20.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${activeSpeed}x Speed",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Slide ◄ 1.5x  •  2.0x ►",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

/**
 * Left/Right vertical glass slider meter for Brightness & Volume gestures (MX Player / VLC style).
 */
@Composable
fun VerticalGlassMeter(
    visible: Boolean,
    isBrightness: Boolean,
    fraction: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val icon = when {
        isBrightness -> Icons.Filled.Brightness6
        clamped <= 0.01f -> Icons.Filled.VolumeOff
        else -> Icons.Filled.VolumeUp
    }
    val accent = if (isBrightness) FoxAmber else AiSparkEmerald

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        GlassShadeSurface(
            shape = RoundedCornerShape(28.dp),
            tintColor = Color(0xA6171922),
            highlightAlpha = 0.34f
        ) {
            Column(
                modifier = Modifier
                    .width(58.dp)
                    .padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(110.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(clamped)
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Left/Right circular glass burst shown on double-tap rewind/forward.
 */
@Composable
fun DoubleTapSeekGlassBadge(
    visible: Boolean,
    isRewind: Boolean,
    secondsAccumulated: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier
    ) {
        GlassShadeSurface(
            shape = RoundedCornerShape(36.dp),
            tintColor = Color(0x9C1A1C24),
            highlightAlpha = 0.36f
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isRewind) Icons.Filled.FastRewind else Icons.Filled.FastForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = if (isRewind) "-${secondsAccumulated}s" else "+${secondsAccumulated}s",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Compact glass pill showing live clock + real device battery level & charging glyph.
 */
@Composable
fun GlassStatusClockBatteryPill(
    clockText: String,
    batteryPct: Int,
    isCharging: Boolean,
    modifier: Modifier = Modifier
) {
    GlassShadeSurface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        tintColor = Color(0x78181A22),
        highlightAlpha = 0.22f
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (clockText.isNotBlank()) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
            if (batteryPct in 0..100) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryFull,
                        contentDescription = null,
                        tint = when {
                            isCharging -> AiSparkEmerald
                            batteryPct <= 20 -> NetflixCrimson
                            else -> Color.White.copy(alpha = 0.85f)
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$batteryPct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

/**
 * Auto-play next episode frosted glass prompt shown when an episode ends.
 */
@Composable
fun AutoPlayNextGlassCard(
    visible: Boolean,
    countdownSec: Int,
    nextTitle: String,
    onPlayNow: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.95f),
        exit = fadeOut(),
        modifier = modifier
    ) {
        GlassShadeSurface(
            shape = RoundedCornerShape(20.dp),
            tintColor = Color(0xBD171922),
            highlightAlpha = 0.34f
        ) {
            Column(
                modifier = Modifier
                    .width(260.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Up Next in ${countdownSec}s",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = FoxAmber
                )
                Text(
                    text = nextTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCancel)
                            .testTag("player_autonext_cancel"),
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 12.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onPlayNow)
                            .testTag("player_autonext_play"),
                        shape = RoundedCornerShape(50),
                        color = NetflixCrimson
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Play",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
