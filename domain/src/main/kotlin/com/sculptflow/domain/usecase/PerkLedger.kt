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
import java.time.MonthDay
import java.time.temporal.ChronoUnit

/**
 * Works out every perk she has or can see, from her logs, goals and saved perk records.
 *
 * - Streak perks come in rounds: the day after the last one is earned, a new round starts from 0.
 * - Total-day perks never reset.
 * - Surprises are left out until they are earned. The birthday one comes back every year.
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
        val past = logs.filter { it.dateIso <= today.toString() }.sortedBy { it.dateIso }
        return BoyfriendPerksCatalog.definitions
            .mapNotNull { definition ->
                // Most of these read every set, so skip the work once the date is saved.
                val isSaved = saved[definition.id]?.unlockedDateIso != null
                val earnedOn = when (definition.kind) {
                    PerkKind.STREAK, PerkKind.TOTAL_DAYS, PerkKind.BIRTHDAY -> return@mapNotNull null
                    PerkKind.FIRST_GOAL -> if (isSaved) null else goals.mapNotNull { goal ->
                        goal.achievedDateIso ?: GoalProjector.progress(goal, logs, groupOf, today).achievedDateIso
                    }.minOrNull()
                    PerkKind.RECORDS ->
                        if (isSaved) null else personalRecordDates(past, groupOf).getOrNull(definition.target - 1)
                    PerkKind.COMEBACK -> if (isSaved) null else comebackDate(past)
                    PerkKind.TOTAL_LIFTED_KG -> if (isSaved) null else dateLifted(past, definition.target)
                }
                // Only earned ones are ever shown, so there is no progress to report.
                perk(definition, saved, earnedOn, if (isSaved || earnedOn != null) definition.target else 0)
            }
            .filter { it.isUnlocked } + birthdays(past, saved)
    }

    /** One present for every birthday she trained on, kept apart by year: "perk_birthday@2027". */
    private fun birthdays(past: List<DailyWorkoutLog>, saved: Map<String, PerkRecord>): List<BoyfriendPerk> =
        BoyfriendPerksCatalog.of(PerkKind.BIRTHDAY).flatMap { definition ->
            val earned = past
                .filter { it.hasWorkoutActivity }
                .filter { MonthDay.from(LocalDate.parse(it.dateIso)) == BoyfriendPerksCatalog.herBirthday }
                .associate { "${definition.id}@${it.dateIso.take(4)}" to it.dateIso }
            (earned.keys + saved.keys.filter { it.startsWith("${definition.id}@") }).sorted()
                .map { id -> perk(definition, saved, earned[id], definition.target, id = id) }
                .filter { it.isUnlocked }
        }

    private fun comebackDate(past: List<DailyWorkoutLog>): String? =
        past.filter { it.hasWorkoutActivity }.map { LocalDate.parse(it.dateIso) }.distinct()
            .zipWithNext()
            .firstOrNull { (before, back) ->
                ChronoUnit.DAYS.between(before, back) > BoyfriendPerksCatalog.COMEBACK_AFTER_DAYS_AWAY
            }?.second?.toString()

    /** The day her total reached [targetKg], added up the same way as on the Progress page. */
    private fun dateLifted(past: List<DailyWorkoutLog>, targetKg: Int): String? {
        var liftedKg = 0.0
        return past.firstOrNull { day ->
            liftedKg += day.completedExercises.sumOf { entry ->
                val exercise = exerciseRepository.getExerciseById(entry.exerciseId)
                entry.volumeKg(exercise?.defaultSets ?: 3, exercise?.defaultReps ?: 10)
            }
            liftedKg >= targetKg
        }?.dateIso
    }

    private fun perk(
        definition: PerkDefinition,
        saved: Map<String, PerkRecord>,
        earnedOn: String?,
        progress: Int,
        round: Int = 1,
        id: String = if (round == 1) definition.id else "${definition.id}@$round"
    ): BoyfriendPerk {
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
