package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.PersonalBest
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The lock-screen "Done" button runs exactly this use case. */
class LogPlannedSetUseCaseTest {

    private fun exercise(
        id: String,
        name: String,
        muscle: MuscleGroup = MuscleGroup.GLUTES,
        sets: Int = 3,
        reps: Int = 10
    ) = Exercise(
        id = id, name = name, dayType = WorkoutDayType.LEGS, muscleGroup = muscle,
        setsAndReps = "$sets x $reps", isMustPerform = false, methodology = SetMethodology.STRAIGHT,
        restPeriodLabel = "90s", defaultRestSeconds = 90, guidance = "", formCues = emptyList(),
        assetFolder = "", youtubeUrl = "", youtubeAuthor = "", defaultSets = sets, defaultReps = reps,
        defaultDurationMinutes = if (muscle == MuscleGroup.CARDIO) 20 else 0
    )

    private val hipThrust = exercise("hip_thrust", "Hip Thrust", sets = 2)
    private val rdl = exercise("rdl", "Romanian Deadlift")
    private val stairs = exercise("stairs", "Stair Climber", muscle = MuscleGroup.CARDIO)
    private val date = "2026-12-22"

    private fun plan(flex: Boolean = false, items: List<LivePlanExercise>? = null) = LiveWorkoutPlan(
        dateIso = date,
        dayType = WorkoutDayType.LEGS,
        exercises = items ?: listOf(
            LivePlanExercise(hipThrust, previousWeightKg = 40.0, previousRepsLabel = "10", restSeconds = 120),
            LivePlanExercise(rdl, previousWeightKg = null, previousRepsLabel = null, restSeconds = 90)
        ),
        flexEnabled = flex
    )

    @Test
    fun `done logs the next set at last time's weight and starts the exercise's rest`() = runTest {
        val repo = FakeLogRepository()
        val result = LogPlannedSetUseCase(repo)(plan(), preferredExerciseId = "hip_thrust")
            as LogPlannedSetResult.Logged

        val sets = repo.entry("hip_thrust")!!.setsDetail
        assertEquals(listOf(WorkoutSetEntry(1, 40.0, 10, true), WorkoutSetEntry(2)), sets)
        assertEquals(1, result.logged.setNumber)
        assertEquals(2, result.logged.totalSets)
        assertEquals(120, result.restSeconds)
        assertFalse(result.exerciseFinished)
        assertEquals("hip_thrust", result.nextTarget!!.exerciseId)
        assertEquals(2, result.nextTarget!!.setNumber)
        assertEquals(WorkoutDayType.LEGS.name, repo.dayTypeSet)
    }

    @Test
    fun `finishing an exercise moves on to the next one`() = runTest {
        val repo = FakeLogRepository()
        val useCase = LogPlannedSetUseCase(repo)
        useCase(plan(), "hip_thrust")
        val second = useCase(plan(), "hip_thrust") as LogPlannedSetResult.Logged
        assertTrue(second.exerciseFinished)
        assertEquals("rdl", second.nextTarget!!.exerciseId)
        assertEquals(1, second.nextTarget!!.setNumber)
        assertEquals(10, second.nextTarget!!.reps)
        assertNull(second.nextTarget!!.weightKg)
    }

    @Test
    fun `sets she already typed are kept and ticked as typed`() = runTest {
        val repo = FakeLogRepository()
        repo.seed(
            ExerciseLogEntry(
                id = "${date}__hip_thrust", dateIso = date, exerciseId = "hip_thrust", exerciseName = "Hip Thrust",
                dayType = WorkoutDayType.LEGS, muscleGroup = MuscleGroup.GLUTES, isCompleted = false,
                setsDetail = listOf(WorkoutSetEntry(1, 45.0, 8, false), WorkoutSetEntry(2))
            )
        )
        LogPlannedSetUseCase(repo)(plan(), "hip_thrust")
        assertEquals(WorkoutSetEntry(1, 45.0, 8, true), repo.entry("hip_thrust")!!.setsDetail.first())
    }

    @Test
    fun `a hard rating eases the next planned set even with cycle-aware training off`() = runTest {
        val seededEntry = ExerciseLogEntry(
            id = "${date}__hip_thrust", dateIso = date, exerciseId = "hip_thrust", exerciseName = "Hip Thrust",
            dayType = WorkoutDayType.LEGS, muscleGroup = MuscleGroup.GLUTES, isCompleted = true,
            setsDetail = listOf(WorkoutSetEntry(1, 40.0, 10, true), WorkoutSetEntry(2)),
            effort = EffortRating.HARD
        )
        val off = FakeLogRepository().apply { seed(seededEntry) }
        LogPlannedSetUseCase(off)(plan(flex = false), "hip_thrust")
        assertEquals(36.0, off.entry("hip_thrust")!!.setsDetail[1].weightKg)

        val on = FakeLogRepository().apply { seed(seededEntry) }
        val result = LogPlannedSetUseCase(on)(plan(flex = true), "hip_thrust") as LogPlannedSetResult.Logged
        assertEquals(36.0, on.entry("hip_thrust")!!.setsDetail[1].weightKg)
        assertTrue(result.logged.isEased)
    }

