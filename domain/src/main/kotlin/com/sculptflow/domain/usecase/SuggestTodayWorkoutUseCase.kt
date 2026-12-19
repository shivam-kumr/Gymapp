package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.WorkoutDayType
import java.time.LocalDate

/**
 * Recommends the next gym lift split (`Pull -> Push -> Legs & Peach -> Pull`)
 * by skipping Rest Days, Streak Freezes, Cardio, and Stretch sessions to find
 * the most recent actual lift day completed on or before [today].
 */
class SuggestTodayWorkoutUseCase {
    operator fun invoke(
        logs: List<DailyWorkoutLog>,
        today: LocalDate = LocalDate.now()
    ): WorkoutDayType {
        val todayIso = today.toString()
        val lastLiftDay = logs
            .filter { it.dateIso <= todayIso && it.hasWorkoutActivity && it.dayType.isGymLiftDay }
            .maxByOrNull { it.dateIso }
            ?.dayType

        return when (lastLiftDay) {
            WorkoutDayType.PULL -> WorkoutDayType.PUSH
            WorkoutDayType.PUSH -> WorkoutDayType.LEGS
            WorkoutDayType.LEGS,
            WorkoutDayType.PEACH_A,
            WorkoutDayType.PEACH_B,
            null -> WorkoutDayType.PULL
            else -> WorkoutDayType.PULL
        }
    }
}
