package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.CycleDayBucket
import com.sculptflow.domain.model.CycleDayNote
import com.sculptflow.domain.model.CycleEstimate
import com.sculptflow.domain.model.CyclePattern
import com.sculptflow.domain.model.CyclePhase
import com.sculptflow.domain.model.PeriodStart
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Estimates the cycle phase only from the period starts she logged. No population averages are
 * presented as facts about her: until two starts exist the length falls back to 28 days and the
 * estimate says so ([CycleEstimate.lengthIsPersonal] = false).
 */
object CyclePhaseEstimator {
    const val DEFAULT_CYCLE_LENGTH = 28
    const val MIN_PLAUSIBLE_LENGTH = 21
    const val MAX_PLAUSIBLE_LENGTH = 45
    private const val LENGTHS_CONSIDERED = 6
    private const val PERIOD_DAYS = 5
    private const val STALE_GRACE_DAYS = 10

    /** Distinct, valid start dates on or before [today], oldest first. */
    fun sortedStarts(starts: List<PeriodStart>, today: LocalDate): List<LocalDate> =
        starts.mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .distinct()
            .sorted()

    /** Gaps between consecutive starts that look like real cycles (21 to 45 days). */
    fun plausibleCycleLengths(sortedStarts: List<LocalDate>): List<Int> =
        sortedStarts.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }
            .filter { it in MIN_PLAUSIBLE_LENGTH..MAX_PLAUSIBLE_LENGTH }

    fun personalCycleLength(sortedStarts: List<LocalDate>): Int? {
        val lengths = plausibleCycleLengths(sortedStarts).takeLast(LENGTHS_CONSIDERED)
        if (lengths.isEmpty()) return null
        val sorted = lengths.sorted()
        val mid = sorted.size / 2
        val median = if (sorted.size % 2 == 1) sorted[mid].toDouble() else (sorted[mid - 1] + sorted[mid]) / 2.0
        return median.roundToInt()
    }

    fun estimate(starts: List<PeriodStart>, today: LocalDate): CycleEstimate? {
        val sorted = sortedStarts(starts, today)
        val last = sorted.lastOrNull() ?: return null
        val personal = personalCycleLength(sorted)
        val length = personal ?: DEFAULT_CYCLE_LENGTH
        val cycleDay = ChronoUnit.DAYS.between(last, today).toInt() + 1
        return CycleEstimate(
            todayIso = today.toString(),
            lastStartIso = last.toString(),
            cycleDay = cycleDay,
            cycleLengthDays = length,
            lengthIsPersonal = personal != null,
            phase = phaseFor(cycleDay, length),
            daysUntilNextPeriod = length - cycleDay + 1,
            loggedStarts = sorted.size,
            isStale = cycleDay > length + STALE_GRACE_DAYS
        )
    }

    fun phaseFor(cycleDay: Int, cycleLength: Int): CyclePhase {
        // Ovulation is commonly about 14 days before the next period; clamp so very short cycles
        // still keep the period window separate.
        val ovulationDay = (cycleLength - 14).coerceAtLeast(PERIOD_DAYS + 2)
        return when {
            cycleDay <= PERIOD_DAYS -> CyclePhase.MENSTRUAL
            cycleDay < ovulationDay - 1 -> CyclePhase.FOLLICULAR
            cycleDay <= ovulationDay + 1 -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
    }

    /** Cycle day (1-based) for any date, using the latest logged start on or before it. */
    fun cycleDayOn(date: LocalDate, sortedStarts: List<LocalDate>): Int? {
        val start = sortedStarts.lastOrNull { !it.isAfter(date) } ?: return null
        val day = ChronoUnit.DAYS.between(start, date).toInt() + 1
        return day.takeIf { it in 1..MAX_PLAUSIBLE_LENGTH }
    }

    /**
     * Days many people find lower-energy: the first three days of a period and the three days
     * before the next one is expected. Used only until her own pattern is ready.
     */
    fun isGenerallyHarderDay(estimate: CycleEstimate): Boolean =
        estimate.cycleDay in 1..3 || estimate.daysUntilNextPeriod in 1..3

    /**
     * The soft note for today, or null. Her own pattern wins once it is ready: if her data shows no
     * dip around today, no note is shown, even on a "typical" harder day.
     */
    fun noteFor(estimate: CycleEstimate?, pattern: CyclePattern?): CycleDayNote? {
        if (estimate == null || estimate.isStale) return null
        if (pattern != null && pattern.isReady) {
            val bucket = CycleDayBucket.of(estimate.cycleDay) ?: return null
            if (bucket !in pattern.harderBuckets) return null
            return CycleDayNote(
                isPersonal = true,
                title = "Go by feel today",
                message = "Around this point in your cycle your numbers often dip a little. " +
                    "Today's targets can flex: mark a lift Hard and the rest of its sets ease off."
            )
        }
        if (!isGenerallyHarderDay(estimate)) return null
        return CycleDayNote(
            isPersonal = false,
            title = "Go by feel today",
            message = "Lower energy is normal around now for a lot of people. " +
                "Today's targets can flex: if a lift feels hard, mark it Hard and the rest of its sets ease off."
        )
    }
}
