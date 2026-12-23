package com.sculptflow.app.presentation.progress

import kotlin.math.abs
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.app.designsystem.components.SculptActionPill
import com.sculptflow.app.designsystem.components.SculptChip
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.ExerciseAssetImage
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.SculptEmptyState
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.domain.model.Achievement
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.GoalPace
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.usecase.GoalProjector
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** A lift she can set a goal on, with her recent best. */
data class GoalLiftOption(
    val exercise: Exercise,
    val currentBestKg: Double?,
    val lastDateIso: String?
)

private val shortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
private val shortDateYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

internal fun goalDate(dateIso: String?, today: LocalDate = LocalDate.now()): String {
    val date = dateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return ""
    // Close dates read fine without the year, also just past New Year.
    val close = date.year == today.year || abs(ChronoUnit.DAYS.between(today, date)) < 300
    return date.format(if (close) shortDate else shortDateYear)
}

internal fun WeightUnit.goalWeight(kg: Double): String = "${formatValue(kg)} $suffix"

/** "55 → 60 kg" on the way; just "60 kg" once reached, because her best can be past it by then. */
internal fun goalWeightLine(p: GoalProgress, unit: WeightUnit): String {
    val target = unit.goalWeight(p.goal.targetWeightKg)
    val best = p.currentBestKg?.takeIf { p.pace != GoalPace.ACHIEVED } ?: return target
    return "${unit.formatValue(best)} → $target"
}

/** The few words beside the pace chip. The chip says how it's going, so this only adds the dates. */
internal fun goalDetailLine(p: GoalProgress, unit: WeightUnit): String {
    val target = p.goal.targetDateIso?.let { "goal ${goalDate(it)}" }
    val expected = goalDate(p.projectedDateIso)
    return when (p.pace) {
        GoalPace.ACHIEVED -> listOfNotNull(
            goalDate(p.achievedDateIso).ifEmpty { null },
            p.currentBestKg?.takeIf { it > p.goal.targetWeightKg }?.let { "best ${unit.goalWeight(it)}" }
        ).joinToString(" · ")
        GoalPace.AHEAD, GoalPace.ON_TRACK, GoalPace.BEHIND ->
            listOfNotNull("Around $expected", target).joinToString(" · ")
        GoalPace.STEADY -> "Try a step up"
        GoalPace.NEEDS_DATA -> {
            val left = GoalProjector.MIN_SESSIONS - p.sessionsCounted
            when {
                left > 1 -> "$left more sessions for a date"
                left == 1 -> "1 more session for a date"
                else -> "Date in a week or two"
            }
        }
    }
}

private fun paceLabel(pace: GoalPace): String = when (pace) {
    GoalPace.ACHIEVED -> "Reached"
    GoalPace.AHEAD -> "Ahead"
    GoalPace.ON_TRACK -> "On track"
    GoalPace.BEHIND -> "Behind"
    GoalPace.STEADY -> "Holding"
    GoalPace.NEEDS_DATA -> "Early days"
}

internal fun goalsSummary(goals: List<GoalProgress>): String {
    if (goals.isEmpty()) return ""
    val reached = goals.count { it.pace == GoalPace.ACHIEVED }
    val active = goals.size - reached
    return when {
        reached == goals.size -> if (goals.size == 1) "1 reached" else "All ${goals.size} reached"
        reached == 0 -> "$active active"
        else -> "$reached of ${goals.size} reached · $active active"
    }
}

internal fun strengthIncreasesSummary(deltasKg: List<Double>, unit: WeightUnit): String {
    if (deltasKg.isEmpty()) return ""
    val countLabel = if (deltasKg.size == 1) "1 lift up" else "${deltasKg.size} lifts up"
    val best = deltasKg.maxOrNull() ?: 0.0
    return if (best > 0.0) {
        "$countLabel · +${unit.goalWeight(best)} best"
    } else {
        countLabel
    }
}

internal fun personalBestsSummary(shownCount: Int, totalCount: Int): String = when {
    shownCount <= 0 -> ""
    totalCount > shownCount -> "Top $shownCount of $totalCount records"
    shownCount == 1 -> "1 record"
    else -> "$shownCount records"
}

internal fun milestonesSummary(achievements: List<Achievement>): String {
    if (achievements.isEmpty()) return ""
    val unlocked = achievements.count { it.isUnlocked }
    return when {
        unlocked == achievements.size -> if (achievements.size == 1) "1 unlocked" else "All ${achievements.size} unlocked"
        else -> "$unlocked of ${achievements.size} unlocked"
    }
}

@Composable
internal fun CollapsibleProgressCard(
    title: String,
    summary: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandLabel: String,
    collapseLabel: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
        label = "progressCardChevronRotation"
    )
    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 6.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SculptShapes.InnerThumbRadius)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = SculptText.CardTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!summary.isNullOrBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                trailingAction?.invoke()
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) collapseLabel else expandLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = SculptMotion.expandRevealEnter(reducedMotion),
                exit = SculptMotion.expandRevealExit(reducedMotion)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
