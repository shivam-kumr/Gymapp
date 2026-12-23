package com.sculptflow.app.data.catalog

import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class ExerciseSwapCatalogIntegrityTest {

    private val repo = ExerciseRepositoryImpl()

    @Test
    fun `every extra swap exercise has unique id youtube link form cues and bundled assets`() {
        val mainIds = (repo.getAllExercises() + repo.getAllStretches()).map { it.id }.toSet()
        val swaps = ExerciseSwapCatalog.extraSwapExercises
        assertEquals(swaps.size, swaps.map { it.id }.distinct().size, "Duplicate swap IDs")

        val assetsRoot = File("src/main/assets/exercises").takeIf { it.exists() }
            ?: File("app/src/main/assets/exercises")
        assertTrue(assetsRoot.exists(), "Assets folder missing")

        swaps.forEach { ex ->
            assertTrue(ex.id !in mainIds, "Swap ID ${ex.id} collides with main catalog")
            assertTrue(ex.youtubeUrl.startsWith("https://www.youtube.com/watch?v="))
            assertTrue(ex.formCues.isNotEmpty())
            val dir = File(assetsRoot, ex.assetFolder)
            assertTrue(File(dir, "0.jpg").length() > 500L, "Missing 0.jpg for ${ex.id}")
            assertTrue(File(dir, "1.jpg").length() > 500L, "Missing 1.jpg for ${ex.id}")
        }
    }

    @Test
    fun `every gym lift and cardio exercise resolves at least one swap alternative`() {
        val targetDays = listOf(
            WorkoutDayType.PULL,
            WorkoutDayType.PUSH,
            WorkoutDayType.LEGS,
            WorkoutDayType.REST_CARDIO
        )
        targetDays.forEach { dayType ->
            repo.getExercisesForDay(dayType).forEach { ex ->
                val alts = repo.getSwapAlternatives(ex.id)
                assertTrue(alts.isNotEmpty(), "No swap alternatives resolved for ${ex.id}")
                assertTrue(alts.none { it.id == ex.id }, "Swap list included self for ${ex.id}")
            }
        }
    }

    @Test
    fun `every lift still has three real swaps once today's plan is taken out`() {
        listOf(WorkoutDayType.PULL, WorkoutDayType.PUSH, WorkoutDayType.LEGS).forEach { day ->
            val plan = repo.getExercisesForDay(day)
            val planIds = plan.map { it.id }.toSet()
            plan.filter { it.muscleGroup != com.sculptflow.domain.model.MuscleGroup.CARDIO }.forEach { lift ->
                val options = com.sculptflow.domain.usecase.SwapSuggester.suggest(
                    original = lift,
                    candidates = repo.getSwapAlternatives(lift.id),
                    logs = emptyList(),
                    groupOf = { id -> repo.getExerciseById(id)?.prGroupId ?: id },
                    originalHint = null,
                    excludeIds = planIds
                )
                println("${lift.name} -> ${options.map { it.exercise.name }}")
                assertEquals(3, options.size, "Too few swaps for ${lift.name}")
                assertTrue(options.none { com.sculptflow.domain.usecase.SwapQuality.isMobilityDrill(it.exercise) })
            }
        }
    }
}
