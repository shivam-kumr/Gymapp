package com.sculptflow.app.data.backup

import com.sculptflow.domain.model.StrengthGoal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WorkoutBackupCodecGoalsTest {

    private val goal = StrengthGoal(
        id = "g1",
        prGroupId = "hip_thrust",
        exerciseId = "peach_a_barbell_glute_bridge",
        exerciseName = "Barbell Hip Thrust",
        targetWeightKg = 60.0,
        targetDateIso = "2027-03-31",
        createdDateIso = "2026-12-22",
        startWeightKg = 52.5,
        achievedDateIso = null,
        createdAtEpochMs = 42L
    )

    @Test
    fun `goals round trip through a backup file`() {
        val json = WorkoutBackupCodec.encodeFull(emptyList(), emptyList(), emptyList(), goals = listOf(goal))
        val bundle = WorkoutBackupCodec.decodeFull(json).getOrThrow()
        assertTrue(bundle.includesGoals)
        assertEquals(listOf(goal), bundle.goals)
    }

    @Test
    fun `a goal with no finish line keeps its nulls`() {
        val open = goal.copy(targetDateIso = null, startWeightKg = null)
        val json = WorkoutBackupCodec.encodeFull(emptyList(), emptyList(), emptyList(), goals = listOf(open))
        assertEquals(listOf(open), WorkoutBackupCodec.decodeFull(json).getOrThrow().goals)
    }

    @Test
    fun `older backups without goals leave the phone's goals alone`() {
        val old = """{"schemaVersion": 4, "exportedAtEpochMs": 1, "sessions": [], "bodyMetrics": [], "perks": []}"""
        val bundle = WorkoutBackupCodec.decodeFull(old).getOrThrow()
        assertFalse(bundle.includesGoals)
        assertTrue(bundle.goals.isEmpty())
    }

    @Test
    fun `broken goal rows are dropped instead of failing the restore`() {
        val raw = """
            {"schemaVersion": 5, "exportedAtEpochMs": 1, "sessions": [],
             "goals": [
               {"id": "", "prGroupId": "x", "exerciseId": "x", "exerciseName": "X", "targetWeightKg": 50.0, "createdDateIso": "2026-12-01"},
               {"id": "ok", "prGroupId": "x", "exerciseId": "x", "exerciseName": "X", "targetWeightKg": 0.0, "createdDateIso": "2026-12-01"},
               {"id": "keep", "prGroupId": "x", "exerciseId": "x", "exerciseName": "X", "targetWeightKg": 50.0, "createdDateIso": "2026-12-01"}
             ]}
        """.trimIndent()
        assertEquals(listOf("keep"), WorkoutBackupCodec.decodeFull(raw).getOrThrow().goals.map { it.id })
    }
}
