package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.first

sealed interface LogPlannedSetResult {
    data class Logged(
        val logged: LiveSetTarget,
        /** Rest to start now; 0 when no rest is needed (cardio, mobility, or the workout is done). */
        val restSeconds: Int,
        /** What "Done" will act on next, or null when everything is logged. */
        val nextTarget: LiveSetTarget?,
        val exerciseFinished: Boolean,
        val workoutFinished: Boolean
    ) : LogPlannedSetResult

    data object NothingToLog : LogPlannedSetResult
}

/**
 * Logs the next set exactly as planned. It writes through the same repository calls the live
 * workout screen uses when she ticks a set (day type, then the exercise's full set list, or the
 * whole exercise for cardio and mobility), so the Train list, the live screen and the notification
 * always agree.
 */
class LogPlannedSetUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(plan: LiveWorkoutPlan, preferredExerciseId: String?): LogPlannedSetResult {
        val before = workoutLogRepository.observeLogForDate(plan.dateIso).first()
        val item = LiveWorkoutPlanner.focus(plan, before, preferredExerciseId)
            ?: return LogPlannedSetResult.NothingToLog
        val target = LiveWorkoutPlanner.nextTarget(plan, item, before)
            ?: return LogPlannedSetResult.NothingToLog
        val exercise = item.exercise
        val stretchStyle = plan.dayType == WorkoutDayType.STRETCH || exercise.isPrePostStretch

        when {
            stretchStyle -> {
                if (plan.dayType != WorkoutDayType.STRETCH) {
                    workoutLogRepository.setDayTypeForDate(plan.dateIso, plan.dayType)
                }
                workoutLogRepository.toggleStretchCompleted(plan.dateIso, exercise.id)
            }
            !item.isResistance -> {
                workoutLogRepository.setDayTypeForDate(plan.dateIso, plan.dayType)
                workoutLogRepository.toggleExerciseCompleted(plan.dateIso, exercise)
            }
            else -> {
                val sets = LiveWorkoutPlanner.setsAfterCompletingNext(plan, item, before)
                    ?: return LogPlannedSetResult.NothingToLog
                workoutLogRepository.setDayTypeForDate(plan.dateIso, plan.dayType)
                workoutLogRepository.updateExerciseSets(
                    dateIso = plan.dateIso,
                    exercise = exercise,
                    sets = sets
                )
            }
        }

        // Again after the write, so the set just logged counts towards which split the day is.
        if (plan.dayType != WorkoutDayType.STRETCH) {
            workoutLogRepository.setDayTypeForDate(plan.dateIso, plan.dayType)
        }

        val after = workoutLogRepository.observeLogForDate(plan.dateIso).first()
        val exerciseFinished = LiveWorkoutPlanner.isDone(plan, item, after)
        val workoutFinished = LiveWorkoutPlanner.isWorkoutDone(plan, after)
        val nextItem = LiveWorkoutPlanner.focus(plan, after, exercise.id)
        val nextTarget = nextItem?.let { LiveWorkoutPlanner.nextTarget(plan, it, after) }
        val rest = if (item.isResistance && !stretchStyle && !workoutFinished) item.restSeconds else 0
        return LogPlannedSetResult.Logged(
            logged = target,
            restSeconds = rest.coerceAtLeast(0),
            nextTarget = nextTarget,
            exerciseFinished = exerciseFinished,
            workoutFinished = workoutFinished
        )
    }
}

class SetExerciseEffortUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(dateIso: String, exercise: Exercise, effort: EffortRating?) {
        workoutLogRepository.setExerciseEffort(dateIso, exercise, effort)
    }
}
