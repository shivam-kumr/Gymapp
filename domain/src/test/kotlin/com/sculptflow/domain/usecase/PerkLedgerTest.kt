package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PerkKind
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.nextToEarn
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PerkLedgerTest {
    private val start = LocalDate.of(2026, 1, 1)
    private val exercises = mockk<ExerciseRepository> { every { getExerciseById(any()) } returns null }
    private val ledger = PerkLedger(
        ObserveAttendanceStatsUseCase(mockk<WorkoutLogRepository>(relaxed = true)), exercises
    )

    private fun gymDay(offset: Int, weightKg: Double? = null): DailyWorkoutLog {
        val date = start.plusDays(offset.toLong()).toString()
        return DailyWorkoutLog(
            dateIso = date,
            dayType = WorkoutDayType.PULL,
            status = SessionStatus.WORKOUT,
            entries = listOf(
                ExerciseLogEntry(
                    id = "${date}__row",
                    dateIso = date,
                    exerciseId = "row",
                    exerciseName = "Row",
                    dayType = WorkoutDayType.PULL,
                    muscleGroup = MuscleGroup.BACK,
                    weightKg = weightKg,
                    completedReps = "8",
                    isCompleted = true
                )
            )
        )
    }

    private fun perks(
        logs: List<DailyWorkoutLog>,
        records: List<PerkRecord> = emptyList(),
        goals: List<StrengthGoal> = emptyList(),
        today: LocalDate = LocalDate.parse(logs.last().dateIso)
    ) = ledger.build(logs, goals, records, today)

    private fun List<BoyfriendPerk>.byId(id: String) = first { it.id == id }

    @Test
    fun `the claimed date is only there while a perk is claimed`() {
        val record = PerkRecord("perk_streak_7", null, null, "2026-01-07", true, true, "2026-01-20")
        val logs = (0..6).map { gymDay(it) }
        assertEquals("2026-01-20", perks(logs, listOf(record)).byId("perk_streak_7").claimedDateIso)
        assertEquals(null, perks(logs, listOf(record.copy(isClaimed = false))).byId("perk_streak_7").claimedDateIso)
    }

    @Test
    fun `a perk is dated on the day it was earned, not the day the app noticed`() {
        val perk = perks((0 until 20).map { gymDay(it) }).byId("perk_streak_7")
        assertTrue(perk.isUnlocked)
        assertEquals("2026-01-07", perk.unlockedDateIso)
    }

    @Test
    fun `total days keep counting over gaps while the streak starts over`() {
        val everyOtherDay = perks((0 until 50 step 2).map { gymDay(it) })
        assertTrue(everyOtherDay.byId("perk_total_25").isUnlocked)
        assertFalse(everyOtherDay.byId("perk_streak_7").isUnlocked)
        assertEquals(1, everyOtherDay.byId("perk_streak_7").progress)
        assertEquals(25, everyOtherDay.byId("perk_total_50").progress)
    }

    @Test
    fun `after the 90-day wish the next gym day is day 1 of round 2`() {
        val at90 = perks((0 until 90).map { gymDay(it) })
        assertTrue(at90.byId("perk_streak_90").isUnlocked)
        assertEquals(0, at90.byId("perk_streak_7@2").progress)

        val at97 = perks((0 until 97).map { gymDay(it) })
        assertTrue(at97.byId("perk_streak_7@2").isUnlocked)
        assertEquals("2026-04-07", at97.byId("perk_streak_7@2").unlockedDateIso)
        assertFalse(at97.byId("perk_streak_15@2").isUnlocked)
        assertEquals(7, at97.byId("perk_streak_15@2").progress)
        assertEquals(2, at97.byId("perk_streak_15@2").round)
    }

    @Test
    fun `a missed day in round 2 does not go back to round 1`() {
        val logs = (0 until 93).map { gymDay(it) } + gymDay(100)
        val result = perks(logs)
        assertEquals(1, result.byId("perk_streak_7@2").progress)
        assertTrue(result.none { it.round == 1 && it.kind == PerkKind.STREAK && !it.isUnlocked })
    }

    @Test
    fun `a saved perk stays when its workouts are deleted`() {
        val record = PerkRecord(perkId = "perk_streak_7", unlockedDateIso = "2026-01-07", isScratched = true)
        val perk = perks(listOf(gymDay(30)), records = listOf(record)).byId("perk_streak_7")
        assertTrue(perk.isUnlocked)
        assertTrue(perk.isScratched)
    }

    @Test
    fun `surprises stay out of the list until they are earned`() {
        // The first session is the starting point, so ten bests take eleven sessions.
        val tenSessions = (0 until 10).map { gymDay(it * 2, weightKg = 20.0 + it) }
        assertTrue(perks(tenSessions).none { it.kind == PerkKind.RECORDS || it.kind == PerkKind.FIRST_GOAL })

        val eleventh = perks(tenSessions + gymDay(20, weightKg = 40.0))
        assertEquals("2026-01-21", eleventh.byId("perk_records_10").unlockedDateIso)
    }

    @Test
    fun `the first reached goal earns the letter`() {
        val goal = StrengthGoal(
            id = "g", prGroupId = "row", exerciseId = "row", exerciseName = "Row",
            targetWeightKg = 30.0, createdDateIso = "2026-01-01", achievedDateIso = "2026-01-05"
        )
        val logs = listOf(gymDay(10))
        assertEquals("2026-01-05", perks(logs, goals = listOf(goal)).byId("perk_first_goal").unlockedDateIso)
        assertTrue(perks(logs, goals = listOf(goal.copy(targetWeightKg = 500.0, achievedDateIso = null)))
            .none { it.kind == PerkKind.FIRST_GOAL })
    }

    @Test
    fun `the first workout after seven full days away is a comeback`() {
        assertTrue(perks(listOf(gymDay(0), gymDay(7))).none { it.kind == PerkKind.COMEBACK })
        val back = perks(listOf(gymDay(0), gymDay(8), gymDay(30)))
        assertEquals("2026-01-09", back.byId("perk_comeback").unlockedDateIso)
        assertTrue(perks(listOf(gymDay(0)), today = start.plusDays(40)).none { it.isSurprise })
    }

    @Test
    fun `a workout on her birthday earns the present`() {
        val birthday = 284 // October 12
        assertTrue(perks(listOf(gymDay(birthday - 1), gymDay(birthday + 1))).none { it.kind == PerkKind.BIRTHDAY })
        val first = perks(listOf(gymDay(birthday))).byId("perk_birthday@2026")
        assertEquals("2026-10-12", first.unlockedDateIso)
        assertEquals("perk_birthday", first.definitionId)
    }

    @Test
    fun `an unopened birthday card only pops up on the birthday`() {
        val logs = listOf(gymDay(284), gymDay(290))
        val card = perks(logs).byId("perk_birthday@2026")
        assertTrue(card.canPopUpOn("2026-10-12"))
        assertEquals(false, card.canPopUpOn("2026-10-13"))
        assertEquals(false, card.canPopUpOn("2027-10-12"))
        // It still waits on the Perks tab, and other cards may pop up later.
        assertTrue(card.isReadyToScratch)
        assertTrue(card.copy(kind = PerkKind.COMEBACK).canPopUpOn("2026-10-13"))
    }

    @Test
    fun `the birthday present comes back every year`() {
        val opened = PerkRecord("perk_birthday@2026", unlockedDateIso = "2026-10-12", isScratched = true)
        // The 2026 workout is gone, but its present stays hers.
        val birthdays = perks(listOf(gymDay(284 + 365)), listOf(opened)).filter { it.kind == PerkKind.BIRTHDAY }
        assertEquals(listOf("perk_birthday@2026", "perk_birthday@2027"), birthdays.map { it.id })
        assertEquals(listOf(false, true), birthdays.map { it.isReadyToScratch })
    }

    @Test
    fun `the framed photo comes on the day the lifted total reaches 100,000 kg`() {
        // 3 sets of 8 reps with 1,000 kg is 24,000 kg a day.
        val logs = (0 until 5).map { gymDay(it, weightKg = 1_000.0) }
        assertTrue(perks(logs.take(4)).none { it.kind == PerkKind.TOTAL_LIFTED_KG })
        assertEquals("2026-01-05", perks(logs).byId("perk_lifted_100000").unlockedDateIso)
    }

    @Test
    fun `the next perk is the closest one of either kind`() {
        val logs = (0 until 48 step 2).map { gymDay(it) } // 24 gym days, never two in a row
        assertEquals("perk_total_25", perks(logs).nextToEarn()?.id)
        assertEquals("perk_streak_7", perks(listOf(gymDay(0))).nextToEarn()?.id)
    }
}
