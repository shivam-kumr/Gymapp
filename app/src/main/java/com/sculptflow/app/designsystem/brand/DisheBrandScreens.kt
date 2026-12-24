package com.sculptflow.app.designsystem.brand

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * The rising path from the design, drawn in its 390 × 440 box and stretched to fit:
 * a dotted sand line to the far summit, a coral line up to the goal plate, and
 * three milestones (passed, goal, next).
 */
fun DrawScope.drawDisheRisingPath(progress: Float) {
    val sx = size.width / 390f
    val sy = size.height / 440f
    val s = minOf(sx, sy)
    fun p(x: Float, y: Float) = Offset(x * sx, y * sy)

    // M-10 410 C 80 410, 90 300, 170 280 S 250 180, 300 150 S 360 70, 352 46
    val full = Path().apply {
        moveTo(-10f * sx, 410f * sy)
        cubicTo(80f * sx, 410f * sy, 90f * sx, 300f * sy, 170f * sx, 280f * sy)
        cubicTo(250f * sx, 260f * sy, 250f * sx, 180f * sy, 300f * sx, 150f * sy)
        cubicTo(350f * sx, 120f * sy, 360f * sx, 70f * sy, 352f * sx, 46f * sy)
    }
    // The same curve as [full], cut at the goal plate, so the line stays on the dots.
    val travelled = Path().apply {
        moveTo(-10f * sx, 410f * sy)
        cubicTo(80f * sx, 410f * sy, 90f * sx, 300f * sy, 170f * sx, 280f * sy)
        cubicTo(242f * sx, 262f * sy, 249.2f * sx, 195.4f * sy, 286.4f * sx, 160.4f * sy)
    }

    drawPath(
        path = full,
        color = DisheBrand.Sand.copy(alpha = 0.55f),
        style = Stroke(
            width = 2.5f * s,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f * s, 9f * s))
        )
    )

    val shown = if (progress >= 1f) {
        travelled
    } else {
        val measure = PathMeasure().apply { setPath(travelled, false) }
        Path().also { measure.getSegment(0f, measure.length * progress, it, true) }
    }
    drawPath(path = shown, color = DisheBrand.Coral, style = Stroke(width = 3.5f * s, cap = StrokeCap.Round))

    fun milestone(center: Offset, radius: Float) {
        drawCircle(color = DisheBrand.Carbon, radius = radius * s, center = center)
        drawCircle(color = DisheBrand.Sand, radius = radius * s, center = center, style = Stroke(width = 2.5f * s))
    }
    milestone(p(170f, 280f), 6f)
    milestone(p(352f, 46f), 7f)
    // The goal plate arrives with the line.
    val goalAlpha = ((progress - 0.85f) / 0.15f).coerceIn(0f, 1f)
    drawCircle(color = DisheBrand.Coral.copy(alpha = goalAlpha), radius = 11f * s, center = p(286.4f, 160.4f))
}

/**
 * The brand screens are always dark, whatever the app theme: light status/navigation bar icons
 * while one is showing, handed back to the theme when it goes.
 */
@Composable
fun DisheLightSystemBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = (view.context as? Activity)?.window ?: return
    val themeIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
    DisposableEffect(window, themeIsDark) {
        onDispose {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !themeIsDark
                isAppearanceLightNavigationBars = !themeIsDark
            }
        }
    }
}
