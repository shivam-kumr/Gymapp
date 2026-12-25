package com.sculptflow.domain.repository

import java.time.LocalDate
import com.sculptflow.domain.usecase.PeriodSyncChanges
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.CycleSettings
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.PeriodStartSource
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.PersonalBest
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.model.DailyActivity
import com.sculptflow.domain.model.TrainingTerm
import com.sculptflow.domain.model.WorkoutDayType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface ExerciseRepository {
    fun getAllExercises(): List<Exercise>
    fun getCatalogExercises(): List<Exercise> = getAllExercises()
    fun getExercisesForDay(dayType: WorkoutDayType): List<Exercise>
    fun getMandatoryStretchesForDay(dayType: WorkoutDayType): List<Exercise>
    fun getAllStretches(): List<Exercise>
    fun getExerciseById(id: String): Exercise?
    /**
     * Every sensible stand-in, best first: hand-picked swaps, the same movement, then the same muscle. Not cut to a
     * number here, because callers first drop what is already in today's plan.
     */
    fun getSwapAlternatives(exerciseId: String): List<Exercise>
    fun getTrainingTerms(): List<TrainingTerm>
}

interface WorkoutLogRepository {
    fun observeAllLogs(): Flow<List<DailyWorkoutLog>>
    fun observeLogForDate(dateIso: String): Flow<DailyWorkoutLog?>
    fun observePersonalBests(): Flow<List<PersonalBest>>
    suspend fun getAllLogsOnce(): List<DailyWorkoutLog>
    suspend fun restoreBackupLogs(logs: List<DailyWorkoutLog>)
    suspend fun restoreFullBackup(
        logs: List<DailyWorkoutLog>,
        bodyMetrics: List<BodyMetricEntry>,
        perkRecords: List<PerkRecord>,
        replaceBodyAndPerks: Boolean = true,
        routineAdditions: List<RoutineExerciseAddition> = emptyList(),
        replaceRoutineAdditions: Boolean = false
    )
    suspend fun getRoutineAdditionsOnce(): List<RoutineExerciseAddition> = emptyList()
    suspend fun setDayTypeForDate(dateIso: String, dayType: WorkoutDayType)
    suspend fun setDayStatus(dateIso: String, status: SessionStatus, notes: String = "")
    suspend fun setCyclePhaseForDate(dateIso: String, dayTypeFallback: WorkoutDayType, cyclePhaseTag: CycleEnergyTag?)
    suspend fun swapExerciseForDate(
        dateIso: String,
        dayType: WorkoutDayType,
        originalExerciseId: String,
        replacementExerciseId: String?
    )
    suspend fun toggleExerciseCompleted(dateIso: String, exercise: Exercise)
    suspend fun updateExerciseMetrics(
        dateIso: String,
        exercise: Exercise,
        weightKg: Double?,
        completedSets: Int?,
        completedReps: String?,
        notes: String
    )
    suspend fun updateExerciseSets(
        dateIso: String,
        exercise: Exercise,
        sets: List<com.sculptflow.domain.model.WorkoutSetEntry>,
        notes: String = ""
    ) {
        val completed = sets.filter { it.isCompleted }
        val targetSets = completed.ifEmpty { sets }
        val maxWeight = targetSets.mapNotNull { it.weightKg }.maxOrNull()
        val repsSummary = targetSets.mapNotNull { it.reps }.takeIf { it.isNotEmpty() }?.joinToString(",")
        updateExerciseMetrics(
            dateIso = dateIso,
            exercise = exercise,
            weightKg = maxWeight,
            completedSets = completed.size.takeIf { it > 0 } ?: sets.size,
            completedReps = repsSummary,
            notes = notes
        )
    }
    suspend fun toggleStretchCompleted(dateIso: String, stretchId: String)
    suspend fun deleteLogForDate(dateIso: String)
    /** Saves how an exercise felt today. Does nothing when the exercise has no log for that day. */
    suspend fun setExerciseEffort(dateIso: String, exercise: Exercise, effort: EffortRating?) {}
    /** Saves or clears the guide's note on an existing log without touching its sets or numbers. */
    suspend fun setExerciseNote(dateIso: String, exercise: Exercise, notes: String) {}
    fun observeRoutineAdditions(): Flow<List<RoutineExerciseAddition>> = flowOf(emptyList())
    suspend fun addExerciseToRoutine(dayType: WorkoutDayType, exerciseId: String) {}
    suspend fun removeExerciseFromRoutine(dayType: WorkoutDayType, exerciseId: String) {}
}

