package com.sculptflow.app.di

import android.content.Context
import com.sculptflow.app.data.local.GymDatabase
import com.sculptflow.app.data.local.PreferencesStore
import com.sculptflow.app.data.repository.BodyMetricsRepositoryImpl
import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.app.data.repository.PerksRepositoryImpl
import com.sculptflow.app.data.repository.WorkoutLogRepositoryImpl
import com.sculptflow.app.platform.RestTimerController
import com.sculptflow.domain.repository.BodyMetricsRepository
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.PerksRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import com.sculptflow.domain.usecase.AddExerciseToRoutineUseCase
import com.sculptflow.domain.usecase.DeleteBodyMetricUseCase
import com.sculptflow.domain.usecase.DeleteWorkoutLogForDateUseCase
import com.sculptflow.domain.usecase.GetExercisesByDayAndMuscleUseCase
import com.sculptflow.domain.usecase.MarkPerkScratchedUseCase
import com.sculptflow.domain.usecase.ObserveAllWorkoutLogsUseCase
import com.sculptflow.domain.usecase.ObserveAttendanceStatsUseCase
import com.sculptflow.domain.usecase.ObserveBodyMetricsUseCase
import com.sculptflow.domain.usecase.ObserveBoyfriendPerksUseCase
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

    val observeBoyfriendPerks = ObserveBoyfriendPerksUseCase(observeAttendanceStats, perksRepository)
    val syncBoyfriendPerks = SyncBoyfriendPerksUseCase(
        workoutLogRepository = workoutLogRepository,
        observeAttendanceStatsUseCase = observeAttendanceStats,
        perksRepository = perksRepository
    )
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
}
