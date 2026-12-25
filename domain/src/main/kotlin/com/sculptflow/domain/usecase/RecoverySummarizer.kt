package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyActivity
import com.sculptflow.domain.model.RecoverySummary
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Builds the recovery card from a week of steps and sleep. Pure, so it is easy to test. */
object RecoverySummarizer {
    /** A night this much shorter than her own average (and under 6 h) gets the soft note. */
    private const val SHORT_NIGHT_MINUTES = 6 * 60
    private const val SHORT_VS_AVERAGE_MINUTES = 60
    /** Resting heart rate this many beats over her usual, or HRV under this share of it, gets the soft note. */
    private const val HIGH_RESTING_BPM = 5
    private const val LOW_HRV_SHARE = 0.8

    fun summarize(days: List<DailyActivity>, today: LocalDate): RecoverySummary {
        val byDate = days.associateBy { it.dateIso }
        val week = (6 downTo 0).map { back ->
            val date = today.minusDays(back.toLong()).toString()
            byDate[date] ?: DailyActivity(dateIso = date)
        }
        val todayEntry = week.last()
        val yesterday = week[week.size - 2]
        val lastNight = todayEntry.sleepMinutes ?: yesterday.sleepMinutes

        // Averages leave out today: steps are still climbing, and last night is compared with the
        // nights before it.
        val pastDays = week.dropLast(1)
        val sleepValues = pastDays.mapNotNull { it.sleepMinutes }.filter { it > 0 }
        val stepValues = pastDays.mapNotNull { it.steps }.filter { it > 0 }

        val sleepAverage = sleepValues.takeIf { it.size >= 2 }?.average()?.roundToInt()
        val stepsAverage = stepValues.takeIf { it.size >= 2 }?.average()?.roundToLong()

        // Heart: this morning's value (or yesterday's, as a watch can save it late) against the
        // days before it. Needs three earlier days to say anything about "usual".
        val restingToday = todayEntry.restingHeartRateBpm ?: yesterday.restingHeartRateBpm
        val hrvToday = todayEntry.hrvMs ?: yesterday.hrvMs
        val heartPast = if (todayEntry.restingHeartRateBpm != null || todayEntry.hrvMs != null) pastDays else pastDays.dropLast(1)
        val restingAverage = heartPast.mapNotNull { it.restingHeartRateBpm }.takeIf { it.size >= 3 }?.average()?.roundToInt()
        val hrvAverage = heartPast.mapNotNull { it.hrvMs }.takeIf { it.size >= 3 }?.average()?.roundToInt()
        val heartWorkingHarder =
            (restingToday != null && restingAverage != null && restingToday - restingAverage >= HIGH_RESTING_BPM) ||
                (hrvToday != null && hrvAverage != null && hrvToday <= hrvAverage * LOW_HRV_SHARE)

        val note = if (
            lastNight != null &&
            lastNight < SHORT_NIGHT_MINUTES &&
            (sleepAverage == null || sleepAverage - lastNight >= SHORT_VS_AVERAGE_MINUTES)
        ) {
            "Short night. Go by feel today; it's fine to keep a set or two in reserve."
        } else if (heartWorkingHarder) {
            "Your heart is working a little harder than usual today. A lighter session is a fine choice."
        } else {
            null
        }

        return RecoverySummary(
            lastNightSleepMinutes = lastNight,
            sleepAverageMinutes = sleepAverage,
            stepsToday = todayEntry.steps,
            stepsAverage = stepsAverage,
            days = week,
            note = note,
            restingHeartRateToday = restingToday,
            restingHeartRateAverage = restingAverage,
            hrvToday = hrvToday,
            hrvAverage = hrvAverage
        )
    }

    /** "7 h 05 m", or "45 m" under an hour. */
    fun formatSleep(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (h == 0) "$m m" else "$h h ${m.toString().padStart(2, '0')} m"
    }

    /** "8,420" with a thin grouping, independent of locale so tests stay stable. */
    fun formatSteps(steps: Long): String =
        steps.toString().reversed().chunked(3).joinToString(",").reversed()
}
