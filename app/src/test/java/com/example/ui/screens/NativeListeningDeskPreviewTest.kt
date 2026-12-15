package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.SonareRobolectricTestRunner
import com.example.ui.ds.SonareColor
import com.example.ui.ds.SonareSpace
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Presentation fixtures, not a decoder, microphone or production navigation test. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class NativeListeningDeskPreviewTest : BeatShotTestBase() {
    private fun desk(
        embedded: Boolean,
        consent: Boolean?,
        marks: List<MarkedWord>,
        failed: Boolean = false,
        listening: Boolean = false,
        playing: Boolean = false,
    ) {
        compose.setContent {
            var showTranscript by remember { mutableStateOf(false) }
            GermanC1Theme {
                Column(Modifier.fillMaxSize().background(SonareColor.Canvas).verticalScroll(rememberScrollState())
                    .padding(SonareSpace.screenMargin)) {
                    NativeListeningDeskControls(1f, !failed, consent, listening, marks.isNotEmpty(), 0f,
                        onReplay = {}, onRecord = {}, onNext = {}, onSpeed = {},
                        onTyping = if (embedded) null else ({}), onSource = {}, originalPlaying = playing,
                        audioFailed = failed)
                    NativeListeningDeskLine("Heute hören wir genau hin.", marks, "Ausschnitt-Vorschau", embedded,
                        error = null, audioFailed = failed, transcriptVisible = showTranscript,
                        onToggleTranscript = { showTranscript = !showTranscript })
                }
            }
        }
        settle()
    }

    @Test fun standaloneOriginalAndAlternatives() {
        desk(embedded = false, consent = null, marks = emptyList())
        compose.onNodeWithTag("schnell_hoeren_notice").assertTextContains("modellgeschätzt", substring = true)
        compose.onNodeWithTag("schnell_hoeren_original").assertIsEnabled()
        compose.onNodeWithTag("schnell_hoeren_record").assertIsNotEnabled()
        compose.onNodeWithTag("schnell_hoeren_typing_btn").assertExists()
        shot("native_listening_desk_original")
    }

    @Test fun playRemainsReachableWithoutMicConsentAndTranscriptStartsHidden() {
        desk(embedded = false, consent = false, marks = emptyList())
        compose.onNodeWithTag("schnell_hoeren_original").assertIsEnabled()
        compose.onNodeWithTag("schnell_hoeren_record").assertIsEnabled()
        compose.onNodeWithTag("schnell_hoeren_line").assertDoesNotExist()
        val toggle = compose.onNodeWithTag("schnell_hoeren_transcript_toggle")
        toggle.performClick()
        settle()
        toggle.assertTextContains("Text ausblenden")
        compose.onNodeWithTag("schnell_hoeren_line").assertTextContains("Heute hören wir genau hin.")
        shot("native_listening_desk_explicit_transcript")
        toggle.performClick()
        settle()
        toggle.assertTextContains("Text zeigen")
        compose.onNodeWithTag("schnell_hoeren_line").assertDoesNotExist()
        compose.onNodeWithTag("schnell_hoeren_original").assertIsEnabled()
    }

    @Test fun embeddedFeedbackAndContinuation() {
        desk(embedded = true, consent = true,
            marks = listOf(MarkedWord("Heute", WordMark.HEARD), MarkedWord("hören", WordMark.MISSED)))
        compose.onNodeWithTag("tempo_step_notice").assertTextContains("Ausschnitt-Vorschau", substring = true)
        compose.onNodeWithTag("schnell_hoeren_typing_btn").assertDoesNotExist()
        compose.onNodeWithTag("schnell_hoeren_result").assertTextContains("1 von 2 Wörtern erkannt")
        compose.onNodeWithTag("schnell_hoeren_next").assertIsEnabled()
        shot("native_listening_desk_feedback")
    }

    @Test fun recordingOffersStopWithNoInventedScore() {
        desk(embedded = false, consent = true, marks = emptyList(), listening = true)
        compose.onNodeWithTag("schnell_hoeren_record").assertIsEnabled().assertTextContains("Stopp")
        compose.onNodeWithTag("schnell_hoeren_result").assertDoesNotExist()
        shot("native_listening_desk_recording_fixture")
    }

    @Test fun activeOriginalOffersPauseWithNoInventedRecording() {
        desk(embedded = false, consent = true, marks = emptyList(), playing = true)
        compose.onNodeWithTag("schnell_hoeren_original").assertIsEnabled().assertTextContains("Original pausieren")
        compose.onNodeWithTag("hoerbuch_shadowing_meter").assertDoesNotExist()
        shot("native_listening_desk_playing_fixture")
    }

    @Test fun unavailableAudioDoesNotBlockSkip() {
        desk(embedded = true, consent = null, marks = emptyList(), failed = true)
        compose.onNodeWithTag("schnell_hoeren_error").assertExists()
        compose.onNodeWithTag("schnell_hoeren_original").assertIsNotEnabled()
        compose.onNodeWithTag("schnell_hoeren_next").assertIsEnabled()
        compose.onNodeWithTag("schnell_hoeren_result").assertDoesNotExist()
        shot("native_listening_desk_unavailable")
    }
}
