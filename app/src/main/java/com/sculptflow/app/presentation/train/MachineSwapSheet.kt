package com.sculptflow.app.presentation.train

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.ExerciseAssetImage
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.usecase.SwapOption

/**
 * "Machine taken?": one tap swaps the exercise for today. Her usual swap comes first, each option
 * says what she lifted on it last time, and a swap within the same movement keeps her records and
 * goals counting. The plan for the rest of the day stays as it was.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MachineSwapSheet(
    shown: Exercise,
    original: Exercise?,
    options: List<SwapOption>,
    weightUnit: WeightUnit,
    onSwap: (originalId: String, replacement: Exercise?) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val planned = original ?: shown

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (original != null) "Swapped for today" else "Machine taken?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (original != null) {
                        "${shown.name} is standing in for ${planned.name}."
                    } else {
                        "Swap ${planned.name} for today. The rest of your plan stays the same."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (original != null) {
                SwapRow(
                    exercise = original,
                    lines = listOf("Back to the planned exercise"),
                    badges = emptyList(),
                    icon = { Icon(Icons.Rounded.Restore, contentDescription = null, tint = accent.text) },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwap(original.id, null)
                    }
                )
            }

            if (options.isEmpty()) {
                Text(
                    text = "No other exercise for this muscle is free to swap in right now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            options.forEach { option ->
                val lines = buildList {
                    val hint = option.lastHint
                    when {
                        hint?.weightKg != null -> add(
                            "Last time ${weightUnit.formatValue(hint!!.weightKg!!)} ${weightUnit.suffix}" +
                                (hint.repsLabel?.takeIf { it.isNotBlank() }?.let { " × ${compactRepsLabel(it)}" } ?: "")
                        )
                        option.suggestedStartKg != null -> add(
                            "Start around ${weightUnit.formatValue(option.suggestedStartKg!!)} ${weightUnit.suffix}"
                        )
                        else -> add("New for you · start light")
                    }
                }
                val badges = buildList {
                    when {
                        option.isUsual -> add("Your usual swap")
                        option.wasLastPick -> add("Used last time")
                    }
                    if (option.sharesRecords) add("Records carry over")
                }
                SwapRow(
                    exercise = option.exercise,
                    lines = lines,
                    badges = badges,
                    icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = accent.text) },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwap(planned.id, option.exercise)
                    }
                )
            }
        }
    }
}

private fun compactRepsLabel(raw: String): String {
    val values = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    return if (values.distinct().size == 1) values.first() else values.joinToString(", ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwapRow(
    exercise: Exercise,
    lines: List<String>,
    badges: List<String>,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val accent = LocalSplitAccent.current
    Surface(
        shape = SculptShapes.CardRadius,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(SculptShapes.CardRadius)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseAssetImage(
                assetFolder = exercise.assetFolder,
                frameIndex = 0,
                contentDescription = exercise.name,
                thumbnailUrl = exercise.thumbnailUrl,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                lines.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (badges.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        badges.forEach { badge ->
                            Surface(shape = SculptShapes.PillRadius, color = accent.softContainer) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.onSoftContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            icon()
        }
    }
}

/** Shows the swap sheet when Train or the live workout asked for it. */
@Composable
internal fun MachineSwapSheetHost(state: TrainUiState, onEvent: (TrainEvent) -> Unit) {
    val shown = state.swapSheetExercise ?: return
    MachineSwapSheet(
        shown = shown,
        original = state.swappedOriginalByDisplayedId[shown.id],
        options = state.swapOptions,
        weightUnit = state.weightUnit,
        onSwap = { originalId, replacement ->
            onEvent(TrainEvent.SwapExercise(originalId, replacement, fromSwapSheet = true))
        },
        onDismiss = { onEvent(TrainEvent.CloseSwapSheet) }
    )
}
