package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlin.math.floor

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
    /** How much lighter an eased set is. Rounded down to the nearest 0.5 kg. */
    const val EASE_FRACTION = 0.10
    private const val WEIGHT_STEP_KG = 0.5
    private const val EASED_REP_DROP = 2

    fun baseTarget(previousWeightKg: Double?, previousRepsLabel: String?, defaultReps: Int): SetTarget {
        val weight = previousWeightKg?.takeIf { it > 0.0 }
        val reps = previousRepsLabel?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
            ?: defaultReps
        return SetTarget(weightKg = weight, reps = reps.coerceAtLeast(1))
    }

    /** Targets only ever soften when the feature is on AND she said it felt hard. */
    fun shouldEase(flexEnabled: Boolean, effort: EffortRating?): Boolean =
        flexEnabled && effort == EffortRating.HARD

    fun ease(target: SetTarget): SetTarget {
        if (target.isEased) return target
        val weight = target.weightKg
        if (weight != null && weight > WEIGHT_STEP_KG) {
            var eased = floor(weight * (1.0 - EASE_FRACTION) / WEIGHT_STEP_KG) * WEIGHT_STEP_KG
            if (eased >= weight) eased = weight - WEIGHT_STEP_KG
            return SetTarget(weightKg = roundKg(eased), reps = target.reps, isEased = true)
        }
        // Bodyweight (or a near-empty bar): ease the reps instead.
        return SetTarget(
            weightKg = weight,
            reps = (target.reps - EASED_REP_DROP).coerceAtLeast(1),
            isEased = true
        )
    }

    fun targetFor(
        previousWeightKg: Double?,
        previousRepsLabel: String?,
        defaultReps: Int,
        flexEnabled: Boolean,
        effort: EffortRating?
    ): SetTarget {
        val base = baseTarget(previousWeightKg, previousRepsLabel, defaultReps)
        return if (shouldEase(flexEnabled, effort)) ease(base) else base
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
    fun isFullyLogged(entry: ExerciseLogEntry?): Boolean {
        if (entry == null) return false
        val detail = entry.setsDetail
        return if (detail.isNotEmpty()) detail.all { it.isCompleted } else entry.isCompleted
    }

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
            effort = entry?.effort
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
