package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SwapSuggesterTest {

    private fun ex(id: String, muscle: MuscleGroup = MuscleGroup.BACK, group: String = id) = Exercise(
        id = id,
        name = id.replace('_', ' '),
        dayType = WorkoutDayType.PULL,
        muscleGroup = muscle,
        setsAndReps = "3 × 10",
        isMustPerform = false,
        methodology = SetMethodology.STRAIGHT,
        restPeriodLabel = "90 sec",
        defaultRestSeconds = 90,
        guidance = "",
        formCues = emptyList(),
        assetFolder = "",
        youtubeUrl = "",
        youtubeAuthor = "",
        prGroupId = group
    )

    private val latPulldown = ex("lat_pulldown", group = "vertical_pull")
    private val vGrip = ex("v_grip_pulldown", group = "vertical_pull")
    private val assisted = ex("assisted_pullups")
    private val seatedRow = ex("seated_row")
    private val incline = ex("incline_walk", MuscleGroup.CARDIO)
    private val all = listOf(latPulldown, vGrip, assisted, seatedRow, incline)
    private val groupOf: (String) -> String = { id -> all.firstOrNull { it.id == id }?.prGroupId ?: id }

    private fun log(dateIso: String, swaps: Map<String, String> = emptyMap(), vararg done: Pair<String, Double>) =
        DailyWorkoutLog(
            dateIso = dateIso,
            dayType = WorkoutDayType.PULL,
            swappedExerciseIds = swaps,
            entries = done.map { (id, kg) ->
                ExerciseLogEntry(
                    id = "${dateIso}__$id",
                    dateIso = dateIso,
                    exerciseId = id,
                    exerciseName = id,
                    dayType = WorkoutDayType.PULL,
                    muscleGroup = MuscleGroup.BACK,
                    isCompleted = true,
                    setsDetail = listOf(
                        WorkoutSetEntry(1, kg - 5, 12, true),
                        WorkoutSetEntry(2, kg, 10, true),
                        WorkoutSetEntry(3, kg + 10, 8, false)
                    )
                )
            }
        )

    @Test
    fun `her usual swap comes first, then ones with her own numbers`() {
        val logs = listOf(
            log("2026-12-01", mapOf("lat_pulldown" to "assisted_pullups"), "assisted_pullups" to 20.0),
            log("2026-12-08", mapOf("lat_pulldown" to "assisted_pullups")),
            log("2026-12-10", emptyMap(), "cable_pulldown" to 35.0)
        )
        val options = SwapSuggester.suggest(
            original = latPulldown,
            candidates = listOf(vGrip, ex("cable_pulldown"), assisted, incline),
            logs = logs,
            groupOf = groupOf,
            originalHint = null
        )
        assertEquals(listOf("assisted_pullups", "cable_pulldown", "v_grip_pulldown"), options.map { it.exercise.id })
        assertTrue(options[0].isUsual)
        assertEquals("2026-12-08", options[0].lastPickedDateIso)
    }

    @Test
    fun `her own numbers only count for the same movement`() {
        val oneArmPulldown = ex("one_arm_pulldown")
        val logs = listOf(log("2026-12-10", emptyMap(), "seated_row" to 35.0, "one_arm_pulldown" to 15.0))
        val options = SwapSuggester.suggest(
            latPulldown, listOf(vGrip, seatedRow, oneArmPulldown), logs, { it }, null
        )
        assertEquals(listOf("one_arm_pulldown", "v_grip_pulldown", "seated_row"), options.map { it.exercise.id })
    }

    @Test
    fun `something she chose from the full list is offered again`() {
        val squat = ex("goblet_squat", MuscleGroup.QUADS)
        val logs = listOf(log("2026-12-10", mapOf("lat_pulldown" to "goblet_squat")))
        fun suggest(exclude: Set<String>) = SwapSuggester.suggest(
            latPulldown, listOf(vGrip), logs, groupOf, null, excludeIds = exclude,
            exerciseById = { id -> squat.takeIf { it.id == id } }
        ).map { it.exercise.id }
        assertEquals(listOf("goblet_squat", "v_grip_pulldown"), suggest(emptySet()))
        assertEquals(listOf("v_grip_pulldown"), suggest(setOf("goblet_squat")))
    }

    @Test
    fun `cardio is never offered for a lift and the limit is three`() {
        val options = SwapSuggester.suggest(latPulldown, all, emptyList(), groupOf, null)
        assertTrue(options.none { it.exercise.muscleGroup == MuscleGroup.CARDIO })
        assertTrue(options.size <= 3)
        assertTrue(options.none { it.exercise.id == latPulldown.id })
    }

    @Test
    fun `start weight is her own last top ticked set, ignoring unticked ones`() {
        val logs = listOf(log("2026-12-10", emptyMap(), "seated_row" to 35.0))
        val option = SwapSuggester.suggest(latPulldown, listOf(seatedRow), logs, groupOf, null).single()
        assertEquals(35.0, option.suggestedStartKg)
        assertEquals("12,10", option.lastHint?.repsLabel)
    }

    @Test
    fun `same movement group carries the original's weight and records over`() {
        val hint = PreviousPerformanceHint("vertical_pull", 40.0, "10", "2026-12-15")
        val option = SwapSuggester.suggest(latPulldown, listOf(vGrip), emptyList(), groupOf, hint).single()
        assertTrue(option.sharesRecords)
        assertEquals(40.0, option.suggestedStartKg)
    }

    @Test
    fun `a different movement with no history starts empty`() {
        val hint = PreviousPerformanceHint("vertical_pull", 40.0, "10", "2026-12-15")
        val option = SwapSuggester.suggest(latPulldown, listOf(seatedRow), emptyList(), groupOf, hint).single()
        assertNull(option.suggestedStartKg)
    }

    @Test
    fun `today's own swap does not count as a habit`() {
        val logs = listOf(log("2026-12-22", mapOf("lat_pulldown" to "seated_row")))
        val options = SwapSuggester.suggest(
            latPulldown, listOf(vGrip, seatedRow), logs, groupOf, null,
            excludeIds = emptySet(), beforeDateIso = "2026-12-22"
        )
        assertEquals(0, options.first { it.exercise.id == "seated_row" }.timesPicked)
    }

    @Test
    fun `a mobility drill filed under the same muscle is never offered for a lift`() {
        val ankle = ex("ankle_mobility")
        val latStretch = ex("bent_over_lat_stretch")
        val options = SwapSuggester.suggest(latPulldown, listOf(ankle, latStretch, seatedRow), emptyList(), groupOf, null)
        assertEquals(listOf("seated_row"), options.map { it.exercise.id })
    }

    @Test
    fun `gym equipment ranks before bodyweight, home props and warm-up moves`() {
        val names = listOf("Shoulder_Rotations", "Backpack_Squats", "Lunges", "Barbell_Squat")
        val ranked = names.map { ex(it) }.sortedBy { SwapQuality.rank(it) }.map { it.id }
        assertEquals(listOf("Barbell_Squat", "Lunges", "Backpack_Squats", "Shoulder_Rotations"), ranked)
    }
}
