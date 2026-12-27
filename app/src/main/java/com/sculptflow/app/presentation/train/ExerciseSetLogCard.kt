package com.sculptflow.app.presentation.train

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import com.sculptflow.domain.model.formatRestSeconds
import com.sculptflow.domain.model.setsRepsLabel
import com.sculptflow.domain.model.averageReps
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.ExerciseAssetImage
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptHaptics
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.PlateLoading
import com.sculptflow.domain.model.plateLoading
import com.sculptflow.domain.usecase.NextTimeSuggester
import com.sculptflow.domain.usecase.SetTarget
import com.sculptflow.domain.usecase.SetTargetPlanner
import java.util.Locale

/**
 * Clean Fittr / NTC exercise list row paired with Hevy's expandable inline
 * `SET | PREVIOUS | KG | REPS | ✓` table and Barbell Plate Calculator shortcut.
 */
// combinedClickable was experimental in older Compose; the opt-in is harmless where it is stable.
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseWorkoutCard(
    exercise: Exercise,
    logEntry: ExerciseLogEntry?,
    previousHint: PreviousPerformanceHint?,
    weightUnit: WeightUnit,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleComplete: () -> Unit,
    onSaveSets: (List<WorkoutSetEntry>, Boolean) -> Unit,
    onStartTimer: (Int, String) -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
    swappedFromName: String? = null,
    /** Cycle-aware training is on (kept for the planner; Hard eases either way). */
    flexEnabled: Boolean = false,
    /** "Machine taken?": opens the swap sheet. Null hides the button. */
    onOpenSwap: (() -> Unit)? = null,
    /** The day's name for the remove question, like "Push". */
    routineDayLabel: String? = null,
    /** Long-pressing the card asks to take it out of the routine. Null: no long press. */
    onRemoveFromRoutine: (() -> Unit)? = null,
    /** The one Plates rule (equipment, or her switch in the guide). */
    plateLoading: PlateLoading = exercise.plateLoading,
    /** Easy / Right / Hard under the sets, the same row as the live workout. Null hides it. */
    onSetEffort: ((EffortRating?) -> Unit)? = null
) {
    val isCompleted = logEntry?.isFullyLogged == true
    var askRemove by remember(exercise.id) { mutableStateOf(false) }
    val tickedSets = logEntry?.setsDetail.orEmpty().count { it.isCompleted }
    val plannedSetCount = logEntry?.setsDetail.orEmpty().size
    val isPartial = !isCompleted && tickedSets > 0
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val isResistance = !exercise.isPrePostStretch && exercise.muscleGroup != MuscleGroup.CARDIO

    val cardBg by animateColorAsState(
        targetValue = if (isCompleted) {
            accent.softContainer.copy(alpha = if (darkTheme) 0.24f else 0.42f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "exCardBg"
    )
    val borderColor = if (isCompleted) {
        accent.primary.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val checkInteraction = remember { MutableInteractionSource() }

    if (askRemove && onRemoveFromRoutine != null) {
        val day = routineDayLabel ?: "this day"
        AlertDialog(
            onDismissRequest = { askRemove = false },
            title = { Text("Remove ${exercise.name}?") },
            text = {
                Text("It comes off your $day routine. Your logged sets for it stay in your history.")
            },
            confirmButton = {
                TextButton(onClick = {
                    askRemove = false
                    onRemoveFromRoutine()
                }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { askRemove = false }) { Text("Keep") }
            }
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SculptShapes.CardRadius,
        color = cardBg,
        border = BorderStroke(0.9.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sculptPressScale(cardInteraction, SculptMotion.CARD_PRESS_SCALE)
                    .combinedClickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onLongClickLabel = if (onRemoveFromRoutine != null) "Remove from routine" else null,
                        onLongClick = if (onRemoveFromRoutine != null) {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                askRemove = true
                            }
                        } else {
                            null
                        }
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        // Name, photo and card open the guide. Only the Sets button opens the sets.
                        onOpenGuide()
                    }
                    .padding(start = 10.dp, end = 0.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExerciseAssetImage(
                    assetFolder = exercise.assetFolder,
                    frameIndex = 0,
                    contentDescription = "Form guide for ${exercise.name}",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenGuide),
                    cornerRadius = 10.dp,
                    thumbnailUrl = exercise.thumbnailUrl
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val metaParts = buildList {
                        if (exercise.isMustPerform) add("Key lift")
                        if (exercise.isCatalogExtra) add(exercise.categoryLabel ?: exercise.muscleGroup.label)
                        // "3 × 8–10 (Pyramid)" already says it.
                        val tag = exercise.methodology.shortTag
                        if (!exercise.setsAndReps.contains(tag, ignoreCase = true)) add(tag)
                        add(exercise.setsAndReps)
                    }.joinToString(" · ") { it.replace(" × ", "\u00A0×\u00A0").replace(" reps", "\u00A0reps") }

                    val metaStyle = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    val metaColor = if (darkTheme) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        Color(0xFF525D70)
                    }

                    @Composable
                    fun SetsToggleButton() {
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (isExpanded) 180f else 0f,
                            animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
                            label = "setsChevronRotation"
                        )
                        val setsTint by animateColorAsState(
                            targetValue = if (isExpanded) accent.text else accent.text.copy(alpha = 0.95f),
                            animationSpec = SculptMotion.fastTween(reducedMotion),
                            label = "setsTint"
                        )
                        Row(
                            modifier = Modifier
                                .clip(SculptShapes.PillRadius)
                                .clickable { onToggleExpand() }
                                .heightIn(min = 32.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Sets",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = setsTint,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Toggle inline sets",
                                tint = setsTint,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }

                    // Keep simple prescriptions compact on one line beside "Sets"; give longer
                    // complex prescriptions (tempo, supersets, rest-pause) full width above "Sets"
                    // so rep ranges and cues never squish or truncate.
                    // Uses onSizeChanged (not BoxWithConstraints) so LazyColumn card reuse stays fast.
                    val textMeasurer = rememberTextMeasurer()
                    val density = LocalDensity.current
                    var maxWidthPx by remember { mutableIntStateOf(0) }
                    val setsReservePx = if (isResistance) with(density) { 58.dp.roundToPx() } else 0
                    val fitsSingleLine = remember(metaParts, maxWidthPx, density.fontScale, isResistance) {
                        if (!isResistance || maxWidthPx <= 0) return@remember true
                        val measured = textMeasurer.measure(
                            text = metaParts,
                            style = metaStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                        measured.size.width + setsReservePx <= maxWidthPx && !measured.didOverflowWidth
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { maxWidthPx = it.width }
                    ) {
                        if (fitsSingleLine) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = metaParts,
                                    style = metaStyle,
                                    color = metaColor,
                                    maxLines = if (isResistance) 1 else 3,
                                    softWrap = !isResistance,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isResistance) SetsToggleButton()
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = metaParts,
                                    style = metaStyle,
                                    color = metaColor,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isResistance) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        SetsToggleButton()
                                    }
                                }
                            }
                        }
                    }

                    val loggedSummary = listOfNotNull(
                        if (isPartial) "$tickedSets of $plannedSetCount sets" else null,
                        logEntry?.weightKg?.takeIf { it > 0.0 && logEntry.isCompleted }
                            ?.let { "${weightUnit.formatValue(it)} ${weightUnit.suffix}" },
                        logEntry?.completedReps?.takeIf { it.isNotBlank() && logEntry.isCompleted }?.let { reps ->
                            when {
                                !isResistance -> reps
                                // "3 of 4 sets · 16 kg" already fills the line.
                                isPartial -> null
                                else -> setsRepsLabel(logEntry.completedSets, reps)
                            }
                        }
                    ).joinToString(" · ")

                    if (loggedSummary.isNotBlank()) {
                        Text(
                            text = loggedSummary,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = accent.text
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (swappedFromName != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Swap for $swappedFromName",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val checkBg by animateColorAsState(
                    targetValue = if (isCompleted) accent.primary else Color.Transparent,
                    animationSpec = SculptMotion.dayColorSpec(reducedMotion),
                    label = "exCheckBg"
                )
                val checkBorder by animateColorAsState(
                    targetValue = when {
                        isCompleted -> accent.primary
                        isPartial -> Color.Transparent
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = SculptMotion.dayColorSpec(reducedMotion),
                    label = "exCheckBorder"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .sculptPressScale(checkInteraction, 0.88f)
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = when {
                                isCompleted -> "${exercise.name} done, tap to undo"
                                isPartial -> "$tickedSets of $plannedSetCount sets done, tap to complete ${exercise.name}"
                                else -> "Mark ${exercise.name} done"
                            }
                        }
                        .clickable(interactionSource = checkInteraction, indication = null) {
                            SculptHaptics.completion(haptic, nowDone = !isCompleted)
                            onToggleComplete()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(checkBg)
                            .border(
                                width = 1.6.dp,
                                color = checkBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPartial) {
                            CircularProgressIndicator(
                                progress = { tickedSets.toFloat() / plannedSetCount.coerceAtLeast(1) },
                                modifier = Modifier.size(26.dp),
                                color = accent.primary,
                                trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                strokeWidth = 3.dp,
                                gapSize = 0.dp
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isCompleted,
                            enter = scaleIn(
                                animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
                                initialScale = 0.4f
                            ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                            exit = scaleOut(SculptMotion.fastExitTween(reducedMotion), targetScale = 0.5f) +
                                fadeOut(SculptMotion.fastExitTween(reducedMotion))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = accent.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded && isResistance,
                enter = SculptMotion.expandRevealEnter(reducedMotion),
                exit = SculptMotion.expandRevealExit(reducedMotion)
            ) {
                ExerciseSetLogger(
                    exercise = exercise,
                    logEntry = logEntry,
                    previousHint = previousHint,
                    weightUnit = weightUnit,
                    flexEnabled = flexEnabled,
                    plateLoading = plateLoading,
                    onSaveSets = onSaveSets,
                    onSetEffort = onSetEffort,
                    onStartTimer = onStartTimer,
                    onOpenGuide = onOpenGuide,
                    onOpenSwap = onOpenSwap
                )
            }
        }
    }
}

/** The sets she has for this exercise today, or its planned sets when she hasn't logged any. */
internal fun seedSetsFor(exercise: Exercise, logEntry: ExerciseLogEntry?): List<WorkoutSetEntry> {
    val existingDetail = logEntry?.setsDetail.orEmpty()
    if (existingDetail.isNotEmpty()) return existingDetail
    val isCompleted = logEntry?.isFullyLogged == true
    val count = (logEntry?.completedSets ?: exercise.defaultSets).coerceIn(1, 8)
    // Open sets carry no numbers of their own: they show the plan (the set target) until used.
    // An exercise saved as a whole keeps its numbers, so old history reads as it was logged.
    val baseWeight = logEntry?.weightKg
    val baseReps = logEntry?.completedReps
        ?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
        ?: if (isCompleted) exercise.defaultReps.coerceAtLeast(1) else null
    return (1..count).map { num ->
        WorkoutSetEntry(setNumber = num, weightKg = baseWeight, reps = baseReps, isCompleted = isCompleted)
    }
}

/**
 * The shared per-set rows: the Train card's Sets and the Form Guide's log both use this, with the
 * same target as the live workout, the same Easy / Right / Hard row, BW and the one Plates rule.
 */
@Composable
internal fun ExerciseSetLogger(
    exercise: Exercise,
    logEntry: ExerciseLogEntry?,
    previousHint: PreviousPerformanceHint?,
    weightUnit: WeightUnit,
    flexEnabled: Boolean,
    plateLoading: PlateLoading,
    onSaveSets: (List<WorkoutSetEntry>, Boolean) -> Unit,
    onSetEffort: ((EffortRating?) -> Unit)?,
    onStartTimer: (Int, String) -> Unit,
    onOpenGuide: (() -> Unit)?,
    onOpenSwap: (() -> Unit)?,
    showTopDivider: Boolean = true
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    var showPlateCalc by remember(exercise.id) { mutableStateOf(false) }

    val seedSets = remember(exercise.id, logEntry) { seedSetsFor(exercise, logEntry) }

    // The same planner as the live workout and the notification, so all three show and log one number.
    val setTarget = remember(exercise.id, seedSets, previousHint, flexEnabled, logEntry?.effort) {
        SetTargetPlanner.targetFor(
            previousWeightKg = previousHint?.weightKg,
            previousRepsLabel = previousHint?.repsLabel,
            defaultReps = exercise.defaultReps,
            flexEnabled = flexEnabled,
            effort = logEntry?.effort,
            todaySets = seedSets
        )
    }
    val nextTime = remember(previousHint, exercise.defaultReps) {
        NextTimeSuggester.suggest(previousHint, exercise.defaultReps)
    }
    val hasTickedSet = seedSets.any { it.isCompleted }

    InlineHevySetTable(
        exercise = exercise,
        sets = seedSets,
        target = setTarget,
        previousHint = previousHint,
        weightUnit = weightUnit,
        accentColor = accent.primary,
        darkTheme = darkTheme,
        showPlates = plateLoading.usesPlates,
        showTopDivider = showTopDivider,
        onSetsChanged = onSaveSets,
        onStartRest = {
            val secs = exercise.defaultRestSeconds.takeIf { it > 0 } ?: 90
            onStartTimer(secs, "Rest · ${exercise.name}")
        },
        onOpenPlateCalculator = { showPlateCalc = true },
        onOpenGuide = onOpenGuide,
        onOpenSwap = onOpenSwap,
        headerContent = {
            if (nextTime != null && !hasTickedSet) {
                NextTimeHintLine(
                    suggestion = nextTime,
                    weightUnit = weightUnit,
                    showUse = !nextTimeApplied(seedSets, nextTime),
                    onUse = { onSaveSets(applyNextTime(seedSets, nextTime), false) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                )
            }
        },
        footerContent = {
            if (onSetEffort != null && hasTickedSet) {
                EffortRatingRow(
                    selected = logEntry?.effort,
                    easedTargetLabel = null,
                    onSelect = onSetEffort,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    )

    if (showPlateCalc) {
        val currentWeightKg = seedSets.filter { !it.isCompleted }.firstNotNullOfOrNull { it.weightKg?.takeIf { kg -> kg > 0.0 } }
            ?: setTarget.weightKg
            ?: seedSets.mapNotNull { it.weightKg }.maxOrNull()
            ?: plateLoading.defaultBarKg.takeIf { it > 0.0 }
            ?: 20.0
        BarbellPlateCalculatorSheet(
            targetWeightKg = currentWeightKg,
            loading = plateLoading,
            onApplyWarmupWeight = { warmupKg ->
                // The warm-up goes on the first set she hasn't done yet.
                val first = seedSets.indexOfFirst { !it.isCompleted }
                if (first >= 0) {
                    onSaveSets(
                        seedSets.mapIndexed { idx, set ->
                            if (idx == first) set.copy(weightKg = warmupKg, autoFilledWeight = false) else set
                        },
                        false
                    )
                }
            },
            onDismiss = { showPlateCalc = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineHevySetTable(
    exercise: Exercise,
    sets: List<WorkoutSetEntry>,
    target: SetTarget,
    previousHint: PreviousPerformanceHint?,
    weightUnit: WeightUnit,
    accentColor: Color,
    darkTheme: Boolean,
    showPlates: Boolean,
    showTopDivider: Boolean,
    onSetsChanged: (List<WorkoutSetEntry>, Boolean) -> Unit,
    onStartRest: () -> Unit,
    onOpenPlateCalculator: () -> Unit,
    onOpenGuide: (() -> Unit)?,
    onOpenSwap: (() -> Unit)? = null,
    headerContent: @Composable () -> Unit = {},
    footerContent: @Composable () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val prevShort = remember(previousHint, weightUnit) {
        if (previousHint?.weightKg != null && previousHint.weightKg!! > 0.0) {
            val w = weightUnit.formatValue(previousHint.weightKg!!)
            averageReps(previousHint.repsLabel)?.let { "$w × $it" } ?: w
        } else {
            "—"
        }
    }

    val clearFocusInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = clearFocusInteraction, indication = null) {
                focusManager.clearFocus()
            }
            .padding(bottom = 12.dp)
    ) {
        if (showTopDivider) {
            HorizontalDivider(
                thickness = 0.7.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
            )
        }

        // Rest, BW, Plates, Swap and Form guide stay on one line wherever they fit and wrap
        // cleanly onto a second row on narrow screens or larger system font scales.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            val restSecs = exercise.defaultRestSeconds.takeIf { it > 0 } ?: 90
            Surface(
                shape = SculptShapes.PillRadius,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(SculptShapes.PillRadius)
                    .semantics { contentDescription = "Start ${formatRestSeconds(restSecs)} rest timer" }
                    .clickable {
                        focusManager.clearFocus()
                        onStartRest()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = accentColor.asText(),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatRestSeconds(restSecs),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (sets.any { !it.isCompleted }) {
                val bwOn = isBodyweightOpen(sets)
                Surface(
                    shape = SculptShapes.PillRadius,
                    color = if (bwOn) LocalSplitAccent.current.softContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(SculptShapes.PillRadius)
                        .semantics {
                            contentDescription = if (bwOn) "Bodyweight on for the sets left. Tap to go back to the plan" else "Bodyweight for the sets left"
                        }
                        .clickable {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetsChanged(toggleBodyweight(sets), false)
                        }
                ) {
                    Text(
                        text = "BW",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (bwOn) LocalSplitAccent.current.onSoftContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)
                    )
                }
            }

            if (showPlates) {
                Surface(
                    shape = SculptShapes.PillRadius,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(SculptShapes.PillRadius)
                        .clickable {
                            focusManager.clearFocus()
                            onOpenPlateCalculator()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Plates",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (onOpenSwap != null) {
                Surface(
                    shape = SculptShapes.PillRadius,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(SculptShapes.PillRadius)
                        .clickable {
                            focusManager.clearFocus()
                            onOpenSwap()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Swap",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (onOpenGuide != null) {
                Text(
                    text = "Form guide",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor.asText(),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(SculptShapes.InnerThumbRadius)
                        .clickable {
                            focusManager.clearFocus()
                            onOpenGuide()
                        }
                        .padding(horizontal = 6.dp, vertical = 14.dp)
                )
            }
        }

        headerContent()

        // Table Header: SET | PREVIOUS | KG/LBS | REPS | ✓
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Set",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(34.dp)
            )
            Text(
                text = "Previous",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = weightUnit.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(68.dp)
            )
            Text(
                text = "Reps",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(56.dp)
            )
            Box(
                modifier = Modifier.width(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        sets.forEachIndexed { index, setRow ->
            val rowTint = if (setRow.isCompleted) {
                SculptPalette.SuccessGreen.copy(alpha = if (darkTheme) 0.16f else 0.11f)
            } else {
                Color.Transparent
            }
            // An open set she hasn't touched shows what it is planned at.
            val shownWeightKg = setRow.weightKg ?: target.weightKg.takeIf { !setRow.isCompleted }
            val shownReps = setRow.reps ?: target.reps
            val displayWeightText = remember(shownWeightKg, weightUnit) {
                when {
                    shownWeightKg == 0.0 -> "BW"
                    else -> shownWeightKg?.takeIf { it > 0.0 }?.let { weightUnit.formatValue(it) } ?: "0"
                }
            }
            // The field owns what the user is typing. Saved values only flow back in when they
            // really differ (e.g. "copy last session"), never because of storage rounding, so
            // typing "100" in lbs can no longer collapse into "1.1".
            var weightInput by remember(exercise.id, index, weightUnit) {
                mutableStateOf(displayWeightText)
            }
            // Values this field itself saved. A late database echo of an earlier keystroke
            // (e.g. "1" arriving after "10" was typed) must never overwrite newer typing.
            val sentWeightsKg = remember(exercise.id, index, weightUnit) { ArrayDeque<Double?>() }
            LaunchedEffect(shownWeightKg, weightUnit) {
                // She emptied the field to type a new number: don't refill it with the plan.
                if (setRow.weightKg == null && sentWeightsKg.isNotEmpty() && sentWeightsKg.last() == null) {
                    return@LaunchedEffect
                }
                val savedKg = shownWeightKg?.takeIf { it > 0.0 }
                val isOwnEcho = sentWeightsKg.any { sent ->
                    when {
                        shownWeightKg == 0.0 -> sent == 0.0
                        else -> {
                            val s = sent?.takeIf { it > 0.0 }
                            (s == null && savedKg == null) ||
                                (s != null && savedKg != null && abs(s - savedKg) <= 0.01)
                        }
                    }
                }
                if (isOwnEcho) return@LaunchedEffect
                val typedKg = weightInput.replace(',', '.').toDoubleOrNull()
                    ?.let { weightUnit.toKg(it) }
                    ?.takeIf { it > 0.0 }
                val isBwChanged = (shownWeightKg == 0.0) != (weightInput == "BW")
                val differs = isBwChanged || when {
                    typedKg == null && savedKg == null -> false
                    typedKg == null || savedKg == null -> true
                    else -> abs(typedKg - savedKg) > 0.01
                }
                if (differs) {
                    sentWeightsKg.clear()
                    weightInput = displayWeightText
                }
            }
            var repsInput by remember(exercise.id, index) {
                mutableStateOf(shownReps.toString())
            }
            val sentReps = remember(exercise.id, index) { ArrayDeque<Int?>() }
            LaunchedEffect(shownReps) {
                if (setRow.reps == null && sentReps.isNotEmpty() && sentReps.last() == null) {
                    return@LaunchedEffect
                }
                val saved = shownReps
                if (saved in sentReps) return@LaunchedEffect
                if (saved != repsInput.toIntOrNull()) {
                    sentReps.clear()
                    repsInput = saved.toString()
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(rowTint)
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(34.dp)
                )

                Text(
                    text = prevShort,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (darkTheme) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF4F5A6E),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                SetNumberBox(
                    value = weightInput,
                    onValueChange = { raw ->
                        val cleaned = sanitizeDecimalInput(raw)
                        weightInput = cleaned
                        val parsed = cleaned.replace(',', '.').toDoubleOrNull()
                        val kgVal = parsed?.let { weightUnit.toKg(it) }
                        sentWeightsKg.addLast(kgVal)
                        while (sentWeightsKg.size > 12) sentWeightsKg.removeFirst()
                        val next = sets.mapIndexed { i, item ->
                            if (i == index) item.copy(weightKg = kgVal, autoFilledWeight = false) else item
                        }
                        onSetsChanged(next, false)
                    },
                    isDecimal = true,
                    modifier = Modifier.width(62.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                SetNumberBox(
                    value = repsInput,
                    onValueChange = { raw ->
                        repsInput = raw.filter { it.isDigit() }.take(3)
                        val r = repsInput.toIntOrNull()
                        sentReps.addLast(r)
                        while (sentReps.size > 12) sentReps.removeFirst()
                        val next = sets.mapIndexed { i, item ->
                            if (i == index) item.copy(reps = r, autoFilledReps = false) else item
                        }
                        onSetsChanged(next, false)
                    },
                    isDecimal = false,
                    modifier = Modifier.width(50.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                val checkBg = if (setRow.isCompleted) {
                    SculptPalette.SuccessGreen
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(SculptShapes.InnerThumbRadius)
                        .background(checkBg)
                        .clickable {
                            focusManager.clearFocus()
                            SculptHaptics.completion(haptic, nowDone = !setRow.isCompleted)
                            val parsedKg = weightInput.replace(',', '.').toDoubleOrNull()?.let { weightUnit.toKg(it) }
                            val parsedReps = repsInput.toIntOrNull() ?: target.reps
                            val nextDone = !setRow.isCompleted
                            val next = sets.mapIndexed { i, item ->
                                if (i == index) {
                                    if (nextDone) {
                                        SetTargetPlanner.fillForCompletion(
                                            item.copy(
                                                weightKg = parsedKg ?: item.weightKg,
                                                reps = parsedReps
                                            ),
                                            target
                                        )
                                    } else {
                                        item.copy(
                                            weightKg = parsedKg ?: item.weightKg,
                                            reps = parsedReps,
                                            isCompleted = false,
                                            autoFilledWeight = false,
                                            autoFilledReps = false
                                        )
                                    }
                                } else {
                                    item
                                }
                            }
                            onSetsChanged(next, nextDone)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Complete set ${index + 1}",
                        tint = if (setRow.isCompleted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Hevy-style full-width `+ Add Set` pill (capped at 10 sets to match Live Workout)
        if (sets.size < 10) Surface(
            shape = SculptShapes.PillRadius,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(SculptShapes.PillRadius)
                .clickable {
                    focusManager.clearFocus()
                    val last = sets.lastOrNull()
                    val nextSet = WorkoutSetEntry(
                        setNumber = sets.size + 1,
                        weightKg = last?.weightKg,
                        reps = last?.reps ?: exercise.defaultReps,
                        isCompleted = false
                    )
                    onSetsChanged(sets + nextSet, false)
                }
        ) {
            Row(
                modifier = Modifier.padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Add set",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        footerContent()
    }
}

/** Keeps digits and a single decimal separator (dot or comma), max 6 characters. */
private fun sanitizeDecimalInput(raw: String): String {
    val out = StringBuilder()
    var seenSeparator = false
    for (ch in raw) {
        when {
            ch.isDigit() -> out.append(ch)
            (ch == '.' || ch == ',') && !seenSeparator -> {
                seenSeparator = true
                out.append(ch)
            }
        }
        if (out.length >= 6) break
    }
    return out.toString()
}

@Composable
private fun SetNumberBox(
    value: String,
    onValueChange: (String) -> Unit,
    isDecimal: Boolean,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    Surface(
        shape = SculptShapes.InnerThumbRadius,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                textStyle = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(LocalSplitAccent.current.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
        }
    }
}
