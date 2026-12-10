package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HybridC1AudioController
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Task 7: media lifecycle reliability for the native audio controller.
 * Robolectric exercises state transitions without a physical device; audible
 * output, audio focus and real interruptions remain device-only verification.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class MediaControllerLifecycleTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `transport calls are safe without an active player`() = runTest {
        val controller = HybridC1AudioController(context, this)
        controller.pause()
        controller.resume()
        controller.seekToMs(1_000)
        controller.seekByMs(-500)
        controller.updateSpeed(2f)
        assertFalse(controller.isPlaying)
        assertEquals(0, controller.positionMs)
        assertEquals(1.5f, controller.playbackSpeed, 0.001f)
        controller.stop()
        controller.release()
        assertFalse(controller.isPlaying)
    }

    @Test
    fun `speed control is bounded to supported range`() = runTest {
        val controller = HybridC1AudioController(context, this)
        controller.updateSpeed(0.1f)
        assertEquals(0.75f, controller.playbackSpeed, 0.001f)
        controller.updateSpeed(9f)
        assertEquals(1.5f, controller.playbackSpeed, 0.001f)
        controller.release()
    }

    @Test
    fun `invalid episode source fails gracefully without a stuck loading state`() = runTest {
        val controller = HybridC1AudioController(context, this)
        val episode = com.example.audio.PodcastEpisodeItem(
            feedId = "invalid", sourceName = "Test", title = "Ungültig",
            audioUrl = "not-a-valid-url", pubDate = "", durationLabel = "", summaryDe = ""
        )
        controller.togglePodcastStream(episode)
        advanceUntilIdle()
        assertFalse("Stream must not report playing after a failed source", controller.isPlaying)
        assertFalse("Loading must not remain stuck", controller.isLoading)
        assertNotNull("Failure must surface an honest message", controller.errorMessage)
        controller.release()
    }

    @Test
    fun `repeated stop and release are idempotent`() = runTest {
        val controller = HybridC1AudioController(context, TestScope())
        repeat(3) {
            controller.stop()
            controller.release()
        }
        assertFalse(controller.isPlaying)
        assertEquals(0, controller.positionMs)
        assertEquals(0, controller.durationMs)
        assertEquals(0, controller.audioSessionId)
    }

    @Test
    fun `source switch key is derived from audio url so track changes reset state`() = runTest {
        val controller = HybridC1AudioController(context, this)
        val a = com.example.audio.PodcastEpisodeItem("f", "S", "A", "https://example.org/a.mp3", "", "", "")
        val b = com.example.audio.PodcastEpisodeItem("f", "S", "B", "https://example.org/b.mp3", "", "", "")
        controller.togglePodcastStream(a)
        advanceUntilIdle()
        val keyA = controller.activeKey
        controller.togglePodcastStream(b)
        advanceUntilIdle()
        assertTrue("Switching episode must change the active key", keyA != controller.activeKey)
        controller.release()
    }
}
