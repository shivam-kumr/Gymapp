package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ObserveProgressAndAchievementsUseCaseTest {

    @Test
    fun `calculates total volume, progressive overload delta, and unlocked achievements`() = runTest {
        val exPull = Exercise(
            id = "pull_lat_pulldown",
            name = "Lat Pulldown",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 × 12",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "90s",
            defaultRestSeconds = 90,
            guidance = "",
            formCues = listOf("Cue"),
            assetFolder = "Wide-Grip_Lat_Pulldown",
            youtubeUrl = "https://www.youtube.com/watch?v=bNmvKpJSWKM",
            youtubeAuthor = "DeltaBolic",
            defaultSets = 3,
            defaultReps = 12
        )

        val exerciseRepo = mockk<ExerciseRepository> {
            every { getAllExercises() } returns listOf(exPull)
            every { getCatalogExercises() } returns listOf(exPull)
            every { getAllStretches() } returns emptyList()
        }

        val logs = listOf(
            DailyWorkoutLog(
                dateIso = "2026-12-01",
                dayType = WorkoutDayType.PULL,
                entries = listOf(
                    ExerciseLogEntry(
                        id = "1",
                        dateIso = "2026-12-01",
                        exerciseId = "pull_lat_pulldown",
                        exerciseName = "Lat Pulldown",
                        dayType = WorkoutDayType.PULL,
                        muscleGroup = MuscleGroup.BACK,
                        isCompleted = true,
                        weightKg = 25.0,
                        completedSets = 3,
                        completedReps = "12"
                    )
                )
            ),
            DailyWorkoutLog(
                dateIso = "2026-12-02",
                dayType = WorkoutDayType.PULL,
                entries = listOf(
                    ExerciseLogEntry(
                        id = "2",
                        dateIso = "2026-12-02",
                        exerciseId = "pull_lat_pulldown",
                        exerciseName = "Lat Pulldown",
                        dayType = WorkoutDayType.PULL,
                        muscleGroup = MuscleGroup.BACK,
                        isCompleted = true,
                        weightKg = 30.0,
                        completedSets = 3,
                        completedReps = "12"
                    )
                )
            )
        )

        val logRepo = mockk<WorkoutLogRepository> {
            every { observeAllLogs() } returns flowOf(logs)
        }

        val statsUseCase = ObserveAttendanceStatsUseCase(logRepo)
        val useCase = ObserveProgressAndAchievementsUseCase(exerciseRepo, logRepo, statsUseCase)
        val summary = useCase(today = LocalDate.of(2026, 12, 3)).first()

        // 3*12*25 + 3*12*30 = 900 + 1080 = 1980 kg
        assertEquals(1980.0, summary.totalVolumeKg)
        assertEquals(6, summary.totalSetsLogged)
        assertEquals(1, summary.progressions.size)
        assertEquals(5.0, summary.progressions.first().weightDeltaKg)
        assertTrue(summary.achievements.first { it.id == "vol_1000" }.isUnlocked)
        assertTrue(summary.achievements.first { it.id == "pr_breaker" }.isUnlocked)
    }

    @Test
    fun `calculates per-set volume and weekly muscle stimulus and radar summary`() = runTest {
        val exPull = Exercise(
            id = "pull_lat_pulldown",
            name = "Lat Pulldown",
            dayType = WorkoutDayType.PULL,
            muscleGroup = MuscleGroup.BACK,
            setsAndReps = "3 × 10",
            isMustPerform = true,
            methodology = SetMethodology.STRAIGHT,
            restPeriodLabel = "90s",
            defaultRestSeconds = 90,
            guidance = "",
            formCues = listOf("Cue"),
            assetFolder = "Wide-Grip_Lat_Pulldown",
            youtubeUrl = "https://www.youtube.com/watch?v=bNmvKpJSWKM",
            youtubeAuthor = "DeltaBolic",
            defaultSets = 3,
            defaultReps = 10
        )

        val exerciseRepo = mockk<ExerciseRepository> {
            every { getAllExercises() } returns listOf(exPull)
            every { getCatalogExercises() } returns listOf(exPull)
            every { getAllStretches() } returns emptyList()
        }

        val today = LocalDate.of(2026, 12, 7)
        val logs = listOf(
            DailyWorkoutLog(
                dateIso = today.toString(),
                dayType = WorkoutDayType.PULL,
                entries = listOf(
                    ExerciseLogEntry(
                        id = "e1",
                        dateIso = today.toString(),
                        exerciseId = "pull_lat_pulldown",
                        exerciseName = "Lat Pulldown",
                        dayType = WorkoutDayType.PULL,
                        muscleGroup = MuscleGroup.BACK,
                        isCompleted = true,
                        weightKg = 25.0,
                        completedSets = 2,
                        completedReps = "10",
                        setsDetail = listOf(
                            WorkoutSetEntry(setNumber = 1, weightKg = 20.0, reps = 10, isCompleted = true),
                            WorkoutSetEntry(setNumber = 2, weightKg = 25.0, reps = 8, isCompleted = true),
                            WorkoutSetEntry(setNumber = 3, weightKg = 30.0, reps = 8, isCompleted = false)
                        )
                    )
                )
            )
        )

        val logRepo = mockk<WorkoutLogRepository> {
            every { observeAllLogs() } returns flowOf(logs)
        }

        val statsUseCase = ObserveAttendanceStatsUseCase(logRepo)
        val useCase = ObserveProgressAndAchievementsUseCase(exerciseRepo, logRepo, statsUseCase)
        val summary = useCase(today = today).first()

        // Completed sets only: (20 * 10) + (25 * 8) = 400.0 kg
        assertEquals(400.0, summary.totalVolumeKg)
        assertEquals(2, summary.totalSetsLogged)

        val weekly = summary.weeklyMuscleSummary!!
        assertEquals(7, weekly.weekDays.size)
        assertTrue(weekly.weekDays.last().isToday)
        assertEquals(1, weekly.weekWorkoutsCount)
        assertEquals(400.0, weekly.weekVolumeKg)
        assertEquals(2, weekly.weekSetsCount)
        assertEquals(6, weekly.radarAxes.size)
        assertTrue((weekly.stimulusByMuscle[MuscleGroup.BACK] ?: 0f) > 0f)
    }
}
