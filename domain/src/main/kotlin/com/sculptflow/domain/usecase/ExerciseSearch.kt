package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup

/**
 * Search over the whole exercise list for the swap picker. Forgiving about how gym names are
 * typed: word order, "db" for dumbbell, "pull down" for pulldown and plurals all match.
 */
class ExerciseSearch(exercises: List<Exercise>) {

    private class Entry(val exercise: Exercise) {
        val name = normalise(exercise.name)
        val nameJoined = name.replace(" ", "")
        val pattern = SwapMatcher.patternOf(exercise)
        val extra = normalise(exercise.muscleGroup.label + " " + exercise.categoryLabel.orEmpty())
    }

    private val entries = exercises.map(::Entry)

    /**
     * With no words typed, the best stand-ins for [original] come first, then its muscle, then the
     * rest by name. With words, every word has to match and names that start with them come first.
     */
    fun find(query: String, original: Exercise, muscle: MuscleGroup? = null): List<Exercise> {
        val pool = entries.filter { it.exercise.id != original.id && (muscle == null || it.exercise.muscleGroup == muscle) }
        val phrase = normalise(query)
        val pattern = SwapMatcher.patternOf(original)
        val closeness = compareBy<Entry>(
            { pattern == null || it.pattern != pattern },
            { it.exercise.muscleGroup != original.muscleGroup },
            { it.name }
        )
        if (phrase.isEmpty()) return pool.sortedWith(closeness).map { it.exercise }

        val tokens = phrase.split(' ').map { if (it.length > 3) it.removeSuffix("s") else it }
        val joined = phrase.replace(" ", "")
        return pool
            .filter { e ->
                e.nameJoined.contains(joined) || tokens.all { e.name.contains(it) || e.extra.contains(it) }
            }
            .sortedWith(
                compareBy<Entry>({ !it.name.startsWith(phrase) }, { !tokens.all { t -> it.name.contains(t) } })
                    .then(closeness)
            )
            .map { it.exercise }
    }

    private companion object {
        val separators = Regex("[^a-z0-9]+")
        val aliases = mapOf("db" to "dumbbell", "bb" to "barbell", "kb" to "kettlebell", "rdl" to "romanian deadlift")

        fun normalise(text: String): String = text.lowercase()
            .split(separators)
            .filter { it.isNotEmpty() }
            .joinToString(" ") { aliases[it] ?: it }
    }
}
