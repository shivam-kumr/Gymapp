package com.sculptflow.domain.model

import com.sculptflow.domain.usecase.bodyFatChangeLabel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BodyFatHistoryTest {
    private fun entry(day: String, waist: Double? = null, hip: Double? = null, neck: Double? = null) =
        BodyMetricEntry(id = day, dateIso = day, waistCm = waist, hipGlutesCm = hip, neckCm = neck)

    @Test
    fun `navy estimate needs all four numbers`() {
        assertNull(navyBodyFatPercent(163.0, 70.0, 96.0, null))
        assertNull(navyBodyFatPercent(null, 70.0, 96.0, 32.0))
        val bf = navyBodyFatPercent(163.0, 70.0, 96.0, 32.0)!!
        // 163.205*log10(134/2.54) - 97.684*log10(163/2.54) - 78.387, to one decimal.
        assertEquals(26.1, bf)
    }

    @Test
    fun `history carries a skipped measurement forward and starts once all three exist`() {
        val entries = listOf(
            entry("2026-11-01", waist = 72.0),
            entry("2026-11-08", waist = 71.0, hip = 97.0, neck = 32.0),
            entry("2026-11-15", waist = 70.0),
            entry("2026-11-20") // weight-only day: no new point
        )
        val history = bodyFatHistory(entries, 163.0)
        assertEquals(listOf("2026-11-08", "2026-11-15"), history.map { it.dateIso })
        assertEquals(navyBodyFatPercent(163.0, 70.0, 97.0, 32.0), history.last().value)
    }

    @Test
    fun `no height means no history`() {
        assertEquals(emptyList<BodyMetricPoint>(), bodyFatHistory(listOf(entry("2026-11-08", 71.0, 97.0, 32.0)), null))
    }

    @Test
    fun `change label reads like the card`() {
        val down = listOf(BodyMetricPoint("2026-11-12", 28.4), BodyMetricPoint("2026-12-20", 27.2))
        assertEquals("\u22121.2% since 12 Nov", bodyFatChangeLabel(down))
        val up = listOf(BodyMetricPoint("2026-11-12", 27.0), BodyMetricPoint("2026-12-20", 27.5))
        assertEquals("+0.5% since 12 Nov", bodyFatChangeLabel(up))
        assertEquals("No change since 12 Nov", bodyFatChangeLabel(listOf(up[0], up[0])))
        assertNull(bodyFatChangeLabel(listOf(up[0])))
    }
}
