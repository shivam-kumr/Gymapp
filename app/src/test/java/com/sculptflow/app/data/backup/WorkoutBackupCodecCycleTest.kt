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
    fun `default export excludes cyclePhaseTag and period starts`() {
        val taggedLogs = logs.map { it.copy(cyclePhaseTag = com.sculptflow.domain.model.CycleEnergyTag.LOW_ENERGY) }
        val json = WorkoutBackupCodec.encodeFull(taggedLogs, emptyList(), emptyList(), cycle = null)
        assertFalse(json.contains("periodStarts"))
        assertFalse(json.contains("LOW_ENERGY"))
        val decoded = WorkoutBackupCodec.decodeFull(json).getOrThrow()
        assertNull(decoded.cycle)
        assertNull(decoded.logs.single().cyclePhaseTag)
    }

    @Test
    fun `opted-in export round-trips period starts and cyclePhaseTag`() {
        val taggedLogs = logs.map { it.copy(cyclePhaseTag = com.sculptflow.domain.model.CycleEnergyTag.LOW_ENERGY) }
        val cycle = CycleBackup(enabled = true, periodStarts = listOf(PeriodStart("2026-12-01"), PeriodStart("2026-11-03")))
        val json = WorkoutBackupCodec.encodeFull(taggedLogs, emptyList(), emptyList(), emptyList(), cycle)
        val decoded = WorkoutBackupCodec.decodeFull(json).getOrThrow()
        val restored = decoded.cycle
        assertNotNull(restored)
        assertTrue(restored!!.enabled)
        assertEquals(listOf("2026-12-01", "2026-11-03"), restored.periodStarts.map { it.dateIso })
        assertEquals(com.sculptflow.domain.model.CycleEnergyTag.LOW_ENERGY, decoded.logs.single().cyclePhaseTag)
    }

    @Test
    fun `unknown backup categories fail preflight validation without corrupting history`() {
        val unknownFile = """
            {"schemaVersion": 6, "exportedAtEpochMs": 1, "sessions": [
              {"dateIso": "2026-12-20", "dayType": "FUTURE_SPLIT", "status": "NEW_STATUS", "cyclePhaseTag": "NEW_PHASE", "entries": [
                {"id": "a", "dateIso": "2026-12-20", "exerciseId": "hip_thrust", "exerciseName": "Hip Thrust",
                 "dayType": "FUTURE_SPLIT", "muscleGroup": "NEW_MUSCLE", "isCompleted": true}
              ]}
            ], "routineAdditions": [
              {"id": "x", "dayType": "FUTURE_SPLIT", "exerciseId": "hip_thrust"}
            ]}
        """.trimIndent()
        val result = WorkoutBackupCodec.decodeFull(unknownFile)
        assertTrue(result.isFailure)
        val err = result.exceptionOrNull()
        assertTrue(err is BackupCompatibilityException)
        val issues = (err as BackupCompatibilityException).issues
        assertTrue(issues.size >= 5)
        assertTrue(issues.any { it.contains("FUTURE_SPLIT") })
        assertTrue(issues.any { it.contains("NEW_MUSCLE") })
        assertTrue(issues.any { it.contains("NEW_STATUS") })
        assertTrue(issues.any { it.contains("NEW_PHASE") })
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
