package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import com.example.SonareRobolectricTestRunner
import com.example.data.curriculum.HoerbuchLoader
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The production practice UI over real bundled cue identities; audio transport is observed, not decoded. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class HoerbuchDictationCueIsolationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private class Transport {
        val events = mutableListOf<String>()
        var current: HoerbuchDiktatItem? = null
        var playCount = 0

        fun play(item: HoerbuchDiktatItem) {
            events += "play"
            current = item
            playCount++
        }

        fun stop() {
            events += "stop"
            current = null
        }

        fun back() {
            events += "back"
        }
    }

    private fun render(transport: Transport): List<HoerbuchDiktatItem> {
        val library = HoerbuchLoader.load(compose.activity.applicationContext)
        val items = hoerbuchDiktatItems(library)
        require(items.size > 1)
        compose.setContent {
            GermanC1Theme {
                HoerbuchDictationPractice(
                    library = library,
                    onBack = transport::back,
                    onMiss = { _, _ -> },
                    playCue = transport::play,
                    stopCue = transport::stop
                )
            }
        }
        return items
    }

    private fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()

    @Test fun nextClearsPreviousAudioAndEditorBeforeRoutingTheSecondCue() {
        val transport = Transport()
        val items = render(transport)
        val first = items[0]
        val second = items[1]
        assertNotEquals(first, second)

        click("diktat-play")
        assertEquals(first, transport.current)
        val answer = compose.onNodeWithTag("diktat-input")
        answer.performScrollTo().performTextInput(first.sentence.text)
        answer.assertTextContains(first.sentence.text)
        click("diktat-check")
        compose.onNodeWithText("Perfekt.").assertExists()
        click("diktat-next")
        assertEquals(listOf("play", "stop"), transport.events)
        assertNull(transport.current)
        compose.onNodeWithText("Perfekt.").assertDoesNotExist()
        compose.onNodeWithText("Hier tippen …").assertExists()

        click("diktat-play")
        assertEquals(second, transport.current)
        assertEquals(listOf("play", "stop", "play"), transport.events)
    }

    @Test fun backgroundClearsTheCueWithoutAutoReplayAndBackStopsBeforeLeaving() {
        val transport = Transport()
        val first = render(transport).first()
        click("diktat-play")
        assertEquals(first, transport.current)

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertNull(transport.current)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertNull(transport.current)
        assertEquals(1, transport.playCount)

        click("diktat-play")
        assertEquals(first, transport.current)
        click("laneh-back")
        assertEquals(listOf("play", "stop", "play", "stop", "back"), transport.events)
        assertNull(transport.current)
    }
}
