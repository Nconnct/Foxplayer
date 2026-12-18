package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppThemeMode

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

private val FoxLightColorScheme = lightColorScheme(
    primary = NetflixCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD8),
    onPrimaryContainer = Color(0xFF410002),
    secondary = FoxAmberLightTheme,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5DA),
    onSecondaryContainer = Color(0xFF3B1200),
    tertiary = AiSparkEmeraldLightTheme,
    background = PearlBg,
    onBackground = LightTextPrimary,
    surface = PearlSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = PearlElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderHairline,
    outlineVariant = LightTextMuted
)

@Immutable
data class FoxExtendedColors(
    val isDark: Boolean,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val backdropBase: Color,
    val cardSurface: Color,
    val dialogSurface: Color,
    val divider: Color,
    val glassTint: Color,
    val glassTintElevated: Color,
    val glassTopSheen: Color,
    val glassBottomWash: Color,
    val glassRimStart: Color,
    val glassRimMiddle: Color,
    val glassShadowColor: Color,
    val accentCoral: Color,
    val accentEmerald: Color,
    val navDockTint: Color,
    val navPillActiveBg: Color
)

private val DarkFoxExtendedColors = FoxExtendedColors(
    isDark = true,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    backdropBase = Color(0xFF0E0E12),
    cardSurface = ObsidianSurface,
    dialogSurface = ObsidianElevated,
    divider = BorderHairline,
    glassTint = Color(0x941E202B),
    glassTintElevated = Color(0xCE232530),
    glassTopSheen = Color.White.copy(alpha = 0.12f),
    glassBottomWash = Color(0xA811131A),
    glassRimStart = Color.White.copy(alpha = 0.28f),
    glassRimMiddle = Color.White.copy(alpha = 0.06f),
    glassShadowColor = Color.Black,
    accentCoral = FoxAmber,
    accentEmerald = AiSparkEmerald,
    navDockTint = Color(0xBD1D1F28),
    navPillActiveBg = Color.White.copy(alpha = 0.13f)
)

private val LightFoxExtendedColors = FoxExtendedColors(
    isDark = false,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    backdropBase = PearlBg,
    cardSurface = PearlSurface,
    dialogSurface = PearlSurface,
    divider = LightBorderHairline,
    glassTint = Color(0xCEFFFFFF),
    glassTintElevated = Color(0xEBFFFFFF),
    glassTopSheen = Color.White.copy(alpha = 0.72f),
    glassBottomWash = Color(0xCCEAEFF8),
    glassRimStart = Color.White.copy(alpha = 0.95f),
    glassRimMiddle = Color(0x1C141824),
    glassShadowColor = Color(0x33141824),
    accentCoral = FoxAmberLightTheme,
    accentEmerald = AiSparkEmeraldLightTheme,
    navDockTint = Color(0xDCF7F8FC),
    navPillActiveBg = NetflixCrimson.copy(alpha = 0.11f)
)

val LocalFoxColors = staticCompositionLocalOf { DarkFoxExtendedColors }

object FoxTheme {
    val colors: FoxExtendedColors
        @Composable
        get() = LocalFoxColors.current

    val mediaPalette: MediaPalette
        @Composable
        get() = LocalDynamicMediaPalette.current
}

val FoxShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun FoxPlayerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    activePalette: MediaPalette? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val extendedColors = if (useDark) DarkFoxExtendedColors else LightFoxExtendedColors
    val colorScheme = if (useDark) FoxDarkColorScheme else FoxLightColorScheme
    val resolvedPalette = activePalette ?: if (useDark) DefaultMediaPalettes.Dark else DefaultMediaPalettes.Light

    CompositionLocalProvider(
        LocalFoxColors provides extendedColors,
        LocalDynamicMediaPalette provides resolvedPalette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FoxTypography,
            shapes = FoxShapes,
            content = content
        )
    }
}
