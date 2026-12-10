package com.example.ui.screens

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render and flow proof for the Vokabelkarten screen (Lane M, 3 Dec 2026, Instinct). */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class FlashcardShotTest : BeatShotTestBase() {
    @Test
    fun cardFlowRendersAndAdvances() {
        // Seed a learner who already trains some real cards, so the overview shows highlighting.
        val store = com.example.domain.vocabulary.FlashcardStore(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        val today = System.currentTimeMillis() / 86_400_000L
        (1..30).forEach { store.save("voc_$it", com.example.domain.vocabulary.CardState(2, today + 3)) }
        (1..40).forEach { store.save("col_bild_%03d".format(it), com.example.domain.vocabulary.CardState(3, today + 5)) }
        compose.setContent { GermanC1Theme { FlashcardScreen(onBack = {}) } }
        var tries = 0
        while (compose.onAllNodesWithTag("flashcards_overview").fetchSemanticsNodes().isEmpty() && tries < 100) {
            Thread.sleep(100); settle(); tries++
        }
        assertTrue("overview loaded", compose.onAllNodesWithTag("flashcards_overview").fetchSemanticsNodes().isNotEmpty())
        shot("lane_m_overview")
        // The start bar is sticky at the bottom of the overview (7 Dec 2026), not inside the scroll area.
        compose.onNodeWithTag("flashcards_start").performClick()
        settle()
        // Icon-only controls carry spoken names (UX audit P0-1, 7 Dec 2026).
        compose.onNodeWithTag("flashcards_hint", useUnmergedTree = true).assertContentDescriptionEquals("Hinweis zeigen")
        compose.onNodeWithTag("flashcards_reveal", useUnmergedTree = true).assertContentDescriptionEquals("Lösung zeigen")
        compose.onNodeWithTag("flashcards_back", useUnmergedTree = true).assertContentDescriptionEquals("Sitzung beenden")
        shot("lane_m_flashcard_front")
        compose.onNodeWithTag("flashcards_reveal").performClick()
        settle()
        shot("lane_m_flashcard_revealed")
        compose.onNodeWithTag("flashcards_knew").performClick()
        settle()
        shot("lane_m_flashcard_result")
        compose.mainClock.advanceTimeBy(1500)
        settle()
        assertTrue(compose.onAllNodesWithTag("flashcards_card").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithTag("flashcards_input").performTextInput("xyz")
        compose.onNodeWithTag("flashcards_check").performClick()
        settle()
        shot("lane_m_flashcard_missed")
    }
}
