package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.PeriodStartSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PeriodStartSyncTest {
    private fun d(iso: String) = LocalDate.parse(iso)
    private fun days(from: String, count: Long) = (0 until count).map { d(from).plusDays(it) }
    private fun manual(iso: String) = PeriodStart(iso, PeriodStartSource.MANUAL)
    private fun synced(iso: String) = PeriodStart(iso, PeriodStartSource.HEALTH_CONNECT)

    private val since = d("2026-01-01")
    private val today = d("2026-12-24")

    @Test
    fun `each run of period days gives one start`() {
        val marked = days("2026-10-02", 5) + days("2026-10-30", 4) + days("2026-11-27", 6)
        assertEquals(
            listOf(d("2026-10-02"), d("2026-10-30"), d("2026-11-27")),
            PeriodStartDeriver.deriveStarts(marked.shuffled() + marked, since, today)
        )
    }

    @Test
    fun `skipped days and spotting soon after stay in the same period`() {
        val marked = listOf(d("2026-10-02"), d("2026-10-04"), d("2026-10-07"), d("2026-10-15"))
        assertEquals(listOf(d("2026-10-02")), PeriodStartDeriver.deriveStarts(marked, since, today))
    }

    @Test
    fun `a short 21 day cycle with a long period is still two periods`() {
        val marked = days("2026-10-01", 8) + days("2026-10-22", 8)
        assertEquals(listOf(d("2026-10-01"), d("2026-10-22")), PeriodStartDeriver.deriveStarts(marked, since, today))
    }

    @Test
    fun `predicted days ahead are ignored and nothing gives nothing`() {
        assertEquals(emptyList<LocalDate>(), PeriodStartDeriver.deriveStarts(days("2026-12-26", 5), since, today))
        assertEquals(emptyList<LocalDate>(), PeriodStartDeriver.deriveStarts(emptyList(), since, today))
    }

    @Test
    fun `a period cut off by the oldest readable day gets no made-up start`() {
        val marked = days("2026-01-01", 3) + days("2026-01-29", 5)
        assertEquals(listOf(d("2026-01-29")), PeriodStartDeriver.deriveStarts(marked, since, today))
    }

    @Test
    fun `new starts are added and a second sync changes nothing`() {
        val incoming = listOf(d("2026-10-02"), d("2026-10-30"))
        assertEquals(
            PeriodSyncChanges(listOf("2026-10-02", "2026-10-30"), emptyList()),
            PeriodStartMerger.merge(emptyList(), incoming, emptySet())
        )
        assertEquals(
            PeriodSyncChanges(emptyList(), emptyList()),
            PeriodStartMerger.merge(listOf(synced("2026-10-02"), synced("2026-10-30")), incoming, emptySet())
        )
    }

    @Test
    fun `her own date wins over a synced one for the same period`() {
        assertEquals(
            PeriodSyncChanges(listOf("2026-10-30"), listOf("2026-10-03")),
            PeriodStartMerger.merge(
                listOf(manual("2026-10-01"), synced("2026-10-03")),
                listOf(d("2026-10-03"), d("2026-10-30")),
                emptySet()
            )
        )
    }

    @Test
    fun `a start she removed stays removed, others still come in`() {
        assertEquals(
            PeriodSyncChanges(listOf("2026-10-30"), emptyList()),
            PeriodStartMerger.merge(emptyList(), listOf(d("2026-10-02"), d("2026-10-30")), setOf("2026-10-02"))
        )
    }

    @Test
    fun `a date corrected in Flo moves, and an empty answer removes nothing`() {
        assertEquals(
            PeriodSyncChanges(listOf("2026-10-04"), listOf("2026-10-02")),
            PeriodStartMerger.merge(listOf(synced("2026-10-02")), listOf(d("2026-10-04")), emptySet())
        )
        assertEquals(
            PeriodSyncChanges(emptyList(), emptyList()),
            PeriodStartMerger.merge(listOf(synced("2026-10-02")), emptyList(), emptySet())
        )
    }
}
