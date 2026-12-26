package com.sculptflow.app.presentation.progress

import com.sculptflow.domain.model.bodyFatHistory
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.HealthConnectStatus
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.RecoverySummary
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.usecase.GoalProjector
import java.time.LocalDate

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
import com.sculptflow.domain.model.FunComparisons
import com.sculptflow.domain.model.FunFact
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
    val funFact: FunFact? = null,
    val perks: List<BoyfriendPerk> = emptyList(),
    val activeScratchPerk: BoyfriendPerk? = null,
    /** Only filled while cycle-aware training is on. */
    val cycle: CycleInsights = CycleInsights(),
    /** Strength goals with their progress, open ones first. */
    val goals: List<GoalProgress> = emptyList(),
    /** Lifts she has logged, most recent first, for the goal picker. */
    val goalLifts: List<GoalLiftOption> = emptyList(),
    /** Every lift in the catalog, for searching in the goal picker. */
    val goalSearchable: List<Exercise> = emptyList(),
    val healthStatus: HealthConnectStatus = HealthConnectStatus.OFF,
    /** Steps and sleep, only while Health Connect is connected. */
    val recovery: RecoverySummary? = null
) {
    val selectedTrend: BodyMetricTrend?
        get() = bodyTrends.firstOrNull { it.type == selectedMetricType }

    val readyToScratchCount: Int
        get() = perks.count { it.isUnlocked && !it.isScratched }
}

sealed interface ProgressEvent {
    data class SelectTab(val tab: ProgressTab) : ProgressEvent
    data class SelectMetricType(val type: BodyMetricType) : ProgressEvent
    data class SelectTimeframe(val timeframe: BodyTimeframe) : ProgressEvent
    data class SetCustomDateRange(val startIso: String, val endIso: String) : ProgressEvent
    data class SetCompareDates(val baselineIso: String, val targetIso: String) : ProgressEvent
    data class InspectExerciseStrength(val exerciseId: String) : ProgressEvent
    data object DismissExerciseStrength : ProgressEvent
    data object ShowAnotherFunFact : ProgressEvent
    data class OpenScratchCard(val perk: BoyfriendPerk) : ProgressEvent
    data object DismissScratchCard : ProgressEvent
    data class MarkPerkScratched(val perkId: String) : ProgressEvent
    data class TogglePerkClaimed(val perkId: String) : ProgressEvent
    data class SaveGoal(
        val exercise: Exercise,
        val targetWeightKg: Double,
        val targetDateIso: String?,
        val existing: StrengthGoal?
    ) : ProgressEvent
    data class DeleteGoal(val goal: StrengthGoal) : ProgressEvent
    data object RefreshRecovery : ProgressEvent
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
    private val funFactIdFlow = MutableStateFlow<String?>(null)
    private val activeScratchPerkFlow = MutableStateFlow<BoyfriendPerk?>(null)

    private val goalsFlow = container.preferencesStore.state.map { it.metricGoals }

    init {
        viewModelScope.launch {
            container.syncBoyfriendPerks()
        }
        viewModelScope.launch {
            runCatching { container.healthConnect.refresh() }
        }
    }

    /** Lifts for the goal picker: everything except stretches, cardio and mobility work. */
    private val goalSearchable: List<Exercise> by lazy {
        val skip = setOf(
            MuscleGroup.CARDIO, MuscleGroup.YOGA, MuscleGroup.REHAB_MOBILITY,
            MuscleGroup.STRETCH_SCAPULA, MuscleGroup.STRETCH_BACK, MuscleGroup.STRETCH_HIP
        )
        container.exerciseRepository.getCatalogExercises()
            .filter { !it.isPrePostStretch && it.muscleGroup !in skip }
            .distinctBy { it.prGroupId }
            .sortedBy { it.name }
    }

    private val extrasFlow = combine(
        container.observeGoalProgressLive(),
        container.healthConnect.status,
        container.healthConnect.recovery
    ) { goals, healthStatus, recovery -> Extras(goals, healthStatus, recovery) }

    private data class Extras(
        val goals: List<GoalProgress>,
        val healthStatus: HealthConnectStatus,
        val recovery: RecoverySummary?
    )

