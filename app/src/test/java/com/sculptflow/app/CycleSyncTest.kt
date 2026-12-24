package com.sculptflow.app

import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.platform.health.CycleSyncManager
import com.sculptflow.app.platform.health.CycleSyncStatus
import com.sculptflow.domain.model.PeriodStartSource
import com.sculptflow.domain.repository.ExternalCycleSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class CycleSyncTest {
    private class FakeHealth : ExternalCycleSource {
        var access = true
        var fails = false
        var starts = listOf<LocalDate>()
        var reads = 0
        override fun isAvailable() = true
        override suspend fun hasAccess() = access
        override suspend fun readPeriodStarts(since: LocalDate, today: LocalDate): List<LocalDate> {
            reads++
            check(!fails) { "read failed" }
            return starts
        }
    }

    private val today = LocalDate.parse("2026-12-24")

    @Test
    fun syncsOnlyWhenSheTurnedItOnAndRespectsWhatSheRemoved() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<SculptFlowApp>()
        val repo = app.container.cycleRepository
        val health = FakeHealth().apply { starts = listOf("2026-10-30", "2026-11-27").map(LocalDate::parse) }
        val sync = CycleSyncManager(app, repo, health)
        suspend fun saved() = repo.getPeriodStartsOnce().map { it.dateIso to it.source }

        // Sync on but cycle-aware training off, and the other way round: nothing is read.
        sync.setEnabled(true)
        sync.sync(today)
        sync.setEnabled(false)
        repo.setEnabled(true)
        sync.sync(today)
        assertEquals(0, health.reads)
        assertEquals(CycleSyncStatus.OFF, sync.state.value.status)

        sync.setEnabled(true)
        sync.sync(today)
        assertEquals(
            listOf("2026-11-27" to PeriodStartSource.HEALTH_CONNECT, "2026-10-30" to PeriodStartSource.HEALTH_CONNECT),
            saved()
        )
        assertEquals(2, sync.state.value.foundDates)
        val syncedAt = sync.state.value.lastSyncedAtEpochMs
        assertTrue(syncedAt > 0)

        repo.deletePeriodStart("2026-10-30")
        sync.sync(today)
        assertEquals(listOf("2026-11-27"), saved().map { it.first })

        // Logging that period herself brings it back as her own.
        repo.logPeriodStart("2026-10-31")
        sync.sync(today)
        assertEquals("2026-10-31" to PeriodStartSource.MANUAL, saved().last())
        assertEquals(2, saved().size)

        health.fails = true
        val before = sync.state.value.lastSyncedAtEpochMs
        sync.sync(today)
        assertEquals("a failed read never looks fresh", before, sync.state.value.lastSyncedAtEpochMs)
        assertEquals(2, saved().size)

        health.access = false
        sync.sync(today)
        assertEquals(CycleSyncStatus.NEEDS_PERMISSION, sync.state.value.status)
        assertEquals(2, saved().size)

        repo.deleteAllCycleData()
        assertFalse(sync.isEnabled)
        assertTrue(repo.removedSyncedStarts().isEmpty())
        health.access = true
        health.fails = false
        sync.sync(today)
        assertTrue(saved().isEmpty())
    }
}