internal fun GoalsCard(
    goals: List<GoalProgress>,
    weightUnit: WeightUnit,
    onAddGoal: () -> Unit,
    onOpenGoal: (GoalProgress) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    if (goals.isEmpty()) {
        LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 6.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Goals",
                    style = SculptText.CardTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                SculptEmptyState(
                    icon = Icons.Rounded.Flag,
                    title = "Give a lift a finish line",
                    message = "Like hip thrust 60 kg by March. You'll see how close you are and when you'll get there at your pace.",
                    actionLabel = "Set a goal",
                    onAction = onAddGoal,
                    compact = true
                )
            }
        }
    } else {
        CollapsibleProgressCard(
            title = "Goals",
            summary = goalsSummary(goals),
            expanded = expanded,
            onToggle = { expanded = !expanded },
            expandLabel = "Expand goals",
            collapseLabel = "Collapse goals",
            trailingAction = {
                SculptActionPill(label = "New goal", icon = Icons.Rounded.Add, onClick = onAddGoal)
            }
        ) {
            goals.forEachIndexed { index, progress ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
                GoalRow(progress = progress, weightUnit = weightUnit, onClick = { onOpenGoal(progress) })
            }
        }
    }
}

@Composable
private fun GoalRow(progress: GoalProgress, weightUnit: WeightUnit, onClick: () -> Unit) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val reached = progress.pace == GoalPace.ACHIEVED
    val fill = if (reached) SculptPalette.SuccessGreen else accent.primary
    val animated by animateFloatAsState(
        targetValue = progress.fraction,
        animationSpec = SculptMotion.normalTween(reducedMotion),
        label = "goalFill"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SculptShapes.InnerThumbRadius)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = progress.goal.exerciseName,
                style = SculptText.RowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = goalWeightLine(progress, weightUnit),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(SculptShapes.PillRadius)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated.coerceIn(0f, 1f).let { if (it > 0f) it.coerceAtLeast(0.03f) else 0f })
                    .clip(SculptShapes.PillRadius)
                    .background(fill)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaceChip(progress.pace)
            Text(
                text = goalDetailLine(progress, weightUnit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun PaceChip(pace: GoalPace) {
    val accent = LocalSplitAccent.current
    val (bg, fg) = when (pace) {
        GoalPace.ACHIEVED, GoalPace.AHEAD, GoalPace.ON_TRACK ->
            SculptPalette.SuccessGreen.copy(alpha = 0.14f) to SculptPalette.SuccessGreen.asText()
        GoalPace.BEHIND -> SculptPalette.GoldAccent.copy(alpha = 0.16f) to SculptPalette.GoldAccent.asText()
        GoalPace.STEADY, GoalPace.NEEDS_DATA -> accent.softContainer to accent.onSoftContainer
    }
    Surface(shape = SculptShapes.PillRadius, color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pace == GoalPace.ACHIEVED) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = paceLabel(pace),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1
            )
        }
    }
}

// ---- Editor ---------------------------------------------------------------------------------

