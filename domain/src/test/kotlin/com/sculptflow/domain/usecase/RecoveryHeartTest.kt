package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyActivity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class RecoveryHeartTest {
    private val today = LocalDate.of(2026, 12, 25)

    private fun week(resting: List<Int?>, hrv: List<Int?>) = (0..6).map { i ->
        DailyActivity(
            dateIso = today.minusDays((6 - i).toLong()).toString(),
            sleepMinutes = 7 * 60 + 30,
            restingHeartRateBpm = resting[i],
            hrvMs = hrv[i]
        )
    }

    @Test
    fun `usual heart gives the numbers and no note`() {
        val s = RecoverySummarizer.summarize(week(listOf(60, 61, 59, 60, 62, 60, 61), listOf(50, 52, 48, 51, 49, 50, 50)), today)
        assertEquals(61, s.restingHeartRateToday)
        assertEquals(60, s.restingHeartRateAverage)
        assertEquals(50, s.hrvToday)
        assertEquals(50, s.hrvAverage)
        assertTrue(s.hasHeartData)
        assertNull(s.note)
    }

    @Test
    fun `a high resting heart rate or low HRV gets the soft note`() {
        val high = RecoverySummarizer.summarize(week(listOf(60, 61, 59, 60, 62, 60, 68), List(7) { null }), today)
        assertTrue(high.note!!.contains("heart"))
        val lowHrv = RecoverySummarizer.summarize(week(List(7) { null }, listOf(50, 52, 48, 51, 49, 50, 35)), today)
        assertTrue(lowHrv.note!!.contains("heart"))
    }

    @Test
    fun `fewer than three earlier days says nothing about usual`() {
        val s = RecoverySummarizer.summarize(week(listOf(null, null, null, null, 60, 61, 70), List(7) { null }), today)
        assertEquals(70, s.restingHeartRateToday)
        assertNull(s.restingHeartRateAverage)
        assertNull(s.note)
    }

    @Test
    fun `no heart data keeps the card as it was`() {
        val s = RecoverySummarizer.summarize(week(List(7) { null }, List(7) { null }), today)
        assertFalse(s.hasHeartData)
    }
}
