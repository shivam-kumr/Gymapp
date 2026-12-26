package com.sculptflow.app.data.backup

import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WorkoutBackupCodecV2Test {

    @Test
    fun `round-trips full v2 bundle with status swaps body metrics and boyfriend perks`() {
        val logs = listOf(
            DailyWorkoutLog(
                dateIso = "2026-12-03",
                dayType = WorkoutDayType.PULL,
                entries = emptyList(),
                status = SessionStatus.STREAK_FREEZE,
                swappedExerciseIds = mapOf("pull_lat_pulldown" to "swap_assisted_pullups"),
                cyclePhaseTag = CycleEnergyTag.FOLLICULAR,
                notes = "Streak Freeze used"
            ),
            DailyWorkoutLog(
                dateIso = "2026-12-04",
                dayType = WorkoutDayType.PUSH,
                entries = emptyList(),
                status = SessionStatus.REST_DAY,
                notes = "Recovery"
            )
        )
        val metrics = listOf(
            BodyMetricEntry(
                id = "bm1",
                dateIso = "2026-12-04",
                weightKg = 57.5,
                waistCm = 67.0,
                hipGlutesCm = 96.5,
                neckCm = 32.0
            )
        )
        val perks = listOf(
            PerkRecord(
                perkId = "perk_streak_15",
                customTitle = "Lindt Dark Chocolate",
                unlockedDateIso = "2026-12-15",
                isScratched = true,
                isClaimed = true,
                claimedDateIso = "2026-12-18"
            )
        )

        val additions = listOf(
            RoutineExerciseAddition(
                id = "PULL__fittr_1234",
                dayType = WorkoutDayType.PULL,
                exerciseId = "fittr_1234",
                orderIndex = 1,
                addedAtEpochMs = 1_765_000_000_000L
            )
        )

        val encoded = WorkoutBackupCodec.encodeFull(
            logs = logs,
            bodyMetrics = metrics,
            perkRecords = perks,
            routineAdditions = additions,
            cycle = CycleBackup(enabled = true, periodStarts = emptyList())
        )
        val decoded = WorkoutBackupCodec.decodeFull(encoded)

        assertTrue(decoded.isSuccess)
        val bundle = decoded.getOrThrow()
        assertEquals(logs, bundle.logs)
        assertEquals(metrics, bundle.bodyMetrics)
        assertEquals(perks, bundle.perkRecords)
        assertTrue(bundle.includesRoutineAdditions)
        assertEquals(additions, bundle.routineAdditions)
    }

    @Test
    fun `decodes legacy v1 backup JSON seamlessly without new v2 fields`() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1700000000000,
              "sessions": [
                {
                  "dateIso": "2026-12-01",
                  "dayType": "PULL",
                  "completedStretchIds": [],
                  "notes": "",
                  "entries": []
                }
              ]
            }
        """.trimIndent()

        val decoded = WorkoutBackupCodec.decodeFull(v1Json)
        assertTrue(decoded.isSuccess)
        val bundle = decoded.getOrThrow()
        assertEquals(1, bundle.logs.size)
        assertEquals(SessionStatus.WORKOUT, bundle.logs.first().status)
        assertTrue(bundle.bodyMetrics.isEmpty())
        assertTrue(bundle.perkRecords.isEmpty())
        assertFalse(bundle.includesBodyAndPerks)
        assertFalse(bundle.includesRoutineAdditions)
        assertTrue(bundle.routineAdditions.isEmpty())
    }
}
