package com.sculptflow.app.data.backup

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WorkoutBackupCodecTest {

    @Test
    fun `round-trips daily workout logs through backup JSON cleanly`() {
        val original = listOf(
            DailyWorkoutLog(
                dateIso = "2026-12-03",
                dayType = WorkoutDayType.PULL,
                completedStretchIds = setOf("stretch_dead_hangs"),
                entries = listOf(
                    ExerciseLogEntry(
                        id = "2026-12-03__pull_lat_pulldown",
                        dateIso = "2026-12-03",
                        exerciseId = "pull_lat_pulldown",
                        exerciseName = "Lat Pulldown (Shoulder Width)",
                        dayType = WorkoutDayType.PULL,
                        muscleGroup = MuscleGroup.BACK,
                        isCompleted = true,
                        weightKg = 30.0,
                        completedSets = 3,
                        completedReps = "12",
                        notes = "Clean form"
                    )
                )
            )
        )

        val encoded = WorkoutBackupCodec.encode(original)
        val decoded = WorkoutBackupCodec.decode(encoded)

        assertTrue(decoded.isSuccess)
        assertEquals(original, decoded.getOrThrow())
    }
}
