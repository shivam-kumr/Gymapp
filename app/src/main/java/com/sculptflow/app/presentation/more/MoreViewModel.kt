package com.sculptflow.app.presentation.more

import com.sculptflow.domain.model.HealthConnectStatus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.sculptflow.app.data.backup.buildBackup
import com.sculptflow.app.platform.backup.AutoBackupState
import com.sculptflow.app.platform.backup.BackupResult
import com.sculptflow.app.platform.health.CycleSyncState
import com.sculptflow.app.platform.health.CycleSyncStatus
import com.sculptflow.app.platform.health.HealthConnectManager
import com.sculptflow.app.data.backup.WorkoutBackupCodec
import com.sculptflow.app.data.backup.restore
import com.sculptflow.app.data.backup.restoreProfilePhoto
import com.sculptflow.app.data.local.PROFILE_AVATAR_PREFIX
import com.sculptflow.app.data.local.PROFILE_PHOTO
import com.sculptflow.app.platform.ProfilePhotoStore
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.GymReminderScheduler
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.AppThemeMode
import com.sculptflow.domain.model.AttendanceStats
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.CycleInsights
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class MoreUiState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultRestSeconds: Int = 90,
    val autoStartRestTimer: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val metricGoals: Map<BodyMetricType, Double?> = emptyMap(),
    val userHeightCm: Double? = null,
    val userAgeYears: Int? = null,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val goalFocus: BodyGoalFocus = BodyGoalFocus.MAINTAIN,
    val gymReminderEnabled: Boolean = false,
    val gymReminderHour: Int = 19,
    val gymReminderMinute: Int = 0,
    val streakSaverEnabled: Boolean = true,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val latestBodyEntry: BodyMetricEntry? = null,
    val bodyEntries: List<BodyMetricEntry> = emptyList(),
    val perks: List<BoyfriendPerk> = emptyList(),
    val stats: AttendanceStats = AttendanceStats(),
    val cycle: CycleInsights = CycleInsights(),
    val healthStatus: HealthConnectStatus = HealthConnectStatus.OFF,
    /** She also allowed her scale's weight, resting heart rate and HRV. */
    val healthBodyAccess: Boolean = false,
    val cycleSync: CycleSyncState = CycleSyncState(),
    val autoBackup: AutoBackupState = AutoBackupState(),
    val batteryPromptDismissed: Boolean = false,
    /** "avatar:<id>", "photo" or null for the plain placeholder. */
    val profilePicture: String? = null,
    val profilePhotoStamp: Long = 0L
)

private class LinkedState(
    val cycle: CycleInsights,
    val health: HealthConnectStatus,
    val cycleSync: CycleSyncState,
    val autoBackup: AutoBackupState,
    val healthBody: Boolean
)

sealed interface MoreEvent {
    data class SetThemeMode(val mode: AppThemeMode) : MoreEvent
    data class AdjustDefaultRest(val deltaSeconds: Int) : MoreEvent
    data class SetAutoStartRest(val enabled: Boolean) : MoreEvent
    data class SetKeepScreenAwake(val enabled: Boolean) : MoreEvent
    data class SetUserHeightCm(val heightCm: Double?) : MoreEvent
    data class SetUserProfile(
        val ageYears: Int?,
        val activityLevel: ActivityLevel,
        val goalFocus: BodyGoalFocus
    ) : MoreEvent
    data class SetReminderConfig(
        val gymReminderEnabled: Boolean,
        val hour: Int,
        val minute: Int,
        val streakSaverEnabled: Boolean
    ) : MoreEvent
    data class SetWeightUnit(val unit: WeightUnit) : MoreEvent
    data class SetLengthUnit(val unit: LengthUnit) : MoreEvent
    data class SaveBodyMetricAndGoals(
        val entry: BodyMetricEntry?,
        val goals: Map<BodyMetricType, Double?>
    ) : MoreEvent
    data class DeleteBodyMetric(val id: String) : MoreEvent
    data class SetCycleAwareEnabled(val enabled: Boolean) : MoreEvent
    data class SetCycleIncludeInBackup(val include: Boolean) : MoreEvent
    data class LogPeriodStart(val dateIso: String) : MoreEvent
    data class DeletePeriodStart(val dateIso: String) : MoreEvent
    data object DeleteAllCycleData : MoreEvent
    /** Health Connect's permission screen came back with these grants. */
    data class HealthPermissionResult(val granted: Set<String>) : MoreEvent
    data object DisconnectHealthConnect : MoreEvent
    data object RefreshHealthConnect : MoreEvent
    /** Health Connect's permission screen for period dates came back with these grants. */
    data class CyclePermissionResult(val granted: Set<String>) : MoreEvent
    data object StopCycleSync : MoreEvent
    data class TurnOnAutoBackup(val uri: Uri) : MoreEvent
    data object BackUpNow : MoreEvent
    data object TurnOffAutoBackup : MoreEvent
    data object DismissBatteryPrompt : MoreEvent
    data class ChooseProfileAvatar(val avatarId: String) : MoreEvent
    /** The photo picker came back with this picture. */
    data class UseProfilePhoto(val uri: Uri) : MoreEvent
    data object RemoveProfilePicture : MoreEvent
}

