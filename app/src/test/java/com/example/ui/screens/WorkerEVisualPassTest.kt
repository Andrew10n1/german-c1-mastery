package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import com.example.ui.components.WordLookupUiState

/**
 * Robolectric interaction tests for the 29 Nov 2026 visual pass (worker E):
 * the AI-training DsScreen scaffold + back action, and the story-player
 * audio-error pill (bare warningRed over the scene photo was 2.98:1
 * worst-case; the opaque cardSurface pill is 5.69:1).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WorkerEVisualPassTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aiTraining_backAction_firesOnExit_andKickerKept() {
        var exits = 0
        compose.setContent {
            GermanC1Theme {
                AiTrainingScreen(
                    drillGenState = DrillGenUiState.Idle,
                    tutorState = TutorStreamUiState.Idle,
                    arenaState = ArenaUiState(),
                    onGenerateDrills = {},
                    onAskCoach = {},
                    onSelectArenaOption = {},
                    onSubmitArenaAnswer = {},
                    onAdvanceArena = {},
                    onExit = { exits++ }
                )
            }
        }
        // The DsScreenHeader kicker keeps the "KI-TRAINING" label.
        compose.onNodeWithText("KI-TRAINING").assertIsDisplayed()
        compose.onNodeWithContentDescription("Zurück").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, exits) }
    }

    @Test
    fun storyPlayer_audioError_rendersOnPill() {
        val scenes = listOf(
            StoryScene.Narration(
                id = "test-scene",
                imageUrl = null,
                lines = listOf(
                    StoryLine(speakerName = "Anna", text = "Guten Tag, wie geht es dir?")
                )
            )
        )
        compose.setContent {
            GermanC1Theme {
                StoryPlayerScreen(
                    scenes = scenes,
                    isAudioPlaying = false,
                    wordLookupState = WordLookupUiState.Idle,
                    audioError = "Testfehler: keine Stimme verfügbar.",
                    onSceneActive = {},
                    onToggleAudio = {},
                    onWordTapped = { _, _ -> },
                    onSaveTappedWord = {},
                    onDismissWordSheet = {},
                    onClose = {}
                )
            }
        }
        compose.onNodeWithText("Testfehler: keine Stimme verfügbar.").assertIsDisplayed()
        compose.onNodeWithTag("story_close_btn").assertIsDisplayed()
    }
}
