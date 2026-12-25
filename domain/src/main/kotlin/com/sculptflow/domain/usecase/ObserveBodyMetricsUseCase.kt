package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.navyBodyFatPercent
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.BodyDateComparison
import com.sculptflow.domain.model.BodyEvaluationTone
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyHealthMetricEvaluation
import com.sculptflow.domain.model.BodyMetabolicTargets
import com.sculptflow.domain.model.BodyMetricDateDiff
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricPoint
import com.sculptflow.domain.model.BodyMetricRangeStats
import com.sculptflow.domain.model.BodyMetricTrend
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BodyRangeBand
import com.sculptflow.domain.model.BodyTimeframe
import com.sculptflow.domain.repository.BodyMetricsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import kotlin.math.roundToInt

class ObserveBodyMetricsUseCase(
    private val bodyMetricsRepository: BodyMetricsRepository
) {
    operator fun invoke(
        goalsFlow: Flow<Map<BodyMetricType, Double?>>
    ): Flow<List<BodyMetricTrend>> = combine(
        bodyMetricsRepository.observeAllMetrics(),
        goalsFlow
    ) { entries, goals ->
        computeTrends(entries, goals)
    }

    fun observeRawEntries(): Flow<List<BodyMetricEntry>> =
        bodyMetricsRepository.observeAllMetrics()

    fun computeTrends(
        entries: List<BodyMetricEntry>,
        goals: Map<BodyMetricType, Double?> = emptyMap()
    ): List<BodyMetricTrend> {
        val sorted = entries.sortedBy { it.dateIso }
        return BodyMetricType.entries.map { type ->
            val points = sorted.mapNotNull { entry ->
                entry.valueFor(type)?.let { value ->
                    BodyMetricPoint(dateIso = entry.dateIso, value = roundTenth(value))
                }
            }
            val latest = points.lastOrNull()?.value
            val first = points.firstOrNull()?.value
            val delta = if (points.size >= 2 && latest != null && first != null) {
                roundTenth(latest - first)
            } else {
                null
            }
            BodyMetricTrend(
                type = type,
                points = points,
                latestValue = latest,
                overallDelta = delta,
                goalValue = goals[type]
            )
        }
    }

    fun computeRangeStats(
        entries: List<BodyMetricEntry>,
        type: BodyMetricType,
        timeframe: BodyTimeframe,
        customStartIso: String? = null,
        customEndIso: String? = null,
        goals: Map<BodyMetricType, Double?> = emptyMap(),
        referenceDate: LocalDate = LocalDate.now()
    ): BodyMetricRangeStats {
        val allSortedPoints = entries
            .sortedWith(compareBy<BodyMetricEntry> { it.dateIso }.thenBy { it.loggedAtEpochMs })
            .mapNotNull { entry ->
                entry.valueFor(type)?.let { value ->
                    BodyMetricPoint(dateIso = entry.dateIso, value = roundTenth(value))
                }
            }
            // If multiple logs happen to exist on the exact same dateIso, keep the latest logged value per day
            .associateBy { it.dateIso }
            .values
            .sortedBy { it.dateIso }

        val minIsoBound: String? = when (timeframe) {
            BodyTimeframe.ALL -> null
            BodyTimeframe.CUSTOM -> customStartIso?.takeIf { it.isNotBlank() }
            else -> timeframe.daysBack?.let { days ->
                referenceDate.minusDays((days - 1).coerceAtLeast(0)).toString()
            }
        }
        val maxIsoBound: String? = when (timeframe) {
            BodyTimeframe.CUSTOM -> customEndIso?.takeIf { it.isNotBlank() }
            else -> null
        }

        val filtered = allSortedPoints.filter { point ->
            val afterStart = minIsoBound == null || point.dateIso >= minIsoBound
            val beforeEnd = maxIsoBound == null || point.dateIso <= maxIsoBound
            afterStart && beforeEnd
        }

        val movingAvgPoints = computeTrailingMovingAverage7D(
            allSortedPoints = allSortedPoints,
            visiblePoints = filtered
        )

        val minVal = filtered.minOfOrNull { it.value }?.let(::roundTenth)
        val maxVal = filtered.maxOfOrNull { it.value }?.let(::roundTenth)
        val latest = filtered.lastOrNull()?.value
        val first = filtered.firstOrNull()?.value
        val delta = if (filtered.size >= 2 && latest != null && first != null) {
            roundTenth(latest - first)
        } else {
            null
        }
        val deltaPct = if (delta != null && first != null && first > 0.0) {
            roundTenth((delta / first) * 100.0)
        } else {
            null
        }
        val avg = if (filtered.isNotEmpty()) {
            roundTenth(filtered.sumOf { it.value } / filtered.size)
        } else {
            null
        }

        return BodyMetricRangeStats(
            type = type,
            filteredPoints = filtered,
            movingAverage7DPoints = movingAvgPoints,
            minValue = minVal,
            latestValue = latest,
            maxValue = maxVal,
            periodDelta = delta,
            periodDeltaPercent = deltaPct,
            periodAverage = avg,
            goalValue = goals[type],
            startDateIso = filtered.firstOrNull()?.dateIso ?: minIsoBound,
            endDateIso = filtered.lastOrNull()?.dateIso ?: maxIsoBound
        )
    }

    private fun computeTrailingMovingAverage7D(
        allSortedPoints: List<BodyMetricPoint>,
        visiblePoints: List<BodyMetricPoint>
    ): List<BodyMetricPoint> {
        if (visiblePoints.isEmpty()) return emptyList()
        val parsedAll = allSortedPoints.mapNotNull { pt ->
            runCatching { LocalDate.parse(pt.dateIso) to pt.value }.getOrNull()
        }
        return visiblePoints.map { pt ->
            val targetDate = runCatching { LocalDate.parse(pt.dateIso) }.getOrNull()
            if (targetDate == null) {
                pt
            } else {
                val windowStart = targetDate.minusDays(6)
                val windowValues = parsedAll.filter { (d, _) ->
                    !d.isBefore(windowStart) && !d.isAfter(targetDate)
                }.map { it.second }
                val avg = if (windowValues.isNotEmpty()) roundTenth(windowValues.average()) else pt.value
                BodyMetricPoint(dateIso = pt.dateIso, value = avg)
            }
        }
    }

    /**
     * What changed between two check-ins. She often logs only her weight, so a measurement a check-in
     * doesn't have falls back to her last one before it, with the day it was taken. The later side
     * never falls back to the earlier check-in or before it: that would show "no change" out of nothing.
     */
    fun computeDateComparison(
        entries: List<BodyMetricEntry>,
        baselineDateIso: String,
        targetDateIso: String
    ): BodyDateComparison? {
        val byDate = entries
            .sortedWith(compareBy<BodyMetricEntry> { it.dateIso }.thenBy { it.loggedAtEpochMs })
            .associateBy { it.dateIso }
        if (baselineDateIso !in byDate || targetDateIso !in byDate) return null
        val newestFirst = byDate.values.sortedByDescending { it.dateIso }

        /** The value for a check-in and the day it was measured. */
        fun measured(dateIso: String, otherIso: String, value: (BodyMetricEntry) -> Double?): Pair<Double, String>? =
            newestFirst.asSequence()
                .filter { it.dateIso == dateIso || (it.dateIso < dateIso && (dateIso < otherIso || it.dateIso > otherIso)) }
                .firstNotNullOfOrNull { entry -> value(entry)?.let { roundTenth(it) to entry.dateIso } }

        fun row(label: String, unit: String, isWeight: Boolean, value: (BodyMetricEntry) -> Double?): BodyMetricDateDiff? {
            val from = measured(baselineDateIso, targetDateIso, value)
            val to = measured(targetDateIso, baselineDateIso, value)
            if (from == null && to == null) return null
            return BodyMetricDateDiff(
                label = label,
                unitSuffix = unit,
                isWeight = isWeight,
                fromValue = from?.first,
                toValue = to?.first,
                deltaValue = if (from != null && to != null) roundTenth(to.first - from.first) else null,
                fromMeasuredOnIso = from?.second?.takeIf { it != baselineDateIso },
                toMeasuredOnIso = to?.second?.takeIf { it != targetDateIso }
            )
        }

        val rows = BodyMetricType.entries.mapNotNull { type ->
            row(type.label, type.unit, type == BodyMetricType.WEIGHT) { it.valueFor(type) }
        } + listOfNotNull(
            // Both from the same check-in, so the difference is a real one.
            row("Glutes - Waist", "cm", isWeight = false) { entry ->
                val hips = entry.hipGlutesCm
                val waist = entry.waistCm
                if (hips != null && waist != null) hips - waist else null
            }
        )

        return BodyDateComparison(
            baselineDateIso = baselineDateIso,
            targetDateIso = targetDateIso,
            rows = rows
        )
    }

    fun computeMetabolicTargets(
        weightKg: Double?,
        heightCm: Double?,
        ageYears: Int?,
        activityLevel: ActivityLevel,
        goalFocus: BodyGoalFocus
    ): BodyMetabolicTargets? {
        if (weightKg == null || weightKg <= 0.0 || heightCm == null || heightCm < 90.0) return null
        val age = (ageYears ?: 24).coerceIn(15, 80)
        // Mifflin-St Jeor female baseline BMR
        val bmr = ((10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) - 161.0)
            .roundToInt()
            .coerceAtLeast(950)
        val tdee = (bmr * activityLevel.multiplier).roundToInt()
        val targetKcal = (tdee + goalFocus.calorieOffset).coerceAtLeast(1150)
        val proteinMin = (weightKg * 1.6).roundToInt()
        val proteinMax = (weightKg * 2.0).roundToInt()
        val rawHydration = (weightKg * 35.0) + activityLevel.hydrationBonusMl
        val hydrationTargetMl = ((rawHydration / 50.0).roundToInt() * 50).coerceIn(1500, 4500)

        return BodyMetabolicTargets(
            bmrKcal = bmr,
            tdeeKcal = tdee,
            targetKcal = targetKcal,
            proteinMinG = proteinMin,
            proteinMaxG = proteinMax,
            hydrationTargetMl = hydrationTargetMl,
            goalLabel = goalFocus.label
        )
    }

    fun computeHealthEvaluations(
        latestWeightKg: Double?,
        userHeightCm: Double?,
        latestWaistCm: Double?,
        latestHipCm: Double?,
        latestNeckCm: Double? = null,
        bodyFatTrend: List<BodyMetricPoint> = emptyList()
    ): List<BodyHealthMetricEvaluation> {
        val results = mutableListOf<BodyHealthMetricEvaluation>()

        if (latestWeightKg != null && latestWeightKg > 0.0 && userHeightCm != null && userHeightCm >= 90.0) {
            val heightM = userHeightCm / 100.0
            val bmiRaw = latestWeightKg / (heightM * heightM)
            val bmi = roundTenth(bmiRaw)
            val healthyLowKg = roundTenth(18.5 * heightM * heightM)
            val healthyHighKg = roundTenth(24.9 * heightM * heightM)

            val bmiBands = listOf(
                BodyRangeBand("Under", 14.0, 18.5, BodyEvaluationTone.WATCHFUL),
                BodyRangeBand("Standard", 18.5, 25.0, BodyEvaluationTone.OPTIMAL),
                BodyRangeBand("Over", 25.0, 30.0, BodyEvaluationTone.ELEVATED),
                BodyRangeBand("High", 30.0, 40.0, BodyEvaluationTone.HIGH)
            )
            val (status, tone, summary, tip) = when {
                bmi < 18.5 -> EvaluationCopy(
                    status = "Underweight",
                    tone = BodyEvaluationTone.WATCHFUL,
                    summary = "BMI is below the 18.5 reference band (${healthyLowKg}-${healthyHighKg} kg standard weight range for your height).",
                    tip = "Pair progressive strength training with a small calorie & protein surplus to build lean muscle comfortably."
                )
                bmi < 25.0 -> EvaluationCopy(
                    status = "Standard",
                    tone = BodyEvaluationTone.OPTIMAL,
                    summary = "BMI sits cleanly inside the standard 18.5-24.9 range (${healthyLowKg}-${healthyHighKg} kg reference band).",
                    tip = "Keep tracking weekly averages alongside waist and glute measurements — recomposition often improves shape even when scale weight stays steady."
                )
                bmi < 30.0 -> EvaluationCopy(
                    status = "Elevated",
                    tone = BodyEvaluationTone.ELEVATED,
                    summary = "BMI is above 24.9 (${healthyLowKg}-${healthyHighKg} kg standard range). High muscle mass can also push BMI slightly upward.",
                    tip = "Compare BMI with your Waist-to-Height trend; steady steps, protein satiety, and lifting consistency give the clearest picture."
                )
                else -> EvaluationCopy(
                    status = "High",
                    tone = BodyEvaluationTone.HIGH,
                    summary = "BMI sits at 30.0+ above the ${healthyLowKg}-${healthyHighKg} kg reference band for your height.",
                    tip = "Aim for sustainable 0.3-0.5 kg weekly trends using daily movement, hydration, and structured gym sessions."
                )
            }
            results += BodyHealthMetricEvaluation(
                id = "bmi",
                title = "Body mass index (BMI)",
                valueFormatted = "%.1f".format(bmi),
                unitLabel = "kg/m²",
                statusLabel = status,
                tone = tone,
                evaluationSummary = summary,
                suggestionCopy = tip,
                minScale = 14.0,
                maxScale = 38.0,
                markerValue = bmi.coerceIn(14.0, 38.0),
                bands = bmiBands
            )
        }

        if (latestWaistCm != null && latestWaistCm > 0.0 && userHeightCm != null && userHeightCm >= 90.0) {
            val whtr = ((latestWaistCm / userHeightCm) * 100.0).roundToInt() / 100.0
            val whtrBands = listOf(
                BodyRangeBand("Lean", 0.35, 0.42, BodyEvaluationTone.OPTIMAL),
                BodyRangeBand("Healthy", 0.42, 0.50, BodyEvaluationTone.OPTIMAL),
                BodyRangeBand("Watch", 0.50, 0.58, BodyEvaluationTone.ELEVATED),
                BodyRangeBand("High", 0.58, 0.70, BodyEvaluationTone.HIGH)
            )
            val (status, tone, summary, tip) = when {
                whtr < 0.42 -> EvaluationCopy(
                    status = "Athletic",
                    tone = BodyEvaluationTone.OPTIMAL,
                    summary = "Waist is below 42% of height (target stays comfortably under 0.50).",
                    tip = "Great central composition indicator — focus on strength performance, glute growth, and adequate fueling."
                )
                whtr < 0.50 -> EvaluationCopy(
                    status = "Healthy",
                    tone = BodyEvaluationTone.OPTIMAL,
                    summary = "Waist-to-Height ratio stays below the 0.50 metabolic health benchmark.",
                    tip = "Even better than scale weight alone, keeping waist under half your height confirms strong midsection composition."
                )
                whtr < 0.58 -> EvaluationCopy(
                    status = "Watchful",
                    tone = BodyEvaluationTone.ELEVATED,
                    summary = "Waist-to-Height is slightly above the 0.50 general benchmark.",
                    tip = "Log waist weekly at the exact same morning time to spot digestion bloating vs real fat loss over 2-4 weeks."
                )
                else -> EvaluationCopy(
                    status = "Elevated",
                    tone = BodyEvaluationTone.HIGH,
                    summary = "Waist-to-Height sits in the elevated 0.58+ band.",
                    tip = "Small sustainable nutrition habits + 7-8k daily steps reliably trim waist cm week over week."
                )
            }
            results += BodyHealthMetricEvaluation(
                id = "whtr",
                title = "Waist-to-height ratio",
                valueFormatted = "%.2f".format(whtr),
                unitLabel = "ratio",
                statusLabel = status,
                tone = tone,
                evaluationSummary = summary,
                suggestionCopy = tip,
                minScale = 0.35,
                maxScale = 0.68,
                markerValue = whtr.coerceIn(0.35, 0.68),
                bands = whtrBands
            )
        }

        if (latestWaistCm != null && latestWaistCm > 0.0 && latestHipCm != null && latestHipCm > 0.0) {
            val whr = ((latestWaistCm / latestHipCm) * 100.0).roundToInt() / 100.0
            val whrBands = listOf(
                BodyRangeBand("Optimal", 0.60, 0.85, BodyEvaluationTone.OPTIMAL),
                BodyRangeBand("Moderate", 0.85, 0.90, BodyEvaluationTone.WATCHFUL),
                BodyRangeBand("Elevated", 0.90, 1.10, BodyEvaluationTone.ELEVATED)
            )
            val (status, tone, summary, tip) = when {
                whr < 0.85 -> EvaluationCopy(
                    status = "Standard",
                    tone = BodyEvaluationTone.OPTIMAL,
                    summary = "Waist-to-Hip ratio (${"%.2f".format(whr)}) shows balanced lower-body to midsection proportion (< 0.85 benchmark).",
                    tip = "Tracking glutes alongside waist highlights true hourglass/sculpt progress when Hip/Glutes grow while Waist holds steady."
                )
                whr < 0.90 -> EvaluationCopy(
                    status = "Moderate",
                    tone = BodyEvaluationTone.WATCHFUL,
                    summary = "Waist-to-Hip ratio sits in the moderate 0.85-0.89 band.",
                    tip = "Measure glutes around their widest point with feet together so monthly hip changes compare cleanly."
                )
                else -> EvaluationCopy(
                    status = "Elevated",
                    tone = BodyEvaluationTone.ELEVATED,
                    summary = "Waist-to-Hip ratio is above 0.90.",
                    tip = "Prioritize consistency across workouts and weekly morning waist measurements."
                )
            }
            results += BodyHealthMetricEvaluation(
                id = "whr",
                title = "Waist-to-hip ratio",
                valueFormatted = "%.2f".format(whr),
                unitLabel = "ratio",
                statusLabel = status,
                tone = tone,
                evaluationSummary = summary,
                suggestionCopy = tip,
                minScale = 0.60,
                maxScale = 1.05,
                markerValue = whr.coerceIn(0.60, 1.05),
                bands = whrBands
            )

            // Sculpt Symmetry Ratio: Glutes/Hips minus Waist spread
            val spreadCm = roundTenth(latestHipCm - latestWaistCm)
            val spreadBands = listOf(
                BodyRangeBand("Compact", 5.0, 20.0, BodyEvaluationTone.WATCHFUL),
                BodyRangeBand("Balanced", 20.0, 28.0, BodyEvaluationTone.OPTIMAL),
                BodyRangeBand("Sculpted", 28.0, 42.0, BodyEvaluationTone.OPTIMAL)
            )
            results += BodyHealthMetricEvaluation(
                id = "sculpt_spread",
                title = "Glutes minus waist",
                valueFormatted = if (spreadCm >= 0) "+%.1f".format(spreadCm) else "%.1f".format(spreadCm),
                unitLabel = "cm",
                statusLabel = if (spreadCm >= 26.0) "Sculpted" else if (spreadCm >= 18.0) "Balanced" else "Building",
                tone = if (spreadCm >= 18.0) BodyEvaluationTone.OPTIMAL else BodyEvaluationTone.WATCHFUL,
                evaluationSummary = "Difference between fullest glute/hip line and waist (${"%.1f".format(latestHipCm)} cm vs ${"%.1f".format(latestWaistCm)} cm).",
                suggestionCopy = "Growing Hip/Glutes while holding or trimming Waist widens this spread - a clear sign of lower-body recomposition.",
                minScale = 5.0,
                maxScale = 42.0,
                markerValue = spreadCm.coerceIn(5.0, 42.0),
                bands = spreadBands
            )
        }

        // US Navy Body Fat % (Hodgdon-Beckett female formula uses inches internally)
        if (userHeightCm != null && userHeightCm >= 100.0 &&
            latestWaistCm != null && latestHipCm != null && latestNeckCm != null &&
            (latestWaistCm + latestHipCm - latestNeckCm) > 20.0
        ) {
            val bf = navyBodyFatPercent(userHeightCm, latestWaistCm, latestHipCm, latestNeckCm) ?: 0.0
            val leanMassText = latestWeightKg?.let { w ->
                val lbm = roundTenth(w * (1.0 - bf / 100.0))
                " (approx. $lbm kg lean mass)"
            }.orEmpty()
            val bfBands = listOf(
                BodyRangeBand("Athletic", 14.0, 21.0, BodyEvaluationTone.OPTIMAL),
                BodyRangeBand("Fit", 21.0, 25.0, BodyEvaluationTone.OPTIMAL),
                BodyRangeBand("Average", 25.0, 32.0, BodyEvaluationTone.WATCHFUL),
                BodyRangeBand("Elevated", 32.0, 45.0, BodyEvaluationTone.ELEVATED)
            )
            val (status, tone, tip) = when {
                bf < 21.0 -> Triple("Athletic", BodyEvaluationTone.OPTIMAL, "Strong athletic range$leanMassText - prioritize strength & recovery.")
                bf < 25.0 -> Triple("Fit", BodyEvaluationTone.OPTIMAL, "Balanced fitness range$leanMassText - ideal for steady body recomposition.")
                bf < 32.0 -> Triple("Average", BodyEvaluationTone.WATCHFUL, "Healthy standard zone$leanMassText - pair steps with 3-4 weekly sessions.")
                else -> Triple("Elevated", BodyEvaluationTone.ELEVATED, "Tape-based estimate$leanMassText - re-measure Waist, Hips & Neck consistently bi-weekly.")
            }
            results += BodyHealthMetricEvaluation(
                id = "navy_bf",
                title = "Body fat % (US Navy)",
                valueFormatted = "%.1f".format(bf),
                unitLabel = "%",
                statusLabel = status,
                tone = tone,
                evaluationSummary = "Estimated via US Navy circumference formula using Height, Waist, Hips & Neck.",
                suggestionCopy = tip,
                minScale = 14.0,
                maxScale = 45.0,
                markerValue = bf.coerceIn(14.0, 45.0),
                bands = bfBands,
                trendPoints = bodyFatTrend.takeIf { it.size >= 2 }.orEmpty(),
                changeLabel = bodyFatChangeLabel(bodyFatTrend)
            )
        }

        return results
    }

    private data class EvaluationCopy(
        val status: String,
        val tone: BodyEvaluationTone,
        val summary: String,
        val tip: String
    )

    private fun roundTenth(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}

/** "−1.2% since 12 Nov", "No change since 12 Nov", or null with fewer than two estimates. */
internal fun bodyFatChangeLabel(trend: List<BodyMetricPoint>): String? {
    if (trend.size < 2) return null
    val first = trend.first()
    val delta = ((trend.last().value - first.value) * 10.0).roundToInt() / 10.0
    val since = runCatching {
        java.time.LocalDate.parse(first.dateIso)
            .format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH))
    }.getOrDefault(first.dateIso)
    return when {
        delta == 0.0 -> "No change since $since"
        delta < 0 -> "\u2212${"%.1f".format(java.util.Locale.ENGLISH, -delta)}% since $since"
        else -> "+${"%.1f".format(java.util.Locale.ENGLISH, delta)}% since $since"
    }
}

class UpsertBodyMetricUseCase(
    private val bodyMetricsRepository: BodyMetricsRepository
) {
    suspend operator fun invoke(entry: BodyMetricEntry) {
        bodyMetricsRepository.upsertMetric(entry)
    }
}

class DeleteBodyMetricUseCase(
    private val bodyMetricsRepository: BodyMetricsRepository
) {
    suspend operator fun invoke(id: String) {
        bodyMetricsRepository.deleteMetric(id)
    }
}
