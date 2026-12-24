package com.sculptflow.app.platform.health

import android.content.Context
import com.sculptflow.app.data.repository.CycleRepositoryImpl
import com.sculptflow.domain.model.PeriodStartSource
import com.sculptflow.domain.repository.CycleRepository
import com.sculptflow.domain.repository.ExternalCycleSource
import com.sculptflow.domain.usecase.PeriodStartMerger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

enum class CycleSyncStatus { OFF, NOT_INSTALLED, NEEDS_PERMISSION, ON }

/** @property foundDates how many period starts the last read found, or null before the first read. */
data class CycleSyncState(
    val status: CycleSyncStatus = CycleSyncStatus.OFF,
    val lastSyncedAtEpochMs: Long = 0L,
    val foundDates: Int? = null
)

/**
 * Copies period starts from Health Connect (where Flo can share them) into her private cycle data,
 * so she doesn't log them twice. Off until she turns it on inside cycle-aware training, and only
 * ever reads. Its switch lives in the same private file as the other cycle settings, so it is left
 * out of Android backup and "Delete all cycle data" clears it too.
 */
class CycleSyncManager(
    context: Context,
    private val cycleRepository: CycleRepository,
    private val source: ExternalCycleSource
) {
    private val prefs =
        context.applicationContext.getSharedPreferences(CycleRepositoryImpl.PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Mutex()
    private val _state = MutableStateFlow(CycleSyncState())
    val state: StateFlow<CycleSyncState> = _state.asStateFlow()

    val isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (!enabled) _state.value = CycleSyncState()
    }

    /** Safe to call on every return to the app. Does nothing while cycle-aware training or the sync is off. */
    suspend fun sync(today: LocalDate = LocalDate.now()) = lock.withLock {
        val lastSynced = prefs.getLong(KEY_LAST_SYNCED, 0L)
        val status = when {
            !isEnabled || !cycleRepository.currentSettings().enabled -> CycleSyncStatus.OFF
            !source.isAvailable() -> CycleSyncStatus.NOT_INSTALLED
            !source.hasAccess() -> CycleSyncStatus.NEEDS_PERMISSION
            else -> CycleSyncStatus.ON
        }
        if (status != CycleSyncStatus.ON) {
            _state.value = CycleSyncState(status, lastSynced)
            return@withLock
        }
        val found = runCatching { source.readPeriodStarts(today.minusDays(DAYS_BACK), today) }.getOrNull()
        // A failed read keeps the older sync time on screen, so it never claims to be fresh.
        if (found == null) {
            _state.value = CycleSyncState(status, lastSynced, _state.value.foundDates)
            return@withLock
        }
        // She may have switched it off or deleted everything while Health Connect was answering.
        if (!isEnabled || !cycleRepository.currentSettings().enabled) return@withLock
        val changes = PeriodStartMerger.merge(
            existing = cycleRepository.getPeriodStartsOnce(),
            incoming = found,
            removedByHer = cycleRepository.removedSyncedStarts()
        )
        cycleRepository.applySync(changes, PeriodStartSource.HEALTH_CONNECT)
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_SYNCED, now).apply()
        _state.value = CycleSyncState(status, now, found.size)
    }

    private companion object {
        const val KEY_ENABLED = "cycle_sync_enabled"
        const val KEY_LAST_SYNCED = "cycle_sync_last_ms"
        const val DAYS_BACK = 400L
    }
}
