package com.sculptflow.app.presentation.train

import com.sculptflow.domain.model.formatRestSeconds
import com.sculptflow.domain.model.GoalProgress

import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.domain.model.averageReps
import com.sculptflow.domain.usecase.SetTarget
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.key
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import com.sculptflow.app.designsystem.components.HoldStepButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.material3.minimumInteractiveComponentSize
import com.sculptflow.domain.model.PlateLoading
import com.sculptflow.domain.usecase.NextTimeSuggester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.ExerciseDemoLoop
import com.sculptflow.app.designsystem.components.SculptEmptyState
import com.sculptflow.app.designsystem.theme.readableOn
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.RollingNumericContent
import com.sculptflow.app.designsystem.theme.SculptHaptics
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.components.CycleDayNoteCard
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.usecase.LiveWorkoutPlanner
import com.sculptflow.domain.usecase.SetTargetPlanner
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Live workout: one exercise at a time, full screen, built for one hand between sets.
 *
 * Flow: Train ("Start workout") -> this screen -> the panel under her thumb sets weight and reps
 * and completes the set (the row's check and a swipe right work too) -> "Next" moves on ->
 * "Finish" returns to Train where the recap is waiting. It reads and writes exactly the same day log as the Train list,
 * so she can leave and come back at any point without losing anything.
 */
@Composable
fun LiveWorkoutScreen(
    state: TrainUiState,
    sessionStartedAtMs: Long?,
    onEvent: (TrainEvent) -> Unit,
    onMinimize: () -> Unit,
    onFinish: () -> Unit,
    /** Height of the bottom panel in pixels, 0 while it is hidden. */
    onPanelHeightChange: (Int) -> Unit = {},
    /** Height of the fixed header (incl. progress bar & optional cycle note) in pixels, for top toast placement. */
    onHeaderHeightChange: (Int) -> Unit = {},
    /** Optional (exerciseId to message) from temporary Hard easing, passed into Form Guide modal. */
    difficultyFeedback: Pair<String, String>? = null
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val exercises = state.planExercises
    val scope = rememberCoroutineScope()

    if (exercises.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.Center
        ) {
            SculptEmptyState(
                icon = Icons.Rounded.Timer,
                title = "Nothing to log here yet",
                message = "Pick a split on Train, or add exercises to this day, then start your workout.",
                actionLabel = "Back to Train",
                onAction = onMinimize
            )
        }
        return
    }

    val firstOpen = remember(exercises.map { it.id }) {
        exercises.indexOfFirst { ex -> !LiveWorkoutPlanner.isFullyLogged(state.logEntriesByExerciseId[ex.id]) }
            .takeIf { it >= 0 } ?: 0
    }
    val pagerState = rememberPagerState(initialPage = firstOpen) { exercises.size }
    val currentIndex = pagerState.currentPage.coerceIn(0, exercises.lastIndex)

    // Keep the lock-screen notification on the exercise she's looking at...
    val currentExercises by rememberUpdatedState(exercises)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                currentExercises.getOrNull(page)?.let { onEvent(TrainEvent.LiveFocusChanged(it.id)) }
            }
    }
    // Hand the notification the plan whenever what this screen shows changes.
    LaunchedEffect(
        state.selectedDateIso,
        exercises,
        state.previousHintsByGroup,
        state.defaultRestSeconds,
        state.cycleFlexEnabled,
        state.weightUnit
    ) {
        onEvent(TrainEvent.SyncLivePlan)
    }
    // ...and follow it here when "Done" on the notification moves on to the next exercise.
    val focusRequest = state.liveFocusRequest
    LaunchedEffect(focusRequest?.token) {
        val targetId = focusRequest?.exerciseId ?: return@LaunchedEffect
        val index = exercises.indexOfFirst { it.id == targetId }
        if (index >= 0 && index != pagerState.currentPage) {
            if (reducedMotion) pagerState.scrollToPage(index) else pagerState.animateScrollToPage(index)
        }
    }

    // What she just changed, shown at once and kept until the saved log catches up. Without it, two
    // quick taps on a stepper would both start from the same old value and one would be lost.
    val drafts = remember(state.selectedDateIso) { mutableStateMapOf<String, List<WorkoutSetEntry>>() }
    drafts.keys.toList().forEach { id ->
        key(id) {
            val draft = drafts[id]
            val saved = state.logEntriesByExerciseId[id]?.setsDetail
            LaunchedEffect(draft, saved) {
                if (draft != null && draft != saved) delay(DRAFT_TIMEOUT_MS)
                drafts.remove(id)
            }
        }
    }

    fun setsOf(exercise: Exercise): List<WorkoutSetEntry> =
        drafts[exercise.id] ?: shownSets(exercise, state.logEntriesByExerciseId[exercise.id])

    fun isDone(exercise: Exercise): Boolean =
        drafts[exercise.id]?.let { sets -> sets.all { it.isCompleted } }
            ?: LiveWorkoutPlanner.isFullyLogged(state.logEntriesByExerciseId[exercise.id])

    // The same planner the lock-screen "Done" uses, so a set ticked here or there logs identically.
    // A Hard rating eases what the untouched sets are planned at.
    fun targetOf(exercise: Exercise): SetTarget {
        val hint = state.previousHintsByGroup[exercise.prGroupId]
        return SetTargetPlanner.targetFor(
            previousWeightKg = hint?.weightKg,
            previousRepsLabel = hint?.repsLabel,
            defaultReps = exercise.defaultReps,
            flexEnabled = state.cycleFlexEnabled,
            effort = state.logEntriesByExerciseId[exercise.id]?.effort,
            todaySets = setsOf(exercise)
        )
    }

    fun edit(
        exercise: Exercise,
        newlyCompleted: Boolean = false,
        change: (List<WorkoutSetEntry>) -> List<WorkoutSetEntry>
    ) {
        val next = change(setsOf(exercise))
        drafts[exercise.id] = next
        onEvent(TrainEvent.SaveExerciseSets(exercise, next, newlyCompleted))
    }

    fun toggleSet(exercise: Exercise, index: Int) {
        val set = setsOf(exercise).getOrNull(index) ?: return
        val nowDone = !set.isCompleted
        val target = targetOf(exercise)
        edit(exercise, newlyCompleted = nowDone) { sets ->
            sets.mapIndexed { i, s ->
                when {
                    i != index -> s
                    nowDone -> SetTargetPlanner.fillForCompletion(s, target)
                    else -> s.copy(isCompleted = false)
                }
            }
        }
    }

    fun nextOpenIndex(from: Int): Int? =
        ((from + 1 until exercises.size) + (0 until from)).firstOrNull { !isDone(exercises[it]) }

    val goTo: (Int) -> Unit = { index ->
        scope.launch {
            if (reducedMotion) pagerState.scrollToPage(index) else pagerState.animateScrollToPage(index)
        }
    }

    val focusManager = LocalFocusManager.current
    var confirmEndWorkout by remember { mutableStateOf(false) }
    val doneCount = exercises.count(::isDone)
    val requestFinish: () -> Unit = {
        focusManager.clearFocus()
        if (state.hasLoggedWork && doneCount < exercises.size) {
            confirmEndWorkout = true
        } else {
            onFinish()
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus()
    }

    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val isTyping by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    val clearFocusInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(interactionSource = clearFocusInteraction, indication = null) {
                focusManager.clearFocus()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Measure fixed top chrome so temporary feedback floats cleanly below it without covering controls.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onHeaderHeightChange(it.height) }
            ) {
                LiveHeader(
                    title = state.selectedDayType.label,
                    sessionStartedAtMs = sessionStartedAtMs,
                    exerciseIndex = currentIndex,
                    exerciseCount = exercises.size,
                    onMinimize = {
                        focusManager.clearFocus()
                        onMinimize()
                    },
                    onFinish = requestFinish,
                    hasLoggedWork = state.hasLoggedWork
                )

                LiveProgressSegments(
                    exercises = exercises,
                    entries = state.logEntriesByExerciseId,
                    currentIndex = currentIndex,
                    onSelect = goTo,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                state.cycleDayNote?.let { note ->
                    CycleDayNoteCard(
                        note = note,
                        compact = true,
                        onDismiss = { onEvent(TrainEvent.DismissCycleNote) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 1,
                key = { exercises[it].id },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val exercise = exercises[page]
                LiveExercisePage(
                    exercise = exercise,
                    logEntry = state.logEntriesByExerciseId[exercise.id],
                    sets = setsOf(exercise),
                    target = targetOf(exercise),
                    isCurrentPage = page == currentIndex,
                    previousHint = state.previousHintsByGroup[exercise.prGroupId],
                    weightUnit = state.weightUnit,
                    onSetEffort = { effort -> onEvent(TrainEvent.SetExerciseEffort(exercise, effort)) },
                    onEditSets = { change -> edit(exercise, change = change) },
                    onToggleSet = { index -> toggleSet(exercise, index) },
                    onToggleSimple = { onEvent(TrainEvent.ToggleExercise(exercise)) },
                    onStartTimer = { secs, label -> onEvent(TrainEvent.StartTimer(secs, label)) },
                    onOpenGuide = { onEvent(TrainEvent.OpenGuide(exercise)) },
                    goal = state.goalsByGroup[exercise.prGroupId],
                    onOpenSwap = if (exercise.isPrePostStretch) null else {
                        { onEvent(TrainEvent.OpenSwapSheet(exercise)) }
                    },
                    plateLoading = state.plateLoadingFor(exercise)
                )
            }

            // While she types, the keyboard needs the room; the panel comes back when it closes.
            if (!isTyping) {
                val current = exercises[currentIndex]
                val next = nextOpenIndex(currentIndex)
                DisposableEffect(Unit) { onDispose { onPanelHeightChange(0) } }
                LiveActionPanel(
                    modifier = Modifier.onSizeChanged { onPanelHeightChange(it.height) },
                    exercise = current,
                    sets = setsOf(current),
                    target = targetOf(current),
                    isExerciseDone = isDone(current),
                    nextExerciseName = next?.let { exercises[it].name },
                    canSkip = currentIndex < exercises.lastIndex,
                    weightUnit = state.weightUnit,
                    isResting = state.isTimerRunning,
                    restDock = {
                        RestTimerDock(
                            remainingSec = state.timerRemainingSec,
                            totalSec = state.timerTotalSec,
                            label = state.timerLabel,
                            nextExerciseName = state.timerNextExerciseName,
                            onAdjust = { delta -> onEvent(TrainEvent.AdjustTimer(delta)) },
                            onStop = { onEvent(TrainEvent.StopTimer) }
                        )
                    },
                    onAdjustSet = { index, change ->
                        edit(current) { sets -> sets.mapIndexed { i, s -> if (i == index) change(s) else s } }
                    },
                    onCompleteSet = { index -> toggleSet(current, index) },
                    onMarkDone = { onEvent(TrainEvent.ToggleExercise(current)) },
                    onStartRest = {
                        onEvent(
                            TrainEvent.StartTimer(
                                seconds = current.defaultRestSeconds.takeIf { it > 0 } ?: state.defaultRestSeconds,
                                label = "Rest",
                                nextExerciseName = LiveWorkoutPlanner.nextUpLabel(
                                    exerciseName = current.name,
                                    sets = setsOf(current),
                                    nextExerciseName = next?.let { exercises[it].name }
                                )
                            )
                        )
                    },
                    onNext = { next?.let(goTo) },
                    onSkip = { goTo(currentIndex + 1) },
                    onFinish = onFinish
                )
            }
        }
    }
    MachineSwapSheetHost(state = state, onEvent = onEvent)

    if (confirmEndWorkout) {
        AlertDialog(
            onDismissRequest = { confirmEndWorkout = false },
            title = { Text("End today's workout?") },
            text = {
                Text("You've finished $doneCount of ${exercises.size} exercises. Unchecked sets stay unlogged.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmEndWorkout = false
                        onFinish()
                    }
                ) {
                    Text("End workout", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEndWorkout = false }) {
                    Text("Keep going")
                }
            }
        )
    }

    state.activeGuideExercise?.let { guideExercise ->
        ExerciseGuideSheet(
            exercise = guideExercise,
            existingLog = state.logEntriesByExerciseId[guideExercise.id],
            weightUnit = state.weightUnit,
            previousHint = state.previousHintsByGroup[guideExercise.prGroupId],
            selectedDateLabel = null,
            swappedFrom = state.swappedOriginalByDisplayedId[guideExercise.id],
            swapAlternatives = state.activeSwapAlternatives,
            onSwapExercise = { originalId, replacement ->
                onEvent(TrainEvent.SwapExercise(originalId, replacement))
            },
            onChooseFromAll = if (exercises.any { it.id == guideExercise.id }) {
                { onEvent(TrainEvent.OpenSwapSheet(guideExercise, showAll = true)) }
            } else {
                null
            },
            onDismiss = { onEvent(TrainEvent.CloseGuide) },
            onStartTimer = { secs, label ->
                onEvent(TrainEvent.StartTimer(secs, label))
                onEvent(TrainEvent.CloseGuide)
            },
            onSaveMetrics = { weight, sets, reps, notes ->
                onEvent(TrainEvent.SaveExerciseMetrics(guideExercise, weight, sets, reps, notes))
            },
            onMarkHoldComplete = {
                onEvent(TrainEvent.ToggleExercise(guideExercise))
                onEvent(TrainEvent.CloseGuide)
            },
            canRemoveFromRoutine = !guideExercise.isPrePostStretch && exercises.any { it.id == guideExercise.id },
            routineDayLabel = state.selectedDayType.label,
            onRemoveFromRoutine = {
                onEvent(TrainEvent.RemoveFromRoutine(guideExercise.id))
            },
            onSaveSets = { sets, startRest ->
                onEvent(TrainEvent.SaveExerciseSets(guideExercise, sets, startRest))
            },
            onSetEffort = { effort -> onEvent(TrainEvent.SetExerciseEffort(guideExercise, effort)) },
            flexEnabled = state.cycleFlexEnabled,
            plateLoading = state.plateLoadingFor(guideExercise),
            onSetPlatesShown = { shown -> onEvent(TrainEvent.SetPlatesShown(guideExercise.id, shown)) },
            onSaveNote = { notes -> onEvent(TrainEvent.SaveExerciseNote(guideExercise, notes)) },
            difficultyFeedbackMessage = difficultyFeedback?.takeIf { it.first == guideExercise.id }?.second,
            onStartRest = { secs, label -> onEvent(TrainEvent.StartTimer(secs, label)) }
        )
    }
}

