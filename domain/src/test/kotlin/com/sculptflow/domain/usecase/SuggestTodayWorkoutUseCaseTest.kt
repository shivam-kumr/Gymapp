package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class SuggestTodayWorkoutUseCaseTest {

    private val useCase = SuggestTodayWorkoutUseCase()

    @Test
    fun `returns PULL when no previous logs exist`() {
        val suggested = useCase(emptyList(), LocalDate.of(2026, 12, 3))
        assertEquals(WorkoutDayType.PULL, suggested)
    }

    @Test
    fun `suggests PUSH after completed PULL day`() {
        val logs = listOf(completedLog("2026-12-02", WorkoutDayType.PULL))
        val suggested = useCase(logs, LocalDate.of(2026, 12, 3))
        assertEquals(WorkoutDayType.PUSH, suggested)
    }

    @Test
    fun `suggests LEGS (Legs & Peach) after PUSH day`() {
        val logs = listOf(completedLog("2026-12-02", WorkoutDayType.PUSH))
        val suggested = useCase(logs, LocalDate.of(2026, 12, 3))
        assertEquals(WorkoutDayType.LEGS, suggested)
    }

    @Test
    fun `suggests PULL after LEGS or legacy PEACH day`() {
        val logs = listOf(completedLog("2026-12-02", WorkoutDayType.PEACH_A))
        val suggested = useCase(logs, LocalDate.of(2026, 12, 3))
        assertEquals(WorkoutDayType.PULL, suggested)
    }

    private fun completedLog(dateIso: String, dayType: WorkoutDayType) = DailyWorkoutLog(
        dateIso = dateIso,
        dayType = dayType,
        entries = listOf(
            ExerciseLogEntry(
                id = "e1",
                dateIso = dateIso,
                exerciseId = "lat_pulldown",
                exerciseName = "Lat Pulldown",
                dayType = dayType,
                muscleGroup = MuscleGroup.BACK,
                isCompleted = true
            )
        )
    )
}
