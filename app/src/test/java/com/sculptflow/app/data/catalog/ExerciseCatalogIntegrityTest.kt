package com.sculptflow.app.data.catalog

import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class ExerciseCatalogIntegrityTest {

    private val repo = ExerciseRepositoryImpl()

    @Test
    fun `every workout day type has exercises and mandatory stretches`() {
        WorkoutDayType.entries.forEach { dayType ->
            val exercises = repo.getExercisesForDay(dayType)
            assertTrue(exercises.isNotEmpty(), "Expected exercises for $dayType")
            val stretches = repo.getMandatoryStretchesForDay(dayType)
            assertTrue(stretches.isNotEmpty(), "Expected mandatory stretches for $dayType")
        }
    }

    @Test
    fun `every exercise and stretch has valid youtube watch url and unique id`() {
        val all = repo.getAllExercises() + repo.getAllStretches()
        assertEquals(all.size, all.map { it.id }.distinct().size, "Duplicate exercise IDs found")

        all.forEach { ex ->
            assertTrue(
                ex.youtubeUrl.startsWith("https://www.youtube.com/watch?v="),
                "Invalid YouTube URL for ${ex.id}: ${ex.youtubeUrl}"
            )
            assertTrue(ex.formCues.isNotEmpty(), "Missing form cues for ${ex.id}")
        }
    }

    @Test
    fun `every exercise asset folder has bundled start and finish images`() {
        val assetsRoot = File("src/main/assets/exercises").takeIf { it.exists() }
            ?: File("app/src/main/assets/exercises")
        assertTrue(assetsRoot.exists(), "Assets folder not found at ${assetsRoot.absolutePath}")

        val all = repo.getAllExercises() + repo.getAllStretches()
        all.forEach { ex ->
            val dir = File(assetsRoot, ex.assetFolder)
            val startImg = File(dir, "0.jpg")
            val finishImg = File(dir, "1.jpg")
            assertTrue(startImg.exists() && startImg.length() > 500L, "Missing 0.jpg for ${ex.id} (${ex.assetFolder})")
            assertTrue(finishImg.exists() && finishImg.length() > 500L, "Missing 1.jpg for ${ex.id} (${ex.assetFolder})")
        }
    }

    @Test
    fun `fittr catalog loads all 831 exercises with details video links thumbnails and keeps default routines clean`() {
        val defaultAll = repo.getAllExercises() + repo.getAllStretches()
        assertTrue(defaultAll.none { it.isCatalogExtra }, "Default routines must not auto-include Fittr catalog extras")

        val catalog = repo.getCatalogExercises()
        val fittrExtras = catalog.filter { it.isCatalogExtra }
        assertEquals(831, fittrExtras.size, "Expected 831 extracted Fittr catalog exercises")
        assertEquals(catalog.size, catalog.map { it.id }.distinct().size, "Duplicate IDs in full catalog")

        fittrExtras.forEach { ex ->
            assertTrue(ex.name.isNotBlank(), "Blank name for ${ex.id}")
            assertTrue(ex.guidance.isNotBlank(), "Blank guidance for ${ex.id}")
            assertTrue(ex.formCues.isNotEmpty(), "Missing form cues for ${ex.id}")
            assertTrue(
                ex.youtubeUrl.startsWith("https://www.youtube.com/watch?v="),
                "Invalid YouTube URL for ${ex.id}: ${ex.youtubeUrl}"
            )
            assertTrue(
                ex.thumbnailUrl.startsWith("https://img.youtube.com/vi/"),
                "Invalid thumbnail URL for ${ex.id}: ${ex.thumbnailUrl}"
            )
        }
    }
}
