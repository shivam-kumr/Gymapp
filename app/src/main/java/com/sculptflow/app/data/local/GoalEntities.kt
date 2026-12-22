package com.sculptflow.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** A strength goal with a finish line. Added in schema v7. */
@Entity(
    tableName = "strength_goals",
    indices = [Index(value = ["prGroupId"])]
)
data class StrengthGoalEntity(
    @PrimaryKey val id: String,
    val prGroupId: String,
    val exerciseId: String,
    val exerciseName: String,
    val targetWeightKg: Double,
    val targetDateIso: String? = null,
    val createdDateIso: String,
    val startWeightKg: Double? = null,
    val achievedDateIso: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Dao
interface GoalDao {
    @Query("SELECT * FROM strength_goals ORDER BY createdAtEpochMs ASC")
    fun observeGoals(): Flow<List<StrengthGoalEntity>>

    @Query("SELECT * FROM strength_goals ORDER BY createdAtEpochMs ASC")
    suspend fun getGoalsOnce(): List<StrengthGoalEntity>

    @Upsert
    suspend fun upsertGoal(goal: StrengthGoalEntity)

    @Query("DELETE FROM strength_goals WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("UPDATE strength_goals SET achievedDateIso = :dateIso WHERE id = :id AND achievedDateIso IS NULL")
    suspend fun markAchieved(id: String, dateIso: String)

    @Query("DELETE FROM strength_goals")
    suspend fun clearGoals()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<StrengthGoalEntity>)

    /** All or nothing, so a failed restore never leaves her with no goals. */
    @Transaction
    suspend fun replaceAllGoals(goals: List<StrengthGoalEntity>) {
        clearGoals()
        insertGoals(goals)
    }
}
