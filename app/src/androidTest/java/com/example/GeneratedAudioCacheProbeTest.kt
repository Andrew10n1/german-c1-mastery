package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.audio.HybridC1AudioController
import com.example.audio.WavPcmEncoder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import kotlin.math.sin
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
 * No-key functional probe of the generated-audio (Gemini TTS) cache path:
 * a synthetic PCM WAV is planted at the exact cache location that
 * HybridC1AudioController.speakPhrase resolves for its phrase, then the same
 * playback entry point is driven and must decode the file and advance its
 * playback position.
 *
 * Scope limits, kept deliberately narrow:
 * - Verifies cache hit -> local WAV decode -> position advance with NO network
 *   and NO API key. A live Gemini fetch is still unverified; that needs an
 *   authorized key (not present in the test install).
 * - An advancing position proves decode + player progress. It does NOT prove
 *   audible correct sound: there is no accessible route to capture the
 *   emulator's audio output.
 */
@RunWith(AndroidJUnit4::class)
class GeneratedAudioCacheProbeTest {

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }

    @Test
    fun cachedGeneratedWavPlaysAndPositionAdvances() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val phrase = "Dies ist ein kurzer deutscher Testsatz."
        val cacheKey = sha256("single_v3_$phrase")
        val cacheDir = File(context.cacheDir, "gemini_studio_wav").apply { mkdirs() }
        val cachedFile = File(cacheDir, "$cacheKey.wav")
        cachedFile.delete()
        File(cacheDir, "$cacheKey.meta").delete()

        // 1s of 440 Hz mono 16 kHz PCM16, wrapped with the app's own encoder.
        val pcm = ByteArray(16_000 * 2)
        val buf = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until 16_000) {
            buf.putShort((sin(2.0 * Math.PI * 440.0 * i / 16_000.0) * 12_000).toInt().toShort())
        }
        val wavBytes = WavPcmEncoder.wrapPcm16MonoToWav(pcm, sampleRate = 16_000)
        cachedFile.writeBytes(wavBytes)
        // The controller only serves a cached WAV with an integrity sidecar: "<length> <sha256>".
        val wavHash = MessageDigest.getInstance("SHA-256").digest(wavBytes)
            .joinToString("") { "%02x".format(it) }
        File(cacheDir, "$cacheKey.meta").writeText("${wavBytes.size} $wavHash")
        assertTrue("planted WAV must clear the controller's >128 byte cache check", cachedFile.length() > 128)

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val controller = HybridC1AudioController(context, scope)
        try {
            controller.speakPhrase(phrase)

            val startDeadline = System.currentTimeMillis() + 30_000
            while (!controller.isPlaying && System.currentTimeMillis() < startDeadline) {
                assertNull(
                    "Controller reported an error before playback started: ${controller.errorMessage}",
                    controller.errorMessage
                )
                delay(200)
            }
            assertTrue(
                "Cached generated WAV never started within 30s (error=${controller.errorMessage}, loading=${controller.isLoading})",
                controller.isPlaying
            )

            val posDeadline = System.currentTimeMillis() + 20_000
            while (controller.positionMs <= 0 && System.currentTimeMillis() < posDeadline) {
                delay(200)
            }
            assertTrue(
                "Playback position never advanced (error=${controller.errorMessage})",
                controller.positionMs > 0
            )
        } finally {
            controller.stop()
            controller.release()
            scope.cancel()
            cachedFile.delete()
        }
    }
}
