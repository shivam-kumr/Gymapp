package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlin.math.round

/** The weight and reps a set is planned at when she ticks it without typing anything. */
data class SetTarget(
    val weightKg: Double?,
    val reps: Int,
    /** True when the target was eased because she marked the exercise Hard. */
    val isEased: Boolean = false
)

/**
 * One source of truth for "what is this set planned at". The live workout screen and the
 * lock-screen notification both use it, so a set ticked in either place is logged identically.
 */
object SetTargetPlanner {
    /** How much lighter an eased set is, snapped to practical gym increments. */
    const val EASE_FRACTION = 0.10
    private const val MIN_EASEABLE_KG = 1.0
    private const val EASED_REP_DROP = 2

    fun baseTarget(previousWeightKg: Double?, previousRepsLabel: String?, defaultReps: Int): SetTarget {
        val weight = previousWeightKg?.takeIf { it > 0.0 }
        val reps = previousRepsLabel?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
            ?: defaultReps
        return SetTarget(weightKg = weight, reps = reps.coerceAtLeast(1))
    }

    /**
     * Hard always eases the sets she hasn't done yet. Cycle-aware training only adds the cycle
     * notes and learns her pattern; it no longer decides whether Hard does anything.
     * [flexEnabled] is kept so callers don't change, but it is not used.
     */
    @Suppress("UNUSED_PARAMETER")
    fun shouldEase(flexEnabled: Boolean, effort: EffortRating?): Boolean =
        effort == EffortRating.HARD

    /**
     * Practical gym weight step for easing: 5 kg at 50 kg+, 2.5 kg at 10–49.9 kg, and 1 kg below
     * 10 kg, so Hard never lands on awkward numbers like 29 kg or 72 kg.
     */
    internal fun gymStepKg(rawKg: Double): Double = when {
        rawKg >= 50.0 -> 5.0
        rawKg >= 10.0 -> 2.5
        else -> 1.0
    }

    fun ease(target: SetTarget): SetTarget {
        if (target.isEased) return target
        val weight = target.weightKg
        if (weight != null && weight > MIN_EASEABLE_KG) {
            val raw = weight * (1.0 - EASE_FRACTION)
            val step = gymStepKg(raw)
            var eased = round(raw / step) * step
            if (eased >= weight) {
                val dropStep = gymStepKg(weight)
                eased = weight - dropStep
                if (eased <= 0.0) eased = weight - step
            }
            if (eased > 0.0) {
                return SetTarget(weightKg = roundKg(eased), reps = target.reps, isEased = true)
            }
        }
        // Bodyweight (or a near-empty load): ease the reps instead.
        return SetTarget(
            weightKg = weight,
            reps = (target.reps - EASED_REP_DROP).coerceAtLeast(1),
            isEased = true
        )
    }

    /**
     * Open sets follow the weight she is using today: after a set at 19.5 kg the next one is planned
     * at 19.5 kg, not at last time's 12 kg. Easing starts from today's heaviest set, so ticking
     * eased sets never eases them a second time.
     */
    fun targetFor(
        previousWeightKg: Double?,
        previousRepsLabel: String?,
        defaultReps: Int,
        flexEnabled: Boolean,
        effort: EffortRating?,
        todaySets: List<WorkoutSetEntry> = emptyList()
    ): SetTarget {
        val base = baseTarget(previousWeightKg, previousRepsLabel, defaultReps)
        val todayWeights = todaySets.filter { it.isCompleted }.mapNotNull { set -> set.weightKg?.takeIf { it > 0.0 } }
        return if (shouldEase(flexEnabled, effort)) {
            ease(base.copy(weightKg = todayWeights.maxOrNull() ?: base.weightKg))
        } else {
            base.copy(weightKg = todayWeights.lastOrNull() ?: base.weightKg)
        }
    }

