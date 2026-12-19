package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.ExerciseRepository

class GetExercisesByDayAndMuscleUseCase(
    private val exerciseRepository: ExerciseRepository
) {
    operator fun invoke(
        dayType: WorkoutDayType,
        muscleFilter: MuscleGroup? = null
    ): List<Exercise> {
        val allForDay = exerciseRepository.getExercisesForDay(dayType)
        return if (muscleFilter == null) {
            allForDay
        } else {
            allForDay.filter { it.muscleGroup == muscleFilter }
        }
    }

    fun availableMusclesForDay(dayType: WorkoutDayType): List<MuscleGroup> =
        exerciseRepository.getExercisesForDay(dayType)
            .map { it.muscleGroup }
            .distinct()
}
