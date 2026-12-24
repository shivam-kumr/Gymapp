package com.sculptflow.app.data.backup

import com.sculptflow.app.di.AppContainer

/** The one place that builds a backup file, for both "Export full backup" and the daily backup. */
suspend fun AppContainer.buildBackup(): BuiltBackup {
    val logs = workoutLogRepository.getAllLogsOnce()
    val bodyMetrics = bodyMetricsRepository.getAllMetricsOnce()
    val perks = perksRepository.getAllPerkRecordsOnce()
    val routineAdditions = workoutLogRepository.getRoutineAdditionsOnce()
    // Period starts only go into the file when she switched that on explicitly.
    val cycleSettings = cycleRepository.currentSettings()
    val cycle = if (cycleSettings.includeInBackup) {
        CycleBackup(enabled = cycleSettings.enabled, periodStarts = cycleRepository.getPeriodStartsOnce())
    } else {
        null
    }
    val goals = runCatching { goalRepository.getGoalsOnce() }.getOrDefault(emptyList())
    val settings = preferencesStore.state.value.toBackup()
    return BuiltBackup(
        json = WorkoutBackupCodec.encodeFull(logs, bodyMetrics, perks, routineAdditions, cycle, goals, settings),
        hasHistory = logs.isNotEmpty() || bodyMetrics.isNotEmpty()
    )
}

/** @property hasHistory false on a phone with nothing logged yet, which must never replace a real backup. */
class BuiltBackup(val json: String, val hasHistory: Boolean)