    /** Fills what she didn't type with the plan. Anything she typed is never overwritten. */
    fun fillForCompletion(set: WorkoutSetEntry, target: SetTarget): WorkoutSetEntry =
        set.copy(
            weightKg = set.weightKg ?: target.weightKg,
            reps = set.reps ?: target.reps,
            isCompleted = true
        )

    private fun roundKg(value: Double): Double = kotlin.math.round(value * 1000.0) / 1000.0
}

/** One exercise of the live workout, with what she did last time. */
data class LivePlanExercise(
    val exercise: Exercise,
    val previousWeightKg: Double? = null,
    val previousRepsLabel: String? = null,
    /** Rest after a set, already resolved from the exercise or her default. */
    val restSeconds: Int = 90
) {
    val isResistance: Boolean
        get() = !exercise.isPrePostStretch && exercise.muscleGroup != MuscleGroup.CARDIO
}

data class LiveWorkoutPlan(
    val dateIso: String,
    val dayType: WorkoutDayType,
    val exercises: List<LivePlanExercise>,
    val flexEnabled: Boolean = false
)

/** What the next tap of "Done" would log. */
data class LiveSetTarget(
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val totalSets: Int,
    val weightKg: Double?,
    val reps: Int?,
    val isResistance: Boolean,
    val isEased: Boolean,
    val durationMinutes: Int = 0
)

object LiveWorkoutPlanner {

    /** The sets shown for an exercise: what she saved, or the default number of empty sets. */
    fun plannedSets(saved: List<WorkoutSetEntry>, defaultSets: Int): List<WorkoutSetEntry> =
        saved.ifEmpty { (1..defaultSets.coerceIn(1, 8)).map { WorkoutSetEntry(setNumber = it) } }

    /** Every planned set is ticked (or the exercise was ticked as a whole). */
    fun isFullyLogged(entry: ExerciseLogEntry?): Boolean = entry?.isFullyLogged == true

    /**
     * What to show under the rest timer: the next set of the same exercise while sets remain
     * ("Set 3 of 4 · Hip Thrust"), otherwise [nextExerciseName].
     */
    fun nextUpLabel(exerciseName: String, sets: List<WorkoutSetEntry>, nextExerciseName: String?): String? {
        val open = sets.indexOfFirst { !it.isCompleted }
        return if (open >= 0) "Set ${open + 1} of ${sets.size} · $exerciseName" else nextExerciseName
    }

    /**
     * Ticks a whole exercise at once. Open fields are filled from the previous set (or [target]) and
     * tracked per field ([WorkoutSetEntry.autoFilledWeight] / [WorkoutSetEntry.autoFilledReps]) so
     * unticking the whole card restores untouched planned fields cleanly—preserving anything she
     * manually entered, including mixed cases like manual weight with blank reps.
     */
    fun toggleAllSets(sets: List<WorkoutSetEntry>, target: SetTarget): List<WorkoutSetEntry> {
        if (sets.all { it.isCompleted }) {
            return sets.map { set ->
                set.copy(
                    weightKg = if (set.autoFilledWeight) null else set.weightKg,
                    reps = if (set.autoFilledReps) null else set.reps,
                    isCompleted = false,
                    autoFilledWeight = false,
                    autoFilledReps = false
                )
            }
        }
        var last = sets.lastOrNull { it.isCompleted }
        return sets.map { set ->
            if (set.isCompleted) {
                set.also { last = it }
            } else {
                val fillWeight = set.weightKg == null
                val fillReps = set.reps == null
                set.copy(
                    weightKg = set.weightKg ?: last?.weightKg ?: target.weightKg,
                    reps = set.reps ?: last?.reps ?: target.reps,
                    isCompleted = true,
                    autoFilledWeight = fillWeight,
                    autoFilledReps = fillReps
                ).also { last = it }
            }
        }
    }

