package com.sculptflow.app.data.repository

import com.sculptflow.domain.model.resolveDayType
import com.sculptflow.domain.model.parseSetsCsv
import com.sculptflow.app.data.catalog.ExerciseSwapCatalog
import com.sculptflow.app.data.catalog.RoutineCatalogSeed
import com.sculptflow.app.data.local.ExerciseLogEntity
import com.sculptflow.app.data.local.RoutineAdditionEntity
import com.sculptflow.app.data.local.WorkoutDao
import com.sculptflow.app.data.local.WorkoutSessionEntity
import com.sculptflow.app.data.mapper.parseSwapsCsv
import com.sculptflow.app.data.mapper.serializeSwapsCsv
import com.sculptflow.app.data.mapper.toDomain
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.PersonalBest
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.model.serializeSetsCsv
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WorkoutLogRepositoryImpl(
    private val dao: WorkoutDao
) : WorkoutLogRepository {

    // Serialises read-modify-write updates of a day's log so a quick double tap on "done"
    // can't flip the same exercise twice or create it twice.
    private val writeLock = Mutex()

    override fun observeAllLogs(): Flow<List<DailyWorkoutLog>> =
        dao.observeAllSessions().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllLogsOnce(): List<DailyWorkoutLog> =
        dao.getAllSessionsOnce().map { it.toDomain() }

    override suspend fun restoreBackupLogs(logs: List<DailyWorkoutLog>) {
        val (sessions, entries) = backupEntities(logs)
        dao.replaceAllBackupData(sessions, entries)
    }

    private fun backupEntities(
        logs: List<DailyWorkoutLog>
    ): Pair<List<WorkoutSessionEntity>, List<ExerciseLogEntity>> {
        val sessions = logs.map { day ->
            WorkoutSessionEntity(
                dateIso = day.dateIso,
                dayType = day.dayType.name,
                completedStretchIdsCsv = day.completedStretchIds.joinToString(","),
                notes = day.notes,
                updatedAtEpochMs = System.currentTimeMillis(),
                status = day.status.name,
                swappedExercisesCsv = serializeSwapsCsv(day.swappedExerciseIds),
                cyclePhaseTag = day.cyclePhaseTag?.name.orEmpty()
            )
        }
        val entries = logs.flatMap { day ->
            day.entries.map { entry ->
                ExerciseLogEntity(
                    id = entry.id.ifBlank { entryId(day.dateIso, entry.exerciseId) },
                    dateIso = day.dateIso,
                    exerciseId = entry.exerciseId,
                    exerciseName = entry.exerciseName,
                    dayType = entry.dayType.name,
                    muscleGroup = entry.muscleGroup.name,
                    isCompleted = entry.isCompleted,
                    weightKg = entry.weightKg,
                    completedSets = entry.completedSets,
                    completedReps = entry.completedReps,
                    notes = entry.notes,
                    loggedAtEpochMs = entry.loggedAtEpochMs.takeIf { it > 0L }
                        ?: System.currentTimeMillis(),
                    setsCsv = serializeSetsCsv(entry.setsDetail),
                    effort = entry.effort?.name.orEmpty()
                )
            }
        }
        return sessions to entries
    }

    override suspend fun restoreFullBackup(
        logs: List<DailyWorkoutLog>,
        bodyMetrics: List<BodyMetricEntry>,
        perkRecords: List<PerkRecord>,
        replaceBodyAndPerks: Boolean,
        routineAdditions: List<RoutineExerciseAddition>,
        replaceRoutineAdditions: Boolean
    ) {
        val (sessions, entries) = backupEntities(logs)
        dao.replaceAllBackupDataAtomically(
            sessions = sessions,
            logs = entries,
            bodyMetrics = if (replaceBodyAndPerks) bodyMetrics.map { it.toEntity() } else null,
            perks = if (replaceBodyAndPerks) perkRecords.map { it.toEntity() } else null,
            routineAdditions = if (replaceRoutineAdditions) {
                routineAdditions.map { add ->
                    RoutineAdditionEntity(
                        id = add.id.ifBlank { "${add.dayType.name}__${add.exerciseId}" },
                        dayType = add.dayType.name,
                        exerciseId = add.exerciseId,
                        orderIndex = add.orderIndex,
                        addedAtEpochMs = add.addedAtEpochMs
                    )
                }
            } else {
                null
            }
        )
    }

    override suspend fun getRoutineAdditionsOnce(): List<RoutineExerciseAddition> =
        dao.getAllRoutineAdditionsOnce().mapNotNull { row ->
            val day = runCatching { WorkoutDayType.valueOf(row.dayType) }.getOrNull() ?: return@mapNotNull null
            RoutineExerciseAddition(
                id = row.id,
                dayType = day,
                exerciseId = row.exerciseId,
                orderIndex = row.orderIndex,
                addedAtEpochMs = row.addedAtEpochMs
            )
        }

    override fun observeLogForDate(dateIso: String): Flow<DailyWorkoutLog?> =
        dao.observeSessionForDate(dateIso).map { it?.toDomain() }

    override fun observePersonalBests(): Flow<List<PersonalBest>> =
        dao.observeCompletedLogsWithWeight().map { rows ->
            val groupMap = (RoutineCatalogSeed.mainExercises + ExerciseSwapCatalog.extraSwapExercises)
                .associate { it.id to it.prGroupId }
            rows
                .groupBy { groupMap[it.exerciseId] ?: it.exerciseId }
                .values
                .mapNotNull { grouped ->
                    val best = grouped.maxByOrNull { it.weightKg ?: 0.0 } ?: return@mapNotNull null
                    val maxKg = best.weightKg ?: return@mapNotNull null
                    PersonalBest(
                        exerciseId = best.exerciseId,
                        exerciseName = best.exerciseName,
                        maxWeightKg = maxKg,
                        repsLabel = best.completedReps.orEmpty(),
                        dateIso = best.dateIso
                    )
                }
                .sortedByDescending { it.maxWeightKg }
        }

    override suspend fun setDayTypeForDate(dateIso: String, dayType: WorkoutDayType) {
        writeLock.withLock {
            val existing = dao.getSessionForDate(dateIso)
            if (existing == null) {
                dao.upsertSession(
                    WorkoutSessionEntity(
                        dateIso = dateIso,
                        dayType = dayType.name,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            } else if (existing.dayType != dayType.name) {
                val current = runCatching { WorkoutDayType.valueOf(existing.dayType) }.getOrDefault(dayType)
                val logged = dao.getLoggedDayTypes(dateIso)
                    .mapNotNull { raw -> runCatching { WorkoutDayType.valueOf(raw) }.getOrNull() }
                val resolved = resolveDayType(current, dayType, logged)
                if (resolved.name != existing.dayType) {
                    dao.upsertSession(
                        existing.copy(
                            dayType = resolved.name,
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    override suspend fun setDayStatus(dateIso: String, status: SessionStatus, notes: String) {
        writeLock.withLock {
            val existing = dao.getSessionForDate(dateIso)
            if (existing == null) {
                dao.upsertSession(
                    WorkoutSessionEntity(
                        dateIso = dateIso,
                        dayType = WorkoutDayType.PULL.name,
                        notes = notes,
                        status = status.name,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            } else {
                dao.upsertSession(
                    existing.copy(
                        status = status.name,
                        notes = notes.ifBlank { existing.notes },
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    override suspend fun swapExerciseForDate(
        dateIso: String,
        dayType: WorkoutDayType,
        originalExerciseId: String,
        replacementExerciseId: String?
    ) {
        writeLock.withLock {
            val existing = dao.getSessionForDate(dateIso) ?: WorkoutSessionEntity(
                dateIso = dateIso,
                dayType = dayType.name
            )
            val swaps = parseSwapsCsv(existing.swappedExercisesCsv).toMutableMap()
            if (replacementExerciseId.isNullOrBlank() || replacementExerciseId == originalExerciseId) {
                swaps.remove(originalExerciseId)
            } else {
                swaps[originalExerciseId] = replacementExerciseId
            }
            dao.upsertSession(
                existing.copy(
                    swappedExercisesCsv = serializeSwapsCsv(swaps),
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun toggleExerciseCompleted(dateIso: String, exercise: Exercise) {
        writeLock.withLock {
            ensureWorkoutSessionActive(dateIso, exercise.dayType)
            val logId = entryId(dateIso, exercise.id)
            val existing = dao.getExerciseLogById(logId)
            val updated = if (existing == null) {
                ExerciseLogEntity(
                    id = logId,
                    dateIso = dateIso,
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    dayType = exercise.dayType.name,
                    muscleGroup = exercise.muscleGroup.name,
                    isCompleted = true,
                    completedSets = exercise.defaultSets,
                    completedReps = exercise.defaultReps.toString(),
                    loggedAtEpochMs = System.currentTimeMillis()
                )
            } else {
                existing.copy(
                    isCompleted = !existing.isCompleted,
                    loggedAtEpochMs = System.currentTimeMillis()
                )
            }
            dao.upsertExerciseLog(updated)
        }
    }

    override suspend fun updateExerciseMetrics(
        dateIso: String,
        exercise: Exercise,
        weightKg: Double?,
        completedSets: Int?,
        completedReps: String?,
        notes: String
    ) {
        writeLock.withLock {
            ensureWorkoutSessionActive(dateIso, exercise.dayType)
            val logId = entryId(dateIso, exercise.id)
            val existing = dao.getExerciseLogById(logId)
            val setCount = completedSets ?: existing?.completedSets ?: exercise.defaultSets
            val updated = ExerciseLogEntity(
                id = logId,
                dateIso = dateIso,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                dayType = exercise.dayType.name,
                muscleGroup = exercise.muscleGroup.name,
                isCompleted = true,
                weightKg = weightKg,
                completedSets = setCount,
                completedReps = completedReps ?: existing?.completedReps ?: exercise.defaultReps.toString(),
                notes = notes,
                loggedAtEpochMs = System.currentTimeMillis(),
                setsCsv = completedSetsCsv(existing, weightKg, setCount, completedReps, exercise.defaultReps),
                effort = existing?.effort.orEmpty()
            )
            dao.upsertExerciseLog(updated)
        }
    }

    /**
     * "Save & Mark Complete" for an exercise that already has per-set detail: every set ends up
     * ticked. Sets she already ticked keep their numbers unless she changed the weight or reps here.
     */
    private fun completedSetsCsv(
        existing: ExerciseLogEntity?,
        weightKg: Double?,
        setCount: Int,
        repsLabel: String?,
        defaultReps: Int
    ): String {
        val old = parseSetsCsv(existing?.setsCsv.orEmpty())
        if (existing == null || old.isEmpty()) return ""
        val edited = weightKg != existing.weightKg || (repsLabel != null && repsLabel != existing.completedReps)
        val reps = repsLabel.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }
        return serializeSetsCsv(
            (1..setCount.coerceIn(1, 10)).map { number ->
                val before = old.getOrNull(number - 1)
                if (before != null && before.isCompleted && !edited) {
                    before
                } else {
                    WorkoutSetEntry(
                        setNumber = number,
                        weightKg = weightKg ?: before?.weightKg,
                        reps = reps.getOrNull(number - 1) ?: reps.lastOrNull() ?: before?.reps ?: defaultReps,
                        isCompleted = true
                    )
                }
            }
        )
    }

    override suspend fun updateExerciseSets(
        dateIso: String,
        exercise: Exercise,
        sets: List<WorkoutSetEntry>,
        notes: String
    ) {
        writeLock.withLock {
            ensureWorkoutSessionActive(dateIso, exercise.dayType)
            val logId = entryId(dateIso, exercise.id)
            val existing = dao.getExerciseLogById(logId)
            val completed = sets.filter { it.isCompleted }
            val activeRef = completed.ifEmpty { sets }
            val summaryWeight = activeRef.mapNotNull { it.weightKg }.filter { it > 0.0 }.maxOrNull()
            val summaryReps = activeRef.mapNotNull { it.reps }.takeIf { it.isNotEmpty() }?.joinToString(",")
            val resolvedNotes = notes.ifBlank { existing?.notes.orEmpty() }
            val updated = ExerciseLogEntity(
                id = logId,
                dateIso = dateIso,
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                dayType = exercise.dayType.name,
                muscleGroup = exercise.muscleGroup.name,
                isCompleted = completed.isNotEmpty(),
                weightKg = summaryWeight,
                completedSets = if (completed.isNotEmpty()) completed.size else sets.size,
                completedReps = summaryReps,
                notes = resolvedNotes,
                loggedAtEpochMs = System.currentTimeMillis(),
                setsCsv = serializeSetsCsv(sets),
                effort = existing?.effort.orEmpty()
            )
            dao.upsertExerciseLog(updated)
        }
    }

    override suspend fun setExerciseEffort(dateIso: String, exercise: Exercise, effort: EffortRating?) {
        writeLock.withLock {
            val existing = dao.getExerciseLogById(entryId(dateIso, exercise.id)) ?: return@withLock
            val stored = effort?.name.orEmpty()
            if (existing.effort != stored) {
                dao.upsertExerciseLog(existing.copy(effort = stored))
            }
        }
    }

    override suspend fun setExerciseNote(dateIso: String, exercise: Exercise, notes: String) {
        writeLock.withLock {
            val existing = dao.getExerciseLogById(entryId(dateIso, exercise.id)) ?: return@withLock
            if (existing.notes != notes) {
                dao.upsertExerciseLog(existing.copy(notes = notes))
            }
        }
    }

    override suspend fun toggleStretchCompleted(dateIso: String, stretchId: String) {
        writeLock.withLock {
            val existing = dao.getSessionForDate(dateIso)
                ?: WorkoutSessionEntity(
                    dateIso = dateIso,
                    dayType = WorkoutDayType.PULL.name
                )
            val currentIds = existing.completedStretchIdsCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
    
            if (!currentIds.add(stretchId)) {
                currentIds.remove(stretchId)
            }
    
            dao.upsertSession(
                existing.copy(
                    completedStretchIdsCsv = currentIds.joinToString(","),
                    status = SessionStatus.WORKOUT.name,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun deleteLogForDate(dateIso: String) {
        dao.deleteSessionForDate(dateIso)
    }

    override fun observeRoutineAdditions(): Flow<List<RoutineExerciseAddition>> =
        dao.observeAllRoutineAdditions().map { rows ->
            rows.mapNotNull { row ->
                val day = runCatching { WorkoutDayType.valueOf(row.dayType) }.getOrNull() ?: return@mapNotNull null
                RoutineExerciseAddition(
                    id = row.id,
                    dayType = day,
                    exerciseId = row.exerciseId,
                    orderIndex = row.orderIndex,
                    addedAtEpochMs = row.addedAtEpochMs
                )
            }
        }

    override suspend fun addExerciseToRoutine(dayType: WorkoutDayType, exerciseId: String) {
        val normalizedDay = when (dayType) {
            WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
            else -> dayType
        }
        val nextOrder = dao.getMaxAdditionOrder(normalizedDay.name) + 1
        dao.upsertRoutineAddition(
            RoutineAdditionEntity(
                id = "${normalizedDay.name}__$exerciseId",
                dayType = normalizedDay.name,
                exerciseId = exerciseId,
                orderIndex = nextOrder,
                addedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun removeExerciseFromRoutine(dayType: WorkoutDayType, exerciseId: String) {
        val normalizedDay = when (dayType) {
            WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
            else -> dayType
        }
        dao.deleteRoutineAddition(normalizedDay.name, exerciseId)
    }

    override suspend fun setCyclePhaseForDate(
        dateIso: String,
        dayTypeFallback: WorkoutDayType,
        cyclePhaseTag: CycleEnergyTag?
    ) {
        writeLock.withLock {
            val existing = dao.getSessionForDate(dateIso)
            if (existing == null) {
                if (cyclePhaseTag != null) {
                    dao.upsertSession(
                        WorkoutSessionEntity(
                            dateIso = dateIso,
                            dayType = dayTypeFallback.name,
                            status = SessionStatus.WORKOUT.name,
                            cyclePhaseTag = cyclePhaseTag.name,
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    )
                }
            } else {
                dao.upsertSession(
                    existing.copy(
                        cyclePhaseTag = cyclePhaseTag?.name.orEmpty(),
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private suspend fun ensureWorkoutSessionActive(dateIso: String, fallbackDayType: WorkoutDayType) {
        val existing = dao.getSessionForDate(dateIso)
        if (existing == null) {
            dao.upsertSession(
                WorkoutSessionEntity(
                    dateIso = dateIso,
                    dayType = fallbackDayType.name,
                    status = SessionStatus.WORKOUT.name,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        } else if (existing.status != SessionStatus.WORKOUT.name) {
            dao.upsertSession(
                existing.copy(
                    status = SessionStatus.WORKOUT.name,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    private fun entryId(dateIso: String, exerciseId: String): String = "${dateIso}__$exerciseId"
}
