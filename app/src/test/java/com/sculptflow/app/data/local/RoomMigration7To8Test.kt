package com.sculptflow.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.repository.PerksRepositoryImpl
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** v7 -> v8 adds the claimed date to perks. Starts from the exact v7 tables in schemas/.../7.json. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class RoomMigration7To8Test {

    private fun seedV7(context: Context, dbName: String) {
        val schema = File("schemas/com.sculptflow.app.data.local.GymDatabase/7.json").readText()
        val database = JSONObject(schema).getJSONObject("database")
        val helper = object : SQLiteOpenHelper(context, dbName, null, 7) {
            override fun onCreate(db: SQLiteDatabase) {
                val entities = database.getJSONArray("entities")
                for (i in 0 until entities.length()) {
                    val entity = entities.getJSONObject(i)
                    val table = entity.getString("tableName")
                    db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                    val indices = entity.optJSONArray("indices") ?: continue
                    for (j in 0 until indices.length()) {
                        db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                    }
                }
                val setup = database.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
                db.execSQL("INSERT INTO `boyfriend_perks` VALUES ('perk_total_25','Snacks!',NULL,'2026-04-02',1,1)")
                db.execSQL("INSERT INTO `boyfriend_perks` VALUES ('perk_total_50',NULL,NULL,'2026-06-10',0,0)")
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()
    }

    @Test
    fun migration7To8_keepsPerksAndRemembersNewClaims() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_7_8_${System.nanoTime()}.db"
        seedV7(context, dbName)
        val db = Room.databaseBuilder(context, GymDatabase::class.java, dbName)
            .addMigrations(*GymDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val perks = PerksRepositoryImpl(db.workoutDao())
            suspend fun record(id: String) = perks.getAllPerkRecordsOnce().first { it.perkId == id }

            val old = record("perk_total_25")
            assertEquals("Snacks!", old.customTitle)
            assertEquals("2026-04-02", old.unlockedDateIso)
            assertTrue(old.isClaimed)
            assertNull(old.claimedDateIso)

            perks.toggleClaimed("perk_total_50")
            assertTrue(record("perk_total_50").isClaimed)
            assertEquals(LocalDate.now().toString(), record("perk_total_50").claimedDateIso)

            perks.toggleClaimed("perk_total_50")
            assertFalse(record("perk_total_50").isClaimed)
            assertNull(record("perk_total_50").claimedDateIso)
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }
}
