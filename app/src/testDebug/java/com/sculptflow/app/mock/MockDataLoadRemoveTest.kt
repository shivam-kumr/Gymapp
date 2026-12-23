package com.sculptflow.app.mock

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.data.local.BodyMetricEntity
import com.sculptflow.app.data.local.ExerciseLogEntity
import com.sculptflow.app.data.local.GymDatabase
import com.sculptflow.app.data.local.StrengthGoalEntity
import com.sculptflow.app.data.local.WorkoutSessionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.jupiter.api.Assertions
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Loading mock data must never lose the real data. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class MockDataLoadRemoveTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun <T> live(block: suspend (GymDatabase) -> T): T {
        val db = Room.databaseBuilder(context, GymDatabase::class.java, "sculpt_peach_gym.db").build()
        return try {
            runBlocking { block(db) }
        } finally {
            db.close()
        }
    }

    private fun everything() = live {
        listOf(
            it.workoutDao().getAllSessionsOnce().map { s -> s.copy(exercises = s.exercises.sortedBy { e -> e.id }) },
            it.workoutDao().getAllBodyMetricsOnce(),
            it.workoutDao().getAllPerksOnce(),
            it.workoutDao().getAllRoutineAdditionsOnce(),
            it.goalDao().getGoalsOnce()
        )
    }

    @org.junit.Test
    fun loadTwiceThenRemoveBringsTheRealDataBack() {
        live {
            it.workoutDao().upsertSession(WorkoutSessionEntity("2026-12-01", "PULL", updatedAtEpochMs = 5, notes = "real"))
            it.workoutDao().upsertExerciseLog(
                ExerciseLogEntity("x", "2026-12-01", "pull_lat_pulldown", "Lat", "PULL", "BACK", true, 22.5, 1, "10", loggedAtEpochMs = 6, setsCsv = "1:22.5:10:1", effort = "HARD")
            )
            it.workoutDao().upsertBodyMetric(BodyMetricEntity("m", "2026-12-01", weightKg = 60.0, loggedAtEpochMs = 7, photoUri = "file:///p.jpg"))
            it.goalDao().upsertGoal(StrengthGoalEntity("g", "lat", "pull_lat_pulldown", "Lat", 40.0, null, "2026-12-01", createdAtEpochMs = 8))
        }
        val real = everything()

        MockData.load(context)
        val mock = everything()
        assertNotEquals(real, mock)
        assertEquals(3, mock[4].size)
        MockData.load(context)
        MockData.remove(context)

        assertEquals(real, everything())
        assertThrows(IllegalStateException::class.java) { MockData.remove(context) }
        assertEquals(real, everything())
    }
}

class MockDataLoadRemoveBridgeTest {
    @org.junit.jupiter.api.Test
    fun runsOnRobolectric() {
        val result = JUnitCore.runClasses(MockDataLoadRemoveTest::class.java)
        Assertions.assertTrue(result.wasSuccessful() && result.runCount == 1, result.failures.joinToString("\n") { it.trace })
    }
}
