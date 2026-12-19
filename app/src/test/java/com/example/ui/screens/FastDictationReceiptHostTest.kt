package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.FastSpeechLog
import com.example.audio.PublishedTranscriptCue
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class FastDictationReceiptHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val phrase = "Kommst du morgen noch mit zum Training?"
    private val cue = PublishedTranscriptCue(phrase, 900L, 3000L)
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private val misses = arrayListOf<Pair<String, String>>()
    private var originals = 0
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.lifeFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private class Audio : FastDictationAudio {
        var state = FastDictationSample(0, false)
        var launch: ((Boolean) -> Unit)? = null
        var speed = 0f
        var prepares = 0
        var stops = 0
        lateinit var fail: () -> Unit
        override fun prepare(url: String, ready: () -> Unit, error: () -> Unit) { prepares++; fail = error; ready() }
        override fun playCue(start: Long, end: Long, speed: Float, started: (Boolean) -> Unit) {
            this.speed = speed
            launch = started
        }
        override fun sample() = state
        override fun stopCue() { stops++; state = state.copy(playing = false, naturalEndMs = null) }
        override fun release() = stopCue()
    }
    private fun show(audio: Audio, publisher: Boolean, font: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font)) {
                GermanC1Theme {
                    FastSpeechDiktatSection("https://example.invalid/audio", listOf(cue), "test-cue",
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        onMiss = { a, b -> misses += a to b }, onCheckedOriginal = { originals++ },
                        publisherEvidence = publisher, audioPort = audio)
                }
            }
        }
        node("fast_diktat_start").performClick()
        node("fast_diktat_input").performScrollTo().performTextInput("Kommst du morgen noch mit zum Spiel?")
    }
    private fun playClean(audio: Audio, eof: Boolean = false) {
        node("fast_diktat_play").performScrollTo().performClick()
        compose.runOnIdle { audio.state = FastDictationSample(900, true); audio.launch!!.invoke(true) }
        compose.mainClock.autoAdvance = false
        try {
            listOf(1050L, 1280L, 1510L, 1740L, 1970L, 2200L, 2430L, 2670L, 2910L, 3005L).forEach { p ->
                compose.runOnIdle { audio.state = if (eof && p >= 3000L) FastDictationSample(p, false, 3005L) else FastDictationSample(p, true) }
                compose.mainClock.advanceTimeBy(90)
            }
        } finally { compose.mainClock.autoAdvance = true }
        compose.waitForIdle()
    }

    @Test fun jumpedOrInterruptedCueCannotUnlockAndACompleteOriginalRecordsItsActualTempo() {
        val audio = Audio()
        show(audio, publisher = true, font = 2f)
        node("fast_diktat_check").assertIsNotEnabled()
        node("fast_diktat_play").performScrollTo().performClick()
        val stale = audio.launch!!
        node("fast_diktat_play").performClick()
        compose.runOnIdle { audio.state = FastDictationSample(3000, true); stale(true) }
        node("fast_diktat_check").assertIsNotEnabled()
        node("fast_diktat_play").performClick()
        compose.runOnIdle { audio.state = FastDictationSample(3000, true); audio.launch!!.invoke(true) }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(160)
        compose.mainClock.autoAdvance = true
        node("fast_diktat_error").assertTextContains("nicht vollständig", substring = true)
        node("fast_diktat_check").assertIsNotEnabled()
        snap("01-dictation-incomplete-200")
        node("fast_diktat_retry").performScrollTo().performClick()
        node("fast_diktat_speed_0.75").performScrollTo().performClick()
        playClean(audio)
        node("fast_diktat_check").assertIsEnabled()
        node("fast_diktat_speed_1.25").performScrollTo().performClick()
        node("fast_diktat_check").performScrollTo().performClick()
        assertEquals(0.75f, audio.speed, 0f)
        assertEquals(1, originals)
        assertTrue(misses.isNotEmpty())
        assertEquals(0.75f, FastSpeechLog.load(compose.activity).single().speed, 0f)
        snap("02-dictation-publisher-200")
        playClean(audio)
        assertEquals(1.25f, audio.speed, 0f)
        node("fast_diktat_played_speed").assertTextContains("Gehört bei 0,75×")
        assertEquals(1, FastSpeechLog.load(compose.activity).size)
    }

    @Test fun anAutomaticReferenceIsAComparisonOnlyEvenAtTheNaturalEndOfTheRecording() {
        val audio = Audio()
        show(audio, publisher = false)
        playClean(audio, eof = true)
        node("fast_diktat_check").performScrollTo().performClick()
        node("fast_diktat_result").assertTextContains("automatischen Mitschrift", substring = true)
        assertEquals(0, originals)
        assertTrue(misses.isEmpty())
        assertTrue(FastSpeechLog.load(compose.activity).isEmpty())
        snap("03-dictation-automatic-comparison")
    }
}
