package com.example

import com.example.domain.engine.ArgumentMove
import com.example.domain.engine.DiscussionEngine
import com.example.domain.engine.DiscussionFeedbackEvaluator
import com.example.domain.engine.SimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertFalse

class DiscussionSimulationEngineTest {
    @Test
    fun `topics carry multiple perspectives`() {
        assertTrue(DiscussionEngine.topics.size >= 3)
        DiscussionEngine.topics.forEach { topic ->
            assertTrue("${topic.id} must have >=2 perspectives", topic.perspectives.size >= 2)
            assertEquals(topic.perspectives.map { it.id }.toSet().size, topic.perspectives.size)
        }
    }

    @Test
    fun `every argumentative move has a German stem`() {
        ArgumentMove.entries.forEach { move ->
            val stem = DiscussionEngine.moveStems[move]
            assertNotNull("Missing stem for ${move.id}", stem)
            assertTrue(stem!!.isNotBlank())
        }
    }

    @Test
    fun `simulation turn one opens from the character side, never narrating the learner situation`() {
        // D-56: turn 1 used to say the learner's situation back at them
        // ("Guten Tag. <situation> Was führt Sie zu mir?") — the character
        // cannot know the learner's situation, and it reads as narration.
        SimulationEngine.scenarios.forEach { scenario ->
            val first = SimulationEngine.turns(scenario).first()
            assertEquals(1, first.turnNumber)
            assertTrue(first.characterLineDe.contains(scenario.character.name))
            assertFalse(first.characterLineDe.contains(scenario.situationDe))
        }
    }

    @Test
    fun `simulation has dynamic character and unexpected development`() {
        val scenario = SimulationEngine.scenarios.first()
        assertTrue(scenario.character.followUpsDe.size >= 2)
        assertTrue(scenario.character.unexpectedDevelopmentDe.isNotBlank())
        val turns = SimulationEngine.turns(scenario)
        assertEquals(4, turns.size)
        assertTrue(turns.last().isFinal)
        assertNotNull(turns.last().unexpectedDevelopmentDe)
    }

    @Test
    fun `move excerpt names the matched sentence when the reply is irregularly spaced`() {
        // N-D-01: the excerpt looked up match offsets from the original reply
        // in the whitespace-collapsed copy, so a reply with wide spacing pushed
        // the window past the end and quoted the whole reply instead of the
        // sentence that carries the move.
        val sentence = "Ich  habe  lange  über  die  Frage  nachgedacht."
        val reply = List(3) { sentence }.joinToString("  ") +
            "  Zugegeben,  das   ist  ein  starkes  Argument."
        val excerpt = DiscussionFeedbackEvaluator.detectMoves(reply)
            .first { it.move == ArgumentMove.CONCEDE }
            .replyExcerpt
        assertEquals("Zugegeben, das ist ein starkes Argument.", excerpt)
    }
}
