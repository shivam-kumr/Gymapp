package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.PastEffort
import com.sculptflow.domain.model.PreviousPerformanceHint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NextTimeSuggesterTest {

    private fun hint(weight: Double?, vararg efforts: Pair<EffortRating?, Boolean>) = PreviousPerformanceHint(
        prGroupId = "hip_thrust",
        weightKg = weight,
        repsLabel = "10,10,8",
        dateIso = "2026-12-20",
        recentEfforts = efforts.mapIndexed { i, (effort, harder) ->
            PastEffort(dateIso = "2026-12-${20 - i * 3}", effort = effort, onHarderCycleDay = harder)
        }
    )

    @Test
    fun `easy suggests a little more, by weight or by a rep`() {
        val weighted = NextTimeSuggester.suggest(hint(40.0, EffortRating.EASY to false), 10)!!
        assertEquals(NextTimeKind.STEP_UP, weighted.kind)
        assertEquals(42.5, weighted.weightKg)
        val bodyweight = NextTimeSuggester.suggest(hint(null, EffortRating.EASY to false), 10)!!
        assertEquals(11, bodyweight.reps)
        assertNull(bodyweight.weightKg)
    }

    @Test
    fun `right keeps it the same and no rating says nothing`() {
        assertEquals(NextTimeKind.SAME, NextTimeSuggester.suggest(hint(40.0, EffortRating.RIGHT to false), 10)!!.kind)
        assertNull(NextTimeSuggester.suggest(hint(40.0, null to false), 10))
        assertNull(NextTimeSuggester.suggest(hint(40.0), 10))
        assertNull(NextTimeSuggester.suggest(null, 10))
    }

    @Test
    fun `one hard keeps the weight and only says it felt hard`() {
        val once = NextTimeSuggester.suggest(hint(40.0, EffortRating.HARD to false, EffortRating.RIGHT to false), 10)!!
        assertEquals(NextTimeKind.FELT_HARD, once.kind)
        assertNull(once.weightKg)
    }

    @Test
    fun `two hards in a row offer a lighter start`() {
        val twice = NextTimeSuggester.suggest(hint(40.0, EffortRating.HARD to false, EffortRating.HARD to false), 10)!!
        assertEquals(NextTimeKind.LIGHTER_OPTION, twice.kind)
        assertEquals(36.0, twice.weightKg)
    }

    @Test
    fun `a hard on a likely harder cycle day does not count`() {
        val excused = NextTimeSuggester.suggest(hint(40.0, EffortRating.HARD to true, EffortRating.HARD to false), 10)!!
        assertEquals(NextTimeKind.FELT_HARD, excused.kind)
        assertTrue(excused.lastHardOnHarderCycleDay)
        val earlierExcused = NextTimeSuggester.suggest(hint(40.0, EffortRating.HARD to false, EffortRating.HARD to true), 10)!!
        assertEquals(NextTimeKind.FELT_HARD, earlierExcused.kind)
    }

    @Test
    fun `likely harder cycle days are the first three and the three before the next period`() {
        val starts = listOf(com.sculptflow.domain.model.PeriodStart("2026-11-01"), com.sculptflow.domain.model.PeriodStart("2026-11-29"))
        assertTrue(CyclePhaseEstimator.wasLikelyHarderDay("2026-11-30", starts, null))
        assertTrue(CyclePhaseEstimator.wasLikelyHarderDay("2026-12-25", starts, null))
        org.junit.jupiter.api.Assertions.assertFalse(CyclePhaseEstimator.wasLikelyHarderDay("2026-12-10", starts, null))
        org.junit.jupiter.api.Assertions.assertFalse(CyclePhaseEstimator.wasLikelyHarderDay("2026-10-20", starts, null))
    }
}
