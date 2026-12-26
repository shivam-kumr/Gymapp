package com.sculptflow.app

import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.sculptflow.app.data.backup.BuiltBackup
import com.sculptflow.app.data.backup.WorkoutBackupCodec
import com.sculptflow.app.data.backup.buildBackup
import com.sculptflow.app.platform.backup.AutoBackup
import com.sculptflow.app.platform.backup.BackupProblem
import com.sculptflow.app.platform.backup.BackupResult
import com.sculptflow.app.presentation.more.autoBackupSubtitle
import com.sculptflow.app.presentation.more.friendlyTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class AutoBackupTest {
    private val app get() = ApplicationProvider.getApplicationContext<SculptFlowApp>()
    private val drive = Uri.parse("content://com.google.android.apps.docs.storage/document/acc%3D1%3Bdoc%3D2")
    private val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    /** Android starts WorkManager through androidx.startup, which Robolectric doesn't run. */
    @Before
    fun startWorkManager() {
        runCatching { WorkManager.initialize(app, Configuration.Builder().build()) }
    }

    private var file = ByteArrayOutputStream()
    private fun nextWriteGoesToFile() {
        file = ByteArrayOutputStream()
        shadowOf(app.contentResolver).registerOutputStream(drive, file)
    }

    private fun dailyJobIsQueued() = WorkManager.getInstance(app)
        .getWorkInfosForUniqueWork("dishe_daily_backup").get().any { it.state == WorkInfo.State.ENQUEUED }

    @Test
    fun backsUpDailyAndNeverReplacesAGoodFileWithAnEmptyOne() = runBlocking {
        var content = BuiltBackup("first", hasHistory = true)
        val backup = AutoBackup(app) { content }
        assertEquals(BackupResult.OFF, backup.backUpNow())

        nextWriteGoesToFile()
        assertEquals(BackupResult.SAVED, backup.turnOn(drive))
        assertEquals("first", file.toString())
        assertEquals("Google Drive", backup.state.value.place)
        assertFalse(backup.state.value.isOnThisPhone)
        assertTrue(dailyJobIsQueued())
        val firstTime = backup.state.value.lastBackupAtEpochMs
        assertTrue(firstTime > 0)

        // Opened again the same day: nothing to do. Opened after more than a day: caught up.
        nextWriteGoesToFile()
        content = BuiltBackup("second", hasHistory = true)
        backup.catchUp(firstTime + 60_000)
        assertEquals("", file.toString())
        backup.catchUp(firstTime + 25 * 60 * 60 * 1000L)
        assertEquals("second", file.toString())

        nextWriteGoesToFile()
        content = BuiltBackup("empty phone", hasHistory = false)
        assertEquals(BackupResult.NOTHING_TO_SAVE, backup.backUpNow())
        assertEquals("", file.toString())

        // A new start of the app remembers it all.
        assertEquals(backup.state.value, AutoBackup(app) { content }.state.value)

        backup.turnOff()
        assertFalse(backup.state.value.isOn)
        assertFalse(dailyJobIsQueued())
        assertTrue(app.contentResolver.persistedUriPermissions.none { it.uri == drive })
    }

    @Test
    fun saysSoWhenAWriteFailsOrTheAccessIsGone() = runBlocking {
        val backup = AutoBackup(app) { BuiltBackup("data", hasHistory = true) }
        nextWriteGoesToFile()
        backup.turnOn(drive)
        val savedAt = backup.state.value.lastBackupAtEpochMs

        shadowOf(app.contentResolver).registerOutputStream(drive, object : OutputStream() {
            override fun write(b: Int) = throw IOException("offline")
        })
        assertEquals(BackupResult.FAILED, backup.backUpNow())
        assertEquals(BackupProblem.LAST_TRY_FAILED, backup.state.value.problem)
        assertEquals("the last good time stays", savedAt, backup.state.value.lastBackupAtEpochMs)

        // A goal repository read failure during buildBackup must fail loudly and leave the
        // existing valid backup file completely untouched.
        var failGoalRead = false
        val goodBackup = BuiltBackup("""{"goals":[{"id":"g1"}]}""", hasHistory = true)
        val guarded = AutoBackup(app) {
            if (failGoalRead) throw IOException("goals read failed") else goodBackup
        }
        nextWriteGoesToFile()
        assertEquals(BackupResult.SAVED, guarded.backUpNow())
        val savedJson = file.toString()
        assertEquals(goodBackup.json, savedJson)

        failGoalRead = true
        nextWriteGoesToFile()
        assertEquals(BackupResult.FAILED, guarded.backUpNow())
        assertEquals("", file.toString())
        assertEquals(BackupProblem.LAST_TRY_FAILED, guarded.state.value.problem)

        nextWriteGoesToFile()
        assertEquals(BackupResult.SAVED, backup.backUpNow())
        assertEquals(null, backup.state.value.problem)

        app.contentResolver.releasePersistableUriPermission(drive, readWrite)
        assertEquals(BackupResult.ACCESS_LOST, backup.backUpNow())
        assertEquals("Stopped · choose where to save again", autoBackupSubtitle(backup.state.value))
        backup.turnOff()
    }

    @Test
    fun theDailyFileIsANormalBackup() = runBlocking {
        app.container.workoutLogRepository.setDayStatus("2026-12-20", com.sculptflow.domain.model.SessionStatus.REST_DAY)
        val built = app.container.buildBackup()
        assertTrue(built.hasHistory)
        val read = WorkoutBackupCodec.decodeFull(built.json).getOrThrow()
        assertEquals(app.container.workoutLogRepository.getAllLogsOnce().size, read.logs.size)
        assertEquals(null, read.cycle)
    }

    @Test
    fun timesReadNaturally() {
        val today = LocalDate.parse("2026-12-24")
        fun at(iso: String) = java.time.LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC).toEpochMilli()
        assertEquals("today, 14:05", friendlyTime(at("2026-12-24T14:05"), today, ZoneOffset.UTC))
        assertEquals("yesterday, 09:30", friendlyTime(at("2026-12-23T09:30"), today, ZoneOffset.UTC))
        assertTrue(friendlyTime(at("2026-12-12T21:10"), today, ZoneOffset.UTC).startsWith("12 "))
    }
}

/** Gradle runs JUnit 5; this starts the Robolectric class above. */
class AutoBackupBridgeTest {
    @org.junit.jupiter.api.Test
    fun runAutoBackupTests() {
        val result = org.junit.runner.JUnitCore.runClasses(AutoBackupTest::class.java)
        org.junit.jupiter.api.Assertions.assertTrue(
            result.wasSuccessful() && result.runCount == 4,
            result.failures.joinToString("\n") { it.trace }
        )
    }
}
