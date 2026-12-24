package com.sculptflow.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Cycle data lives in its own database file so it can be left out of Android cloud backup and
 * device transfer as a whole (see res/xml/backup_rules.xml and data_extraction_rules.xml). The
 * workout database keeps backing up exactly as before.
 */
@Entity(tableName = "period_starts")
data class PeriodStartEntity(
    @PrimaryKey val dateIso: String,
    val source: String = "MANUAL",
    val loggedAtEpochMs: Long = System.currentTimeMillis()
)

@Dao
interface CycleDao {
    @Query("SELECT * FROM period_starts ORDER BY dateIso DESC")
    fun observePeriodStarts(): Flow<List<PeriodStartEntity>>

    @Query("SELECT * FROM period_starts ORDER BY dateIso DESC")
    suspend fun getPeriodStartsOnce(): List<PeriodStartEntity>

    @Upsert
    suspend fun upsertPeriodStart(entry: PeriodStartEntity)

    @Upsert
    suspend fun upsertAllPeriodStarts(entries: List<PeriodStartEntity>)

    @Query("DELETE FROM period_starts WHERE dateIso = :dateIso")
    suspend fun deletePeriodStart(dateIso: String)

    @Query("DELETE FROM period_starts")
    suspend fun clearAllPeriodStarts()

    @Transaction
    suspend fun applyChanges(remove: List<String>, add: List<PeriodStartEntity>) {
        remove.forEach { deletePeriodStart(it) }
        if (add.isNotEmpty()) upsertAllPeriodStarts(add)
    }

    @Transaction
    suspend fun replaceAllPeriodStarts(entries: List<PeriodStartEntity>) {
        clearAllPeriodStarts()
        if (entries.isNotEmpty()) upsertAllPeriodStarts(entries)
    }
}

@Database(
    entities = [PeriodStartEntity::class],
    version = 1,
    exportSchema = true
)
abstract class CyclePrivateDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao

    companion object {
        /** Must match the exclusions in the backup rule files. */
        const val FILE_NAME = "sculpt_cycle_private.db"

        fun create(context: Context): CyclePrivateDatabase = Room.databaseBuilder(
            context.applicationContext,
            CyclePrivateDatabase::class.java,
            FILE_NAME
        ).build()
    }
}
