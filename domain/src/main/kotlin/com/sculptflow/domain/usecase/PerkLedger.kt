package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.BoyfriendPerksCatalog
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.PerkDefinition
import com.sculptflow.domain.model.PerkKind
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.repository.ExerciseRepository
import java.time.LocalDate

/**
 * Works out every perk she has or can see, from her logs, goals and saved perk records.
 *
 * - Streak perks come in rounds: the day after the last one is earned, a new round starts from 0.
 * - Total-day perks never reset.
 * - Surprises are left out until they are earned.
 *
 * A saved record always wins, so a perk is never taken back when a log is edited or deleted.
 */
class PerkLedger(
    private val attendance: ObserveAttendanceStatsUseCase,
    private val exerciseRepository: ExerciseRepository
) {
    fun build(
        logs: List<DailyWorkoutLog>,
        goals: List<StrengthGoal>,
        records: List<PerkRecord>,
        today: LocalDate
    ): List<BoyfriendPerk> {
        val saved = records.associateBy { it.perkId }
        return streakPerks(logs, saved, today) +
            totalDayPerks(logs, saved, today) +
            surprises(logs, goals, saved, today)
    }

    private fun streakPerks(
        logs: List<DailyWorkoutLog>,
        saved: Map<String, PerkRecord>,
        today: LocalDate
    ): List<BoyfriendPerk> {
        val definitions = BoyfriendPerksCatalog.of(PerkKind.STREAK)
        val result = mutableListOf<BoyfriendPerk>()
        var round = 1
        var roundStartsAfter: LocalDate? = null
        val streakIsAlive = attendance.computeStats(logs, today).currentStreakDays > 0
        while (true) {
            val steps = attendance.streakSteps(logs, today, roundStartsAfter)
            val current = if (streakIsAlive) steps.lastOrNull()?.days ?: 0 else 0
            val perks = definitions.map { definition ->
                perk(
                    definition = definition,
                    saved = saved,
                    earnedOn = steps.firstOrNull { it.days >= definition.target }?.date?.toString(),
                    progress = current,
                    round = round
                )
            }
            val finishedOn = perks.last().takeIf { it.isUnlocked }?.unlockedDateIso
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (finishedOn == null || (roundStartsAfter != null && finishedOn <= roundStartsAfter)) {
                return result + perks
            }
            result += perks.filter { it.isUnlocked }
            roundStartsAfter = finishedOn
            round++
        }
    }

    private fun totalDayPerks(
        logs: List<DailyWorkoutLog>,
        saved: Map<String, PerkRecord>,
        today: LocalDate
    ): List<BoyfriendPerk> {
        val gymDays = logs.filter { it.hasWorkoutActivity && it.dateIso <= today.toString() }
            .map { it.dateIso }.distinct().sorted()
        return BoyfriendPerksCatalog.of(PerkKind.TOTAL_DAYS).map { definition ->
            perk(definition, saved, gymDays.getOrNull(definition.target - 1), gymDays.size)
        }
    }

    private fun surprises(
        logs: List<DailyWorkoutLog>,
        goals: List<StrengthGoal>,
        saved: Map<String, PerkRecord>,
        today: LocalDate
    ): List<BoyfriendPerk> {
        val groupOf: (String) -> String = { id -> exerciseRepository.getExerciseById(id)?.prGroupId ?: id }
        return (BoyfriendPerksCatalog.of(PerkKind.FIRST_GOAL) + BoyfriendPerksCatalog.of(PerkKind.RECORDS))
            .map { definition ->
                // Counting personal bests reads every set, so skip it once the date is saved.
                val dates = when {
                    saved[definition.id]?.unlockedDateIso != null -> emptyList()
                    definition.kind == PerkKind.FIRST_GOAL -> goals.mapNotNull { goal ->
                        goal.achievedDateIso ?: GoalProjector.progress(goal, logs, groupOf, today).achievedDateIso
                    }.sorted()
                    else -> personalRecordDates(logs.filter { it.dateIso <= today.toString() }, groupOf)
                }
                perk(definition, saved, dates.getOrNull(definition.target - 1), dates.size)
            }
            .filter { it.isUnlocked }
    }

    private fun perk(
        definition: PerkDefinition,
        saved: Map<String, PerkRecord>,
        earnedOn: String?,
        progress: Int,
        round: Int = 1
    ): BoyfriendPerk {
        val id = if (round == 1) definition.id else "${definition.id}@$round"
        val record = saved[id]
        val unlockedOn = record?.unlockedDateIso ?: earnedOn
        return BoyfriendPerk(
            id = id,
            kind = definition.kind,
            target = definition.target,
            title = record?.customTitle?.takeIf { it.isNotBlank() } ?: definition.defaultTitle,
            subtitle = record?.customSubtitle?.takeIf { it.isNotBlank() } ?: definition.defaultSubtitle,
            isUnlocked = unlockedOn != null,
            isScratched = record?.isScratched == true,
            isClaimed = record?.isClaimed == true,
            unlockedDateIso = unlockedOn,
            progress = progress,
            round = round,
            savedForLater = definition.savedForLater,
            claimedDateIso = record?.claimedDateIso.takeIf { record?.isClaimed == true }
        )
    }
}
