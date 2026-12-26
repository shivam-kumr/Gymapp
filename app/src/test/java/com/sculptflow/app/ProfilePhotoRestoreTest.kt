package com.sculptflow.app

import android.graphics.Bitmap
import android.os.Looper
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.data.backup.BackupSettingsDto
import com.sculptflow.app.data.backup.restoreProfilePhoto
import com.sculptflow.app.data.local.PROFILE_PHOTO
import com.sculptflow.app.platform.ProfilePhotoStore
import com.sculptflow.app.presentation.more.MoreEffect
import com.sculptflow.app.presentation.more.MoreViewModel
import com.sculptflow.domain.model.SessionStatus
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class ProfilePhotoRestoreTest {
    private val app get() = ApplicationProvider.getApplicationContext<SculptFlowApp>()

    private fun tinyValidJpegBase64(): String {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun corruptedOrInvalidPhotoBackupsReturnFalse() {
        val prefs = app.container.preferencesStore
        ProfilePhotoStore.delete(app)

        // Invalid Base64
        assertFalse(
            prefs.restoreProfilePhoto(
                app,
                BackupSettingsDto(profilePicture = PROFILE_PHOTO, profilePhotoJpegBase64 = "%%%not-base64%%%")
            )
        )

        // Valid Base64, invalid image bytes
        val badBytes = Base64.encodeToString("not a jpeg image".toByteArray(), Base64.NO_WRAP)
        assertFalse(
            prefs.restoreProfilePhoto(
                app,
                BackupSettingsDto(profilePicture = PROFILE_PHOTO, profilePhotoJpegBase64 = badBytes)
            )
        )

        // Oversized (> 300 KB)
        val oversized = Base64.encodeToString(ByteArray(310_000), Base64.NO_WRAP)
        assertFalse(
            prefs.restoreProfilePhoto(
                app,
                BackupSettingsDto(profilePicture = PROFILE_PHOTO, profilePhotoJpegBase64 = oversized)
            )
        )

        // Missing photo payload when profilePicture == "photo"
        assertFalse(
            prefs.restoreProfilePhoto(
                app,
                BackupSettingsDto(profilePicture = PROFILE_PHOTO, profilePhotoJpegBase64 = null)
            )
        )

        // Actual write failure (non-empty directory blocks photo.jpg target)
        val blockingDir = ProfilePhotoStore.file(app)
        blockingDir.mkdirs()
        java.io.File(blockingDir, "blocker").writeText("block")
        try {
            assertFalse(
                prefs.restoreProfilePhoto(
                    app,
                    BackupSettingsDto(profilePicture = PROFILE_PHOTO, profilePhotoJpegBase64 = tinyValidJpegBase64())
                )
            )
        } finally {
            blockingDir.deleteRecursively()
        }
    }

    @Test
    fun intentionallyAbsentAndValidPhotosReturnTrue() {
        val prefs = app.container.preferencesStore
        assertTrue(prefs.restoreProfilePhoto(app, BackupSettingsDto(profilePicture = null)))
        assertTrue(prefs.restoreProfilePhoto(app, BackupSettingsDto(profilePicture = "avatar:peach")))

        assertTrue(
            prefs.restoreProfilePhoto(
                app,
                BackupSettingsDto(profilePicture = PROFILE_PHOTO, profilePhotoJpegBase64 = tinyValidJpegBase64())
            )
        )
        assertTrue(ProfilePhotoStore.exists(app))
        ProfilePhotoStore.delete(app)
    }

    @Test
    fun restoreReportsCorruptedPhotoAndRefusesUnsupportedCategoriesWithoutDataLoss() {
        runBlocking {
            app.container.workoutLogRepository.setDayStatus("2026-12-20", SessionStatus.REST_DAY)
        }
        val vm = MoreViewModel(app.container)
        val collected = mutableListOf<MoreEffect>()
        val collectJob = kotlinx.coroutines.CoroutineScope(Dispatchers.Unconfined).launch(start = CoroutineStart.UNDISPATCHED) {
            vm.effects.collect { collected += it }
        }
        try {
            // 1. Corrupted profile photo triggers RestoreReport with photo failure and does not select "photo"
            val badPhotoJson = """
                {"schemaVersion": 6, "exportedAtEpochMs": 1, "sessions": [
                  {"dateIso": "2026-12-20", "dayType": "PULL", "status": "REST_DAY", "entries": []}
                ], "settings": {
                  "profilePicture": "photo",
                  "profilePhotoJpegBase64": "%%%invalid%%%"
                }}
            """.trimIndent()
            vm.restoreBackupJson(badPhotoJson)
            val deadline1 = System.currentTimeMillis() + 10_000L
            while (collected.isEmpty() && System.currentTimeMillis() < deadline1) {
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(25)
            }
            assertTrue("Expected RestoreReport for corrupted photo", collected.isNotEmpty())
            val photoEffect = collected.removeAt(0)
            assertTrue("Expected RestoreReport, got $photoEffect", photoEffect is MoreEffect.RestoreReport)
            val report = photoEffect as MoreEffect.RestoreReport
            assertTrue(report.lines.any { it.contains("Profile photo could not be restored") })
            assertNull(app.container.preferencesStore.state.value.profilePicture)

            // 2. Unsupported category fails preflight validation and leaves existing data intact
            val unsupportedJson = """
                {"schemaVersion": 6, "exportedAtEpochMs": 1, "sessions": [
                  {"dateIso": "2026-12-21", "dayType": "FUTURE_SPLIT", "entries": []}
                ]}
            """.trimIndent()
            vm.restoreBackupJson(unsupportedJson)
            val deadline2 = System.currentTimeMillis() + 10_000L
            while (collected.isEmpty() && System.currentTimeMillis() < deadline2) {
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(25)
            }
            assertTrue("Expected RestoreReport for unsupported category", collected.isNotEmpty())
            val compatEffect = collected.removeAt(0)
            assertTrue("Expected RestoreReport, got $compatEffect", compatEffect is MoreEffect.RestoreReport)
            val compatReport = compatEffect as MoreEffect.RestoreReport
            assertTrue(compatReport.lines.any { it.contains("FUTURE_SPLIT") })
            val logsAfter = runBlocking { app.container.workoutLogRepository.getAllLogsOnce() }
            assertEquals(listOf("2026-12-20"), logsAfter.map { it.dateIso })
        } finally {
            collectJob.cancel()
        }
    }
}

/** Gradle runs JUnit 5; this starts the Robolectric class above. */
class ProfilePhotoRestoreBridgeTest {
    @org.junit.jupiter.api.Test
    fun runProfilePhotoRestoreTests() {
        val result = org.junit.runner.JUnitCore.runClasses(ProfilePhotoRestoreTest::class.java)
        org.junit.jupiter.api.Assertions.assertTrue(
            result.wasSuccessful() && result.runCount == 3,
            result.failures.joinToString("\n") { it.trace }
        )
    }
}