    @Test
    fun `cardio is ticked as a whole with no rest, and the last one finishes the workout`() = runTest {
        val repo = FakeLogRepository()
        val cardioPlan = plan(items = listOf(LivePlanExercise(stairs, restSeconds = 60)))
        val result = LogPlannedSetUseCase(repo)(cardioPlan, null) as LogPlannedSetResult.Logged
        assertTrue(repo.entry("stairs")!!.isCompleted)
        assertEquals(0, result.restSeconds)
        assertTrue(result.workoutFinished)
        assertNull(result.nextTarget)
        assertEquals(LogPlannedSetResult.NothingToLog, LogPlannedSetUseCase(repo)(cardioPlan, null))
    }

    /** In-memory repository with the same write semantics the app's Room repository has. */
    private class FakeLogRepository : WorkoutLogRepository {
        private val logs = MutableStateFlow<Map<String, DailyWorkoutLog>>(emptyMap())
        var dayTypeSet: String? = null

        fun entry(exerciseId: String): ExerciseLogEntry? =
            logs.value["2026-12-22"]?.entries?.firstOrNull { it.exerciseId == exerciseId }

        fun seed(entry: ExerciseLogEntry) = upsert(entry.dateIso) { day ->
            day.copy(entries = day.entries.filter { it.exerciseId != entry.exerciseId } + entry)
        }

        private fun upsert(dateIso: String, block: (DailyWorkoutLog) -> DailyWorkoutLog) {
            val current = logs.value[dateIso] ?: DailyWorkoutLog(dateIso, WorkoutDayType.PULL, emptyList())
            logs.value = logs.value + (dateIso to block(current))
        }

        override fun observeAllLogs(): Flow<List<DailyWorkoutLog>> = logs.map { it.values.toList() }
        override fun observeLogForDate(dateIso: String): Flow<DailyWorkoutLog?> = logs.map { it[dateIso] }
        override fun observePersonalBests(): Flow<List<PersonalBest>> = flowOf(emptyList())
        override suspend fun getAllLogsOnce(): List<DailyWorkoutLog> = logs.value.values.toList()
        override suspend fun restoreBackupLogs(logs: List<DailyWorkoutLog>) = Unit
        override suspend fun restoreFullBackup(
            logs: List<DailyWorkoutLog>,
            bodyMetrics: List<BodyMetricEntry>,
            perkRecords: List<PerkRecord>,
            replaceBodyAndPerks: Boolean,
            routineAdditions: List<RoutineExerciseAddition>,
            replaceRoutineAdditions: Boolean
        ) = Unit
        override suspend fun setDayTypeForDate(dateIso: String, dayType: WorkoutDayType) {
            dayTypeSet = dayType.name
            upsert(dateIso) { it.copy(dayType = dayType) }
        }
        override suspend fun setDayStatus(dateIso: String, status: SessionStatus, notes: String) = Unit
        override suspend fun setCyclePhaseForDate(dateIso: String, dayTypeFallback: WorkoutDayType, cyclePhaseTag: CycleEnergyTag?) = Unit
        override suspend fun swapExerciseForDate(dateIso: String, dayType: WorkoutDayType, originalExerciseId: String, replacementExerciseId: String?) = Unit
        override suspend fun toggleExerciseCompleted(dateIso: String, exercise: Exercise) = upsert(dateIso) { day ->
            val existing = day.entries.firstOrNull { it.exerciseId == exercise.id }
            val updated = existing?.copy(isCompleted = !existing.isCompleted) ?: ExerciseLogEntry(
                id = "${dateIso}__${exercise.id}", dateIso = dateIso, exerciseId = exercise.id,
                exerciseName = exercise.name, dayType = exercise.dayType, muscleGroup = exercise.muscleGroup,
                isCompleted = true
            )
            day.copy(entries = day.entries.filter { it.exerciseId != exercise.id } + updated)
        }
        override suspend fun updateExerciseMetrics(
            dateIso: String, exercise: Exercise, weightKg: Double?, completedSets: Int?, completedReps: String?, notes: String
        ) = Unit
        override suspend fun updateExerciseSets(
            dateIso: String, exercise: Exercise, sets: List<WorkoutSetEntry>, notes: String
        ) = upsert(dateIso) { day ->
            val existing = day.entries.firstOrNull { it.exerciseId == exercise.id }
            val updated = ExerciseLogEntry(
                id = "${dateIso}__${exercise.id}", dateIso = dateIso, exerciseId = exercise.id,
                exerciseName = exercise.name, dayType = exercise.dayType, muscleGroup = exercise.muscleGroup,
                isCompleted = sets.any { it.isCompleted }, setsDetail = sets, effort = existing?.effort
            )
            day.copy(entries = day.entries.filter { it.exerciseId != exercise.id } + updated)
        }
        override suspend fun toggleStretchCompleted(dateIso: String, stretchId: String) = upsert(dateIso) { day ->
            val ids = day.completedStretchIds
            day.copy(completedStretchIds = if (stretchId in ids) ids - stretchId else ids + stretchId)
        }
        override suspend fun deleteLogForDate(dateIso: String) = Unit
    }
}
