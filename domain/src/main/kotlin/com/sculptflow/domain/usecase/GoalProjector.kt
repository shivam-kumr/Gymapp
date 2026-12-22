package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.GoalPace
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.StrengthGoal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Turns her logged sets into "how close am I, and when will I get there".
 *
 * - Each session counts once, with its heaviest ticked set for the goal's movement group.
 * - The trend is a Theil–Sen line (median of pairwise slopes) over the last 12 weeks, so one heavy
 *   or light day can't swing the projected date.
 * - Nothing is projected from fewer than 3 sessions spread over 10 days, and a flat or falling
 *   trend reads as "holding steady" rather than a date years away.
 */
object GoalProjector {
    const val TREND_WINDOW_DAYS = 84L
    const val MIN_SESSIONS = 3
    const val MIN_SPAN_DAYS = 10L
    /** Below this gain per week the trend counts as steady. */
    const val STEADY_KG_PER_WEEK = 0.1
    /** Projections further out than this are not shown as a date. */
    const val MAX_PROJECTION_DAYS = 548L
    /** A projection within this many days of the finish line counts as on track. */
    const val PACE_SLACK_DAYS = 7L

    data class SessionTop(val date: LocalDate, val topKg: Double)

    /** One point per day: the heaviest ticked set of any exercise in [prGroupId]. */
    fun sessionTops(
        logs: List<DailyWorkoutLog>,
        prGroupId: String,
        groupOf: (String) -> String
    ): List<SessionTop> = logs.mapNotNull { day ->
        val date = runCatching { LocalDate.parse(day.dateIso) }.getOrNull() ?: return@mapNotNull null
        val top = day.entries
            .filter { groupOf(it.exerciseId) == prGroupId }
            .mapNotNull { entry ->
                val ticked = entry.setsDetail.filter { it.isCompleted }.mapNotNull { it.weightKg }
                when {
                    ticked.isNotEmpty() -> ticked.max()
                    entry.setsDetail.isEmpty() && entry.isCompleted -> entry.weightKg
                    else -> null
                }
            }
            .filter { it > 0.0 }
            .maxOrNull()
        top?.let { SessionTop(date, it) }
    }.sortedBy { it.date }

    /** Her best recent top set, used as the starting point when she sets a new goal. */
    fun currentBest(
        logs: List<DailyWorkoutLog>,
        prGroupId: String,
        groupOf: (String) -> String,
        today: LocalDate
    ): Double? {
        val tops = sessionTops(logs, prGroupId, groupOf).filter { !it.date.isAfter(today) }
        val recent = tops.filter { !it.date.isBefore(today.minusDays(TREND_WINDOW_DAYS)) }
        return (recent.ifEmpty { tops.takeLast(1) }).maxOfOrNull { it.topKg }
    }

    /**
     * A sensible first target: about 10% above her best, rounded up to the next 2.5 kg, and at
     * least one 2.5 kg step up.
     */
    fun suggestTarget(currentBestKg: Double?): Double {
        val base = currentBestKg?.takeIf { it > 0.0 } ?: return 20.0
        val raw = maxOf(base * 1.10, base + 2.5)
        // Small tolerance so 50 x 1.1 (55.000000000000007) stays 55.
        return ceil(raw / 2.5 - 1e-6) * 2.5
    }

