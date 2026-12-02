package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.domain.engine.DiscussionEngine
import com.example.domain.engine.DiscussionProgress
import com.example.domain.engine.DiscussionTurn
import com.example.ui.theme.GermanC1Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Tests for DiscussionMap.kt (worker B, completion run).
 *
 * Pattern follows VocabularyMapsTest (Robolectric + NATIVE graphics +
 * GermanC1Theme + createAndroidComposeRule). The topic is the engine's
 * real curated topic "ai"; the replies are test German written for the
 * engine's own starters, exercising detection — never certifying German.
 */
class DiscussionMapLogicTest {

    private val topic = DiscussionEngine.topics.first() // "ai"

    @Test
    fun `map data carries the curated topic and evaluates only its own turns`() {
        val other = DiscussionEngine.topics[1]
        val turns = listOf(
            DiscussionTurn(topic.id, topic.perspectives[0].id, "Meiner Ansicht nach spart KI Zeit."),
            DiscussionTurn(other.id, null, "Meiner Ansicht nach ist Mobilität wichtig.")
        )
        val data = discussionMapFromTopic(topic, turns)
        assertEquals(1, data.turns.size)
        assertEquals(topic, data.topic)
        assertEquals(10, data.feedback?.scorePercent)
        assertNull("no turns yet means no feedback", discussionMapFromTopic(topic, emptyList()).feedback)
    }

