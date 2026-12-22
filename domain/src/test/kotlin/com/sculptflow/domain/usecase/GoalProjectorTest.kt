package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.GoalPace
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class GoalProjectorTest {

    private val today = LocalDate.parse("2026-12-22")
    private val group: (String) -> String = { id -> if (id.startsWith("thrust")) "hip_thrust" else id }

    private fun session(dateIso: String, vararg kgs: Double, exerciseId: String = "thrust_barbell", ticked: Boolean = true) =
        DailyWorkoutLog(
            dateIso = dateIso,
            dayType = WorkoutDayType.LEGS,
            entries = listOf(
                ExerciseLogEntry(
                    id = "${dateIso}__$exerciseId",
                    dateIso = dateIso,
                    exerciseId = exerciseId,
                    exerciseName = "Hip Thrust",
                    dayType = WorkoutDayType.LEGS,
                    muscleGroup = MuscleGroup.GLUTES,
                    isCompleted = true,
                    setsDetail = kgs.mapIndexed { i, kg ->
                        WorkoutSetEntry(setNumber = i + 1, weightKg = kg, reps = 10, isCompleted = ticked)
                    }
                )
            )
        )

    private fun goal(
        target: Double = 60.0,
        by: String? = "2027-03-31",
        created: String = "2026-10-01",
        start: Double? = 40.0
    ) = StrengthGoal(
        id = "g1",
        prGroupId = "hip_thrust",
        exerciseId = "thrust_barbell",
        exerciseName = "Hip Thrust",
        targetWeightKg = target,
        targetDateIso = by,
        createdDateIso = created,
        startWeightKg = start
    )

    /** One session a week from Oct 6, adding [perWeek] kg each time from [from]. */
    private fun weeklyClimb(from: Double, perWeek: Double, weeks: Int): List<DailyWorkoutLog> =
        (0 until weeks).map { w ->
            session(LocalDate.parse("2026-10-06").plusWeeks(w.toLong()).toString(), from - 5.0, from + perWeek * w)
        }

    @Test
    fun `session top is the heaviest ticked set and unticked sets are ignored`() {
        val logs = listOf(
            session("2026-12-01", 40.0, 45.0, 42.5),
            session("2026-12-05", 80.0, ticked = false),
            session("2026-12-08", 30.0, exerciseId = "thrust_machine")
        )
        val tops = GoalProjector.sessionTops(logs, "hip_thrust", group)
        assertEquals(listOf(45.0, 30.0), tops.map { it.topKg })
    }

    @Test
    fun `too few sessions reads as needs data and keeps the fraction`() {
        val logs = listOf(session("2026-12-15", 45.0), session("2026-12-20", 47.5))
        val p = GoalProjector.progress(goal(), logs, group, today)
        assertEquals(GoalPace.NEEDS_DATA, p.pace)
        assertNull(p.projectedDateIso)
        assertEquals(47.5, p.currentBestKg)
        // 7.5 of 20 kg
        assertEquals(0.375f, p.fraction, 0.001f)
    }

    @Test
    fun `steady climb projects a date and compares it with the finish line`() {
        // 42.5 -> 52.5 over 10 weeks: 1 kg a week. 7.5 kg left from Dec 22 is about 7.5 weeks.
        val logs = weeklyClimb(from = 42.5, perWeek = 1.0, weeks = 11)
        val p = GoalProjector.progress(goal(by = "2027-03-31"), logs, group, today)
        assertEquals(1.0, p.trendKgPerWeek!!, 0.01)
        val projected = LocalDate.parse(p.projectedDateIso)
        assertTrue(projected.isAfter(LocalDate.parse("2027-01-31")) && projected.isBefore(LocalDate.parse("2027-02-28")), "was $projected")
        assertEquals(GoalPace.AHEAD, p.pace)
    }

    @Test
    fun `a finish line too close reads as behind with the weekly gain needed`() {
        val logs = weeklyClimb(from = 42.5, perWeek = 0.5, weeks = 11)
        val p = GoalProjector.progress(goal(by = "2027-01-15"), logs, group, today)
        assertEquals(GoalPace.BEHIND, p.pace)
        assertNotNull(p.neededKgPerWeek)
        assertTrue(p.neededKgPerWeek!! > 2.0)
    }

    @Test
    fun `no finish line and climbing is on track`() {
        val logs = weeklyClimb(from = 42.5, perWeek = 1.0, weeks = 11)
        val p = GoalProjector.progress(goal(by = null), logs, group, today)
        assertEquals(GoalPace.ON_TRACK, p.pace)
        assertNull(p.neededKgPerWeek)
    }

    @Test
    fun `flat numbers hold steady instead of projecting years away`() {
        val logs = weeklyClimb(from = 50.0, perWeek = 0.0, weeks = 8)
        val p = GoalProjector.progress(goal(), logs, group, today)
        assertEquals(GoalPace.STEADY, p.pace)
        assertNull(p.projectedDateIso)
    }

    @Test
    fun `one freak heavy day does not swing the trend`() {
        val logs = weeklyClimb(from = 42.5, perWeek = 1.0, weeks = 10) + session("2026-12-21", 70.0)
        val p = GoalProjector.progress(goal(target = 80.0), logs, group, today)
        assertEquals(1.0, p.trendKgPerWeek!!, 0.3)
    }

    @Test
    fun `reaching the target marks the goal achieved on the first day it happened`() {
        val logs = listOf(
            session("2026-11-01", 55.0),
            session("2026-12-01", 60.0),
            session("2026-12-10", 62.5)
        )
        val p = GoalProjector.progress(goal(), logs, group, today)
        assertEquals(GoalPace.ACHIEVED, p.pace)
        assertEquals("2026-12-01", p.achievedDateIso)
        assertEquals(1f, p.fraction)
    }

    @Test
    fun `sets before the goal was set do not count as reaching it`() {
        val logs = listOf(session("2026-09-01", 65.0), session("2026-12-01", 50.0))
        val p = GoalProjector.progress(goal(start = null), logs, group, today)
        assertTrue(p.pace != GoalPace.ACHIEVED)
        assertTrue(p.fraction < 1f)
    }

    @Test
    fun `suggested target is about ten percent up on a 2_5 kg step`() {
        assertEquals(55.0, GoalProjector.suggestTarget(50.0))
        assertEquals(7.5, GoalProjector.suggestTarget(4.0))
        assertEquals(20.0, GoalProjector.suggestTarget(null))
    }

    @Test
    fun `open goals come first, nearest finish line first`() {
        val logs = weeklyClimb(from = 42.5, perWeek = 1.0, weeks = 11)
        val later = GoalProjector.progress(goal(by = "2027-06-01").copy(id = "later"), logs, group, today)
        val sooner = GoalProjector.progress(goal(by = "2027-02-01").copy(id = "sooner"), logs, group, today)
        val done = GoalProjector.progress(goal(target = 45.0).copy(id = "done"), logs, group, today)
        assertEquals(listOf("sooner", "later", "done"), GoalProjector.ordered(listOf(done, later, sooner)).map { it.goal.id })
    }
}
