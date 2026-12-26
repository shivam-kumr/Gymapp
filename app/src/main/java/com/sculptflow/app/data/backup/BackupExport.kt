package com.sculptflow.app.data.backup

import com.sculptflow.app.data.local.PROFILE_PHOTO
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.ProfilePhotoStore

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
    // Do not swallow goal read failures into an empty list: a failed read must fail the backup
    // instead of silently overwriting a good backup with zero goals.
    val goals = goalRepository.getGoalsOnce()
    val prefs = preferencesStore.state.value
    val settings = prefs.toBackup().let { base ->
        // Her photo goes along only while it is her profile picture.
        if (prefs.profilePicture == PROFILE_PHOTO) base.copy(profilePhotoJpegBase64 = ProfilePhotoStore.readBase64(appContext)) else base
    }
    return BuiltBackup(
        json = WorkoutBackupCodec.encodeFull(logs, bodyMetrics, perks, routineAdditions, cycle, goals, settings),
        hasHistory = logs.isNotEmpty() || bodyMetrics.isNotEmpty()
    )
}

/** @property hasHistory false on a phone with nothing logged yet, which must never replace a real backup. */
class BuiltBackup(val json: String, val hasHistory: Boolean)