sealed interface MoreEffect {
    data class StatusMessage(val message: String) : MoreEffect
    data class RestoreReport(val title: String, val lines: List<String>) : MoreEffect
}

class MoreViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _effects = MutableSharedFlow<MoreEffect>(extraBufferCapacity = 6)
    val effects: SharedFlow<MoreEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<MoreUiState> = combine(
        container.preferencesStore.state,
        container.observeBodyMetrics.observeRawEntries(),
        container.observeBoyfriendPerksLive(),
        container.observeAttendanceStatsLive(),
        combine(
            container.observeCycleInsightsLive(),
            container.healthConnect.status,
            container.cycleSync.state,
            container.autoBackup.state,
            container.healthConnect.bodyAccess
        ) { cycle, health, sync, backup, body -> LinkedState(cycle, health, sync, backup, body) }
    ) { prefs, bodyEntries, perks, stats, linked ->
        MoreUiState(
            themeMode = prefs.themeMode,
            defaultRestSeconds = prefs.defaultRestSeconds,
            autoStartRestTimer = prefs.autoStartRestTimer,
            keepScreenAwake = prefs.keepScreenAwake,
            metricGoals = prefs.metricGoals,
            userHeightCm = prefs.userHeightCm,
            userAgeYears = prefs.userAgeYears,
            activityLevel = prefs.activityLevel,
            goalFocus = prefs.goalFocus,
            gymReminderEnabled = prefs.gymReminderEnabled,
            gymReminderHour = prefs.gymReminderHour,
            gymReminderMinute = prefs.gymReminderMinute,
            streakSaverEnabled = prefs.streakSaverEnabled,
            weightUnit = prefs.weightUnit,
            lengthUnit = prefs.lengthUnit,
            latestBodyEntry = bodyEntries.firstOrNull(),
            bodyEntries = bodyEntries,
            perks = perks,
            stats = stats,
            cycle = linked.cycle,
            healthStatus = linked.health,
            healthBodyAccess = linked.healthBody,
            cycleSync = linked.cycleSync,
            autoBackup = linked.autoBackup,
            batteryPromptDismissed = prefs.batteryPromptDismissed,
            profilePicture = prefs.profilePicture,
            profilePhotoStamp = prefs.profilePhotoStamp
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MoreUiState()
    )

    fun onEvent(event: MoreEvent) {
        when (event) {
            is MoreEvent.SetThemeMode -> container.preferencesStore.setThemeMode(event.mode)
            is MoreEvent.AdjustDefaultRest -> {
                val next = (uiState.value.defaultRestSeconds + event.deltaSeconds).coerceIn(30, 240)
                container.preferencesStore.setDefaultRestSeconds(next)
            }
            is MoreEvent.SetAutoStartRest -> {
                container.preferencesStore.setAutoStartRestTimer(event.enabled)
            }
            is MoreEvent.SetKeepScreenAwake -> {
                container.preferencesStore.setKeepScreenAwake(event.enabled)
            }
            is MoreEvent.SetUserHeightCm -> {
                container.preferencesStore.setUserHeightCm(event.heightCm)
                viewModelScope.launch {
                    _effects.emit(MoreEffect.StatusMessage("Saved height & profile for insights"))
                }
            }
            is MoreEvent.SetUserProfile -> {
                container.preferencesStore.setUserProfile(
                    ageYears = event.ageYears,
                    activityLevel = event.activityLevel,
                    goalFocus = event.goalFocus
                )
                viewModelScope.launch {
                    _effects.emit(MoreEffect.StatusMessage("Updated BMR & target profile"))
                }
            }
            is MoreEvent.SetReminderConfig -> {
                container.preferencesStore.setReminderConfig(
                    gymReminderEnabled = event.gymReminderEnabled,
                    hour = event.hour,
                    minute = event.minute,
                    streakSaverEnabled = event.streakSaverEnabled
                )
                GymReminderScheduler.syncSchedules(
                    container.appContext,
                    container.preferencesStore.state.value
                )
            }
            is MoreEvent.SetWeightUnit -> {
                container.preferencesStore.setWeightUnit(event.unit)
            }
            is MoreEvent.SetLengthUnit -> {
                container.preferencesStore.setLengthUnit(event.unit)
            }
            is MoreEvent.SaveBodyMetricAndGoals -> {
                viewModelScope.launch {
                    event.entry?.let { container.upsertBodyMetric(it) }
                    event.goals.forEach { (type, value) ->
                        container.preferencesStore.setBodyMetricGoal(type, value)
                    }
                    _effects.emit(MoreEffect.StatusMessage("Saved body check-in & goals"))
                }
            }
            is MoreEvent.DeleteBodyMetric -> {
                viewModelScope.launch {
                    container.deleteBodyMetric(event.id)
                    _effects.emit(MoreEffect.StatusMessage("Removed check-in entry"))
                }
            }
            is MoreEvent.SetCycleAwareEnabled -> {
                container.cycleRepository.setEnabled(event.enabled)
                viewModelScope.launch { runCatching { container.cycleSync.sync() } }
            }
            is MoreEvent.SetCycleIncludeInBackup -> {
                container.cycleRepository.setIncludeInBackup(event.include)
            }
            is MoreEvent.LogPeriodStart -> {
                viewModelScope.launch {
                    container.cycleRepository.logPeriodStart(event.dateIso)
                    // Her own date replaces a synced one for the same period.
                    runCatching { container.cycleSync.sync() }
                    _effects.emit(MoreEffect.StatusMessage("Period start saved on this phone"))
                }
            }
            is MoreEvent.DeletePeriodStart -> {
                viewModelScope.launch { container.cycleRepository.deletePeriodStart(event.dateIso) }
            }
            is MoreEvent.HealthPermissionResult -> {
                viewModelScope.launch {
                    container.healthConnect.onPermissionResult(event.granted)
                    val connected = container.healthConnect.status.value == HealthConnectStatus.CONNECTED
                    _effects.emit(
                        MoreEffect.StatusMessage(
                            if (connected) "Connected. Steps and sleep now show on Progress > Body."
                            else "Health Connect wasn't connected. Steps and sleep both need to be allowed."
                        )
                    )
                }
            }
            is MoreEvent.DisconnectHealthConnect -> {
                viewModelScope.launch {
                    // Health Connect can only take back everything at once, so the period sync stops too.
                    container.cycleSync.setEnabled(false)
                    container.healthConnect.disconnect()
                    _effects.emit(MoreEffect.StatusMessage("Health Connect turned off and access removed"))
                }
            }
            is MoreEvent.RefreshHealthConnect -> {
                viewModelScope.launch { runCatching { container.healthConnect.refresh() } }
            }
            is MoreEvent.CyclePermissionResult -> {
                viewModelScope.launch {
                    if (HealthConnectManager.READ_PERIODS in event.granted) container.cycleSync.setEnabled(true)
                    runCatching { container.cycleSync.sync() }
                    val sync = container.cycleSync.state.value
                    val found = sync.foundDates ?: 0
                    _effects.emit(
                        MoreEffect.StatusMessage(
                            when {
                                sync.status != CycleSyncStatus.ON ->
                                    "Period sync wasn't turned on. Period dates need to be allowed."
                                found > 0 -> "Period sync is on. Found $found period ${if (found == 1) "start" else "starts"}."
                                else -> "Period sync is on, but no period dates were found yet."
                            }
                        )
                    )
                }
            }
            is MoreEvent.StopCycleSync -> {
                viewModelScope.launch {
                    container.cycleSync.setEnabled(false)
                    // Nothing else uses Health Connect then, so the access can go as well.
                    val keepsAccess = container.healthConnect.isEnabled
                    if (!keepsAccess) runCatching { container.healthConnect.disconnect() }
                    _effects.emit(
                        MoreEffect.StatusMessage(
                            if (keepsAccess) "Period sync is off. You can also remove the access in Health Connect."
                            else "Period sync is off and the access is removed"
                        )
                    )
                }
            }
            is MoreEvent.TurnOnAutoBackup -> runBackup { container.autoBackup.turnOn(event.uri) }
            is MoreEvent.BackUpNow -> runBackup { container.autoBackup.backUpNow() }
            is MoreEvent.TurnOffAutoBackup -> {
                viewModelScope.launch {
                    container.autoBackup.turnOff()
                    _effects.emit(MoreEffect.StatusMessage("Daily backup is off. The last backup file stays where it is."))
                }
            }
            is MoreEvent.ChooseProfileAvatar -> {
                // Only one picture is kept, so her photo goes when she picks an avatar.
                container.preferencesStore.setProfilePicture(PROFILE_AVATAR_PREFIX + event.avatarId)
                ProfilePhotoStore.delete(container.appContext)
            }
            is MoreEvent.UseProfilePhoto -> {
                viewModelScope.launch {
                    if (ProfilePhotoStore.importFrom(container.appContext, event.uri)) {
                        container.preferencesStore.setProfilePicture(PROFILE_PHOTO)
                    } else {
                        _effects.emit(MoreEffect.StatusMessage("That photo couldn't be opened. Try another one."))
                    }
                }
            }
            is MoreEvent.RemoveProfilePicture -> {
                container.preferencesStore.setProfilePicture(null)
                ProfilePhotoStore.delete(container.appContext)
            }
            is MoreEvent.DismissBatteryPrompt -> container.preferencesStore.dismissBatteryPrompt()
            is MoreEvent.DeleteAllCycleData -> {
                viewModelScope.launch {
                    container.cycleSync.setEnabled(false)
                    container.cycleRepository.deleteAllCycleData()
                    _effects.emit(MoreEffect.StatusMessage("Cycle data deleted and turned off"))
                }
            }
        }
    }

    /** Runs in the app's own scope, so leaving the More tab doesn't cut a backup short. */
    private fun runBackup(action: suspend () -> BackupResult) {
        container.appScope.launch {
            val message = when (action()) {
                BackupResult.SAVED -> "Backed up"
                BackupResult.NOTHING_TO_SAVE -> "Daily backup is on. It starts once there is a workout to save."
                BackupResult.OFF -> return@launch
                BackupResult.ACCESS_LOST -> "The app can't write to that file. Choose where to save it again."
                BackupResult.FAILED -> "Couldn't back up right now. It will try again by itself."
            }
            _effects.emit(MoreEffect.StatusMessage(message))
        }
    }

    suspend fun exportBackupJson(): String = container.buildBackup().json

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            WorkoutBackupCodec.decodeFull(rawJson).fold(
                onSuccess = { bundle ->
                    val restored = runCatching {
                        container.workoutLogRepository.restoreFullBackup(
                            logs = bundle.logs,
                            bodyMetrics = bundle.bodyMetrics,
                            perkRecords = bundle.perkRecords,
                            replaceBodyAndPerks = bundle.includesBodyAndPerks,
                            routineAdditions = bundle.routineAdditions,
                            replaceRoutineAdditions = bundle.includesRoutineAdditions
                        )
                    }
                    if (restored.isFailure) {
                        _effects.emit(
                            MoreEffect.StatusMessage("Restore failed, so nothing was changed. Your data is safe.")
                        )
                        return@fold
                    }
                    val reportLines = mutableListOf<String>()
                    var hasIssues = false
                    reportLines += "✓ ${bundle.logs.size} workouts"
                    if (bundle.includesBodyAndPerks) {
                        reportLines += "✓ ${bundle.bodyMetrics.size} body check-ins"
                    }
                    if (bundle.includesRoutineAdditions) {
                        reportLines += "✓ ${bundle.routineAdditions.size} custom exercises"
                    }
                    // Goals only change when the file has them (backups from v0.9.0 on).
                    if (bundle.includesGoals) {
                        runCatching { container.goalRepository.replaceAllGoals(bundle.goals) }
                            .onSuccess { reportLines += "✓ ${bundle.goals.size} goals" }
                            .onFailure {
                                hasIssues = true
                                reportLines += "✗ Goals could not be restored"
                            }
                    }
                    // Cycle data is only touched when the file carries it; otherwise the phone's stays.
                    bundle.cycle?.let { cycle ->
                        runCatching {
                            container.cycleRepository.replaceAllPeriodStarts(cycle.periodStarts)
                            if (cycle.enabled) container.cycleRepository.setEnabled(true)
                            // It is only in the file when she wanted it in her backups, so keep it that way.
                            container.cycleRepository.setIncludeInBackup(true)
                        }.onSuccess {
                            reportLines += "✓ Cycle history (${cycle.periodStarts.size} starts)"
                        }.onFailure {
                            hasIssues = true
                            reportLines += "✗ Cycle history could not be restored"
                        }
                    }
                    bundle.settings?.let { settings ->
                        val photoOk = runCatching {
                            container.preferencesStore.restoreProfilePhoto(container.appContext, settings)
                        }.getOrDefault(false)
                        if (!photoOk) {
                            hasIssues = true
                            reportLines += "✗ Profile photo could not be restored"
                        }
                        // Never select a missing or failed restored photo.
                        val settingsToRestore = if (!photoOk && settings.profilePicture == PROFILE_PHOTO) {
                            settings.copy(profilePicture = null)
                        } else {
                            settings
                        }
                        runCatching { container.preferencesStore.restore(settingsToRestore) }
                            .onSuccess { reportLines += "✓ Workout preferences" }
                            .onFailure {
                                hasIssues = true
                                reportLines += "✗ Preferences could not be restored"
                            }
                        val remindersOk = runCatching {
                            GymReminderScheduler.syncSchedules(
                                container.appContext,
                                container.preferencesStore.state.value
                            )
                        }.getOrDefault(false)
                        if (!remindersOk) {
                            hasIssues = true
                            reportLines += "✗ Reminder schedule could not be updated"
                        }
                    }
                    runCatching { container.syncBoyfriendPerks() }
                        .onSuccess { reportLines += "✓ Rewards" }
                        .onFailure {
                            hasIssues = true
                            reportLines += "✗ Rewards could not be refreshed"
                        }
                    if (bundle.warnings.isNotEmpty()) {
                        hasIssues = true
                        reportLines += "⚠ ${bundle.warnings.size} unrecognized backup value(s):"
                        bundle.warnings.take(5).forEach { w -> reportLines += "  • $w" }
                    }
                    if (hasIssues) {
                        _effects.emit(MoreEffect.RestoreReport("Backup partially restored", reportLines))
                    } else {
                        val message = when {
                            bundle.includesBodyAndPerks && bundle.includesRoutineAdditions ->
                                "Restored ${bundle.logs.size} workouts, ${bundle.bodyMetrics.size} check-ins & ${bundle.routineAdditions.size} custom exercises"
                            bundle.includesBodyAndPerks ->
                                "Restored ${bundle.logs.size} workouts & ${bundle.bodyMetrics.size} check-ins"
                            else ->
                                "Restored ${bundle.logs.size} workouts (check-ins and perks kept as they were)"
                        }
                        _effects.emit(MoreEffect.StatusMessage(message))
                    }
                },
                onFailure = { err ->
                    if (err is com.sculptflow.app.data.backup.BackupCompatibilityException) {
                        val lines = buildList {
                            add("Your existing data was not changed.")
                            add("This backup contains unsupported categories:")
                            err.issues.take(6).forEach { add("• $it") }
                        }
                        _effects.emit(MoreEffect.RestoreReport("Backup needs a newer app version", lines))
                    } else {
                        _effects.emit(
                            MoreEffect.StatusMessage("Backup file couldn't be read. Use a dishé backup file (older Sculpt & Peach backups work too).")
                        )
                    }
                }
            )
        }
    }

    fun notifyMessage(msg: String) {
        viewModelScope.launch {
            _effects.emit(MoreEffect.StatusMessage(msg))
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MoreViewModel(container) as T
    }
}
