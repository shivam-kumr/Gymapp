package com.sculptflow.app.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Her own profile photo: one small square JPEG in the app's private files, never in the gallery or
 * shared storage. Picking a photo crops it to the middle square and shrinks it to [SIZE_PX], so it
 * stays about 30 KB and fits in her backup file.
 */
object ProfilePhotoStore {
    const val SIZE_PX = 384
    private const val QUALITY = 88

    /** Backups never carry a photo bigger than this, in case a file was swapped by hand. */
    private const val MAX_BYTES = 300_000

    fun file(context: Context): File = File(context.filesDir, "profile/photo.jpg")

    fun exists(context: Context): Boolean = file(context).let { it.isFile && it.length() > 0 }

    /** Copies the picked photo in, cropped and shrunk. False when it couldn't be read. */
    suspend fun importFrom(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = decode(context, uri) ?: return@runCatching false
            write(context, squareAndShrink(decoded))
        }.getOrDefault(false)
    }

    fun delete(context: Context) {
        runCatching { file(context).delete() }
    }

    /** The photo as Base64 for the backup file, or null when there is none. */
    fun readBase64(context: Context): String? = runCatching {
        val photo = file(context)
        if (!photo.isFile || photo.length() !in 1..MAX_BYTES) return@runCatching null
        Base64.encodeToString(photo.readBytes(), Base64.NO_WRAP)
    }.getOrNull()

    /** Puts a photo from a backup back. False when the data isn't a usable picture. */
    fun writeBase64(context: Context, base64: String): Boolean = runCatching {
        if (base64.isBlank()) return@runCatching false
        // Reject stray non-Base64 characters (Base64.DEFAULT silently skips invalid chars like '%').
        val compact = base64.replace(Regex("\\s+"), "")
        if (!BASE64_REGEX.matches(compact)) return@runCatching false
        val bytes = Base64.decode(compact, Base64.NO_WRAP)
        if (bytes.size !in 1..MAX_BYTES || !looksLikeSupportedImage(bytes)) return@runCatching false
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching false
        write(context, squareAndShrink(bitmap))
    }.getOrDefault(false)

    private val BASE64_REGEX = Regex("^[A-Za-z0-9+/]+={0,2}$")

    private fun looksLikeSupportedImage(bytes: ByteArray): Boolean {
        val isJpeg = bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        val isPng = bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isWebp = bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() && bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return isJpeg || isPng || isWebp
    }

    private fun write(context: Context, bitmap: Bitmap): Boolean {
        val target = file(context)
        target.parentFile?.mkdirs()
        // Written next to it first, so a failed save never leaves half a photo.
        val temp = File(target.parentFile, "photo.tmp")
        temp.outputStream().use { out -> if (!bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)) return false }
        if (target.exists()) target.delete()
        return temp.renameTo(target)
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            // ImageDecoder turns the photo the right way up by itself.
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val shortSide = min(info.size.width, info.size.height)
                decoder.setTargetSampleSize(max(1, shortSide / (SIZE_PX * 2)))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val shortSide = min(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        val options = BitmapFactory.Options().apply { inSampleSize = max(1, shortSide / (SIZE_PX * 2)) }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val degrees = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (degrees == 0f) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    }

    /** The middle square, at most [SIZE_PX] wide. */
    private fun squareAndShrink(source: Bitmap): Bitmap {
        val side = min(source.width, source.height)
        val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        return if (side <= SIZE_PX) square else Bitmap.createScaledBitmap(square, SIZE_PX, SIZE_PX, true)
    }
}
