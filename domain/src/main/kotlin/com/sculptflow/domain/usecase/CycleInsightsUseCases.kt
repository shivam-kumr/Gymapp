package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.CycleInsights
import com.sculptflow.domain.model.CycleSettings
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.repository.CycleRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/**
 * Everything the screens need about the cycle feature. When the feature is off this returns the
 * settings alone: no estimate, no note and no pattern are computed or shown anywhere.
 */
class ObserveCycleInsightsUseCase(
    private val cycleRepository: CycleRepository,
    private val workoutLogRepository: WorkoutLogRepository,
    private val groupOf: (String) -> String = { it }
) {
    operator fun invoke(today: LocalDate): Flow<CycleInsights> = combine(
        cycleRepository.observeSettings(),
        cycleRepository.observePeriodStarts(),
        workoutLogRepository.observeAllLogs()
    ) { settings, starts, logs ->
        compute(settings, starts, logs, today)
    }

    fun compute(
        settings: CycleSettings,
        starts: List<PeriodStart>,
        logs: List<DailyWorkoutLog>,
        today: LocalDate
    ): CycleInsights {
        if (!settings.enabled) return CycleInsights(settings = settings)
        val estimate = CyclePhaseEstimator.estimate(starts, today)
        val pattern = CyclePatternAnalyzer.analyze(logs, starts, today, groupOf)
        return CycleInsights(
            settings = settings,
            periodStarts = starts.sortedByDescending { it.dateIso },
            estimate = estimate,
            todayNote = CyclePhaseEstimator.noteFor(estimate, pattern),
            pattern = pattern
        )
    }

    companion object {
        fun disabled(): Flow<CycleInsights> = flowOf(CycleInsights())
    }
}
