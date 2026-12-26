package com.sculptflow.domain.model

import kotlin.math.roundToInt

data class WarmupRampStep(
    val label: String,
    val weightKg: Double,
    val reps: Int
)

data class BarbellPlateBreakdown(
    val targetWeightKg: Double,
    val barWeightKg: Double,
    val perSideKg: Double,
    val platesPerSide: List<Double>,
    val achievedTotalKg: Double,
    val remainderKg: Double,
    val warmupSteps: List<WarmupRampStep>
)

object BarbellPlateCalculator {
    private val standardPlatesKg = listOf(20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    fun compute(
        targetWeightKg: Double,
        barWeightKg: Double = 20.0
    ): BarbellPlateBreakdown {
        val safeTarget = targetWeightKg.coerceAtLeast(barWeightKg)
        var remainingPerSide = ((safeTarget - barWeightKg) / 2.0).coerceAtLeast(0.0)
        val picked = mutableListOf<Double>()

        for (plate in standardPlatesKg) {
            while (remainingPerSide + 1e-6 >= plate) {
                picked += plate
                remainingPerSide = ((remainingPerSide - plate) * 100.0).roundToInt() / 100.0
            }
        }

        val perSideLoaded = picked.sum()
        val achieved = ((barWeightKg + perSideLoaded * 2.0) * 100.0).roundToInt() / 100.0
        val remainder = ((safeTarget - achieved) * 100.0).roundToInt() / 100.0

        val warmups = buildList {
            if (barWeightKg > 0.0) add(WarmupRampStep("Empty bar", barWeightKg, 10))
            if (safeTarget >= barWeightKg + 15.0) {
                add(WarmupRampStep("60% Feeder", roundToNearestPlateStep(safeTarget * 0.60, barWeightKg), 6))
            }
            if (safeTarget >= barWeightKg + 25.0) {
                add(WarmupRampStep("80% Primer", roundToNearestPlateStep(safeTarget * 0.80, barWeightKg), 3))
            }
        }

        return BarbellPlateBreakdown(
            targetWeightKg = safeTarget,
            barWeightKg = barWeightKg,
            perSideKg = perSideLoaded,
            platesPerSide = picked,
            achievedTotalKg = achieved,
            remainderKg = remainder,
            warmupSteps = warmups
        )
    }

    private fun roundToNearestPlateStep(raw: Double, floorVal: Double): Double {
        val stepped = (raw / 2.5).roundToInt() * 2.5
        return stepped.coerceAtLeast(floorVal)
    }
}

data class ExerciseStrengthPoint(
    val dateIso: String,
    val weightKg: Double,
    val repsCount: Int,
    val repsLabel: String,
    val estimated1RmKg: Double,
    /** True when this session set a new best estimated 1RM at the time it was logged. */
    val isPersonalRecord: Boolean = false
)

data class ExerciseStrengthSeries(
    val prGroupId: String,
    val exerciseName: String,
    val points: List<ExerciseStrengthPoint>,
    val bestWeightKg: Double,
    val bestEstimated1RmKg: Double
)

data class MonthlyWrappedSummary(
    val yearMonth: String,
    val monthTitle: String,
    val workoutDays: Int,
    val restDays: Int,
    val frozenDays: Int,
    val totalVolumeKg: Double,
    val tonnageAnalogy: String,
    val favoriteSplitLabel: String?,
    val bestLiftName: String?,
    val bestLiftWeightKg: Double?,
    val longestStreakDays: Int,
    val unlockedPerksCount: Int
)

data class WorkoutCompletionRecap(
    val dateIso: String,
    val dayType: WorkoutDayType,
    val completedCount: Int,
    val totalVolumeKg: Double,
    val newPrCount: Int,
    val newPrNames: List<String>,
    val currentStreakDays: Int,
    val nextPerkTitle: String?,
    val nextPerkDaysRemaining: Int?,
    val encouragementNote: String,
    val unlockedPerks: List<BoyfriendPerk> = emptyList(),
    /** What she lifted in this workout, as something fun to picture. */
    val funFact: FunFact? = null,
    val loggedSetsCount: Int = 0,
    val startedExerciseCount: Int = 0,
    val plannedExerciseCount: Int = 0,
    val isDailyPlanComplete: Boolean = true,
    /** Lifts heavier than the immediately previous session, without beating the all-time best. */
    val improvedNames: List<String> = emptyList()
)

object MilestoneEncouragements {
    private val notesBySplit: Map<WorkoutDayType, List<String>> = mapOf(
        WorkoutDayType.PULL to listOf(
            "Back and posture sessions pay off quietly every single week. Proud of your consistency!",
            "Another Pull session checked off - strong lats, strong grip, steady streak!"
        ),
        WorkoutDayType.PUSH to listOf(
            "Upper-body strength looks incredible when you stay patient with reps. Great Push day!",
            "Shoulders and chest locked in. Rest up well tonight!"
        ),
        WorkoutDayType.LEGS to listOf(
            "Legs & Peach complete! Those heavy lower-body compounds build real confidence.",
            "Lower-body work is always the toughest mentally - you showed up and crushed it."
        ),
        WorkoutDayType.PEACH_A to listOf(
            "Glute & hip thrust work done! Consistency is quietly sculpting results.",
            "Peach A finished - remember your protein & water tonight!"
        ),
        WorkoutDayType.PEACH_B to listOf(
            "Peach B checked off! Every single set counts toward that streak.",
            "Unilateral work + glute pump finished cleanly. Proud of you!"
        ),
        WorkoutDayType.REST_CARDIO to listOf(
            "Active cardio & heart health locked in - zero wasted energy.",
            "Steady movement protects endurance and speeds recovery. Nicely done!"
        ),
        WorkoutDayType.STRETCH to listOf(
            "Mobility sessions protect joints for decades. Great self-care today.",
            "Clean stretch flow completed - your hips and back will thank you tomorrow."
        )
    )

