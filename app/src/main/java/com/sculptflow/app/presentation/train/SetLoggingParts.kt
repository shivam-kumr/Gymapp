package com.sculptflow.app.presentation.train

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.usecase.NextTimeKind
import com.sculptflow.domain.usecase.NextTimeSuggestion
import com.sculptflow.domain.usecase.SetTarget

/*
 * Pieces the three logging paths share (Live Workout, the Train set table, the Form Guide), so
 * Hard, BW, Plates and the next-time line read and behave the same wherever she logs.
 */

/** "Remaining sets eased to 36 kg × 10…", or null when nothing was eased or she typed every open set. */
fun easedTargetText(target: SetTarget, sets: List<WorkoutSetEntry>, weightUnit: WeightUnit): String? {
    val untouched = sets.any { !it.isCompleted && (it.weightKg == null || it.reps == null) }
    if (!target.isEased || !untouched) return null
    val load = target.weightKg?.let { "${weightUnit.formatValue(it)} ${weightUnit.suffix} × ${target.reps}" }
        ?: "${target.reps} reps"
    return "Remaining sets eased to $load. Change any of them if you feel good."
}

/** One line from how last time felt. It only suggests: nothing changes until she taps Use. */
fun nextTimeText(suggestion: NextTimeSuggestion, weightUnit: WeightUnit): String = when (suggestion.kind) {
    NextTimeKind.STEP_UP -> suggestion.weightKg
        ?.let { "Felt easy last time. You could try ${weightUnit.formatValue(it)} ${weightUnit.suffix} today." }
        ?: "Felt easy last time. You could try ${suggestion.reps} reps today."
    NextTimeKind.SAME -> "Felt right last time. Same again today."
    NextTimeKind.FELT_HARD -> if (suggestion.lastHardOnHarderCycleDay) {
        "Felt hard last time, on a likely harder day of your cycle. Same weight today."
    } else {
        "Felt hard last time. Same weight today."
    }
    NextTimeKind.LIGHTER_OPTION -> "Felt hard the last two times. You could start a little lighter today."
}

/** The button for a suggestion she can use, like "Use 42.5 kg", or null. */
fun nextTimeUseLabel(suggestion: NextTimeSuggestion, weightUnit: WeightUnit): String? = when {
    suggestion.kind != NextTimeKind.STEP_UP && suggestion.kind != NextTimeKind.LIGHTER_OPTION -> null
    suggestion.weightKg != null -> "Use ${weightUnit.formatValue(suggestion.weightKg!!)} ${weightUnit.suffix}"
    suggestion.reps != null -> "Use ${suggestion.reps} reps"
    else -> null
}

/** Puts the suggestion into the sets she hasn't done yet, leaving anything she typed alone. */
fun applyNextTime(sets: List<WorkoutSetEntry>, suggestion: NextTimeSuggestion): List<WorkoutSetEntry> =
    sets.map { set ->
        when {
            set.isCompleted -> set
            suggestion.weightKg != null && set.weightKg == null ->
                set.copy(weightKg = suggestion.weightKg, autoFilledWeight = false)
            suggestion.reps != null && set.reps == null ->
                set.copy(reps = suggestion.reps, autoFilledReps = false)
            else -> set
        }
    }

/** True once every open set already holds the suggestion (or there is nothing left to fill). */
fun nextTimeApplied(sets: List<WorkoutSetEntry>, suggestion: NextTimeSuggestion): Boolean {
    val open = sets.filter { !it.isCompleted }
    if (open.isEmpty()) return true
    return when {
        suggestion.weightKg != null -> open.all { it.weightKg != null }
        suggestion.reps != null -> open.all { it.reps != null }
        else -> true
    }
}

/** BW for the sets still to do: all open sets bodyweight, or back to the plan when they already are. */
fun toggleBodyweight(sets: List<WorkoutSetEntry>): List<WorkoutSetEntry> {
    val open = sets.filter { !it.isCompleted }
    val allBw = open.isNotEmpty() && open.all { it.weightKg == 0.0 }
    return sets.map { set ->
        if (set.isCompleted) set else set.copy(weightKg = if (allBw) null else 0.0, autoFilledWeight = false)
    }
}

fun isBodyweightOpen(sets: List<WorkoutSetEntry>): Boolean {
    val open = sets.filter { !it.isCompleted }
    return open.isNotEmpty() && open.all { it.weightKg == 0.0 }
}

@Composable
fun NextTimeHintLine(
    suggestion: NextTimeSuggestion?,
    weightUnit: WeightUnit,
    showUse: Boolean,
    onUse: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (suggestion == null) return
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val useLabel = nextTimeUseLabel(suggestion, weightUnit)?.takeIf { showUse && onUse != null }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = nextTimeText(suggestion, weightUnit),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (useLabel != null && onUse != null) {
            Surface(
                shape = SculptShapes.PillRadius,
                color = accent.softContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(SculptShapes.PillRadius)
                    .clickable {
                        focusManager.clearFocus()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUse()
                    }
            ) {
                Text(
                    text = useLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent.onSoftContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Compact, temporary, non-blocking in-app pill shown when selecting Hard eases eligible remaining
 * planned sets. Never dims the background, never blocks taps outside, and announces politely.
 */
@Composable
fun DifficultyFeedbackPill(
    message: String?,
    modifier: Modifier = Modifier,
    slideFromTop: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val darkTheme = LocalDarkTheme.current
    val accent = LocalSplitAccent.current
    val bg = if (darkTheme) SculptPalette.SurfaceMutedDark else SculptPalette.InkPrimaryLight
    val border = if (darkTheme) Color.White.copy(alpha = 0.14f) else accent.primary.copy(alpha = 0.35f)
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = if (reducedMotion) {
            fadeIn(tween(SculptMotion.DURATION_INSTANT_MS))
        } else {
            fadeIn(SculptMotion.fastTween(false)) +
                slideInVertically(SculptMotion.fastTween(false)) { if (slideFromTop) -it / 2 else it / 2 }
        },
        exit = fadeOut(
            if (reducedMotion) tween(SculptMotion.DURATION_INSTANT_MS) else SculptMotion.fastExitTween(false)
        ),
        modifier = modifier
    ) {
        Surface(
            shape = SculptShapes.PillRadius,
            color = bg,
            border = BorderStroke(1.dp, border),
            shadowElevation = 6.dp,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent.primary)
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 2
                )
            }
        }
    }
}
