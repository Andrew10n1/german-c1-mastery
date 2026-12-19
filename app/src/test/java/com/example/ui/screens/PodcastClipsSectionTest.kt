package com.example.ui.screens

import androidx.activity.ComponentActivity
import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.performScrollTo
import java.io.File
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PublishedTranscriptCue
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class PodcastClipsSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val episode = PodcastEpisodeItem(
        feedId = "t", sourceName = "Test", title = "Folge", audioUrl = "https://example.org/clips-test-none.mp3",
        pubDate = "", durationLabel = "10:00", summaryDe = ""
    )
    private val cues = (0 until 40).map {
        PublishedTranscriptCue("Das ist der Satz Nummer $it und wir haben heute darüber ausführlich gesprochen.", it * 5_300L, it * 5_300L + 5_000L)
    }

    private class ClipAudio : FastDictationAudio {
        var state = FastDictationSample(0, false)
        lateinit var started: (Boolean) -> Unit
        lateinit var failed: () -> Unit
        var start = 0L
        var end = 0L
        var stops = 0
        var seekCalls = 0
        override fun prepare(url: String, ready: () -> Unit, error: () -> Unit) { failed = error; ready() }
        override fun playCue(start: Long, end: Long, speed: Float, started: (Boolean) -> Unit) {
            seekCalls++; this.start = start; this.end = end; this.started = started
        }
        override fun sample() = state
        override fun stopCue() { stops++; state = state.copy(playing = false, naturalEndMs = null) }
        override fun release() = stopCue()
    }
    private val episodePlaying = mutableStateOf(false)
    private val fake = ClipAudio()
    private var clipStarts = 0
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.clipFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun show(c: List<PublishedTranscriptCue>?, dir: File? = null, generate: (suspend (String) -> String)? = null,
        hasKey: Boolean = true, fontScale: Float = 1f) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                GermanC1Theme {
                    PodcastClipsSection(episode, modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        cues = c, ranks = mapOf("und" to 1, "das" to 2, "ist" to 3), audioPort = fake,
                        episodePlaying = episodePlaying.value, onStartClip = { clipStarts++; episodePlaying.value = false },
                        questionGenerate = generate, questionHasKey = { hasKey }, questionCacheDir = dir)
                }
            }
        }
        compose.waitForIdle()
    }
    private fun request() { node("podcast_clip_1_play").performScrollTo().performClick() }
    private fun startRequest() {
        val previous = fake.seekCalls
        request()
        compose.waitUntil(5_000) { fake.seekCalls > previous }
    }
    private fun confirmStart() = compose.runOnIdle { fake.state = FastDictationSample(fake.start, true); fake.started(true) }
    private fun complete(naturalEnd: Boolean = false) {
        startRequest()
        confirmStart()
        compose.mainClock.autoAdvance = false
        try {
            ((fake.start + 790L) until fake.end step 790L).plus(fake.end).forEach { p ->
                compose.runOnIdle { fake.state = FastDictationSample(p, !naturalEnd || p < fake.end) }
                compose.mainClock.advanceTimeBy(80L)
            }
            if (naturalEnd) {
                node("podcast_clip_1_reveal").assertDoesNotExist()
                compose.runOnIdle { fake.state = FastDictationSample(fake.end, false, fake.end) }
                compose.mainClock.advanceTimeBy(100L)
            }
        } finally { compose.mainClock.autoAdvance = true }
        compose.waitForIdle()
    }

    @Test fun noTranscriptShowsTheHonestEmptyState() {
        // No override and nothing cached on this fresh Robolectric device.
        show(null)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clips_empty") > 0 }
        compose.onNodeWithTag("podcast_clips_empty").assertIsDisplayed()
        compose.onNodeWithTag("podcast_clip_1").assertDoesNotExist()
    }

    @Test fun tooShortTranscriptShowsNoClipsMessage() {
        show(cues.take(4))
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clips_none") > 0 }
        compose.onNodeWithTag("podcast_clips_none").assertIsDisplayed()
    }

    @Test fun listenFirstThenRevealTranscriptWithItsLabel() {
        show(cues, fontScale = 2f)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        node("podcast_clip_1_title").assertIsDisplayed()
        node("podcast_clip_1_reveal").assertDoesNotExist()
        node("podcast_clip_1_text").assertDoesNotExist()
        snap("01-clip-shelf-200")
        complete(naturalEnd = true)
        assertEquals(1, clipStarts)
        assertTrue(fake.end - fake.start in 45_000L..120_500L)
        node("podcast_clip_1_reveal").performScrollTo().performClick()
        node("podcast_clip_1_notice").performScrollTo().assertIsDisplayed()
        node("podcast_clip_1_text").assertExists()
        snap("03-clip-machine-transcript-200")
        node("podcast_clip_1_text").performScrollTo().assertIsDisplayed()
        snap("04-clip-transcript-type-200")
        node("podcast_clip_1_reveal").performScrollTo().performClick()
        node("podcast_clip_1_text").assertDoesNotExist()
    }

    @Test fun failedSeekJumpStopAndCompetingEpisodeCannotUnlockClip() {
        show(cues, fontScale = 2f)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        startRequest()
        val stale = fake.started
        node("podcast_clip_1_reveal").assertDoesNotExist()
        request() // Cancel the waiting seek.
        compose.runOnIdle { fake.state = FastDictationSample(fake.start, true); stale(true) }
        node("podcast_clip_1_reveal").assertDoesNotExist()
        startRequest()
        confirmStart()
        compose.runOnIdle { fake.state = FastDictationSample(fake.end, true) }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(170)
        compose.mainClock.autoAdvance = true
        node("podcast_clip_1_error").performScrollTo().assertIsDisplayed()
        node("podcast_clip_1_reveal").assertDoesNotExist()
        snap("02-clip-refused-jump-200")
        startRequest()
        confirmStart()
        val stops = fake.stops
        compose.runOnIdle { episodePlaying.value = true }
        compose.waitForIdle()
        assertTrue(fake.stops > stops)
        node("podcast_clip_1_reveal").assertDoesNotExist()
        startRequest()
        compose.runOnIdle { fake.failed() }
        node("podcast_clip_1_error").assertExists()
        node("podcast_clip_1_reveal").assertDoesNotExist()
    }

    @Test fun backgroundCancelsPreparationAndCannotRevealOnAStaleResult() {
        show(cues)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        startRequest()
        val stale = fake.started
        val before = fake.stops
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertTrue(fake.stops > before)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.runOnIdle { fake.state = FastDictationSample(fake.end, true); stale(true) }
        node("podcast_clip_1_reveal").assertDoesNotExist()
        complete()
        node("podcast_clip_1_reveal").assertExists()
    }

    @Test fun seekingKeepsTheStopActionInPlaceAndPauseOffersRetry() {
        show(cues, fontScale = 2f)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        val action = node("podcast_clip_1_play")
        action.performScrollTo()
        val before = action.fetchSemanticsNode().boundsInRoot.top
        startRequest()
        action.assertTextContains("Clip stoppen")
        assertEquals(before, action.fetchSemanticsNode().boundsInRoot.top, 1f)
        val stale = fake.started
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.runOnIdle { fake.state = FastDictationSample(fake.end, true); stale(true) }
        action.assertTextContains("Erneut hören")
        node("podcast_clip_1_error").assertExists()
        node("podcast_clip_1_reveal").assertDoesNotExist()
    }

    private fun showWithQuestions(dir: File, generate: suspend (String) -> String, hasKey: Boolean = true) =
        show(cues, dir, generate, hasKey)

    /** A model reply whose evidence is the first 45 characters of the clip text it was given. */
    private val fakeModel: suspend (String) -> String = { prompt ->
        val text = prompt.substringAfter("---TRANSKRIPT---").substringBefore("---ENDE---").trim()
        val q = org.json.JSONObject()
            .put("question", "Wovon handelt der Anfang des Clips?")
            .put("options", org.json.JSONArray(listOf("Der Satz mit der Nummer", "Das Wetter heute", "Der Zug nach Berlin")))
            .put("answerIndex", 0)
            .put("evidence", text.take(45))
        org.json.JSONObject().put("questions", org.json.JSONArray().put(q)).toString()
    }

    @Test fun questionsAreHiddenWhileTheFlagIsOff() {
        com.example.FeatureFlags.resetOverrides()
        showWithQuestions(java.io.File(compose.activity.cacheDir, "cq_off"), fakeModel)
        compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
        complete()
        compose.onNodeWithTag("clip_questions_1").assertDoesNotExist()
    }

    @Test fun productionDoesNotOfferQuestionsEvenIfTheLocalFlagIsOverridden() {
        val feature = com.example.Feature.CLIP_QUESTIONS
        val previous = com.example.FeatureFlags.isEnabled(feature)
        com.example.FeatureFlags.override(feature, true)
        try {
            show(cues)
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
            complete()
            compose.onNodeWithTag("clip_questions_1").assertDoesNotExist()
        } finally {
            com.example.FeatureFlags.override(feature, previous)
        }
    }

    @Test fun questionsAreLabelledAndShowTheirEvidenceAfterAnswering() {
        com.example.FeatureFlags.override(com.example.Feature.CLIP_QUESTIONS, true)
        try {
            showWithQuestions(java.io.File(compose.activity.cacheDir, "cq_on_" + System.nanoTime()), fakeModel)
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
            compose.onNodeWithTag("clip_questions_1").assertDoesNotExist() // not before the clip was heard
            complete()
            compose.onNodeWithTag("clip_questions_1_start").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("clip_question_1_0_label") > 0 }
            compose.onNodeWithTag("clip_question_1_0_label").assertTextContains("KI-Entwurf (modellgeschätzt)", substring = true)
            compose.onNodeWithTag("clip_question_1_0_evidence").assertDoesNotExist()
            // The shuffled position of the answer is unknown; click the option showing no mark until one reveals evidence.
            (0..2).first {
                compose.onNodeWithTag("clip_question_1_0_option_$it").performScrollTo().performClick()
                compose.onAllNodesWithTagCount("clip_question_1_0_evidence") > 0
            }
            compose.onNodeWithTag("clip_question_1_0_evidence").assertTextContains("Das ist der Satz Nummer", substring = true)
        } finally {
            com.example.FeatureFlags.resetOverrides()
        }
    }

    @Test fun missingKeyShowsOneMessageAndNoQuestions() {
        com.example.FeatureFlags.override(com.example.Feature.CLIP_QUESTIONS, true)
        try {
            showWithQuestions(java.io.File(compose.activity.cacheDir, "cq_nokey_" + System.nanoTime()), fakeModel, hasKey = false)
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("podcast_clip_1") > 0 }
            complete()
            compose.onNodeWithTag("clip_questions_1_start").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithTagCount("clip_questions_1_error") > 0 }
            compose.onNodeWithTag("clip_question_1_0").assertDoesNotExist()
        } finally {
            com.example.FeatureFlags.resetOverrides()
        }
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().size
}
