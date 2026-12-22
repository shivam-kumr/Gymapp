package com.sculptflow.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.repository.CycleRepositoryImpl
import com.sculptflow.app.data.repository.WorkoutLogRepositoryImpl
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v5 -> v6 adds the effort column. Seeds an exact v5 database (from schemas/.../5.json) with real
 * history in every table, migrates, and checks nothing was lost and the new column works.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class RoomMigration5To6Test {

    private val v5IdentityHash = "bee532dff8a3ff21196d843d782dbd14"

    private fun seedV5(context: Context, dbName: String) {
        val helper = object : SQLiteOpenHelper(context, dbName, null, 5) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `workout_sessions` (`dateIso` TEXT NOT NULL, `dayType` TEXT NOT NULL, `completedStretchIdsCsv` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, `status` TEXT NOT NULL, `swappedExercisesCsv` TEXT NOT NULL, `cyclePhaseTag` TEXT NOT NULL, PRIMARY KEY(`dateIso`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `exercise_logs` (`id` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `exerciseName` TEXT NOT NULL, `dayType` TEXT NOT NULL, `muscleGroup` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `weightKg` REAL, `completedSets` INTEGER, `completedReps` TEXT, `notes` TEXT NOT NULL, `loggedAtEpochMs` INTEGER NOT NULL, `setsCsv` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`dateIso`) REFERENCES `workout_sessions`(`dateIso`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_logs_dateIso` ON `exercise_logs` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_logs_exerciseId` ON `exercise_logs` (`exerciseId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `body_metrics` (`id` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `weightKg` REAL, `waistCm` REAL, `hipGlutesCm` REAL, `thighCm` REAL, `armCm` REAL, `neckCm` REAL, `notes` TEXT NOT NULL, `loggedAtEpochMs` INTEGER NOT NULL, `photoUri` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_metrics_dateIso` ON `body_metrics` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `boyfriend_perks` (`perkId` TEXT NOT NULL, `customTitle` TEXT, `customSubtitle` TEXT, `unlockedDateIso` TEXT, `isScratched` INTEGER NOT NULL, `isClaimed` INTEGER NOT NULL, PRIMARY KEY(`perkId`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routine_additions` (`id` TEXT NOT NULL, `dayType` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `addedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_routine_additions_dayType_exerciseId` ON `routine_additions` (`dayType`, `exerciseId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$v5IdentityHash')")

                db.execSQL("INSERT INTO `workout_sessions` VALUES ('2026-12-20','LEGS','','felt strong',1766217600000,'WORKOUT','','FOLLICULAR')")
                db.execSQL("INSERT INTO `workout_sessions` VALUES ('2026-12-21','PULL','','',1766304000000,'REST_DAY','','')")
                db.execSQL("INSERT INTO `exercise_logs` VALUES ('2026-12-20__hip_thrust','2026-12-20','hip_thrust','Hip Thrust','LEGS','GLUTES',1,60.0,3,'10,10,8','',1766217600000,'1:60:10:1|2:60:10:1|3:60:8:1')")
                db.execSQL("INSERT INTO `exercise_logs` VALUES ('2026-12-20__rdl','2026-12-20','rdl','Romanian Deadlift','LEGS','HAMSTRINGS',0,NULL,NULL,NULL,'',1766217600000,'')")
                db.execSQL("INSERT INTO `body_metrics` VALUES ('bm1','2026-12-20',57.4,67.0,96.0,NULL,NULL,31.5,'',1766217600000,NULL)")
                db.execSQL("INSERT INTO `boyfriend_perks` VALUES ('streak_15_chocolate',NULL,NULL,'2026-12-18',1,0)")
                db.execSQL("INSERT INTO `routine_additions` VALUES ('LEGS__fittr_12','LEGS','fittr_12',1,1766217600000)")
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()
    }

    @Test
    fun migration5To6_keepsAllHistoryAndAddsAnEmptyEffortColumn() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_5_6_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)
        seedV5(context, dbName)

        val db = Room.databaseBuilder(context, GymDatabase::class.java, dbName)
            .addMigrations(*GymDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.workoutDao()
            val sessions = dao.getAllSessionsOnce().associateBy { it.session.dateIso }
            assertEquals(2, sessions.size)
            val legDay = sessions.getValue("2026-12-20")
            assertEquals("felt strong", legDay.session.notes)
            assertEquals("FOLLICULAR", legDay.session.cyclePhaseTag)
            assertEquals("REST_DAY", sessions.getValue("2026-12-21").session.status)
            assertEquals(2, legDay.exercises.size)
            val hip = legDay.exercises.first { it.exerciseId == "hip_thrust" }
            assertEquals("1:60:10:1|2:60:10:1|3:60:8:1", hip.setsCsv)
            assertEquals(60.0, hip.weightKg!!, 0.0001)
            assertEquals("", hip.effort)
            assertEquals(1, dao.getAllBodyMetricsOnce().size)
            assertEquals(1, dao.getAllPerksOnce().size)
            assertEquals(1, dao.getAllRoutineAdditionsOnce().size)

            // The column exists with the right shape.
            db.openHelper.readableDatabase.query("PRAGMA table_info(`exercise_logs`)").use { cursor ->
                var found = false
                while (cursor.moveToNext()) {
                    if (cursor.getString(cursor.getColumnIndexOrThrow("name")) == "effort") {
                        found = true
                        assertEquals("TEXT", cursor.getString(cursor.getColumnIndexOrThrow("type")))
                        assertEquals(1, cursor.getInt(cursor.getColumnIndexOrThrow("notnull")))
                    }
                }
                assertTrue("effort column missing after migration", found)
            }

            // Old rows read as "not rated", and a rating survives later set edits.
            val repo = WorkoutLogRepositoryImpl(dao)
            val before = repo.observeLogForDate("2026-12-20").first()!!
            assertNull(before.entries.first { it.exerciseId == "hip_thrust" }.effort)

            val hipThrust = exercise("hip_thrust", "Hip Thrust", MuscleGroup.GLUTES)
            repo.setExerciseEffort("2026-12-20", hipThrust, EffortRating.HARD)
            repo.updateExerciseSets(
                dateIso = "2026-12-20",
                exercise = hipThrust,
                sets = listOf(WorkoutSetEntry(1, 60.0, 10, true), WorkoutSetEntry(2, 55.0, 10, true))
            )
            val after = repo.observeLogForDate("2026-12-20").first()!!
            val hipAfter = after.entries.first { it.exerciseId == "hip_thrust" }
            assertEquals(EffortRating.HARD, hipAfter.effort)
            assertEquals(2, hipAfter.setsDetail.size)

            repo.setExerciseEffort("2026-12-20", hipThrust, null)
            assertNull(repo.observeLogForDate("2026-12-20").first()!!.entries.first { it.exerciseId == "hip_thrust" }.effort)
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun cycleData_livesInItsOwnDatabaseAndDeletesCleanly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cycleDb = Room.inMemoryDatabaseBuilder(context, CyclePrivateDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = CycleRepositoryImpl(context, cycleDb.cycleDao())
            assertFalse("cycle-aware training must be off by default", repo.currentSettings().enabled)
            assertFalse("cycle data must stay out of backups by default", repo.currentSettings().includeInBackup)

            repo.setEnabled(true)
            repo.logPeriodStart("2026-11-24")
            repo.logPeriodStart("2026-12-22")
            repo.logPeriodStart("2026-12-22")
            assertEquals(listOf("2026-12-22", "2026-11-24"), repo.getPeriodStartsOnce().map { it.dateIso })

            repo.deleteAllCycleData()
            assertTrue(repo.getPeriodStartsOnce().isEmpty())
            assertFalse(repo.currentSettings().enabled)
        } finally {
            cycleDb.close()
        }
    }

    private fun exercise(id: String, name: String, muscle: MuscleGroup) = Exercise(
        id = id, name = name, dayType = WorkoutDayType.LEGS, muscleGroup = muscle,
        setsAndReps = "3 x 10", isMustPerform = false, methodology = SetMethodology.STRAIGHT,
        restPeriodLabel = "90s", defaultRestSeconds = 90, guidance = "", formCues = emptyList(),
        assetFolder = "", youtubeUrl = "", youtubeAuthor = ""
    )
}
