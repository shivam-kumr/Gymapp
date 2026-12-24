package com.sculptflow.app.presentation.more

import com.sculptflow.domain.model.HealthConnectStatus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sculptflow.app.data.backup.CycleBackup
import com.sculptflow.app.data.backup.WorkoutBackupCodec
import com.sculptflow.app.data.backup.restore
import com.sculptflow.app.data.backup.toBackup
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
    val healthStatus: HealthConnectStatus = HealthConnectStatus.OFF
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
}

sealed interface MoreEffect {
    data class StatusMessage(val message: String) : MoreEffect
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
        combine(container.observeCycleInsightsLive(), container.healthConnect.status) { c, h -> c to h }
    ) { prefs, bodyEntries, perks, stats, cycleAndHealth ->
        val (cycle, healthStatus) = cycleAndHealth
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
            cycle = cycle,
            healthStatus = healthStatus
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
            }
            is MoreEvent.SetCycleIncludeInBackup -> {
                container.cycleRepository.setIncludeInBackup(event.include)
            }
            is MoreEvent.LogPeriodStart -> {
                viewModelScope.launch {
                    container.cycleRepository.logPeriodStart(event.dateIso)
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
                    container.healthConnect.disconnect()
                    _effects.emit(MoreEffect.StatusMessage("Health Connect turned off and access removed"))
                }
            }
            is MoreEvent.RefreshHealthConnect -> {
                viewModelScope.launch { runCatching { container.healthConnect.refresh() } }
            }
            is MoreEvent.DeleteAllCycleData -> {
                viewModelScope.launch {
                    container.cycleRepository.deleteAllCycleData()
                    _effects.emit(MoreEffect.StatusMessage("Cycle data deleted and turned off"))
                }
            }
        }
    }

    suspend fun exportBackupJson(): String {
        val logs = container.workoutLogRepository.getAllLogsOnce()
        val bodyMetrics = container.bodyMetricsRepository.getAllMetricsOnce()
        val perks = container.perksRepository.getAllPerkRecordsOnce()
        val routineAdditions = container.workoutLogRepository.getRoutineAdditionsOnce()
        // Period starts only go into the file when she switched that on explicitly.
        val cycleSettings = container.cycleRepository.currentSettings()
        val cycle = if (cycleSettings.includeInBackup) {
            CycleBackup(
                enabled = cycleSettings.enabled,
                periodStarts = container.cycleRepository.getPeriodStartsOnce()
            )
        } else {
            null
        }
        val goals = runCatching { container.goalRepository.getGoalsOnce() }.getOrDefault(emptyList())
        val settings = container.preferencesStore.state.value.toBackup()
        return WorkoutBackupCodec.encodeFull(logs, bodyMetrics, perks, routineAdditions, cycle, goals, settings)
    }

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
                    // Goals only change when the file has them (backups from v0.9.0 on).
                    if (bundle.includesGoals) {
                        runCatching { container.goalRepository.replaceAllGoals(bundle.goals) }
                    }
                    // Cycle data is only touched when the file carries it; otherwise the phone's stays.
                    bundle.cycle?.let { cycle ->
                        runCatching {
                            container.cycleRepository.replaceAllPeriodStarts(cycle.periodStarts)
                            if (cycle.enabled) container.cycleRepository.setEnabled(true)
                            // It is only in the file when she wanted it in her backups, so keep it that way.
                            container.cycleRepository.setIncludeInBackup(true)
                        }
                    }
                    bundle.settings?.let { settings ->
                        runCatching {
                            container.preferencesStore.restore(settings)
                            GymReminderScheduler.syncSchedules(
                                container.appContext,
                                container.preferencesStore.state.value
                            )
                        }
                    }
                    runCatching { container.syncBoyfriendPerks() }
                    val message = when {
                        bundle.includesBodyAndPerks && bundle.includesRoutineAdditions ->
                            "Restored ${bundle.logs.size} workouts, ${bundle.bodyMetrics.size} check-ins & ${bundle.routineAdditions.size} custom exercises"
                        bundle.includesBodyAndPerks ->
                            "Restored ${bundle.logs.size} workouts & ${bundle.bodyMetrics.size} check-ins"
                        else ->
                            "Restored ${bundle.logs.size} workouts (check-ins and perks kept as they were)"
                    }
                    _effects.emit(MoreEffect.StatusMessage(message))
                },
                onFailure = {
                    _effects.emit(
                        MoreEffect.StatusMessage("Backup file couldn't be read. Use a dishé backup file (older Sculpt & Peach backups work too).")
                    )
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
