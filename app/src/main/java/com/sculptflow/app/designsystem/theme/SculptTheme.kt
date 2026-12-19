package com.sculptflow.app.designsystem.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sculptflow.domain.model.WorkoutDayType

val LocalSplitAccent = staticCompositionLocalOf {
    WorkoutDayType.PULL.accentColors(darkTheme = false)
}

val LocalReducedMotion = staticCompositionLocalOf { false }

val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun SculptTheme(
    activeDayType: WorkoutDayType = WorkoutDayType.PULL,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val targetAccent = activeDayType.accentColors(darkTheme)

    val animatedPrimary = animateColorAsState(
        targetValue = targetAccent.primary,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "splitPrimary"
    )
    val animatedSoft = animateColorAsState(
        targetValue = targetAccent.softContainer,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "splitSoft"
    )
    val animatedOnSoft = animateColorAsState(
        targetValue = targetAccent.onSoftContainer,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "splitOnSoft"
    )

    val animatedAccent = SplitAccent(
        primary = animatedPrimary.value,
        softContainer = animatedSoft.value,
        onSoftContainer = animatedOnSoft.value
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = animatedAccent.primary,
            onPrimary = Color.White,
            primaryContainer = animatedAccent.softContainer,
            onPrimaryContainer = animatedAccent.onSoftContainer,
            background = SculptPalette.CanvasDark,
            onBackground = SculptPalette.InkPrimaryDark,
            surface = SculptPalette.SurfaceDark,
            onSurface = SculptPalette.InkPrimaryDark,
            surfaceVariant = SculptPalette.SurfaceMutedDark,
            onSurfaceVariant = SculptPalette.InkSecondaryDark,
            surfaceContainerHighest = Color(0xFF262B35),
            surfaceContainerHigh = Color(0xFF1C2028),
            outline = SculptPalette.BorderDark
        )
    } else {
        lightColorScheme(
            primary = animatedAccent.primary,
            onPrimary = Color.White,
            primaryContainer = animatedAccent.softContainer,
            onPrimaryContainer = animatedAccent.onSoftContainer,
            background = SculptPalette.CanvasLight,
            onBackground = SculptPalette.InkPrimaryLight,
            surface = SculptPalette.SurfaceLight,
            onSurface = SculptPalette.InkPrimaryLight,
            surfaceVariant = SculptPalette.SurfaceMutedLight,
            onSurfaceVariant = SculptPalette.InkSecondaryLight,
            surfaceContainerHighest = Color(0xFFE3E7EE),
            surfaceContainerHigh = Color(0xFFEDF0F5),
            outline = SculptPalette.BorderLight
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalSplitAccent provides animatedAccent,
        LocalReducedMotion provides reducedMotion,
        LocalDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SculptTypography
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}
