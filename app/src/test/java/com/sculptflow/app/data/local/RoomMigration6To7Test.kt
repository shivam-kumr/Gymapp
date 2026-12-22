package com.sculptflow.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.repository.StrengthGoalRepositoryImpl
import com.sculptflow.domain.model.StrengthGoal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v6 -> v7 adds the strength_goals table. Seeds an exact v6 database (from schemas/.../6.json),
 * migrates, and checks that nothing was lost and that goals can be saved, reached and replaced.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class RoomMigration6To7Test {

    private val v6IdentityHash = "59a252139cfba58936dd02779a0a9b17"

    private fun seedV6(context: Context, dbName: String) {
        val helper = object : SQLiteOpenHelper(context, dbName, null, 6) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `workout_sessions` (`dateIso` TEXT NOT NULL, `dayType` TEXT NOT NULL, `completedStretchIdsCsv` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, `status` TEXT NOT NULL, `swappedExercisesCsv` TEXT NOT NULL, `cyclePhaseTag` TEXT NOT NULL, PRIMARY KEY(`dateIso`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `exercise_logs` (`id` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `exerciseName` TEXT NOT NULL, `dayType` TEXT NOT NULL, `muscleGroup` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `weightKg` REAL, `completedSets` INTEGER, `completedReps` TEXT, `notes` TEXT NOT NULL, `loggedAtEpochMs` INTEGER NOT NULL, `setsCsv` TEXT NOT NULL, `effort` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`dateIso`) REFERENCES `workout_sessions`(`dateIso`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_logs_dateIso` ON `exercise_logs` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_logs_exerciseId` ON `exercise_logs` (`exerciseId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `body_metrics` (`id` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `weightKg` REAL, `waistCm` REAL, `hipGlutesCm` REAL, `thighCm` REAL, `armCm` REAL, `neckCm` REAL, `notes` TEXT NOT NULL, `loggedAtEpochMs` INTEGER NOT NULL, `photoUri` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_metrics_dateIso` ON `body_metrics` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `boyfriend_perks` (`perkId` TEXT NOT NULL, `customTitle` TEXT, `customSubtitle` TEXT, `unlockedDateIso` TEXT, `isScratched` INTEGER NOT NULL, `isClaimed` INTEGER NOT NULL, PRIMARY KEY(`perkId`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routine_additions` (`id` TEXT NOT NULL, `dayType` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `addedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_routine_additions_dayType_exerciseId` ON `routine_additions` (`dayType`, `exerciseId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$v6IdentityHash')")

                db.execSQL("INSERT INTO `workout_sessions` VALUES ('2026-12-20','LEGS','','felt strong',1766217600000,'WORKOUT','','FOLLICULAR')")
                db.execSQL("INSERT INTO `workout_sessions` VALUES ('2026-12-21','PULL','','',1766304000000,'REST_DAY','','')")
                db.execSQL("INSERT INTO `exercise_logs` VALUES ('2026-12-20__hip_thrust','2026-12-20','hip_thrust','Hip Thrust','LEGS','GLUTES',1,60.0,3,'10,10,8','',1766217600000,'1:60:10:1|2:60:10:1|3:60:8:1','HARD')")
                db.execSQL("INSERT INTO `exercise_logs` VALUES ('2026-12-20__rdl','2026-12-20','rdl','Romanian Deadlift','LEGS','HAMSTRINGS',0,NULL,NULL,NULL,'',1766217600000,'','')")
                db.execSQL("INSERT INTO `body_metrics` VALUES ('bm1','2026-12-20',57.4,67.0,96.0,NULL,NULL,31.5,'',1766217600000,NULL)")
                db.execSQL("INSERT INTO `boyfriend_perks` VALUES ('streak_15_chocolate',NULL,NULL,'2026-12-18',1,0)")
                db.execSQL("INSERT INTO `routine_additions` VALUES ('LEGS__fittr_12','LEGS','fittr_12',1,1766217600000)")
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()
    }

    @Test
    fun migration6To7_keepsAllHistoryAndAddsAnEmptyGoalsTable() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_6_7_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)
        seedV6(context, dbName)

        val db = Room.databaseBuilder(context, GymDatabase::class.java, dbName)
            .addMigrations(*GymDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.workoutDao()
            val sessions = dao.getAllSessionsOnce().associateBy { it.session.dateIso }
            assertEquals(2, sessions.size)
            val hip = sessions.getValue("2026-12-20").exercises.first { it.exerciseId == "hip_thrust" }
            assertEquals("1:60:10:1|2:60:10:1|3:60:8:1", hip.setsCsv)
            assertEquals("HARD", hip.effort)
            assertEquals(1, dao.getAllBodyMetricsOnce().size)
            assertEquals(1, dao.getAllPerksOnce().size)
            assertEquals(1, dao.getAllRoutineAdditionsOnce().size)

            val goals = StrengthGoalRepositoryImpl(db.goalDao())
            assertTrue(goals.getGoalsOnce().isEmpty())

            val goal = StrengthGoal(
                id = "g1",
                prGroupId = "hip_thrust",
                exerciseId = "hip_thrust",
                exerciseName = "Hip Thrust",
                targetWeightKg = 70.0,
                targetDateIso = "2027-03-31",
                createdDateIso = "2026-12-22",
                startWeightKg = 60.0,
                createdAtEpochMs = 1L
            )
            goals.upsertGoal(goal)
            assertEquals(listOf(goal), goals.observeGoals().first())

            goals.markAchieved("g1", "2027-02-10")
            goals.markAchieved("g1", "2027-03-01")
            assertEquals("2027-02-10", goals.getGoalsOnce().single().achievedDateIso)

            // A goal with no finish line and no start weight round-trips its nulls.
            goals.replaceAllGoals(listOf(goal.copy(id = "g2", targetDateIso = null, startWeightKg = null)))
            val only = goals.getGoalsOnce().single()
            assertEquals("g2", only.id)
            assertNull(only.targetDateIso)
            assertNull(only.startWeightKg)

            goals.deleteGoal("g2")
            assertTrue(goals.getGoalsOnce().isEmpty())
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }
}
