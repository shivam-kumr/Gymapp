package com.sculptflow.app.data.repository

import android.content.Context
import com.sculptflow.app.data.local.CycleDao
import com.sculptflow.app.data.local.PeriodStartEntity
import com.sculptflow.domain.model.CycleSettings
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.PeriodStartSource
import com.sculptflow.domain.repository.CycleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

/**
 * Settings sit in their own preferences file ([PREFS_NAME]) and period starts in their own
 * database, both excluded from Android backup, so nothing about her cycle leaves the phone unless
 * she exports a backup with "Include cycle data" switched on.
 */
class CycleRepositoryImpl(
    context: Context,
    private val dao: CycleDao
) : CycleRepository {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val settings = MutableStateFlow(readSettings())

    private fun readSettings() = CycleSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        includeInBackup = prefs.getBoolean(KEY_INCLUDE_IN_BACKUP, false)
    )

    override fun observeSettings(): Flow<CycleSettings> = settings.asStateFlow()

    override fun currentSettings(): CycleSettings = settings.value

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        settings.value = settings.value.copy(enabled = enabled)
    }

    override fun setIncludeInBackup(include: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_IN_BACKUP, include).apply()
        settings.value = settings.value.copy(includeInBackup = include)
    }

    override fun observePeriodStarts(): Flow<List<PeriodStart>> =
        dao.observePeriodStarts().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getPeriodStartsOnce(): List<PeriodStart> =
        dao.getPeriodStartsOnce().map { it.toDomain() }

    override suspend fun logPeriodStart(dateIso: String, source: PeriodStartSource) {
        dao.upsertPeriodStart(
            PeriodStartEntity(
                dateIso = dateIso,
                source = source.name,
                loggedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deletePeriodStart(dateIso: String) {
        dao.deletePeriodStart(dateIso)
    }

    override suspend fun replaceAllPeriodStarts(starts: List<PeriodStart>) {
        dao.replaceAllPeriodStarts(
            starts.distinctBy { it.dateIso }.map { start ->
                PeriodStartEntity(
                    dateIso = start.dateIso,
                    source = start.source.name,
                    loggedAtEpochMs = start.loggedAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
            }
        )
    }

    override suspend fun deleteAllCycleData() {
        dao.clearAllPeriodStarts()
        prefs.edit().clear().apply()
        settings.value = CycleSettings()
    }

    private fun PeriodStartEntity.toDomain() = PeriodStart(
        dateIso = dateIso,
        source = PeriodStartSource.fromStorage(source),
        loggedAtEpochMs = loggedAtEpochMs
    )

    companion object {
        /** Must match the exclusions in the backup rule files. */
        const val PREFS_NAME = "sculpt_cycle_private"
        private const val KEY_ENABLED = "cycle_aware_enabled"
        private const val KEY_INCLUDE_IN_BACKUP = "cycle_include_in_backup"
    }
}
