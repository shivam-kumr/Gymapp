package com.sculptflow.app.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.accentColors
import com.sculptflow.domain.model.WorkoutDayType

/**
 * Animated split-aware atmospheric studio background.
 * Smoothly shifts top-right and bottom-left accent washes whenever the user switches
 * splits (Stretch / Pull / Push / Legs / Peach / Cardio) or main destinations.
 */
@Composable
fun AmbientAuraBackground(
    activeDayType: WorkoutDayType,
    modifier: Modifier = Modifier,
    overridePrimaryAccent: Color? = null,
    overrideSecondaryAccent: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val baseCanvas = if (darkTheme) SculptPalette.CanvasDark else SculptPalette.CanvasLight
    val splitAccent = activeDayType.accentColors(darkTheme).primary

    val targetSecondary = when (activeDayType) {
        WorkoutDayType.STRETCH -> Color(0xFF06B6D4)
        WorkoutDayType.PULL -> Color(0xFF10B981)
        WorkoutDayType.PUSH -> Color(0xFFF97316)
        WorkoutDayType.LEGS -> SculptPalette.GluteRose
        WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> SculptPalette.GluteRose
        WorkoutDayType.REST_CARDIO -> Color(0xFFEA580C)
    }

    val topAuraColor by animateColorAsState(
        targetValue = overridePrimaryAccent ?: splitAccent,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "ambientTopAura"
    )
    val bottomAuraColor by animateColorAsState(
        targetValue = overrideSecondaryAccent ?: targetSecondary,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "ambientBottomAura"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseCanvas)
    ) {
        // The two soft glows are drawn into a layer of their own that the GPU keeps between frames,
        // so scrolling or ticking a set on top of them reuses the picture instead of repainting two
        // full-screen gradients every frame. The layer is redrawn only while the day colour changes.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            val topAlpha = if (darkTheme) 0.28f else 0.20f
            val midTopAlpha = if (darkTheme) 0.11f else 0.08f
            val bottomAlpha = if (darkTheme) 0.20f else 0.14f

            drawRect(
                brush = Brush.radialGradient(
                    0.0f to topAuraColor.copy(alpha = topAlpha),
                    0.45f to topAuraColor.copy(alpha = midTopAlpha),
                    1.0f to Color.Transparent,
                    center = Offset(size.width * 0.86f, size.height * 0.06f),
                    radius = size.maxDimension * 0.68f
                )
            )

            drawRect(
                brush = Brush.radialGradient(
                    0.0f to bottomAuraColor.copy(alpha = bottomAlpha),
                    0.50f to bottomAuraColor.copy(alpha = bottomAlpha * 0.35f),
                    1.0f to Color.Transparent,
                    center = Offset(size.width * 0.14f, size.height * 0.88f),
                    radius = size.maxDimension * 0.64f
                )
            )
        }
        content()
    }
}

/**
 * Translucent glass-tinted Fittr card container with crisp hairline boundary so background
 * accent washes subtly shine through while preserving high-contrast readability.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = SculptShapes.CardRadius,
    tintAlpha: Float? = null,
    blurRadius: Dp = 0.dp,
    elevation: Dp = 0.dp,
    showBorder: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val darkTheme = LocalDarkTheme.current

    val defaultGlassAlpha = if (darkTheme) 0.89f else 0.93f
    val cardColor = MaterialTheme.colorScheme.surface.copy(
        alpha = (tintAlpha ?: defaultGlassAlpha).coerceIn(0.82f, 1f)
    )
    val hairlineBorderColor = if (darkTheme) {
        SculptPalette.BorderDark
    } else {
        SculptPalette.BorderLight
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = cardColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (showBorder) BorderStroke(0.9.dp, hairlineBorderColor) else null,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}
