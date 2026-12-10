package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Semantics and callbacks of the audio transport (7 Dec 2026, UX audit A7). No audio: the bar is stateless. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AudioTransportBarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private class Calls {
        var plays = 0
        val skips = mutableListOf<Long>()
        val seeks = mutableListOf<Long>()
        var prev = 0
        var next = 0
        var loops = 0
    }

    private fun show(
        calls: Calls = Calls(),
        playing: Boolean = false,
        positionMs: Long = 12_000,
        durationMs: Long = 65_000,
        speedIndex: Int = 1,
        looping: Boolean = false,
        enabled: Boolean = true,
        onSpeed: (Int) -> Unit = {},
        sentencesAvailable: Boolean = true,
        loopRepeats: Int = 0,
        loopPass: Int = 0,
        onRepeats: ((Int) -> Unit)? = null
    ) {
        compose.setContent {
            GermanC1Theme {
                AudioTransportBar(
                    playing = playing, positionMs = positionMs, durationMs = durationMs, speedIndex = speedIndex,
                    looping = looping, enabled = enabled,
                    onTogglePlay = { calls.plays++ }, onSeek = { calls.seeks.add(it) }, onSkip = { calls.skips.add(it) },
                    onPreviousSentence = { calls.prev++ }, onNextSentence = { calls.next++ }, onToggleLoop = { calls.loops++ },
                    onSpeedIndex = onSpeed,
                    sentencesAvailable = sentencesAvailable, loopRepeats = loopRepeats, loopPass = loopPass, onLoopRepeats = onRepeats
                )
            }
        }
    }

    @Test fun seekSliderAnnouncesPositionAndDuration() {
        show()
        compose.onNodeWithTag("hoerbuch_seek").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "12 Sekunden von 1 Minute 5 Sekunden")
        )
        compose.onNodeWithTag("hoerbuch_seek").assertContentDescriptionEquals("Position in der Aufnahme")
    }

    @Test fun playButtonIsNamedByItsAction() {
        show(playing = false)
        compose.onNodeWithTag("hoerbuch_play").assertContentDescriptionEquals("Abspielen")
    }

    @Test fun pauseNameAndClickWhilePlaying() {
        val calls = Calls()
        show(calls, playing = true)
        compose.onNodeWithTag("hoerbuch_play").assertContentDescriptionEquals("Pause")
        compose.onNodeWithTag("hoerbuch_play").performClick()
        assertEquals(1, calls.plays)
    }

    @Test fun skipButtonsMoveFiveSecondsEitherWay() {
        val calls = Calls()
        show(calls)
        compose.onNodeWithTag("hoerbuch_back5").performClick()
        compose.onNodeWithTag("hoerbuch_fwd5").performClick()
        assertEquals(listOf(-5_000L, 5_000L), calls.skips)
        compose.onNodeWithTag("hoerbuch_back5").assertContentDescriptionEquals("5 Sekunden zurück")
        compose.onNodeWithTag("hoerbuch_fwd5").assertContentDescriptionEquals("5 Sekunden vor")
    }

    @Test fun sentenceButtonsCallBack() {
        val calls = Calls()
        show(calls)
        compose.onNodeWithTag("hoerbuch_prev_sentence").performClick()
        compose.onNodeWithTag("hoerbuch_next_sentence").performClick()
        assertEquals(1, calls.prev)
        assertEquals(1, calls.next)
        compose.onNodeWithTag("hoerbuch_prev_sentence").assertContentDescriptionEquals("Vorheriger Satz")
        compose.onNodeWithTag("hoerbuch_next_sentence").assertContentDescriptionEquals("Nächster Satz")
    }

    @Test fun speedChipsAreARadioGroupWithTheSelectedStepMarked() {
        val index = mutableIntStateOf(1)
        show(speedIndex = index.intValue, onSpeed = { index.intValue = it })
        compose.onNodeWithTag("hoerbuch_speed_1").assertIsSelected()
        compose.onNodeWithTag("hoerbuch_speed_0_75").performClick()
        assertEquals(0, index.intValue)
        compose.onNodeWithTag("hoerbuch_speed_1_25").performClick()
        assertEquals(2, index.intValue)
        compose.onNodeWithTag("hoerbuch_speed_0_75").assertContentDescriptionEquals("Tempo 0,75-fach")
        compose.onNodeWithTag("hoerbuch_speed_1").assertContentDescriptionEquals("Normales Tempo")
    }

    @Test fun loopToggleReportsItsState() {
        val calls = Calls()
        show(calls, looping = false)
        compose.onNodeWithTag("hoerbuch_loop").assertIsOff()
        compose.onNodeWithTag("hoerbuch_loop").performClick()
        assertEquals(1, calls.loops)
    }

    @Test fun loopToggleShowsOnWhenLooping() {
        show(looping = true)
        compose.onNodeWithTag("hoerbuch_loop").assertIsOn()
    }

    @Test fun everyControlIsAtLeastFortyEightDp() {
        show()
        listOf(
            "hoerbuch_prev_sentence", "hoerbuch_back5", "hoerbuch_play", "hoerbuch_fwd5", "hoerbuch_next_sentence",
            "hoerbuch_loop", "hoerbuch_speed_0_75", "hoerbuch_speed_1", "hoerbuch_speed_1_25", "hoerbuch_speed_1_5"
        ).forEach { tag ->
            compose.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        }
    }

    @Test fun disabledTransportKeepsTheControlsButTheyDoNothing() {
        val calls = Calls()
        show(calls, enabled = false)
        compose.onNodeWithTag("hoerbuch_back5").assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_next_sentence").assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_loop").assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_seek").assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_speed_1").assertIsEnabled()
    }

    @Test fun clockShowsThePositionFirst() {
        show(positionMs = 12_000)
        compose.onNodeWithTag("hoerbuch_clock").assertTextEquals("0:12")
    }

    @Test fun otherPrefixKeepsTheSameControlsForNachsprechen() {
        compose.setContent {
            GermanC1Theme {
                SpeedChips(speedIndex = 1, onSpeedIndex = {}, tagPrefix = "hoerbuch_shadowing")
            }
        }
        compose.onNodeWithTag("hoerbuch_shadowing_speed_1").assertIsSelected()
    }

    @Test fun repeatChipsAppearOnlyWhileLoopingAndReportTheChoice() {
        val picked = mutableListOf<Int>()
        show(looping = false, onRepeats = { picked.add(it) })
        compose.onNodeWithTag("hoerbuch_loop_count", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun repeatChipsWhileLoopingSelectAndAnnouncePass() {
        val picked = mutableListOf<Int>()
        show(looping = true, loopRepeats = 3, loopPass = 2, onRepeats = { picked.add(it) })
        compose.onNodeWithTag("hoerbuch_loop_count_3", useUnmergedTree = true).assertIsSelected()
        compose.onNodeWithTag("hoerbuch_loop_count_inf", useUnmergedTree = true)
            .assertContentDescriptionEquals("Wiederholungen: unbegrenzt")
        compose.onNodeWithTag("hoerbuch_loop_count_5", useUnmergedTree = true).performClick()
        assertEquals(listOf(5), picked)
        compose.onNodeWithTag("hoerbuch_loop_pass", useUnmergedTree = true).assertTextEquals("Durchgang 2 von 3")
        compose.onNodeWithTag("hoerbuch_loop_count_2", useUnmergedTree = true).assertWidthIsAtLeast(40.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test fun withoutSentenceTimingsLoopAndSentenceJumpsAreDisabledWithAReason() {
        show(sentencesAvailable = false, looping = true, onRepeats = {})
        compose.onNodeWithTag("hoerbuch_loop", useUnmergedTree = true).assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_prev_sentence", useUnmergedTree = true).assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_next_sentence", useUnmergedTree = true).assertIsNotEnabled()
        compose.onNodeWithTag("hoerbuch_loop_unavailable", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("hoerbuch_loop_count", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_play", useUnmergedTree = true).assertExists() // playback itself stays usable
    }

    @Test fun withTimingsNoUnavailableNote() {
        show()
        compose.onNodeWithTag("hoerbuch_loop_unavailable", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("hoerbuch_loop", useUnmergedTree = true).assertIsEnabled()
    }
}
