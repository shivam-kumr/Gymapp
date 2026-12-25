package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

/** A treat earned by a set she then undid goes back; anything opened or older stays hers. */
class UnearnedTodayTest {
    private val start = LocalDate.of(2026, 1, 1)
    private val today = start.plusDays(6)
    private val exercises = mockk<ExerciseRepository> { every { getExerciseById(any()) } returns null }
    private val ledger = PerkLedger(
        ObserveAttendanceStatsUseCase(mockk<WorkoutLogRepository>(relaxed = true)), exercises
    )

    private fun gymDay(offset: Int): DailyWorkoutLog {
        val date = start.plusDays(offset.toLong()).toString()
        return DailyWorkoutLog(
            dateIso = date,
            dayType = WorkoutDayType.PULL,
            status = SessionStatus.WORKOUT,
            entries = listOf(
                ExerciseLogEntry(
                    id = "${date}__row",
                    dateIso = date,
                    exerciseId = "row",
                    exerciseName = "Row",
                    dayType = WorkoutDayType.PULL,
                    muscleGroup = MuscleGroup.BACK,
                    completedReps = "8",
                    isCompleted = true
                )
            )
        )
    }

    private val sevenDays = (0..6).map(::gymDay)
    private val sixDays = (0..5).map(::gymDay)
    private val earnedToday = PerkRecord(perkId = "perk_streak_7", unlockedDateIso = today.toString())

    private fun unearned(logs: List<DailyWorkoutLog>, record: PerkRecord) =
        unearnedToday(ledger, logs, emptyList(), listOf(record), today)

    @Test
    fun `undoing the set that earned a treat today takes the treat back`() {
        assertEquals(setOf("perk_streak_7"), unearned(sixDays, earnedToday))
    }

    @Test
    fun `a treat today's logs still earn stays`() {
        assertEquals(emptySet<String>(), unearned(sevenDays, earnedToday))
    }

    @Test
    fun `an opened or claimed treat is never taken back`() {
        assertEquals(emptySet<String>(), unearned(sixDays, earnedToday.copy(isScratched = true)))
        assertEquals(emptySet<String>(), unearned(sixDays, earnedToday.copy(isScratched = true, isClaimed = true)))
    }

    @Test
    fun `a treat earned on an earlier day stays even if old logs change`() {
        val earlier = earnedToday.copy(unlockedDateIso = start.plusDays(3).toString())
        assertEquals(emptySet<String>(), unearned(sixDays, earlier))
    }
}
