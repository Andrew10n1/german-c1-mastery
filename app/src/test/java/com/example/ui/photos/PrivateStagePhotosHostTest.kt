package com.example.ui.photos

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.SonareRobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrivateStagePhotosHostTest {
    private fun context(): Context = ApplicationProvider.getApplicationContext()

    @Test fun reencodesOrientationWithoutOriginalMetadataAndReadsOnlyItsPrivateSlotAfterReopen() = runBlocking {
        val context = context()
        val source = File(context.cacheDir, "synthetic-original.jpg")
        val image = Bitmap.createBitmap(120, 200, Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.rgb(12, 62, 125))
        source.outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        image.recycle()
        ExifInterface(source.absolutePath).apply {
            setAttribute(ExifInterface.TAG_MAKE, "synth-test-device")
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        val store = PrivateStagePhotos(context)
        assertEquals(PrivatePhotoWrite.SAVED, store.importFrom(PrivateStagePhotoSlot.TODAY_SECOND) { source.inputStream() })
        val previous = checkNotNull(store.images.value[PrivateStagePhotoSlot.TODAY_SECOND]).copy
        assertTrue(previous.canonicalPath.startsWith(context.noBackupFilesDir.canonicalPath + File.separator))
        assertFalse(previous.canonicalPath.startsWith(context.filesDir.canonicalPath + File.separator))
        assertEquals("today-second.jpg", previous.name)
        val reopened = PrivateStagePhotos(context)
        reopened.load()
        assertEquals(setOf(PrivateStagePhotoSlot.TODAY_SECOND), reopened.images.value.keys)
        val decoded = checkNotNull(previous.inputStream().use { BitmapFactory.decodeStream(it) })
        assertEquals(200, decoded.width)
        assertEquals(120, decoded.height)
        decoded.recycle()
        val metadata = ExifInterface(previous.path)
        assertNull(metadata.getAttribute(ExifInterface.TAG_MAKE))
        assertFalse(metadata.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) == ExifInterface.ORIENTATION_ROTATE_90)
        assertTrue(reopened.remove(PrivateStagePhotoSlot.TODAY_SECOND))
        assertFalse(previous.exists())
        reopened.load()
        assertTrue(reopened.images.value.isEmpty())
    }

    @Test fun invalidTooLargeOrUnopenableInputNeverDestroysAPreviousPrivatePhoto() = runBlocking {
        val store = PrivateStagePhotos(context())
        val slot = PrivateStagePhotoSlot.LISTENING
        val image = Bitmap.createBitmap(40, 60, Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.rgb(62, 97, 26))
        val bytes = java.io.ByteArrayOutputStream().use { buffer ->
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, buffer)); buffer.toByteArray()
        }
        image.recycle()
        assertEquals(PrivatePhotoWrite.SAVED, store.importFrom(slot) { ByteArrayInputStream(bytes) })
        val before = checkNotNull(store.images.value[slot])
        val previous = before.copy.readBytes()
        assertEquals(PrivatePhotoWrite.INVALID_IMAGE, store.importFrom(slot) { ByteArrayInputStream("not an image".toByteArray()) })
        assertEquals(PrivatePhotoWrite.INVALID_IMAGE, store.importFrom(slot) {
            object : InputStream() {
                override fun read(): Int = 0
                override fun read(b: ByteArray, off: Int, len: Int): Int = len
            }
        })
        assertEquals(PrivatePhotoWrite.UNAVAILABLE, store.importFrom(slot) { null })
        assertEquals(PrivatePhotoWrite.UNAVAILABLE, store.import(slot, Uri.parse("file:///not-accepted.jpg")))
        assertEquals(before, store.images.value[slot])
        assertArrayEquals(previous, before.copy.readBytes())
    }
}
