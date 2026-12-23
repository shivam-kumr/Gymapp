package com.sculptflow.app.presentation

import com.sculptflow.app.presentation.components.formatLitres
import com.sculptflow.app.presentation.progress.goalDetailLine
import com.sculptflow.app.presentation.progress.goalWeightLine
import com.sculptflow.domain.model.GoalPace
import com.sculptflow.domain.model.GoalProgress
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
    fun `a reached goal never points backwards`() {
        val reached = goal(70.0, GoalPace.ACHIEVED)
        assertEquals("60 kg", goalWeightLine(reached, WeightUnit.KG))
        assertTrue(goalDetailLine(reached, WeightUnit.KG).endsWith("best so far 70 kg"))
        assertTrue("best" !in goalDetailLine(goal(60.0, GoalPace.ACHIEVED), WeightUnit.KG))
        assertEquals("55 → 60 kg", goalWeightLine(goal(55.0, GoalPace.STEADY), WeightUnit.KG))
        assertEquals("60 kg", goalWeightLine(goal(null, GoalPace.NEEDS_DATA), WeightUnit.KG))
    }
}
