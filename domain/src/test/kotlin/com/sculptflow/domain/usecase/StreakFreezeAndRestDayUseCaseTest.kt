package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.WorkoutLogRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class StreakFreezeAndRestDayUseCaseTest {

    private fun workoutLog(dateIso: String, dayType: WorkoutDayType) = DailyWorkoutLog(
        dateIso = dateIso,
        dayType = dayType,
        status = SessionStatus.WORKOUT,
        entries = listOf(
            ExerciseLogEntry(
                id = "${dateIso}__ex",
                dateIso = dateIso,
                exerciseId = "pull_lat_pulldown",
                exerciseName = "Lat Pulldown",
                dayType = dayType,
                muscleGroup = MuscleGroup.BACK,
                isCompleted = true
            )
        )
    )

    private fun statusLog(dateIso: String, status: SessionStatus) = DailyWorkoutLog(
        dateIso = dateIso,
        dayType = WorkoutDayType.PULL,
        status = status,
        entries = emptyList()
    )

    @Test
    fun `streak freeze bridges missed gym day without inflating gym day count`() {
        val repo = mockk<WorkoutLogRepository>(relaxed = true)
        every { repo.observeAllLogs() } returns flowOf(emptyList())
        val statsUseCase = ObserveAttendanceStatsUseCase(repo)

        val logs = listOf(
            workoutLog("2026-12-01", WorkoutDayType.PULL),
            workoutLog("2026-12-02", WorkoutDayType.PUSH),
            statusLog("2026-12-03", SessionStatus.STREAK_FREEZE),
            workoutLog("2026-12-04", WorkoutDayType.LEGS)
        )

        val stats = statsUseCase.computeStats(logs, LocalDate.of(2026, 12, 4))

        assertEquals(3, stats.totalGymDays)
        assertEquals(3, stats.currentStreakDays)
        assertEquals(3, stats.longestStreakDays)
        assertEquals(1, stats.freezeSummary.usedThisMonth)
        assertEquals(2, stats.freezeSummary.freezesRemaining)
        assertTrue("2026-12-03" in stats.freezeSummary.frozenDates)
    }

    @Test
    fun `monthly streak freezes never roll over across months and cap at 3`() = runTest {
        val repo = mockk<WorkoutLogRepository>(relaxed = true)
        val novemberFreezes = listOf(
            statusLog("2026-11-05", SessionStatus.STREAK_FREEZE),
            statusLog("2026-11-10", SessionStatus.STREAK_FREEZE)
        )
        val decemberThreeFreezes = novemberFreezes + listOf(
            statusLog("2026-12-01", SessionStatus.STREAK_FREEZE),
            statusLog("2026-12-02", SessionStatus.STREAK_FREEZE),
            statusLog("2026-12-03", SessionStatus.STREAK_FREEZE)
        )
        io.mockk.coEvery { repo.getAllLogsOnce() } returns decemberThreeFreezes
        every { repo.observeAllLogs() } returns flowOf(decemberThreeFreezes)

        val statsUseCase = ObserveAttendanceStatsUseCase(repo)
        val decStats = statsUseCase.computeStats(decemberThreeFreezes, LocalDate.of(2026, 12, 4))
        assertEquals(0, decStats.freezeSummary.freezesRemaining)

        val setDayStatus = SetDayStatusUseCase(repo, statsUseCase)
        val outcome = setDayStatus(
            dateIso = "2026-12-04",
            status = SessionStatus.STREAK_FREEZE,
            today = LocalDate.of(2026, 12, 4)
        )
        assertEquals(SetDayStatusOutcome.MonthlyFreezeLimitReached, outcome)
        coVerify(exactly = 0) { repo.setDayStatus("2026-12-04", SessionStatus.STREAK_FREEZE, any()) }
    }

    @Test
    fun `missed yesterday rescue shows when chain ended 2 days ago and hides after marking rest day`() {
        val repo = mockk<WorkoutLogRepository>(relaxed = true)
        val statsUseCase = ObserveAttendanceStatsUseCase(repo)
        val today = LocalDate.of(2026, 12, 5)

        val unprotected = listOf(
            workoutLog("2026-12-02", WorkoutDayType.PULL),
            workoutLog("2026-12-03", WorkoutDayType.PUSH)
        )
        val rescueStats = statsUseCase.computeStats(unprotected, today)
        assertEquals("2026-12-04", rescueStats.freezeSummary.missedYesterdayDateIso)

        val markedRest = unprotected + statusLog("2026-12-04", SessionStatus.REST_DAY)
        val afterRestStats = statsUseCase.computeStats(markedRest, today)
        assertNull(afterRestStats.freezeSummary.missedYesterdayDateIso)
        assertEquals(1, afterRestStats.restDayCount)
    }

    @Test
    fun `missed last day of previous month can still be rescued on the 1st`() = runTest {
        val repo = mockk<WorkoutLogRepository>(relaxed = true)
        val logs = listOf(
            workoutLog("2026-11-28", WorkoutDayType.PULL),
            workoutLog("2026-11-29", WorkoutDayType.PUSH)
        )
        io.mockk.coEvery { repo.getAllLogsOnce() } returns logs
        every { repo.observeAllLogs() } returns flowOf(logs)
        val statsUseCase = ObserveAttendanceStatsUseCase(repo)
        val today = LocalDate.of(2026, 12, 1)

        val stats = statsUseCase.computeStats(logs, today)
        assertEquals("2026-11-30", stats.freezeSummary.missedYesterdayDateIso)

        val outcome = SetDayStatusUseCase(repo, statsUseCase)(
            dateIso = "2026-11-30",
            status = SessionStatus.STREAK_FREEZE,
            today = today
        )
        assertEquals(SetDayStatusOutcome.Updated, outcome)

        val older = SetDayStatusUseCase(repo, statsUseCase)(
            dateIso = "2026-11-20",
            status = SessionStatus.STREAK_FREEZE,
            today = today
        )
        assertEquals(SetDayStatusOutcome.FreezeOnlyAllowedInCurrentMonth, older)
    }

    @Test
    fun `planned rest day preserves continuous gym streak across recovery break`() {
        val repo = mockk<WorkoutLogRepository>(relaxed = true)
        every { repo.observeAllLogs() } returns flowOf(emptyList())
        val statsUseCase = ObserveAttendanceStatsUseCase(repo)

        val logs = (1..6).map { day ->
            workoutLog("2026-12-0$day", WorkoutDayType.PULL)
        } + listOf(
            statusLog("2026-12-07", SessionStatus.REST_DAY),
            workoutLog("2026-12-08", WorkoutDayType.PUSH)
        )

        val stats = statsUseCase.computeStats(logs, LocalDate.of(2026, 12, 8))

        assertEquals(7, stats.totalGymDays)
        assertEquals(7, stats.currentStreakDays)
        assertEquals(7, stats.longestStreakDays)
        assertEquals(1, stats.restDayCount)
    }

    @Test
    fun `suggestTodayWorkout skips rest days and streak freezes to pick next lift split`() {
        val suggest = SuggestTodayWorkoutUseCase()
        val logs = listOf(
            workoutLog("2026-12-01", WorkoutDayType.PULL),
            statusLog("2026-12-02", SessionStatus.REST_DAY),
            statusLog("2026-12-03", SessionStatus.STREAK_FREEZE)
        )
        assertEquals(WorkoutDayType.PUSH, suggest(logs, LocalDate.of(2026, 12, 4)))
    }
}
