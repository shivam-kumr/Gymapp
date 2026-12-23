package com.sculptflow.app.presentation.train

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.ExerciseAssetImage
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.usecase.ExerciseSearch
import com.sculptflow.domain.usecase.SwapOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the full list needs: the search, what can't be picked, and her last weights. */
@Immutable
internal data class SwapPickerData(
    val search: ExerciseSearch,
    val idsInTodaysPlan: Set<String>,
    val hintsByGroup: Map<String, PreviousPerformanceHint>
)

/**
 * "Machine taken?": one tap swaps the exercise for today. Her usual swap comes first, each option
 * says what she lifted on it last time, and a swap within the same movement keeps her records and
 * goals counting. "Choose from all exercises" opens the whole list instead. The plan for the rest
 * of the day stays as it was.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MachineSwapSheet(
    shown: Exercise,
    original: Exercise?,
    options: List<SwapOption>,
    weightUnit: WeightUnit,
    picker: SwapPickerData?,
    onSwap: (originalId: String, replacement: Exercise?) -> Unit,
    onDismiss: () -> Unit
) {
    var choosing by rememberSaveable(shown.id) { mutableStateOf(false) }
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
        if (choosing && picker != null) {
            BackHandler { choosing = false }
            SwapPicker(
                planned = planned,
                data = picker,
                weightUnit = weightUnit,
                onBack = { choosing = false },
                onPick = { exercise ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwap(planned.id, exercise)
                }
            )
            return@ModalBottomSheet
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
                    text = "No close match is free right now. You can still choose any exercise.",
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

            if (picker != null) {
                OutlinedButton(
                    onClick = { choosing = true },
                    shape = SculptShapes.PillRadius,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = accent.text,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose from all exercises", color = accent.text)
                }
            }
        }
    }
}

/** The whole exercise list as a swap picker: closest matches first, then search or a muscle. */
@Composable
private fun SwapPicker(
    planned: Exercise,
    data: SwapPickerData,
    weightUnit: WeightUnit,
    onBack: () -> Unit,
    onPick: (Exercise) -> Unit
) {
    val accent = LocalSplitAccent.current
    var query by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf<MuscleGroup?>(null) }
    val results by produceState<List<Exercise>?>(null, data.search, planned.id, query, muscle) {
        value = withContext(Dispatchers.Default) { data.search.find(query, planned, muscle) }
    }
    val muscles = remember(planned.id) {
        val listed = MuscleGroup.entries.filter {
            it != MuscleGroup.STRETCH_SCAPULA && it != MuscleGroup.STRETCH_BACK && it != MuscleGroup.STRETCH_HIP
        }
        listed.sortedByDescending { it == planned.muscleGroup }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(results) { listState.scrollToItem(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to suggestions")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Choose any exercise",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Today only, instead of ${planned.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (query.isEmpty()) null else {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = { Text("Search all exercises") },
            shape = SculptShapes.InnerThumbRadius,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf<MuscleGroup?>(null) + muscles, key = { it?.name ?: "ALL" }) { group ->
                FilterChip(
                    selected = muscle == group,
                    onClick = { muscle = group },
                    label = { Text(group?.label ?: "All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.softContainer,
                        selectedLabelColor = accent.onSoftContainer
                    )
                )
            }
        }
        val rows = results
        if (rows != null && rows.isEmpty()) {
            Text(
                text = "Nothing matches. Try fewer words or another muscle.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            items(rows.orEmpty(), key = { it.id }) { exercise ->
                SwapPickerRow(
                    exercise = exercise,
                    inPlan = exercise.id in data.idsInTodaysPlan,
                    lastWeightKg = data.hintsByGroup[exercise.prGroupId]?.weightKg,
                    weightUnit = weightUnit,
                    onClick = { onPick(exercise) }
                )
            }
        }
    }
}

@Composable
private fun SwapPickerRow(
    exercise: Exercise,
    inPlan: Boolean,
    lastWeightKg: Double?,
    weightUnit: WeightUnit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SculptShapes.InnerThumbRadius)
            .clickable(enabled = !inPlan, onClick = onClick)
            .alpha(if (inPlan) 0.55f else 1f)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExerciseAssetImage(
            assetFolder = exercise.assetFolder,
            frameIndex = 0,
            contentDescription = exercise.name,
            thumbnailUrl = exercise.thumbnailUrl,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    inPlan -> "Already in today's plan"
                    lastWeightKg != null ->
                        "${exercise.muscleGroup.label} · last ${weightUnit.formatValue(lastWeightKg)} ${weightUnit.suffix}"
                    else -> exercise.muscleGroup.label
                },
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        picker = state.swapSearch?.let { SwapPickerData(it, state.idsInTodaysPlan, state.previousHintsByGroup) },
        onSwap = { originalId, replacement ->
            onEvent(TrainEvent.SwapExercise(originalId, replacement, fromSwapSheet = true))
        },
        onDismiss = { onEvent(TrainEvent.CloseSwapSheet) }
    )
}