    fun progress(
        goal: StrengthGoal,
        logs: List<DailyWorkoutLog>,
        groupOf: (String) -> String,
        today: LocalDate
    ): GoalProgress {
        val created = runCatching { LocalDate.parse(goal.createdDateIso) }.getOrDefault(today)
        val tops = sessionTops(logs, goal.prGroupId, groupOf).filter { !it.date.isAfter(today) }
        val sinceCreated = tops.filter { !it.date.isBefore(created) }
        val start = goal.startWeightKg
            ?: tops.lastOrNull { it.date.isBefore(created) }?.topKg
            ?: sinceCreated.firstOrNull()?.topKg
        val bestSince = sinceCreated.maxOfOrNull { it.topKg }
        val current = bestSince ?: start

        val achievedDate = goal.achievedDateIso
            ?: sinceCreated.firstOrNull { it.topKg >= goal.targetWeightKg - EPSILON }?.date?.toString()

        val fraction = fractionOf(start, current, goal.targetWeightKg, achieved = achievedDate != null)

        val window = tops.filter { !it.date.isBefore(today.minusDays(TREND_WINDOW_DAYS)) }
        val spanDays = if (window.size >= 2) ChronoUnit.DAYS.between(window.first().date, window.last().date) else 0L
        val slopePerDay = if (window.size >= MIN_SESSIONS && spanDays >= MIN_SPAN_DAYS) {
            theilSenSlope(window.map { ChronoUnit.DAYS.between(window.first().date, it.date).toDouble() to it.topKg })
        } else {
            null
        }
        val trendPerWeek = slopePerDay?.let { round2(it * 7.0) }

        val targetDate = goal.targetDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val neededPerWeek = if (targetDate != null && current != null && achievedDate == null) {
            val weeksLeft = ChronoUnit.DAYS.between(today, targetDate) / 7.0
            if (weeksLeft > 0.0) round2(((goal.targetWeightKg - current) / weeksLeft).coerceAtLeast(0.0)) else null
        } else {
            null
        }

        if (achievedDate != null) {
            return GoalProgress(
                goal = goal,
                currentBestKg = current,
                fraction = 1f,
                pace = GoalPace.ACHIEVED,
                projectedDateIso = null,
                trendKgPerWeek = trendPerWeek,
                neededKgPerWeek = null,
                sessionsCounted = window.size,
                achievedDateIso = achievedDate
            )
        }

        if (slopePerDay == null) {
            return GoalProgress(
                goal = goal,
                currentBestKg = current,
                fraction = fraction,
                pace = GoalPace.NEEDS_DATA,
                projectedDateIso = null,
                trendKgPerWeek = null,
                neededKgPerWeek = neededPerWeek,
                sessionsCounted = window.size,
                achievedDateIso = null
            )
        }

        val projected: LocalDate? = if (slopePerDay * 7.0 < STEADY_KG_PER_WEEK) {
            null
        } else {
            // Project from where the trend line is now, but never from below her actual best.
            val xs = window.map { ChronoUnit.DAYS.between(window.first().date, it.date).toDouble() }
            val intercept = median(window.mapIndexed { i, p -> p.topKg - slopePerDay * xs[i] })
            val xToday = ChronoUnit.DAYS.between(window.first().date, today).toDouble()
            val trendNow = intercept + slopePerDay * xToday
            val from = maxOf(trendNow, current ?: trendNow)
            val daysNeeded = ceil(((goal.targetWeightKg - from) / slopePerDay).coerceAtLeast(0.0)).toLong()
            if (daysNeeded > MAX_PROJECTION_DAYS) null else today.plusDays(daysNeeded)
        }

        val pace = when {
            projected == null -> GoalPace.STEADY
            targetDate == null -> GoalPace.ON_TRACK
            !projected.isAfter(targetDate.minusDays(PACE_SLACK_DAYS)) -> GoalPace.AHEAD
            !projected.isAfter(targetDate.plusDays(PACE_SLACK_DAYS)) -> GoalPace.ON_TRACK
            else -> GoalPace.BEHIND
        }

        return GoalProgress(
            goal = goal,
            currentBestKg = current,
            fraction = fraction,
            pace = pace,
            projectedDateIso = projected?.toString(),
            trendKgPerWeek = trendPerWeek,
            neededKgPerWeek = neededPerWeek,
            sessionsCounted = window.size,
            achievedDateIso = null
        )
    }

    /** Goals in the order the card shows them: open ones by finish line, then reached ones. */
    fun ordered(progress: List<GoalProgress>): List<GoalProgress> =
        progress.sortedWith(
            compareBy<GoalProgress> { it.pace == GoalPace.ACHIEVED }
                .thenBy { it.goal.targetDateIso ?: "9999-12-31" }
                .thenByDescending { it.fraction }
        )

    private fun fractionOf(start: Double?, current: Double?, target: Double, achieved: Boolean): Float {
        if (achieved) return 1f
        if (current == null) return 0f
        // A start at or above the target (she set an easy goal) counts from zero instead.
        val from = start?.takeIf { it < target - EPSILON } ?: 0.0
        return ((current - from) / (target - from)).toFloat().coerceIn(0f, 0.99f)
    }

    private fun theilSenSlope(points: List<Pair<Double, Double>>): Double? {
        val slopes = ArrayList<Double>()
        for (i in points.indices) {
            for (j in i + 1 until points.size) {
                val dx = points[j].first - points[i].first
                if (dx > 0.0) slopes += (points[j].second - points[i].second) / dx
            }
        }
        return if (slopes.isEmpty()) null else median(slopes)
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2.0
    }

    private fun round2(value: Double): Double = floor(value * 100.0 + 0.5) / 100.0

    private const val EPSILON = 0.01
}
