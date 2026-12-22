package com.sculptflow.app.designsystem.theme

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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

/** One radius per role: 20 for cards, 12 for things inside a card, full pills for chips and buttons. */
object SculptShapes {
    val SheetRadius = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val CardRadius = RoundedCornerShape(20.dp)
    val RowRadius = CardRadius
    val InnerThumbRadius = RoundedCornerShape(12.dp)
    val PillRadius = RoundedCornerShape(999.dp)
}

object SculptMotion {
    const val DURATION_INSTANT_MS = 90
    const val DURATION_EXIT_FAST_MS = 130
    const val DURATION_FAST_MS = 180
    const val DURATION_EXIT_NORMAL_MS = 180
    const val DURATION_TAB_SLIDE_MS = 220
    const val DURATION_NAV_ENTER_MS = 260
    const val DURATION_NAV_EXIT_MS = 180
    const val DURATION_MODAL_ENTER_MS = 320
    const val DURATION_MODAL_EXIT_MS = 210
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

    fun <T> fastExitTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else DURATION_EXIT_FAST_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> normalTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else DURATION_NORMAL_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> exitTween(reducedMotion: Boolean) = tween<T>(
        durationMillis = if (reducedMotion) 0 else DURATION_EXIT_NORMAL_MS,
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

    // --- Shared screen, tab, modal & accordion transitions ---

    fun navEnter(forward: Boolean, reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS))
        } else {
            slideInHorizontally(
                animationSpec = tween(DURATION_NAV_ENTER_MS, easing = FastOutSlowInEasing),
                initialOffsetX = { w -> if (forward) w / 6 else -w / 6 }
            ) + fadeIn(tween(CROSSFADE_DURATION_MS, easing = FastOutSlowInEasing))
        }

    fun navExit(forward: Boolean, reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            slideOutHorizontally(
                animationSpec = tween(DURATION_NAV_EXIT_MS, easing = FastOutSlowInEasing),
                targetOffsetX = { w -> if (forward) -w / 7 else w / 7 }
            ) + fadeOut(tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing))
        }

    fun navPopEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS))
        } else {
            slideInHorizontally(
                animationSpec = tween(DURATION_NAV_ENTER_MS, easing = FastOutSlowInEasing),
                initialOffsetX = { w -> -w / 6 }
            ) + fadeIn(tween(CROSSFADE_DURATION_MS, easing = FastOutSlowInEasing))
        }

    fun navPopExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            slideOutHorizontally(
                animationSpec = tween(DURATION_NAV_EXIT_MS, easing = FastOutSlowInEasing),
                targetOffsetX = { w -> w / 5 }
            ) + fadeOut(tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing))
        }

    fun modalEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS))
        } else {
            slideInVertically(
                animationSpec = tween(DURATION_MODAL_ENTER_MS, easing = FastOutSlowInEasing),
                initialOffsetY = { h -> h / 4 }
            ) + fadeIn(tween(CROSSFADE_DURATION_MS, easing = FastOutSlowInEasing))
        }

    fun modalExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            slideOutVertically(
                animationSpec = tween(DURATION_MODAL_EXIT_MS, easing = FastOutSlowInEasing),
                targetOffsetY = { h -> h / 4 }
            ) + fadeOut(tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing))
        }

    fun modalBackdropExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            fadeOut(tween(DURATION_EXIT_NORMAL_MS, easing = FastOutSlowInEasing)) +
                scaleOut(
                    animationSpec = tween(DURATION_EXIT_NORMAL_MS, easing = FastOutSlowInEasing),
                    targetScale = 0.97f
                )
        }

    fun modalBackdropPopEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS))
        } else {
            fadeIn(tween(DURATION_TAB_SLIDE_MS, easing = FastOutSlowInEasing)) +
                scaleIn(
                    animationSpec = tween(DURATION_TAB_SLIDE_MS, easing = FastOutSlowInEasing),
                    initialScale = 0.97f
                )
        }

    fun directionalTabTransform(forward: Boolean, reducedMotion: Boolean): ContentTransform =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS)) togetherWith fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            val enter = slideInHorizontally(
                animationSpec = tween(DURATION_TAB_SLIDE_MS, easing = FastOutSlowInEasing),
                initialOffsetX = { w -> if (forward) w / 8 else -w / 8 }
            ) + fadeIn(tween(DURATION_FAST_MS, easing = FastOutSlowInEasing))
            val exit = slideOutHorizontally(
                animationSpec = tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing),
                targetOffsetX = { w -> if (forward) -w / 10 else w / 10 }
            ) + fadeOut(tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing))
            enter togetherWith exit
        }

    fun labelCrossfadeTransform(reducedMotion: Boolean): ContentTransform =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS)) togetherWith fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            val enter = fadeIn(tween(DURATION_FAST_MS, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(DURATION_FAST_MS, easing = FastOutSlowInEasing)) { h -> h / 4 }
            val exit = fadeOut(tween(DURATION_INSTANT_MS, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(DURATION_INSTANT_MS, easing = FastOutSlowInEasing)) { h -> -h / 4 }
            enter togetherWith exit
        }

    fun iconSwapTransform(reducedMotion: Boolean): ContentTransform =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS)) togetherWith fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            val enter = scaleIn(
                animationSpec = snappySpring(),
                initialScale = 0.65f
            ) + fadeIn(tween(DURATION_FAST_MS, easing = FastOutSlowInEasing))
            val exit = scaleOut(
                animationSpec = tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing),
                targetScale = 0.7f
            ) + fadeOut(tween(DURATION_INSTANT_MS, easing = FastOutSlowInEasing))
            enter togetherWith exit
        }

    fun expandRevealEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS))
        } else {
            expandVertically(animationSpec = gentleSpring()) +
                fadeIn(tween(DURATION_FAST_MS, easing = FastOutSlowInEasing))
        }

    fun expandRevealExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            shrinkVertically(animationSpec = tween(DURATION_EXIT_NORMAL_MS, easing = FastOutSlowInEasing)) +
                fadeOut(tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing))
        }

    fun dockEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_INSTANT_MS))
        } else {
            fadeIn(tween(DURATION_FAST_MS, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(DURATION_TAB_SLIDE_MS, easing = FastOutSlowInEasing)) { it / 2 }
        }

    fun dockExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_INSTANT_MS))
        } else {
            fadeOut(tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(DURATION_EXIT_FAST_MS, easing = FastOutSlowInEasing)) { it / 2 }
        }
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
