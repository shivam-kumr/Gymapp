package com.sculptflow.app.platform

import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.usecase.LiveSetTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WorkoutNotificationFormatterTest {

    private val hipThrust = LiveSetTarget(
        exerciseId = "hip_thrust",
        exerciseName = "Hip Thrust",
        setNumber = 2,
        totalSets = 4,
        weightKg = 12.5,
        reps = 10,
        isResistance = true,
        isEased = false
    )

    @Test
    fun `working set shows exercise, set of total and planned load`() {
        val content = WorkoutNotificationFormatter.liveContent(hipThrust, false, 0, 0, WeightUnit.KG, "workout")
        assertEquals("Hip Thrust", content.title)
        assertEquals("Set 2 of 4 · 12.5 kg × 10", content.text)
        assertTrue(content.showDone)
        assertTrue(content.showEdit)
        assertFalse(content.showRestControls)
        assertEquals(1, content.progressDone)
        assertEquals(4, content.progressMax)
        assertEquals("hip_thrust", content.focusExerciseId)
    }

    @Test
    fun `resting shows the countdown and what is next, with Done still available`() {
        val content = WorkoutNotificationFormatter.liveContent(hipThrust, false, 72, 90, WeightUnit.KG, "workout")
        assertEquals("Rest 1:12", content.title)
        assertEquals("Next: Hip Thrust · Set 2 of 4 · 12.5 kg × 10", content.text)
        assertTrue(content.isResting)
        assertTrue(content.showDone)
        assertTrue(content.showRestControls)
        assertFalse(content.showEdit)
    }

    @Test
    fun `bodyweight, pounds and cardio lines read naturally`() {
        assertEquals(
            "Set 1 of 3 · 12 reps",
            WorkoutNotificationFormatter.plannedLine(hipThrust.copy(setNumber = 1, totalSets = 3, weightKg = null, reps = 12), WeightUnit.KG)
        )
        assertEquals(
            "Set 2 of 4 · 27.6 lbs × 10",
            WorkoutNotificationFormatter.plannedLine(hipThrust, WeightUnit.LBS)
        )
        val cardio = hipThrust.copy(isResistance = false, weightKg = null, reps = null, durationMinutes = 20)
        assertEquals("20 min · tap Done when you finish", WorkoutNotificationFormatter.plannedLine(cardio, WeightUnit.KG))
    }

    @Test
    fun `everything logged offers Finish instead of Done`() {
        val content = WorkoutNotificationFormatter.liveContent(null, true, 0, 0, WeightUnit.KG, "workout")
        assertEquals("All sets done", content.title)
        assertTrue(content.showFinish)
        assertFalse(content.showDone)
    }

    @Test
    fun `plain rest timer outside a live workout keeps its old look`() {
        val content = WorkoutNotificationFormatter.restOnlyContent("Rest Timer", 65, 90, "Leg Press")
        assertEquals("Rest Timer · 1:05", content.title)
        assertEquals("Next: Leg Press", content.text)
        assertFalse(content.isLiveWorkout)
        assertFalse(content.showDone)
    }

    @Test
    fun `summary text`() {
        assertEquals("6 exercises · 18 sets · 52 min", WorkoutNotificationFormatter.summaryText(6, 18, 52))
        assertEquals("1 exercise", WorkoutNotificationFormatter.summaryText(1, 0, 0))
    }
}
