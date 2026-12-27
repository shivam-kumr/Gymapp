package com.sculptflow.app.presentation.train

import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import com.sculptflow.domain.usecase.DetectPersonalRecordUseCase
import com.sculptflow.domain.usecase.SetTargetPlanner
import com.sculptflow.domain.usecase.CyclePhaseEstimator
import com.sculptflow.domain.model.PlateLoading
import com.sculptflow.domain.usecase.LiveWorkoutPlanner
import com.sculptflow.domain.usecase.PersonalRecordHit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.LiveWorkoutCoordinator
import com.sculptflow.app.platform.SculptWidgetUpdater
import com.sculptflow.domain.model.CycleDayNote
import com.sculptflow.domain.model.CycleInsights
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.usecase.LivePlanExercise
import com.sculptflow.domain.usecase.LiveWorkoutPlan
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.nextToEarn
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MilestoneEncouragements
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.StretchPhase
import com.sculptflow.domain.model.UnifiedSplitTab
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutCompletionRecap
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.model.toUnifiedTab
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import com.sculptflow.app.data.local.PreferencesStore
import com.sculptflow.app.data.local.CYCLE_NOTE_QUIET_DAYS
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.RecoverySummary
import com.sculptflow.domain.usecase.DifficultyFeedback
import com.sculptflow.domain.usecase.PersonalRecordKind
import com.sculptflow.domain.usecase.SwapOption
import com.sculptflow.domain.usecase.ExerciseSearch
import com.sculptflow.domain.usecase.SwapSuggester
import com.sculptflow.domain.usecase.WorkoutPlanCompletion

data class TrainUiState(
    val selectedDateIso: String = LocalDate.now().toString(),
    val selectedDayType: WorkoutDayType = WorkoutDayType.PULL,
    val selectedStretchPhase: StretchPhase = StretchPhase.PRE_WORKOUT,
    val suggestedDayType: WorkoutDayType = WorkoutDayType.PULL,
    val sessionStatus: SessionStatus = SessionStatus.WORKOUT,
    val selectedMuscleFilter: MuscleGroup? = null,
    val availableMuscles: List<MuscleGroup> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    /** Complete resolved daily plan (swaps, removals, custom additions applied), ignoring muscle filter. */
    val allExercises: List<Exercise> = emptyList(),
    val customAddedExerciseIds: Set<String> = emptySet(),
    /** Built-in exercises she took out of this day's routine; "Bring back" puts them all back. */
    val removedFromDayCount: Int = 0,
    val swappedOriginalByDisplayedId: Map<String, Exercise> = emptyMap(),
    val mandatoryStretches: List<Exercise> = emptyList(),
    val logEntriesByExerciseId: Map<String, ExerciseLogEntry> = emptyMap(),
    val previousHintsByGroup: Map<String, PreviousPerformanceHint> = emptyMap(),
    val completedStretchIds: Set<String> = emptySet(),
    val currentStreakDays: Int = 0,
    val defaultRestSeconds: Int = 90,
    val autoStartRestTimer: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val activeGuideExercise: Exercise? = null,
    val activeSwapAlternatives: List<Exercise> = emptyList(),
    val showStretchSheet: Boolean = false,
    val timerRemainingSec: Int = 0,
    val timerTotalSec: Int = 0,
    val timerLabel: String = "Rest Timer",
    val timerNextExerciseName: String? = null,
    val isTimerRunning: Boolean = false,
    val hydrationMl: Int = 0,
    val hydrationTargetMl: Int = 2200,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val showHydrationSheet: Boolean = false,
    val todayCycleTag: CycleEnergyTag? = null,
    val activeRecap: WorkoutCompletionRecap? = null,
    /** Cycle-aware training is on. Hard eases the remaining sets either way; this adds the cycle notes. */
    val cycleFlexEnabled: Boolean = false,
    /** Her own Plates switch per exercise id, from the guide. */
    val plateOverrides: Map<String, Boolean> = emptyMap(),
    /** Soft note for a likely harder day; only ever shown inside the app. */
    val cycleDayNote: CycleDayNote? = null,
    /** Set when the lock-screen notification moved on to another exercise. */
    val liveFocusRequest: LiveWorkoutCoordinator.FocusRequest? = null,
    /** False only for the first moments after a cold start, before the day's log has been read. */
    val isLoaded: Boolean = false,
    /** The exercise the "Machine taken?" sheet is open for, as shown on screen. */
    val swapSheetExercise: Exercise? = null,
    /** Opened from the exercise guide: go straight to the full list, the guide has the suggestions. */
    val swapSheetShowsAll: Boolean = false,
    /** 2–3 alternatives for it, her usual swap first. */
    val swapOptions: List<SwapOption> = emptyList(),
    /** The whole exercise list for "Choose from all exercises"; only set while the sheet is open. */
    val swapSearch: ExerciseSearch? = null,
    /** Already in today's plan or standing in for something, so it can't be picked as a swap. */
    val idsInTodaysPlan: Set<String> = emptySet(),
    /** Open strength goals by movement group, for the chip on the live workout. */
    val goalsByGroup: Map<String, GoalProgress> = emptyMap(),
    /** Soft line after a short night (Health Connect, today only). Never a rule. */
    val recoveryNote: String? = null
) {
    val activeUnifiedTab: UnifiedSplitTab
        get() = selectedDayType.toUnifiedTab()

    /** One Plates rule everywhere: the equipment in the name, unless she switched it in the guide. */
    fun plateLoadingFor(exercise: Exercise): PlateLoading =
        PlateLoading.resolve(exercise.name, exercise.assetFolder, plateOverrides[exercise.id])

    val preStretches: List<Exercise>
        get() = mandatoryStretches.filter { it.stretchPhase == StretchPhase.PRE_WORKOUT }

    val postStretches: List<Exercise>
        get() = mandatoryStretches.filter { it.stretchPhase == StretchPhase.POST_WORKOUT }

    /** Complete resolved daily plan (swaps, removals, custom additions applied), ignoring muscle filter. */
    val planExercises: List<Exercise>
        get() = allExercises.ifEmpty { exercises }.distinctBy { it.id }

    private val requiredPlanExercises: List<Exercise>
        get() = if (selectedDayType == WorkoutDayType.STRETCH) {
            planExercises
        } else {
            planExercises.filter { !it.isPrePostStretch }
        }

    val planExerciseCount: Int
        get() = requiredPlanExercises.size

    val completedExerciseCount: Int
        get() = requiredPlanExercises.count { ex ->
            if (selectedDayType == WorkoutDayType.STRETCH) {
                ex.id in completedStretchIds
            } else {
                logEntriesByExerciseId[ex.id]?.isFullyLogged == true
            }
        }

    /** At least one set (or exercise) is logged in the full daily plan, even if no exercise is finished yet. */
    val hasLoggedWork: Boolean
        get() = completedExerciseCount > 0 || requiredPlanExercises.any { ex ->
            if (selectedDayType == WorkoutDayType.STRETCH) {
                ex.id in completedStretchIds
            } else {
                val entry = logEntriesByExerciseId[ex.id]
                entry != null && (entry.isFullyLogged || entry.setsDetail.any { it.isCompleted } || (entry.isCompleted && entry.setsDetail.isEmpty()))
            }
        }

    val mustExercisesRemaining: Int
        get() = requiredPlanExercises.count { it.isMustPerform && logEntriesByExerciseId[it.id]?.isFullyLogged != true }

    /** Rough minutes for what is still open in the complete daily plan. */
    val estimatedMinutesLeft: Int
        get() = LiveWorkoutPlanner.estimatedMinutesLeft(requiredPlanExercises, logEntriesByExerciseId, defaultRestSeconds)

    val completedStretchCount: Int
        get() = mandatoryStretches.count { it.id in completedStretchIds }

    val isWorkoutComplete: Boolean
        get() = requiredPlanExercises.isNotEmpty() && completedExerciseCount == requiredPlanExercises.size
}

