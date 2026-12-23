package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyActivity
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class RecoveryAndWidgetTest {

    private val today = LocalDate.parse("2026-12-22")

    private fun night(daysBack: Long, minutes: Int?, steps: Long? = 8000) =
        DailyActivity(today.minusDays(daysBack).toString(), steps = steps, sleepMinutes = minutes)

    @Test
    fun `a week fills missing days with nulls and averages leave out today`() {
        val summary = RecoverySummarizer.summarize(
            listOf(night(0, 420, steps = 1200), night(1, 450, 10_000), night(3, 390, 6_000)),
            today
        )
        assertEquals(7, summary.days.size)
        assertEquals(420, summary.lastNightSleepMinutes)
        assertEquals(1200L, summary.stepsToday)
        assertEquals(8000L, summary.stepsAverage)
        assertEquals(420, summary.sleepAverageMinutes)
        assertNull(summary.note)
    }

    @Test
    fun `a short night well under her average gets the soft note`() {
        val summary = RecoverySummarizer.summarize(
            listOf(night(0, 300), night(1, 450), night(2, 470), night(3, 440)),
            today
        )
        assertNotNull(summary.note)
    }

    @Test
    fun `a short night that is normal for her gets no note`() {
        val summary = RecoverySummarizer.summarize(
            listOf(night(0, 340), night(1, 350), night(2, 345), night(3, 355)),
            today
        )
        assertNull(summary.note)
    }

    @Test
    fun `no sleep synced this morning falls back to the night before`() {
        val summary = RecoverySummarizer.summarize(listOf(night(0, null), night(1, 430)), today)
        assertEquals(430, summary.lastNightSleepMinutes)
    }

    @Test
    fun `formats read naturally`() {
        assertEquals("7 h 05 m", RecoverySummarizer.formatSleep(425))
        assertEquals("45 m", RecoverySummarizer.formatSleep(45))
        assertEquals("12,480", RecoverySummarizer.formatSteps(12_480))
        assertEquals("980", RecoverySummarizer.formatSteps(980))
    }

    // ---- Widget ---------------------------------------------------------------------------

    private fun ex(id: String, order: Int) = Exercise(
        id = id,
        name = id.replaceFirstChar { it.uppercase() },
        dayType = WorkoutDayType.PULL,
        muscleGroup = MuscleGroup.BACK,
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
        orderIndex = order
    )

    private val pullDay = listOf(ex("pulldown", 0), ex("row", 1), ex("curl", 2))

    private fun entry(id: String, done: Boolean) = ExerciseLogEntry(
        id = "x_$id",
        dateIso = today.toString(),
        exerciseId = id,
        exerciseName = id.replaceFirstChar { it.uppercase() },
        dayType = WorkoutDayType.PULL,
        muscleGroup = MuscleGroup.BACK,
        isCompleted = done
    )

    private fun plan(log: DailyWorkoutLog?, live: Boolean = false) = TodayWidgetPlanner.plan(
        todayIso = today.toString(),
        todayLog = log,
        suggested = WorkoutDayType.PULL,
        exercisesFor = { pullDay },
        streakDays = 4,
        defaultRestSeconds = 90,
        liveSessionRunning = live
    )

    @Test
    fun `nothing logged reads as ready with a start button`() {
        val s = plan(null)
        assertEquals(TodayWidgetPlanner.plan(today.toString(), null, WorkoutDayType.PULL, { pullDay }, 4, 90, false), s)
        assertEquals("Start", s.actionLabel)
        assertEquals(3, s.exerciseCount)
        assertEquals(listOf("Pulldown", "Row", "Curl"), s.upNext)
        assertTrue(s.subtitle.startsWith("3 exercises"))
    }

    @Test
    fun `some work logged reads as resume with the next exercise`() {
        val log = DailyWorkoutLog(today.toString(), WorkoutDayType.PULL, listOf(entry("pulldown", true)))
        val s = plan(log)
        assertEquals("Resume", s.actionLabel)
        assertEquals(1, s.doneCount)
        assertEquals("1 of 3 done · next: Row", s.subtitle)
    }

    @Test
    fun `a running live session is resume even before the first set`() {
        assertEquals("Resume", plan(null, live = true).actionLabel)
    }

    @Test
    fun `everything done reads as done`() {
        val log = DailyWorkoutLog(today.toString(), WorkoutDayType.PULL, pullDay.map { entry(it.id, true) })
        val s = plan(log)
        assertEquals("View", s.actionLabel)
        assertEquals(1f, s.progress)
    }

    @Test
    fun `a swap shows the replacement's name in up next`() {
        val log = DailyWorkoutLog(
            today.toString(), WorkoutDayType.PULL, listOf(entry("assisted", true).copy(isCompleted = false)),
            swappedExerciseIds = mapOf("pulldown" to "assisted")
        )
        val s = plan(log)
        assertEquals("Assisted", s.upNext.first())
    }

    @Test
    fun `rest day reads as rest`() {
        val log = DailyWorkoutLog(today.toString(), WorkoutDayType.PULL, emptyList(), status = SessionStatus.REST_DAY)
        assertEquals("Rest day", plan(log).title)
    }

    @Test
    fun `the streak widget says done only when the whole plan is done`() {
        fun snapshot(state: TodayWidgetSnapshot.State, done: Int) = TodayWidgetSnapshot(
            dateIso = "2026-12-23", state = state, dayType = WorkoutDayType.LEGS, title = "Legs", subtitle = "",
            exerciseCount = 15, doneCount = done, upNext = emptyList(), streakDays = 1, actionLabel = ""
        )
        val label = WorkoutDayType.LEGS.label
        assertEquals(
            "$label · 0 of 15",
            TodayWidgetPlanner.streakCaption(snapshot(TodayWidgetSnapshot.State.IN_PROGRESS, 0), true, "Pull Day")
        )
        assertEquals(
            "$label Done",
            TodayWidgetPlanner.streakCaption(snapshot(TodayWidgetSnapshot.State.DONE, 15), true, "Pull Day")
        )
        assertEquals(
            "Today: Pull Day",
            TodayWidgetPlanner.streakCaption(snapshot(TodayWidgetSnapshot.State.READY, 0), false, "Pull Day")
        )
    }
}
