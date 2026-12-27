package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.WorkoutSetEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DifficultyFeedbackTest {

    private fun fmtKg(kg: Double): String =
        if (kg % 1.0 == 0.0) "${kg.toInt()} kg" else "$kg kg"

    @Test
    fun `hard eases weighted open sets and formats message accurately`() {
        val sets = listOf(
            WorkoutSetEntry(1, weightKg = 80.0, reps = 10, isCompleted = true),
            WorkoutSetEntry(2, weightKg = null, reps = null, isCompleted = false),
            WorkoutSetEntry(3, weightKg = null, reps = null, isCompleted = false)
        )
        val res = DifficultyFeedback.evaluateHardAdjustment(
            previousWeightKg = 80.0,
            previousRepsLabel = "10",
            defaultReps = 10,
            flexEnabled = false,
            currentEffort = null,
            sets = sets,
            formatWeight = ::fmtKg
        )
        assertNotNull(res)
        assertEquals(2, res!!.changedSetCount)
        assertFalse(res.isBodyweightReps)
        assertEquals(70.0, res.unifiedWeightKg)
        assertEquals("Remaining sets eased to 70 kg", res.message)
    }

    @Test
    fun `hard eases bodyweight repetitions accurately`() {
        val sets = listOf(
            WorkoutSetEntry(1, weightKg = null, reps = 15, isCompleted = true),
            WorkoutSetEntry(2, weightKg = null, reps = null, isCompleted = false),
            WorkoutSetEntry(3, weightKg = null, reps = null, isCompleted = false)
        )
        val res = DifficultyFeedback.evaluateHardAdjustment(
            previousWeightKg = null,
            previousRepsLabel = "15",
            defaultReps = 15,
            flexEnabled = false,
            currentEffort = null,
            sets = sets,
            formatWeight = ::fmtKg
        )
        assertNotNull(res)
        assertTrue(res!!.isBodyweightReps)
        assertEquals(13, res.unifiedReps)
        assertEquals("Remaining sets eased to 13 reps", res.message)
    }

    @Test
    fun `hard returns decimal and lbs formatted values cleanly`() {
        val sets = listOf(
            WorkoutSetEntry(1, weightKg = 20.0, reps = 10, isCompleted = true),
            WorkoutSetEntry(2, weightKg = null, reps = null, isCompleted = false)
        )
        val res = DifficultyFeedback.evaluateHardAdjustment(
            previousWeightKg = 20.0,
            previousRepsLabel = "10",
            defaultReps = 10,
            flexEnabled = false,
            currentEffort = null,
            sets = sets,
            formatWeight = { kg -> "${"%.1f".format(kg * 2.20462)} lbs" }
        )
        assertNotNull(res)
        assertEquals(17.5, res!!.unifiedWeightKg)
        assertTrue(res.message.startsWith("1 remaining set eased to "))
        assertTrue(res.message.endsWith("lbs"))
    }

    @Test
    fun `mixed manual and open sets only report eligible eased subset`() {
        val sets = listOf(
            WorkoutSetEntry(1, weightKg = 40.0, reps = 10, isCompleted = true),
            WorkoutSetEntry(2, weightKg = 42.5, reps = 10, isCompleted = false), // fully manual
            WorkoutSetEntry(3, weightKg = null, reps = 10, isCompleted = false)  // open weight
        )
        val res = DifficultyFeedback.evaluateHardAdjustment(
            previousWeightKg = 40.0,
            previousRepsLabel = "10",
            defaultReps = 10,
            flexEnabled = false,
            currentEffort = null,
            sets = sets,
            formatWeight = ::fmtKg
        )
        assertNotNull(res)
        assertEquals(1, res!!.changedSetCount)
        assertEquals("1 remaining set eased to 35 kg", res.message)
    }

    @Test
    fun `hard returns null when duplicate, no open sets, or all remaining sets are manual`() {
        val open = listOf(
            WorkoutSetEntry(1, weightKg = 40.0, reps = 10, isCompleted = true),
            WorkoutSetEntry(2, weightKg = null, reps = null, isCompleted = false)
        )
        assertNull(
            DifficultyFeedback.evaluateHardAdjustment(
                40.0, "10", 10, false, EffortRating.HARD, open, ::fmtKg
            )
        )

        val allDone = open.map { it.copy(isCompleted = true, weightKg = 40.0, reps = 10) }
        assertNull(
            DifficultyFeedback.evaluateHardAdjustment(
                40.0, "10", 10, false, null, allDone, ::fmtKg
            )
        )

        val allManual = listOf(
            WorkoutSetEntry(1, weightKg = 40.0, reps = 10, isCompleted = true),
            WorkoutSetEntry(2, weightKg = 45.0, reps = 8, isCompleted = false),
            WorkoutSetEntry(3, weightKg = 45.0, reps = 8, isCompleted = false)
        )
        assertNull(
            DifficultyFeedback.evaluateHardAdjustment(
                40.0, "10", 10, false, null, allManual, ::fmtKg
            )
        )
    }

    @Test
    fun `manual weight only on bodyweight lift still reports rep change`() {
        val sets = listOf(
            WorkoutSetEntry(1, weightKg = 0.0, reps = 12, isCompleted = true),
            WorkoutSetEntry(2, weightKg = 0.0, reps = null, isCompleted = false)
        )
        val res = DifficultyFeedback.evaluateHardAdjustment(
            previousWeightKg = null,
            previousRepsLabel = "12",
            defaultReps = 12,
            flexEnabled = false,
            currentEffort = null,
            sets = sets,
            formatWeight = ::fmtKg
        )
        assertNotNull(res)
        assertEquals("1 remaining set eased to 10 reps", res!!.message)
    }
}
