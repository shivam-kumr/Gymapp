package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.PastEffort
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Computes each exercise's most recent logged weight/reps prior to [beforeDateIso],
 * grouped by canonical [Exercise.prGroupId] so shared movements across Pull, Legs,
 * and Peach A/B carry over progressive-overload hints seamlessly.
 */
class ObservePreviousExerciseHintsUseCase(
    private val exerciseRepository: ExerciseRepository,
    private val workoutLogRepository: WorkoutLogRepository
) {
    operator fun invoke(beforeDateIso: String): Flow<Map<String, PreviousPerformanceHint>> =
        workoutLogRepository.observeAllLogs().map { logs ->
            computeHints(logs, beforeDateIso)
        }

    fun computeHints(
        logs: List<DailyWorkoutLog>,
        beforeDateIso: String
    ): Map<String, PreviousPerformanceHint> {
        val catalogExercises = runCatching { exerciseRepository.getCatalogExercises() }
            .getOrElse { exerciseRepository.getAllExercises() }
        val allCatalog = (catalogExercises + exerciseRepository.getAllStretches())
            .associateBy { it.id }

        val latestByGroup = mutableMapOf<String, PreviousPerformanceHint>()

        logs
            .filter { it.dateIso < beforeDateIso }
            .sortedByDescending { it.dateIso }
            .forEach { dayLog ->
                dayLog.completedExercises.forEach { entry ->
                    val hasMetrics = entry.weightKg != null || !entry.completedReps.isNullOrBlank()
                    if (!hasMetrics) return@forEach

                    val groupId = allCatalog[entry.exerciseId]?.prGroupId ?: entry.exerciseId
                    val past = PastEffort(dateIso = dayLog.dateIso, effort = entry.effort)
                    val existing = latestByGroup[groupId]
                    if (existing == null) {
                        latestByGroup[groupId] = PreviousPerformanceHint(
                            prGroupId = groupId,
                            weightKg = entry.weightKg,
                            repsLabel = entry.completedReps,
                            dateIso = dayLog.dateIso,
                            recentEfforts = listOf(past)
                        )
                    } else if (existing.recentEfforts.size < 2 && existing.recentEfforts.none { it.dateIso == dayLog.dateIso }) {
                        latestByGroup[groupId] = existing.copy(recentEfforts = existing.recentEfforts + past)
                    }
                }
            }

        return latestByGroup
    }
}