sealed interface TrainEvent {
    data class SelectDate(val dateIso: String) : TrainEvent
    data class SelectUnifiedTab(val tab: UnifiedSplitTab) : TrainEvent
    data class SelectDayType(val dayType: WorkoutDayType) : TrainEvent
    data class SelectStretchPhase(val phase: StretchPhase) : TrainEvent
    data class SelectMuscleFilter(val muscleGroup: MuscleGroup?) : TrainEvent
    data class ToggleExercise(val exercise: Exercise) : TrainEvent
    data class OpenGuide(val exercise: Exercise) : TrainEvent
    data object CloseGuide : TrainEvent
    data class SaveExerciseMetrics(
        val exercise: Exercise,
        val weightKg: Double?,
        val sets: Int?,
        val reps: String?,
        val notes: String
    ) : TrainEvent
    data class SaveExerciseSets(
        val exercise: Exercise,
        val sets: List<WorkoutSetEntry>,
        val startRestIfNewlyCompleted: Boolean = true
    ) : TrainEvent
    data class SwapExercise(
        val originalExerciseId: String,
        val replacementExercise: Exercise?,
        /** From the swap sheet: close it. A guide open behind it moves to the new exercise; none is opened. */
        val fromSwapSheet: Boolean = false
    ) : TrainEvent
    data class OpenSwapSheet(val exercise: Exercise, val showAll: Boolean = false) : TrainEvent
    data object CloseSwapSheet : TrainEvent
    data class OpenStretchSheet(val open: Boolean) : TrainEvent
    data class ToggleStretch(val stretchId: String) : TrainEvent
    data class StartTimer(
        val seconds: Int,
        val label: String = "Rest Timer",
        val nextExerciseName: String? = null
    ) : TrainEvent
    data class AdjustTimer(val deltaSeconds: Int) : TrainEvent
    data object StopTimer : TrainEvent
    data class AddHydration(val deltaMl: Int) : TrainEvent
    data class OpenHydrationSheet(val open: Boolean) : TrainEvent
    data object OpenRecap : TrainEvent
    data object DismissRecap : TrainEvent
    data class SetCyclePhase(val tag: CycleEnergyTag?) : TrainEvent
    data class AddCustomExercise(val dayType: WorkoutDayType, val exerciseId: String) : TrainEvent
    data class RemoveCustomExercise(val exerciseId: String) : TrainEvent
    /** Takes the shown exercise (or the one it stands in for) out of today's day routine. History stays. */
    data class RemoveFromRoutine(val exerciseId: String) : TrainEvent
    /** Undo for [RemoveFromRoutine] on a built-in exercise. */
    data class RestoreToRoutine(val dayType: WorkoutDayType, val exerciseId: String) : TrainEvent
    data object RestoreRemovedForDay : TrainEvent
    /** The X on the cycle note: hides it for the rest of today. */
    data object DismissCycleNote : TrainEvent
    /** One-tap feel rating; null clears it. */
    data class SetExerciseEffort(val exercise: Exercise, val effort: EffortRating?) : TrainEvent
    /** Her Plates switch in the guide; null follows the equipment again. */
    data class SetPlatesShown(val exerciseId: String, val shown: Boolean?) : TrainEvent
    /** The guide's note, saved without touching her sets. */
    data class SaveExerciseNote(val exercise: Exercise, val notes: String) : TrainEvent
    /** The live screen is now showing this exercise. */
    data class LiveFocusChanged(val exerciseId: String) : TrainEvent
    /** Finish tapped in the live screen: the in-app recap is the summary, the notification clears. */
    data object FinishLiveWorkout : TrainEvent
    /** The exercise list or its targets changed on screen; refresh the live notification's plan. */
    data object SyncLivePlan : TrainEvent
}

