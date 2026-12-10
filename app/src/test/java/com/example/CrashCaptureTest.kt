package com.example.diagnostics

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(SonareRobolectricTestRunner::class)
class CrashCaptureTest {

    private fun context(): Context = RuntimeEnvironment.getApplication()

    @Test
    fun `writes a report containing the exception stack and version`() {
        val context = context()
        CrashCapture.clear(context)
        val file = CrashCapture.writeReport(context, Thread.currentThread(), IllegalStateException("boom"))
        assertTrue(file != null && file.exists())
        val text = file!!.readText()
        assertTrue(text.contains("IllegalStateException"))
        assertTrue(text.contains("boom"))
        assertTrue(Regex("version: \\S+").containsMatchIn(text))
    }

    @Test
    fun `keeps at most 10 reports, newest first`() {
        val context = context()
        CrashCapture.clear(context)
        repeat(14) { CrashCapture.writeReport(context, Thread.currentThread(), RuntimeException("r$it")) }
        val files = CrashCapture.reports(context)
        assertEquals(10, files.size)
        assertTrue(files.first().name > files.last().name)
    }

    @Test
    fun `reports directory is inside app-private storage`() {
        val context = context()
        CrashCapture.writeReport(context, Thread.currentThread(), RuntimeException("x"))
        val dir = File(context.filesDir, "crash-reports")
        assertTrue(dir.isDirectory)
        assertTrue(dir.absolutePath.contains(context.filesDir.absolutePath))
    }
}
