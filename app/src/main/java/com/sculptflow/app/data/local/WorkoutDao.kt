package com.sculptflow.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class SessionWithExercises(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "dateIso",
        entityColumn = "dateIso"
    )
    val exercises: List<ExerciseLogEntity>
)

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateIso DESC")
    fun observeAllSessions(): Flow<List<SessionWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateIso DESC")
    suspend fun getAllSessionsOnce(): List<SessionWithExercises>

    @Transaction
    suspend fun replaceAllBackupData(
        sessions: List<WorkoutSessionEntity>,
        logs: List<ExerciseLogEntity>
    ) {
        clearAllSessions()
        sessions.forEach { upsertSession(it) }
        logs.forEach { upsertExerciseLog(it) }
    }

    /**
     * Restores a full backup in ONE transaction: either every table is replaced or nothing is.
     * Body metrics and perks are only touched when the backup file actually carries them, so
     * restoring an older workouts-only backup never wipes check-ins or unlocked perks.
     */
    @Transaction
    suspend fun replaceAllBackupDataAtomically(
        sessions: List<WorkoutSessionEntity>,
        logs: List<ExerciseLogEntity>,
        bodyMetrics: List<BodyMetricEntity>?,
        perks: List<BoyfriendPerkEntity>?,
        routineAdditions: List<RoutineAdditionEntity>? = null
    ) {
        clearAllSessions()
        sessions.forEach { upsertSession(it) }
        logs.forEach { upsertExerciseLog(it) }
        if (bodyMetrics != null) {
            clearAllBodyMetrics()
            if (bodyMetrics.isNotEmpty()) upsertAllBodyMetrics(bodyMetrics)
        }
        if (perks != null) {
            clearAllPerks()
            if (perks.isNotEmpty()) upsertAllPerks(perks)
        }
        if (routineAdditions != null) {
            clearAllRoutineAdditions()
            if (routineAdditions.isNotEmpty()) upsertAllRoutineAdditions(routineAdditions)
        }
    }

    @Query("DELETE FROM workout_sessions")
    suspend fun clearAllSessions()

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE dateIso = :dateIso LIMIT 1")
    fun observeSessionForDate(dateIso: String): Flow<SessionWithExercises?>

    @Query("SELECT * FROM workout_sessions WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getSessionForDate(dateIso: String): WorkoutSessionEntity?

    @Upsert
    suspend fun upsertSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM exercise_logs WHERE id = :id LIMIT 1")
    suspend fun getExerciseLogById(id: String): ExerciseLogEntity?

    @Upsert
    suspend fun upsertExerciseLog(entry: ExerciseLogEntity)

    /** The split of every exercise with something logged that day. */
    @Query("SELECT dayType FROM exercise_logs WHERE dateIso = :dateIso AND isCompleted = 1")
    suspend fun getLoggedDayTypes(dateIso: String): List<String>

    @Query("SELECT * FROM exercise_logs WHERE isCompleted = 1 AND weightKg IS NOT NULL AND weightKg > 0 ORDER BY weightKg DESC, loggedAtEpochMs DESC")
    fun observeCompletedLogsWithWeight(): Flow<List<ExerciseLogEntity>>

    @Query("DELETE FROM workout_sessions WHERE dateIso = :dateIso")
    suspend fun deleteSessionForDate(dateIso: String)

    // Body Metrics (v2)
    @Query("SELECT * FROM body_metrics ORDER BY dateIso DESC, loggedAtEpochMs DESC")
    fun observeAllBodyMetrics(): Flow<List<BodyMetricEntity>>

    @Query("SELECT * FROM body_metrics ORDER BY dateIso DESC, loggedAtEpochMs DESC")
    suspend fun getAllBodyMetricsOnce(): List<BodyMetricEntity>

    @Upsert
    suspend fun upsertBodyMetric(entry: BodyMetricEntity)

    @Upsert
    suspend fun upsertAllBodyMetrics(entries: List<BodyMetricEntity>)

    @Query("DELETE FROM body_metrics WHERE id = :id")
    suspend fun deleteBodyMetric(id: String)

    @Query("DELETE FROM body_metrics")
    suspend fun clearAllBodyMetrics()

    // Boyfriend Perks (v2)
    @Query("SELECT * FROM boyfriend_perks")
    fun observeAllPerks(): Flow<List<BoyfriendPerkEntity>>

    @Query("SELECT * FROM boyfriend_perks")
    suspend fun getAllPerksOnce(): List<BoyfriendPerkEntity>

    @Query("SELECT * FROM boyfriend_perks WHERE perkId = :perkId LIMIT 1")
    suspend fun getPerkById(perkId: String): BoyfriendPerkEntity?

    @Upsert
    suspend fun upsertPerk(perk: BoyfriendPerkEntity)

    @Upsert
    suspend fun upsertAllPerks(perks: List<BoyfriendPerkEntity>)

    @Query("DELETE FROM boyfriend_perks")
    suspend fun clearAllPerks()

    // Custom Routine Additions (v5)
    @Query("SELECT * FROM routine_additions ORDER BY orderIndex ASC, addedAtEpochMs ASC")
    fun observeAllRoutineAdditions(): Flow<List<RoutineAdditionEntity>>

    @Query("SELECT * FROM routine_additions ORDER BY orderIndex ASC, addedAtEpochMs ASC")
    suspend fun getAllRoutineAdditionsOnce(): List<RoutineAdditionEntity>

    @Query("SELECT COALESCE(MAX(orderIndex), 0) FROM routine_additions WHERE dayType = :dayType")
    suspend fun getMaxAdditionOrder(dayType: String): Int

    @Upsert
    suspend fun upsertRoutineAddition(entry: RoutineAdditionEntity)

    @Upsert
    suspend fun upsertAllRoutineAdditions(entries: List<RoutineAdditionEntity>)

    @Query("DELETE FROM routine_additions WHERE dayType = :dayType AND exerciseId = :exerciseId")
    suspend fun deleteRoutineAddition(dayType: String, exerciseId: String)

    @Query("DELETE FROM routine_additions")
    suspend fun clearAllRoutineAdditions()
}
