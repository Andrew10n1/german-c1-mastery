package com.example.ui.components.visuallearning

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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

    private fun render(content: @Composable () -> Unit) {
        compose.setContent { GermanC1Theme { content() } }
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
        compose.onNodeWithTag("discussion_move_CONCEDE").assertIsDisplayed()
        compose.onNodeWithTag("discussion_move_COUNTER").assertIsDisplayed()
        compose.onNodeWithTag("discussion_map_empty").assertIsDisplayed()
        compose.onNodeWithText("Noch keine Beiträge — wähle eine Perspektive und antworte.").assertIsDisplayed()
        compose.onNodeWithText("Meiner Ansicht nach …", substring = true).assertIsDisplayed()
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
        compose.onNodeWithTag("discussion_turn_efficiency_0").assertIsDisplayed()
        compose.onNodeWithTag("discussion_turn_risk_0").assertIsDisplayed()
        compose.onNodeWithTag("discussion_feedback").assertIsDisplayed()
        compose.onNodeWithText("Diskussions-Rückmeldung · 80 %", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Zugeständnis: nachgewiesen").assertIsDisplayed()
        compose.onNodeWithText("Gegenargument: nachgewiesen").assertIsDisplayed()
        compose.onNodeWithText("Thema diskutiert").assertIsDisplayed()
    }
}
