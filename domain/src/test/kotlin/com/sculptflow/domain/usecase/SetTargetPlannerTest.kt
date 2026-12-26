package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.WorkoutSetEntry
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
