package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PersonalRecordsTest {

    private val detector = DetectPersonalRecordUseCase()
    private val group: (String) -> String = { id -> if (id.startsWith("lat")) "lat" else id }

    private fun day(dateIso: String, vararg sets: WorkoutSetEntry) = DailyWorkoutLog(
        dateIso = dateIso,
        dayType = WorkoutDayType.PULL,
        status = SessionStatus.WORKOUT,
        entries = listOf(
            ExerciseLogEntry(
                id = "${dateIso}__lat",
                dateIso = dateIso,
                exerciseId = "lat_pulldown",
                exerciseName = "Lat Pulldown",
                dayType = WorkoutDayType.PULL,
                muscleGroup = MuscleGroup.BACK,
                isCompleted = true,
                setsDetail = sets.toList()
            )
        )
    )

    private fun set(no: Int, kg: Double, reps: Int) =
        WorkoutSetEntry(setNumber = no, weightKg = kg, reps = reps, isCompleted = true)

    @Test
    fun `first ever log of an exercise is not a record`() {
        val hit = detector.detect(
            logs = emptyList(),
            dateIso = "2026-12-20",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSet = set(1, 40.0, 10),
            otherSetsToday = emptyList()
        )
        assertNull(hit)
    }

    @Test
    fun `heavier weight than any previous session is a record`() {
        val logs = listOf(day("2026-12-13", set(1, 40.0, 10), set(2, 40.0, 9)))
        val hit = detector.detect(
            logs, "2026-12-20", "lat", "Lat Pulldown", group,
            completedSet = set(1, 42.5, 8),
            otherSetsToday = emptyList()
        )
        assertNotNull(hit)
        assertEquals(PersonalRecordKind.HEAVIEST_WEIGHT, hit!!.kind)
        assertEquals(40.0, hit.previousBestKg)
    }

    @Test
    fun `more reps at the same weight is an estimated 1RM record`() {
        val logs = listOf(day("2026-12-13", set(1, 40.0, 8)))
        val hit = detector.detect(
            logs, "2026-12-20", "lat", "Lat Pulldown", group,
            completedSet = set(1, 40.0, 11),
            otherSetsToday = emptyList()
        )
        assertEquals(PersonalRecordKind.BEST_ESTIMATED_1RM, hit?.kind)
    }

    @Test
    fun `a second identical set the same day does not celebrate again`() {
        val logs = listOf(day("2026-12-13", set(1, 40.0, 10)))
        val hit = detector.detect(
            logs, "2026-12-20", "lat", "Lat Pulldown", group,
            completedSet = set(2, 42.5, 10),
            otherSetsToday = listOf(set(1, 42.5, 10))
        )
        assertNull(hit)
    }

    @Test
    fun `estimated 1RM caps reps and keeps single reps exact`() {
        assertEquals(50.0, StrengthMath.estimatedOneRepMaxKg(50.0, 1))
        assertEquals(StrengthMath.estimatedOneRepMaxKg(40.0, 12), StrengthMath.estimatedOneRepMaxKg(40.0, 20))
        assertEquals(53.3, StrengthMath.estimatedOneRepMaxKg(40.0, 10))
    }
}
