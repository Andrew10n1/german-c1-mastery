package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.HangWatchdogRule
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Behavioural tests for recall-then-reveal vocabulary (6 Dec 2026, worker 2; owner
 * directive: interaction-first). Real taps, real callback wiring, real state after the
 * answer: the gloss stays hidden until reveal, a self-rating reports (word, rating) and
 * advances, and plain browsing reports nothing — Viewed only, never Practised.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class VocabWordCardsTest {
    @get:Rule(order = 0) val watchdog = HangWatchdogRule(60)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    private val words = listOf(
        VocabWord("eine Untersuchung durchführen", "to conduct an investigation", "Test"),
        VocabWord("Kosten deutlich senken", "to cut costs markedly", "Test")
    )

    private fun render(ratings: MutableList<Pair<String, Int>>) {
        compose.setContent {
            GermanC1Theme {
                VocabWordCards(
                    words = words,
                    onSpeak = {},
                    onRate = { w, r -> ratings += w.phrase to r }
                )
            }
        }
    }

    @Test
    fun glossHiddenUntilReveal_thenKnownRatingReportsAndAdvances() {
        val ratings = mutableListOf<Pair<String, Int>>()
        render(ratings)
        // Recall phase: the prompt shows, the answer and the rating row do not.
        compose.onNodeWithText("eine Untersuchung durchführen").assertIsDisplayed()
        compose.onNodeWithTag("vocab_gloss", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("vocab_rate_known").assertDoesNotExist()
        // Reveal: the gloss appears with the self-rating row.
        compose.onNodeWithTag("vocab_reveal").performClick()
        compose.onNodeWithTag("vocab_gloss", useUnmergedTree = true).assertIsDisplayed()
        // Rating "Gewusst": the host callback gets (word, 3) and the deck advances.
        compose.onNodeWithTag("vocab_rate_known").performClick()
        compose.runOnIdle { assertEquals(listOf("eine Untersuchung durchführen" to 3), ratings) }
        compose.onNodeWithText("Kosten deutlich senken").assertIsDisplayed()
    }

    @Test
    fun nochmalRatingReportsOne() {
        val ratings = mutableListOf<Pair<String, Int>>()
        render(ratings)
        compose.onNodeWithTag("vocab_reveal").performClick()
        compose.onNodeWithTag("vocab_rate_again").performClick()
        compose.runOnIdle { assertEquals(listOf("eine Untersuchung durchführen" to 1), ratings) }
        compose.onNodeWithText("Kosten deutlich senken").assertIsDisplayed()
    }

    @Test
    fun browsingIsViewedOnly_andRevealResetsPerWord() {
        val ratings = mutableListOf<Pair<String, Int>>()
        render(ratings)
        // Weiter without a rating: no Practised signal, just navigation.
        compose.onNodeWithTag("vocab_next").performClick()
        compose.runOnIdle { assertTrue(ratings.isEmpty()) }
        compose.onNodeWithText("Kosten deutlich senken").assertIsDisplayed()
        // The new word starts in recall again: its gloss is hidden.
        compose.onNodeWithTag("vocab_gloss").assertDoesNotExist()
        compose.onNodeWithTag("vocab_reveal").assertIsDisplayed()
        // Zurück navigates back, still nothing rated.
        compose.onNodeWithTag("vocab_prev").performClick()
        compose.onNodeWithText("eine Untersuchung durchführen").assertIsDisplayed()
        compose.runOnIdle { assertTrue(ratings.isEmpty()) }
    }
    @Test fun noGlossCannotBecomeALearningReportAndFinalRatingIsOneLocalChoice() {
        val ratings = mutableListOf<Pair<String, Int>>()
        val missing = VocabWord("Ohne Erklärung", null, "Test")
        compose.setContent {
            GermanC1Theme { VocabWordCards(listOf(missing, words.last()), {}, onRate = { w, r -> ratings += w.phrase to r }) }
        }
        compose.onNodeWithTag("vocab_word_no_gloss").assertIsDisplayed()
        compose.onNodeWithTag("vocab_rate_known").assertDoesNotExist()
        compose.onNodeWithTag("vocab_prev").assertIsNotEnabled()
        compose.onNodeWithTag("vocab_next").performClick()
        compose.onNodeWithTag("vocab_reveal").performClick()
        compose.onNodeWithTag("vocab_rate_known").performClick()
        compose.onNodeWithTag("vocab_word_self_rating").assertTextEquals("Selbsteinschätzung: Gewusst")
        compose.onNodeWithTag("vocab_rate_known").assertDoesNotExist()
        compose.onNodeWithTag("vocab_next").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(listOf(words.last().phrase to 3), ratings) }
    }

}
