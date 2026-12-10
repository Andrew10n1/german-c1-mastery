package com.example.audio

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.sin

/**
 * End-to-end coverage of the speech pipeline stages that run on the JVM:
 * synthetic PCM -> voice activity detection -> WAV encoding -> transcription
 * feedback (prosody) -> pronunciation feedback (phoneme analyzer).
 *
 * The two device-only seams (microphone capture via SpeechRecognizer and the
 * native whisper_jni ASR library) are asserted to declare themselves honestly
 * unavailable in this environment instead of pretending to pass.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SpeechPipelineE2eTest {

    private val sampleRate = 16_000

    // 3 Dec 2026 (Instinct): GermanSpeechRecognizerController holds Compose
    // mutableStateOf fields. Creating and writing them in the global snapshot
    // outside a composition left a later compose test in the same fork
    // (DiktatScreenTest after MainActivityNavigationTest) never idle
    // (AppNotIdleException at setContent; bisected in CI, runs 47067368863 and
    // 47072145518). Controller use below runs inside Snapshot.withMutableSnapshot.

    private fun sinePcm16Mono(
        frames: Int,
        amplitude: Double,
        frequencyHz: Double = 440.0,
        startPhase: Double = 0.0
    ): ByteArray {
        val out = ByteArray(frames * 2)
        for (i in 0 until frames) {
            val sample = (amplitude * sin(2.0 * PI * frequencyHz * i / sampleRate + startPhase))
                .coerceIn(-1.0, 1.0)
            val value = (sample * 32767.0).toInt()
            out[i * 2] = (value and 0xFF).toByte()
            out[i * 2 + 1] = ((value shr 8) and 0xFF).toByte()
        }
        return out
    }

    @Test
    fun `pcm flows through vad to a captured speech segment`() {
        val detector = PcmVoiceActivityDetector()
        val frame = sinePcm16Mono(frames = 480, amplitude = 0.5) // 30 ms @ 16 kHz
        val silence = ByteArray(480 * 2)

        repeat(5) { detector.process(silence) }

        var startedAt = -1
        var capturedBytes = 0
        var ended = false
        for (n in 0 until 4) {
            val result = detector.process(frame)
            if (result.speechStarted) startedAt = n
            capturedBytes += result.captureFrames.sumOf { it.size }
        }
        assertTrue("VAD did not detect speech onset", startedAt >= 0)
        assertTrue("VAD captured no audio during speech", capturedBytes > 0)

        repeat(12) { n ->
            val result = detector.process(silence)
            if (n >= 9 && result.speechEnded) ended = true
        }
        assertTrue("VAD did not close the speech segment after silence", ended)
    }

    @Test
    fun `wav encoder wraps vad capture into a parseable 16 kHz wav header`() {
        val pcm = sinePcm16Mono(frames = 1_600, amplitude = 0.5) // 100 ms
        val wav = WavPcmEncoder.wrapPcm16MonoToWav(pcm, sampleRate = sampleRate)

        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
        assertEquals(pcm.size, readLeInt(wav, 40))
        assertEquals(sampleRate, readLeInt(wav, 24))
        assertEquals(wav.size, 44 + pcm.size)
    }

    @Test
    fun `transcript triggers prosody feedback with filler detection and flow score`() {
        val controller = Snapshot.withMutableSnapshot {
            GermanSpeechRecognizerController(ApplicationProvider.getApplicationContext())
        }
        val transcript = "ähm das Meeting wurde verschoben, also das Meeting wurde verschoben"

        Snapshot.withMutableSnapshot { controller.analyzeProsody(transcript, customDurationSec = 12f) }

        val metrics = controller.prosodyMetrics
        assertNotNull("analyzeProsody produced no metrics", metrics)
        metrics!!
        assertEquals(10, transcript.trim().split(Regex("[\\s,;.!?…-]+")).count { it.isNotBlank() })
        assertEquals(50, metrics.wordsPerMinute)
        assertEquals(1, metrics.fillerWordCount)
        assertTrue(metrics.detectedFillers.contains("ähm"))
        assertEquals(SpeechDurationSource.PROVIDED_DURATION_OVERRIDE, metrics.durationSource)
        assertNotNull(metrics.flowScorePercent)
        assertNotEquals("", metrics.summaryFeedbackDe)
    }

    @Test
    fun `phoneme analyzer builds word breakdown and category scores from transcript`() {
        val analyzer = GermanPhonemeAnalyzer // object, not a class
        val transcript = "Ich möchte das Buch über die Straße im Wald lesen"

        val report = analyzer.analyzeTranscriptAndAudio(transcript)

        assertEquals(transcript, report.transcriptAnalyzed)
        assertTrue("Expected phoneme-bearing words in breakdown", report.wordBreakdown.isNotEmpty())
        assertTrue(
            "Expected 'Buch' classified with a target span",
            report.wordBreakdown.any { it.word == "Buch" && it.targetPhonemeSpan.isNotBlank() }
        )
        assertEquals(GermanPhonemeCategory.entries.size, report.categoryScores.size)
        // No aligned audio evidence in this path, so the report must not fake a score.
        assertEquals(null, report.overallAccuracyPercent)
        assertNotEquals("", report.primaryCoachingTipDe)
    }

    @Test
    fun `pcm evidence feeds acoustic telemetry in the phoneme report`() {
        val analyzer = GermanPhonemeAnalyzer
        val pcm = sinePcm16Mono(frames = sampleRate / 2, amplitude = 0.5) // 0.5 s @ 16 kHz
        val transcript = "ähm das Meeting wurde verschoben, also das Meeting wurde verschoben"

        val report = analyzer.analyzeTranscriptAndAudio(transcript, pcm16Mono = pcm)

        val acoustic = report.acousticSummary
        assertNotNull(acoustic)
        assertEquals(0.5f, acoustic.durationSec!!, 0.05f)
        assertTrue(acoustic.energyRms ?: 0f > 0f)
        assertNotNull(acoustic.estimatedWpm)
        assertTrue(report.wordBreakdown.isNotEmpty())
    }

    @Test
    fun `device-only stages declare themselves unavailable instead of faking success`() {
        // Native ASR (whisper_jni) does not load on the JVM; the repo must surface that.
        assertTrue(
            "Whisper native library must report itself unavailable on the JVM test host",
            !WhisperRecognizer.isNativeAvailable
        )

        // The Android SpeechRecognizer is unavailable under Robolectric; the controller
        // must report the German availability message rather than silently succeeding.
        val controller = Snapshot.withMutableSnapshot {
            GermanSpeechRecognizerController(ApplicationProvider.getApplicationContext())
        }
        Snapshot.withMutableSnapshot { controller.startListening() }
        assertTrue(!controller.isListening)
        assertEquals(
            "Spracherkennung ist auf diesem Gerät nicht verfügbar.",
            controller.errorMessage
        )
    }

    private fun readLeInt(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }
}
