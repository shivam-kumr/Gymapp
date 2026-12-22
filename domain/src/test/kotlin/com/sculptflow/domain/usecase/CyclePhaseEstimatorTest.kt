package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.CycleBucketStat
import com.sculptflow.domain.model.CycleDayBucket
import com.sculptflow.domain.model.CyclePattern
import com.sculptflow.domain.model.CyclePhase
import com.sculptflow.domain.model.PeriodStart
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class CyclePhaseEstimatorTest {

    private fun starts(vararg iso: String) = iso.map { PeriodStart(dateIso = it) }

    @Test
    fun `no logged start gives no estimate`() {
        assertNull(CyclePhaseEstimator.estimate(emptyList(), LocalDate.parse("2026-12-22")))
    }

    @Test
    fun `starts in the future are ignored`() {
        assertNull(CyclePhaseEstimator.estimate(starts("2026-12-30"), LocalDate.parse("2026-12-22")))
    }

    @Test
    fun `one start falls back to 28 days and says it is not personal yet`() {
        val estimate = CyclePhaseEstimator.estimate(starts("2026-12-20"), LocalDate.parse("2026-12-22"))!!
        assertEquals(3, estimate.cycleDay)
        assertEquals(28, estimate.cycleLengthDays)
        assertFalse(estimate.lengthIsPersonal)
        assertEquals(CyclePhase.MENSTRUAL, estimate.phase)
        assertEquals(26, estimate.daysUntilNextPeriod)
    }

    @Test
    fun `cycle length is the median of her own plausible cycles`() {
        // Gaps: 30, 32, 29 and one 60-day gap that is probably a missed log (ignored).
        val estimate = CyclePhaseEstimator.estimate(
            starts("2026-06-01", "2026-07-31", "2026-08-30", "2026-10-01", "2026-10-30"),
            LocalDate.parse("2026-11-10")
        )!!
        assertTrue(estimate.lengthIsPersonal)
        assertEquals(30, estimate.cycleLengthDays)
        assertEquals(12, estimate.cycleDay)
        assertEquals(5, estimate.loggedStarts)
    }

    @Test
    fun `duplicate dates are counted once`() {
        val estimate = CyclePhaseEstimator.estimate(
            starts("2026-11-01", "2026-11-01", "2026-11-29"),
            LocalDate.parse("2026-12-01")
        )!!
        assertEquals(2, estimate.loggedStarts)
        assertEquals(28, estimate.cycleLengthDays)
        assertTrue(estimate.lengthIsPersonal)
    }

    @Test
    fun `phase boundaries for a 28 day cycle`() {
        assertEquals(CyclePhase.MENSTRUAL, CyclePhaseEstimator.phaseFor(1, 28))
        assertEquals(CyclePhase.MENSTRUAL, CyclePhaseEstimator.phaseFor(5, 28))
        assertEquals(CyclePhase.FOLLICULAR, CyclePhaseEstimator.phaseFor(6, 28))
        assertEquals(CyclePhase.FOLLICULAR, CyclePhaseEstimator.phaseFor(12, 28))
        assertEquals(CyclePhase.OVULATORY, CyclePhaseEstimator.phaseFor(13, 28))
        assertEquals(CyclePhase.OVULATORY, CyclePhaseEstimator.phaseFor(15, 28))
        assertEquals(CyclePhase.LUTEAL, CyclePhaseEstimator.phaseFor(16, 28))
        assertEquals(CyclePhase.LUTEAL, CyclePhaseEstimator.phaseFor(28, 28))
    }

    @Test
    fun `a very old last start is marked stale and gets no note`() {
        val estimate = CyclePhaseEstimator.estimate(starts("2026-10-01"), LocalDate.parse("2026-12-22"))!!
        assertTrue(estimate.isStale)
        assertNull(CyclePhaseEstimator.noteFor(estimate, pattern = null))
    }

    @Test
    fun `general note shows on early period days and just before the next period only`() {
        val today = LocalDate.parse("2026-12-22")
        val day2 = CyclePhaseEstimator.estimate(starts("2026-12-21"), today)
        val day10 = CyclePhaseEstimator.estimate(starts("2026-12-13"), today)
        val day27 = CyclePhaseEstimator.estimate(starts("2026-11-26"), today)

        val note = CyclePhaseEstimator.noteFor(day2, pattern = null)
        assertNotNull(note)
        assertFalse(note!!.isPersonal)
        assertFalse(note.message.contains("weaker", ignoreCase = true))
        assertNull(CyclePhaseEstimator.noteFor(day10, pattern = null))
        assertNotNull(CyclePhaseEstimator.noteFor(day27, pattern = null))
    }

    @Test
    fun `her own pattern overrides the general window`() {
        val today = LocalDate.parse("2026-12-22")
        val day2 = CyclePhaseEstimator.estimate(starts("2026-12-21"), today)
        val day10 = CyclePhaseEstimator.estimate(starts("2026-12-13"), today)
        val pattern = readyPattern(harder = setOf(CycleDayBucket.DAYS_8_13))

        // Day 2 is a "typical" harder day, but her data shows no dip there: no note.
        assertNull(CyclePhaseEstimator.noteFor(day2, pattern))
        val personal = CyclePhaseEstimator.noteFor(day10, pattern)
        assertNotNull(personal)
        assertTrue(personal!!.isPersonal)
    }

    @Test
    fun `cycle day for a past date uses the start before it`() {
        val sorted = CyclePhaseEstimator.sortedStarts(starts("2026-11-01", "2026-11-29"), LocalDate.parse("2026-12-22"))
        assertEquals(10, CyclePhaseEstimator.cycleDayOn(LocalDate.parse("2026-11-10"), sorted))
        assertEquals(1, CyclePhaseEstimator.cycleDayOn(LocalDate.parse("2026-11-29"), sorted))
        assertNull(CyclePhaseEstimator.cycleDayOn(LocalDate.parse("2026-10-20"), sorted))
    }

    private fun readyPattern(harder: Set<CycleDayBucket>) = CyclePattern(
        completedCycles = 3,
        sessionsAnalyzed = 12,
        buckets = CycleDayBucket.entries.map { CycleBucketStat(it, 3, 0.0, null, 0) },
        isReady = true,
        headline = "",
        detail = "",
        harderBuckets = harder
    )
}
