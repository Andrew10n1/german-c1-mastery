package com.example.ui.photos

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.AtomicFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class PrivateStagePhotoSlot(val fileKey: String, val labelDe: String) {
    TODAY_FIRST("today-first", "Heute: erstes Titelbild"),
    TODAY_SECOND("today-second", "Heute: zweites Titelbild"),
    LISTENING("listening", "Studio: Hören"),
    READER_CITY("reader-city", "Lesesaal: Stadt und Architektur"),
}

/** A cache key revision, not a photo URI that can be shared outside the app. */
internal data class PrivateStagePhoto(val copy: File, val revision: Long)

internal enum class PrivatePhotoWrite { SAVED, UNAVAILABLE, INVALID_IMAGE, COULD_NOT_WRITE }

/**
 * Four optional device-only decorative images. Kept out of normal app files,
 * Android backup and Sonare's own learner export. Never keep the external URI,
 * original bytes, filename or EXIF. Only this store reads or replaces the copy.
 */
internal class PrivateStagePhotos(context: Context) {
    private val app = context.applicationContext
    private val folder = File(app.noBackupFilesDir, "private-stage-photos")
    private val access = Mutex()
    private var revision = 0L
    private val state = MutableStateFlow<Map<PrivateStagePhotoSlot, PrivateStagePhoto>>(emptyMap())
    val images = state.asStateFlow()

    private fun imageFile(slot: PrivateStagePhotoSlot) = File(folder, "${slot.fileKey}.jpg")

    suspend fun load() = withContext(Dispatchers.IO) {
        access.withLock {
            state.value = PrivateStagePhotoSlot.entries.mapNotNull { slot ->
                val file = imageFile(slot)
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                val valid = try {
                    AtomicFile(file).openRead().use { BitmapFactory.decodeStream(it, null, options) }
                    options.outWidth > 0 && options.outHeight > 0 && options.outMimeType == "image/jpeg"
                } catch (_: IOException) { false }
                if (valid) slot to PrivateStagePhoto(file, ++revision) else null
            }.toMap()
        }
    }

    suspend fun import(slot: PrivateStagePhotoSlot, uri: Uri): PrivatePhotoWrite {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return PrivatePhotoWrite.UNAVAILABLE
        return importFrom(slot) { app.contentResolver.openInputStream(uri) }
    }

    /** Source seam for local storage verification without a provider or a user photo. */
    internal suspend fun importFrom(slot: PrivateStagePhotoSlot, open: () -> InputStream?): PrivatePhotoWrite =
        withContext(Dispatchers.IO) {
            access.withLock {
                val bytes = try { open()?.use(::boundedBytes) }
                    catch (_: IOException) { return@withLock PrivatePhotoWrite.UNAVAILABLE }
                    catch (_: SecurityException) { return@withLock PrivatePhotoWrite.UNAVAILABLE }
                    catch (_: IllegalArgumentException) { return@withLock PrivatePhotoWrite.INVALID_IMAGE }
                if (bytes == null) return@withLock PrivatePhotoWrite.UNAVAILABLE
                val image = try { decodePhoto(bytes) } catch (_: IllegalArgumentException) { null }
                    ?: return@withLock PrivatePhotoWrite.INVALID_IMAGE
                try {
                    if (!folder.isDirectory && !folder.mkdirs()) return@withLock PrivatePhotoWrite.COULD_NOT_WRITE
                    val encoded = ByteArrayOutputStream().use { buffer ->
                        if (!image.compress(Bitmap.CompressFormat.JPEG, 87, buffer)) return@withLock PrivatePhotoWrite.COULD_NOT_WRITE
                        buffer.toByteArray()
                    }
                    val target = AtomicFile(imageFile(slot))
                    val output = target.startWrite()
                    try {
                        output.write(encoded)
                        target.finishWrite(output)
                    } catch (_: IOException) {
                        target.failWrite(output)
                        return@withLock PrivatePhotoWrite.COULD_NOT_WRITE
                    }
                    if (!target.openRead().use { boundedBytes(it).contentEquals(encoded) }) {
                        return@withLock PrivatePhotoWrite.COULD_NOT_WRITE
                    }
                    state.value = state.value + (slot to PrivateStagePhoto(target.baseFile, ++revision))
                    PrivatePhotoWrite.SAVED
                } catch (_: IOException) {
                    PrivatePhotoWrite.COULD_NOT_WRITE
                } finally {
                    image.recycle()
                }
            }
        }

    suspend fun remove(slot: PrivateStagePhotoSlot): Boolean = withContext(Dispatchers.IO) {
        access.withLock {
            val file = imageFile(slot)
            val atomic = AtomicFile(file)
            atomic.delete()
            val remains = try {
                atomic.openRead().use { true }
            } catch (_: java.io.FileNotFoundException) {
                file.exists()
            } catch (_: IOException) { true }
            if (!remains) state.value = state.value - slot
            !remains
        }
    }
}

private const val MAX_PHOTO_BYTES = 12 * 1024 * 1024
private const val MAX_SOURCE_PIXELS = 48_000_000L
private const val MAX_RENDER_EDGE = 1600

private fun boundedBytes(stream: InputStream): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val n = stream.read(buffer)
        if (n < 0) break
        if (n == 0) {
            val one = stream.read()
            if (one < 0) break
            require(result.size() < MAX_PHOTO_BYTES)
            result.write(one)
        } else {
            require(n <= MAX_PHOTO_BYTES - result.size())
            result.write(buffer, 0, n)
        }
    }
    return result.toByteArray()
}

private fun decodePhoto(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
        bounds.outWidth.toLong() * bounds.outHeight > MAX_SOURCE_PIXELS ||
        bounds.outMimeType !in setOf("image/jpeg", "image/png", "image/webp")) return null
    val size = maxOf(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (size / sample > MAX_RENDER_EDGE * 2) sample *= 2
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }) ?: return null
    val orientation = try {
        ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } catch (_: IOException) { ExifInterface.ORIENTATION_NORMAL }
    val matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { setRotate(90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { setRotate(-90f); postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
        }
        val scale = minOf(1f, MAX_RENDER_EDGE.toFloat() / maxOf(decoded.width, decoded.height))
        postScale(scale, scale)
    }
    return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        .also { if (it !== decoded) decoded.recycle() }
}
