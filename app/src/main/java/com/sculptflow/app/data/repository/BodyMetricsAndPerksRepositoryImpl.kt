package com.sculptflow.app.data.repository

import com.sculptflow.app.data.local.BodyMetricEntity
import com.sculptflow.app.data.local.BoyfriendPerkEntity
import com.sculptflow.app.data.local.WorkoutDao
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.repository.BodyMetricsRepository
import com.sculptflow.domain.repository.PerksRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class BodyMetricsRepositoryImpl(
    private val dao: WorkoutDao
) : BodyMetricsRepository {
    override fun observeAllMetrics(): Flow<List<BodyMetricEntry>> =
        dao.observeAllBodyMetrics().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllMetricsOnce(): List<BodyMetricEntry> =
        dao.getAllBodyMetricsOnce().map { it.toDomain() }

    override suspend fun upsertMetric(entry: BodyMetricEntry) {
        dao.upsertBodyMetric(entry.toEntity())
    }

    override suspend fun deleteMetric(id: String) {
        dao.deleteBodyMetric(id)
    }
}

class PerksRepositoryImpl(
    private val dao: WorkoutDao
) : PerksRepository {
    override fun observePerkRecords(): Flow<List<PerkRecord>> =
        dao.observeAllPerks().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllPerkRecordsOnce(): List<PerkRecord> =
        dao.getAllPerksOnce().map { it.toDomain() }

    override suspend fun ensureUnlocked(perkId: String, unlockedDateIso: String) {
        val current = dao.getPerkById(perkId)
        if (current == null) {
            dao.upsertPerk(
                BoyfriendPerkEntity(
                    perkId = perkId,
                    unlockedDateIso = unlockedDateIso,
                    isScratched = false,
                    isClaimed = false
                )
            )
        } else if (current.unlockedDateIso == null) {
            dao.upsertPerk(current.copy(unlockedDateIso = unlockedDateIso))
        }
    }

    override suspend fun forgetUnopenedUnlock(perkId: String) {
        val current = dao.getPerkById(perkId) ?: return
        if (current.unlockedDateIso != null && !current.isScratched && !current.isClaimed) {
            dao.upsertPerk(current.copy(unlockedDateIso = null))
        }
    }

    override suspend fun markScratched(perkId: String) {
        val current = dao.getPerkById(perkId) ?: BoyfriendPerkEntity(perkId = perkId)
        dao.upsertPerk(current.copy(isScratched = true))
    }

    override suspend fun toggleClaimed(perkId: String) {
        val current = dao.getPerkById(perkId) ?: BoyfriendPerkEntity(perkId = perkId, isScratched = true)
        val claimed = !current.isClaimed
        dao.upsertPerk(
            current.copy(
                isScratched = true,
                isClaimed = claimed,
                claimedDateIso = if (claimed) LocalDate.now().toString() else null
            )
        )
    }

    override suspend fun updatePerkCustomization(
        perkId: String,
        title: String?,
        subtitle: String?
    ) {
        val current = dao.getPerkById(perkId) ?: BoyfriendPerkEntity(perkId = perkId)
        dao.upsertPerk(
            current.copy(
                customTitle = title?.trim()?.takeIf { it.isNotEmpty() },
                customSubtitle = subtitle?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }
}

internal fun BodyMetricEntity.toDomain(): BodyMetricEntry = BodyMetricEntry(
    id = id,
    dateIso = dateIso,
    weightKg = weightKg,
    waistCm = waistCm,
    hipGlutesCm = hipGlutesCm,
    thighCm = thighCm,
    armCm = armCm,
    neckCm = neckCm,
    notes = notes,
    loggedAtEpochMs = loggedAtEpochMs,
    photoUri = photoUri
)

internal fun BodyMetricEntry.toEntity(): BodyMetricEntity = BodyMetricEntity(
    id = id,
    dateIso = dateIso,
    weightKg = weightKg,
    waistCm = waistCm,
    hipGlutesCm = hipGlutesCm,
    thighCm = thighCm,
    armCm = armCm,
    neckCm = neckCm,
    notes = notes,
    loggedAtEpochMs = loggedAtEpochMs,
    photoUri = photoUri
)

internal fun BoyfriendPerkEntity.toDomain(): PerkRecord = PerkRecord(
    perkId = perkId,
    customTitle = customTitle,
    customSubtitle = customSubtitle,
    unlockedDateIso = unlockedDateIso,
    isScratched = isScratched,
    isClaimed = isClaimed,
    claimedDateIso = claimedDateIso
)

internal fun PerkRecord.toEntity(): BoyfriendPerkEntity = BoyfriendPerkEntity(
    perkId = perkId,
    customTitle = customTitle,
    customSubtitle = customSubtitle,
    unlockedDateIso = unlockedDateIso,
    isScratched = isScratched,
    isClaimed = isClaimed,
    claimedDateIso = claimedDateIso
)