    /** Rough minutes for the exercises that are still open: working time plus rest for each set. */
    fun estimatedMinutesLeft(
        exercises: List<Exercise>,
        entries: Map<String, ExerciseLogEntry>,
        defaultRestSeconds: Int
    ): Int {
        val seconds = exercises.sumOf { exercise ->
            val entry = entries[exercise.id]
            if (isFullyLogged(entry)) return@sumOf 0
            if (exercise.muscleGroup == MuscleGroup.CARDIO || exercise.isPrePostStretch) {
                return@sumOf exercise.defaultDurationMinutes.coerceAtLeast(1) * 60
            }
            val open = plannedSets(entry?.setsDetail.orEmpty(), exercise.defaultSets).count { !it.isCompleted }
            val rest = exercise.defaultRestSeconds.takeIf { it > 0 } ?: defaultRestSeconds
            open * (WORK_SECONDS_PER_SET + rest)
        }
        if (seconds == 0) return 0
        return (((seconds / 60.0) / 5.0).let { kotlin.math.ceil(it) } * 5).toInt()
    }

    private const val WORK_SECONDS_PER_SET = 40

    private fun isStretchStyle(plan: LiveWorkoutPlan, item: LivePlanExercise): Boolean =
        plan.dayType == WorkoutDayType.STRETCH || item.exercise.isPrePostStretch

    fun isDone(plan: LiveWorkoutPlan, item: LivePlanExercise, log: DailyWorkoutLog?): Boolean =
        if (isStretchStyle(plan, item)) {
            item.exercise.id in log?.completedStretchIds.orEmpty()
        } else {
            isFullyLogged(log?.entries?.firstOrNull { it.exerciseId == item.exercise.id })
        }

    fun isWorkoutDone(plan: LiveWorkoutPlan, log: DailyWorkoutLog?): Boolean =
        plan.exercises.isNotEmpty() && plan.exercises.all { isDone(plan, it, log) }

    /**
     * The exercise "Done" acts on: the one she's looking at if it still has sets left, otherwise
     * the next unfinished one after it (wrapping round), or null when everything is logged.
     */
    fun focus(plan: LiveWorkoutPlan, log: DailyWorkoutLog?, preferredExerciseId: String?): LivePlanExercise? {
        val list = plan.exercises
        if (list.isEmpty()) return null
        val start = list.indexOfFirst { it.exercise.id == preferredExerciseId }.takeIf { it >= 0 } ?: 0
        val ordered = list.drop(start) + list.take(start)
        return ordered.firstOrNull { !isDone(plan, it, log) }
    }

    /** The next unfinished exercise after [currentExerciseId], skipping the current one. */
    fun nextAfter(plan: LiveWorkoutPlan, log: DailyWorkoutLog?, currentExerciseId: String): LivePlanExercise? {
        val list = plan.exercises
        val idx = list.indexOfFirst { it.exercise.id == currentExerciseId }
        val ordered = if (idx >= 0) list.drop(idx + 1) + list.take(idx) else list
        return ordered.firstOrNull { it.exercise.id != currentExerciseId && !isDone(plan, it, log) }
    }

    fun targetFor(item: LivePlanExercise, entry: ExerciseLogEntry?, flexEnabled: Boolean): SetTarget =
        SetTargetPlanner.targetFor(
            previousWeightKg = item.previousWeightKg,
            previousRepsLabel = item.previousRepsLabel,
            defaultReps = item.exercise.defaultReps,
            flexEnabled = flexEnabled,
            effort = entry?.effort,
            todaySets = entry?.setsDetail.orEmpty()
        )

