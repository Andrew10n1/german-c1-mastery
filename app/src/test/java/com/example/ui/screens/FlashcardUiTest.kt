package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Self-rating buttons, quit confirmation and session summary of the Vokabelkarten (7 Dec 2026). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w360dp-h780dp-xxhdpi")
class FlashcardUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun gradeButtonsAreNamedWithTheirNextInterval() {
        val clicked = mutableListOf<SelfGrade>()
        compose.setContent {
            GermanC1Theme {
                Row {
                    SelfGrade.entries.forEach { g ->
                        GradeButton(g, "morgen", { clicked.add(g) }, Modifier)
                    }
                }
            }
        }
        compose.onNodeWithTag("flashcards_again").assertContentDescriptionEquals("Nochmal. Nächste Wiederholung: morgen")
        compose.onNodeWithTag("flashcards_hard").assertContentDescriptionEquals("Schwer. Nächste Wiederholung: morgen")
        compose.onNodeWithTag("flashcards_knew").assertContentDescriptionEquals("Gut. Nächste Wiederholung: morgen")
        compose.onNodeWithTag("flashcards_easy").assertContentDescriptionEquals("Leicht. Nächste Wiederholung: morgen")
        compose.onNodeWithTag("flashcards_hard").performClick()
        compose.onNodeWithTag("flashcards_knew").performClick()
        compose.onNodeWithTag("flashcards_easy").performClick()
        assertEquals(listOf(SelfGrade.HARD, SelfGrade.GOOD, SelfGrade.EASY), clicked)
    }

    @Test fun gradeButtonsAreTallEnoughToHit() {
        compose.setContent { GermanC1Theme { GradeButton(SelfGrade.GOOD, "in 4 Tagen", {}, Modifier) } }
        compose.onNodeWithTag("flashcards_knew").assertHeightIsAtLeast(48.dp)
    }

    @Test fun quitDialogOffersContinueAndQuit() {
        var continued = 0
        var quit = 0
        compose.setContent { GermanC1Theme { QuitDialog(onContinue = { continued++ }, onQuit = { quit++ }) } }
        compose.onNodeWithText("Sitzung beenden?").assertExists()
        compose.onNodeWithTag("flashcards_quit_continue").performClick()
        compose.onNodeWithTag("flashcards_quit_confirm").performClick()
        assertEquals(1, continued)
        assertEquals(1, quit)
    }

    @Test fun summaryShowsCardsRetentionAndTime() {
        var finished = 0
        compose.setContent {
            GermanC1Theme {
                SessionSummary(
                    queueWasEmpty = false, newWords = 3, cards = 12, retention = 75, elapsedMs = 252_000,
                    before = "40%", after = "43%", onFinished = { finished++ }
                )
            }
        }
        compose.onNodeWithText("3 neue Karten bearbeitet").assertExists()
        compose.onNodeWithTag("flashcards_stats").assertContentDescriptionEquals("12 Karten, 75 Prozent im ersten Versuch ohne Nochmal, 4 Min. 12 Sek.")
        compose.onNodeWithTag("flashcards_retention_ring").assertContentDescriptionEquals("Erster Versuch 75 Prozent")
        compose.onNodeWithTag("flashcards_bump").assertExists()
        compose.onNodeWithTag("flashcards_finish").performClick()
        assertEquals(1, finished)
    }

    @Test fun nothingDueSummaryHasNoStatsAndKeepsWeiter() {
        compose.setContent {
            GermanC1Theme {
                SessionSummary(queueWasEmpty = true, newWords = 0, cards = 0, retention = 0, elapsedMs = 0, before = "40%", after = "40%", onFinished = {})
            }
        }
        compose.onNodeWithText("Keine Karten für diese Runde").assertExists()
        compose.onNodeWithTag("flashcards_stats").assertDoesNotExist()
        compose.onNodeWithText("Weiter").assertExists()
    }
}
