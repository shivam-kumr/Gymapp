package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.model.compactReps
import com.sculptflow.domain.model.resolveDayType
import com.sculptflow.domain.model.setsRepsLabel
import com.sculptflow.domain.repository.ExerciseRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.YearMonth

class PartialSetsAndDayTypeTest {

    private val hipThrust = Exercise(
        id = "hip_thrust", name = "Hip Thrust", dayType = WorkoutDayType.LEGS, muscleGroup = MuscleGroup.GLUTES,
        setsAndReps = "4 × 10", isMustPerform = true, methodology = SetMethodology.STRAIGHT, restPeriodLabel = "80s",
        defaultRestSeconds = 80, guidance = "", formCues = emptyList(), assetFolder = "", youtubeUrl = "",
        youtubeAuthor = "", defaultSets = 4, defaultReps = 10
    )

    private fun entry(sets: List<WorkoutSetEntry>) = ExerciseLogEntry(
        id = "x", dateIso = "2026-12-20", exerciseId = "hip_thrust", exerciseName = "Hip Thrust",
        dayType = WorkoutDayType.LEGS, muscleGroup = MuscleGroup.GLUTES,
        isCompleted = sets.any { it.isCompleted }, weightKg = 40.0,
        completedSets = sets.count { it.isCompleted },
        completedReps = sets.filter { it.isCompleted }.joinToString(",") { "${it.reps}" }, setsDetail = sets
    )

    private val twoOfFour = listOf(
        WorkoutSetEntry(1, 40.0, 10, true), WorkoutSetEntry(2, 42.5, 8, true), WorkoutSetEntry(3), WorkoutSetEntry(4)
    )

    @Test
    fun `two of four sets is logged but not finished`() {
        assertTrue(entry(twoOfFour).isCompleted)
        assertFalse(entry(twoOfFour).isFullyLogged)
        assertTrue(entry(twoOfFour.map { it.copy(isCompleted = true) }).isFullyLogged)
    }

    @Test
    fun `ticking the whole exercise keeps logged sets and fills open ones from the last set`() {
        val all = LiveWorkoutPlanner.toggleAllSets(twoOfFour, SetTarget(30.0, 12))
        assertEquals(listOf(40.0, 42.5, 42.5, 42.5), all.map { it.weightKg })
        assertEquals(listOf(10, 8, 8, 8), all.map { it.reps })
        assertTrue(all.all { it.isCompleted })
        val cleared = LiveWorkoutPlanner.toggleAllSets(all, SetTarget(30.0, 12))
        assertTrue(cleared.none { it.isCompleted })
        // Logged sets keep their numbers; sets filled automatically reset to open planned sets.
        assertEquals(listOf(40.0, 42.5, null, null), cleared.map { it.weightKg })
        assertEquals(listOf(10, 8, null, null), cleared.map { it.reps })
    }

    @Test
    fun `next up names the open set before the next exercise`() {
        assertEquals("Set 3 of 4 · Hip Thrust", LiveWorkoutPlanner.nextUpLabel("Hip Thrust", twoOfFour, "RDL"))
        val done = twoOfFour.map { it.copy(isCompleted = true) }
        assertEquals("RDL", LiveWorkoutPlanner.nextUpLabel("Hip Thrust", done, "RDL"))
    }

    @Test
    fun `minutes left shrink as sets are ticked and reach zero`() {
        // 4 sets x (40s + 80s rest) = 8 min, rounded up to 10; 2 sets = 4 min, rounded up to 5.
        assertEquals(10, LiveWorkoutPlanner.estimatedMinutesLeft(listOf(hipThrust), emptyMap(), 90))
        assertEquals(5, LiveWorkoutPlanner.estimatedMinutesLeft(listOf(hipThrust), mapOf("hip_thrust" to entry(twoOfFour)), 90))
        val done = entry(twoOfFour.map { it.copy(isCompleted = true) })
        assertEquals(0, LiveWorkoutPlanner.estimatedMinutesLeft(listOf(hipThrust), mapOf("hip_thrust" to done), 90))
    }

    @Test
    fun `one exercise from another split never renames the day`() {
        val legs = WorkoutDayType.LEGS
        val pull = WorkoutDayType.PULL
        assertEquals(pull, resolveDayType(legs, pull, emptyList()))
        assertEquals(legs, resolveDayType(legs, pull, listOf(legs, legs, pull)))
        assertEquals(legs, resolveDayType(legs, pull, listOf(legs, pull)))
        assertEquals(pull, resolveDayType(legs, pull, listOf(legs, pull, pull)))
        assertEquals(legs, resolveDayType(legs, pull, listOf(WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B, pull)))
    }

    @Test
    fun `sets and reps read as words`() {
        assertEquals("3 × 11", setsRepsLabel(3, "11,11,11"))
        assertEquals("12, 10, 8 reps", setsRepsLabel(3, "12,10,8"))
        assertEquals("11", compactReps("11,11"))
        assertEquals("12, 10", compactReps("12,10"))
    }

    @Test
    fun `Wrapped adds up the real sets, not sets times first reps`() {
        val repo = mockk<ExerciseRepository> {
            every { getAllExercises() } returns listOf(hipThrust)
            every { getCatalogExercises() } returns listOf(hipThrust)
            every { getAllStretches() } returns emptyList()
        }
        val log = DailyWorkoutLog("2026-12-20", WorkoutDayType.LEGS, entries = listOf(entry(twoOfFour)))
        val wrapped = ObserveProgressAndAchievementsUseCase(repo, mockk(relaxed = true), mockk(relaxed = true))
            .computeMonthlyWrapped(listOf(log), YearMonth.of(2026, 12), 0)
        assertEquals(40.0 * 10 + 42.5 * 8, wrapped!!.totalVolumeKg, 0.01)
    }
}
