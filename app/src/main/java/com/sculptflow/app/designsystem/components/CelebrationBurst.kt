package com.sculptflow.app.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class ConfettiRibbon(
    val originX: Float,
    val angle: Float,
    val speed: Float,
    val spin: Float,
    val width: Float,
    val height: Float,
    val wobble: Float,
    val color: Color
)

/**
 * The app's single celebration effect: two soft confetti cannons from the lower corners with
 * gravity, spin and a gentle flutter. Used for personal records and the perk scratch-card
 * reveal so every "you did it" moment shares one visual language.
 *
 * Draws nothing when Reduced Motion is on. [trigger] restarts the burst whenever it changes.
 */
@Composable
fun CelebrationBurst(
    trigger: Any?,
    modifier: Modifier = Modifier,
    palette: List<Color> = DefaultCelebrationPalette,
    durationMs: Int = 2_200
) {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion || trigger == null) return

    val progress = remember(trigger) { Animatable(0f) }
    val ribbons = remember(trigger) {
        val rnd = Random(trigger.hashCode())
        List(70) { i ->
            val fromLeft = i % 2 == 0
            // Fire up and inwards, fanned between ~55° and ~85° from horizontal.
            val base = (55 + rnd.nextFloat() * 30) * (PI.toFloat() / 180f)
            ConfettiRibbon(
                originX = if (fromLeft) 0.04f else 0.96f,
                angle = if (fromLeft) -base else -(PI.toFloat() - base),
                speed = 0.9f + rnd.nextFloat() * 0.75f,
                spin = (rnd.nextFloat() - 0.5f) * 900f,
                width = 5f + rnd.nextFloat() * 5f,
                height = 9f + rnd.nextFloat() * 8f,
                wobble = rnd.nextFloat() * 6.28f,
                color = palette[i % palette.size]
            )
        }
    }

    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMs, easing = LinearEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        if (t >= 1f || size.width <= 1f) return@Canvas
        val launchSpeed = size.height * 1.25f
        val gravity = size.height * 1.9f
        val fade = if (t > 0.72f) ((1f - t) / 0.28f).coerceIn(0f, 1f) else 1f
        ribbons.forEach { r ->
            // Drag eases the horizontal travel so pieces drift down rather than fly off.
            val vx = cos(r.angle) * launchSpeed * r.speed
            val vy = sin(r.angle) * launchSpeed * r.speed
            val x = size.width * r.originX + vx * t * (1f - 0.45f * t) +
                sin(r.wobble + t * 14f) * 10f
            val y = size.height * 0.98f + vy * t + 0.5f * gravity * t * t
            rotate(degrees = r.spin * t, pivot = Offset(x, y)) {
                drawRect(
                    color = r.color.copy(alpha = fade),
                    topLeft = Offset(x - r.width * density * 0.35f, y - r.height * density * 0.35f),
                    size = Size(r.width * density * 0.7f, r.height * density * 0.7f)
                )
            }
        }
    }
}

val DefaultCelebrationPalette = listOf(
    SculptPalette.PeachPrimary,
    SculptPalette.PushPrimary,
    SculptPalette.PullPrimary,
    SculptPalette.CardioPrimary,
    SculptPalette.GluteRose,
    Color(0xFFFFF1E6)
)
