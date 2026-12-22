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
            primary = animatedAccent.text,
            onPrimary = readableOn(animatedAccent.text),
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
            surfaceContainer = Color(0xFF181B21),
            surfaceContainerLow = Color(0xFF13161B),
            surfaceContainerLowest = Color(0xFF0A0C0F),
            surfaceBright = Color(0xFF2A2F3A),
            surfaceDim = SculptPalette.CanvasDark,
            // No tonal tint: Material's default tint would wash every elevated surface purple.
            surfaceTint = Color.Transparent,
            secondary = animatedAccent.text,
            onSecondary = readableOn(animatedAccent.text),
            secondaryContainer = animatedAccent.softContainer,
            onSecondaryContainer = animatedAccent.onSoftContainer,
            tertiary = SculptPalette.GluteRose,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3A1626),
            onTertiaryContainer = Color(0xFFFFB3CD),
            error = Color(0xFFFF8A80),
            onError = Color(0xFF3B0A06),
            errorContainer = Color(0xFF5C1712),
            onErrorContainer = Color(0xFFFFDAD5),
            outline = SculptPalette.BorderDark,
            outlineVariant = Color(0xFF1F232B),
            inverseSurface = SculptPalette.InkPrimaryDark,
            inverseOnSurface = SculptPalette.CanvasDark,
            inversePrimary = animatedAccent.onSoftContainer,
            scrim = Color.Black
        )
    } else {
        lightColorScheme(
            primary = animatedAccent.text,
            onPrimary = readableOn(animatedAccent.text),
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
            surfaceContainer = Color(0xFFF2F4F7),
            surfaceContainerLow = Color(0xFFFAFBFC),
            surfaceContainerLowest = Color.White,
            surfaceBright = Color.White,
            surfaceDim = Color(0xFFE6E9EF),
            // No tonal tint: Material's default tint would wash every elevated surface purple.
            surfaceTint = Color.Transparent,
            secondary = animatedAccent.text,
            onSecondary = readableOn(animatedAccent.text),
            secondaryContainer = animatedAccent.softContainer,
            onSecondaryContainer = animatedAccent.onSoftContainer,
            tertiary = SculptPalette.GluteRose,
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFCE4EE),
            onTertiaryContainer = Color(0xFF8A1F4A),
            error = Color(0xFFC62828),
            onError = Color.White,
            errorContainer = Color(0xFFFDE7E6),
            onErrorContainer = Color(0xFF7A1410),
            outline = SculptPalette.BorderLight,
            outlineVariant = Color(0xFFEEF0F4),
            inverseSurface = SculptPalette.InkPrimaryLight,
            inverseOnSurface = SculptPalette.CanvasLight,
            inversePrimary = animatedAccent.onSoftContainer,
            scrim = Color.Black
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
