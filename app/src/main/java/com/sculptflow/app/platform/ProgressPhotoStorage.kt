package com.sculptflow.app.platform

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Persists user-picked Body Check-In progress photos into app-private storage so
 * dated visual transformation comparisons stay available offline across reboots.
 */
object ProgressPhotoStorage {

    suspend fun savePickedPhoto(context: Context, sourceUri: Uri, dateIso: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "progress_photos").apply { mkdirs() }
                val file = File(dir, "checkin_${dateIso}_${UUID.randomUUID().toString().take(8)}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null
                Uri.fromFile(file).toString()
            }.getOrNull()
        }

    /** A new, empty file for a photo taken with the in-app camera. */
    fun newPhotoFile(context: Context, dateIso: String): File {
        val dir = File(context.filesDir, "progress_photos").apply { mkdirs() }
        return File(dir, "checkin_${dateIso}_${UUID.randomUUID().toString().take(8)}.jpg")
    }

    fun deletePhotoIfManaged(photoUri: String?) {
        if (photoUri.isNullOrBlank()) return
        runCatching {
            val parsed = Uri.parse(photoUri)
            if (parsed.scheme == "file" && parsed.path?.contains("progress_photos") == true) {
                File(parsed.path!!).delete()
            }
        }
    }
}
