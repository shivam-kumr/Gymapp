package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ObserveAttendanceStatsUseCaseTest {

    @Test
    fun `computes total days, monthly days, streaks and split counts accurately`() = runTest {
        val repo = mockk<com.sculptflow.domain.repository.WorkoutLogRepository>()
        val logs = listOf(
            activeLog("2026-11-28", WorkoutDayType.PULL),
            activeLog("2026-11-29", WorkoutDayType.PUSH),
            // gap
            activeLog("2026-12-01", WorkoutDayType.PULL),
            activeLog("2026-12-02", WorkoutDayType.PUSH),
            activeLog("2026-12-03", WorkoutDayType.PEACH_A),
            // empty log should NOT count as gym day
            DailyWorkoutLog(dateIso = "2026-12-04", dayType = WorkoutDayType.LEGS, entries = emptyList())
        )
        every { repo.observeAllLogs() } returns flowOf(logs)

        val useCase = ObserveAttendanceStatsUseCase(repo)
        val stats = useCase(today = LocalDate.of(2026, 12, 3)).first()

        assertEquals(5, stats.totalGymDays)
        assertEquals(3, stats.thisMonthGymDays)
        assertEquals(3, stats.currentStreakDays)
        assertEquals(3, stats.longestStreakDays)
        assertEquals(2, stats.pullCount)
        assertEquals(2, stats.pushCount)
        assertEquals(1, stats.legsAndPeachCount)
        assertEquals("2026-12-03", stats.lastWorkoutDateIso)
        assertEquals(WorkoutDayType.PEACH_A, stats.lastWorkoutDayType)
    }

    private fun activeLog(dateIso: String, dayType: WorkoutDayType) = DailyWorkoutLog(
        dateIso = dateIso,
        dayType = dayType,
        entries = listOf(
            ExerciseLogEntry(
                id = "id_$dateIso",
                dateIso = dateIso,
                exerciseId = "ex_1",
                exerciseName = "Exercise",
                dayType = dayType,
                muscleGroup = MuscleGroup.BACK,
                isCompleted = true
            )
        )
    )
}
