package com.sculptflow.app.presentation.train

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.usecase.LiveWorkoutPlanner
import com.sculptflow.domain.usecase.WorkoutPlanCompletion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrainDailySummaryFilterTest {

    private fun ex(
        id: String,
        day: WorkoutDayType = WorkoutDayType.LEGS,
        muscle: MuscleGroup = MuscleGroup.GLUTES,
        isMust: Boolean = true,
        isStretch: Boolean = false,
        defaultSets: Int = 3,
        defaultRestSeconds: Int = 90,
        durationMinutes: Int = 0
    ) = Exercise(
        id = id,
        name = id,
        dayType = day,
        muscleGroup = muscle,
        setsAndReps = "$defaultSets × 10",
        isMustPerform = isMust,
        methodology = SetMethodology.STRAIGHT,
        restPeriodLabel = "${defaultRestSeconds}s",
        defaultRestSeconds = defaultRestSeconds,
        guidance = "",
        formCues = emptyList(),
        assetFolder = "",
        youtubeUrl = "",
        youtubeAuthor = "",
        isPrePostStretch = isStretch,
        defaultSets = defaultSets,
        defaultReps = 10,
        defaultDurationMinutes = durationMinutes
    )

    private fun fullEntry(id: String, muscle: MuscleGroup = MuscleGroup.GLUTES, sets: Int = 3) =
        ExerciseLogEntry(
            id = "2026-12-27__$id",
            dateIso = "2026-12-27",
            exerciseId = id,
            exerciseName = id,
            dayType = WorkoutDayType.LEGS,
            muscleGroup = muscle,
            isCompleted = true,
            weightKg = 40.0,
            completedSets = sets,
            completedReps = "10",
            setsDetail = (1..sets).map { WorkoutSetEntry(it, 40.0, 10, true) }
        )

    private fun partialEntry(id: String, muscle: MuscleGroup = MuscleGroup.GLUTES) =
        ExerciseLogEntry(
            id = "2026-12-27__$id",
            dateIso = "2026-12-27",
            exerciseId = id,
            exerciseName = id,
            dayType = WorkoutDayType.LEGS,
            muscleGroup = muscle,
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

    private val calves = listOf(
        ex("calf_1", muscle = MuscleGroup.CALVES, isMust = false),
        ex("calf_2", muscle = MuscleGroup.CALVES, isMust = false)
    )
    private val glutes = (1..6).map { ex("glute_$it", muscle = MuscleGroup.GLUTES, isMust = it <= 3) }
    private val quads = (1..4).map { ex("quad_$it", muscle = MuscleGroup.QUADS, isMust = it <= 2) }
    private val hams = (1..3).map { ex("ham_$it", muscle = MuscleGroup.HAMSTRINGS, isMust = it == 1) }
    private val fullLegsPlan = calves + glutes + quads + hams // 15 exercises total, 6 key lifts

    @Test
    fun `15-exercise plan with 2 completed calves stays 2 of 15 when filtered to calves`() {
        val entries = calves.associate { it.id to fullEntry(it.id, muscle = MuscleGroup.CALVES) }
        val state = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = MuscleGroup.CALVES,
            exercises = calves,
            allExercises = fullLegsPlan,
            logEntriesByExerciseId = entries
        )

        assertEquals(2, state.exercises.size)
        assertEquals(15, state.planExerciseCount)
        assertEquals(2, state.completedExerciseCount)
        assertTrue(state.hasLoggedWork)
        assertEquals(6, state.mustExercisesRemaining)
        assertFalse(state.isWorkoutComplete)
        assertEquals(
            LiveWorkoutPlanner.estimatedMinutesLeft(fullLegsPlan, entries, state.defaultRestSeconds),
            state.estimatedMinutesLeft
        )
    }

    @Test
    fun `filter hiding completed exercises keeps progress, hasLoggedWork, and duration unchanged`() {
        val entries = calves.associate { it.id to fullEntry(it.id, muscle = MuscleGroup.CALVES) }
        val unfiltered = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = null,
            exercises = fullLegsPlan,
            allExercises = fullLegsPlan,
            logEntriesByExerciseId = entries
        )
        val filteredToGlutes = unfiltered.copy(
            selectedMuscleFilter = MuscleGroup.GLUTES,
            exercises = glutes
        )

        assertEquals(unfiltered.planExerciseCount, filteredToGlutes.planExerciseCount)
        assertEquals(unfiltered.completedExerciseCount, filteredToGlutes.completedExerciseCount)
        assertEquals(unfiltered.hasLoggedWork, filteredToGlutes.hasLoggedWork)
        assertEquals(unfiltered.mustExercisesRemaining, filteredToGlutes.mustExercisesRemaining)
        assertEquals(unfiltered.estimatedMinutesLeft, filteredToGlutes.estimatedMinutesLeft)
        assertEquals(unfiltered.isWorkoutComplete, filteredToGlutes.isWorkoutComplete)
    }

    @Test
    fun `filter showing only incomplete exercises still reports completed work from other muscles`() {
        val entries = (calves + quads).associate { it.id to fullEntry(it.id, muscle = it.muscleGroup) }
        val state = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = MuscleGroup.HAMSTRINGS,
            exercises = hams,
            allExercises = fullLegsPlan,
            logEntriesByExerciseId = entries
        )

        assertEquals(6, state.completedExerciseCount)
        assertEquals(15, state.planExerciseCount)
        assertTrue(state.hasLoggedWork)
        assertEquals(4, state.mustExercisesRemaining) // 3 glutes + 1 ham
        assertFalse(state.isWorkoutComplete)
    }

    @Test
    fun `switching repeatedly between filters and clearing filter never alters daily summary`() {
        val entries = (calves + glutes.take(2)).associate { it.id to fullEntry(it.id, muscle = it.muscleGroup) }
        val baseline = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = null,
            exercises = fullLegsPlan,
            allExercises = fullLegsPlan,
            logEntriesByExerciseId = entries
        )

        val filterSequence = listOf(
            MuscleGroup.CALVES to calves,
            MuscleGroup.QUADS to quads,
            MuscleGroup.HAMSTRINGS to hams,
            MuscleGroup.GLUTES to glutes,
            MuscleGroup.CALVES to calves,
            null to fullLegsPlan
        )
        filterSequence.forEach { (filter, visible) ->
            val current = baseline.copy(selectedMuscleFilter = filter, exercises = visible)
            assertEquals(4, current.completedExerciseCount)
            assertEquals(15, current.planExerciseCount)
            assertTrue(current.hasLoggedWork)
            assertEquals(4, current.mustExercisesRemaining)
            assertEquals(baseline.estimatedMinutesLeft, current.estimatedMinutesLeft)
            assertFalse(current.isWorkoutComplete)
        }
    }

    @Test
    fun `partially logged exercise sets hasLoggedWork without counting as a completed exercise`() {
        val entries = mapOf("calf_1" to partialEntry("calf_1", muscle = MuscleGroup.CALVES))
        val state = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = MuscleGroup.GLUTES, // hides the partial calf exercise
            exercises = glutes,
            allExercises = fullLegsPlan,
            logEntriesByExerciseId = entries
        )

        assertEquals(0, state.completedExerciseCount)
        assertEquals(15, state.planExerciseCount)
        assertTrue(state.hasLoggedWork)
        assertFalse(state.isWorkoutComplete)
        assertEquals(6, state.mustExercisesRemaining)
    }

    @Test
    fun `completing all 15 exercises while filtered marks daily workout complete`() {
        val entries = fullLegsPlan.associate { it.id to fullEntry(it.id, muscle = it.muscleGroup) }
        val state = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = MuscleGroup.CALVES,
            exercises = calves,
            allExercises = fullLegsPlan,
            logEntriesByExerciseId = entries
        )

        assertEquals(15, state.completedExerciseCount)
        assertEquals(15, state.planExerciseCount)
        assertEquals(0, state.mustExercisesRemaining)
        assertEquals(0, state.estimatedMinutesLeft)
        assertTrue(state.hasLoggedWork)
        assertTrue(state.isWorkoutComplete)
    }

    @Test
    fun `swapped and custom exercises in resolved plan are counted accurately regardless of filter`() {
        val swapped = ex("swap_rdl", muscle = MuscleGroup.HAMSTRINGS, isMust = true)
        val custom = ex("custom_abs", muscle = MuscleGroup.ABS_CORE, isMust = false)
        val resolved = listOf(calves.first(), swapped, custom)
        val entries = mapOf(
            calves.first().id to fullEntry(calves.first().id, muscle = MuscleGroup.CALVES),
            swapped.id to fullEntry(swapped.id, muscle = MuscleGroup.HAMSTRINGS)
        )
        val state = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = MuscleGroup.CALVES,
            exercises = listOf(calves.first()),
            allExercises = resolved,
            swappedOriginalByDisplayedId = mapOf(swapped.id to ex("orig_ham", muscle = MuscleGroup.HAMSTRINGS)),
            customAddedExerciseIds = setOf(custom.id),
            logEntriesByExerciseId = entries
        )

        assertEquals(2, state.completedExerciseCount)
        assertEquals(3, state.planExerciseCount)
        assertEquals(0, state.mustExercisesRemaining)
        assertFalse(state.isWorkoutComplete)

        val doneState = state.copy(
            logEntriesByExerciseId = entries + (custom.id to fullEntry(custom.id, muscle = MuscleGroup.ABS_CORE))
        )
        assertTrue(doneState.isWorkoutComplete)
        assertEquals(3, doneState.completedExerciseCount)
    }

    @Test
    fun `cardio and stretch days evaluate completion and exclude pre-post stretches on cardio days`() {
        val cardio = ex("walk_30", day = WorkoutDayType.REST_CARDIO, muscle = MuscleGroup.CARDIO, durationMinutes = 30)
        val preStretch = ex("hip_open", day = WorkoutDayType.REST_CARDIO, muscle = MuscleGroup.STRETCH_HIP, isStretch = true)
        val cardioState = TrainUiState(
            selectedDayType = WorkoutDayType.REST_CARDIO,
            exercises = listOf(cardio, preStretch),
            allExercises = listOf(cardio, preStretch),
            logEntriesByExerciseId = mapOf(cardio.id to fullEntry(cardio.id, muscle = MuscleGroup.CARDIO, sets = 1))
        )
        assertEquals(1, cardioState.planExerciseCount)
        assertEquals(1, cardioState.completedExerciseCount)
        assertTrue(cardioState.isWorkoutComplete)

        val s1 = ex("stretch_1", day = WorkoutDayType.STRETCH, isStretch = true)
        val s2 = ex("stretch_2", day = WorkoutDayType.STRETCH, isStretch = true)
        val stretchPartial = TrainUiState(
            selectedDayType = WorkoutDayType.STRETCH,
            exercises = listOf(s1),
            allExercises = listOf(s1, s2),
            completedStretchIds = setOf(s1.id)
        )
        assertEquals(2, stretchPartial.planExerciseCount)
        assertEquals(1, stretchPartial.completedExerciseCount)
        assertTrue(stretchPartial.hasLoggedWork)
        assertFalse(stretchPartial.isWorkoutComplete)

        val stretchDone = stretchPartial.copy(completedStretchIds = setOf(s1.id, s2.id))
        assertTrue(stretchDone.isWorkoutComplete)
    }

    @Test
    fun `TrainUiState daily summary matches WorkoutPlanCompletion across filtered states`() {
        val entries = (calves + listOf(glutes.first())).associate {
            it.id to if (it.id == glutes.first().id) partialEntry(it.id) else fullEntry(it.id, muscle = MuscleGroup.CALVES)
        }
        val dayLog = DailyWorkoutLog(
            dateIso = "2026-12-27",
            dayType = WorkoutDayType.LEGS,
            entries = entries.values.toList()
        )
        val filteredState = TrainUiState(
            selectedDayType = WorkoutDayType.LEGS,
            selectedMuscleFilter = MuscleGroup.CALVES,
            exercises = calves,
            allExercises = fullLegsPlan,
            logEntriesByExerciseId = entries
        )
        val recapEval = WorkoutPlanCompletion.evaluate(
            plannedExercises = filteredState.planExercises,
            dayType = filteredState.selectedDayType,
            dayLog = dayLog
        )

        assertEquals(recapEval.plannedCount, filteredState.planExerciseCount)
        assertEquals(recapEval.completedPlannedCount, filteredState.completedExerciseCount)
        assertEquals(recapEval.isDailyPlanComplete, filteredState.isWorkoutComplete)
        assertEquals(recapEval.startedCount > 0, filteredState.hasLoggedWork)
    }
}