sealed interface TrainEffect {
    data class ShowMessage(
        val message: String,
        val undoExercise: Exercise? = null,
        /** The sets as they were before, so Undo gives back exactly what was ticked. */
        val undoSets: List<WorkoutSetEntry> = emptyList(),
        /** Any other Undo, sent back as is. */
        val undoEvent: TrainEvent? = null
    ) : TrainEffect
    data class OpenScratchCard(val perk: BoyfriendPerk) : TrainEffect
    data class PersonalRecord(val hit: PersonalRecordHit) : TrainEffect
    /** One-time temporary feedback emitted only when Hard actually eases remaining open sets. */
    data class DifficultyAdjusted(
        val exerciseId: String,
        val message: String,
        val token: Long
    ) : TrainEffect
    /** Dismisses any active difficulty feedback (all exercises if [exerciseId] is null). */
    data class DismissDifficultyFeedback(val exerciseId: String? = null) : TrainEffect
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
/** The form guide lists only a few swaps; the "Machine taken?" sheet picks its own three. */
private const val MAX_GUIDE_SWAPS = 5

class TrainViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now().toString())
    private val manualDayOverride = MutableStateFlow<WorkoutDayType?>(null)
    private val stretchPhaseFlow = MutableStateFlow(StretchPhase.PRE_WORKOUT)
    private val muscleFilterFlow = MutableStateFlow<MuscleGroup?>(null)
    private val activeGuideFlow = MutableStateFlow<Exercise?>(null)
    private val stretchSheetFlow = MutableStateFlow(false)
    private val hydrationSheetFlow = MutableStateFlow(false)
    private val activeRecapFlow = MutableStateFlow<WorkoutCompletionRecap?>(null)
    private val swapSheetFlow = MutableStateFlow<TrainEvent.OpenSwapSheet?>(null)

    // When the live workout was started for a date. The session itself lives in the app-wide
    // LiveWorkoutCoordinator so the lock-screen notification keeps working with the app closed.
    val liveSessionStart: StateFlow<Pair<String, Long>?> = container.liveWorkout.session
        .map { session -> session?.let { it.dateIso to it.startedAtMs } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun markLiveSessionStarted() {
        container.liveWorkout.start(selectedDateFlow.value, uiState.value.selectedDayType)
        syncLivePlan()
    }

    /**
     * Hands the lock-screen notification the exercise order, last-time weights and rests the app is
     * showing. The screens call this (via [TrainEvent.SyncLivePlan]) only when those inputs change,
     * so nothing is recomputed every second while the phone is locked.
     */
    private fun syncLivePlan() {
        val current = uiState.value
        if (!container.liveWorkout.isActiveFor(current.selectedDateIso) || current.planExercises.isEmpty()) return
        container.liveWorkout.updatePlan(buildLivePlan(current), current.weightUnit)
    }

    private val _effects = MutableSharedFlow<TrainEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<TrainEffect> = _effects.asSharedFlow()
    private var difficultyFeedbackToken = 0L
    private var lastLiveFocusExerciseId: String? = null

    init {
        viewModelScope.launch {
            container.restTimerController.completedEvents.collect { msg ->
                _effects.emit(TrainEffect.ShowMessage(msg))
            }
        }
        // If the app was left open overnight and the user was looking at "Today", follow the
        // calendar to the new day so the next workout is not logged under yesterday's date.
        viewModelScope.launch {
            var previousToday = container.today.value
            container.today.collect { newToday ->
                if (newToday != previousToday) {
                    if (selectedDateFlow.value == previousToday.toString()) {
                        selectedDateFlow.value = newToday.toString()
                        manualDayOverride.value = null
                        muscleFilterFlow.value = null
                    }
                    previousToday = newToday
                }
            }
        }
    }

    private fun buildLivePlan(state: TrainUiState): LiveWorkoutPlan = LiveWorkoutPlan(
        dateIso = state.selectedDateIso,
        dayType = state.selectedDayType,
        exercises = state.planExercises.map { exercise ->
            val hint = state.previousHintsByGroup[exercise.prGroupId]
            LivePlanExercise(
                exercise = exercise,
                previousWeightKg = hint?.weightKg,
                previousRepsLabel = hint?.repsLabel,
                restSeconds = exercise.defaultRestSeconds.takeIf { it > 0 } ?: state.defaultRestSeconds
            )
        },
        flexEnabled = state.cycleFlexEnabled
    )

    private val dayLogFlow = selectedDateFlow.flatMapLatest { dateIso ->
        container.observeDailySession(dateIso)
    }

    private val previousHintsFlow = selectedDateFlow.flatMapLatest { dateIso ->
        container.observePreviousExerciseHints(dateIso)
    }

    private data class FilterSelection(
        val dateIso: String,
        val overrideDay: WorkoutDayType?,
        val muscle: MuscleGroup?,
        val stretchPhase: StretchPhase
    )

    private data class OverlayState(
        val guide: Exercise?,
        val showStretch: Boolean,
        val showHydration: Boolean,
        val hints: Map<String, PreviousPerformanceHint>,
        val streakDays: Int,
        val defaultRestSec: Int,
        val autoRest: Boolean,
        val keepAwake: Boolean,
        val hydrationMl: Int,
        val hydrationTargetMl: Int,
        val weightUnit: WeightUnit,
        val plateOverrides: Map<String, Boolean>
    )

    private val selectionFlow = combine(
        selectedDateFlow,
        manualDayOverride,
        muscleFilterFlow,
        stretchPhaseFlow
    ) { dateIso, overrideDay, muscle, stretchPhase ->
        FilterSelection(dateIso, overrideDay, muscle, stretchPhase)
    }

    private val prefOverlayFlow = combine(
        container.observeAttendanceStatsLive(),
        container.preferencesStore.state,
        container.observeBodyMetrics.observeRawEntries()
    ) { stats, prefs, rawBody ->
        val latestWeight = rawBody.firstOrNull { it.weightKg != null }?.weightKg
        val targetMl = container.observeBodyMetrics.computeMetabolicTargets(
            weightKg = latestWeight,
            heightCm = prefs.userHeightCm,
            ageYears = prefs.userAgeYears,
            activityLevel = prefs.activityLevel,
            goalFocus = prefs.goalFocus
        )?.hydrationTargetMl ?: 2200
        Triple(stats.currentStreakDays, prefs, targetMl)
    }

    private val baseOverlayFlow = combine(
        activeGuideFlow,
        stretchSheetFlow,
        hydrationSheetFlow,
        previousHintsFlow,
        prefOverlayFlow
    ) { guide, showStretch, showHydration, hints, prefTriple ->
        val (_, prefs, hydrationTarget) = prefTriple
        OverlayState(
            guide = guide,
            showStretch = showStretch,
            showHydration = showHydration,
            hints = hints,
            streakDays = prefTriple.first,
            defaultRestSec = prefs.defaultRestSeconds,
            autoRest = prefs.autoStartRestTimer,
            keepAwake = prefs.keepScreenAwake,
            hydrationMl = prefs.hydrationMl,
            hydrationTargetMl = hydrationTarget,
            weightUnit = prefs.weightUnit,
            plateOverrides = prefs.plateOverrides
        )
    }

    private val cycleAndFocusFlow = combine(
        container.observeCycleInsightsLive(),
        container.liveWorkout.focusRequests,
        container.preferencesStore.state.map { it.cycleNoteDismissedIso }.distinctUntilChanged()
    ) { insights, focus, dismissed -> Triple(insights, focus, dismissed) }

    private val routineEditsFlow = combine(
        container.observeRoutineAdditions(),
        container.preferencesStore.state.map { it.removedRoutineExercises }.distinctUntilChanged()
    ) { additions, removed -> RoutineEdits(additions, removed) }

    private class RoutineEdits(val additions: List<RoutineExerciseAddition>, val removed: Set<String>)

    private val overlayWithAdditionsFlow = combine(
        baseOverlayFlow,
        routineEditsFlow,
        container.restTimerController.state,
        activeRecapFlow,
        cycleAndFocusFlow
    ) { overlay, additions, timer, activeRecap, cycleAndFocus ->
        Quad4(overlay, additions, timer, activeRecap, cycleAndFocus.first, cycleAndFocus.second, cycleAndFocus.third)
    }

    private data class Quad4<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val cycle: CycleInsights,
        val focusRequest: LiveWorkoutCoordinator.FocusRequest?,
        val cycleNoteDismissedIso: String?
    )

    private data class TrainExtras(
        val swapSheet: TrainEvent.OpenSwapSheet?,
        val goals: List<GoalProgress>,
        val recovery: RecoverySummary?
    )

    /** Built on first use, off the main thread. Stretches have their own tab and are ticked, not logged. */
    private val swapSearch by lazy {
        ExerciseSearch(container.exerciseRepository.getCatalogExercises().filter { !it.isPrePostStretch })
    }

    private val extrasFlow = combine(
        swapSheetFlow,
        container.observeGoalProgressLive(),
        container.healthConnect.recovery
    ) { sheet, goals, recovery -> TrainExtras(sheet, goals, recovery) }

    val uiState: StateFlow<TrainUiState> = combine(
        selectionFlow,
        container.observeAllWorkoutLogs(),
        dayLogFlow,
        overlayWithAdditionsFlow,
        extrasFlow
    ) { selection, allLogs, currentDayLog, quad, extras ->
        val overlay = quad.first
        val routineAdditions = quad.second.additions
        val removedFromRoutine = quad.second.removed
        val timer = quad.third
        val activeRecap = quad.fourth
        val parsedDate = runCatching { LocalDate.parse(selection.dateIso) }.getOrDefault(LocalDate.now())
        val suggested = container.suggestTodayWorkout(allLogs, parsedDate)
        val rawDay = selection.overrideDay ?: currentDayLog?.dayType ?: suggested

        val activeDay = when (rawDay) {
            WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
            else -> rawDay
        }

        val defaultRoutine = container.exerciseRepository.getExercisesForDay(activeDay)
        val defaultIds = defaultRoutine.map { it.id }.toSet()
        // One she logged on this date stays on this date's list, so nothing she did disappears.
        val loggedHere = currentDayLog?.entries.orEmpty().mapTo(HashSet()) { it.exerciseId }
        val removedHere = defaultRoutine.filter { PreferencesStore.routineKey(activeDay, it.id) in removedFromRoutine }
        val baseRoutineAll = defaultRoutine.filter { it !in removedHere || it.id in loggedHere }
        val addedForDay = routineAdditions
            .filter { addition ->
                val normDay = when (addition.dayType) {
                    WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
                    else -> addition.dayType
                }
                normDay == activeDay && addition.exerciseId !in defaultIds
            }
            .mapNotNull { addition -> container.exerciseRepository.getExerciseById(addition.exerciseId) }
        val customAddedIds = addedForDay.map { it.id }.toSet()

        val allExercisesForDay = (baseRoutineAll + addedForDay).distinctBy { it.id }

        val availableMuscles: List<MuscleGroup> = if (activeDay == WorkoutDayType.STRETCH || activeDay == WorkoutDayType.REST_CARDIO) {
            emptyList()
        } else {
            allExercisesForDay.map { it.muscleGroup }.distinct()
        }

        val effectiveMuscle = selection.muscle?.takeIf { it in availableMuscles }
        val swapMap = currentDayLog?.swappedExerciseIds.orEmpty()
        val swappedOriginals = mutableMapOf<String, Exercise>()
        // Guard against swaps that point at an exercise already on today's list (or already used
        // by another swap): duplicate ids would crash the LazyColumn keys on every launch.
        val occupiedIds = allExercisesForDay.mapTo(HashSet()) { it.id }
        val allResolvedExercises = if (activeDay == WorkoutDayType.STRETCH) {
            allExercisesForDay
        } else {
            allExercisesForDay.map { base ->
                val replacementId = swapMap[base.id]
                val replacement = replacementId
                    ?.takeIf { it != base.id && it !in occupiedIds }
                    ?.let { container.exerciseRepository.getExerciseById(it) }
                if (replacement != null) {
                    occupiedIds += replacement.id
                    swappedOriginals[replacement.id] = base
                    replacement
                } else {
                    base
                }
            }
        }.distinctBy { it.id }
        val displayedExercises = if (effectiveMuscle == null) {
            allResolvedExercises
        } else {
            allResolvedExercises.filter { resolved ->
                val original = swappedOriginals[resolved.id] ?: resolved
                original.muscleGroup == effectiveMuscle
            }
        }

        // The whole day, not just what the muscle filter shows: these can't stand in for anything.
        val idsInTodaysPlan = allExercisesForDay.mapTo(HashSet()) { it.id }.apply {
            allExercisesForDay.forEach { planned -> swapMap[planned.id]?.let(::add) }
        }

        val mandatoryStretches = container.exerciseRepository.getMandatoryStretchesForDay(activeDay)
        val entriesMap = currentDayLog?.entries?.associateBy { it.exerciseId }.orEmpty()

        val activeGuide = overlay.guide
        val swapAlternatives = if (activeGuide != null && !activeGuide.isPrePostStretch) {
            val lookupId = swappedOriginals[activeGuide.id]?.id ?: activeGuide.id
            container.exerciseRepository.getSwapAlternatives(lookupId)
                .filter { it.id != activeGuide.id && it.id !in idsInTodaysPlan }
                .take(MAX_GUIDE_SWAPS)
        } else {
            emptyList()
        }

        // "Machine taken?": resolve against the full daily plan so Live Workout swaps still open
        // even when Train has a muscle filter active.
        val swapSheetShown = extras.swapSheet?.let { sheet ->
            allResolvedExercises.firstOrNull { it.id == sheet.exercise.id }
        }
        val swapOptions = if (swapSheetShown != null) {
            val original = swappedOriginals[swapSheetShown.id] ?: swapSheetShown
            val repo = container.exerciseRepository
            SwapSuggester.suggest(
                original = original,
                candidates = repo.getSwapAlternatives(original.id),
                logs = allLogs,
                groupOf = { id -> repo.getExerciseById(id)?.prGroupId ?: id },
                originalHint = overlay.hints[original.prGroupId],
                excludeIds = idsInTodaysPlan,
                beforeDateIso = selection.dateIso,
                exerciseById = repo::getExerciseById
            )
        } else {
            emptyList()
        }
        val isToday = selection.dateIso == LocalDate.now().toString()

        TrainUiState(
            selectedDateIso = selection.dateIso,
            selectedDayType = activeDay,
            selectedStretchPhase = selection.stretchPhase,
            suggestedDayType = suggested,
            sessionStatus = currentDayLog?.status ?: SessionStatus.WORKOUT,
            selectedMuscleFilter = effectiveMuscle,
            availableMuscles = availableMuscles,
            exercises = displayedExercises.distinctBy { it.id },
            allExercises = allResolvedExercises,
            customAddedExerciseIds = customAddedIds,
            removedFromDayCount = removedHere.count { it.id !in loggedHere },
            swappedOriginalByDisplayedId = swappedOriginals,
            mandatoryStretches = mandatoryStretches,
            logEntriesByExerciseId = entriesMap,
            previousHintsByGroup = withCycleDays(overlay.hints, quad.cycle),
            plateOverrides = overlay.plateOverrides,
            completedStretchIds = currentDayLog?.completedStretchIds.orEmpty(),
            currentStreakDays = overlay.streakDays,
            defaultRestSeconds = overlay.defaultRestSec,
            autoStartRestTimer = overlay.autoRest,
            keepScreenAwake = overlay.keepAwake,
            activeGuideExercise = activeGuide,
            activeSwapAlternatives = swapAlternatives,
            showStretchSheet = overlay.showStretch,
            timerRemainingSec = timer.remainingSeconds,
            timerTotalSec = timer.totalSeconds,
            timerLabel = timer.label,
            timerNextExerciseName = timer.nextExerciseName,
            isTimerRunning = timer.isRunning,
            hydrationMl = overlay.hydrationMl,
            hydrationTargetMl = overlay.hydrationTargetMl,
            weightUnit = overlay.weightUnit,
            showHydrationSheet = overlay.showHydration,
            todayCycleTag = currentDayLog?.cyclePhaseTag,
            activeRecap = activeRecap,
            cycleFlexEnabled = quad.cycle.flexEnabled,
            cycleDayNote = quad.cycle.todayNote?.takeIf {
                selection.dateIso == LocalDate.now().toString() && !cycleNoteQuiet(quad.cycleNoteDismissedIso)
            },
            liveFocusRequest = quad.focusRequest,
            isLoaded = true,
            swapSheetExercise = swapSheetShown,
            swapSheetShowsAll = extras.swapSheet?.showAll == true,
            swapOptions = swapOptions,
            swapSearch = if (swapSheetShown != null) swapSearch else null,
            idsInTodaysPlan = idsInTodaysPlan,
            goalsByGroup = extras.goals
                .filter { it.pace != com.sculptflow.domain.model.GoalPace.ACHIEVED }
                .associateBy { it.goal.prGroupId },
            recoveryNote = extras.recovery?.note?.takeIf { isToday }
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrainUiState()
    )

    fun onEvent(event: TrainEvent) {
        when (event) {
            is TrainEvent.SelectDate -> {
                selectedDateFlow.value = event.dateIso
                manualDayOverride.value = null
                muscleFilterFlow.value = null
            }
            is TrainEvent.SelectUnifiedTab -> {
                val targetDay = when (event.tab) {
                    UnifiedSplitTab.STRETCH -> WorkoutDayType.STRETCH
                    UnifiedSplitTab.PULL -> WorkoutDayType.PULL
                    UnifiedSplitTab.PUSH -> WorkoutDayType.PUSH
                    UnifiedSplitTab.LEGS_PEACH -> WorkoutDayType.LEGS
                    UnifiedSplitTab.REST_CARDIO -> WorkoutDayType.REST_CARDIO
                }
                selectDay(targetDay)
            }
            is TrainEvent.SelectDayType -> selectDay(event.dayType)
            is TrainEvent.SelectStretchPhase -> {
                stretchPhaseFlow.value = event.phase
            }
            is TrainEvent.SelectMuscleFilter -> {
                muscleFilterFlow.value = event.muscleGroup
            }
            is TrainEvent.ToggleExercise -> {
                val dateIso = selectedDateFlow.value
                val current = uiState.value
                if (current.selectedDayType == WorkoutDayType.STRETCH || event.exercise.isPrePostStretch) {
                    viewModelScope.launch {
                        container.toggleStretchCompletion(dateIso, event.exercise.id)
                        checkAndEmitPerkUnlock()
                    }
                    return
                }
                val entry = current.logEntriesByExerciseId[event.exercise.id]
                val wasDone = entry?.isFullyLogged == true
                val setsBefore = entry?.setsDetail.orEmpty()
                val isResistance = event.exercise.muscleGroup != MuscleGroup.CARDIO
                // An entry from before per-set logging (or one saved as a whole) keeps its old toggle,
                // so its numbers are never rewritten. A fresh one gets real sets, like the set table.
                val hasOldSummary = entry != null && (entry.weightKg != null || !entry.completedReps.isNullOrBlank())
                val tickAsSets = isResistance && (setsBefore.isNotEmpty() || (!wasDone && !hasOldSummary))
                val undoSets = if (setsBefore.isEmpty() && tickAsSets) {
                    LiveWorkoutPlanner.plannedSets(emptyList(), event.exercise.defaultSets)
                } else {
                    setsBefore
                }
                viewModelScope.launch {
                    logUnderDay(dateIso, current.selectedDayType) {
                        if (!tickAsSets) {
                            container.toggleExerciseCompletion(dateIso, event.exercise)
                        } else {
                            // The same target as the set table and the live workout: today's weight,
                            // eased after a Hard, otherwise last time's. What she typed is kept.
                            val hint = current.previousHintsByGroup[event.exercise.prGroupId]
                            val planned = LiveWorkoutPlanner.plannedSets(setsBefore, event.exercise.defaultSets)
                            val target = SetTargetPlanner.targetFor(
                                previousWeightKg = hint?.weightKg,
                                previousRepsLabel = hint?.repsLabel,
                                defaultReps = event.exercise.defaultReps,
                                flexEnabled = current.cycleFlexEnabled,
                                effort = entry?.effort,
                                todaySets = planned
                            )
                            container.updateExerciseSets(
                                dateIso = dateIso,
                                exercise = event.exercise,
                                sets = LiveWorkoutPlanner.toggleAllSets(planned, target)
                            )
                        }
                    }
                    if (!wasDone) {
                        val justFinishedWorkout = finishesWorkout(current, event.exercise.id)
                        startAutoRest(current, event.exercise, emptyList(), justFinishedWorkout)
                        val unlocked = container.syncBoyfriendPerks()
                        SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
                        if (justFinishedWorkout) {
                            activeRecapFlow.value = buildWorkoutRecap(current, dateIso, unlocked)
                        } else {
                            container.perkToPopUp(unlocked)?.let { _effects.emit(TrainEffect.OpenScratchCard(it)) }
                            _effects.emit(
                                TrainEffect.ShowMessage(
                                    message = "Logged ${event.exercise.name}",
                                    undoExercise = event.exercise,
                                    undoSets = undoSets
                                )
                            )
                        }
                    } else {
                        // Un-ticking (or Undo): a treat this exercise had just earned goes back too.
                        container.syncBoyfriendPerks()
                        SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
                    }
                }
            }
            is TrainEvent.OpenGuide -> activeGuideFlow.value = event.exercise
            is TrainEvent.CloseGuide -> activeGuideFlow.value = null
            is TrainEvent.SaveExerciseMetrics -> {
                val dateIso = selectedDateFlow.value
                val current = uiState.value
                viewModelScope.launch {
                    logUnderDay(dateIso, current.selectedDayType) {
                        container.updateExerciseMetrics(
                            dateIso = dateIso,
                            exercise = event.exercise,
                            weightKg = event.weightKg,
                            completedSets = event.sets,
                            completedReps = event.reps,
                            notes = event.notes
                        )
                    }
                    activeGuideFlow.value = null
                    val justFinishedWorkout = finishesWorkout(current, event.exercise.id)
                    startAutoRest(current, event.exercise, emptyList(), justFinishedWorkout)
                    val unlocked = container.syncBoyfriendPerks()
                    SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
                    if (justFinishedWorkout) {
                        activeRecapFlow.value = buildWorkoutRecap(current, dateIso, unlocked)
                    } else {
                        container.perkToPopUp(unlocked)?.let { _effects.emit(TrainEffect.OpenScratchCard(it)) }
                        _effects.emit(TrainEffect.ShowMessage("Saved ${event.exercise.name}"))
                    }
                }
            }
            is TrainEvent.SaveExerciseSets -> {
                val dateIso = selectedDateFlow.value
                val current = uiState.value
                val before = current.logEntriesByExerciseId[event.exercise.id]
                val hadWork = before?.isCompleted == true
                val wasDone = before?.isFullyLogged == true
                val hasWork = event.sets.any { it.isCompleted }
                val isDone = event.sets.isNotEmpty() && event.sets.all { it.isCompleted }
                viewModelScope.launch {
                    logUnderDay(dateIso, current.selectedDayType) {
                        container.updateExerciseSets(
                            dateIso = dateIso,
                            exercise = event.exercise,
                            sets = event.sets
                        )
                    }
                    detectRecordForNewSets(dateIso, event.exercise, current, event.sets)
                    announceReachedGoals(current.weightUnit)
                    val justFinishedWorkout = isDone && !wasDone && finishesWorkout(current, event.exercise.id)
                    val ticksBefore = before?.setsDetail.orEmpty().count { it.isCompleted }
                    val ticksNow = event.sets.count { it.isCompleted }
                    if (event.startRestIfNewlyCompleted) {
                        startAutoRest(current, event.exercise, event.sets, justFinishedWorkout)
                    } else if (ticksNow != ticksBefore) {
                        container.restTimerController.updateNext(nextUpAfter(current, event.exercise, event.sets))
                    }
                    // Typing a weight/rep value on an already-logged exercise is a plain edit:
                    // skip the perk/widget sync and never re-open the workout recap for it.
                    // A newly ticked set can reach a goal or a record, so it does sync.
                    val tickedSet = ticksNow > ticksBefore
                    if (hasWork == hadWork && isDone == wasDone && !tickedSet) return@launch
                    val unlocked = container.syncBoyfriendPerks()
                    SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
                    if (justFinishedWorkout) {
                        activeRecapFlow.value = buildWorkoutRecap(current, dateIso, unlocked)
                    } else {
                        container.perkToPopUp(unlocked)?.let { _effects.emit(TrainEffect.OpenScratchCard(it)) }
                    }
                }
            }
            is TrainEvent.SwapExercise -> {
                val dateIso = selectedDateFlow.value
                val current = uiState.value
                val replacementId = event.replacementExercise?.id
                viewModelScope.launch {
                    // One exercise can only be in the day once; its sets are stored under its id.
                    if (replacementId != null && replacementId in current.idsInTodaysPlan) {
                        _effects.emit(TrainEffect.ShowMessage("${event.replacementExercise.name} is already in today's plan"))
                        return@launch
                    }
                    container.setDayTypeForDate(dateIso, current.selectedDayType)
                    container.swapExerciseForDate(
                        dateIso = dateIso,
                        dayType = current.selectedDayType,
                        originalExerciseId = event.originalExerciseId,
                        replacementExerciseId = event.replacementExercise?.id
                    )
                    if (event.fromSwapSheet) swapSheetFlow.value = null
                    if (!event.fromSwapSheet || activeGuideFlow.value != null) {
                        val nextDisplayed = event.replacementExercise
                            ?: container.exerciseRepository.getExerciseById(event.originalExerciseId)
                        activeGuideFlow.value = nextDisplayed
                    }
                    val message = if (event.replacementExercise != null) {
                        "Swapped for today: ${event.replacementExercise.name}"
                    } else {
                        "Restored original exercise"
                    }
                    _effects.emit(TrainEffect.ShowMessage(message))
                }
            }
            is TrainEvent.OpenSwapSheet -> swapSheetFlow.value = event
            is TrainEvent.CloseSwapSheet -> swapSheetFlow.value = null
            is TrainEvent.OpenStretchSheet -> stretchSheetFlow.value = event.open
            is TrainEvent.ToggleStretch -> {
                val dateIso = selectedDateFlow.value
                viewModelScope.launch {
                    if (uiState.value.selectedDayType != WorkoutDayType.STRETCH) {
                        container.setDayTypeForDate(dateIso, uiState.value.selectedDayType)
                    }
                    container.toggleStretchCompletion(dateIso, event.stretchId)
                    checkAndEmitPerkUnlock()
                }
            }
            is TrainEvent.StartTimer -> {
                val current = uiState.value
                val nextName = event.nextExerciseName
                    ?: findNextExerciseName(current, current.activeGuideExercise?.id)
                container.restTimerController.start(event.seconds, event.label, nextName)
            }
            is TrainEvent.AdjustTimer -> container.restTimerController.adjust(event.deltaSeconds)
            is TrainEvent.StopTimer -> container.restTimerController.stop()
            is TrainEvent.AddHydration -> container.preferencesStore.addHydrationMl(event.deltaMl)
            is TrainEvent.OpenHydrationSheet -> hydrationSheetFlow.value = event.open
            is TrainEvent.OpenRecap -> {
                viewModelScope.launch {
                    val unlocked = container.syncBoyfriendPerks()
                    activeRecapFlow.value = buildWorkoutRecap(uiState.value, selectedDateFlow.value, unlocked)
                }
            }
            is TrainEvent.DismissRecap -> activeRecapFlow.value = null
            is TrainEvent.SetCyclePhase -> {
                val dateIso = selectedDateFlow.value
                val currentDay = uiState.value.selectedDayType
                viewModelScope.launch {
                    container.setCyclePhase(dateIso, currentDay, event.tag)
                }
            }
            is TrainEvent.AddCustomExercise -> {
                // Adding back a built-in one she removed just puts it back where it was.
                container.preferencesStore.restoreRoutineExercise(event.dayType, event.exerciseId)
                viewModelScope.launch {
                    container.addExerciseToRoutine(event.dayType, event.exerciseId)
                    com.sculptflow.app.platform.enqueueExerciseImagePrefetch(container.appContext)
                    _effects.emit(TrainEffect.ShowMessage("Added exercise to ${event.dayType.label}"))
                }
            }
            is TrainEvent.RemoveCustomExercise -> onEvent(TrainEvent.RemoveFromRoutine(event.exerciseId))
            is TrainEvent.RemoveFromRoutine -> {
                val state = uiState.value
                val currentDay = state.selectedDayType
                // A swap stands in for one exercise of the routine: that one is what she removes.
                val routineExercise = state.swappedOriginalByDisplayedId[event.exerciseId]
                    ?: state.planExercises.firstOrNull { it.id == event.exerciseId }
                val routineId = routineExercise?.id ?: event.exerciseId
                val name = routineExercise?.name ?: "Exercise"
                // Logged on this date: it stays on this date's list and leaves the plan from now on.
                val loggedHere = state.logEntriesByExerciseId.containsKey(event.exerciseId) ||
                    state.logEntriesByExerciseId.containsKey(routineId)
                activeGuideFlow.value = null
                viewModelScope.launch {
                    val undo = if (routineId in state.customAddedExerciseIds) {
                        container.removeExerciseFromRoutine(currentDay, routineId)
                        TrainEvent.AddCustomExercise(currentDay, routineId)
                    } else {
                        container.preferencesStore.removeRoutineExercise(currentDay, routineId)
                        TrainEvent.RestoreToRoutine(currentDay, routineId)
                    }
                    _effects.emit(
                        TrainEffect.ShowMessage(
                            message = if (loggedHere) {
                                "Removed $name from ${currentDay.label}. Today's sets stay."
                            } else {
                                "Removed $name from ${currentDay.label}"
                            },
                            undoEvent = undo
                        )
                    )
                }
            }
            is TrainEvent.DismissCycleNote -> container.preferencesStore.dismissCycleNote(LocalDate.now().toString())
            is TrainEvent.RestoreToRoutine -> {
                container.preferencesStore.restoreRoutineExercise(event.dayType, event.exerciseId)
            }
            is TrainEvent.RestoreRemovedForDay -> {
                val currentDay = uiState.value.selectedDayType
                container.preferencesStore.restoreRoutineDay(currentDay)
                viewModelScope.launch {
                    _effects.emit(TrainEffect.ShowMessage("Brought the removed exercises back to ${currentDay.label}"))
                }
            }
            is TrainEvent.SetExerciseEffort -> {
                val dateIso = selectedDateFlow.value
                val current = uiState.value
                val entry = current.logEntriesByExerciseId[event.exercise.id]
                val hint = current.previousHintsByGroup[event.exercise.prGroupId]
                val sets = LiveWorkoutPlanner.plannedSets(entry?.setsDetail.orEmpty(), event.exercise.defaultSets)
                val feedback = if (event.effort == EffortRating.HARD && event.exercise.muscleGroup != MuscleGroup.CARDIO) {
                    DifficultyFeedback.evaluateHardAdjustment(
                        previousWeightKg = hint?.weightKg,
                        previousRepsLabel = hint?.repsLabel,
                        defaultReps = event.exercise.defaultReps,
                        flexEnabled = current.cycleFlexEnabled,
                        currentEffort = entry?.effort,
                        sets = sets,
                        formatWeight = { kg -> "${current.weightUnit.formatValue(kg)} ${current.weightUnit.suffix}" }
                    )
                } else {
                    null
                }
                viewModelScope.launch {
                    container.setExerciseEffort(dateIso, event.exercise, event.effort)
                    if (feedback != null) {
                        _effects.emit(
                            TrainEffect.DifficultyAdjusted(
                                exerciseId = event.exercise.id,
                                message = feedback.message,
                                token = ++difficultyFeedbackToken
                            )
                        )
                    } else if (event.effort != EffortRating.HARD) {
                        _effects.emit(TrainEffect.DismissDifficultyFeedback(event.exercise.id))
                    }
                }
            }
            is TrainEvent.SetPlatesShown -> container.preferencesStore.setPlatesShown(event.exerciseId, event.shown)
            is TrainEvent.SaveExerciseNote -> saveExerciseNote(event.exercise, event.notes.trim())
            is TrainEvent.LiveFocusChanged -> {
                val prev = lastLiveFocusExerciseId
                lastLiveFocusExerciseId = event.exerciseId
                container.liveWorkout.setFocus(event.exerciseId)
                if (prev != null && prev != event.exerciseId) {
                    _effects.tryEmit(TrainEffect.DismissDifficultyFeedback(null))
                }
            }
            is TrainEvent.FinishLiveWorkout -> container.liveWorkout.finish(showSummary = false)
            is TrainEvent.SyncLivePlan -> syncLivePlan()
        }
    }

    /**
     * Marks which past ratings fell on a likely harder cycle day, so a Hard there doesn't count
     * towards offering a lighter start. With cycle-aware training off nothing is marked.
     */
    private fun withCycleDays(
        hints: Map<String, PreviousPerformanceHint>,
        cycle: CycleInsights
    ): Map<String, PreviousPerformanceHint> {
        if (!cycle.enabled || cycle.periodStarts.isEmpty()) return hints
        return hints.mapValues { (_, hint) ->
            if (hint.recentEfforts.none { it.effort == EffortRating.HARD }) return@mapValues hint
            hint.copy(
                recentEfforts = hint.recentEfforts.map { past ->
                    if (past.effort != EffortRating.HARD) past else past.copy(
                        onHarderCycleDay = CyclePhaseEstimator.wasLikelyHarderDay(past.dateIso, cycle.periodStarts, cycle.pattern)
                    )
                }
            )
        }
    }

    /**
     * Saves the guide's note on its own. Her sets stay exactly as they are; an entry saved as a
     * whole (from before per-set logging) keeps its numbers too.
     */
    private fun saveExerciseNote(exercise: Exercise, notes: String) {
        val dateIso = selectedDateFlow.value
        val current = uiState.value
        val entry = current.logEntriesByExerciseId[exercise.id]
        if (notes == entry?.notes.orEmpty().trim() || (entry == null && notes.isBlank())) return
        viewModelScope.launch {
            logUnderDay(dateIso, current.selectedDayType) {
                if (entry != null) {
                    container.workoutLogRepository.setExerciseNote(dateIso, exercise, notes)
                } else {
                    container.updateExerciseSets(
                        dateIso = dateIso,
                        exercise = exercise,
                        sets = LiveWorkoutPlanner.plannedSets(emptyList(), exercise.defaultSets),
                        notes = notes
                    )
                }
            }
        }
    }

    private val logMutex = Mutex()

    /**
     * Writes a log and keeps the day's split honest. The day type is checked before the write (a new
     * day takes the tab she is on) and after it, so the new entry counts too. See resolveDayType.
     */
    private suspend fun logUnderDay(dateIso: String, dayType: WorkoutDayType, write: suspend () -> Unit) {
        // One save at a time and in order, so quick taps can never land in the wrong sequence.
        logMutex.withLock {
            container.setDayTypeForDate(dateIso, dayType)
            write()
            container.setDayTypeForDate(dateIso, dayType)
        }
    }

    /** True when every other exercise in the full daily plan is already finished. */
    private fun finishesWorkout(state: TrainUiState, exerciseId: String): Boolean {
        val fullPlan = state.planExercises.filter {
            state.selectedDayType == WorkoutDayType.STRETCH || !it.isPrePostStretch
        }
        return fullPlan.isNotEmpty() && fullPlan.all { ex ->
            ex.id == exerciseId || state.logEntriesByExerciseId[ex.id]?.isFullyLogged == true
        }
    }

    private fun nextUpAfter(state: TrainUiState, exercise: Exercise, setsAfter: List<WorkoutSetEntry>): String? =
        LiveWorkoutPlanner.nextUpLabel(
            exerciseName = exercise.name,
            sets = setsAfter,
            nextExerciseName = findNextExerciseName(state, exercise.id)
        )

    /**
     * Starts the rest timer only when "Auto-Start Rest Timer" is on and there is something left to do.
     * Otherwise a timer she started by hand keeps running and shows what is next now.
     */
    private fun startAutoRest(
        state: TrainUiState,
        exercise: Exercise,
        setsAfter: List<WorkoutSetEntry>,
        workoutFinished: Boolean
    ) {
        val nextUp = nextUpAfter(state, exercise, setsAfter)
        if (!state.autoStartRestTimer || workoutFinished || exercise.muscleGroup == MuscleGroup.CARDIO) {
            container.restTimerController.updateNext(nextUp)
            return
        }
        val seconds = exercise.defaultRestSeconds.takeIf { it > 0 } ?: state.defaultRestSeconds
        container.restTimerController.start(seconds, "Rest", nextUp)
    }

    private suspend fun buildWorkoutRecap(
        state: TrainUiState,
        dateIso: String,
        unlockedPerks: List<BoyfriendPerk>
    ): WorkoutCompletionRecap {
        val logs = container.workoutLogRepository.getAllLogsOnce()
        val stats = container.observeAttendanceStats.computeStats(logs, LocalDate.now())
        val dayLog = logs.firstOrNull { it.dateIso == dateIso }
        val allEntries = dayLog?.entries.orEmpty()
        val startedEntries = allEntries.filter { entry ->
            entry.isFullyLogged ||
                entry.setsDetail.any { it.isCompleted } ||
                (entry.isCompleted && entry.setsDetail.isEmpty())
        }
        var sessionVol = 0.0
        val seenPrGroups = mutableSetOf<String>()
        val newPrNames = mutableListOf<String>()
        val improvedNames = mutableListOf<String>()
        val catalogMap = (container.exerciseRepository.getCatalogExercises() +
            container.exerciseRepository.getAllStretches()).associateBy { it.id }
        val groupOfExercise: (String) -> String = { id -> catalogMap[id]?.prGroupId ?: id }
        val prDetector = DetectPersonalRecordUseCase()

        startedEntries.forEach { entry ->
            if (entry.muscleGroup != MuscleGroup.CARDIO) {
                val catalogExercise = catalogMap[entry.exerciseId]
                val w = entry.weightKg ?: 0.0
                sessionVol += entry.volumeKg(
                    defaultSets = catalogExercise?.defaultSets ?: 3,
                    defaultReps = catalogExercise?.defaultReps ?: 10
                )
                val groupId = groupOfExercise(entry.exerciseId)
                // Use the single authoritative PR detector across ALL completed sets
                // (all-time history; first lift is never a PR; catches e1RM PRs on lighter high-rep sets).
                val doneSets = entry.setsDetail.filter { it.isCompleted }.ifEmpty {
                    if (entry.isCompleted && w > 0.0) {
                        val reps = entry.completedReps?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
                            ?: catalogExercise?.defaultReps
                        listOf(WorkoutSetEntry(setNumber = 1, weightKg = w, reps = reps, isCompleted = true))
                    } else {
                        emptyList()
                    }
                }
                val prHit = prDetector.detectBestForSets(
                    logs = logs,
                    dateIso = dateIso,
                    prGroupId = groupId,
                    exerciseName = entry.exerciseName,
                    groupOfExercise = groupOfExercise,
                    completedSets = doneSets,
                    otherSetsToday = emptyList()
                )
                if (prHit != null) {
                    if (seenPrGroups.add(groupId)) {
                        newPrNames += if (prHit.kind == PersonalRecordKind.BEST_ESTIMATED_1RM) {
                            "${entry.exerciseName} (est. 1RM)"
                        } else {
                            entry.exerciseName
                        }
                    }
                } else {
                    val prevWeight = state.previousHintsByGroup[groupId]?.weightKg ?: 0.0
                    val bestToday = doneSets.mapNotNull { it.weightKg }.maxOrNull() ?: w
                    if (prevWeight > 0.0 && bestToday > prevWeight + 0.01) {
                        val diff = bestToday - prevWeight
                        improvedNames += "${entry.exerciseName} (+${state.weightUnit.formatValue(diff)} ${state.weightUnit.suffix})"
                    }
                }
            }
        }

        // Evaluate daily plan completion strictly against the complete resolved daily plan,
        // never against the muscle-filtered displayed exercise list.
        val completion = WorkoutPlanCompletion.evaluate(
            plannedExercises = state.planExercises,
            dayType = state.selectedDayType,
            dayLog = dayLog
        )
        val nextPerk = container.observeBoyfriendPerks().first().nextToEarn()
        return WorkoutCompletionRecap(
            dateIso = dateIso,
            dayType = state.selectedDayType,
            completedCount = completion.completedPlannedCount,
            totalVolumeKg = (sessionVol * 10.0).roundToInt() / 10.0,
            newPrCount = newPrNames.size,
            newPrNames = newPrNames,
            currentStreakDays = stats.currentStreakDays,
            nextPerkTitle = nextPerk?.title,
            nextPerkDaysRemaining = nextPerk?.remaining,
            encouragementNote = MilestoneEncouragements.noteForSession(
                dayType = state.selectedDayType,
                completedCount = completion.completedPlannedCount,
                startedCount = completion.startedCount,
                loggedSetsCount = completion.loggedSetsCount,
                isDailyPlanComplete = completion.isDailyPlanComplete,
                streakDays = stats.currentStreakDays
            ),
            unlockedPerks = unlockedPerks,
            funFact = container.nextFunFact(sessionVol),
            loggedSetsCount = completion.loggedSetsCount,
            startedExerciseCount = completion.startedCount,
            plannedExerciseCount = completion.plannedCount,
            isDailyPlanComplete = completion.isDailyPlanComplete,
            improvedNames = improvedNames.distinct()
        )
    }

    private suspend fun checkAndEmitPerkUnlock() {
        val unlocked = container.syncBoyfriendPerks()
        SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
        val firstPending = container.perkToPopUp(unlocked)
        if (firstPending != null) {
            _effects.emit(TrainEffect.OpenScratchCard(firstPending))
        }
    }

    private fun findNextExerciseName(state: TrainUiState, currentExerciseId: String?): String? {
        val list = state.planExercises.filter { !it.isPrePostStretch }
        if (list.isEmpty()) return null
        val idx = if (currentExerciseId != null) {
            list.indexOfFirst { it.id == currentExerciseId }
        } else {
            -1
        }
        val after = if (idx >= 0) list.drop(idx + 1) else list
        return (after + list.take(idx.coerceAtLeast(0)))
            .firstOrNull { ex ->
                ex.id != currentExerciseId && state.logEntriesByExerciseId[ex.id]?.isFullyLogged != true
            }
            ?.name
    }

    private fun selectDay(dayType: WorkoutDayType) {
        val normalized = if (dayType == WorkoutDayType.PEACH_A || dayType == WorkoutDayType.PEACH_B) {
            WorkoutDayType.LEGS
        } else {
            dayType
        }
        manualDayOverride.value = normalized
        muscleFilterFlow.value = null
        val dateIso = selectedDateFlow.value
        if (normalized != WorkoutDayType.STRETCH) {
            viewModelScope.launch {
                container.setDayTypeForDate(dateIso, normalized)
            }
        }
    }

    /** Celebrates a set that beats every previous session for the same movement. */
    /** Sets already celebrated, so a quick second edit can't replay the same PR. */
    private val celebratedRecordKeys = mutableSetOf<String>()

    private suspend fun detectRecordForNewSets(
        dateIso: String,
        exercise: Exercise,
        before: TrainUiState,
        sets: List<WorkoutSetEntry>
    ) {
        if (exercise.isPrePostStretch || exercise.muscleGroup == MuscleGroup.CARDIO) return
        val previous = before.logEntriesByExerciseId[exercise.id]?.setsDetail.orEmpty()
        fun keyOf(set: WorkoutSetEntry) = "$dateIso|${exercise.id}|${set.setNumber}|${set.weightKg}|${set.reps}"
        val newlyDone = sets.filter { set ->
            set.isCompleted &&
                previous.none { it.setNumber == set.setNumber && it.isCompleted } &&
                keyOf(set) !in celebratedRecordKeys
        }
        if (newlyDone.isEmpty()) return
        val logs = runCatching { container.workoutLogRepository.getAllLogsOnce() }.getOrNull() ?: return
        val repo = container.exerciseRepository
        val best = container.detectPersonalRecord.detectBestForSets(
            logs = logs,
            dateIso = dateIso,
            prGroupId = exercise.prGroupId,
            exerciseName = exercise.name,
            groupOfExercise = { id -> repo.getExerciseById(id)?.prGroupId ?: id },
            completedSets = newlyDone,
            otherSetsToday = sets.filter { candidate -> newlyDone.none { it.setNumber == candidate.setNumber } }
        ) ?: return
        newlyDone.forEach { celebratedRecordKeys += keyOf(it) }
        _effects.emit(TrainEffect.PersonalRecord(best))
    }

    /** A ticked set that reaches a goal's target gets one message, the first time only. */
    private suspend fun announceReachedGoals(unit: WeightUnit) {
        val reached = runCatching { container.syncGoalAchievements(LocalDate.now()) }.getOrNull().orEmpty()
        reached.forEach { progress ->
            _effects.emit(
                TrainEffect.ShowMessage(
                    "Goal reached: ${progress.goal.exerciseName} " +
                        "${unit.formatValue(progress.goal.targetWeightKg)} ${unit.suffix}"
                )
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TrainViewModel(container) as T
    }
}

/** True while a cycle note she closed today should stay closed. */
private fun cycleNoteQuiet(dismissedIso: String?): Boolean {
    val dismissed = dismissedIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return false
    val daysSince = java.time.temporal.ChronoUnit.DAYS.between(dismissed, LocalDate.now())
    return daysSince in 0 until CYCLE_NOTE_QUIET_DAYS
}
