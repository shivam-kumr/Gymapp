package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WorkoutPlanCompletionTest {

    private fun ex(
        id: String,
        day: WorkoutDayType = WorkoutDayType.LEGS,
        muscle: MuscleGroup = MuscleGroup.GLUTES,
        isStretch: Boolean = false
    ) = Exercise(
        id = id,
        name = id,
        dayType = day,
        muscleGroup = muscle,
        setsAndReps = "3 × 10",
        isMustPerform = true,
        methodology = SetMethodology.STRAIGHT,
        restPeriodLabel = "90s",
        defaultRestSeconds = 90,
        guidance = "",
        formCues = emptyList(),
        assetFolder = "",
        youtubeUrl = "",
        youtubeAuthor = "",
        isPrePostStretch = isStretch,
        defaultSets = 3,
        defaultReps = 10
    )

    private fun fullEntry(id: String, muscle: MuscleGroup = MuscleGroup.GLUTES, setsCount: Int = 3) =
        ExerciseLogEntry(
            id = "2026-12-27__$id",
            dateIso = "2026-12-27",
            exerciseId = id,
            exerciseName = id,
            dayType = WorkoutDayType.LEGS,
            muscleGroup = muscle,
            isCompleted = true,
            weightKg = 40.0,
            completedSets = setsCount,
            completedReps = "10",
            setsDetail = (1..setsCount).map { WorkoutSetEntry(it, 40.0, 10, true) }
        )

    private fun partialEntry(id: String) = ExerciseLogEntry(
        id = "2026-12-27__$id",
        dateIso = "2026-12-27",
        exerciseId = id,
        exerciseName = id,
        dayType = WorkoutDayType.LEGS,
        muscleGroup = MuscleGroup.GLUTES,
        isCompleted = true,
        weightKg = 40.0,
        completedSets = 1,
        completedReps = "10",
        setsDetail = listOf(
            WorkoutSetEntry(1, 40.0, 10, true),
            WorkoutSetEntry(2, null, null, false),
            WorkoutSetEntry(3, null, null, false)
        )
    )

    @Test
    fun `completing 2 calves exercises does not complete a 15 exercise daily plan`() {
        val calves = listOf(ex("calf_1", muscle = MuscleGroup.CALVES), ex("calf_2", muscle = MuscleGroup.CALVES))
        val others = (1..13).map { ex("leg_$it", muscle = MuscleGroup.GLUTES) }
        val fullPlan = calves + others
        val log = DailyWorkoutLog(
            dateIso = "2026-12-27",
            dayType = WorkoutDayType.LEGS,
            entries = calves.map { fullEntry(it.id, muscle = MuscleGroup.CALVES) }
        )

        val result = WorkoutPlanCompletion.evaluate(fullPlan, WorkoutDayType.LEGS, log)
        assertEquals(15, result.plannedCount)
        assertEquals(2, result.completedPlannedCount)
        assertEquals(2, result.startedCount)
        assertEquals(6, result.loggedSetsCount)
        assertFalse(result.isDailyPlanComplete)
    }

    @Test
    fun `partial exercise logs sets without counting as finished`() {
        val plan = listOf(ex("ex_1"), ex("ex_2"))
        val log = DailyWorkoutLog(
            dateIso = "2026-12-27",
            dayType = WorkoutDayType.LEGS,
            entries = listOf(partialEntry("ex_1"))
        )

        val result = WorkoutPlanCompletion.evaluate(plan, WorkoutDayType.LEGS, log)
        assertEquals(2, result.plannedCount)
        assertEquals(0, result.completedPlannedCount)
        assertEquals(1, result.startedCount)
        assertEquals(1, result.loggedSetsCount)
        assertFalse(result.isDailyPlanComplete)
    }

    @Test
    fun `entirely completed workout marks daily plan complete`() {
        val plan = (1..15).map { ex("leg_$it") }
        val log = DailyWorkoutLog(
            dateIso = "2026-12-27",
            dayType = WorkoutDayType.LEGS,
            entries = plan.map { fullEntry(it.id) }
        )

        val result = WorkoutPlanCompletion.evaluate(plan, WorkoutDayType.LEGS, log)
        assertEquals(15, result.plannedCount)
        assertEquals(15, result.completedPlannedCount)
        assertTrue(result.isDailyPlanComplete)
    }

    @Test
    fun `swapped, custom, and unrelated same-day entries match strictly by planned identity`() {
        // Resolved daily plan has swap_replacement instead of original, plus custom_add; removed_ex is absent.
        val resolvedPlan = listOf(ex("swap_replacement"), ex("custom_add"))
        val log = DailyWorkoutLog(
            dateIso = "2026-12-27",
            dayType = WorkoutDayType.LEGS,
            swappedExerciseIds = mapOf("original_ex" to "swap_replacement"),
            entries = listOf(
                fullEntry("swap_replacement"),
                fullEntry("unrelated_push_ex", muscle = MuscleGroup.CHEST)
            )
        )

        // 2 completed entries exist in the log, but only 1 matches the resolved plan!
        val partial = WorkoutPlanCompletion.evaluate(resolvedPlan, WorkoutDayType.LEGS, log)
        assertEquals(2, partial.plannedCount)
        assertEquals(1, partial.completedPlannedCount)
        assertFalse(partial.isDailyPlanComplete)

        // Once the custom exercise is also completed, the resolved plan is complete.
        val completeLog = log.copy(entries = log.entries + fullEntry("custom_add"))
        val complete = WorkoutPlanCompletion.evaluate(resolvedPlan, WorkoutDayType.LEGS, completeLog)
        assertEquals(2, complete.completedPlannedCount)
        assertTrue(complete.isDailyPlanComplete)
    }

    @Test
    fun `cardio and stretch days evaluate completion accurately`() {
        val cardioPlan = listOf(
            ex("incline_walk", day = WorkoutDayType.REST_CARDIO, muscle = MuscleGroup.CARDIO),
            ex("pre_stretch", day = WorkoutDayType.REST_CARDIO, muscle = MuscleGroup.STRETCH_HIP, isStretch = true)
        )
        val cardioLog = DailyWorkoutLog(
            dateIso = "2026-12-27",
            dayType = WorkoutDayType.REST_CARDIO,
            entries = listOf(fullEntry("incline_walk", muscle = MuscleGroup.CARDIO, setsCount = 1))
        )
        val cardioRes = WorkoutPlanCompletion.evaluate(cardioPlan, WorkoutDayType.REST_CARDIO, cardioLog)
        assertEquals(1, cardioRes.plannedCount)
        assertEquals(1, cardioRes.completedPlannedCount)
        assertTrue(cardioRes.isDailyPlanComplete)

        val stretchPlan = listOf(
            ex("stretch_1", day = WorkoutDayType.STRETCH, isStretch = true),
            ex("stretch_2", day = WorkoutDayType.STRETCH, isStretch = true)
        )
        val stretchLog = DailyWorkoutLog(
            dateIso = "2026-12-27",
            dayType = WorkoutDayType.STRETCH,
            entries = emptyList(),
            completedStretchIds = setOf("stretch_1")
        )
        val stretchPartial = WorkoutPlanCompletion.evaluate(stretchPlan, WorkoutDayType.STRETCH, stretchLog)
        assertEquals(2, stretchPartial.plannedCount)
        assertEquals(1, stretchPartial.completedPlannedCount)
        assertFalse(stretchPartial.isDailyPlanComplete)

        val stretchDone = WorkoutPlanCompletion.evaluate(
            stretchPlan,
            WorkoutDayType.STRETCH,
            stretchLog.copy(completedStretchIds = setOf("stretch_1", "stretch_2"))
        )
        assertTrue(stretchDone.isDailyPlanComplete)
    }
}