private const val DRAFT_TIMEOUT_MS = 1_500L

/** The rows to show. An exercise that was ticked as a whole shows its sets as done, not as open. */
private fun shownSets(exercise: Exercise, entry: ExerciseLogEntry?): List<WorkoutSetEntry> {
    val saved = entry?.setsDetail.orEmpty()
    if (saved.isEmpty() && entry?.isCompleted == true) {
        val count = (entry.completedSets ?: exercise.defaultSets).coerceIn(1, 10)
        val reps = averageReps(entry.completedReps) ?: exercise.defaultReps
        return (1..count).map { WorkoutSetEntry(it, weightKg = entry.weightKg, reps = reps, isCompleted = true) }
    }
    return LiveWorkoutPlanner.plannedSets(saved, exercise.defaultSets)
}

/** "4:07", or "1:12:30" once a workout passes the hour. */
internal fun formatElapsed(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

/** Seconds since [startedAtMs], ticking once a second while it is set. */
@Composable
internal fun rememberElapsedSeconds(startedAtMs: Long?): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtMs) {
        while (startedAtMs != null) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    return startedAtMs?.let { ((now - it) / 1000L).coerceAtLeast(0L) } ?: 0L
}

/**
 * Everything she needs between sets, within reach of one thumb: weight and reps of the next set,
 * and one big button that always says what happens next.
 */
