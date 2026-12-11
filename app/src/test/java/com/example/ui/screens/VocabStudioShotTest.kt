package com.example.ui.screens

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithTag
import com.example.domain.vocabulary.Flashcard
import com.example.domain.vocabulary.FlashcardStore
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for the second vocabulary session layout (11 Dec 2026): front and revealed states. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class VocabStudioShotTest : BeatShotTestBase() {
    @Test
    fun studioSessionRendersFrontAndRevealed() {
        val store = FlashcardStore(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        val today = System.currentTimeMillis() / 86_400_000L
        val deck = listOf(
            Flashcard("s1", "zur Debatte stehen", "to be under discussion", "Das Thema steht zur Debatte.", "Das Thema steht zur ____.", "Debatte", slice = null),
            Flashcard("s2", "Rückgrat", "backbone", "Der Mittelstand ist das Rückgrat der Wirtschaft.", "Der Mittelstand ist das ____ der Wirtschaft.", "Rückgrat"),
            Flashcard("s3", "Vorhaben", "plan, project", "Das Vorhaben wurde verschoben.", null, null)
        )
        compose.setContent {
            GermanC1Theme {
                VocabStudioSession(deck, ranker = null, byId = emptyMap(), store = store, today = today, onRateCard = { _, _ -> }, onClose = {})
            }
        }
        var tries = 0
        while (compose.onAllNodesWithTag("vocab_studio").fetchSemanticsNodes().isEmpty() && tries < 100) {
            Thread.sleep(100); settle(); tries++
        }
        assertTrue("studio loaded", compose.onAllNodesWithTag("vocab_studio").fetchSemanticsNodes().isNotEmpty())
        shot("vocab_studio_front")
        compose.onNodeWithTag("vocab_studio_reveal").performClick()
        settle()
        shot("vocab_studio_revealed")
    }
}