    fun nextTarget(plan: LiveWorkoutPlan, item: LivePlanExercise, log: DailyWorkoutLog?): LiveSetTarget? {
        if (isDone(plan, item, log)) return null
        val exercise = item.exercise
        if (!item.isResistance || isStretchStyle(plan, item)) {
            return LiveSetTarget(
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                setNumber = 1,
                totalSets = 1,
                weightKg = null,
                reps = null,
                isResistance = false,
                isEased = false,
                durationMinutes = exercise.defaultDurationMinutes
            )
        }
        val entry = log?.entries?.firstOrNull { it.exerciseId == exercise.id }
        val sets = plannedSets(entry?.setsDetail.orEmpty(), exercise.defaultSets)
        val openIndex = sets.indexOfFirst { !it.isCompleted }
        if (openIndex < 0) return null
        val open = sets[openIndex]
        val target = targetFor(item, entry, plan.flexEnabled)
        return LiveSetTarget(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            setNumber = openIndex + 1,
            totalSets = sets.size,
            weightKg = open.weightKg ?: target.weightKg,
            reps = open.reps ?: target.reps,
            isResistance = true,
            isEased = target.isEased && (open.weightKg == null || open.reps == null)
        )
    }

    /** The exercise's sets after ticking the next open one exactly as planned, or null if none is open. */
    fun setsAfterCompletingNext(
        plan: LiveWorkoutPlan,
        item: LivePlanExercise,
        log: DailyWorkoutLog?
    ): List<WorkoutSetEntry>? {
        val entry = log?.entries?.firstOrNull { it.exerciseId == item.exercise.id }
        val sets = plannedSets(entry?.setsDetail.orEmpty(), item.exercise.defaultSets)
        val openIndex = sets.indexOfFirst { !it.isCompleted }
        if (openIndex < 0) return null
        val target = targetFor(item, entry, plan.flexEnabled)
        return sets.mapIndexed { index, set ->
            if (index == openIndex) SetTargetPlanner.fillForCompletion(set, target) else set
        }
    }
}

/**
 * Filter-independent evaluation of a day's workout completion against the complete resolved daily
 * plan (swaps, removals, and custom additions already applied; muscle filter NOT applied).
 */
data class DailyPlanCompletionResult(
    val plannedCount: Int,
    val completedPlannedCount: Int,
    val startedCount: Int,
    val loggedSetsCount: Int,
    val isDailyPlanComplete: Boolean
)

object WorkoutPlanCompletion {
    fun evaluate(
        plannedExercises: List<Exercise>,
        dayType: WorkoutDayType,
        dayLog: DailyWorkoutLog?
    ): DailyPlanCompletionResult {
        val entriesById = dayLog?.entries.orEmpty().associateBy { it.exerciseId }
        val completedStretches = dayLog?.completedStretchIds.orEmpty()
        val isStretchDay = dayType == WorkoutDayType.STRETCH

        val requiredExercises = if (isStretchDay) {
            plannedExercises
        } else {
            plannedExercises.filter { !it.isPrePostStretch }
        }.distinctBy { it.id }

        val completedPlannedCount = requiredExercises.count { ex ->
            if (isStretchDay || ex.isPrePostStretch) {
                ex.id in completedStretches
            } else {
                entriesById[ex.id]?.isFullyLogged == true
            }
        }

        val startedEntries = dayLog?.entries.orEmpty().filter { entry ->
            entry.isFullyLogged ||
                entry.setsDetail.any { it.isCompleted } ||
                (entry.isCompleted && entry.setsDetail.isEmpty())
        }
        val loggedSetsCount = startedEntries.sumOf { entry ->
            entry.setsDetail.count { it.isCompleted }.takeIf { it > 0 } ?: (entry.completedSets ?: 1)
        }
        val startedStretchCount = if (isStretchDay) {
            requiredExercises.count { it.id in completedStretches }
        } else {
            0
        }
        val startedCount = if (isStretchDay) {
            startedStretchCount
        } else {
            startedEntries.size
        }

        val plannedCount = requiredExercises.size
        val isComplete = plannedCount > 0 && completedPlannedCount == plannedCount
        return DailyPlanCompletionResult(
            plannedCount = plannedCount,
            completedPlannedCount = completedPlannedCount,
            startedCount = startedCount,
            loggedSetsCount = if (isStretchDay) startedStretchCount else loggedSetsCount,
            isDailyPlanComplete = isComplete
        )
    }
}

