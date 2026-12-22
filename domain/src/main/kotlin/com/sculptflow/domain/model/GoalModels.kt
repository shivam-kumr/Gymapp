package com.sculptflow.domain.model

/**
 * A strength goal with a finish line, for example "Hip thrust 60 kg by March 31".
 *
 * Progress is measured on the heaviest set she ticks for any exercise in [prGroupId], so a swap that
 * shares the same movement group counts toward the goal too.
 */
data class StrengthGoal(
    val id: String,
    val prGroupId: String,
    /** The exercise she picked when she set the goal, used for its name and photo. */
    val exerciseId: String,
    val exerciseName: String,
    val targetWeightKg: Double,
    /** Optional finish line. Without one the card only shows when she'll get there at her pace. */
    val targetDateIso: String? = null,
    val createdDateIso: String,
    /** Her best for this lift when the goal was set; progress is counted from here. */
    val startWeightKg: Double? = null,
    /** Set the first time a ticked set reaches the target. */
    val achievedDateIso: String? = null,
    val createdAtEpochMs: Long = 0L
)

/** How a goal is going, in plain terms the card can show without numbers. */
enum class GoalPace {
    /** A ticked set has reached the target. */
    ACHIEVED,
    /** At her current pace she gets there a week or more before the finish line. */
    AHEAD,
    /** Within a week either side of the finish line, or no finish line and still climbing. */
    ON_TRACK,
    /** At her current pace she gets there more than a week after the finish line. */
    BEHIND,
    /** Her numbers are holding steady, so there's no date to project yet. */
    STEADY,
    /** Fewer than three sessions over ten days: too early to project anything. */
    NEEDS_DATA
}

data class GoalProgress(
    val goal: StrengthGoal,
    /** Heaviest ticked set since the goal was set (or the start weight when there's none yet). */
    val currentBestKg: Double?,
    /** 0..1 of the way from the start weight to the target. */
    val fraction: Float,
    val pace: GoalPace,
    /** When she reaches the target at her current pace. Null when it can't be projected. */
    val projectedDateIso: String?,
    /** Her trend, in kg per week, over the last 12 weeks. */
    val trendKgPerWeek: Double?,
    /** What she'd need per week from today to make the finish line. */
    val neededKgPerWeek: Double?,
    /** Sessions with this lift used for the trend. */
    val sessionsCounted: Int,
    val achievedDateIso: String?
) {
    val remainingKg: Double?
        get() = currentBestKg?.let { (goal.targetWeightKg - it).coerceAtLeast(0.0) }
}
