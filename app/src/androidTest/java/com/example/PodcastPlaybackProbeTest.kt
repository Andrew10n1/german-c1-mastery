package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastRssClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Functional probe of the app's own podcast playback path on a device runtime:
 * live public RSS fetch -> episode parse -> HybridC1AudioController.togglePodcastStream
 * -> real MediaPlayer network stream + decode -> playback position must advance.
 *
 * Scope limits, kept deliberately narrow:
 * - Podcast MP3 path only. Says nothing about generated-TTS playback, which needs an
 *   API key that is not available in CI.
 * - An advancing position proves stream connect + decode + player progress. It does NOT
 *   prove audible correct sound: there is no accessible route to capture the emulator's
 *   audio output, so audibility stays unverified.
 */
@RunWith(AndroidJUnit4::class)
class PodcastPlaybackProbeTest {

    @Test
    fun podcastStreamPlaysAndPositionAdvances() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val controller = HybridC1AudioController(context, scope)
        try {
            val result = PodcastRssClient.fetchEpisodes(context, "ams_moove", forceRefresh = true)
            assertTrue(
                "RSS fetch failed: ${result.exceptionOrNull()?.message}",
                result.isSuccess
            )
            val episode = result.getOrThrow().firstOrNull()
            assertTrue("Feed returned no episodes", episode != null)

            controller.togglePodcastStream(episode!!)

            val deadline = System.currentTimeMillis() + 60_000
            while (!controller.isPlaying && System.currentTimeMillis() < deadline) {
                assertNull(
                    "Controller reported an error before playback started: ${controller.errorMessage}",
                    controller.errorMessage
                )
                delay(500)
            }
            assertTrue(
                "Podcast never started within 60s (error=${controller.errorMessage}, loading=${controller.isLoading})",
                controller.isPlaying
            )
            assertTrue("Active source is not the podcast stream", controller.isPodcastStream)
            assertNull("errorMessage set during playback start: ${controller.errorMessage}", controller.errorMessage)

            val pos1 = controller.positionMs
            delay(10_000)
            val pos2 = controller.positionMs
            assertTrue("Playback position did not advance: $pos1 -> $pos2", pos2 > pos1)
            assertNull("errorMessage set during playback: ${controller.errorMessage}", controller.errorMessage)
        } finally {
            controller.release()
            scope.cancel()
        }
    }
}
