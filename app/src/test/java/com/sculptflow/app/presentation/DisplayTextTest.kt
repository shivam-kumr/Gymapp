package com.sculptflow.app.presentation

import com.sculptflow.app.presentation.components.formatLitres
import com.sculptflow.app.presentation.progress.displayedDelta
import com.sculptflow.app.presentation.progress.goalDetailLine
import com.sculptflow.app.presentation.progress.goalWeightLine
import com.sculptflow.app.presentation.progress.goalsSummary
import com.sculptflow.app.presentation.progress.milestonesSummary
import com.sculptflow.app.presentation.progress.personalBestsSummary
import com.sculptflow.app.presentation.progress.strengthIncreasesSummary
import com.sculptflow.domain.model.Achievement
import com.sculptflow.domain.model.GoalPace
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.model.WeightUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DisplayTextTest {
    private fun goal(best: Double?, pace: GoalPace) = GoalProgress(
        goal = StrengthGoal(
            id = "g", prGroupId = "p", exerciseId = "e", exerciseName = "Leg Press", targetWeightKg = 60.0,
            targetDateIso = null, createdDateIso = "2026-06-01", startWeightKg = 50.0
        ),
        currentBestKg = best, fraction = 1f, pace = pace, projectedDateIso = null,
        trendKgPerWeek = null, neededKgPerWeek = null, sessionsCounted = 5, achievedDateIso = "2026-08-03"
    )

    @Test
    fun `water keeps every glass`() {
        assertEquals(
            listOf("0.0 L", "0.25 L", "0.5 L", "1.0 L", "1.75 L", "2.25 L"),
            listOf(0, 250, 500, 1000, 1750, 2250).map(::formatLitres)
        )
    }

    @Test
    fun `a date a little late is not called on time`() {
        val base = goal(55.0, GoalPace.ON_TRACK)
        val late = base.copy(
            goal = base.goal.copy(targetDateIso = "2031-02-17"), projectedDateIso = "2031-02-19"
        )
        val line = goalDetailLine(late, WeightUnit.KG)
        assertEquals("Around Feb 19, 2031 · goal Feb 17, 2031", line)
        assertEquals(line, goalDetailLine(late.copy(pace = GoalPace.BEHIND), WeightUnit.KG))
    }

    @Test
    fun `a change in inches matches the values shown`() {
        // 73.7 cm shows 29.0 in and 69.5 cm shows 27.4 in; the raw difference would round to -1.7.
        assertEquals(-1.6, displayedDelta(73.7, 69.5, LengthUnit.IN::fromCm), 0.0001)
    }

    @Test
    fun `a reached goal never points backwards`() {
        val reached = goal(70.0, GoalPace.ACHIEVED)
        assertEquals("60 kg", goalWeightLine(reached, WeightUnit.KG))
        assertTrue(goalDetailLine(reached, WeightUnit.KG).endsWith(" · best 70 kg"))
        assertTrue("best" !in goalDetailLine(goal(60.0, GoalPace.ACHIEVED), WeightUnit.KG))
        assertEquals("55 → 60 kg", goalWeightLine(goal(55.0, GoalPace.STEADY), WeightUnit.KG))
        assertEquals("60 kg", goalWeightLine(goal(null, GoalPace.NEEDS_DATA), WeightUnit.KG))
    }

    @Test
    fun `goals summary counts reached and active goals`() {
        assertEquals("", goalsSummary(emptyList()))
        assertEquals("1 active", goalsSummary(listOf(goal(55.0, GoalPace.ON_TRACK))))
        assertEquals("1 reached", goalsSummary(listOf(goal(60.0, GoalPace.ACHIEVED))))
        assertEquals(
            "All 2 reached",
            goalsSummary(listOf(goal(60.0, GoalPace.ACHIEVED), goal(65.0, GoalPace.ACHIEVED)))
        )
        assertEquals(
            "2 active",
            goalsSummary(listOf(goal(55.0, GoalPace.ON_TRACK), goal(50.0, GoalPace.NEEDS_DATA)))
        )
        assertEquals(
            "1 of 3 reached · 2 active",
            goalsSummary(
                listOf(
                    goal(60.0, GoalPace.ACHIEVED),
                    goal(55.0, GoalPace.ON_TRACK),
                    goal(50.0, GoalPace.STEADY)
                )
            )
        )
    }

    @Test
    fun `strength increases and personal bests summaries read cleanly`() {
        assertEquals("", strengthIncreasesSummary(emptyList(), WeightUnit.KG))
        assertEquals("1 lift up · +5 kg best", strengthIncreasesSummary(listOf(5.0), WeightUnit.KG))
        assertEquals("3 lifts up · +12.5 kg best", strengthIncreasesSummary(listOf(2.5, 12.5, 5.0), WeightUnit.KG))

        assertEquals("", personalBestsSummary(0, 0))
        assertEquals("1 record", personalBestsSummary(1, 1))
        assertEquals("6 records", personalBestsSummary(6, 6))
        assertEquals("Top 8 of 14 records", personalBestsSummary(8, 14))

        val locked = Achievement("a1", "First Lift", "Log 1 workout", "0/1", 0f, isUnlocked = false)
        val done = Achievement("a2", "Consistent", "Log 5 workouts", "5/5", 1f, isUnlocked = true)
        assertEquals("", milestonesSummary(emptyList()))
        assertEquals("0 of 1 unlocked", milestonesSummary(listOf(locked)))
        assertEquals("1 unlocked", milestonesSummary(listOf(done)))
        assertEquals("All 2 unlocked", milestonesSummary(listOf(done, done.copy(id = "a3"))))
        assertEquals("1 of 2 unlocked", milestonesSummary(listOf(done, locked)))
    }
}
