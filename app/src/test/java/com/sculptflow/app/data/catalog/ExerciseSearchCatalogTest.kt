package com.sculptflow.app.data.catalog

import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.usecase.ExerciseSearch
import com.sculptflow.domain.usecase.SwapMatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The swap picker's search, on the real exercise list. */
class ExerciseSearchCatalogTest {
    private val repo = ExerciseRepositoryImpl()
    private val all = repo.getCatalogExercises().filter { !it.isPrePostStretch }
    private val search = ExerciseSearch(all)
    private val legPress = requireNotNull(repo.getExerciseById("legs_leg_press"))
    private fun names(query: String, muscle: MuscleGroup? = null) = search.find(query, legPress, muscle).map { it.name }

    @Test
    fun `an empty search lists every other exercise, closest first`() {
        val found = search.find("", legPress)
        assertTrue(all.size > 800, "catalog: ${all.size}")
        assertEquals(all.size - 1, found.size)
        assertTrue(found.take(10).all { SwapMatcher.sameMovement(legPress, it) })
        assertTrue(found.none { it.id == legPress.id })
    }

    @Test
    fun `gym shorthand, plurals, spacing and word order all match`() {
        assertTrue("Dumbbell Goblet Squats" in names("db goblet squat"))
        assertTrue("Dumbbell Goblet Squats" in names("squats goblet"))
        assertTrue("V-Grip Pulldown" in names("pull down"))
        assertTrue("Lat Pulldown (Shoulder Width)" in names("lat pull down"))
        assertTrue("The Romanian Deadlift" in names("rdl"))
        assertTrue(names("zzzz").isEmpty())
    }

    @Test
    fun `the muscle filter keeps to that muscle`() {
        val found = search.find("curl", legPress, MuscleGroup.BICEPS)
        assertTrue(found.isNotEmpty() && found.all { it.muscleGroup == MuscleGroup.BICEPS })
    }
}
