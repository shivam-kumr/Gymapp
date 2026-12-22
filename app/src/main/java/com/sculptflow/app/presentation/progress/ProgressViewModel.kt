package com.sculptflow.app.presentation.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sculptflow.app.di.AppContainer
import com.sculptflow.domain.model.AttendanceStats
import com.sculptflow.domain.model.BodyDateComparison
import com.sculptflow.domain.model.BodyHealthMetricEvaluation
import com.sculptflow.domain.model.BodyMetabolicTargets
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricRangeStats
import com.sculptflow.domain.model.BodyMetricTrend
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BodyTimeframe
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.CycleInsights
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseStrengthSeries
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.MonthlyWrappedSummary
import com.sculptflow.domain.model.PersonalBest
import com.sculptflow.domain.model.ProgressSummary
import com.sculptflow.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.YearMonth

enum class ProgressTab(val label: String) {
    STATS("Stats"),
    BODY("Body"),
    PERKS("Perks")
}

enum class PerkWalletFilter(val label: String) {
    ALL("All"),
    READY("Earned & Unclaimed"),
    REDEEMED("Redeemed")
}

data class ProgressUiState(
    val selectedTab: ProgressTab = ProgressTab.STATS,
    val summary: ProgressSummary = ProgressSummary(),
    val personalBests: List<PersonalBest> = emptyList(),
    val stats: AttendanceStats = AttendanceStats(),
    val selectedMetricType: BodyMetricType = BodyMetricType.WEIGHT,
    val selectedTimeframe: BodyTimeframe = BodyTimeframe.ONE_MONTH,
    val customStartIso: String? = null,
    val customEndIso: String? = null,
    val selectedRangeStats: BodyMetricRangeStats = BodyMetricRangeStats(
        type = BodyMetricType.WEIGHT,
        filteredPoints = emptyList(),
        minValue = null,
        latestValue = null,
        maxValue = null,
        periodDelta = null,
        periodDeltaPercent = null,
        periodAverage = null,
        goalValue = null,
        startDateIso = null,
        endDateIso = null
    ),
    val bodyTrends: List<BodyMetricTrend> = emptyList(),
    val rawBodyEntries: List<BodyMetricEntry> = emptyList(),
    val metricGoals: Map<BodyMetricType, Double?> = emptyMap(),
    val userHeightCm: Double? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val healthEvaluations: List<BodyHealthMetricEvaluation> = emptyList(),
    val metabolicTargets: BodyMetabolicTargets? = null,
    val availableBodyDates: List<String> = emptyList(),
    val compareBaselineDateIso: String? = null,
    val compareTargetDateIso: String? = null,
    val dateComparison: BodyDateComparison? = null,
    val cycleTagsByDate: Map<String, CycleEnergyTag> = emptyMap(),
    val selectedStrengthSeries: ExerciseStrengthSeries? = null,
    val monthlyWrapped: MonthlyWrappedSummary? = null,
    val perkWalletFilter: PerkWalletFilter = PerkWalletFilter.ALL,
    val perks: List<BoyfriendPerk> = emptyList(),
    val activeScratchPerk: BoyfriendPerk? = null,
    /** Only filled while cycle-aware training is on. */
    val cycle: CycleInsights = CycleInsights()
) {
    val selectedTrend: BodyMetricTrend?
        get() = bodyTrends.firstOrNull { it.type == selectedMetricType }

    val readyToScratchCount: Int
        get() = perks.count { it.isUnlocked && !it.isScratched }

    val filteredPerks: List<BoyfriendPerk>
        get() = when (perkWalletFilter) {
            PerkWalletFilter.ALL -> perks
            PerkWalletFilter.READY -> perks.filter { it.isUnlocked && !it.isClaimed }
            PerkWalletFilter.REDEEMED -> perks.filter { it.isClaimed }
        }
}

sealed interface ProgressEvent {
    data class SelectTab(val tab: ProgressTab) : ProgressEvent
    data class SelectMetricType(val type: BodyMetricType) : ProgressEvent
    data class SelectTimeframe(val timeframe: BodyTimeframe) : ProgressEvent
    data class SetCustomDateRange(val startIso: String, val endIso: String) : ProgressEvent
    data class SetCompareDates(val baselineIso: String, val targetIso: String) : ProgressEvent
    data class InspectExerciseStrength(val exerciseId: String) : ProgressEvent
    data object DismissExerciseStrength : ProgressEvent
    data class SelectPerkWalletFilter(val filter: PerkWalletFilter) : ProgressEvent
    data class OpenScratchCard(val perk: BoyfriendPerk) : ProgressEvent
    data object DismissScratchCard : ProgressEvent
    data class MarkPerkScratched(val perkId: String) : ProgressEvent
    data class TogglePerkClaimed(val perkId: String) : ProgressEvent
}

class ProgressViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(ProgressTab.STATS)
    private val selectedMetricTypeFlow = MutableStateFlow(BodyMetricType.WEIGHT)
    private val selectedTimeframeFlow = MutableStateFlow(BodyTimeframe.ONE_MONTH)
    private val customRangeFlow = MutableStateFlow<Pair<String?, String?>>(null to null)
    private val compareDatesFlow = MutableStateFlow<Pair<String?, String?>>(null to null)
    private val inspectedStrengthExerciseFlow = MutableStateFlow<String?>(null)
    private val perkWalletFilterFlow = MutableStateFlow(PerkWalletFilter.ALL)
    private val activeScratchPerkFlow = MutableStateFlow<BoyfriendPerk?>(null)

    private val goalsFlow = container.preferencesStore.state.map { it.metricGoals }

    init {
        viewModelScope.launch {
            container.syncBoyfriendPerks()
        }
    }

    private val workoutMetricsFlow = combine(
        container.observeProgressLive(),
        container.observePersonalBests(),
        container.observeAttendanceStatsLive(),
        container.observeAllWorkoutLogs(),
        container.observeCycleInsightsLive()
    ) { summary, pbs, stats, logs, cycle ->
        WorkoutPack(summary, pbs, stats, logs, cycle)
    }

    private val bodyAndPerksFlow = combine(
        container.observeBodyMetrics(goalsFlow),
        container.observeBodyMetrics.observeRawEntries(),
        container.preferencesStore.state,
        container.observeBoyfriendPerksLive()
    ) { trends, rawEntries, prefs, perks ->
        BodyPrefsAndPerks(trends, rawEntries, prefs, perks)
    }

    private val filterSelectionFlow = combine(
        selectedTabFlow,
        selectedMetricTypeFlow,
        selectedTimeframeFlow,
        customRangeFlow,
        compareDatesFlow
    ) { tab, metricType, timeframe, customRange, compareDates ->
        FilterSelection(tab, metricType, timeframe, customRange, compareDates)
    }

    private val uiOverlayFlow = combine(
        inspectedStrengthExerciseFlow,
        perkWalletFilterFlow,
        activeScratchPerkFlow
    ) { strengthId, perkFilter, scratchPerk ->
        UiOverlay(strengthId, perkFilter, scratchPerk)
    }

    private data class WorkoutPack(
        val summary: ProgressSummary,
        val pbs: List<PersonalBest>,
        val stats: AttendanceStats,
        val logs: List<DailyWorkoutLog>,
        val cycle: CycleInsights
    )

    private data class FilterSelection(
        val selectedTab: ProgressTab,
        val selectedMetricType: BodyMetricType,
        val selectedTimeframe: BodyTimeframe,
        val customRange: Pair<String?, String?>,
        val compareDates: Pair<String?, String?>
    )

    private data class UiOverlay(
        val inspectedExerciseId: String?,
        val perkFilter: PerkWalletFilter,
        val activeScratchPerk: BoyfriendPerk?
    )

    private data class BodyPrefsAndPerks(
        val trends: List<BodyMetricTrend>,
        val rawEntries: List<BodyMetricEntry>,
        val prefs: com.sculptflow.app.data.local.UserPreferences,
        val perks: List<BoyfriendPerk>
    )

    val uiState: StateFlow<ProgressUiState> = combine(
        workoutMetricsFlow,
        bodyAndPerksFlow,
        filterSelectionFlow,
        uiOverlayFlow
    ) { workout, bodyData, filter, overlay ->
        val liveActivePerk = overlay.activeScratchPerk?.let { active ->
            bodyData.perks.firstOrNull { it.id == active.id } ?: active
        }
        val rangeStats = container.observeBodyMetrics.computeRangeStats(
            entries = bodyData.rawEntries,
            type = filter.selectedMetricType,
            timeframe = filter.selectedTimeframe,
            customStartIso = filter.customRange.first,
            customEndIso = filter.customRange.second,
            goals = bodyData.prefs.metricGoals
        )
        val latestWeight = bodyData.trends.firstOrNull { it.type == BodyMetricType.WEIGHT }?.latestValue
        val latestWaist = bodyData.trends.firstOrNull { it.type == BodyMetricType.WAIST }?.latestValue
        val latestHip = bodyData.trends.firstOrNull { it.type == BodyMetricType.HIP_GLUTES }?.latestValue
        val latestNeck = bodyData.trends.firstOrNull { it.type == BodyMetricType.NECK }?.latestValue
        val healthEvaluations = container.observeBodyMetrics.computeHealthEvaluations(
            latestWeightKg = latestWeight,
            userHeightCm = bodyData.prefs.userHeightCm,
            latestWaistCm = latestWaist,
            latestHipCm = latestHip,
            latestNeckCm = latestNeck
        )
        val metabolicTargets = container.observeBodyMetrics.computeMetabolicTargets(
            weightKg = latestWeight,
            heightCm = bodyData.prefs.userHeightCm,
            ageYears = bodyData.prefs.userAgeYears,
            activityLevel = bodyData.prefs.activityLevel,
            goalFocus = bodyData.prefs.goalFocus
        )

        val sortedDates = bodyData.rawEntries.map { it.dateIso }.distinct().sorted()
        val targetCompare = filter.compareDates.second?.takeIf { it in sortedDates } ?: sortedDates.lastOrNull()
        val baselineCompare = filter.compareDates.first?.takeIf { it in sortedDates } ?: sortedDates.firstOrNull()
        val dateComparison = if (baselineCompare != null && targetCompare != null && sortedDates.size >= 2) {
            container.observeBodyMetrics.computeDateComparison(
                entries = bodyData.rawEntries,
                baselineDateIso = baselineCompare,
                targetDateIso = targetCompare
            )
        } else null

        val cycleTagsByDate = workout.logs
            .mapNotNull { log -> log.cyclePhaseTag?.let { log.dateIso to it } }
            .toMap()

        val strengthSeries = overlay.inspectedExerciseId?.let { exId ->
            container.observeProgressAndAchievements.computeExerciseStrengthSeries(
                logs = workout.logs,
                targetPrGroupOrExerciseId = exId
            )
        }
        val wrapped = container.observeProgressAndAchievements.computeMonthlyWrapped(
            logs = workout.logs,
            month = YearMonth.now(),
            unlockedPerksCount = bodyData.perks.count { it.isUnlocked }
        )

        ProgressUiState(
            selectedTab = filter.selectedTab,
            summary = workout.summary,
            personalBests = workout.pbs,
            stats = workout.stats,
            selectedMetricType = filter.selectedMetricType,
            selectedTimeframe = filter.selectedTimeframe,
            customStartIso = filter.customRange.first,
            customEndIso = filter.customRange.second,
            selectedRangeStats = rangeStats,
            bodyTrends = bodyData.trends,
            rawBodyEntries = bodyData.rawEntries,
            metricGoals = bodyData.prefs.metricGoals,
            userHeightCm = bodyData.prefs.userHeightCm,
            weightUnit = bodyData.prefs.weightUnit,
            lengthUnit = bodyData.prefs.lengthUnit,
            healthEvaluations = healthEvaluations,
            metabolicTargets = metabolicTargets,
            availableBodyDates = sortedDates,
            compareBaselineDateIso = baselineCompare,
            compareTargetDateIso = targetCompare,
            dateComparison = dateComparison,
            cycleTagsByDate = cycleTagsByDate,
            selectedStrengthSeries = strengthSeries,
            monthlyWrapped = wrapped,
            perkWalletFilter = overlay.perkFilter,
            perks = bodyData.perks,
            activeScratchPerk = liveActivePerk,
            cycle = workout.cycle
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressUiState()
    )

    fun onEvent(event: ProgressEvent) {
        when (event) {
            is ProgressEvent.SelectTab -> selectedTabFlow.value = event.tab
            is ProgressEvent.SelectMetricType -> selectedMetricTypeFlow.value = event.type
            is ProgressEvent.SelectTimeframe -> selectedTimeframeFlow.value = event.timeframe
            is ProgressEvent.SetCustomDateRange -> {
                customRangeFlow.value = event.startIso to event.endIso
                selectedTimeframeFlow.value = BodyTimeframe.CUSTOM
            }
            is ProgressEvent.SetCompareDates -> {
                compareDatesFlow.value = event.baselineIso to event.targetIso
            }
            is ProgressEvent.InspectExerciseStrength -> {
                inspectedStrengthExerciseFlow.value = event.exerciseId
            }
            is ProgressEvent.DismissExerciseStrength -> {
                inspectedStrengthExerciseFlow.value = null
            }
            is ProgressEvent.SelectPerkWalletFilter -> {
                perkWalletFilterFlow.value = event.filter
            }
            is ProgressEvent.OpenScratchCard -> activeScratchPerkFlow.value = event.perk
            is ProgressEvent.DismissScratchCard -> activeScratchPerkFlow.value = null
            is ProgressEvent.MarkPerkScratched -> {
                viewModelScope.launch { container.markPerkScratched(event.perkId) }
            }
            is ProgressEvent.TogglePerkClaimed -> {
                viewModelScope.launch { container.togglePerkClaimed(event.perkId) }
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProgressViewModel(container) as T
    }
}
