package com.sculptflow.app.presentation.calendar

import com.sculptflow.app.data.local.UserPreferences
import com.sculptflow.app.presentation.components.prettyDateLabel
import com.sculptflow.domain.model.CycleInsights
import com.sculptflow.domain.model.WeightUnit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.SculptWidgetUpdater
import com.sculptflow.domain.model.AttendanceStats
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.MonthlyWrappedSummary
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.UnifiedSplitTab
import com.sculptflow.domain.model.toUnifiedTab
import com.sculptflow.domain.usecase.SetDayStatusOutcome
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class CalendarUiState(
    val displayedMonth: YearMonth = YearMonth.now(),
    val selectedDateIso: String = LocalDate.now().toString(),
    val showDaySheet: Boolean = false,
    val splitFilter: UnifiedSplitTab? = null,
    val logsByDate: Map<String, DailyWorkoutLog> = emptyMap(),
    val stats: AttendanceStats = AttendanceStats(),
    val monthlyWrapped: MonthlyWrappedSummary? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    /** Logged period starts; empty unless cycle-aware training is on. */
    val periodStartDates: Set<String> = emptySet(),
    val cycleEnabled: Boolean = false
) {
    /** The "Cycle" legend only appears for someone who uses it. */
    val showsCycleMarks: Boolean
        get() = cycleEnabled || logsByDate.values.any { it.cyclePhaseTag != null }

    val selectedDayLog: DailyWorkoutLog?
        get() = logsByDate[selectedDateIso]

    val currentWeekDates: List<LocalDate>
        get() {
            val today = LocalDate.now()
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return (0..6).map { monday.plusDays(it.toLong()) }
        }

    val thisWeekActiveCount: Int
        get() = currentWeekDates.count { date ->
            val log = logsByDate[date.toString()]
            log?.hasWorkoutActivity == true || log?.isStreakFrozen == true || log?.isRestDay == true
        }

    fun matchesSplitFilter(log: DailyWorkoutLog?): Boolean {
        val filter = splitFilter ?: return true
        return log != null && log.hasWorkoutActivity && log.dayType.toUnifiedTab() == filter
    }
}

sealed interface CalendarEvent {
    data object PreviousMonth : CalendarEvent
    data object NextMonth : CalendarEvent
    data class OpenDateSheet(val dateIso: String) : CalendarEvent
    data object CloseDateSheet : CalendarEvent
    data class SelectSplitFilter(val filter: UnifiedSplitTab?) : CalendarEvent
    data class ClearDateLog(val dateIso: String) : CalendarEvent
    data class MarkRestDay(val dateIso: String) : CalendarEvent
    data class ApplyStreakFreeze(val dateIso: String) : CalendarEvent
    data class SetCyclePhase(val dateIso: String, val tag: CycleEnergyTag?) : CalendarEvent
}

sealed interface CalendarEffect {
    data class ShowMessage(val message: String) : CalendarEffect
    data class OpenScratchCard(val perk: BoyfriendPerk) : CalendarEffect
}

class CalendarViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val displayedMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now().toString())
    private val showDaySheetFlow = MutableStateFlow(false)
    private val splitFilterFlow = MutableStateFlow<UnifiedSplitTab?>(null)

    private val _effects = MutableSharedFlow<CalendarEffect>(extraBufferCapacity = 6)
    val effects: SharedFlow<CalendarEffect> = _effects.asSharedFlow()

    init {
        // Keep "today" selected across midnight when the app stays open.
        viewModelScope.launch {
            var previousToday = container.today.value
            container.today.collect { newToday ->
                if (newToday != previousToday) {
                    if (selectedDateFlow.value == previousToday.toString()) {
                        selectedDateFlow.value = newToday.toString()
                    }
                    if (displayedMonthFlow.value == YearMonth.from(previousToday)) {
                        displayedMonthFlow.value = YearMonth.from(newToday)
                    }
                    previousToday = newToday
                }
            }
        }
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        displayedMonthFlow,
        selectedDateFlow,
        showDaySheetFlow,
        splitFilterFlow,
        container.observeAllWorkoutLogs(),
        container.observeAttendanceStatsLive(),
        container.observeBoyfriendPerksLive(),
        container.observeCycleInsightsLive(),
        container.preferencesStore.state
    ) { values ->
        val month = values[0] as YearMonth
        val selectedDate = values[1] as String
        val showSheet = values[2] as Boolean
        val splitFilter = values[3] as UnifiedSplitTab?
        @Suppress("UNCHECKED_CAST")
        val logs = values[4] as List<DailyWorkoutLog>
        val stats = values[5] as AttendanceStats
        @Suppress("UNCHECKED_CAST")
        val perks = values[6] as List<BoyfriendPerk>
        val cycle = values[7] as CycleInsights
        val prefs = values[8] as UserPreferences
        val wrapped = container.observeProgressAndAchievements.computeMonthlyWrapped(
            logs = logs,
            month = month,
            unlockedPerksCount = perks.count { it.isUnlocked }
        )

        CalendarUiState(
            displayedMonth = month,
            selectedDateIso = selectedDate,
            showDaySheet = showSheet,
            splitFilter = splitFilter,
            logsByDate = logs.associateBy { it.dateIso },
            stats = stats,
            monthlyWrapped = wrapped,
            weightUnit = prefs.weightUnit,
            periodStartDates = if (cycle.enabled) cycle.periodStarts.map { it.dateIso }.toSet() else emptySet(),
            cycleEnabled = cycle.enabled
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState()
    )

    fun onEvent(event: CalendarEvent) {
        when (event) {
            is CalendarEvent.PreviousMonth -> {
                displayedMonthFlow.value = displayedMonthFlow.value.minusMonths(1)
            }
            is CalendarEvent.NextMonth -> {
                displayedMonthFlow.value = displayedMonthFlow.value.plusMonths(1)
            }
            is CalendarEvent.OpenDateSheet -> {
                selectedDateFlow.value = event.dateIso
                showDaySheetFlow.value = true
            }
            is CalendarEvent.CloseDateSheet -> {
                showDaySheetFlow.value = false
            }
            is CalendarEvent.SelectSplitFilter -> {
                splitFilterFlow.value = if (splitFilterFlow.value == event.filter) null else event.filter
            }
            is CalendarEvent.ClearDateLog -> {
                viewModelScope.launch {
                    container.deleteWorkoutLogForDate(event.dateIso)
                    SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
                    showDaySheetFlow.value = false
                }
            }
            is CalendarEvent.MarkRestDay -> {
                viewModelScope.launch {
                    container.setDayStatus(event.dateIso, SessionStatus.REST_DAY, "Recovery / rest day")
                    SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
                    showDaySheetFlow.value = false
                    _effects.emit(CalendarEffect.ShowMessage("Marked ${prettyDateLabel(event.dateIso)} as rest day"))
                }
            }
            is CalendarEvent.ApplyStreakFreeze -> {
                viewModelScope.launch {
                    when (container.setDayStatus(event.dateIso, SessionStatus.STREAK_FREEZE, "Streak freeze used")) {
                        SetDayStatusOutcome.Updated -> {
                            showDaySheetFlow.value = false
                            val unlocked = container.syncBoyfriendPerks()
                            SculptWidgetUpdater.refreshSnapshot(container.appContext, container)
                            val perk = container.perkToPopUp(unlocked)
                            if (perk != null) {
                                _effects.emit(CalendarEffect.OpenScratchCard(perk))
                            } else {
                                _effects.emit(
                                    CalendarEffect.ShowMessage("Streak freeze applied for ${prettyDateLabel(event.dateIso)}")
                                )
                            }
                        }
                        SetDayStatusOutcome.MonthlyFreezeLimitReached -> {
                            _effects.emit(
                                CalendarEffect.ShowMessage("All 3 monthly streak freezes are used — resets next month!")
                            )
                        }
                        SetDayStatusOutcome.FreezeOnlyAllowedInCurrentMonth -> {
                            _effects.emit(
                                CalendarEffect.ShowMessage("Streak freezes apply to today or past days in this month.")
                            )
                        }
                    }
                }
            }
            is CalendarEvent.SetCyclePhase -> {
                val fallback = uiState.value.logsByDate[event.dateIso]?.dayType
                    ?: com.sculptflow.domain.model.WorkoutDayType.PULL
                viewModelScope.launch {
                    container.setCyclePhase(event.dateIso, fallback, event.tag)
                }
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CalendarViewModel(container) as T
    }
}
