package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.PreviousPerformanceHint
import kotlin.math.floor

enum class NextTimeKind {
    /** Easy last time: she could try a little more. */
    STEP_UP,
    /** Right last time: same again. */
    SAME,
    /** Hard last time: same weight, and a word that it was hard. */
    FELT_HARD,
    /** Hard the last two times (not on likely harder cycle days): a lighter start she can choose. */
    LIGHTER_OPTION
}

/**
 * A suggestion for today from how the last session felt. It is only ever shown: the planned
 * numbers stay last time's until she taps to use the suggestion, so Hard never lowers the start
 * by itself. [weightKg] / [reps] are set only for [NextTimeKind.STEP_UP] and [NextTimeKind.LIGHTER_OPTION].
 */
data class NextTimeSuggestion(
    val kind: NextTimeKind,
    val weightKg: Double? = null,
    val reps: Int? = null,
    /** The last Hard fell on a likely harder day of her cycle. */
    val lastHardOnHarderCycleDay: Boolean = false
)

object NextTimeSuggester {
    const val STEP_UP_KG = 2.5
    private const val WEIGHT_STEP_KG = 0.5

    fun suggest(hint: PreviousPerformanceHint?, defaultReps: Int): NextTimeSuggestion? {
        if (hint == null) return null
        val last = hint.recentEfforts.firstOrNull() ?: return null
        if (last.dateIso != hint.dateIso) return null
        val weight = hint.weightKg?.takeIf { it > 0.0 }
        val reps = SetTargetPlanner.baseTarget(null, hint.repsLabel, defaultReps).reps
        return when (last.effort) {
            null -> null
            EffortRating.EASY -> if (weight != null) {
                NextTimeSuggestion(NextTimeKind.STEP_UP, weightKg = roundKg(weight + STEP_UP_KG))
            } else {
                NextTimeSuggestion(NextTimeKind.STEP_UP, reps = reps + 1)
            }
            EffortRating.RIGHT -> NextTimeSuggestion(NextTimeKind.SAME)
            EffortRating.HARD -> {
                val earlier = hint.recentEfforts.getOrNull(1)
                val twoHardInARow = !last.onHarderCycleDay && earlier != null &&
                    earlier.effort == EffortRating.HARD && !earlier.onHarderCycleDay
                if (twoHardInARow) {
                    if (weight != null) {
                        val lighter = SetTargetPlanner.ease(SetTarget(weight, reps))
                        NextTimeSuggestion(NextTimeKind.LIGHTER_OPTION, weightKg = lighter.weightKg)
                    } else {
                        NextTimeSuggestion(NextTimeKind.LIGHTER_OPTION, reps = (reps - 2).coerceAtLeast(1))
                    }
                } else {
                    NextTimeSuggestion(NextTimeKind.FELT_HARD, lastHardOnHarderCycleDay = last.onHarderCycleDay)
                }
            }
        }
    }

    private fun roundKg(value: Double): Double = floor(value / WEIGHT_STEP_KG + 1e-9) * WEIGHT_STEP_KG
}
