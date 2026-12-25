package com.sculptflow.app.di

import android.content.Context
import com.sculptflow.domain.model.AttendanceStats
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.FunComparisons
import com.sculptflow.domain.model.FunFact
import com.sculptflow.domain.model.ProgressSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import java.time.LocalDate
import com.sculptflow.app.data.local.CyclePrivateDatabase
import com.sculptflow.app.data.local.GymDatabase
import com.sculptflow.app.data.local.PreferencesStore
import com.sculptflow.app.data.repository.BodyMetricsRepositoryImpl
import com.sculptflow.app.data.repository.CycleRepositoryImpl
import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.app.data.repository.PerksRepositoryImpl
import com.sculptflow.app.data.repository.WorkoutLogRepositoryImpl
import com.sculptflow.app.data.repository.StrengthGoalRepositoryImpl
import com.sculptflow.app.platform.health.HealthConnectManager
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.repository.StrengthGoalRepository
import com.sculptflow.domain.usecase.DeleteStrengthGoalUseCase
import com.sculptflow.domain.usecase.ObserveGoalProgressUseCase
import com.sculptflow.domain.usecase.SaveStrengthGoalUseCase
import com.sculptflow.domain.usecase.SyncGoalAchievementsUseCase
import com.sculptflow.app.platform.GymReminderScheduler
import com.sculptflow.app.platform.LiveWorkoutCoordinator
import com.sculptflow.app.presentation.onboarding.ProfileSetupSaver
import com.sculptflow.app.platform.RestTimerController
import com.sculptflow.domain.model.CycleInsights
import com.sculptflow.domain.repository.CycleRepository
import com.sculptflow.app.data.backup.buildBackup
import com.sculptflow.app.platform.backup.AutoBackup
import com.sculptflow.app.platform.health.CycleSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.sculptflow.domain.usecase.LogPlannedSetUseCase
import com.sculptflow.domain.usecase.ObserveCycleInsightsUseCase
import com.sculptflow.domain.usecase.SetExerciseEffortUseCase
import com.sculptflow.domain.repository.BodyMetricsRepository
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.PerksRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import com.sculptflow.domain.usecase.AddExerciseToRoutineUseCase
import com.sculptflow.domain.usecase.DeleteBodyMetricUseCase
import com.sculptflow.domain.usecase.DeleteWorkoutLogForDateUseCase
import com.sculptflow.domain.usecase.DetectPersonalRecordUseCase
import com.sculptflow.domain.usecase.GetExercisesByDayAndMuscleUseCase
import com.sculptflow.domain.usecase.MarkPerkScratchedUseCase
import com.sculptflow.domain.usecase.ObserveAllWorkoutLogsUseCase
import com.sculptflow.domain.usecase.ObserveAttendanceStatsUseCase
import com.sculptflow.domain.usecase.ObserveBodyMetricsUseCase
import com.sculptflow.domain.usecase.ObserveBoyfriendPerksUseCase
import com.sculptflow.domain.usecase.PerkLedger
import com.sculptflow.domain.usecase.ObserveDailySessionUseCase
import com.sculptflow.domain.usecase.ObservePersonalBestsUseCase
import com.sculptflow.domain.usecase.ObservePreviousExerciseHintsUseCase
import com.sculptflow.domain.usecase.ObserveProgressAndAchievementsUseCase
import com.sculptflow.domain.usecase.ObserveRoutineAdditionsUseCase
import com.sculptflow.domain.usecase.RemoveExerciseFromRoutineUseCase
import com.sculptflow.domain.usecase.SetCyclePhaseUseCase
import com.sculptflow.domain.usecase.SetDayStatusUseCase
import com.sculptflow.domain.usecase.SetDayTypeForDateUseCase
import com.sculptflow.domain.usecase.SuggestTodayWorkoutUseCase
import com.sculptflow.domain.usecase.SwapExerciseForDateUseCase
import com.sculptflow.domain.usecase.SyncBoyfriendPerksUseCase
import com.sculptflow.domain.usecase.ToggleExerciseCompletionUseCase
import com.sculptflow.domain.usecase.TogglePerkClaimedUseCase
import com.sculptflow.domain.usecase.ToggleStretchCompletionUseCase
import com.sculptflow.domain.usecase.UpdateExerciseMetricsUseCase
import com.sculptflow.domain.usecase.UpdateExerciseSetsUseCase
import com.sculptflow.domain.usecase.UpdatePerkCustomizationUseCase
import com.sculptflow.domain.usecase.UpsertBodyMetricUseCase

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val database: GymDatabase = GymDatabase.create(context)
    val preferencesStore = PreferencesStore(context)
    val restTimerController = RestTimerController(context)

    val exerciseRepository: ExerciseRepository = ExerciseRepositoryImpl(appContext)
    val workoutLogRepository: WorkoutLogRepository = WorkoutLogRepositoryImpl(database.workoutDao())
    val bodyMetricsRepository: BodyMetricsRepository = BodyMetricsRepositoryImpl(database.workoutDao())
    val perksRepository: PerksRepository = PerksRepositoryImpl(database.workoutDao())

    val getExercisesByDayAndMuscle = GetExercisesByDayAndMuscleUseCase(exerciseRepository)
    val suggestTodayWorkout = SuggestTodayWorkoutUseCase()
    val observeDailySession = ObserveDailySessionUseCase(workoutLogRepository)
    val observeAllWorkoutLogs = ObserveAllWorkoutLogsUseCase(workoutLogRepository)
    val observeAttendanceStats = ObserveAttendanceStatsUseCase(workoutLogRepository)
    val observePersonalBests = ObservePersonalBestsUseCase(workoutLogRepository)
    val observePreviousExerciseHints = ObservePreviousExerciseHintsUseCase(
        exerciseRepository = exerciseRepository,
        workoutLogRepository = workoutLogRepository
    )
    val observeProgressAndAchievements = ObserveProgressAndAchievementsUseCase(
        exerciseRepository = exerciseRepository,
        workoutLogRepository = workoutLogRepository,
        attendanceStatsUseCase = observeAttendanceStats
    )
    val observeBodyMetrics = ObserveBodyMetricsUseCase(bodyMetricsRepository)
    val upsertBodyMetric = UpsertBodyMetricUseCase(bodyMetricsRepository)
    val deleteBodyMetric = DeleteBodyMetricUseCase(bodyMetricsRepository)

    val markPerkScratched = MarkPerkScratchedUseCase(perksRepository)
    val togglePerkClaimed = TogglePerkClaimedUseCase(perksRepository)
    val updatePerkCustomization = UpdatePerkCustomizationUseCase(perksRepository)

    val setDayTypeForDate = SetDayTypeForDateUseCase(workoutLogRepository)
    val setDayStatus = SetDayStatusUseCase(workoutLogRepository, observeAttendanceStats)
    val setCyclePhase = SetCyclePhaseUseCase(workoutLogRepository)
    val swapExerciseForDate = SwapExerciseForDateUseCase(workoutLogRepository)
    val toggleExerciseCompletion = ToggleExerciseCompletionUseCase(workoutLogRepository)
    val updateExerciseMetrics = UpdateExerciseMetricsUseCase(workoutLogRepository)
    val updateExerciseSets = UpdateExerciseSetsUseCase(workoutLogRepository)
    val toggleStretchCompletion = ToggleStretchCompletionUseCase(workoutLogRepository)
    val deleteWorkoutLogForDate = DeleteWorkoutLogForDateUseCase(workoutLogRepository)
    val observeRoutineAdditions = ObserveRoutineAdditionsUseCase(workoutLogRepository)
    val addExerciseToRoutine = AddExerciseToRoutineUseCase(workoutLogRepository)
    val removeExerciseFromRoutine = RemoveExerciseFromRoutineUseCase(workoutLogRepository)
    val detectPersonalRecord = DetectPersonalRecordUseCase()
    val setExerciseEffort = SetExerciseEffortUseCase(workoutLogRepository)
    val logPlannedSet = LogPlannedSetUseCase(workoutLogRepository)

    // ---- Goals with a finish line ------------------------------------------------------
    val goalRepository: StrengthGoalRepository = StrengthGoalRepositoryImpl(database.goalDao())
    private val perkLedger = PerkLedger(observeAttendanceStats, exerciseRepository)
    val observeBoyfriendPerks =
        ObserveBoyfriendPerksUseCase(workoutLogRepository, goalRepository, perksRepository, perkLedger)
    val syncBoyfriendPerks =
        SyncBoyfriendPerksUseCase(workoutLogRepository, goalRepository, perksRepository, perkLedger)

    /** A comparison she hasn't seen yet; starts over once she has seen them all. */
    fun nextFunFact(volumeKg: Double, cardioMinutes: Int = 0): FunFact? {
        val seen = preferencesStore.seenFunFacts
        val fact = FunComparisons.pick(volumeKg, cardioMinutes, seen) ?: return null
        preferencesStore.seenFunFacts = if (fact.item.id in seen) listOf(fact.item.id) else seen + fact.item.id
        return fact
    }

    /** Cards she put off by closing one unscratched. They wait on the Perks tab until the app restarts. */
    val postponedPerkIds: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())

    fun perkToPopUp(ready: List<BoyfriendPerk>): BoyfriendPerk? {
        val today = java.time.LocalDate.now().toString()
        return ready.sortedByDescending { it.isSurprise }
            .firstOrNull { it.id !in postponedPerkIds && it.canPopUpOn(today) }
    }

    val observeGoalProgress = ObserveGoalProgressUseCase(goalRepository, workoutLogRepository, exerciseRepository)
    val saveStrengthGoal = SaveStrengthGoalUseCase(goalRepository, workoutLogRepository, exerciseRepository)
    val deleteStrengthGoal = DeleteStrengthGoalUseCase(goalRepository)
    val syncGoalAchievements = SyncGoalAchievementsUseCase(goalRepository, workoutLogRepository, exerciseRepository)

    // ---- Health Connect (read-only steps and sleep, off by default) ----------------------
    val healthConnect = HealthConnectManager(appContext)

    // ---- Cycle-aware training (opt-in, on-device only) ---------------------------------
    // Kept in its own database + preferences file so Android backup can leave it out entirely.
    private val cycleDatabase: CyclePrivateDatabase = CyclePrivateDatabase.create(context)
    val cycleRepository: CycleRepository = CycleRepositoryImpl(appContext, cycleDatabase.cycleDao())
    val observeCycleInsights = ObserveCycleInsightsUseCase(
        cycleRepository = cycleRepository,
        workoutLogRepository = workoutLogRepository
    )

    /** Period starts from Health Connect (for example from Flo), so she logs them in one app only. */
    val cycleSync = CycleSyncManager(appContext, cycleRepository, healthConnect.cycleSource)

    // ---- Daily backup to a file she picked (Google Drive) --------------------------------
    val autoBackup = AutoBackup(appContext) { buildBackup() }

    /** For work that should finish even when she leaves the screen that started it. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The "about you" setup after the welcome page writes through here (see ProfileSetupSaver). */
    val profileSetupSaver: ProfileSetupSaver by lazy {
        ProfileSetupSaver(
            prefs = preferencesStore,
            saveCheckIn = { entry -> upsertBodyMetric(entry) },
            cycle = cycleRepository,
            onRemindersChanged = { prefs -> GymReminderScheduler.syncSchedules(appContext, prefs) },
            onCycleChanged = { cycleSync.sync() }
        )
    }

    /** Bumped when the home screen widget asks to open Train on today. */
    val openTodayRequests = MutableStateFlow(0L)

    // ---- Live workout on the lock screen -------------------------------------------------
    val liveWorkout: LiveWorkoutCoordinator by lazy { LiveWorkoutCoordinator(this) }

    // ---- Live calendar day -------------------------------------------------------------
    // Streaks, freezes and "today" must roll over at midnight even when the app stays open
    // overnight. MainActivity calls refreshToday() on every resume and at each midnight.
    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    fun refreshToday() {
        val now = LocalDate.now()
        if (now != _today.value) {
            _today.value = now
        }
        preferencesStore.rolloverHydrationIfNewDay()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAttendanceStatsLive(): Flow<AttendanceStats> =
        today.flatMapLatest { day -> observeAttendanceStats(day) }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeBoyfriendPerksLive(): Flow<List<BoyfriendPerk>> =
        today.flatMapLatest { day -> observeBoyfriendPerks(day) }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeProgressLive(): Flow<ProgressSummary> =
        today.flatMapLatest { day -> observeProgressAndAchievements(day) }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeGoalProgressLive(): Flow<List<GoalProgress>> =
        today.flatMapLatest { day -> observeGoalProgress(day) }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCycleInsightsLive(): Flow<CycleInsights> =
        today.flatMapLatest { day -> observeCycleInsights(day) }
}
