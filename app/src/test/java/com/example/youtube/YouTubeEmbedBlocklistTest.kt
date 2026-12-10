package com.example.youtube

import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Embed-blocked videos are remembered and hidden from future lists (9 Dec 2026, Instinct). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class YouTubeEmbedBlocklistTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    @After
    fun reset() = YouTubeEmbedBlocklist.clear(context)

    @Test
    fun addThenIsBlockedAndClear() {
        assertFalse(YouTubeEmbedBlocklist.isBlocked(context, "dQw4w9WgXcQ"))
        YouTubeEmbedBlocklist.add(context, "dQw4w9WgXcQ")
        assertTrue(YouTubeEmbedBlocklist.isBlocked(context, "dQw4w9WgXcQ"))
        assertFalse(YouTubeEmbedBlocklist.isBlocked(context, "jNQXAC9IVRw"))
        YouTubeEmbedBlocklist.clear(context)
        assertFalse(YouTubeEmbedBlocklist.isBlocked(context, "dQw4w9WgXcQ"))
    }

    @Test
    fun invalidIdsAreNotStored() {
        YouTubeEmbedBlocklist.add(context, "not a video!")
        assertFalse(YouTubeEmbedBlocklist.isBlocked(context, "not a video!"))
    }
}
