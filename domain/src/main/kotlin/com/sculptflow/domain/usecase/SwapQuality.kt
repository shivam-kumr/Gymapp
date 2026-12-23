package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.Exercise

/**
 * How well an exercise works as a stand-in for a lift. The big catalog tags a few stretches and
 * mobility drills with a muscle ("ankle mobility" is filed under quads), and lists everything
 * alphabetically, so the first matches are rarely the useful ones in a gym.
 */
object SwapQuality {
    private val drill = Regex("\\b(mobility|stretch|stretches|stretching)\\b", RegexOption.IGNORE_CASE)
    private val warmUpLike = Regex("\\b(rotations?|holds?|taps?|reachout|pulse|jumps?|hiit)\\b", RegexOption.IGNORE_CASE)
    private val gymEquipment = Regex(
        "\\b(barbell|dumbbells?|db|smith|cable|pulley|lever|machine|kettlebell|seated|leg press|hack|pendulum)\\b",
        RegexOption.IGNORE_CASE
    )
    private val homeProps = Regex("\\b(backpack|chair|ball|band|tube|towel|bottle|wall|sofa|mini)\\b", RegexOption.IGNORE_CASE)

    /** A stretch or mobility move: never a replacement for a working set. */
    fun isMobilityDrill(exercise: Exercise): Boolean = drill.containsMatchIn(exercise.name)

    /** Lower is better: gym equipment, then bodyweight, then home props, then warm-up style moves. */
    fun rank(exercise: Exercise): Int = when {
        warmUpLike.containsMatchIn(exercise.name) -> 3
        homeProps.containsMatchIn(exercise.name) -> 2
        gymEquipment.containsMatchIn(exercise.name) -> 0
        else -> 1
    }
}
