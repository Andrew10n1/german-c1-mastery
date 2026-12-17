package com.example

import com.example.audio.StudioRetellAudio
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StudioRetellCacheCleanupTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun discardsRecentCompletedAndInterruptedTakesButNotUnrelatedFiles() {
        val cache = temp.root
        val studio = File(cache, "studio-retell").apply { mkdir() }
        val complete = File.createTempFile("take-", ".m4a", studio).apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val interrupted = File.createTempFile("take-", ".m4a", studio)
        val otherFormat = File(studio, "take-note.txt").apply { writeText("local") }
        val otherName = File(studio, "reference.m4a").apply { writeText("local") }
        val nested = File(studio, "take-folder.m4a").apply { mkdir() }
        val nestedTake = File.createTempFile("take-", ".m4a", nested)
        val outside = File.createTempFile("take-", ".m4a", cache).apply { writeText("local") }

        repeat(2) { StudioRetellAudio.discardOrphanedTakes(cache) }

        assertFalse(complete.exists())
        assertFalse(interrupted.exists())
        assertEquals("local", otherFormat.readText())
        assertEquals("local", otherName.readText())
        assertTrue(nestedTake.exists())
        assertEquals("local", outside.readText())
    }

    @Test fun doesNotCreateARecordingDirectoryOnCleanStartup() {
        StudioRetellAudio.discardOrphanedTakes(temp.root)
        assertFalse(File(temp.root, "studio-retell").exists())
    }
}
