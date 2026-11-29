package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.model.GrammarRole
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Tests for the interactive [SentenceBuilder] (`SentenceBuilder.kt`).
 *
 * Pattern follows `ReusableLessonRolesTest`: Robolectric,
 * `createAndroidComposeRule`, content inside `GermanC1Theme`. No clock
 * freezing is needed — the builder has no animation at all.
 *
 * The puzzle below is test-only sample data: the pool is deliberately
 * shuffled, and `correctOrder` is a permutation of pool indices, so the
 * test proves the builder works from data, not from hard-coded content.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SentenceBuilderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // Pool as shown: [spazieren, wir, gehen, Heute]
    // Correct sentence: "Heute gehen wir spazieren." -> pool indices [3, 2, 1, 0]
    private val puzzle = SentenceBuilderPuzzle(
        id = "test-word-order-v2",
        instruction = "Baue den Satz in der richtigen Reihenfolge.",
        words = listOf(
            BuilderWord("spazieren", GrammarRole.ANGABE),
            BuilderWord("wir", GrammarRole.SUBJEKT),
            BuilderWord("gehen", GrammarRole.PRAEDIKAT),
            BuilderWord("Heute", GrammarRole.ANGABE)
        ),
        correctOrder = listOf(3, 2, 1, 0),
        topic = GrammarTopic.WORD_ORDER,
        hint = "Das finite Verb steht an zweiter Stelle."
    )

    private fun setBuilderContent(
        onSolved: () -> Unit = {},
        onFirstWrong: ((List<String>) -> Unit)? = null
    ) {
        compose.setContent {
            GermanC1Theme {
                SentenceBuilder(
                    puzzle = puzzle,
                    onSolved = onSolved,
                    onFirstWrong = onFirstWrong
                )
            }
        }
        compose.waitForIdle()
    }

    /** Tap pool chips by pool index, in the given order. */
    private fun tapPool(vararg poolIndices: Int) {
        poolIndices.forEach { index ->
            compose.onNodeWithTag("grammar_builder_pool_chip_$index").performClick()
            compose.waitForIdle()
        }
    }

    @Test
    fun chipsExposeButtonRoleAndSpokenLabel() {
        setBuilderContent()

        // The pool chip's parameters shadow SemanticsPropertyReceiver's setters;
        // without an explicit receiver these assertions fail (or fail to compile).
        compose.onNodeWithTag("grammar_builder_pool_chip_0")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        compose.onNodeWithContentDescription("Wort spazieren", substring = true)
            .assertIsDisplayed()

        tapPool(3)

        compose.onNodeWithTag("grammar_builder_slot_0")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        compose.onNodeWithContentDescription("Position 1 von 4", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun builder_acceptsCorrectOrderAndShowsCompletionState() {
        var solvedCount = 0
        setBuilderContent(onSolved = { solvedCount++ })

        compose.onNodeWithTag("grammar_builder").assertIsDisplayed()
        compose.onNodeWithText("Baue den Satz in der richtigen Reihenfolge.").assertIsDisplayed()
        compose.onNodeWithText("Thema: Wortstellung").assertIsDisplayed()

        // Correct order: Heute(3) gehen(2) wir(1) spazieren(0)
        tapPool(3, 2, 1, 0)
        compose.onNodeWithTag("grammar_builder_slot_0").assertIsDisplayed()
        compose.onNodeWithTag("grammar_builder_slot_3").assertIsDisplayed()

        compose.onNodeWithTag("grammar_builder_check").performClick()
        compose.waitForIdle()

        assertEquals(1, solvedCount)
        compose.onNodeWithTag("grammar_builder_complete").assertIsDisplayed()
        compose.onNodeWithText("Geschafft — der Satz stimmt!").assertIsDisplayed()
        compose.onNodeWithText("Heute gehen wir spazieren.").assertIsDisplayed()
        compose.onNodeWithTag("grammar_builder_feedback").assertDoesNotExist()
    }

    @Test
    fun builder_rejectsWrongOrderWithFeedbackAndNoCompletion() {
        var firstWrong: List<String>? = null
        var solvedCount = 0
        setBuilderContent(
            onSolved = { solvedCount++ },
            onFirstWrong = { firstWrong = it }
        )

        // Wrong order: pool order as shown (spazieren, wir, gehen, Heute).
        tapPool(0, 1, 2, 3)
        compose.onNodeWithTag("grammar_builder_check").performClick()
        compose.waitForIdle()

        assertEquals(0, solvedCount)
        assertEquals(listOf("spazieren", "wir", "gehen", "Heute"), firstWrong)
        compose.onNodeWithTag("grammar_builder_complete").assertDoesNotExist()
        compose.onNodeWithTag("grammar_builder_feedback").assertIsDisplayed()
        compose.onNodeWithText("Nicht ganz — 4 von 4 Positionen stimmen nicht. Tippe ein falsches Wort an, um es zurückzulegen, und versuche es erneut.").assertIsDisplayed()
        // Wrong slots are marked with the ✕ sign next to the word (not colour alone):
        // one per wrong slot, so exactly 4 here.
        compose.onAllNodesWithText("✕").assertCountEquals(4)
    }

    @Test
    fun builder_wrongThenCorrect_reportsFirstWrongOnceAndThenSolves() {
        var wrongReports = 0
        var solvedCount = 0
        setBuilderContent(
            onSolved = { solvedCount++ },
            onFirstWrong = { wrongReports++ }
        )

        tapPool(0, 1, 2, 3)
        compose.onNodeWithTag("grammar_builder_check").performClick()
        compose.waitForIdle()
        assertEquals(1, wrongReports)

        // Tap a wrong slot to return the word to the pool, then rebuild correctly.
        compose.onNodeWithTag("grammar_builder_slot_0").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("grammar_builder_pool_chip_0").assertIsDisplayed()
        // Return the remaining wrong words, then place them correctly.
        compose.onNodeWithTag("grammar_builder_slot_0").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("grammar_builder_slot_0").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("grammar_builder_slot_0").performClick()
        compose.waitForIdle()
        tapPool(3, 2, 1, 0)
        compose.onNodeWithTag("grammar_builder_check").performClick()
        compose.waitForIdle()

        assertEquals(1, solvedCount)
        assertEquals(1, wrongReports)
        compose.onNodeWithTag("grammar_builder_complete").assertIsDisplayed()
    }

    @Test
    fun builder_resetClearsSlotsAndRestoresPool() {
        setBuilderContent()
        tapPool(3, 2)
        compose.onNodeWithTag("grammar_builder_slot_1").assertIsDisplayed()

        compose.onNodeWithTag("grammar_builder_reset").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("grammar_builder_slot_0").assertDoesNotExist()
        compose.onNodeWithTag("grammar_builder_pool_chip_3").assertIsDisplayed()
        compose.onNodeWithTag("grammar_builder_pool_chip_2").assertIsDisplayed()
        compose.onNodeWithText("Tippe unten ein Wort an, um zu beginnen.").assertIsDisplayed()
    }

    @Test
    fun builder_checkIsDisabledUntilAllSlotsFilled() {
        setBuilderContent()
        // "Prüfen" is disabled (not clickable) until every slot is filled:
        // a partial check must be impossible, not merely ignored.
        compose.onNodeWithTag("grammar_builder_check").assertIsNotEnabled()
        tapPool(3)
        compose.onNodeWithTag("grammar_builder_check").assertIsNotEnabled()
        compose.onNodeWithText("Dein Satz (1 von 4 Wörtern)").assertIsDisplayed()
        compose.onNodeWithTag("grammar_builder_complete").assertDoesNotExist()
        compose.onNodeWithTag("grammar_builder_feedback").assertDoesNotExist()
    }

    @Test
    fun builder_puzzleModel_derivesCorrectSentenceFromData() {
        // Pure model check: no UI needed — the correct sentence comes from
        // the data (pool + correctOrder), never from hard-coded strings.
        assertEquals("Heute gehen wir spazieren.", puzzle.correctSentence)
        assertEquals(GrammarTopic.WORD_ORDER, puzzle.topic)
    }
}

