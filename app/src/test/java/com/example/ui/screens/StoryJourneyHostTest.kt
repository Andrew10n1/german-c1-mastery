package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.example.data.curriculum.C1CurriculumRepository
import com.example.ui.components.WordLookupUiState
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w320dp-h809dp-xxhdpi")
class StoryJourneyHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private class Voice : StoryVoicePlayback {
        override var playing by mutableStateOf(false)
        override var loading by mutableStateOf(false)
        override var error by mutableStateOf<String?>(null)
        override val positionMs = 500
        override val durationMs = 2_000
        val requests = mutableListOf<Pair<String, () -> Unit>>()
        override fun speak(text: String, voice: String?, onCompleted: () -> Unit) {
            requests += text to onCompleted
            loading = true
            playing = false
            error = null
        }
        override fun stop() { loading = false; playing = false }
        fun started() { loading = false; playing = true }
        fun complete() { playing = false; loading = false; requests.last().second() }
    }
    private val voice = Voice()
    private var closed = 0
    private val lookups = mutableListOf<Pair<String, String>>()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.storyFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun scenes(): List<StoryScene> {
        val repo = C1CurriculumRepository(compose.activity.applicationContext)
        val story = repo.getTrackRoleplayScenarios().first { it.id == "uni_pruefungsamt_frist" }
        return trackScenarioToStoryScenes(story)
    }
    @androidx.compose.runtime.Composable
    private fun Subject(actual: List<StoryScene>) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalSonareReveal provides false) {
            GermanC1Theme {
                EditorialCityCameraHost(EditorialCityRoom.STORY_STAGE) {
                    StoryPlaybackHost(actual, emptyList(), WordLookupUiState.Idle, { word, sentence -> lookups += word to sentence },
                        {}, {}, { closed++ }, voiceOverride = voice)
                }
            }
        }
    }

    @Test fun exactDecoderEndAdvancesButFailureStopAndBackgroundDoNot() {
        val actual = scenes()
        val opening = actual.first() as StoryScene.Narration
        compose.setContent { Subject(actual) }
        compose.waitForIdle()
        assertEquals(listOf(opening.lines[0].text), voice.requests.map { it.first })
        node("story_audio_toggle").assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle { voice.requests.first().second() }
        assertEquals(1, voice.requests.size)
        node("story_audio_toggle").performClick()
        compose.runOnIdle { voice.started(); voice.complete() }
        assertEquals(opening.lines[1].text, voice.requests.last().first)
        val failedEnd = voice.requests.last().second
        val dock = node("story_audio_toggle").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle {
            voice.started()
            voice.stop()
            voice.error = "Stimme nicht verfügbar. Versuch es erneut."
            failedEnd()
        }
        node("story_audio_error").assertIsDisplayed()
        assertEquals(dock, node("story_audio_toggle").fetchSemanticsNode().boundsInRoot)
        assertEquals(3, voice.requests.size)
        snap("01-story-retry-200")
        node("story_audio_toggle").performClick()
        val stale = voice.requests.last().second
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertFalse(voice.loading || voice.playing)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.runOnIdle { stale() }
        assertEquals(4, voice.requests.size)
        node("story_audio_toggle").performClick()
        assertEquals(opening.lines[1].text, voice.requests.last().first)
    }

    @Test fun numberedPagesKeepCloseAndTheExactBranchDraftAcrossRestore() {
        val actual = scenes()
        val part = actual[1] as StoryScene.BranchPrompt
        val opening = actual.first() as StoryScene.Narration
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Subject(actual) }
        val close = node("story_close_btn")
        val bounds = close.assertHeightIsAtLeast(48.dp).fetchSemanticsNode().boundsInRoot
        node("story_prev_page").assertIsNotEnabled()
        node("story_lines").performScrollToNode(hasTestTag("story_line_${opening.lines.lastIndex}"))
        node("story_line_${opening.lines.lastIndex}").assertIsDisplayed()
        snap("02-story-long-dialogue-200")
        val pageStale = voice.requests.last().second
        node("story_next_page").assertHeightIsAtLeast(48.dp).performClick()
        node("story_branch_${part.id}").assertIsDisplayed()
        compose.runOnIdle { pageStale() }
        assertFalse(voice.playing || voice.loading)
        assertEquals(bounds, close.fetchSemanticsNode().boundsInRoot)
        val choice = part.options.last()
        node("story_branch_option_${choice.id}").performScrollTo().performClick()
        compose.onNodeWithText(choice.reactionDe, substring = true).assertExists()
        node("story_branch_own_input").performScrollTo().performTextInput("Ich würde den Antrag gern gemeinsam prüfen.")
        node("story_branch_own_check").performScrollTo().performClick()
        node("story_branch_own_feedback").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        node("story_branch_own_input").assertTextContains("Ich würde den Antrag gern gemeinsam prüfen.")
        node("story_branch_own_feedback").performScrollTo().assertIsDisplayed()
        snap("03-story-branch-restored-200")
        node("story_branch_own_input").performScrollTo().performTextReplacement("Ein anderer Entwurf")
        node("story_branch_own_feedback").assertDoesNotExist()
        assertEquals(1, voice.requests.size)
        close.performClick()
        assertEquals(1, closed)
    }

    @Test fun returnedSceneKeepsItsLineAndTransportWithoutCountingAnEnd() {
        val opening = StoryScene.Narration("dialogue", null, listOf(StoryLine(null, "Zuerst höre ich zu."),
            StoryLine(null, "Dann fasse ich den Beitrag zusammen.")))
        val branch = StoryScene.BranchPrompt("reply", null, "Wie antwortest du?", "Coach", false, emptyList())
        val speak = StoryScene.SpeakPrompt("speak", null, "Ich fasse den Beitrag zusammen.", null, null)
        val actual = listOf(opening, branch, speak)
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Subject(actual) }
        val play = node("story_audio_toggle")
        val nextLine = node("story_next_line")
        val pinnedPlay = play.assertHeightIsAtLeast(48.dp).fetchSemanticsNode().boundsInRoot
        val pinnedLine = nextLine.assertHeightIsAtLeast(48.dp).fetchSemanticsNode().boundsInRoot
        val stage = node("story_stage").fetchSemanticsNode().boundsInRoot
        nextLine.assertIsEnabled()
        compose.runOnIdle { voice.started(); voice.complete() }
        val discardedEnd = voice.requests.last().second
        assertEquals(opening.lines.map { it.text }, voice.requests.map { it.first })
        nextLine.assertIsNotEnabled()
        node("story_next_page").performClick()
        node("story_branch_reply").assertIsDisplayed()
        play.assertIsNotEnabled()
        assertEquals(pinnedPlay, play.fetchSemanticsNode().boundsInRoot)
        assertEquals(pinnedLine, nextLine.fetchSemanticsNode().boundsInRoot)
        assertEquals(stage, node("story_stage").fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { discardedEnd() }
        node("story_next_page").performClick()
        node("story_speak_speak").assertIsDisplayed()
        play.assertIsEnabled()
        assertEquals(pinnedPlay, play.fetchSemanticsNode().boundsInRoot)
        assertEquals(speak.targetSentence, voice.requests.last().first)
        node("story_prev_page").performClick()
        node("story_prev_page").performClick()
        node("story_scene_dialogue").assertIsDisplayed()
        nextLine.assertIsNotEnabled()
        assertEquals(3, voice.requests.size)
        assertFalse(voice.playing || voice.loading)
        restoration.emulateSavedInstanceStateRestore()
        nextLine.assertIsNotEnabled()
        assertEquals(3, voice.requests.size)
        play.performClick()
        assertEquals(opening.lines.last().text, voice.requests.last().first)
        compose.runOnIdle {
            val end = voice.requests.last().second
            voice.started()
            voice.complete()
            end()
        }
        assertEquals(4, voice.requests.size)
        node("story_scene_dialogue").assertIsDisplayed()
        play.performClick()
        val closedEnd = voice.requests.last().second
        compose.runOnIdle {
            compose.activity.onBackPressedDispatcher.onBackPressed()
            closedEnd()
        }
        assertEquals(1, closed)
        assertEquals(5, voice.requests.size)
        assertFalse(voice.playing || voice.loading)
    }

    @Test fun tappingAWordCallsLookupOnceWithTheExactLineAndNoTrailingPunctuation() {
        val actual = scenes()
        val line = (actual.first() as StoryScene.Narration).lines.first().text
        compose.setContent { Subject(actual) }
        val textNode = compose.onNodeWithText(line, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        textNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val word = storyLexemes(line)[2]
        val point = layouts.single().getBoundingBox(word.range.first + 1).center
        textNode.performTouchInput { click(point) }
        assertEquals(listOf(word.value to line), lookups)
        assertEquals(listOf("Frau", "Berger", "E-Mail", "30"), storyLexemes("„Frau Berger, E-Mail: 30.“").map { it.value })
    }
}
