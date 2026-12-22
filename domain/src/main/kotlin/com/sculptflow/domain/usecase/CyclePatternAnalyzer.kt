package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.CycleBucketStat
import com.sculptflow.domain.model.CycleDayBucket
import com.sculptflow.domain.model.CyclePattern
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.SessionStatus
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Reads her own pattern: how her lifts compare with her usual for the same movement, grouped by
 * cycle day. It never compares her with anyone else, and it says plainly when there is not enough
 * data to say anything.
 */
object CyclePatternAnalyzer {

    private val nonStrengthGroups = setOf(
        MuscleGroup.CARDIO,
        MuscleGroup.REHAB_MOBILITY,
        MuscleGroup.YOGA,
        MuscleGroup.STRETCH_SCAPULA,
        MuscleGroup.STRETCH_BACK,
        MuscleGroup.STRETCH_HIP
    )
    private const val MIN_POINTS_FOR_BASELINE = 3

    /** Epley estimate from her best completed set. Reps are capped so long sets don't dominate. */
    fun estimatedStrengthKg(entry: ExerciseLogEntry): Double? {
        if (!entry.isCompleted || entry.muscleGroup in nonStrengthGroups) return null
        val fromSets = entry.setsDetail
            .filter { it.isCompleted && (it.weightKg ?: 0.0) > 0.0 && (it.reps ?: 0) > 0 }
            .maxOfOrNull { set -> epley(set.weightKg!!, set.reps!!) }
        if (fromSets != null) return fromSets
        val weight = entry.weightKg?.takeIf { it > 0.0 } ?: return null
        val reps = entry.completedReps?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() } ?: return null
        return if (reps > 0) epley(weight, reps) else null
    }

    private fun epley(weightKg: Double, reps: Int): Double = weightKg * (1.0 + reps.coerceAtMost(15) / 30.0)

    fun analyze(
        logs: List<DailyWorkoutLog>,
        periodStarts: List<PeriodStart>,
        today: LocalDate,
        groupOf: (String) -> String = { it }
    ): CyclePattern {
        val starts = CyclePhaseEstimator.sortedStarts(periodStarts, today)
        val completedCycles = CyclePhaseEstimator.plausibleCycleLengths(starts).size

        data class DayData(val bucket: CycleDayBucket, val log: DailyWorkoutLog)

        val inCycle = logs.mapNotNull { log ->
            if (log.status != SessionStatus.WORKOUT) return@mapNotNull null
            val date = runCatching { LocalDate.parse(log.dateIso) }.getOrNull() ?: return@mapNotNull null
            if (date.isAfter(today)) return@mapNotNull null
            val day = CyclePhaseEstimator.cycleDayOn(date, starts) ?: return@mapNotNull null
            val bucket = CycleDayBucket.of(day) ?: return@mapNotNull null
            DayData(bucket, log)
        }

        // Her usual for each movement = the median of her own estimates for it.
        val pointsByGroup = mutableMapOf<String, MutableList<Double>>()
        inCycle.forEach { data ->
            data.log.entries.forEach { entry ->
                estimatedStrengthKg(entry)?.let { value ->
                    pointsByGroup.getOrPut(groupOf(entry.exerciseId)) { mutableListOf() } += value
                }
            }
        }
        val baselines = pointsByGroup
            .filterValues { it.size >= MIN_POINTS_FOR_BASELINE }
            .mapValues { (_, values) -> median(values) }

        class Acc {
            val sessionScores = mutableListOf<Double>()
            var sessions = 0
            var rated = 0
            var hard = 0
        }
        val accs = CycleDayBucket.entries.associateWith { Acc() }
        var scoredSessions = 0

        inCycle.forEach { data ->
            val ratios = data.log.entries.mapNotNull { entry ->
                val baseline = baselines[groupOf(entry.exerciseId)] ?: return@mapNotNull null
                val value = estimatedStrengthKg(entry) ?: return@mapNotNull null
                if (baseline <= 0.0) null else value / baseline
            }
            val ratedEntries = data.log.entries.filter { it.isCompleted && it.effort != null }
            if (ratios.isEmpty() && ratedEntries.isEmpty()) return@forEach
            val acc = accs.getValue(data.bucket)
            acc.sessions += 1
            if (ratios.isNotEmpty()) {
                acc.sessionScores += ratios.average()
                scoredSessions += 1
            }
            acc.rated += ratedEntries.size
            acc.hard += ratedEntries.count { it.effort == EffortRating.HARD }
        }

        val buckets = CycleDayBucket.entries.map { bucket ->
            val acc = accs.getValue(bucket)
            CycleBucketStat(
                bucket = bucket,
                sessions = acc.sessions,
                relativePercent = acc.sessionScores.takeIf { it.isNotEmpty() }
                    ?.let { round1((it.average() - 1.0) * 100.0) },
                hardShare = if (acc.rated > 0) acc.hard.toDouble() / acc.rated else null,
                ratedExercises = acc.rated
            )
        }

        val bucketsWithData = buckets.filter { it.hasEnoughData && it.relativePercent != null }
        val ready = completedCycles >= CyclePattern.MIN_COMPLETED_CYCLES &&
            scoredSessions >= CyclePattern.MIN_SESSIONS_TOTAL &&
            bucketsWithData.size >= 2
        if (!ready) return CyclePattern.notReady(completedCycles, scoredSessions, buckets)

        val harder = buckets.filter { stat ->
            stat.hasEnoughData && (
                (stat.relativePercent ?: 0.0) <= -CyclePattern.NOTABLE_DIP_PERCENT ||
                    (stat.ratedExercises >= 4 && (stat.hardShare ?: 0.0) >= 0.5)
                )
        }.map { it.bucket }.toSet()

        val lowest = bucketsWithData.minBy { it.relativePercent!! }
        val highest = bucketsWithData.maxBy { it.relativePercent!! }
        val (headline, detail) = when {
            lowest.relativePercent!! <= -CyclePattern.NOTABLE_DIP_PERCENT ->
                "Your numbers tend to dip slightly on ${lowest.bucket.label.lowercase(Locale.US)}" to
                    "About ${percentText(lowest.relativePercent)} below your usual on the same lifts " +
                    "(from ${lowest.sessions} sessions). Easing off there is part of training well."
            highest.relativePercent!! >= CyclePattern.NOTABLE_DIP_PERCENT ->
                "You tend to be strongest on ${highest.bucket.label.lowercase(Locale.US)}" to
                    "About ${percentText(highest.relativePercent)} above your usual on the same lifts " +
                    "(from ${highest.sessions} sessions)."
            else ->
                "Your strength looks steady across your cycle" to
                    "No part of your cycle is more than 3% away from your usual so far. It keeps learning as you log."
        }

        return CyclePattern(
            completedCycles = completedCycles,
            sessionsAnalyzed = scoredSessions,
            buckets = buckets,
            isReady = true,
            headline = headline,
            detail = detail,
            harderBuckets = harder
        )
    }

    private fun percentText(value: Double): String = "${abs(value).roundToInt()}%"

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
    }
}
