package com.sculptflow.app.presentation.train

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.ExerciseDemoLoop
import com.sculptflow.app.designsystem.components.SculptEmptyState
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
 * Flow: Train ("Start workout") -> this screen -> sets are ticked (tap the check or swipe the
 * row right) -> rest timer docks at the bottom -> "Next" moves on -> "Finish" returns to Train
 * where the recap is waiting. It reads and writes exactly the same day log as the Train list,
 * so she can leave and come back at any point without losing anything.
 */
@Composable
fun LiveWorkoutScreen(
    state: TrainUiState,
    sessionStartedAtMs: Long?,
    onEvent: (TrainEvent) -> Unit,
    onMinimize: () -> Unit,
    onFinish: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val exercises = state.exercises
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
        exercises.indexOfFirst { ex -> !ex.isFullyLogged(state.logEntriesByExerciseId[ex.id]) }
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            LiveHeader(
                title = state.selectedDayType.label,
                sessionStartedAtMs = sessionStartedAtMs,
                exerciseIndex = currentIndex,
                exerciseCount = exercises.size,
                onMinimize = onMinimize,
                onFinish = onFinish,
                canFinish = state.completedExerciseCount > 0
            )

            LiveProgressSegments(
                exercises = exercises,
                entries = state.logEntriesByExerciseId,
                currentIndex = currentIndex,
                onSelect = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            state.cycleDayNote?.let { note ->
                CycleDayNoteCard(
                    note = note,
                    compact = true,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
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
                    previousHint = state.previousHintsByGroup[exercise.prGroupId],
                    weightUnit = state.weightUnit,
                    flexEnabled = state.cycleFlexEnabled,
                    onSetEffort = { effort -> onEvent(TrainEvent.SetExerciseEffort(exercise, effort)) },
                    onSaveSets = { sets, newlyCompleted ->
                        onEvent(TrainEvent.SaveExerciseSets(exercise, sets, newlyCompleted))
                        if (newlyCompleted && !state.autoStartRestTimer &&
                            exercise.muscleGroup != MuscleGroup.CARDIO
                        ) {
                            val rest = exercise.defaultRestSeconds.takeIf { it > 0 } ?: state.defaultRestSeconds
                            onEvent(
                                TrainEvent.StartTimer(
                                    seconds = rest,
                                    label = "Rest",
                                    nextExerciseName = exercises.getOrNull(page + 1)?.name
                                )
                            )
                        }
                    },
                    onToggleSimple = { onEvent(TrainEvent.ToggleExercise(exercise)) },
                    onStartTimer = { secs, label -> onEvent(TrainEvent.StartTimer(secs, label)) },
                    onOpenGuide = { onEvent(TrainEvent.OpenGuide(exercise)) }
                )
            }

            Spacer(modifier = Modifier.height(if (state.isTimerRunning) 96.dp else 84.dp))
        }

        // Bottom action: the rest timer while resting, otherwise "Next" / "Finish".
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AnimatedVisibility(
                visible = state.isTimerRunning,
                enter = SculptMotion.dockEnter(reducedMotion),
                exit = SculptMotion.dockExit(reducedMotion)
            ) {
                RestTimerDock(
                    remainingSec = state.timerRemainingSec,
                    totalSec = state.timerTotalSec,
                    label = state.timerLabel,
                    nextExerciseName = state.timerNextExerciseName,
                    onAdjust = { delta -> onEvent(TrainEvent.AdjustTimer(delta)) },
                    onStop = { onEvent(TrainEvent.StopTimer) }
                )
            }
            AnimatedVisibility(
                visible = !state.isTimerRunning,
                enter = SculptMotion.dockEnter(reducedMotion),
                exit = SculptMotion.dockExit(reducedMotion)
            ) {
                val current = exercises[currentIndex]
                val next = exercises.getOrNull(currentIndex + 1)
                val allLogged = exercises.all { it.isFullyLogged(state.logEntriesByExerciseId[it.id]) }
                val isFinishAction = allLogged || next == null
                val label = when {
                    isFinishAction -> "Finish workout"
                    current.isFullyLogged(state.logEntriesByExerciseId[current.id]) -> "Next: ${next.name}"
                    else -> "Skip to ${next.name}"
                }
                val liveCtaInteraction = remember { MutableInteractionSource() }
                val liveCtaBg by animateColorAsState(
                    targetValue = if (isFinishAction) SculptPalette.SuccessGreen else accent.primary,
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "liveBottomCtaBg"
                )
                Button(
                    onClick = {
                        if (isFinishAction) {
                            onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(currentIndex + 1) }
                        }
                    },
                    interactionSource = liveCtaInteraction,
                    shape = SculptShapes.PillRadius,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = liveCtaBg,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sculptPressScale(liveCtaInteraction, 0.96f)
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
                    AnimatedVisibility(visible = !isFinishAction) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    state.activeGuideExercise?.let { guideExercise ->
        ExerciseGuideSheet(
            exercise = guideExercise,
            existingLog = state.logEntriesByExerciseId[guideExercise.id],
            previousHint = state.previousHintsByGroup[guideExercise.prGroupId],
            selectedDateLabel = null,
            swappedFrom = state.swappedOriginalByDisplayedId[guideExercise.id],
            swapAlternatives = state.activeSwapAlternatives,
            onSwapExercise = { originalId, replacement ->
                onEvent(TrainEvent.SwapExercise(originalId, replacement))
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
            isCustomAdded = guideExercise.id in state.customAddedExerciseIds,
            onRemoveFromRoutine = {
                onEvent(TrainEvent.RemoveCustomExercise(guideExercise.id))
            }
        )
    }
}

/** An exercise counts as fully logged when every planned set is ticked (or it was ticked as a whole). */
@Suppress("UnusedReceiverParameter")
private fun Exercise.isFullyLogged(entry: ExerciseLogEntry?): Boolean = LiveWorkoutPlanner.isFullyLogged(entry)

@Composable
private fun LiveHeader(
    title: String,
    sessionStartedAtMs: Long?,
    exerciseIndex: Int,
    exerciseCount: Int,
    canFinish: Boolean,
    onMinimize: () -> Unit,
    onFinish: () -> Unit
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sessionStartedAtMs) {
        while (sessionStartedAtMs != null) {
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val elapsed = sessionStartedAtMs?.let { ((now - it) / 1000L).coerceAtLeast(0L) } ?: 0L
    val clock = "%d:%02d".format(elapsed / 60, elapsed % 60)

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
        TextButton(onClick = onFinish, enabled = canFinish) {
            Text("Finish", fontWeight = FontWeight.Bold)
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (index == currentIndex) 6.dp else 4.dp)
                    .clip(CircleShape)
                    .background(track)
                    .clickable { onSelect(index) }
                    .semantics { contentDescription = "${exercise.name}: $done of $planned sets" }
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

@Composable
private fun LiveExercisePage(
    exercise: Exercise,
    logEntry: ExerciseLogEntry?,
    previousHint: PreviousPerformanceHint?,
    weightUnit: WeightUnit,
    flexEnabled: Boolean,
    onSetEffort: (EffortRating?) -> Unit,
    onSaveSets: (List<WorkoutSetEntry>, Boolean) -> Unit,
    onToggleSimple: () -> Unit,
    onStartTimer: (Int, String) -> Unit,
    onOpenGuide: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val isResistance = !exercise.isPrePostStretch && exercise.muscleGroup != MuscleGroup.CARDIO

    val savedSets = logEntry?.setsDetail.orEmpty()
    var sets by remember(exercise.id, savedSets) {
        mutableStateOf(LiveWorkoutPlanner.plannedSets(savedSets, exercise.defaultSets))
    }
    // The same planner the lock-screen "Done" uses, so a set ticked here or there logs identically.
    // With cycle-aware training on, a Hard rating eases what the untouched sets are planned at.
    val target = SetTargetPlanner.targetFor(
        previousWeightKg = previousHint?.weightKg,
        previousRepsLabel = previousHint?.repsLabel,
        defaultReps = exercise.defaultReps,
        flexEnabled = flexEnabled,
        effort = logEntry?.effort
    )
    val ghostWeightKg = target.weightKg
    val ghostReps = target.reps

    fun commit(next: List<WorkoutSetEntry>, newlyCompleted: Boolean) {
        sets = next
        onSaveSets(next, newlyCompleted)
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
                .height(210.dp)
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
                if (exercise.defaultRestSeconds > 0) add("Rest ${exercise.defaultRestSeconds}s")
            }.joinToString("  ·  ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (previousHint != null && isResistance) {
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = accent.softContainer
                    ) {
                        Text(
                            text = previousHint.weightKg?.let { kg ->
                                "Last time ${weightUnit.formatValue(kg)} ${weightUnit.suffix}" +
                                    (previousHint.repsLabel?.let { " × $it" } ?: "")
                            } ?: "Last time ${previousHint.repsLabel.orEmpty()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent.onSoftContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Text(
                    text = "Form guide",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent.primary,
                    modifier = Modifier
                        .clip(SculptShapes.PillRadius)
                        .clickable(onClick = onOpenGuide)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }

        if (isResistance) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("SET" to 44.dp, weightUnit.label.uppercase() to null, "REPS" to null, "" to 56.dp)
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
                        weightUnit = weightUnit,
                        ghostWeightKg = ghostWeightKg,
                        ghostReps = ghostReps,
                        onChange = { updated ->
                            commit(sets.mapIndexed { i, s -> if (i == index) updated else s }, false)
                        },
                        onToggleDone = {
                            val nowDone = !set.isCompleted
                            SculptHaptics.completion(haptic, nowDone)
                            val filled = if (nowDone) {
                                SetTargetPlanner.fillForCompletion(set, target)
                            } else {
                                set.copy(isCompleted = false)
                            }
                            commit(sets.mapIndexed { i, s -> if (i == index) filled else s }, nowDone)
                        }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        val last = sets.lastOrNull()
                        commit(
                            sets + WorkoutSetEntry(
                                setNumber = (last?.setNumber ?: 0) + 1,
                                weightKg = last?.weightKg,
                                reps = last?.reps
                            ),
                            false
                        )
                    },
                    enabled = sets.size < 10
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add set", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { commit(sets.dropLast(1), false) },
                    enabled = sets.size > 1 && sets.lastOrNull()?.isCompleted == false
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove set")
                }
            }

            AnimatedVisibility(visible = sets.any { it.isCompleted }) {
                val openSetsUntouched = sets.any { !it.isCompleted && (it.weightKg == null || it.reps == null) }
                EffortRatingRow(
                    selected = logEntry?.effort,
                    easedTargetLabel = if (target.isEased && openSetsUntouched) {
                        val load = ghostWeightKg?.let { "${weightUnit.formatValue(it)} ${weightUnit.suffix} × $ghostReps" }
                            ?: "$ghostReps reps"
                        "Remaining sets eased to $load. Change any of them if you feel good."
                    } else {
                        null
                    },
                    onSelect = onSetEffort
                )
            }

            Text(
                text = "Tip: swipe a set to the right to tick it off.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            // Cardio and mobility: one tap to log, plus a timer when the exercise has a duration.
            val done = logEntry?.isCompleted == true
            val reducedMotion = LocalReducedMotion.current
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
            val doneBtnInteraction = remember { MutableInteractionSource() }
            val doneBtnBg by animateColorAsState(
                targetValue = if (done) SculptPalette.SuccessGreen else accent.primary,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "liveMarkDoneBg"
            )
            Button(
                onClick = {
                    SculptHaptics.completion(haptic, !done)
                    onToggleSimple()
                },
                interactionSource = doneBtnInteraction,
                shape = SculptShapes.PillRadius,
                colors = ButtonDefaults.buttonColors(
                    containerColor = doneBtnBg,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .sculptPressScale(doneBtnInteraction, 0.96f)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                AnimatedContent(
                    targetState = done,
                    transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                    label = "liveMarkDoneLabel"
                ) { isDone ->
                    Text(if (isDone) "Done" else "Mark as done", fontWeight = FontWeight.Bold)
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
    weightUnit: WeightUnit,
    ghostWeightKg: Double?,
    ghostReps: Int,
    onChange: (WorkoutSetEntry) -> Unit,
    onToggleDone: () -> Unit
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
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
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
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (done) SculptPalette.SuccessGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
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
                    ghost = ghostWeightKg?.let { weightUnit.formatValue(it) } ?: "0",
                    isDecimal = true,
                    onValueChange = { raw ->
                        val cleaned = cleanDecimal(raw)
                        weightText = cleaned
                        val kg = cleaned.replace(',', '.').toDoubleOrNull()?.let { weightUnit.toKg(it) }
                        sentWeights.addLast(kg)
                        while (sentWeights.size > 12) sentWeights.removeFirst()
                        onChange(set.copy(weightKg = kg))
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
                        onChange(set.copy(reps = reps))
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
                        .clip(RoundedCornerShape(14.dp))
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

@Composable
private fun LiveNumberField(
    value: String,
    ghost: String,
    isDecimal: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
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
            keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        modifier = modifier.padding(horizontal = 4.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) {
                if (value.isEmpty()) {
                    Text(
                        text = ghost,
                        style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                    )
                }
                inner()
            }
        }
    )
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
