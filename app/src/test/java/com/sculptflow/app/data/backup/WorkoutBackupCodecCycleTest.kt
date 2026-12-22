package com.sculptflow.app.data.backup

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WorkoutBackupCodecCycleTest {

    private val logs = listOf(
        DailyWorkoutLog(
            dateIso = "2026-12-20",
            dayType = WorkoutDayType.LEGS,
            entries = listOf(
                ExerciseLogEntry(
                    id = "2026-12-20__hip_thrust", dateIso = "2026-12-20", exerciseId = "hip_thrust",
                    exerciseName = "Hip Thrust", dayType = WorkoutDayType.LEGS, muscleGroup = MuscleGroup.GLUTES,
                    isCompleted = true, effort = EffortRating.HARD
                )
            )
        )
    )

    @Test
    fun `default export carries no period starts`() {
        val json = WorkoutBackupCodec.encodeFull(logs, emptyList(), emptyList())
        assertFalse(json.contains("periodStarts"))
        assertFalse(json.contains("2026-12-01"))
        assertNull(WorkoutBackupCodec.decodeFull(json).getOrThrow().cycle)
    }

    @Test
    fun `opted-in export round-trips period starts`() {
        val cycle = CycleBackup(enabled = true, periodStarts = listOf(PeriodStart("2026-12-01"), PeriodStart("2026-11-03")))
        val json = WorkoutBackupCodec.encodeFull(logs, emptyList(), emptyList(), emptyList(), cycle)
        val restored = WorkoutBackupCodec.decodeFull(json).getOrThrow().cycle
        assertNotNull(restored)
        assertTrue(restored!!.enabled)
        assertEquals(listOf("2026-12-01", "2026-11-03"), restored.periodStarts.map { it.dateIso })
    }

    @Test
    fun `effort ratings round-trip and older files read as not rated`() {
        val json = WorkoutBackupCodec.encodeFull(logs, emptyList(), emptyList())
        val entry = WorkoutBackupCodec.decodeFull(json).getOrThrow().logs.single().entries.single()
        assertEquals(EffortRating.HARD, entry.effort)

        val oldFile = """
            {"schemaVersion": 3, "exportedAtEpochMs": 1, "sessions": [
              {"dateIso": "2026-12-20", "dayType": "LEGS", "entries": [
                {"id": "a", "dateIso": "2026-12-20", "exerciseId": "hip_thrust", "exerciseName": "Hip Thrust",
                 "dayType": "LEGS", "muscleGroup": "GLUTES", "isCompleted": true}
              ]}
            ]}
        """.trimIndent()
        val bundle = WorkoutBackupCodec.decodeFull(oldFile).getOrThrow()
        assertNull(bundle.logs.single().entries.single().effort)
        assertNull(bundle.cycle)
    }
}
