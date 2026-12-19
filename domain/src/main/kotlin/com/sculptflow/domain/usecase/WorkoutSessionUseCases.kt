package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.PersonalBest
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow

class ObserveDailySessionUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    operator fun invoke(dateIso: String): Flow<DailyWorkoutLog?> =
        workoutLogRepository.observeLogForDate(dateIso)
}

class ObserveAllWorkoutLogsUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    operator fun invoke(): Flow<List<DailyWorkoutLog>> =
        workoutLogRepository.observeAllLogs()
}

class ObservePersonalBestsUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    operator fun invoke(): Flow<List<PersonalBest>> =
        workoutLogRepository.observePersonalBests()
}

class SetDayTypeForDateUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(dateIso: String, dayType: WorkoutDayType) {
        workoutLogRepository.setDayTypeForDate(dateIso, dayType)
    }
}

class ToggleExerciseCompletionUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(dateIso: String, exercise: Exercise) {
        workoutLogRepository.toggleExerciseCompleted(dateIso, exercise)
    }
}

class UpdateExerciseMetricsUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(
        dateIso: String,
        exercise: Exercise,
        weightKg: Double?,
        completedSets: Int?,
        completedReps: String?,
        notes: String
    ) {
        workoutLogRepository.updateExerciseMetrics(
            dateIso = dateIso,
            exercise = exercise,
            weightKg = weightKg,
            completedSets = completedSets,
            completedReps = completedReps,
            notes = notes
        )
    }
}

class UpdateExerciseSetsUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(
        dateIso: String,
        exercise: Exercise,
        sets: List<com.sculptflow.domain.model.WorkoutSetEntry>,
        notes: String = ""
    ) {
        workoutLogRepository.updateExerciseSets(
            dateIso = dateIso,
            exercise = exercise,
            sets = sets,
            notes = notes
        )
    }
}

class ToggleStretchCompletionUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(dateIso: String, stretchId: String) {
        workoutLogRepository.toggleStretchCompleted(dateIso, stretchId)
    }
}

class DeleteWorkoutLogForDateUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(dateIso: String) {
        workoutLogRepository.deleteLogForDate(dateIso)
    }
}