    fun noteFor(dayType: WorkoutDayType, completedCount: Int, streakDays: Int): String {
        val list = notesBySplit[dayType].orEmpty()
        if (list.isEmpty()) return "Consistent sessions build lasting momentum!"
        return list[(completedCount + streakDays) % list.size]
    }

    fun noteForSession(
        dayType: WorkoutDayType,
        completedCount: Int,
        startedCount: Int,
        loggedSetsCount: Int,
        isDailyPlanComplete: Boolean,
        streakDays: Int
    ): String {
        if (isDailyPlanComplete) return noteFor(dayType, completedCount, streakDays)
        if (loggedSetsCount <= 0 && startedCount <= 0) {
            return "No sets logged yet. Come back whenever you're ready."
        }
        val setsWord = if (loggedSetsCount == 1) "set" else "sets"
        val exWord = if (startedCount == 1) "exercise" else "exercises"
        return "Logged $loggedSetsCount $setsWord across $startedCount $exWord. Pick up the rest anytime today."
    }
}

val Exercise.defaultHoldSeconds: Int
    get() {
        val secMatch = Regex("(\\d+)\\s*s\\b", RegexOption.IGNORE_CASE).find(setsAndReps)
        if (secMatch != null) {
            return secMatch.groupValues[1].toIntOrNull()?.coerceIn(10, 300) ?: 45
        }
        return when {
            methodology == SetMethodology.TIMED_HOLD -> (defaultDurationMinutes * 60).takeIf { it > 0 } ?: 45
            isPrePostStretch -> 45
            else -> 45
        }
    }

/** True where plates go on: see [PlateLoading]. Her own switch in the guide is applied by callers. */
val Exercise.isLikelyBarbellOrRack: Boolean
    get() = plateLoading.usesPlates

val Exercise.plateLoading: PlateLoading
    get() = PlateLoading.of(name, assetFolder)
