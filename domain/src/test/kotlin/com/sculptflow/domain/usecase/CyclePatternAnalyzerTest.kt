package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.CycleDayBucket
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class CyclePatternAnalyzerTest {

    private val firstStart = LocalDate.parse("2026-08-01")

    private fun session(date: LocalDate, weightKg: Double, effort: EffortRating? = null) = DailyWorkoutLog(
        dateIso = date.toString(),
        dayType = WorkoutDayType.LEGS,
        entries = listOf(
            ExerciseLogEntry(
                id = "${date}__hip_thrust",
                dateIso = date.toString(),
                exerciseId = "hip_thrust",
                exerciseName = "Hip Thrust",
                dayType = WorkoutDayType.LEGS,
                muscleGroup = MuscleGroup.GLUTES,
                isCompleted = true,
                setsDetail = listOf(WorkoutSetEntry(1, weightKg, 10, isCompleted = true)),
                effort = effort
            )
        )
    )

    /** Three 28-day cycles, training on cycle days 2, 3, 9, 10, 15 and 20 each time. */
    private fun threeCycles(dipOnEarlyDays: Boolean): Pair<List<PeriodStart>, List<DailyWorkoutLog>> {
        val starts = (0..3).map { PeriodStart(firstStart.plusDays(28L * it).toString()) }
        val logs = (0..2).flatMap { cycle ->
            val start = firstStart.plusDays(28L * cycle)
            listOf(2, 3, 9, 10, 15, 20).map { day ->
                val weight = if (dipOnEarlyDays && day <= 3) 54.0 else 60.0
                session(start.plusDays(day - 1L), weight, if (day <= 3 && dipOnEarlyDays) EffortRating.HARD else EffortRating.RIGHT)
            }
        }
        return starts to logs
    }

    @Test
    fun `too little data says so honestly`() {
        val starts = listOf(PeriodStart("2026-12-01"))
        val logs = listOf(session(LocalDate.parse("2026-12-03"), 60.0))
        val pattern = CyclePatternAnalyzer.analyze(logs, starts, LocalDate.parse("2026-12-22"))
        assertFalse(pattern.isReady)
        assertEquals("Not enough data yet", pattern.headline)
        assertTrue(pattern.detail.contains("2 more full cycles"))
        assertTrue(pattern.harderBuckets.isEmpty())
    }

    @Test
    fun `finds her own dip on early cycle days`() {
        val (starts, logs) = threeCycles(dipOnEarlyDays = true)
        val pattern = CyclePatternAnalyzer.analyze(logs, starts, firstStart.plusDays(90))
        assertTrue(pattern.isReady)
        assertEquals(3, pattern.completedCycles)
        assertTrue(pattern.headline.contains("days 1–3"), pattern.headline)
        assertTrue(CycleDayBucket.DAYS_1_3 in pattern.harderBuckets)
        assertFalse(CycleDayBucket.DAYS_8_13 in pattern.harderBuckets)
        val early = pattern.buckets.first { it.bucket == CycleDayBucket.DAYS_1_3 }
        assertEquals(6, early.sessions)
        assertTrue(early.relativePercent!! < -3.0)
        assertEquals(1.0, early.hardShare)
    }

    @Test
    fun `steady training reads as steady`() {
        val (starts, logs) = threeCycles(dipOnEarlyDays = false)
        val pattern = CyclePatternAnalyzer.analyze(logs, starts, firstStart.plusDays(90))
        assertTrue(pattern.isReady)
        assertTrue(pattern.headline.contains("steady"), pattern.headline)
        assertTrue(pattern.harderBuckets.isEmpty())
    }

    @Test
    fun `cardio and unticked exercises never count as strength`() {
        val cardio = ExerciseLogEntry(
            id = "c", dateIso = "2026-12-01", exerciseId = "bike", exerciseName = "Bike",
            dayType = WorkoutDayType.REST_CARDIO, muscleGroup = MuscleGroup.CARDIO,
            isCompleted = true, weightKg = 10.0, completedReps = "20"
        )
        val unticked = cardio.copy(muscleGroup = MuscleGroup.GLUTES, isCompleted = false)
        assertEquals(null, CyclePatternAnalyzer.estimatedStrengthKg(cardio))
        assertEquals(null, CyclePatternAnalyzer.estimatedStrengthKg(unticked))
    }
}