@Composable
private fun LiveActionPanel(
    exercise: Exercise,
    sets: List<WorkoutSetEntry>,
    target: SetTarget,
    isExerciseDone: Boolean,
    nextExerciseName: String?,
    canSkip: Boolean,
    weightUnit: WeightUnit,
    isResting: Boolean,
    restDock: @Composable () -> Unit,
    onAdjustSet: (Int, (WorkoutSetEntry) -> WorkoutSetEntry) -> Unit,
    onCompleteSet: (Int) -> Unit,
    onMarkDone: () -> Unit,
    onStartRest: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val isResistance = !exercise.isPrePostStretch && exercise.muscleGroup != MuscleGroup.CARDIO
    val openIndex = if (isResistance && !isExerciseDone) sets.indexOfFirst { !it.isCompleted } else -1
    val openSet = sets.getOrNull(openIndex)
    val isFinishAction = isExerciseDone && nextExerciseName == null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = isResting,
            enter = SculptMotion.expandRevealEnter(reducedMotion),
            exit = SculptMotion.expandRevealExit(reducedMotion)
        ) { restDock() }

        if (openSet != null && !isResting) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val step = if (weightUnit == WeightUnit.KG) 2.5 else 5.0
                val weightKg = openSet.weightKg ?: target.weightKg
                fun changeWeight(direction: Int) = onAdjustSet(openIndex) { set ->
                    val shown = weightUnit.fromKg(set.weightKg ?: target.weightKg ?: 0.0)
                    set.copy(
                        weightKg = weightUnit.toKg((shown + direction * step).coerceIn(0.0, 999.0)),
                        autoFilledWeight = false
                    )
                }
                LiveStepper(
                    value = weightKg?.let { weightUnit.formatValue(it) } ?: "–",
                    unit = weightUnit.suffix,
                    what = "weight",
                    canDecrease = (weightKg ?: 0.0) > 0.0,
                    onChange = ::changeWeight,
                    modifier = Modifier.weight(1f)
                )
                val reps = openSet.reps ?: target.reps
                LiveStepper(
                    value = "$reps",
                    unit = if (reps == 1) "rep" else "reps",
                    what = "reps",
                    canDecrease = reps > 1,
                    onChange = { direction ->
                        onAdjustSet(openIndex) { set ->
                            set.copy(
                                reps = ((set.reps ?: target.reps) + direction).coerceIn(1, 999),
                                autoFilledReps = false
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isResistance && !isResting && !isFinishAction) {
                IconButton(
                    onClick = onStartRest,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = accent.softContainer,
                        contentColor = accent.onSoftContainer
                    ),
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Start rest timer")
                }
            }
            val label = when {
                isFinishAction -> "Finish workout"
                isExerciseDone -> "Next: $nextExerciseName"
                openSet != null -> "Complete set ${openIndex + 1}"
                else -> "Mark as done"
            }
            val interaction = remember { MutableInteractionSource() }
            val background by animateColorAsState(
                targetValue = if (isFinishAction) SculptPalette.SuccessGreen else accent.primary,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "liveBottomCtaBg"
            )
            Button(
                onClick = {
                    when {
                        isFinishAction -> onFinish()
                        isExerciseDone -> onNext()
                        else -> {
                            SculptHaptics.completion(haptic, true)
                            if (openSet != null) onCompleteSet(openIndex) else onMarkDone()
                        }
                    }
                },
                interactionSource = interaction,
                shape = SculptShapes.PillRadius,
                colors = ButtonDefaults.buttonColors(
                    containerColor = background,
                    contentColor = readableOn(background)
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .sculptPressScale(interaction, 0.96f)
            ) {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                    label = "liveBottomCtaLabel",
                    modifier = Modifier.weight(1f, fill = false)
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isExerciseDone && !isFinishAction) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (!isExerciseDone && canSkip) {
                TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** A value with 48dp minus and plus buttons either side. */
@Composable
private fun LiveStepper(
    value: String,
    unit: String,
    what: String,
    canDecrease: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    fun change(direction: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onChange(direction)
    }
    Row(
        modifier = modifier
            .clip(SculptShapes.PillRadius)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Held down, these keep stepping and speed up.
        HoldStepButton(
            icon = Icons.Rounded.Remove,
            contentDescription = if (what == "reps") "Fewer reps" else "Less $what",
            enabled = canDecrease,
            size = 48.dp,
            container = Color.Transparent,
            content = MaterialTheme.colorScheme.onSurface,
            onStep = { change(-1) }
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        HoldStepButton(
            icon = Icons.Rounded.Add,
            contentDescription = "More $what",
            size = 48.dp,
            container = Color.Transparent,
            content = MaterialTheme.colorScheme.onSurface,
            onStep = { change(1) }
        )
    }
}

@Composable
private fun LiveHeader(
    title: String,
    sessionStartedAtMs: Long?,
    exerciseIndex: Int,
    exerciseCount: Int,
    hasLoggedWork: Boolean,
    onMinimize: () -> Unit,
    onFinish: () -> Unit
) {
    val clock = formatElapsed(rememberElapsedSeconds(sessionStartedAtMs))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMinimize) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Back to Train (your workout keeps going)",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Exercise ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RollingNumericContent(
                    targetState = exerciseIndex + 1,
                    label = "liveExerciseIndex",
                    ascendingByComparison = { o, n -> n >= o }
                ) { idx ->
                    Text(
                        text = "$idx",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = " of $exerciseCount  ·  $clock",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Always available, so a workout started by mistake can be ended. Nothing is saved then.
        TextButton(onClick = onFinish) {
            Text(
                text = if (hasLoggedWork) "End workout" else "End",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun LiveProgressSegments(
    exercises: List<Exercise>,
    entries: Map<String, ExerciseLogEntry>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        exercises.forEachIndexed { index, exercise ->
            val entry = entries[exercise.id]
            val planned = entry?.setsDetail?.size?.takeIf { it > 0 } ?: exercise.defaultSets.coerceAtLeast(1)
            val done = entry?.setsDetail?.count { it.isCompleted }
                ?: if (entry?.isCompleted == true) planned else 0
            val fraction = if (entry?.setsDetail.isNullOrEmpty() && entry?.isCompleted == true) {
                1f
            } else {
                (done.toFloat() / planned.toFloat()).coerceIn(0f, 1f)
            }
            val animated by animateFloatAsState(
                targetValue = fraction,
                animationSpec = SculptMotion.normalTween(reducedMotion),
                label = "segment$index"
            )
            val track by animateColorAsState(
                targetValue = if (index == currentIndex) {
                    accent.primary.copy(alpha = 0.28f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "segmentTrack$index"
            )
            // The bar is thin, the area she can tap is not.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(index) }
                    .semantics { contentDescription = "${exercise.name}: $done of $planned sets" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (index == currentIndex) 6.dp else 4.dp)
                        .clip(CircleShape)
                        .background(track)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animated)
                            .background(accent.primary)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveExercisePage(
    exercise: Exercise,
    logEntry: ExerciseLogEntry?,
    sets: List<WorkoutSetEntry>,
    target: SetTarget,
    isCurrentPage: Boolean,
    previousHint: PreviousPerformanceHint?,
    weightUnit: WeightUnit,
    onSetEffort: (EffortRating?) -> Unit,
    onEditSets: ((List<WorkoutSetEntry>) -> List<WorkoutSetEntry>) -> Unit,
    onToggleSet: (Int) -> Unit,
    onToggleSimple: () -> Unit,
    onStartTimer: (Int, String) -> Unit,
    onOpenGuide: () -> Unit,
    goal: GoalProgress? = null,
    onOpenSwap: (() -> Unit)? = null,
    /** The one Plates rule: equipment, or her switch in the guide. */
    plateLoading: PlateLoading = PlateLoading.NONE
) {
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val isResistance = !exercise.isPrePostStretch && exercise.muscleGroup != MuscleGroup.CARDIO
    var showPlateCalc by remember(exercise.id) { mutableStateOf(false) }
    val nextTime = remember(previousHint, exercise.defaultReps) {
        NextTimeSuggester.suggest(previousHint, exercise.defaultReps)
    }

    val reducedMotion = LocalReducedMotion.current
    val ghostWeightKg = target.weightKg
    val ghostReps = target.reps
    val hasTickedSet = sets.any { it.isCompleted }
    val openIndex = sets.indexOfFirst { !it.isCompleted }

    // Once she is lifting, the sets matter more than the photo.
    val photoHeight by animateDpAsState(
        targetValue = if (isResistance && hasTickedSet) 120.dp else 210.dp,
        animationSpec = SculptMotion.normalTween(reducedMotion),
        label = "livePhotoHeight"
    )
    // Keep the set the bottom panel is about to log on screen.
    val rowRequesters = remember(exercise.id, sets.size) { List(sets.size) { BringIntoViewRequester() } }
    LaunchedEffect(openIndex, isCurrentPage, sets.size) {
        if (isCurrentPage && isResistance && hasTickedSet && openIndex >= 0) {
            delay(SculptMotion.DURATION_NORMAL_MS + 40L)
            rowRequesters.getOrNull(openIndex)?.bringIntoView()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ExerciseDemoLoop(
            assetFolder = exercise.assetFolder,
            thumbnailUrl = exercise.thumbnailUrl,
            contentDescription = "${exercise.name} demonstration",
            modifier = Modifier
                .fillMaxWidth()
                .height(photoHeight)
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            val meta = buildList {
                if (exercise.isMustPerform) add("Key lift")
                add(exercise.methodology.shortTag)
                add(exercise.setsAndReps)
                if (exercise.defaultRestSeconds > 0) add("Rest ${formatRestSeconds(exercise.defaultRestSeconds)}")
            }.joinToString("  ·  ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (previousHint != null && isResistance) {
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = accent.softContainer,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text(
                            text = "Last time " + previousHint.shortLabel(weightUnit),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent.onSoftContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Text(
                    text = "Form guide",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent.text,
                    modifier = Modifier
                        .clip(SculptShapes.PillRadius)
                        .clickable {
                            focusManager.clearFocus()
                            onOpenGuide()
                        }
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                )
                if (isResistance && plateLoading.usesPlates) {
                    LivePill(
                        label = "Plates",
                        selected = false,
                        onClick = {
                            focusManager.clearFocus()
                            showPlateCalc = true
                        }
                    )
                }
                if (isResistance && sets.any { !it.isCompleted }) {
                    LivePill(
                        label = "BW",
                        selected = isBodyweightOpen(sets),
                        onClick = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onEditSets { all -> toggleBodyweight(all) }
                        }
                    )
                }
                if (onOpenSwap != null) {
                    Text(
                        text = "Machine taken?",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent.text,
                        modifier = Modifier
                            .clip(SculptShapes.PillRadius)
                            .clickable {
                                focusManager.clearFocus()
                                onOpenSwap()
                            }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    )
                }
            }
            if (goal != null && isResistance) {
                LiveGoalChip(goal = goal, weightUnit = weightUnit)
            }
            if (isResistance && !hasTickedSet && nextTime != null) {
                NextTimeHintLine(
                    suggestion = nextTime,
                    weightUnit = weightUnit,
                    showUse = !nextTimeApplied(sets, nextTime),
                    onUse = { onEditSets { all -> applyNextTime(all, nextTime) } }
                )
            }
        }

        if (showPlateCalc) {
            val loadKg = sets.getOrNull(openIndex)?.weightKg?.takeIf { it > 0.0 }
                ?: ghostWeightKg
                ?: sets.mapNotNull { it.weightKg }.maxOrNull()
                ?: plateLoading.defaultBarKg.takeIf { it > 0.0 }
                ?: 20.0
            BarbellPlateCalculatorSheet(
                targetWeightKg = loadKg,
                loading = plateLoading,
                onApplyWarmupWeight = { warmupKg ->
                    if (openIndex >= 0) {
                        onEditSets { all ->
                            all.mapIndexed { i, s ->
                                if (i == openIndex) s.copy(weightKg = warmupKg, autoFilledWeight = false) else s
                            }
                        }
                    }
                },
                onDismiss = { showPlateCalc = false }
            )
        }

        if (isResistance) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Set" to 44.dp, weightUnit.label to null, "Reps" to null, "" to 56.dp)
                    .forEach { (label, width) ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = if (width != null) Modifier.width(width) else Modifier.weight(1f)
                        )
                    }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sets.forEachIndexed { index, set ->
                    LiveSetRow(
                        exerciseId = exercise.id,
                        set = set,
                        isNext = index == openIndex,
                        weightUnit = weightUnit,
                        ghostWeightKg = ghostWeightKg,
                        ghostReps = ghostReps,
                        onChange = { change ->
                            onEditSets { all -> all.mapIndexed { i, s -> if (i == index) change(s) else s } }
                        },
                        onToggleDone = {
                            focusManager.clearFocus()
                            SculptHaptics.completion(haptic, !set.isCompleted)
                            onToggleSet(index)
                        },
                        modifier = rowRequesters.getOrNull(index)
                            ?.let { Modifier.bringIntoViewRequester(it) } ?: Modifier
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onEditSets { all ->
                            val last = all.lastOrNull()
                            all + WorkoutSetEntry(
                                setNumber = (last?.setNumber ?: 0) + 1,
                                weightKg = last?.weightKg,
                                reps = last?.reps
                            )
                        }
                    },
                    enabled = sets.size < 10
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add set", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        onEditSets { all -> all.dropLast(1) }
                    },
                    enabled = sets.size > 1 && sets.lastOrNull()?.isCompleted == false
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove set")
                }
            }

            AnimatedVisibility(visible = hasTickedSet) {
                EffortRatingRow(
                    selected = logEntry?.effort,
                    easedTargetLabel = null,
                    onSelect = onSetEffort
                )
            }

            if (!hasTickedSet) {
                Text(
                    text = "Tip: swipe a set to the right to tick it off.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // Cardio and mobility: a timer when the exercise has a duration. "Mark as done" is in the
            // panel below, in the same place as "Complete set".
            val done = logEntry?.isCompleted == true
            val minutes = exercise.defaultDurationMinutes.takeIf { it > 0 }
            if (minutes != null) {
                val timerInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { onStartTimer(minutes * 60, exercise.name) },
                    interactionSource = timerInteraction,
                    shape = SculptShapes.PillRadius,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.softContainer,
                        contentColor = accent.onSoftContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sculptPressScale(timerInteraction, 0.96f)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start $minutes min timer", fontWeight = FontWeight.Bold)
                }
            }
            if (done) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = SculptPalette.SuccessGreen.asText(),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.titleMedium,
                        color = SculptPalette.SuccessGreen.asText()
                    )
                    TextButton(
                        onClick = {
                            SculptHaptics.completion(haptic, false)
                            onToggleSimple()
                        }
                    ) { Text("Undo") }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * One big set row: number badge, weight and reps fields that show last session's numbers as
 * faint ghost text, and a 48dp check. Swiping the row to the right also ticks it.
 */
@Composable
private fun LiveSetRow(
    exerciseId: String,
    set: WorkoutSetEntry,
    isNext: Boolean,
    weightUnit: WeightUnit,
    ghostWeightKg: Double?,
    ghostReps: Int,
    onChange: ((WorkoutSetEntry) -> WorkoutSetEntry) -> Unit,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val done = set.isCompleted

    val rowColor by animateColorAsState(
        targetValue = if (done) {
            SculptPalette.SuccessGreen.copy(alpha = if (darkTheme) 0.20f else 0.12f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "liveSetRow"
    )

    // Fields own what is being typed; saved values flow back in only when they really differ,
    // and a late echo of an earlier keystroke never overwrites newer typing.
    var weightText by remember(exerciseId, set.setNumber, weightUnit) {
        mutableStateOf(set.weightKg?.takeIf { it > 0.0 }?.let { weightUnit.formatValue(it) }.orEmpty())
    }
    val sentWeights = remember(exerciseId, set.setNumber, weightUnit) { ArrayDeque<Double?>() }
    LaunchedEffect(set.weightKg, weightUnit) {
        val saved = set.weightKg?.takeIf { it > 0.0 }
        val echo = sentWeights.any { sent ->
            val s = sent?.takeIf { it > 0.0 }
            (s == null && saved == null) || (s != null && saved != null && abs(s - saved) <= 0.01)
        }
        if (echo) return@LaunchedEffect
        val typed = weightText.replace(',', '.').toDoubleOrNull()?.let { weightUnit.toKg(it) }?.takeIf { it > 0.0 }
        val differs = when {
            typed == null && saved == null -> false
            typed == null || saved == null -> true
            else -> abs(typed - saved) > 0.01
        }
        if (differs) {
            sentWeights.clear()
            weightText = saved?.let { weightUnit.formatValue(it) }.orEmpty()
        }
    }
    var repsText by remember(exerciseId, set.setNumber) { mutableStateOf(set.reps?.toString().orEmpty()) }
    val sentReps = remember(exerciseId, set.setNumber) { ArrayDeque<Int?>() }
    LaunchedEffect(set.reps) {
        if (set.reps in sentReps) return@LaunchedEffect
        if (set.reps != repsText.toIntOrNull()) {
            sentReps.clear()
            repsText = set.reps?.toString().orEmpty()
        }
    }

    val dragOffset = remember { Animatable(0f) }
    // The swipe gesture outlives recompositions (keyed on `done` only), so it must call the
    // latest toggle lambda; otherwise a swipe could tick the set with stale weight/reps.
    val currentOnToggleDone by rememberUpdatedState(onToggleDone)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(SculptShapes.InnerThumbRadius)
            .background(SculptPalette.SuccessGreen.copy(alpha = if (done) 0f else 0.9f))
    ) {
        // Revealed behind the row while swiping (hidden on settled/completed rows so "Done" never bleeds through).
        if (!done && dragOffset.value > 0.5f) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Surface(
            color = rowColor,
            shape = SculptShapes.InnerThumbRadius,
            border = BorderStroke(
                if (isNext) 1.5.dp else 1.dp,
                when {
                    done -> SculptPalette.SuccessGreen.copy(alpha = 0.5f)
                    isNext -> accent.primary
                    else -> MaterialTheme.colorScheme.outline
                }
            ),
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                .pointerInput(done) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Only claim the gesture for a rightward swipe on an unticked set, so
                        // left swipes still page between exercises.
                        val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                            if (over > 0f && !done) change.consume()
                        }
                        if (start != null) {
                            val width = size.width.toFloat()
                            var dx = 0f
                            horizontalDrag(start.id) { change ->
                                dx = (dx + change.positionChange().x).coerceIn(0f, width * 0.6f)
                                change.consume()
                                scope.launch { dragOffset.snapTo(dx) }
                            }
                            val passed = dx > width * 0.32f
                            scope.launch {
                                if (passed) currentOnToggleDone()
                                dragOffset.animateTo(0f, spring(dampingRatio = 0.75f))
                            }
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.width(44.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (done) SculptPalette.SuccessGreen else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${set.setNumber}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (done) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                LiveNumberField(
                    value = weightText,
                    ghost = when {
                        set.weightKg == 0.0 -> "BW"
                        else -> ghostWeightKg?.let { weightUnit.formatValue(it) } ?: "–"
                    },
                    isDecimal = true,
                    onValueChange = { raw ->
                        val cleaned = cleanDecimal(raw)
                        weightText = cleaned
                        val kg = cleaned.replace(',', '.').toDoubleOrNull()?.let { weightUnit.toKg(it) }
                        sentWeights.addLast(kg)
                        while (sentWeights.size > 12) sentWeights.removeFirst()
                        onChange { it.copy(weightKg = kg, autoFilledWeight = false) }
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "×",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LiveNumberField(
                    value = repsText,
                    ghost = ghostReps.toString(),
                    isDecimal = false,
                    onValueChange = { raw ->
                        repsText = raw.filter { it.isDigit() }.take(3)
                        val reps = repsText.toIntOrNull()
                        sentReps.addLast(reps)
                        while (sentReps.size > 12) sentReps.removeFirst()
                        onChange { it.copy(reps = reps, autoFilledReps = false) }
                    },
                    modifier = Modifier.weight(1f)
                )
                val checkInteraction = remember { MutableInteractionSource() }
                val checkBg by animateColorAsState(
                    targetValue = if (done) SculptPalette.SuccessGreen else accent.softContainer,
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "liveSetCheckBg"
                )
                val checkTint by animateColorAsState(
                    targetValue = if (done) Color.White else accent.onSoftContainer,
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "liveSetCheckTint"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .sculptPressScale(checkInteraction, 0.88f)
                        .clip(SculptShapes.InnerThumbRadius)
                        .background(checkBg)
                        .clickable(interactionSource = checkInteraction, indication = null, onClick = onToggleDone)
                        .semantics {
                            contentDescription = if (done) "Set ${set.setNumber} done, tap to undo" else "Complete set ${set.setNumber}"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = checkTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/** A small pill next to "Form guide", for Plates and BW. */
@Composable
private fun LivePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalSplitAccent.current
    Surface(
        shape = SculptShapes.PillRadius,
        color = if (selected) accent.softContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(SculptShapes.PillRadius)
            .clickable(onClick = onClick)
            .semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) accent.onSoftContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LiveNumberField(
    value: String,
    ghost: String,
    isDecimal: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val focusManager = LocalFocusManager.current
    val textStyle = MaterialTheme.typography.titleLarge.copy(
        fontSize = 22.sp,
        fontFeatureSettings = "tnum",
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(accent.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier.padding(horizontal = 4.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (value.isEmpty()) {
                    Text(
                        text = ghost,
                        style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.90f))
                    )
                }
                inner()
            }
        }
    )
}

/** "40 kg × 12", with the average when the sets differed. */
internal fun PreviousPerformanceHint.shortLabel(unit: WeightUnit): String {
    val weight = weightKg?.takeIf { it > 0.0 }?.let { "${unit.formatValue(it)} ${unit.suffix}" }
    val reps = averageReps(repsLabel)
    return when {
        weight != null && reps != null -> "$weight × $reps"
        weight != null -> weight
        reps != null -> "$reps reps"
        else -> "logged"
    }
}

private fun cleanDecimal(raw: String): String {
    val out = StringBuilder()
    var separator = false
    for (ch in raw) {
        when {
            ch.isDigit() -> out.append(ch)
            (ch == '.' || ch == ',') && !separator -> {
                separator = true
                out.append(ch)
            }
        }
        if (out.length >= 6) break
    }
    return out.toString()
}

/** "Goal 60 kg · 7.5 kg to go" on the exercise she has a goal for, with a slim bar. */
@Composable
private fun LiveGoalChip(goal: GoalProgress, weightUnit: WeightUnit) {
    val accent = LocalSplitAccent.current
    Surface(shape = SculptShapes.InnerThumbRadius, color = accent.softContainer) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = buildString {
                    append("Goal ${weightUnit.formatValue(goal.goal.targetWeightKg)} ${weightUnit.suffix}")
                    goal.remainingKg?.takeIf { it > 0.01 }?.let { left ->
                        append(" · ${weightUnit.formatValue(left)} ${weightUnit.suffix} to go")
                    }
                    goal.goal.targetDateIso?.let { date ->
                        com.sculptflow.app.presentation.progress.goalDate(date).takeIf { it.isNotBlank() }?.let { append(" · by $it") }
                    }
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = accent.onSoftContainer
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(SculptShapes.PillRadius)
                    .background(accent.onSoftContainer.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(goal.fraction.coerceIn(0.02f, 1f))
                        .height(4.dp)
                        .clip(SculptShapes.PillRadius)
                        .background(accent.primary)
                )
            }
        }
    }
}
