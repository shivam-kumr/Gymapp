package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.GoalPace
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.StrengthGoalRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

private fun ExerciseRepository.groupOf(id: String): String = getExerciseById(id)?.prGroupId ?: id

class ObserveGoalProgressUseCase(
    private val goalRepository: StrengthGoalRepository,
    private val workoutLogRepository: WorkoutLogRepository,
    private val exerciseRepository: ExerciseRepository
) {
    operator fun invoke(today: LocalDate): Flow<List<GoalProgress>> =
        combine(goalRepository.observeGoals(), workoutLogRepository.observeAllLogs()) { goals, logs ->
            compute(goals, logs, today)
        }

    fun compute(goals: List<StrengthGoal>, logs: List<DailyWorkoutLog>, today: LocalDate): List<GoalProgress> =
        GoalProjector.ordered(
            goals.map { goal -> GoalProjector.progress(goal, logs, exerciseRepository::groupOf, today) }
        )
}

class SaveStrengthGoalUseCase(
    private val goalRepository: StrengthGoalRepository,
    private val workoutLogRepository: WorkoutLogRepository,
    private val exerciseRepository: ExerciseRepository
) {
    /**
     * Saves a new goal, or changes the target of an existing one. A new goal starts from her current
     * best for that lift, so the bar shows progress made after she set it.
     */
    suspend operator fun invoke(
        exercise: Exercise,
        targetWeightKg: Double,
        targetDateIso: String?,
        today: LocalDate,
        existing: StrengthGoal? = null
    ): StrengthGoal {
        require(targetWeightKg > 0.0) { "Target must be above zero" }
        val goal = if (existing != null) {
            existing.copy(
                targetWeightKg = targetWeightKg,
                targetDateIso = targetDateIso,
                // A raised target re-opens a goal she had already reached.
                achievedDateIso = existing.achievedDateIso?.takeIf { targetWeightKg <= existing.targetWeightKg }
            )
        } else {
            val logs = workoutLogRepository.getAllLogsOnce()
            StrengthGoal(
                id = UUID.randomUUID().toString(),
                prGroupId = exercise.prGroupId,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                targetWeightKg = targetWeightKg,
                targetDateIso = targetDateIso,
                createdDateIso = today.toString(),
                startWeightKg = GoalProjector.currentBest(logs, exercise.prGroupId, exerciseRepository::groupOf, today),
                createdAtEpochMs = System.currentTimeMillis()
            )
        }
        goalRepository.upsertGoal(goal)
        return goal
    }
}

class DeleteStrengthGoalUseCase(private val goalRepository: StrengthGoalRepository) {
    suspend operator fun invoke(goalId: String) = goalRepository.deleteGoal(goalId)
}

/**
 * Marks goals reached by the sets logged so far and returns the ones reached just now, so the app
 * can celebrate each goal once.
 */
class SyncGoalAchievementsUseCase(
    private val goalRepository: StrengthGoalRepository,
    private val workoutLogRepository: WorkoutLogRepository,
    private val exerciseRepository: ExerciseRepository
) {
    suspend operator fun invoke(today: LocalDate): List<GoalProgress> {
        val goals = goalRepository.getGoalsOnce().filter { it.achievedDateIso == null }
        if (goals.isEmpty()) return emptyList()
        val logs = workoutLogRepository.getAllLogsOnce()
        val reached = goals
            .map { GoalProjector.progress(it, logs, exerciseRepository::groupOf, today) }
            .filter { it.pace == GoalPace.ACHIEVED && it.achievedDateIso != null }
        reached.forEach { goalRepository.markAchieved(it.goal.id, it.achievedDateIso!!) }
        return reached
    }
}
