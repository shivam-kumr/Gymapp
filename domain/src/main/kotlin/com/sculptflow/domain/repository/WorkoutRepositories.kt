package com.sculptflow.domain.repository

import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.PersonalBest
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.SessionStatus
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
    suspend fun markScratched(perkId: String)
    suspend fun toggleClaimed(perkId: String)
    suspend fun updatePerkCustomization(perkId: String, title: String?, subtitle: String?)
}
