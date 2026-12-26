package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlin.math.roundToInt

/** Shared strength maths, so Train, the PR celebration and Progress charts always agree. */
object StrengthMath {
    /**
     * Epley estimated one-rep max. Reps above 12 make the estimate unreliable, so they are
     * capped there; a single rep returns the weight itself.
     */
    fun estimatedOneRepMaxKg(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        val cappedReps = reps.coerceAtMost(12)
        return ((weightKg * (1.0 + cappedReps / 30.0)) * 10.0).roundToInt() / 10.0
    }
}

enum class PersonalRecordKind { HEAVIEST_WEIGHT, BEST_ESTIMATED_1RM }

data class PersonalRecordHit(
    val prGroupId: String,
    val exerciseName: String,
    val kind: PersonalRecordKind,
    val weightKg: Double,
    val reps: Int,
    val estimated1RmKg: Double,
    val previousBestKg: Double
)

/**
 * Decides whether a set the user just completed beats everything she has logged before for
 * the same movement group. The first time an exercise is ever logged is not a record (there
 * is nothing to beat), and sets already completed earlier the same day count as history so a
 * second identical set never celebrates twice.
 */
class DetectPersonalRecordUseCase {

    fun detect(
        logs: List<DailyWorkoutLog>,
        dateIso: String,
        prGroupId: String,
        exerciseName: String,
        groupOfExercise: (String) -> String,
        completedSet: WorkoutSetEntry,
        otherSetsToday: List<WorkoutSetEntry>
    ): PersonalRecordHit? {
        val weight = completedSet.weightKg ?: return null
        val reps = completedSet.reps ?: return null
        if (!completedSet.isCompleted || weight <= 0.0 || reps <= 0) return null

        var bestWeight = 0.0
        var bestE1rm = 0.0
        var hasHistory = false

        fun consider(w: Double?, r: Int?) {
            if (w == null || w <= 0.0) return
            hasHistory = true
            bestWeight = maxOf(bestWeight, w)
            if (r != null && r > 0) {
                bestE1rm = maxOf(bestE1rm, StrengthMath.estimatedOneRepMaxKg(w, r))
            }
        }

        logs.forEach { day ->
            if (day.dateIso == dateIso) return@forEach
            day.entries.forEach { entry ->
                if (groupOfExercise(entry.exerciseId) != prGroupId) return@forEach
                val doneSets = entry.setsDetail.filter { it.isCompleted }
                if (doneSets.isNotEmpty()) {
                    doneSets.forEach { consider(it.weightKg, it.reps) }
                } else if (entry.isCompleted) {
                    val reps = entry.completedReps
                        ?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
                    consider(entry.weightKg, reps)
                }
            }
        }
        otherSetsToday.filter { it.isCompleted }.forEach { consider(it.weightKg, it.reps) }

        if (!hasHistory) return null

        val e1rm = StrengthMath.estimatedOneRepMaxKg(weight, reps)
        return when {
            weight > bestWeight + 0.01 -> PersonalRecordHit(
                prGroupId = prGroupId,
                exerciseName = exerciseName,
                kind = PersonalRecordKind.HEAVIEST_WEIGHT,
                weightKg = weight,
                reps = reps,
                estimated1RmKg = e1rm,
                previousBestKg = bestWeight
            )
            bestE1rm > 0.0 && e1rm > bestE1rm + 0.05 -> PersonalRecordHit(
                prGroupId = prGroupId,
                exerciseName = exerciseName,
                kind = PersonalRecordKind.BEST_ESTIMATED_1RM,
                weightKg = weight,
                reps = reps,
                estimated1RmKg = e1rm,
                previousBestKg = bestE1rm
            )
            else -> null
        }
    }

    /**
     * Evaluates every completed set for an exercise on [dateIso] against all other days' history
     * and returns the strongest record hit (preferring [PersonalRecordKind.HEAVIEST_WEIGHT] over
     * [PersonalRecordKind.BEST_ESTIMATED_1RM], then highest weight/e1RM).
     * Never selects only the heaviest set up front, so lower-weight/higher-rep estimated 1RM PRs
     * and equal-weight sets with higher reps are detected accurately.
     */
    fun detectBestForSets(
        logs: List<DailyWorkoutLog>,
        dateIso: String,
        prGroupId: String,
        exerciseName: String,
        groupOfExercise: (String) -> String,
        completedSets: List<WorkoutSetEntry>,
        otherSetsToday: List<WorkoutSetEntry> = emptyList()
    ): PersonalRecordHit? {
        val hits = completedSets.filter { it.isCompleted }.mapNotNull { set ->
            detect(
                logs = logs,
                dateIso = dateIso,
                prGroupId = prGroupId,
                exerciseName = exerciseName,
                groupOfExercise = groupOfExercise,
                completedSet = set,
                otherSetsToday = otherSetsToday
            )
        }
        return hits.maxWithOrNull(
            compareBy<PersonalRecordHit>(
                { it.kind == PersonalRecordKind.HEAVIEST_WEIGHT },
                { if (it.kind == PersonalRecordKind.HEAVIEST_WEIGHT) it.weightKg else it.estimated1RmKg },
                { it.estimated1RmKg },
                { it.reps }
            )
        )
    }
}

/**
 * The date of every personal best so far, oldest first: at most one per lift and day, by the same
 * rule as [DetectPersonalRecordUseCase] (heavier, or a better estimated max, than all days before).
 */
fun personalRecordDates(
    logs: List<DailyWorkoutLog>,
    groupOfExercise: (String) -> String
): List<String> {
    class Best(var weight: Double = 0.0, var oneRepMax: Double = 0.0)

    val history = HashMap<String, Best>()
    val dates = mutableListOf<String>()
    logs.sortedBy { it.dateIso }.forEach { day ->
        val today = HashMap<String, Best>()
        day.entries.forEach entries@{ entry ->
            if (entry.muscleGroup == MuscleGroup.CARDIO) return@entries
            val doneSets = entry.setsDetail.filter { it.isCompleted }
            val lifts: List<Pair<Double?, Int?>> = when {
                doneSets.isNotEmpty() -> doneSets.map { it.weightKg to it.reps }
                entry.isCompleted -> listOf(
                    entry.weightKg to entry.completedReps?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
                )
                else -> emptyList()
            }
            lifts.forEach { (weight, reps) ->
                if (weight == null || weight <= 0.0) return@forEach
                val best = today.getOrPut(groupOfExercise(entry.exerciseId)) { Best() }
                best.weight = maxOf(best.weight, weight)
                best.oneRepMax = maxOf(best.oneRepMax, StrengthMath.estimatedOneRepMaxKg(weight, reps ?: 0))
            }
        }
        today.forEach { (group, best) ->
            val before = history[group]
            if (before == null) {
                history[group] = best
                return@forEach
            }
            if (best.weight > before.weight + 0.01 ||
                (before.oneRepMax > 0.0 && best.oneRepMax > before.oneRepMax + 0.05)
            ) {
                dates += day.dateIso
            }
            before.weight = maxOf(before.weight, best.weight)
            before.oneRepMax = maxOf(before.oneRepMax, best.oneRepMax)
        }
    }
    return dates
}
