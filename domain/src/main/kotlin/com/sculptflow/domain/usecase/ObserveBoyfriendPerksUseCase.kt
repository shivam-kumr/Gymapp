package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.model.DailyWorkoutLog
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
     *
     * One exception: a perk earned today that she hasn't opened yet is taken back if today's logs no
     * longer earn it, so ticking a set by mistake and undoing it doesn't leave a treat waiting. Once
     * opened, or earned on an earlier day, a perk is hers for good.
     */
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): List<BoyfriendPerk> {
        val logs = workoutLogRepository.getAllLogsOnce()
        val goals = goalRepository.getGoalsOnce()
        val stored = perksRepository.getAllPerkRecordsOnce()
        val mistaken = withContext(Dispatchers.Default) { unearnedToday(ledger, logs, goals, stored, today) }
        mistaken.forEach { perksRepository.forgetUnopenedUnlock(it) }
        val records = stored.map { if (it.perkId in mistaken) it.copy(unlockedDateIso = null) else it }
        val perks = withContext(Dispatchers.Default) { ledger.build(logs, goals, records, today) }
        val saved = records.filter { it.unlockedDateIso != null }.map { it.perkId }.toSet()
        perks.filter { it.isUnlocked && it.id !in saved }.forEach { perk ->
            perksRepository.ensureUnlocked(perk.id, perk.unlockedDateIso ?: today.toString())
        }
        return perks.filter { it.canPopUpOn(today.toString()) }.sortedByDescending { it.isSurprise }
    }
}

/**
 * Perks saved as earned [today] but not opened or claimed, that today's logs no longer earn: what
 * was left behind when she undid the set or exercise that earned them.
 */
internal fun unearnedToday(
    ledger: PerkLedger,
    logs: List<DailyWorkoutLog>,
    goals: List<StrengthGoal>,
    records: List<PerkRecord>,
    today: LocalDate
): Set<String> {
    val todayIso = today.toString()
    val candidates = records
        .filter { it.unlockedDateIso == todayIso && !it.isScratched && !it.isClaimed }
        .map { it.perkId }
        .toSet()
    if (candidates.isEmpty()) return emptySet()
    val asIfNotSaved = records.map { if (it.perkId in candidates) it.copy(unlockedDateIso = null) else it }
    val earnedNow = ledger.build(logs, goals, asIfNotSaved, today)
        .filter { it.isUnlocked }
        .map { it.id }
        .toSet()
    return candidates - earnedNow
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
