package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FoxTheme
import com.example.ui.theme.NetflixCrimson

/**
 * Shared Fluid Glass surface adapting smoothly between Dark Obsidian Glass and Light Pearl Glass.
 * Renders a blurred frosted shade layer behind a crisp specular rim so foreground content stays sharp.
 */
@Composable
fun FluidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    tintColor: Color? = null,
    accentGlow: Color? = null,
    highlightAlpha: Float? = null,
    blurRadius: Dp = 18.dp,
    elevation: Dp? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val foxColors = FoxTheme.colors
    val isDark = foxColors.isDark
    val resolvedTint = tintColor?.let {
        if (isDark) it else foxColors.glassTint
    } ?: foxColors.glassTint
    val resolvedGlow = accentGlow ?: if (isDark) Color.White else NetflixCrimson
    val resolvedHighlight = highlightAlpha ?: if (isDark) 0.24f else 0.92f
    val resolvedElevation = elevation ?: if (isDark) 10.dp else 5.dp

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = resolvedHighlight),
            foxColors.glassRimMiddle,
            resolvedGlow.copy(alpha = if (isDark) 0.14f else 0.18f)
        )
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = resolvedElevation,
                shape = shape,
                ambientColor = foxColors.glassShadowColor,
                spotColor = foxColors.glassShadowColor
            )
            .clip(shape),
        propagateMinConstraints = true
    ) {
        // Blurred frosted liquid-glass shade layer underneath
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
                            foxColors.glassTopSheen,
                            resolvedTint,
                            foxColors.glassBottomWash
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            resolvedGlow.copy(alpha = if (isDark) 0.12f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.12f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.12f),
                    radius = size.maxDimension * 0.65f
                )
            }
        }

        // Crisp luminous rim border matching outer bounds
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = 0.85.dp, brush = rimBrush, shape = shape)
        )

        // Foreground content remains sharp and unblurred
        Box(content = content)
    }
}

/**
 * Tactile spring-animated frosted glass pill button.
 */
@Composable
fun FluidGlassPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color? = null,
    testTagName: String? = null
) {
    val foxColors = FoxTheme.colors
    val resolvedAccent = accentColor ?: foxColors.textPrimary
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fluid_pill_scale"
    )

    FluidGlassCard(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .widthIn(min = 240.dp, max = 288.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier),
        shape = RoundedCornerShape(50),
        tintColor = if (foxColors.isDark) Color(0xAD2D2F3B) else foxColors.glassTintElevated,
        accentGlow = resolvedAccent,
        highlightAlpha = if (foxColors.isDark) 0.32f else 0.95f
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = resolvedAccent,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = foxColors.textPrimary
            )
        }
    }
}

/**
 * Circular frosted glass icon button with soft blurry icon glow halo and >= 48dp accessible touch area.
 */
@Composable
fun FluidGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 44.dp,
    iconSize: Dp = 21.dp,
    tint: Color? = null,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val foxColors = FoxTheme.colors
    val resolvedTint = tint ?: foxColors.textPrimary
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fluid_circle_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .clip(CircleShape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        FluidGlassCard(
            modifier = Modifier.size(visualSize),
            shape = CircleShape,
            tintColor = if (foxColors.isDark) Color(0x96272935) else foxColors.glassTintElevated,
            accentGlow = resolvedTint,
            highlightAlpha = if (foxColors.isDark) 0.30f else 0.94f,
            blurRadius = 16.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedTint.copy(alpha = if (foxColors.isDark) 0.30f else 0.22f),
                    modifier = Modifier
                        .size(iconSize + 4.dp)
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(5.dp)
                            } else {
                                Modifier.alpha(0.20f)
                            }
                        )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) resolvedTint else resolvedTint.copy(alpha = 0.38f),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}