    private fun goalLiftsFrom(logs: List<DailyWorkoutLog>): List<GoalLiftOption> {
        val repo = container.exerciseRepository
        val groupOf: (String) -> String = { id -> repo.getExerciseById(id)?.prGroupId ?: id }
        val today = LocalDate.now()
        val byGroup = LinkedHashMap<String, GoalLiftOption>()
        logs.sortedByDescending { it.dateIso }.forEach { log ->
            log.entries.forEach entries@{ entry ->
                if (!entry.isCompleted || entry.muscleGroup == MuscleGroup.CARDIO) return@entries
                val exercise = repo.getExerciseById(entry.exerciseId) ?: return@entries
                if (exercise.isPrePostStretch || exercise.prGroupId in byGroup) return@entries
                val best = GoalProjector.currentBest(logs, exercise.prGroupId, groupOf, today) ?: return@entries
                byGroup[exercise.prGroupId] = GoalLiftOption(exercise, best, log.dateIso)
            }
        }
        return byGroup.values.toList()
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
        activeScratchPerkFlow
    ) { strengthId, scratchPerk ->
        UiOverlay(strengthId, scratchPerk)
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
        uiOverlayFlow,
        extrasFlow
    ) { workout, bodyData, filter, overlay, extras ->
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
            latestNeckCm = latestNeck,
            bodyFatTrend = bodyFatHistory(bodyData.rawEntries, bodyData.prefs.userHeightCm)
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
        val currentMonth = YearMonth.now()
        val currentMonthPrefix = currentMonth.toString()
        val wrapped = container.observeProgressAndAchievements.computeMonthlyWrapped(
            logs = workout.logs,
            month = currentMonth,
            unlockedPerksCount = bodyData.perks.count { perk ->
                perk.isUnlocked && perk.unlockedDateIso?.startsWith(currentMonthPrefix) == true
            }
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
            perks = bodyData.perks,
            activeScratchPerk = liveActivePerk,
            cycle = workout.cycle,
            goals = extras.goals,
            goalLifts = goalLiftsFrom(workout.logs),
            goalSearchable = goalSearchable,
            healthStatus = extras.healthStatus,
            recovery = extras.recovery
        )
    }.combine(funFactIdFlow) { state, factId ->
        // Apart from the rest, so another comparison doesn't work out all the statistics again.
        state.copy(
            funFact = factId?.let {
                FunComparisons.fact(it, state.summary.totalVolumeKg, state.summary.totalCardioMinutes)
            }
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
            is ProgressEvent.ShowAnotherFunFact -> {
                val summary = uiState.value.summary
                funFactIdFlow.value =
                    container.nextFunFact(summary.totalVolumeKg, summary.totalCardioMinutes)?.item?.id
            }
            is ProgressEvent.OpenScratchCard -> activeScratchPerkFlow.value = event.perk
            is ProgressEvent.DismissScratchCard -> activeScratchPerkFlow.value = null
            is ProgressEvent.MarkPerkScratched -> {
                viewModelScope.launch { container.markPerkScratched(event.perkId) }
            }
            is ProgressEvent.TogglePerkClaimed -> {
                viewModelScope.launch { container.togglePerkClaimed(event.perkId) }
            }
            is ProgressEvent.SaveGoal -> {
                viewModelScope.launch {
                    runCatching {
                        container.saveStrengthGoal(
                            exercise = event.exercise,
                            targetWeightKg = event.targetWeightKg,
                            targetDateIso = event.targetDateIso,
                            today = LocalDate.now(),
                            existing = event.existing
                        )
                        // A target she has already lifted is marked reached straight away.
                        container.syncGoalAchievements(LocalDate.now())
                    }
                }
            }
            is ProgressEvent.DeleteGoal -> {
                viewModelScope.launch { container.deleteStrengthGoal(event.goal.id) }
            }
            is ProgressEvent.RefreshRecovery -> {
                viewModelScope.launch { runCatching { container.healthConnect.refresh() } }
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProgressViewModel(container) as T
    }
}
