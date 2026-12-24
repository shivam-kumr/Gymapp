package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.repository.PerksRepository
import com.sculptflow.domain.repository.StrengthGoalRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ObserveBoyfriendPerksUseCase(
    private val workoutLogRepository: WorkoutLogRepository,
    private val goalRepository: StrengthGoalRepository,
    private val perksRepository: PerksRepository,
    private val ledger: PerkLedger
) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<List<BoyfriendPerk>> =
        combine(
            workoutLogRepository.observeAllLogs(),
            goalRepository.observeGoals(),
            perksRepository.observePerkRecords()
        ) { logs, goals, records -> ledger.build(logs, goals, records, today) }
            .flowOn(Dispatchers.Default)
}

class SyncBoyfriendPerksUseCase(
    private val workoutLogRepository: WorkoutLogRepository,
    private val goalRepository: StrengthGoalRepository,
    private val perksRepository: PerksRepository,
    private val ledger: PerkLedger
) {
    /**
     * Saves the date of every newly earned perk, so it stays hers whatever happens to the logs, and
     * returns the unopened ones that may pop up today, surprises first.
     */
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): List<BoyfriendPerk> {
        val logs = workoutLogRepository.getAllLogsOnce()
        val goals = goalRepository.getGoalsOnce()
        val records = perksRepository.getAllPerkRecordsOnce()
        val perks = withContext(Dispatchers.Default) { ledger.build(logs, goals, records, today) }
        val saved = records.filter { it.unlockedDateIso != null }.map { it.perkId }.toSet()
        perks.filter { it.isUnlocked && it.id !in saved }.forEach { perk ->
            perksRepository.ensureUnlocked(perk.id, perk.unlockedDateIso ?: today.toString())
        }
        return perks.filter { it.canPopUpOn(today.toString()) }.sortedByDescending { it.isSurprise }
    }
}

class MarkPerkScratchedUseCase(
    private val perksRepository: PerksRepository
) {
    suspend operator fun invoke(perkId: String) {
        perksRepository.markScratched(perkId)
    }
}

class TogglePerkClaimedUseCase(
    private val perksRepository: PerksRepository
) {
    suspend operator fun invoke(perkId: String) {
        perksRepository.toggleClaimed(perkId)
    }
}

class UpdatePerkCustomizationUseCase(
    private val perksRepository: PerksRepository
) {
    suspend operator fun invoke(perkId: String, title: String?, subtitle: String?) {
        perksRepository.updatePerkCustomization(perkId, title, subtitle)
    }
}
