package com.example.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ui.theme.GermanC1Theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class DiktatScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun setDiktatContent(
        reference: String,
        onPlayAudio: () -> Unit = {},
        onMiss: (String, String) -> Unit = { _, _ -> },
    ) {
        compose.setContent {
            GermanC1Theme {
                DiktatScreen(
                    reference = reference,
                    onBack = {},
                    onPlayAudio = onPlayAudio,
                    onMiss = onMiss,
                )
            }
        }
    }

    private fun typeAnswer(answer: String) {
        // Scroll first: the input sits below the tall serif header on small
        // displays, and touch injection needs the node in the viewport.
        compose.onNodeWithTag("diktat-input").performScrollTo()
        // Type into the actual editable node wherever it sits in the tree.
        compose.onNode(hasSetTextAction()).performTextInput(answer)
        // If typing did not land, fail HERE with a clear signal instead of
        // later at the result assertions.
        compose.onNode(hasSetTextAction()).assertTextContains(answer)
    }

    @Test
    fun recordedPracticeCanOnlyBeCheckedAfterPlaybackCompletes() {
        val completed = mutableStateOf(false)
        compose.setContent {
            GermanC1Theme {
                DiktatScreen(reference = "Der Zug fährt ab.", onBack = {}, recordedPracticeOnly = true,
                    canCheck = completed.value,
                    playbackNote = if (completed.value) null else "Höre den Satz bis zum Ende.")
            }
        }
        typeAnswer("Der Zug fährt nicht ab")
        compose.onNodeWithTag("diktat-check").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("diktat-playback-note").assertExists()
        compose.onNodeWithTag("diktat-solution").assertDoesNotExist()
        compose.runOnIdle { completed.value = true }
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithText("80 % richtig").assertExists()
        compose.onNodeWithTag("diktat-solution").assertExists()
    }

    @Test
    fun perfectAnswerShowsPerfectAndNoSolution() {
        setDiktatContent("Der Zug fährt ab.")
        // Case is scored, so the answer keeps the reference capitalization;
        // punctuation stays optional.
        typeAnswer("Der Zug fährt ab")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithText("Perfekt.").performScrollTo().assertExists()
        compose.onNodeWithTag("diktat-solution").assertDoesNotExist()
    }

    @Test
    fun lowercaseNounLosesPointsUnderCaseScoring() {
        setDiktatContent("Die Miete steigt.")
        typeAnswer("die Miete steigt")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithText("66 % richtig").performScrollTo().assertExists()
        compose.onNodeWithTag("diktat-solution").assertExists()
    }

    @Test
    fun playButtonInvokesAudioCallback() {
        var played = 0
        setDiktatContent("Der Zug fährt ab.", onPlayAudio = { played++ })
        compose.onNodeWithTag("diktat-play").performScrollTo().performClick()
        compose.runOnIdle { assert(played == 1) }
    }

    @Test
    fun missesAreReportedForTheJournal() {
        val misses = mutableListOf<Pair<String, String>>()
        setDiktatContent("Die Miete steigt.", onMiss = { w, c -> misses.add(w to c) })
        typeAnswer("Die Miete sinkt")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.runOnIdle {
            assert(misses.size == 1)
            assert(misses.single() == ("sinkt" to "steigt"))
        }
    }

    @Test
    fun wrongAnswerShowsPercentageAndSolution() {
        setDiktatContent("Die Miete steigt.")
        typeAnswer("Die Miete sinkt")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithText("66 % richtig").performScrollTo().assertExists()
        compose.onNodeWithText("Lösung: Die Miete steigt.").assertExists()
    }

    @Test
    fun retryClearsTheResult() {
        setDiktatContent("Der Zug fährt ab.")
        typeAnswer("falsch")
        compose.onNodeWithTag("diktat-check").performScrollTo().performClick()
        compose.onNodeWithTag("diktat-retry").performScrollTo().performClick()
        compose.onNodeWithTag("diktat-solution").assertDoesNotExist()
    }
}
