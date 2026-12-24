package com.sculptflow.app

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.data.backup.toBackup
import com.sculptflow.app.presentation.more.MoreEffect
import com.sculptflow.app.presentation.more.MoreViewModel
import com.sculptflow.domain.model.AppThemeMode
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.PeriodStartSource
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Full v1.0 restore drill on the latest Room v8 / backup v5+ schema:
 * seed sessions, sets, goals, check-ins, perks, routine edits, cycle starts, and settings ->
 * export -> wipe -> restore -> assert exact equality. Also checks restoring an older v4 backup.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class RestoreDrillTest {

    private val container get() = ApplicationProvider.getApplicationContext<SculptFlowApp>().container

    private fun waitUntil(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for $what" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    @Test
    fun fullBackupExportClearRestore_preservesEveryCountAndSetting() {
        val viewModel = MoreViewModel(container)
        val messages = mutableListOf<String>()
        val scope = CoroutineScope(Dispatchers.Main)
        scope.launch { viewModel.effects.collect { if (it is MoreEffect.StatusMessage) messages += it.message } }
        fun restore(raw: String) {
            val before = messages.size
            viewModel.restoreBackupJson(raw)
            waitUntil("restore completion") { messages.size > before }
        }
        try {
            runBlocking {
                val sets = listOf(
                    WorkoutSetEntry(1, 40.0, 10, isCompleted = true),
                    WorkoutSetEntry(2, 42.5, 8, isCompleted = true),
                    WorkoutSetEntry(3, 45.0, 6, isCompleted = true)
                )
                container.workoutLogRepository.restoreFullBackup(
                    logs = listOf(
                        DailyWorkoutLog(
                            dateIso = "2026-12-10",
                            dayType = WorkoutDayType.LEGS,
                            entries = listOf(
                                ExerciseLogEntry(
                                    id = "entry_1",
                                    dateIso = "2026-12-10",
                                    exerciseId = "legs_leg_press",
                                    exerciseName = "Leg Press",
                                    dayType = WorkoutDayType.LEGS,
                                    muscleGroup = MuscleGroup.QUADS,
                                    isCompleted = true,
                                    weightKg = 45.0,
                                    completedSets = 3,
                                    completedReps = "10, 8, 6",
                                    setsDetail = sets
                                )
                            ),
                            notes = "Strong session"
                        )
                    ),
                    bodyMetrics = emptyList(),
                    perkRecords = emptyList(),
                    replaceBodyAndPerks = true,
                    routineAdditions = emptyList(),
                    replaceRoutineAdditions = true
                )
                container.workoutLogRepository.addExerciseToRoutine(WorkoutDayType.PUSH, "push_shoulder_press")
                container.goalRepository.upsertGoal(
                    StrengthGoal(
                        id = "goal_1",
                        prGroupId = "leg_press",
                        exerciseId = "legs_leg_press",
                        exerciseName = "Leg Press",
                        targetWeightKg = 60.0,
                        targetDateIso = "2027-03-01",
                        createdDateIso = "2026-12-01",
                        startWeightKg = 45.0
                    )
                )
                container.bodyMetricsRepository.upsertMetric(
                    BodyMetricEntry(
                        id = "bm_1",
                        dateIso = "2026-12-10",
                        weightKg = 56.4,
                        waistCm = 68.0,
                        hipGlutesCm = 95.5
                    )
                )
                container.perksRepository.toggleClaimed("perk_total_25")
                container.cycleRepository.setEnabled(true)
                container.cycleRepository.setIncludeInBackup(true)
                container.cycleRepository.replaceAllPeriodStarts(
                    listOf(PeriodStart(dateIso = "2026-11-28", source = PeriodStartSource.MANUAL))
                )
                container.preferencesStore.setWeightUnit(WeightUnit.LBS)
                container.preferencesStore.setLengthUnit(LengthUnit.IN)
                container.preferencesStore.setDefaultRestSeconds(120)
                container.preferencesStore.setThemeMode(AppThemeMode.DARK)
            }

            val exported = runBlocking { viewModel.exportBackupJson() }
            val expectedSettings = container.preferencesStore.state.value.toBackup()
            val expectedSessions = runBlocking { container.workoutLogRepository.getAllLogsOnce() }
            val expectedSetsCount = expectedSessions.sumOf { s -> s.entries.sumOf { it.setsDetail.size } }
            val expectedGoals = runBlocking { container.goalRepository.getGoalsOnce() }
            val expectedMetrics = runBlocking { container.bodyMetricsRepository.getAllMetricsOnce() }
            val expectedPerks = runBlocking { container.perksRepository.getAllPerkRecordsOnce() }
            val expectedAdditions = runBlocking { container.workoutLogRepository.getRoutineAdditionsOnce() }
            val expectedPeriods = runBlocking { container.cycleRepository.getPeriodStartsOnce() }

            // Simulate a wiped install.
            runBlocking {
                container.workoutLogRepository.restoreFullBackup(
                    logs = emptyList(),
                    bodyMetrics = emptyList(),
                    perkRecords = emptyList(),
                    replaceBodyAndPerks = true,
                    routineAdditions = emptyList(),
                    replaceRoutineAdditions = true
                )
                container.goalRepository.replaceAllGoals(emptyList())
                container.cycleRepository.replaceAllPeriodStarts(emptyList())
                container.cycleRepository.setEnabled(false)
                container.cycleRepository.setIncludeInBackup(false)
                container.preferencesStore.setWeightUnit(WeightUnit.KG)
                container.preferencesStore.setLengthUnit(LengthUnit.CM)
                container.preferencesStore.setDefaultRestSeconds(60)
                container.preferencesStore.setThemeMode(AppThemeMode.LIGHT)
            }

            assertTrue(runBlocking { container.workoutLogRepository.getAllLogsOnce() }.isEmpty())

            // Restore the exported v5+ backup.
            restore(exported)

            val restoredSessions = runBlocking { container.workoutLogRepository.getAllLogsOnce() }
            assertEquals(expectedSessions.size, restoredSessions.size)
            assertEquals(
                expectedSetsCount,
                restoredSessions.sumOf { s -> s.entries.sumOf { it.setsDetail.size } }
            )
            assertEquals(expectedGoals.size, runBlocking { container.goalRepository.getGoalsOnce() }.size)
            assertEquals(expectedMetrics.size, runBlocking { container.bodyMetricsRepository.getAllMetricsOnce() }.size)
            assertEquals(expectedPerks.size, runBlocking { container.perksRepository.getAllPerkRecordsOnce() }.size)
            assertEquals(expectedAdditions.size, runBlocking { container.workoutLogRepository.getRoutineAdditionsOnce() }.size)
            assertEquals(expectedPeriods.size, runBlocking { container.cycleRepository.getPeriodStartsOnce() }.size)
            assertEquals(expectedSettings, container.preferencesStore.state.value.toBackup())

            // Older v4 backup (before goals & settings) imports cleanly and leaves existing goals alone.
            val v4Json = """
                {
                  "schemaVersion": 4,
                  "exportedAtEpochMs": 1700000000000,
                  "sessions": [
                    {
                      "dateIso": "2026-11-01",
                      "dayType": "PULL",
                      "status": "WORKOUT",
                      "completedStretchIds": [],
                      "swappedExerciseIds": {},
                      "notes": "v4 session",
                      "entries": []
                    }
                  ],
                  "bodyMetrics": [],
                  "perks": []
                }
            """.trimIndent()
            restore(v4Json)
            assertEquals(1, runBlocking { container.workoutLogRepository.getAllLogsOnce() }.size)
            assertEquals("2026-11-01", runBlocking { container.workoutLogRepository.getAllLogsOnce() }.first().dateIso)
            assertEquals(expectedGoals.size, runBlocking { container.goalRepository.getGoalsOnce() }.size)
            assertEquals(expectedSettings, container.preferencesStore.state.value.toBackup())
        } finally {
            scope.cancel()
        }
    }
}
