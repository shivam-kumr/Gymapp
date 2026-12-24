package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.PeriodStartSource
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Works out when periods started from the days another app marked as period days. */
object PeriodStartDeriver {
    /** Bleeding days closer together than this belong to the same period. */
    const val MIN_GAP_DAYS = 10L

    /** A period already running this close to the oldest readable day may have started before it. */
    const val EDGE_DAYS = 3L

    /**
     * @param days every day marked as a period day, in any order.
     * @param since the oldest day that could be read. A period cut off there has no known start, so
     *   it is left out instead of being given a wrong one.
     */
    fun deriveStarts(days: Collection<LocalDate>, since: LocalDate, today: LocalDate): List<LocalDate> {
        val sorted = days.filter { !it.isAfter(today) }.distinct().sorted()
        val starts = sorted.filterIndexed { i, day ->
            i == 0 || ChronoUnit.DAYS.between(sorted[i - 1], day) > MIN_GAP_DAYS
        }
        return starts.filter { !it.isBefore(since.plusDays(EDGE_DAYS)) }
    }
}

/** What a sync changes in the saved period starts. */
data class PeriodSyncChanges(val add: List<String>, val remove: List<String>)

/**
 * Joins period starts from another app with the ones already saved, without ever doubling a period:
 * a date she logged herself wins, a start she removed stays removed, and a start corrected in the
 * other app moves. A start that disappears from the other app is kept, because an empty answer can
 * also mean the other app was unlinked.
 */
object PeriodStartMerger {
    /** Two starts this close are the same period (real cycles are at least 21 days apart). */
    const val SAME_PERIOD_DAYS = 10L

    fun samePeriod(a: LocalDate, b: LocalDate): Boolean = abs(ChronoUnit.DAYS.between(a, b)) <= SAME_PERIOD_DAYS

    fun merge(existing: List<PeriodStart>, incoming: List<LocalDate>, removedByHer: Set<String>): PeriodSyncChanges {
        val manual = existing.filter { it.source == PeriodStartSource.MANUAL }.mapNotNull { parse(it.dateIso) }
        val synced = existing.filter { it.source != PeriodStartSource.MANUAL }.mapNotNull { parse(it.dateIso) }
        val removed = removedByHer.mapNotNull(::parse)

        val wanted = incoming.distinct().filter { day ->
            manual.none { samePeriod(it, day) } && removed.none { samePeriod(it, day) }
        }
        val drop = synced.filter { old ->
            manual.any { samePeriod(it, old) } || (old !in wanted && wanted.any { samePeriod(it, old) })
        }
        return PeriodSyncChanges(
            add = wanted.filter { it !in synced }.map { it.toString() },
            remove = drop.map { it.toString() }
        )
    }

    private fun parse(iso: String): LocalDate? = runCatching { LocalDate.parse(iso) }.getOrNull()
}
