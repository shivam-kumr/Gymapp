package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ObservePreviousExerciseHintsUseCaseTest {

    @Test
    fun `carries over latest weight and reps across shared prGroupId prior to selected date`() = runTest {
        val backExt = sampleExercise("pull_back_extensions", "group_hyperextensions")
        val peachHyper = sampleExercise("peach_a_hyper_ss_abductors", "group_hyperextensions")

        val exerciseRepo = mockk<ExerciseRepository> {
            every { getAllExercises() } returns listOf(backExt, peachHyper)
            every { getCatalogExercises() } returns listOf(backExt, peachHyper)
            every { getAllStretches() } returns emptyList()
        }

        val logRepo = mockk<WorkoutLogRepository> {
            every { observeAllLogs() } returns flowOf(
                listOf(
                    DailyWorkoutLog(
                        dateIso = "2026-12-01",
                        dayType = WorkoutDayType.PULL,
                        entries = listOf(
                            ExerciseLogEntry(
                                id = "1",
                                dateIso = "2026-12-01",
                                exerciseId = "pull_back_extensions",
                                exerciseName = "Back Extensions",
                                dayType = WorkoutDayType.PULL,
                                muscleGroup = MuscleGroup.BACK,
                                isCompleted = true,
                                weightKg = 15.0,
                                completedReps = "3x12"
                            )
                        )
                    ),
                    DailyWorkoutLog(
                        dateIso = "2026-12-05",
                        dayType = WorkoutDayType.PEACH_A,
                        entries = listOf(
                            ExerciseLogEntry(
                                id = "2",
                                dateIso = "2026-12-05",
                                exerciseId = "peach_a_hyper_ss_abductors",
                                exerciseName = "Hyperextensions",
                                dayType = WorkoutDayType.PEACH_A,
                                muscleGroup = MuscleGroup.GLUTES,
                                isCompleted = true,
                                weightKg = 25.0,
                                completedReps = "3x20"
                            )
                        )
                    )
                )
            )
        }

        val useCase = ObservePreviousExerciseHintsUseCase(exerciseRepo, logRepo)
        val hints = useCase(beforeDateIso = "2026-12-03").first()

        val hint = hints["group_hyperextensions"]
        assertEquals(15.0, hint?.weightKg)
        assertEquals("3x12", hint?.repsLabel)
        assertEquals("Last: 15 kg × 3x12", hint?.formatLabel())
    }

    private fun sampleExercise(id: String, prGroupId: String) = Exercise(
        id = id,
        name = id,
        dayType = WorkoutDayType.PULL,
        muscleGroup = MuscleGroup.BACK,
        setsAndReps = "3 × 12",
        isMustPerform = true,
        methodology = SetMethodology.STRAIGHT,
        restPeriodLabel = "60s",
        defaultRestSeconds = 60,
        guidance = "",
        formCues = listOf("Cue"),
        assetFolder = "Hyperextensions_Back_Extensions",
        youtubeUrl = "https://www.youtube.com/watch?v=9XN23dIEqLE",
        youtubeAuthor = "Author",
        prGroupId = prGroupId
    )
}
