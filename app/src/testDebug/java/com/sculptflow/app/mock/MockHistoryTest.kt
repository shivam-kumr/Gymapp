package com.sculptflow.app.mock

import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class MockHistoryTest {
    private val repo = ExerciseRepositoryImpl()
    private val today = LocalDate.of(2026, 12, 23)
    private val history = MockHistory.generate(repo, today)
    private val sessions = history.logs.filter { it.hasWorkoutActivity }

    @Test
    fun `covers more than nine months and leaves today free`() {
        val first = LocalDate.parse(history.logs.first().dateIso)
        assertTrue(ChronoUnit.DAYS.between(first, today) in 290..310)
        assertTrue(history.logs.all { it.dateIso < today.toString() })
        assertEquals(history.logs.size, history.logs.map { it.dateIso }.distinct().size)
        // About four a week in the weeks she trains.
        assertTrue(sessions.size in 120..165, "sessions: ${sessions.size}")
    }

    @Test
    fun `every split shows up and every exercise exists`() {
        val days = sessions.map { it.dayType }.toSet()
        listOf(WorkoutDayType.PULL, WorkoutDayType.PUSH, WorkoutDayType.LEGS, WorkoutDayType.STRETCH, WorkoutDayType.REST_CARDIO)
            .forEach { assertTrue(it in days, "$it") }
        val entries = sessions.flatMap { it.entries }
        assertTrue(entries.all { repo.getExerciseById(it.exerciseId) != null })
        assertEquals(entries.size, entries.map { it.id }.distinct().size)
        assertTrue(sessions.any { it.swappedExerciseIds.isNotEmpty() })
        assertTrue(entries.any { it.effort != null })
    }

    @Test
    fun `lifts get heavier but stay believable`() {
        val press = sessions.flatMap { it.entries }.filter { it.exerciseId == "legs_leg_press" }.mapNotNull { it.weightKg }
        assertEquals(50.0, press.first())
        assertTrue(press.max() in 65.0..100.0, "leg press best: ${press.max()}")
        assertTrue(press.zipWithNext().any { (a, b) -> b < a }, "has lighter weeks")
    }

    @Test
    fun `goals include one reached and two open`() {
        assertEquals(3, history.goals.size)
        assertEquals(1, history.goals.count { it.achievedDateIso != null })
    }

    @Test
    fun `same day gives the same history`() {
        assertEquals(history.logs, MockHistory.generate(repo, today).logs)
    }
}
