package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.local.SpeakingRecordingEntity
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * §4 Speaking review coverage (30 Nov 2026, Instinct): the "Deine Aufnahmen"
 * section added with 839550d5 lists consented recordings and wires play and
 * delete to their callbacks. UNRUN here (no JDK/SDK in this workspace) — the
 * next CI/build run is the arbiter.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class SpeakRecordingsReviewTest : RealContentBase() {

    private fun recording(id: String, withAudio: Boolean = true) = SpeakingRecordingEntity(
        recordingId = id,
        promptId = "prompt-$id",
        taskType = "DISKUSSION",
        audioUri = if (withAudio) "file:///tmp/$id.m4a" else null,
        transcript = "Transkript $id",
        assessmentObservationId = null,
        evaluatorVersion = "v1",
        createdAt = 1_700_000_000_000L
    )

    @Test fun aufnahmenListed_playAndDeleteCallbacks() = runTestBlock {
        val toggled = mutableListOf<String>()
        val deleted = mutableListOf<String>()
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = {},
                        onResetCoach = {},
                        speakingRecordings = listOf(recording("rec-1"), recording("rec-2")),
                        onToggleRecordingPlayback = { toggled += it.recordingId },
                        onDeleteRecording = { deleted += it }
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Deine Aufnahmen", substring = true).assertExists()
        compose.onNodeWithTag("speak_recording_play_rec-1").performScrollTo().performClick()
        compose.onNodeWithTag("speak_recording_delete_rec-2").performScrollTo().performClick()
        settle()
        assertEquals(listOf("rec-1"), toggled)
        assertEquals(listOf("rec-2"), deleted)
    }

    @Test fun playingRecording_showsStopLabel() = runTestBlock {
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = {},
                        onResetCoach = {},
                        speakingRecordings = listOf(recording("rec-1")),
                        playingRecordingId = "rec-1"
                    )
                }
            }
        }
        settle()
        compose.onNodeWithContentDescription("Wiedergabe stoppen").assertExists()
    }

    @Test fun recordingWithoutAudio_hasNoPlayButton() = runTestBlock {
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    SpeakHomeScreen(
                        controlState = state,
                        naturalnessState = NaturalnessCoachUiState.Idle,
                        onCoachNaturalness = { _, _ -> },
                        onSaveCorrection = {},
                        onResetCoach = {},
                        speakingRecordings = listOf(recording("rec-muted", withAudio = false))
                    )
                }
            }
        }
        settle()
        compose.onNodeWithText("Deine Aufnahmen", substring = true).assertExists()
        assertTrue(
            compose.onAllNodesWithTag("speak_recording_play_rec-muted")
                .fetchSemanticsNodes().isEmpty()
        )
    }
}
