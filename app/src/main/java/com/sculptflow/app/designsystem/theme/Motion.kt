package com.sculptflow.app.designsystem.theme

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

object SculptShapes {
    val SheetRadius = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val CardRadius = RoundedCornerShape(20.dp)
    val RowRadius = RoundedCornerShape(18.dp)
    val InnerThumbRadius = RoundedCornerShape(12.dp)
    val PillRadius = RoundedCornerShape(999.dp)
    val BadgeRadius = RoundedCornerShape(8.dp)
}

object SculptMotion {
    const val DURATION_INSTANT_MS = 90
    const val DURATION_FAST_MS = 180
    const val DURATION_NORMAL_MS = 320
    const val DURATION_SLOW_MS = 560

    const val DAY_MORPH_DURATION_MS = 260
    const val CROSSFADE_DURATION_MS = 200
    const val PRESS_SCALE = 0.96f
    const val CARD_PRESS_SCALE = 0.975f

    fun <T> dayColorSpec(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else DAY_MORPH_DURATION_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> fastTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else DURATION_FAST_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> normalTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else DURATION_NORMAL_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> slowTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else DURATION_SLOW_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessLow
    )

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.55f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> releaseSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Tactile spring press scale using GPU graphicsLayer transform (no layout shift).
 * Automatically no-ops when Android Reduced Motion is enabled.
 */
fun Modifier.sculptPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = SculptMotion.PRESS_SCALE
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) pressedScale else 1f,
        animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
        label = "sculptPressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Vertical rolling numeric transition (e.g., countdown clock, kg weight, reps, counter pills)
 * honoring Reduced Motion automatically.
 */
@Composable
fun <T> RollingNumericContent(
    targetState: T,
    label: String = "rollingNumber",
    ascendingByComparison: ((old: T, new: T) -> Boolean)? = null,
    content: @Composable (T) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = targetState,
        transitionSpec = {
            if (reducedMotion) {
                ContentTransform(fadeIn(tween(90)), fadeOut(tween(90)))
            } else {
                val up = ascendingByComparison?.invoke(initialState, this.targetState) ?: true
                val slideIn = slideInVertically(tween(170)) { h -> if (up) h / 2 else -h / 2 } + fadeIn(tween(170))
                val slideOut = slideOutVertically(tween(150)) { h -> if (up) -h / 2 else h / 2 } + fadeOut(tween(130))
                ContentTransform(slideIn, slideOut)
            }
        },
        label = label
    ) { value ->
        content(value)
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale == 0f
    }
}
