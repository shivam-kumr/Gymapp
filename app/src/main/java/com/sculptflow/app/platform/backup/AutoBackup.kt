package com.sculptflow.app.platform.backup

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.backup.BuiltBackup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit

enum class BackupProblem {
    /** Android no longer lets the app write to the file: she has to choose it again. */
    ACCESS_LOST,

    /** This try failed (offline, Drive busy, file deleted). It is tried again by itself. */
    LAST_TRY_FAILED
}

enum class BackupResult { SAVED, NOTHING_TO_SAVE, OFF, ACCESS_LOST, FAILED }

data class AutoBackupState(
    val isOn: Boolean = false,
    val place: String = "",
    /** The file sits on this phone, so it would be lost together with it. */
    val isOnThisPhone: Boolean = false,
    val lastBackupAtEpochMs: Long = 0L,
    val problem: BackupProblem? = null
) {
    /** True when automatic backup is on, has run before, and the last good copy is over 48 h old. */
    fun isStale(nowMs: Long = System.currentTimeMillis()): Boolean =
        isOn && lastBackupAtEpochMs > 0L && (nowMs - lastBackupAtEpochMs) > STALE_MS

    private companion object {
        const val STALE_MS = 48 * 60 * 60 * 1000L
    }
}

/**
 * Writes the normal backup file once a day to one file she picked in Android's own save screen
 * (Google Drive, or anywhere else that shows up there). The app never sees her Google account and
 * needs no sign-in: Android lets it write to that single file and nothing else.
 */
class AutoBackup(
    context: Context,
    private val buildBackup: suspend () -> BuiltBackup
) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver = appContext.contentResolver
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Mutex()

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<AutoBackupState> = _state.asStateFlow()

    private val target: Uri?
        get() = prefs.getString(KEY_URI, null)?.let(Uri::parse)

    private fun readState(): AutoBackupState {
        val uri = target ?: return AutoBackupState()
        return AutoBackupState(
            isOn = true,
            place = prefs.getString(KEY_PLACE, null).orEmpty(),
            isOnThisPhone = uri.authority in ON_PHONE_AUTHORITIES,
            lastBackupAtEpochMs = prefs.getLong(KEY_LAST_OK, 0L),
            problem = BackupProblem.entries.firstOrNull { it.name == prefs.getString(KEY_PROBLEM, null) }
        )
    }

    /** She saved the file somewhere: remember it, write the first backup and repeat it every day. */
    suspend fun turnOn(uri: Uri): BackupResult {
        lock.withLock {
            val kept = runCatching { resolver.takePersistableUriPermission(uri, READ_WRITE) }.isSuccess
            if (!kept) return BackupResult.ACCESS_LOST
            target?.takeIf { it != uri }?.let(::release)
            prefs.edit().clear().putString(KEY_URI, uri.toString()).putString(KEY_PLACE, placeName(uri)).apply()
            _state.value = readState()
        }
        schedule(ExistingPeriodicWorkPolicy.REPLACE)
        return backUpNow()
    }

    /** Stops the daily backup. The file she already has stays where it is. */
    suspend fun turnOff() = lock.withLock {
        WorkManager.getInstance(appContext).cancelUniqueWork(WORK_NAME)
        target?.let(::release)
        prefs.edit().clear().apply()
        _state.value = readState()
    }

    suspend fun backUpNow(): BackupResult = lock.withLock {
        val uri = target ?: return@withLock BackupResult.OFF
        val result = write(uri)
        val edit = prefs.edit()
        when (result) {
            BackupResult.SAVED -> edit.putLong(KEY_LAST_OK, System.currentTimeMillis()).remove(KEY_PROBLEM)
            BackupResult.ACCESS_LOST -> edit.putString(KEY_PROBLEM, BackupProblem.ACCESS_LOST.name)
            BackupResult.FAILED -> edit.putString(KEY_PROBLEM, BackupProblem.LAST_TRY_FAILED.name)
            BackupResult.NOTHING_TO_SAVE, BackupResult.OFF -> edit.remove(KEY_PROBLEM)
        }
        edit.apply()
        _state.value = readState()
        result
    }

    /** Cheap and idempotent: keeps the periodic schedule alive if the OS dropped it. */
    fun ensureScheduled() {
        if (target != null) schedule(ExistingPeriodicWorkPolicy.KEEP)
    }

    /**
     * Called when the app opens. Some phones (realme among them) stop background work for apps that
     * aren't opened often, so a backup that is more than a day old is caught up right here.
     */
    suspend fun catchUp(nowMs: Long = System.currentTimeMillis()) {
        if (target == null) return
        schedule(ExistingPeriodicWorkPolicy.KEEP)
        val age = nowMs - prefs.getLong(KEY_LAST_OK, 0L)
        if (age !in 0 until DAY_MS) backUpNow()
    }

    private suspend fun write(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        val hasGrant = resolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
        if (!hasGrant) return@withContext BackupResult.ACCESS_LOST
        try {
            // Built completely before the file is opened, so an error here can't leave half a backup.
            val backup = buildBackup()
            if (!backup.hasHistory) return@withContext BackupResult.NOTHING_TO_SAVE
            val bytes = backup.json.toByteArray(Charsets.UTF_8)
            // "t" clears the old contents: a shorter backup must not leave the tail of a longer one.
            (resolver.openOutputStream(uri, "wt") ?: throw IOException("No stream")).use { it.write(bytes) }
            BackupResult.SAVED
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            BackupResult.ACCESS_LOST
        } catch (_: Exception) {
            BackupResult.FAILED
        }
    }

    private fun schedule(policy: ExistingPeriodicWorkPolicy) {
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(1, TimeUnit.DAYS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(WORK_NAME, policy, request)
    }

    private fun release(uri: Uri) {
        runCatching { resolver.releasePersistableUriPermission(uri, READ_WRITE) }
    }

    private fun placeName(uri: Uri): String {
        val authority = uri.authority.orEmpty()
        return when {
            authority.startsWith("com.google.android.apps.docs") -> "Google Drive"
            authority in ON_PHONE_AUTHORITIES -> "This phone"
            else -> runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull() ?: "Your chosen file"
        }
    }

    companion object {
        /** Must match the exclusions in the backup rule files: the permission doesn't move to a new phone. */
        const val PREFS_NAME = "dishe_auto_backup"
        const val FILE_NAME = "dishe_daily_backup.json"
        private const val WORK_NAME = "dishe_daily_backup"
        private const val KEY_URI = "uri"
        private const val KEY_PLACE = "place"
        private const val KEY_LAST_OK = "last_ok_ms"
        private const val KEY_PROBLEM = "problem"
        private const val DAY_MS = 24 * 60 * 60 * 1000L
        private const val READ_WRITE =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        private val ON_PHONE_AUTHORITIES = setOf(
            "com.android.externalstorage.documents",
            "com.android.providers.downloads.documents",
            "com.android.providers.media.documents"
        )
    }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as? SculptFlowApp)?.container ?: return Result.failure()
        return when (container.autoBackup.backUpNow()) {
            BackupResult.FAILED -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            else -> Result.success()
        }
    }

    private companion object {
        const val MAX_RETRIES = 4
    }
}