/**
 * New goal: pick a lift, then a target and an optional finish line. Editing: change the target or
 * the date, or delete.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GoalEditorSheet(
    editing: GoalProgress?,
    lifts: List<GoalLiftOption>,
    searchable: List<Exercise>,
    weightUnit: WeightUnit,
    onSave: (exercise: Exercise, targetKg: Double, targetDateIso: String?, existing: StrengthGoal?) -> Unit,
    onDelete: (StrengthGoal) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }

    val editingExercise = editing?.let { e ->
        lifts.firstOrNull { it.exercise.id == e.goal.exerciseId }?.exercise
            ?: searchable.firstOrNull { it.id == e.goal.exerciseId }
    }
    var picked by remember { mutableStateOf<GoalLiftOption?>(null) }
    val chosenExercise: Exercise? = editingExercise ?: picked?.exercise
    val chosenBestKg: Double? = editing?.currentBestKg ?: picked?.currentBestKg

    val stepDisplay = if (weightUnit == WeightUnit.KG) 2.5 else 5.0
    var targetDisplay by rememberSaveable(chosenExercise?.id) {
        mutableStateOf(
            weightUnit.fromKg(editing?.goal?.targetWeightKg ?: GoalProjector.suggestTarget(chosenBestKg))
                .let { (it / stepDisplay).roundToInt() * stepDisplay }
        )
    }
    var targetDate by rememberSaveable(chosenExercise?.id) {
        mutableStateOf(editing?.goal?.targetDateIso)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        AnimatedContent(targetState = chosenExercise == null, label = "goalStep") { choosing ->
            if (choosing) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Which lift?",
                        style = SculptText.SheetTitle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search all exercises") },
                        shape = SculptShapes.InnerThumbRadius,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val trimmed = query.trim()
                    val rows: List<GoalLiftOption> = if (trimmed.isEmpty()) {
                        lifts
                    } else {
                        val logged = lifts.associateBy { it.exercise.id }
                        searchable
                            .filter { it.name.contains(trimmed, ignoreCase = true) }
                            .take(40)
                            .map { ex -> logged[ex.id] ?: GoalLiftOption(ex, null, null) }
                    }
                    if (trimmed.isEmpty()) {
                        Text(
                            text = if (lifts.isEmpty()) "Search for a lift to get started." else "Your lifts",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(rows, key = { it.exercise.id }) { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SculptShapes.InnerThumbRadius)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        picked = option
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExerciseAssetImage(
                                    assetFolder = option.exercise.assetFolder,
                                    frameIndex = 0,
                                    contentDescription = option.exercise.name,
                                    thumbnailUrl = option.exercise.thumbnailUrl,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.exercise.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = option.currentBestKg?.let { best ->
                                            "Best lately ${weightUnit.goalWeight(best)}" +
                                                (option.lastDateIso?.let { " · ${goalDate(it)}" } ?: "")
                                        } ?: option.exercise.muscleGroup.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                val exercise = chosenExercise ?: return@AnimatedContent
                val targetKg = weightUnit.toKg(targetDisplay)
                val pickedDate = targetDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editing != null) "Edit goal" else "New goal",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent.text
                            )
                            Text(
                                text = exercise.name,
                                style = SculptText.SheetTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2
                            )
                        }
                        if (editing == null) {
                            TextButton(onClick = { picked = null }) { Text("Change", color = accent.text) }
                        }
                    }

                    // Target stepper
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Target",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    targetDisplay = (targetDisplay - stepDisplay).coerceAtLeast(stepDisplay)
                                },
                                modifier = Modifier.size(52.dp)
                            ) { Icon(Icons.Rounded.Remove, contentDescription = "Lower target") }
                            Text(
                                text = "${formatPlain(targetDisplay)} ${weightUnit.suffix}",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    targetDisplay += stepDisplay
                                },
                                modifier = Modifier.size(52.dp)
                            ) { Icon(Icons.Rounded.Add, contentDescription = "Raise target") }
                        }
                        Text(
                            text = chosenBestKg?.let { best ->
                                val diff = targetKg - best
                                if (diff > 0.01) {
                                    "+${weightUnit.formatValue(diff)} ${weightUnit.suffix} on your best lately (${weightUnit.goalWeight(best)})"
                                } else {
                                    "You've already lifted ${weightUnit.goalWeight(best)}. Aim a step higher?"
                                }
                            } ?: "No sets logged for this lift yet. Pick a target you'd be proud of.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Finish line
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Finish line",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf<Pair<String, String?>>(
                                "No date" to null,
                                "4 weeks" to today.plusWeeks(4).toString(),
                                "8 weeks" to today.plusWeeks(8).toString(),
                                "12 weeks" to today.plusWeeks(12).toString()
                            )
                            options.forEach { (label, iso) ->
                                SculptChip(
                                    label = label,
                                    selected = targetDate == iso,
                                    onClick = { targetDate = iso }
                                )
                            }
                            val custom = targetDate != null && options.none { it.second == targetDate }
                            SculptChip(
                                label = if (custom) "By ${goalDate(targetDate)}" else "Pick a date",
                                selected = custom,
                                onClick = { showDatePicker = true }
                            )
                        }
                        if (pickedDate != null && chosenBestKg != null && targetKg > chosenBestKg) {
                            val weeks = ChronoUnit.DAYS.between(today, pickedDate) / 7.0
                            if (weeks > 0.5) {
                                val perWeek = (targetKg - chosenBestKg) / weeks
                                Text(
                                    text = "That's about +${weightUnit.formatValue(perWeek)} ${weightUnit.suffix} a week" +
                                        if (perWeek > 2.0) ". Ambitious; a later date may feel kinder." else ".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave(exercise, targetKg, targetDate, editing?.goal)
                        },
                        shape = SculptShapes.PillRadius,
                        colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(if (editing != null) "Save goal" else "Set goal", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    if (editing != null) {
                        TextButton(
                            onClick = { onDelete(editing.goal) },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Delete goal", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        FutureDatePickerDialog(
            initialDate = targetDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today.plusWeeks(10),
            onDismiss = { showDatePicker = false },
            onPick = { date ->
                targetDate = date.toString()
                showDatePicker = false
            }
        )
    }
}

private fun formatPlain(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else ((value * 10).roundToInt() / 10.0).toString()

/** Calendar for a finish line: tomorrow onwards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FutureDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit
) {
    fun toDate(utcMs: Long): LocalDate = Instant.ofEpochMilli(utcMs).atZone(ZoneOffset.UTC).toLocalDate()
    val today = LocalDate.now()
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = toDate(utcTimeMillis).isAfter(today)
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { pickerState.selectedDateMillis?.let { onPick(toDate(it)) } },
                enabled = pickerState.selectedDateMillis != null
            ) { Text("Choose", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = pickerState)
    }
}