interface BodyMetricsRepository {
    fun observeAllMetrics(): Flow<List<BodyMetricEntry>>
    suspend fun getAllMetricsOnce(): List<BodyMetricEntry>
    suspend fun upsertMetric(entry: BodyMetricEntry)
    suspend fun deleteMetric(id: String)
}

interface PerksRepository {
    fun observePerkRecords(): Flow<List<PerkRecord>>
    suspend fun getAllPerkRecordsOnce(): List<PerkRecord>
    suspend fun ensureUnlocked(perkId: String, unlockedDateIso: String)
    /** Takes back an earned date, but only while the perk is unopened and unclaimed. */
    suspend fun forgetUnopenedUnlock(perkId: String)
    suspend fun markScratched(perkId: String)
    suspend fun toggleClaimed(perkId: String)
    suspend fun updatePerkCustomization(perkId: String, title: String?, subtitle: String?)
}

/**
 * Private, on-device cycle data. Implementations must keep it out of Android cloud backup and out
 * of the JSON export unless [CycleSettings.includeInBackup] is on.
 */
interface CycleRepository {
    fun observeSettings(): Flow<CycleSettings>
    fun currentSettings(): CycleSettings
    fun setEnabled(enabled: Boolean)
    fun setIncludeInBackup(include: Boolean)
    fun observePeriodStarts(): Flow<List<PeriodStart>>
    suspend fun getPeriodStartsOnce(): List<PeriodStart>
    suspend fun logPeriodStart(dateIso: String, source: PeriodStartSource = PeriodStartSource.MANUAL)
    suspend fun deletePeriodStart(dateIso: String)
    suspend fun replaceAllPeriodStarts(starts: List<PeriodStart>)
    /** Synced starts she removed here. A later sync must not bring them back. */
    fun removedSyncedStarts(): Set<String>
    suspend fun applySync(changes: PeriodSyncChanges, source: PeriodStartSource)
    /** Removes every period start and turns the feature off. */
    suspend fun deleteAllCycleData()
}

/** Reads period starts another app shared (Health Connect). Throws when the read fails. */
interface ExternalCycleSource {
    fun isAvailable(): Boolean
    suspend fun hasAccess(): Boolean
    suspend fun readPeriodStarts(since: LocalDate, today: LocalDate): List<LocalDate>
}

/** Strength goals with a finish line. Kept in the main database, so they back up with workouts. */
interface StrengthGoalRepository {
    fun observeGoals(): Flow<List<StrengthGoal>>
    suspend fun getGoalsOnce(): List<StrengthGoal>
    suspend fun upsertGoal(goal: StrengthGoal)
    suspend fun deleteGoal(id: String)
    suspend fun markAchieved(id: String, dateIso: String)
    /** Used by Restore from Backup. */
    suspend fun replaceAllGoals(goals: List<StrengthGoal>)
}

/**
 * Read-only daily steps and sleep from another app (Health Connect). Nothing is written back, and
 * nothing is read until she turns it on and grants access.
 */
interface HealthActivitySource {
    /** Health Connect is installed and up to date on this phone. */
    fun isAvailable(): Boolean
    /** She has granted read access to both steps and sleep. */
    suspend fun hasAccess(): Boolean
    /** One entry per day from [start] to [endInclusive]; a day with no data has nulls. */
    suspend fun readDailyActivity(start: java.time.LocalDate, endInclusive: java.time.LocalDate): List<DailyActivity>
}
