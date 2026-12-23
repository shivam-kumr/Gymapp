package com.sculptflow.app.data.catalog

import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.usecase.SwapMatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class ExerciseSwapCatalogIntegrityTest {

    private val repo = ExerciseRepositoryImpl()

    @Test
    fun `every extra swap exercise has unique id youtube link form cues and a picture`() {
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
            if (ex.assetFolder.isBlank()) {
                assertTrue(ex.thumbnailUrl.startsWith("https://"), "No picture for ${ex.id}")
                return@forEach
            }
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
                val picked = ExerciseSwapCatalog.swapIdsByExerciseId.getValue(lift.id)
                assertEquals(picked.filter { it !in planIds }.take(3), options.map { it.exercise.id }, lift.name)
                assertTrue(options.none { com.sculptflow.domain.usecase.SwapQuality.isMobilityDrill(it.exercise) })
            }
        }
    }

    @Test
    fun `hand-picked swaps all exist and none is in the same day's plan`() {
        val days = listOf(WorkoutDayType.PULL, WorkoutDayType.PUSH, WorkoutDayType.LEGS)
            .map { day -> repo.getExercisesForDay(day).map { it.id }.toSet() }
        ExerciseSwapCatalog.swapIdsByExerciseId.forEach { (id, swaps) ->
            swaps.forEach { assertTrue(repo.getExerciseById(it) != null, "$id -> $it is not in the library") }
            days.filter { id in it }.forEach { plan ->
                assertTrue(swaps.none { it in plan }, "$id swaps to something already in the plan")
            }
        }
    }

    @Test
    fun `a library exercise gets the same movement at other stations first`() {
        fun top(id: String) = repo.getSwapAlternatives(id).take(3)
        val report = java.io.File("build/swap-report.txt").apply { parentFile.mkdirs() }
        val catalog = repo.getCatalogExercises().filter { !it.isPrePostStretch }
        report.writeText(catalog.joinToString("\n") { ex ->
            "${ex.muscleGroup} | ${SwapMatcher.patternOf(ex)} | ${SwapMatcher.stationOf(ex)} | ${ex.name} -> " +
                top(ex.id).joinToString(" / ") { it.name }
        })
        catalog.filter { SwapMatcher.patternOf(it) != null }.forEach { ex ->
            val swaps = top(ex.id)
            val sameMove = catalog.count { it.id != ex.id && SwapMatcher.sameMovement(ex, it) }
            if (sameMove >= 3 && ex.id !in ExerciseSwapCatalog.swapIdsByExerciseId) {
                assertTrue(swaps.all { SwapMatcher.sameMovement(ex, it) }, "${ex.name} -> ${swaps.map { it.name }}")
            }
        }
    }
}
