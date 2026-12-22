package com.sculptflow.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.repository.WorkoutLogRepositoryImpl
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real database: which split a day keeps, and what "Save & Mark Complete" does to its sets. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class DayLabelRepositoryTest {

    private lateinit var db: GymDatabase
    private lateinit var repo: WorkoutLogRepositoryImpl
    private val day = "2026-12-20"

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GymDatabase::class.java).allowMainThreadQueries().build()
        repo = WorkoutLogRepositoryImpl(db.workoutDao())
    }

    @After
    fun close() = db.close()

    private fun exercise(id: String, type: WorkoutDayType) = Exercise(
        id = id, name = id, dayType = type, muscleGroup = MuscleGroup.GLUTES, setsAndReps = "3 × 10",
        isMustPerform = false, methodology = SetMethodology.STRAIGHT, restPeriodLabel = "", defaultRestSeconds = 60,
        guidance = "", formCues = emptyList(), assetFolder = "", youtubeUrl = "", youtubeAuthor = "",
        defaultSets = 3, defaultReps = 10
    )

    private suspend fun log(id: String, type: WorkoutDayType) {
        repo.setDayTypeForDate(day, type)
        repo.toggleExerciseCompleted(day, exercise(id, type))
        repo.setDayTypeForDate(day, type)
    }

    private suspend fun dayType() = repo.getAllLogsOnce().single().dayType

    @Test
    fun oneExtraExerciseKeepsTheDay_butMoreOfAnotherSplitMovesIt() = runBlocking {
        log("hip_thrust", WorkoutDayType.LEGS)
        log("rdl", WorkoutDayType.LEGS)
        log("row", WorkoutDayType.PULL)
        assertEquals(WorkoutDayType.LEGS, dayType())
        repo.setDayTypeForDate(day, WorkoutDayType.PUSH) // only looking at another tab
        assertEquals(WorkoutDayType.LEGS, dayType())
        log("pulldown", WorkoutDayType.PULL)
        log("curl", WorkoutDayType.PULL)
        assertEquals(WorkoutDayType.PULL, dayType())
    }

    @Test
    fun markCompleteFinishesOpenSetsAndKeepsTickedOnes() = runBlocking {
        val hip = exercise("hip_thrust", WorkoutDayType.LEGS)
        repo.setDayTypeForDate(day, WorkoutDayType.LEGS)
        repo.updateExerciseSets(day, hip, listOf(WorkoutSetEntry(1, 40.0, 10, true), WorkoutSetEntry(2), WorkoutSetEntry(3)))
        val partial = repo.getAllLogsOnce().single().entries.single()
        assertTrue(partial.isCompleted)
        assertFalse(partial.isFullyLogged)
        repo.updateExerciseMetrics(day, hip, partial.weightKg, 3, partial.completedReps, "")
        val done = repo.getAllLogsOnce().single().entries.single()
        assertTrue(done.isFullyLogged)
        assertEquals(listOf(40.0, 40.0, 40.0), done.setsDetail.map { it.weightKg })
    }
}
