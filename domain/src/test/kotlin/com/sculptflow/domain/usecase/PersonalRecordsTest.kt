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

    @Test
    fun `beating last session without beating all-time 100kg is not a PR`() {
        val logs = listOf(
            day("2026-12-01", set(1, 100.0, 8)),
            day("2026-12-15", set(1, 80.0, 8))
        )
        val hit = detector.detectBestForSets(
            logs = logs,
            dateIso = "2026-12-27",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSets = listOf(set(1, 90.0, 8))
        )
        assertNull(hit)
    }

    @Test
    fun `lower weight higher rep set beats best estimated 1RM when heaviest set does not`() {
        val logs = listOf(day("2026-12-13", set(1, 80.0, 5))) // e1RM = 93.3
        val today = listOf(
            set(1, 80.0, 5),  // e1RM = 93.3 (not a PR)
            set(2, 75.0, 12), // e1RM = 105.0 (PR!)
            set(3, 70.0, 10)  // e1RM = 93.3 (not a PR)
        )
        val hit = detector.detectBestForSets(
            logs = logs,
            dateIso = "2026-12-27",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSets = today
        )
        assertNotNull(hit)
        assertEquals(PersonalRecordKind.BEST_ESTIMATED_1RM, hit!!.kind)
        assertEquals(75.0, hit.weightKg)
        assertEquals(12, hit.reps)
    }

    @Test
    fun `equal weight sets pick the highest rep count for estimated 1RM PR`() {
        val logs = listOf(day("2026-12-13", set(1, 80.0, 8)))
        val today = listOf(
            set(1, 80.0, 8),
            set(2, 80.0, 10),
            set(3, 80.0, 13)
        )
        val hit = detector.detectBestForSets(
            logs = logs,
            dateIso = "2026-12-27",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSets = today
        )
        assertNotNull(hit)
        assertEquals(PersonalRecordKind.BEST_ESTIMATED_1RM, hit!!.kind)
        assertEquals(13, hit.reps)
    }

    @Test
    fun `detectBestForSets ignores incomplete sets and first-ever lifts`() {
        val uncompleted = WorkoutSetEntry(setNumber = 2, weightKg = 120.0, reps = 10, isCompleted = false)
        val firstEver = detector.detectBestForSets(
            logs = emptyList(),
            dateIso = "2026-12-27",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSets = listOf(set(1, 40.0, 10), uncompleted)
        )
        assertNull(firstEver)

        val logs = listOf(day("2026-12-13", set(1, 40.0, 10)))
        val partialOnly = detector.detectBestForSets(
            logs = logs,
            dateIso = "2026-12-27",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSets = listOf(set(1, 40.0, 10), uncompleted)
        )
        assertNull(partialOnly)
    }

    @Test
    fun `editing a historical workout compares against other days without self-comparison`() {
        val edited = day("2026-12-13", set(1, 45.0, 10))
        val otherDay = day("2026-12-06", set(1, 40.0, 10))
        val hit = detector.detectBestForSets(
            logs = listOf(otherDay, edited),
            dateIso = "2026-12-13",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSets = listOf(set(1, 45.0, 10))
        )
        assertNotNull(hit)
        assertEquals(PersonalRecordKind.HEAVIEST_WEIGHT, hit!!.kind)
    }

    @Test
    fun `exercise aliases sharing the same PR group share history`() {
        val aliasDay = DailyWorkoutLog(
            dateIso = "2026-12-10",
            dayType = WorkoutDayType.PULL,
            status = SessionStatus.WORKOUT,
            entries = listOf(
                ExerciseLogEntry(
                    id = "2026-12-10__lat_wide",
                    dateIso = "2026-12-10",
                    exerciseId = "lat_wide",
                    exerciseName = "Wide Lat Pulldown",
                    dayType = WorkoutDayType.PULL,
                    muscleGroup = MuscleGroup.BACK,
                    isCompleted = true,
                    setsDetail = listOf(set(1, 50.0, 10))
                )
            )
        )
        val hit = detector.detectBestForSets(
            logs = listOf(aliasDay),
            dateIso = "2026-12-27",
            prGroupId = "lat",
            exerciseName = "Lat Pulldown",
            groupOfExercise = group,
            completedSets = listOf(set(1, 45.0, 10))
        )
        assertNull(hit)
    }
}
