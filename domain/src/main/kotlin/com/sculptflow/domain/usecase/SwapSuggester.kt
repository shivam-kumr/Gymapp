package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint

/** One alternative on the "Machine taken?" sheet. */
data class SwapOption(
    val exercise: Exercise,
    /** How often she picked this one when the same exercise was busy before. */
    val timesPicked: Int,
    val lastPickedDateIso: String?,
    /** Her last session on this alternative (or its movement group), when she has one. */
    val lastHint: PreviousPerformanceHint?,
    /** Same movement group as the original: records and goals carry over. */
    val sharesRecords: Boolean,
    /** The weight to start from: her own last weight here, or the original's when they share records. */
    val suggestedStartKg: Double?
) {
    val isUsual: Boolean get() = timesPicked >= 2
    val wasLastPick: Boolean get() = timesPicked == 1
}

/**
 * Picks the 2–3 swaps to offer when a machine is taken, and carries her history over:
 *  1. the swap she has picked before for this exercise comes first ("Your usual swap");
 *  2. then the same movement where she has her own numbers, so she starts at a known weight;
 *  3. then the rest in the repository's order (hand-picked swaps first, then same movement).
 *
 * Stretches and mobility drills are never offered for a lift, whatever muscle they are tagged with.
 * The exception is what she chose herself from the full list: that is offered again as it is.
 */
object SwapSuggester {

    fun suggest(
        original: Exercise,
        candidates: List<Exercise>,
        logs: List<DailyWorkoutLog>,
        groupOf: (String) -> String,
        originalHint: PreviousPerformanceHint?,
        excludeIds: Set<String> = emptySet(),
        beforeDateIso: String? = null,
        limit: Int = 3,
        exerciseById: (String) -> Exercise? = { null }
    ): List<SwapOption> {
        val isCardio = original.muscleGroup == MuscleGroup.CARDIO
        val pastLogs = logs
            .filter { beforeDateIso == null || it.dateIso < beforeDateIso }
            .sortedByDescending { it.dateIso }

        // How often each alternative replaced this exercise before, and when last.
        val picks = HashMap<String, Int>()
        val lastPicked = HashMap<String, String>()
        pastLogs.forEach { log ->
            val replacement = log.swappedExerciseIds[original.id] ?: return@forEach
            picks[replacement] = (picks[replacement] ?: 0) + 1
            if (replacement !in lastPicked) lastPicked[replacement] = log.dateIso
        }

        val sensible = candidates
            .asSequence()
            .filter { it.id != original.id && it.id !in excludeIds && !it.isPrePostStretch }
            .filter { (it.muscleGroup == MuscleGroup.CARDIO) == isCardio }
            .filter { !SwapQuality.isMobilityDrill(it) || SwapQuality.isMobilityDrill(original) }
        val ownPicks = picks.keys
            .mapNotNull(exerciseById)
            .filter { it.id != original.id && it.id !in excludeIds }
        val pool = (sensible + ownPicks).distinctBy { it.id }.toList()
        if (pool.isEmpty()) return emptyList()

        val originalGroup = groupOf(original.id)
        val options = pool.mapIndexed { index, candidate ->
            val group = groupOf(candidate.id)
            val hint = lastHintFor(group, pastLogs, groupOf)
            val shares = group == originalGroup
            val start = hint?.weightKg ?: if (shares) originalHint?.weightKg else null
            index to SwapOption(
                exercise = candidate,
                timesPicked = picks[candidate.id] ?: 0,
                lastPickedDateIso = lastPicked[candidate.id],
                lastHint = hint,
                sharesRecords = shares,
                suggestedStartKg = start
            )
        }

        return options
            .sortedWith(
                compareByDescending<Pair<Int, SwapOption>> { it.second.timesPicked }
                    .thenByDescending { it.second.lastPickedDateIso ?: "" }
                    .thenByDescending { it.second.lastHint != null && SwapMatcher.sameMovement(original, it.second.exercise) }
                    .thenBy { it.first }
            )
            .map { it.second }
            .take(limit)
    }

    /** Her most recent logged session for a movement group, with its top ticked set. */
    fun lastHintFor(
        prGroupId: String,
        logsNewestFirst: List<DailyWorkoutLog>,
        groupOf: (String) -> String
    ): PreviousPerformanceHint? {
        logsNewestFirst.forEach { log ->
            val entry = log.entries
                .filter { it.isCompleted && groupOf(it.exerciseId) == prGroupId }
                .maxByOrNull { e -> e.setsDetail.filter { it.isCompleted }.mapNotNull { it.weightKg }.maxOrNull() ?: e.weightKg ?: 0.0 }
                ?: return@forEach
            val ticked = entry.setsDetail.filter { it.isCompleted }
            val top = ticked.maxByOrNull { it.weightKg ?: 0.0 }
            val weight = top?.weightKg ?: entry.weightKg
            val reps = if (ticked.isNotEmpty()) {
                ticked.mapNotNull { it.reps }.takeIf { it.isNotEmpty() }?.joinToString(",")
            } else {
                entry.completedReps
            }
            return PreviousPerformanceHint(
                prGroupId = prGroupId,
                weightKg = weight?.takeIf { it > 0.0 },
                repsLabel = reps,
                dateIso = log.dateIso
            )
        }
        return null
    }
}
