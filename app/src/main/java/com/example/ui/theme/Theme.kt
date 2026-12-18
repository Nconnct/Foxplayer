package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val FoxDarkColorScheme = darkColorScheme(
    primary = NetflixCrimson,
    onPrimary = TextPrimary,
    primaryContainer = NetflixCrimsonDark,
    onPrimaryContainer = TextPrimary,
    secondary = FoxAmber,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF331B12),
    onSecondaryContainer = FoxAmber,
    tertiary = AiSparkEmerald,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    outlineVariant = TextMuted
)

val FoxShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun FoxPlayerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FoxDarkColorScheme,
        typography = FoxTypography,
        shapes = FoxShapes,
        content = content
    )
}
