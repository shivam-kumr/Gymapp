package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.model.countUnlockedIn
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SetTargetPlannerTest {

    @Test
    fun `base target uses last time or the default reps`() {
        val withHistory = SetTargetPlanner.baseTarget(previousWeightKg = 40.0, previousRepsLabel = "10,10,8", defaultReps = 12)
        assertEquals(40.0, withHistory.weightKg)
        assertEquals(10, withHistory.reps)

        val fresh = SetTargetPlanner.baseTarget(previousWeightKg = null, previousRepsLabel = null, defaultReps = 12)
        assertNull(fresh.weightKg)
        assertEquals(12, fresh.reps)
    }

    @Test
    fun `hard eases whether or not cycle-aware training is on`() {
        assertTrue(SetTargetPlanner.shouldEase(flexEnabled = false, effort = EffortRating.HARD))
        assertFalse(SetTargetPlanner.shouldEase(flexEnabled = true, effort = EffortRating.RIGHT))
        assertFalse(SetTargetPlanner.shouldEase(flexEnabled = true, effort = EffortRating.EASY))
        assertFalse(SetTargetPlanner.shouldEase(flexEnabled = true, effort = null))
        assertTrue(SetTargetPlanner.shouldEase(flexEnabled = true, effort = EffortRating.HARD))

        val eased = SetTargetPlanner.targetFor(40.0, "10", 12, flexEnabled = false, effort = EffortRating.HARD)
        assertEquals(35.0, eased.weightKg)
        assertTrue(eased.isEased)
        val right = SetTargetPlanner.targetFor(40.0, "10", 12, flexEnabled = false, effort = EffortRating.RIGHT)
        assertEquals(40.0, right.weightKg)
        assertFalse(right.isEased)
    }

    @Test
    fun `eased weight snaps to practical gym increments`() {
        assertEquals(70.0, SetTargetPlanner.ease(SetTarget(80.0, 10)).weightKg)
        assertEquals(55.0, SetTargetPlanner.ease(SetTarget(60.0, 10)).weightKg)
        assertEquals(35.0, SetTargetPlanner.ease(SetTarget(40.0, 10)).weightKg)
        assertEquals(30.0, SetTargetPlanner.ease(SetTarget(32.5, 10)).weightKg)
        assertEquals(17.5, SetTargetPlanner.ease(SetTarget(20.0, 10)).weightKg)
        assertEquals(10.0, SetTargetPlanner.ease(SetTarget(12.5, 10)).weightKg)
        assertEquals(9.0, SetTargetPlanner.ease(SetTarget(10.0, 10)).weightKg)
        assertEquals(5.0, SetTargetPlanner.ease(SetTarget(6.0, 10)).weightKg)
        assertEquals(2.0, SetTargetPlanner.ease(SetTarget(2.5, 12)).weightKg)
        val eased = SetTargetPlanner.ease(SetTarget(40.0, 10))
        assertEquals(10, eased.reps)
        assertTrue(eased.isEased)
    }

    @Test
    fun `bodyweight exercises ease reps instead and never below one`() {
        val eased = SetTargetPlanner.ease(SetTarget(null, 10))
        assertNull(eased.weightKg)
        assertEquals(8, eased.reps)
        assertEquals(1, SetTargetPlanner.ease(SetTarget(null, 2)).reps)
    }

    @Test
    fun `easing twice does not stack`() {
        val once = SetTargetPlanner.ease(SetTarget(40.0, 10))
        assertEquals(once, SetTargetPlanner.ease(once))
    }

    @Test
    fun `ticking a set never overwrites what she typed`() {
        val target = SetTarget(36.0, 8, isEased = true)
        val typed = SetTargetPlanner.fillForCompletion(WorkoutSetEntry(2, weightKg = 42.5, reps = 6), target)
        assertEquals(42.5, typed.weightKg)
        assertEquals(6, typed.reps)
        assertTrue(typed.isCompleted)

        val blank = SetTargetPlanner.fillForCompletion(WorkoutSetEntry(3), target)
        assertEquals(36.0, blank.weightKg)
        assertEquals(8, blank.reps)
    }

    private fun ticked(vararg weights: Double) =
        weights.mapIndexed { i, kg -> com.sculptflow.domain.model.WorkoutSetEntry(i + 1, kg, 10, isCompleted = true) }

    @Test
    fun `open sets follow the weight used today`() {
        val target = SetTargetPlanner.targetFor(12.0, "11", 10, flexEnabled = false, effort = null, todaySets = ticked(19.5))
        assertEquals(19.5, target.weightKg)
        assertEquals(11, target.reps)
    }

    @Test
    fun `ticking an eased set does not ease the next one again`() {
        val hard = com.sculptflow.domain.model.EffortRating.HARD
        val first = SetTargetPlanner.targetFor(40.0, "10", 10, true, hard, ticked(40.0))
        val second = SetTargetPlanner.targetFor(40.0, "10", 10, true, hard, ticked(40.0, first.weightKg!!))
        assertEquals(35.0, first.weightKg)
        assertEquals(first, second)
    }

    @Test
    fun `whole card untick clears auto-filled sets and keeps manual numbers`() {
        val planned = listOf(
            WorkoutSetEntry(1, weightKg = null, reps = null, isCompleted = false),
            WorkoutSetEntry(2, weightKg = 45.0, reps = 8, isCompleted = false)
        )
        val tickedAll = LiveWorkoutPlanner.toggleAllSets(planned, SetTarget(40.0, 10))
        assertTrue(tickedAll[0].isCompleted && tickedAll[0].autoFilled)
        assertEquals(40.0, tickedAll[0].weightKg)
        assertTrue(tickedAll[1].isCompleted && !tickedAll[1].autoFilled)
        assertEquals(45.0, tickedAll[1].weightKg)

        // CSV round-trip preserves autoFilled without affecting 4-field legacy CSVs.
        val csv = com.sculptflow.domain.model.serializeSetsCsv(tickedAll)
        val parsed = com.sculptflow.domain.model.parseSetsCsv(csv)
        assertTrue(parsed[0].autoFilled)
        assertFalse(parsed[1].autoFilled)

        val unticked = LiveWorkoutPlanner.toggleAllSets(parsed, SetTarget(40.0, 10))
        assertNull(unticked[0].weightKg)
        assertNull(unticked[0].reps)
        assertFalse(unticked[0].autoFilled)
        assertEquals(45.0, unticked[1].weightKg)
        assertEquals(8, unticked[1].reps)
    }

    @Test
    fun `mixed manual and auto-filled fields preserve only manual input on untick and CSV round-trip`() {
        val mixed = listOf(
            WorkoutSetEntry(1, weightKg = 75.0, reps = null, isCompleted = false),  // manual weight only
            WorkoutSetEntry(2, weightKg = null, reps = 15, isCompleted = false),    // manual reps only
            WorkoutSetEntry(3, weightKg = null, reps = null, isCompleted = false),  // fully blank
            WorkoutSetEntry(4, weightKg = 60.0, reps = 10, isCompleted = false)     // both manual
        )
        val ticked = LiveWorkoutPlanner.toggleAllSets(mixed, SetTarget(50.0, 12))
        assertFalse(ticked[0].autoFilledWeight)
        assertTrue(ticked[0].autoFilledReps)
        assertTrue(ticked[1].autoFilledWeight)
        assertFalse(ticked[1].autoFilledReps)
        assertTrue(ticked[2].autoFilledWeight && ticked[2].autoFilledReps)
        assertFalse(ticked[3].autoFilledWeight || ticked[3].autoFilledReps)

        // Save to CSV and reload (verifies :r, :w, :a, and plain 4-field encoding)
        val csv = com.sculptflow.domain.model.serializeSetsCsv(ticked)
        assertTrue(csv.contains("1:75:12:1:r"))
        assertTrue(csv.contains("2:75:15:1:w"))
        assertTrue(csv.contains("3:75:15:1:a"))
        assertTrue(csv.contains("4:60:10:1"))
        val reloaded = com.sculptflow.domain.model.parseSetsCsv(csv)

        // User edits reps on set 1 manually after auto-fill -> clears autoFilledReps.
        val edited = reloaded.map { s ->
            if (s.setNumber == 1) s.copy(reps = 9, autoFilledReps = false) else s
        }
        val unticked = LiveWorkoutPlanner.toggleAllSets(edited, SetTarget(50.0, 12))
        assertEquals(75.0, unticked[0].weightKg)
        assertEquals(9, unticked[0].reps)
        assertNull(unticked[1].weightKg)
        assertEquals(15, unticked[1].reps)
        assertNull(unticked[2].weightKg)
        assertNull(unticked[2].reps)
        assertEquals(60.0, unticked[3].weightKg)
        assertEquals(10, unticked[3].reps)

        // Untick followed by Hard still eases the reset blank fields.
        val eased = SetTargetPlanner.targetFor(
            previousWeightKg = 50.0,
            previousRepsLabel = "12",
            defaultReps = 12,
            flexEnabled = false,
            effort = EffortRating.HARD,
            todaySets = unticked
        )
        assertEquals(45.0, eased.weightKg)
        val filledByHard = SetTargetPlanner.fillForCompletion(unticked[2], eased)
        assertEquals(45.0, filledByHard.weightKg)
        assertEquals(12, filledByHard.reps)
    }

    @Test
    fun `legacy 4-field CSVs parse as manual values`() {
        val legacy = com.sculptflow.domain.model.parseSetsCsv("1:40:10:1|2:42.5:8:0")
        assertEquals(2, legacy.size)
        assertFalse(legacy[0].autoFilledWeight || legacy[0].autoFilledReps)
        assertFalse(legacy[1].autoFilledWeight || legacy[1].autoFilledReps)
    }

    @Test
    fun `monthly perk count respects month and year boundaries`() {
        fun perk(id: String, unlocked: Boolean, date: String?) = com.sculptflow.domain.model.BoyfriendPerk(
            id = id,
            kind = com.sculptflow.domain.model.PerkKind.STREAK,
            target = 10,
            title = id,
            subtitle = "",
            isUnlocked = unlocked,
            isScratched = false,
            isClaimed = false,
            unlockedDateIso = date
        )
        val perks = listOf(
            perk("oct", true, "2026-10-31"),
            perk("nov", true, "2026-11-30"),
            perk("dec1", true, "2026-12-01"),
            perk("dec2", true, "2026-12-31"),
            perk("jan", true, "2027-01-01"),
            perk("locked", false, "2026-12-15"),
            perk("undated", true, null)
        )
        assertEquals(1, perks.countUnlockedIn(java.time.YearMonth.of(2026, 11)))
        assertEquals(2, perks.countUnlockedIn(java.time.YearMonth.of(2026, 12)))
        assertEquals(1, perks.countUnlockedIn(java.time.YearMonth.of(2027, 1)))
    }

    @Test
    fun `recap encouragement distinguishes partial from complete session`() {
        val partial = com.sculptflow.domain.model.MilestoneEncouragements.noteForSession(
            dayType = com.sculptflow.domain.model.WorkoutDayType.LEGS,
            completedCount = 0,
            startedCount = 1,
            loggedSetsCount = 1,
            isDailyPlanComplete = false,
            streakDays = 3
        )
        assertTrue(partial.contains("1 set"))
        assertTrue(partial.contains("1 exercise"))
        assertFalse(partial.contains("complete", ignoreCase = true))
    }
}