/**
 * Computes concise temporary feedback when the user explicitly selects Hard and the existing
 * [SetTargetPlanner] actually eases one or more eligible remaining sets.
 * Returns `null` when no remaining set exists, all remaining values are protected manual inputs,
 * or nothing actually changed.
 */
object DifficultyFeedback {
    data class AdjustmentResult(
        val changedSetCount: Int,
        val isBodyweightReps: Boolean,
        val unifiedWeightKg: Double?,
        val unifiedReps: Int?,
        val message: String
    )

    fun evaluateHardAdjustment(
        previousWeightKg: Double?,
        previousRepsLabel: String?,
        defaultReps: Int,
        flexEnabled: Boolean,
        currentEffort: EffortRating?,
        sets: List<WorkoutSetEntry>,
        formatWeight: (Double) -> String
    ): AdjustmentResult? {
        if (currentEffort == EffortRating.HARD) return null
        val openSets = sets.filter { !it.isCompleted }
        if (openSets.isEmpty()) return null

        val beforeTarget = SetTargetPlanner.targetFor(
            previousWeightKg = previousWeightKg,
            previousRepsLabel = previousRepsLabel,
            defaultReps = defaultReps,
            flexEnabled = flexEnabled,
            effort = currentEffort,
            todaySets = sets
        )
        val afterTarget = SetTargetPlanner.targetFor(
            previousWeightKg = previousWeightKg,
            previousRepsLabel = previousRepsLabel,
            defaultReps = defaultReps,
            flexEnabled = flexEnabled,
            effort = EffortRating.HARD,
            todaySets = sets
        )

        var weightChangedCount = 0
        var repsChangedCount = 0
        val changedWeights = mutableSetOf<Double>()
        val changedReps = mutableSetOf<Int>()

        val changedSets = openSets.count { set ->
            val beforeW = set.weightKg ?: beforeTarget.weightKg
            val afterW = set.weightKg ?: afterTarget.weightKg
            val beforeR = set.reps ?: beforeTarget.reps
            val afterR = set.reps ?: afterTarget.reps
            val wChanged = set.weightKg == null && beforeW != null && afterW != null &&
                kotlin.math.abs(afterW - beforeW) > 0.001
            val rChanged = set.reps == null && afterR != beforeR
            if (wChanged) {
                weightChangedCount++
                changedWeights += afterW!!
            }
            if (rChanged) {
                repsChangedCount++
                changedReps += afterR
            }
            wChanged || rChanged
        }

        if (changedSets == 0) return null

        val countPrefix = when {
            changedSets == 1 -> "1 remaining set eased"
            changedSets < openSets.size -> "$changedSets remaining sets eased"
            else -> "Remaining sets eased"
        }

        val isBwRepsOnly = weightChangedCount == 0 && repsChangedCount > 0
        return when {
            !isBwRepsOnly && repsChangedCount == 0 && changedWeights.size == 1 -> {
                val w = changedWeights.first()
                AdjustmentResult(
                    changedSetCount = changedSets,
                    isBodyweightReps = false,
                    unifiedWeightKg = w,
                    unifiedReps = null,
                    message = "$countPrefix to ${formatWeight(w)}"
                )
            }
            isBwRepsOnly && changedReps.size == 1 -> {
                val r = changedReps.first()
                AdjustmentResult(
                    changedSetCount = changedSets,
                    isBodyweightReps = true,
                    unifiedWeightKg = null,
                    unifiedReps = r,
                    message = "$countPrefix to $r ${if (r == 1) "rep" else "reps"}"
                )
            }
            else -> AdjustmentResult(
                changedSetCount = changedSets,
                isBodyweightReps = isBwRepsOnly,
                unifiedWeightKg = null,
                unifiedReps = null,
                message = countPrefix
            )
        }
    }
}
