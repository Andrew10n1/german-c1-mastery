package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import com.example.data.curriculum.HoerbuchLibrary
import com.example.data.curriculum.HoerbuchLoader
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.SentenceAttemptStore
import com.example.domain.engine.SpeechCoverageStore
import com.example.domain.engine.SpeechRhythm
import com.example.ui.theme.GermanC1Theme
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class ShadowRoundHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val temp = TemporaryFolder()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun actualLibrary(): HoerbuchLibrary {
        val ctx = RuntimeEnvironment.getApplication()
        System.getProperty("sonare.host.shadowAssets")?.let { archive ->
            check((android.content.res.AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
                .invoke(ctx.assets, archive) as Int) > 0)
        }
        return HoerbuchLoader.load(ctx).also { check(hoerbuchShadowItems(it).size >= 6) }
    }
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.shadowFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }

    private class FakeAudio : ShadowRoomAudio {
        val events = mutableListOf<(ShadowPlayback) -> Unit>()
        val items = mutableListOf<HoerbuchDiktatItem>()
        var stops = 0
        override fun play(item: HoerbuchDiktatItem, speed: Float, events: (ShadowPlayback) -> Unit) { items += item; this.events += events }
        override fun stop() { stops++ }
        override fun setSpeed(speed: Float) {}
        override fun tick() {}
        override fun close() { stops++ }
        fun finish() { events.last()(ShadowPlayback.ENDED) }
    }
    private class FakeMic : ShadowRoomMic {
        override var available by mutableStateOf(true)
        override var listening by mutableStateOf(false)
        override var waiting by mutableStateOf(false)
        override val level get() = .19f
        override var transcript by mutableStateOf("")
        override var error by mutableStateOf<String?>(null)
        override val trace get() = emptyList<SpeechRhythm.LoudnessSample>()
        var starts = 0
        var cancels = 0
        override fun start(): Boolean { starts++; listening = true; waiting = false; transcript = ""; error = null; return true }
        override fun stop() { waiting = true; listening = false }
        override fun cancel() { cancels++; listening = false; waiting = false; transcript = ""; error = null }
        fun finish(spoken: String, missing: Boolean = false) { waiting = false; listening = false; transcript = spoken; error = if (missing) "Kein Wort erkannt." else null }
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun playbackAndTwoSameCueTakesNeverAdvanceOrBecomePronunciation() {
        val library = actualLibrary()
        val deck = shadowRound(hoerbuchShadowItems(library), 0)
        val first = deck.first()
        val audio = FakeAudio()
        val mic = FakeMic()
        val known = CopyOnWriteArrayList<ShadowTakeLog>()
        val dir = temp.newFolder()
        val history = SentenceAttemptStore(dir)
        val log = SpeechCoverageStore(dir)
        val restore = StateRestorationTester(compose)
        var pronunciation = 0
        var backs = 0
        restore.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                GermanC1Theme {
                    ShadowPracticeRoom(library, audio, mic, { backs++ }, persist = { take -> withContext(Dispatchers.IO) {
                        log.append(take.snapshot.timeMs, "hoerbuch_nachsprechen", take.heard, take.compared)
                        history.save(take.cue, take.snapshot)
                        known += take
                    } }, onPronunciationResult = { _, _ -> pronunciation++ })
                }
            }
        }
        node("shadow_cue_number").assertTextEquals("SATZ 1 VON 5")
        val back = node("hoerbuch_shadowing_back").assertIsDisplayed()
        val backAnchor = back.fetchSemanticsNode().boundsInRoot
        node("hoerbuch_shadowing_record").assertDoesNotExist()
        snap("01-original-cue-200")
        node("hoerbuch_shadowing_model").performClick()
        node("hoerbuch_shadowing_model").performClick() // cancel the first seek
        compose.runOnIdle { audio.events[0](ShadowPlayback.STARTED); audio.events[0](ShadowPlayback.ENDED) }
        node("hoerbuch_shadowing_record").assertDoesNotExist()
        node("hoerbuch_shadowing_model").performClick()
        compose.runOnIdle { audio.events[1](ShadowPlayback.STARTED) }
        node("hoerbuch_shadowing_record").assertDoesNotExist()
        snap("02-playback-excludes-mic-200")
        compose.runOnIdle { audio.finish() }
        assertEquals(listOf(first, first), audio.items)
        node("hoerbuch_shadowing_record").assertIsDisplayed().performClick()
        snap("03-live-mic-200")
        node("hoerbuch_shadowing_record").performClick() // allow final, not an extra take
        node("shadow_cancel_take").assertIsDisplayed()
        compose.runOnIdle { mic.finish("", missing = true) }
        waitFor("hoerbuch_shadowing_error")
        assertTrue(known.isEmpty())
        node("hoerbuch_shadowing_record").performClick()
        node("shadow_status").assertTextEquals("Mikrofon ist an.")
        compose.runOnIdle { mic.finish(first.sentence.text.split(' ').take(3).joinToString(" ")) }
        waitFor("hoerbuch_shadowing_result")
        node("hoerbuch_shadowing_record").assertIsDisplayed().performClick()
        node("shadow_status").assertTextEquals("Mikrofon ist an.")
        compose.runOnIdle { mic.finish(first.sentence.text) }
        compose.waitUntil(10_000) {
            // Query semantics so the host pumps the Android snapshot before checking the IO receipt.
            compose.onAllNodesWithTag("hoerbuch_shadowing_result").fetchSemanticsNodes().isNotEmpty() && known.size == 2
        }
        node("shadow_cue_number").assertTextEquals("SATZ 1 VON 5")
        node("hoerbuch_shadowing_evidence_scope").performScrollTo().assertIsDisplayed()
        node("hoerbuch_shadowing_next").assertIsDisplayed()
        assertEquals(0, pronunciation)
        assertEquals(backAnchor, back.fetchSemanticsNode().boundsInRoot)
        assertTrue(known[0].snapshot.heardPercent < known[1].snapshot.heardPercent)
        assertEquals(known[1].snapshot, history.load(shadowCueKey(first)))
        assertEquals(2, log.load().size)
        compose.onNodeWithText("Wortlaut: 100\u00A0%").performScrollTo().assertIsDisplayed()
        assertTrue(node("shadow_text_credit").fetchSemanticsNode().config.contains(androidx.compose.ui.semantics.SemanticsProperties.Text))
        snap("04-limited-result-200")
        restore.emulateSavedInstanceStateRestore()
        waitFor("shadow_restored_result")
        node("shadow_restored_result").assertTextEquals("Letzter Versuch: 100 % Textabdeckung")
        node("hoerbuch_shadowing_result").assertDoesNotExist()
        node("hoerbuch_shadowing_next").performClick()
        repeat(4) { node("hoerbuch_shadowing_skip").assertIsDisplayed().performClick() }
        waitFor("hoerbuch_shadowing_summary")
        compose.onNodeWithText("1 von 5 Sätzen verglichen").assertIsDisplayed()
        node("shadow_skipped_total").assertTextEquals("4 übersprungen")
        snap("05-single-compared-four-skipped-200")
        node("hoerbuch_shadowing_again").performClick()
        node("shadow_cue_number").assertTextEquals("SATZ 1 VON 5")
        node("hoerbuch_shadowing_sentence").assertTextEquals(shadowRound(hoerbuchShadowItems(library), 1).first().sentence.text)
        node("hoerbuch_shadowing_record").assertDoesNotExist()
        assertEquals(0, backs)
    }

    @Test fun goingToBackgroundOrBackDiscardsTheArmedTakeAndRequiresAudioAgain() {
        val library = actualLibrary()
        val audio = FakeAudio()
        val mic = FakeMic()
        var backs = 0
        val taken = CopyOnWriteArrayList<ShadowTakeLog>()
        compose.setContent { GermanC1Theme { ShadowPracticeRoom(library, audio, mic, { backs++ }, persist = { taken += it }) } }
        node("hoerbuch_shadowing_model").performClick()
        compose.runOnIdle { audio.events.last()(ShadowPlayback.STARTED); audio.finish() }
        node("hoerbuch_shadowing_record").performClick()
        assertEquals(1, mic.starts)
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        assertTrue(mic.cancels > 0)
        compose.runOnIdle { mic.finish(audio.items.first().sentence.text) }
        node("hoerbuch_shadowing_result").assertDoesNotExist()
        node("hoerbuch_shadowing_record").assertDoesNotExist()
        assertTrue(taken.isEmpty())
        node("hoerbuch_shadowing_model").performClick()
        compose.runOnIdle { audio.events.last()(ShadowPlayback.STARTED); audio.finish() }
        node("hoerbuch_shadowing_record").performClick()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(1, backs)
        assertTrue(!mic.listening)
        assertTrue(taken.isEmpty())
    }

    @Test fun missingBundledClipNeverUnlocksSpeech() {
        val library = actualLibrary().let { lib -> lib.copy(clips = lib.clips.map { it.copy(audioFile = "never-in-the-app-witness.m4a") }) }
        val audio = ShadowBundledAudio(RuntimeEnvironment.getApplication())
        val mic = FakeMic()
        compose.setContent { GermanC1Theme { ShadowPracticeRoom(library, audio, mic, {}) } }
        node("hoerbuch_shadowing_model").performClick()
        waitFor("hoerbuch_shadowing_model_error")
        node("hoerbuch_shadowing_record").assertDoesNotExist()
        node("hoerbuch_shadowing_skip").assertIsDisplayed()
        assertEquals(0, mic.starts)
        snap("06-native-loader-file-missing")
    }
}
