package com.sculptflow.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.sculptPressScale
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Held down: the first repeat after 0.4 s, then 15% faster each step, down to about 28 a second. */
private const val HOLD_START_MS = 400L
private const val HOLD_FIRST_GAP_MS = 180L
private const val HOLD_FASTEST_GAP_MS = 35L
private const val HOLD_SPEED_UP = 0.85

/**
 * The + and − behaviour of most apps, for every stepper in dishé: a tap is one step; held down, it
 * keeps stepping and speeds up the longer it is held. A tap counts when the finger lifts, so starting
 * a scroll on the button does nothing. Stops by itself once [enabled] turns false (at a limit).
 *
 * Use it in place of `clickable` on the button. [interactionSource] drives the press look.
 */
fun Modifier.repeatingClickable(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    onStep: () -> Unit
): Modifier = composed {
    val latestStep by rememberUpdatedState(onStep)
    val latestEnabled by rememberUpdatedState(enabled)
    this
        .pointerInput(interactionSource) {
            coroutineScope {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (!latestEnabled) return@awaitEachGesture
                    val press = PressInteraction.Press(down.position)
                    interactionSource.tryEmit(press)
                    var held = false
                    val repeating = launch {
                        delay(HOLD_START_MS)
                        held = true
                        var gap = HOLD_FIRST_GAP_MS
                        while (latestEnabled) {
                            latestStep()
                            delay(gap)
                            gap = (gap * HOLD_SPEED_UP).toLong().coerceAtLeast(HOLD_FASTEST_GAP_MS)
                        }
                    }
                    val up = waitForUpOrCancellation()
                    repeating.cancel()
                    if (up != null) {
                        up.consume()
                        if (!held && latestEnabled) latestStep()
                        interactionSource.tryEmit(PressInteraction.Release(press))
                    } else {
                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                    }
                }
            }
        }
        // TalkBack and switch access get a plain one-step click.
        .semantics(mergeDescendants = true) {
            if (role != null) this.role = role
            onClick(label = onClickLabel) {
                if (latestEnabled) latestStep()
                latestEnabled
            }
            if (!enabled) disabled()
        }
}

/**
 * A round + or − button that steps on tap and keeps stepping, faster and faster, while held.
 * Defaults look like Material's tonal icon button; pass [container] Transparent for a plain one.
 */
@Composable
fun HoldStepButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 52.dp,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    onStep: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .sculptPressScale(interaction, 0.9f)
            .clip(CircleShape)
            .background(container)
            .repeatingClickable(interactionSource = interaction, enabled = enabled, onStep = onStep)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) content else content.copy(alpha = 0.38f)
        )
    }
}
