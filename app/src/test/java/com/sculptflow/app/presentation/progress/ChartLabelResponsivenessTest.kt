package com.sculptflow.app.presentation.progress

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChartLabelResponsivenessTest {

    @Test
    fun `shows every label when width easily fits all labels`() {
        val labels = listOf("Nov 16", "Nov 23", "Nov 30", "Dec 7", "Dec 14", "Dec 21")
        val shown = computeVisibleChartLabelIndices(
            labels = labels,
            availableWidthPx = 600,
            gapBetweenBarsPx = 8,
            minLabelGapPx = 6,
            measureWidthPx = { 60 }
        )
        assertEquals(setOf(0, 1, 2, 3, 4, 5), shown)
    }

    @Test
    fun `thins intermediate labels at large font scale while keeping first and last`() {
        val labels = listOf("Nov 16", "Nov 23", "Nov 30", "Dec 7", "Dec 14", "Dec 21")
        val shown = computeVisibleChartLabelIndices(
            labels = labels,
            availableWidthPx = 320,
            gapBetweenBarsPx = 8,
            minLabelGapPx = 8,
            measureWidthPx = { 80 } // ~1.5x font scale
        )
        assertTrue(0 in shown)
        assertTrue(5 in shown)
        assertTrue(shown.size in 2..4)
    }

    @Test
    fun `handles empty, single, and ultra-narrow states cleanly`() {
        assertEquals(emptySet<Int>(), computeVisibleChartLabelIndices(emptyList(), 300, 8, 6) { 40 })
        assertEquals(setOf(0), computeVisibleChartLabelIndices(listOf("Dec 21"), 300, 8, 6) { 40 })
        val tiny = computeVisibleChartLabelIndices(
            labels = listOf("Nov 16", "Dec 21"),
            availableWidthPx = 80,
            gapBetweenBarsPx = 8,
            minLabelGapPx = 6,
            measureWidthPx = { 90 }
        )
        assertEquals(setOf(0), tiny)
    }
}
