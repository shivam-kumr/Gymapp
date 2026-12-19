package com.sculptflow.app.presentation.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sculptflow.app.data.backup.WorkoutBackupCodec
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.GymReminderScheduler
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.AppThemeMode
import com.sculptflow.domain.model.AttendanceStats
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    val stats: AttendanceStats = AttendanceStats()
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
        container.observeAttendanceStatsLive()
    ) { prefs, bodyEntries, perks, stats ->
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
            stats = stats
        )
    }.stateIn(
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
        }
    }

    suspend fun exportBackupJson(): String {
        val logs = container.workoutLogRepository.getAllLogsOnce()
        val bodyMetrics = container.bodyMetricsRepository.getAllMetricsOnce()
        val perks = container.perksRepository.getAllPerkRecordsOnce()
        val routineAdditions = container.workoutLogRepository.getRoutineAdditionsOnce()
        return WorkoutBackupCodec.encodeFull(logs, bodyMetrics, perks, routineAdditions)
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
                        MoreEffect.StatusMessage("Backup file couldn't be read. Use a valid Sculpt & Peach JSON.")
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
