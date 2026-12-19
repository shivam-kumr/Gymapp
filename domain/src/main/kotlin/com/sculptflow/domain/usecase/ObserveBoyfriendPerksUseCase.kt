package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.BoyfriendPerksCatalog
import com.sculptflow.domain.repository.PerksRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

class ObserveBoyfriendPerksUseCase(
    private val observeAttendanceStatsUseCase: ObserveAttendanceStatsUseCase,
    private val perksRepository: PerksRepository
) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<List<BoyfriendPerk>> =
        combine(
            observeAttendanceStatsUseCase(today),
            perksRepository.observePerkRecords()
        ) { stats, records ->
            val recordMap = records.associateBy { it.perkId }
            val bestEarnedStreak = maxOf(stats.currentStreakDays, stats.longestStreakDays)

            BoyfriendPerksCatalog.definitions.map { def ->
                val record = recordMap[def.id]
                val isUnlocked =
                    record?.unlockedDateIso != null || bestEarnedStreak >= def.streakTargetDays

                BoyfriendPerk(
                    id = def.id,
                    streakTargetDays = def.streakTargetDays,
                    title = record?.customTitle?.takeIf { it.isNotBlank() } ?: def.defaultTitle,
                    subtitle = record?.customSubtitle?.takeIf { it.isNotBlank() } ?: def.defaultSubtitle,
                    isUnlocked = isUnlocked,
                    isScratched = record?.isScratched == true,
                    isClaimed = record?.isClaimed == true,
                    unlockedDateIso = record?.unlockedDateIso
                        ?: if (isUnlocked) today.toString() else null,
                    currentStreakDays = stats.currentStreakDays
                )
            }
        }
}

class SyncBoyfriendPerksUseCase(
    private val workoutLogRepository: WorkoutLogRepository,
    private val observeAttendanceStatsUseCase: ObserveAttendanceStatsUseCase,
    private val perksRepository: PerksRepository
) {
    /**
     * Persists unlock dates for any Boyfriend Perk newly earned by [currentStreakDays] or [longestStreakDays],
     * returning perks that are unlocked but not yet scratched so the celebration scratch modal can launch.
     */
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): List<BoyfriendPerk> {
        val logs = workoutLogRepository.getAllLogsOnce()
        val stats = observeAttendanceStatsUseCase.computeStats(logs, today)
        val bestEarnedStreak = maxOf(stats.currentStreakDays, stats.longestStreakDays)
        val existingRecords = perksRepository.getAllPerkRecordsOnce().associateBy { it.perkId }

        val pendingScratch = mutableListOf<BoyfriendPerk>()
        BoyfriendPerksCatalog.definitions.forEach { def ->
            val existing = existingRecords[def.id]
            val meetsStreak = bestEarnedStreak >= def.streakTargetDays
            val alreadyUnlocked = existing?.unlockedDateIso != null
            if (meetsStreak && !alreadyUnlocked) {
                perksRepository.ensureUnlocked(def.id, today.toString())
            }
            if (meetsStreak || alreadyUnlocked) {
                if (existing?.isScratched != true) {
                    pendingScratch.add(
                        BoyfriendPerk(
                            id = def.id,
                            streakTargetDays = def.streakTargetDays,
                            title = existing?.customTitle?.takeIf { it.isNotBlank() }
                                ?: def.defaultTitle,
                            subtitle = existing?.customSubtitle?.takeIf { it.isNotBlank() }
                                ?: def.defaultSubtitle,
                            isUnlocked = true,
                            isScratched = false,
                            isClaimed = existing?.isClaimed == true,
                            unlockedDateIso = existing?.unlockedDateIso ?: today.toString(),
                            currentStreakDays = stats.currentStreakDays
                        )
                    )
                }
            }
        }
        return pendingScratch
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