    @Test
    fun `map data scores a fully argued topic at the top of the formula`() {
        val turns = listOf(
            DiscussionTurn(topic.id, topic.perspectives[0].id, "Meiner Ansicht nach spart KI Zeit."),
            DiscussionTurn(topic.id, topic.perspectives[1].id, "Zugegebenermaßen entlastet KI viele Teams."),
            DiscussionTurn(topic.id, topic.perspectives[1].id, "Da würde ich widersprechen, weil Verantwortung verlagert wird."),
            DiscussionTurn(topic.id, topic.perspectives[2].id, "Um zusammenzufassen: Regeln schaffen Vertrauen.")
        )
        val data = discussionMapFromTopic(topic, turns)
        // 30 (concede) + 30 (counter) + 20 (opinion + summarize) + 10 (3 perspectives) = 90
        assertEquals(90, data.feedback?.scorePercent)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class DiscussionMapRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // The card is taller than the 844dp test window; scroll so every section
    // can be revealed instead of trimming the checks.
    private fun render(content: @Composable () -> Unit) {
        compose.setContent {
            GermanC1Theme {
                Column(Modifier.verticalScroll(rememberScrollState())) { content() }
            }
        }
    }

    private val topic = DiscussionEngine.topics.first() // "ai"

    @Test
    fun discussionMapShowsPerspectivesMovesAndHonestEmptyState() {
        render { DiscussionMapCard(data = discussionMapFromTopic(topic, emptyList())) }
        compose.onNodeWithTag("discussion_map").assertExists()
        compose.onNodeWithText("Künstliche Intelligenz am Arbeitsplatz").assertIsDisplayed()
        compose.onNodeWithTag("discussion_perspective_efficiency").assertIsDisplayed()
        compose.onNodeWithTag("discussion_perspective_risk").assertIsDisplayed()
        compose.onNodeWithTag("discussion_perspective_regulation").assertIsDisplayed()
        compose.onNodeWithTag("discussion_move_CONCEDE").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("discussion_move_COUNTER").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("discussion_map_empty").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Noch keine Beiträge — wähle eine Perspektive und antworte.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Meiner Ansicht nach …", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun discussionMapShowsTurnsFeedbackAndCompletion() {
        val progress = DiscussionProgress.EMPTY
            .recordTurn(DiscussionTurn(topic.id, "efficiency", "Meiner Ansicht nach spart KI Zeit."))
            .recordTurn(DiscussionTurn(topic.id, "risk", "Zugegebenermaßen entlastet KI viele Teams."))
            .recordTurn(DiscussionTurn(topic.id, "risk", "Da würde ich widersprechen, weil Verantwortung verlagert wird."))
        render {
            DiscussionMapCard(
                data = discussionMapFromTopic(topic, progress.turnsFor(topic.id), progress)
            )
        }
        compose.onNodeWithTag("discussion_turn_efficiency_0", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("discussion_turn_risk_0", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("discussion_feedback").performScrollTo().assertIsDisplayed()
        // % demotion (29 Nov 2026): the header carries no score any more —
        // scorePercent stays computed in the evaluator, unrendered.
        compose.onNodeWithText("Diskussions-Rückmeldung").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Diskussions-Rückmeldung · 80 %").assertDoesNotExist()
        compose.onNodeWithText("80 %").assertDoesNotExist()
        // 1 · Zugeständnis, with the verbatim CONCEDE excerpt.
        compose.onNodeWithTag("discussion_feedback_concession")
            .assertTextContains("Zugeständnis: nachgewiesen")
        compose.onNodeWithTag("discussion_feedback_concession_excerpt")
            .assertTextContains("Zugegebenermaßen entlastet KI viele Teams", substring = true)
        // 2 · Gegenargument, with the verbatim COUNTER excerpt.
        compose.onNodeWithTag("discussion_feedback_counter")
            .assertTextContains("Gegenargument: nachgewiesen")
        compose.onNodeWithTag("discussion_feedback_counter_excerpt")
            .assertTextContains("Da würde ich widersprechen, weil Verantwortung verlagert wird", substring = true)
        // 3 · Perspektiven: count + which are argued, which are still open.
        compose.onNodeWithTag("discussion_feedback_perspectives")
            .assertTextContains("Perspektiven: 2 von 3", substring = true)
        compose.onNodeWithTag("discussion_feedback_perspectives")
            .assertTextContains("Effizienz", substring = true)
        compose.onNodeWithTag("discussion_feedback_perspectives")
            .assertTextContains("Skepsis", substring = true)
        compose.onNodeWithTag("discussion_feedback_perspectives_missing")
            .assertTextContains("Fehlt noch: Regulierung")
        // 4 · Nachgewiesene Moves: label + matched phrase + verbatim excerpt.
        compose.onNodeWithTag("discussion_feedback_moves")
            .assertTextContains("Moves nachgewiesen: 3")
        compose.onNodeWithTag("discussion_feedback_move_EXPRESS_OPINION")
            .assertTextContains("Meinung äußern", substring = true)
        compose.onNodeWithTag("discussion_feedback_move_EXPRESS_OPINION")
            .assertTextContains("meiner ansicht nach", substring = true)
        compose.onNodeWithTag("discussion_feedback_move_EXPRESS_OPINION")
            .assertTextContains("Meiner Ansicht nach spart KI Zeit", substring = true)
        compose.onNodeWithTag("discussion_feedback_move_CONCEDE")
            .assertTextContains("Zugeben", substring = true)
        compose.onNodeWithTag("discussion_feedback_move_COUNTER")
            .assertTextContains("Widersprechen", substring = true)
        // The four concepts lead in order: concession, counter, perspectives, moves.
        val concessionTop = compose.onNodeWithTag("discussion_feedback_concession")
            .fetchSemanticsNode().boundsInRoot.top
        val counterTop = compose.onNodeWithTag("discussion_feedback_counter")
            .fetchSemanticsNode().boundsInRoot.top
        val perspectivesTop = compose.onNodeWithTag("discussion_feedback_perspectives")
            .fetchSemanticsNode().boundsInRoot.top
        val movesTop = compose.onNodeWithTag("discussion_feedback_moves")
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("concession leads", concessionTop < counterTop)
        assertTrue("counter before perspectives", counterTop < perspectivesTop)
        assertTrue("perspectives before moves", perspectivesTop < movesTop)
        // Next step + limitation stay; cross-topic profile is real history.
        compose.onNodeWithText("Nutze weitere Moves", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("nur nachgewiesene Moves", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("discussion_feedback_topics")
            .assertTextContains("Themen diskutiert: 1 von 1")
        compose.onNodeWithText("Thema diskutiert").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun discussionFeedbackShowsMissingConceptsHonestlyWithoutPercent() {
        val progress = DiscussionProgress.EMPTY
            .recordTurn(DiscussionTurn(topic.id, "efficiency", "Meiner Ansicht nach spart KI Zeit."))
        render {
            DiscussionMapCard(
                data = discussionMapFromTopic(topic, progress.turnsFor(topic.id), progress)
            )
        }
        compose.onNodeWithTag("discussion_feedback").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Diskussions-Rückmeldung").performScrollTo().assertIsDisplayed()
        // One opinion turn scores 10 in the evaluator — the % never renders.
        compose.onNodeWithText("10 %").assertDoesNotExist()
        compose.onNodeWithTag("discussion_feedback_concession")
            .assertTextContains("Zugeständnis: fehlt noch")
        compose.onNodeWithTag("discussion_feedback_counter")
            .assertTextContains("Gegenargument: fehlt noch")
        compose.onNodeWithTag("discussion_feedback_concession_excerpt").assertDoesNotExist()
        compose.onNodeWithTag("discussion_feedback_counter_excerpt").assertDoesNotExist()
        compose.onNodeWithTag("discussion_feedback_perspectives")
            .assertTextContains("Perspektiven: 1 von 3", substring = true)
        compose.onNodeWithTag("discussion_feedback_perspectives_missing")
            .assertTextContains("Fehlt noch: Skepsis, Regulierung")
        compose.onNodeWithTag("discussion_feedback_moves")
            .assertTextContains("Moves nachgewiesen: 1")
        compose.onNodeWithTag("discussion_feedback_move_EXPRESS_OPINION").assertExists()
        compose.onNodeWithText("Versuche ein Zugeständnis", substring = true).assertIsDisplayed()
        compose.onNodeWithText("nur nachgewiesene Moves", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("discussion_feedback_topics")
            .assertTextContains("Themen diskutiert: 0 von 1")
    }
}
