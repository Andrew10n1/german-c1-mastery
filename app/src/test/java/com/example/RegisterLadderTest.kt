package com.example

import com.example.domain.registerladder.RegisterLadder
import com.example.domain.registerladder.RegisterLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane H (new features), 2 Dec 2026 (Instinct): Register-Leiter tests.
 */
class RegisterLadderTest {

    @Test
    fun `starter set is substantial and ids are unique`() {
        assertTrue(RegisterLadder.entries.size >= 10)
        assertEquals(RegisterLadder.entries.size, RegisterLadder.entries.map { it.id }.toSet().size)
    }

    @Test
    fun `every entry fills all three rungs and carries a note`() {
        RegisterLadder.entries.forEach { e ->
            assertTrue(e.colloquial.isNotBlank())
            assertTrue(e.neutral.isNotBlank())
            assertTrue(e.formal.isNotBlank())
            assertTrue(e.note.isNotBlank())
        }
    }

    @Test
    fun `expressionFor returns the matching rung`() {
        val entry = RegisterLadder.byId("kuendigen")!!
        assertEquals("hinschmeißen", entry.expressionFor(RegisterLevel.COLLOQUIAL))
        assertEquals("kündigen", entry.expressionFor(RegisterLevel.NEUTRAL))
        assertEquals("das Arbeitsverhältnis beenden", entry.expressionFor(RegisterLevel.FORMAL))
    }

    @Test
    fun `quiz item contains the correct answer and real distractors`() {
        val item = RegisterLadder.quizItem("beschweren", RegisterLevel.FORMAL, shuffleSeed = 7)!!
        assertEquals("Beschwerde einreichen", item.correctOption)
        assertTrue(item.correctOption in item.options)
        assertTrue(item.options.size >= 2)
        assertTrue(item.options.all { it.isNotBlank() })
    }

    @Test
    fun `quiz options are deterministic for a fixed seed`() {
        val a = RegisterLadder.quizItem("geld", RegisterLevel.COLLOQUIAL, shuffleSeed = 3)!!
        val b = RegisterLadder.quizItem("geld", RegisterLevel.COLLOQUIAL, shuffleSeed = 3)!!
        assertEquals(a.options, b.options)
        val c = RegisterLadder.quizItem("geld", RegisterLevel.COLLOQUIAL, shuffleSeed = 4)!!
        // Different seeds may reorder (not guaranteed for every pair, but the set stays equal).
        assertEquals(a.options.toSet(), c.options.toSet())
    }

    @Test
    fun `unknown id yields no quiz item`() {
        assertNull(RegisterLadder.byId("gibts-nicht"))
        assertNull(RegisterLadder.quizItem("gibts-nicht", RegisterLevel.NEUTRAL))
    }

    @Test
    fun `most starter entries span the full register spread`() {
        val full = RegisterLadder.fullSpreadEntries()
        assertTrue(full.size >= RegisterLadder.entries.size - 1)
        // The one known near-overlap: "treffen" shares its colloquial and neutral rungs.
        val overlapping = RegisterLadder.entries - full.toSet()
        overlapping.forEach { assertNotEquals(it.colloquial, it.formal) }
    }

    @Test
    fun `no fabricated placeholder text in content`() {
        RegisterLadder.entries.forEach { e ->
            listOf(e.colloquial, e.neutral, e.formal, e.note).forEach { text ->
                assertTrue(!text.contains("TODO"))
                assertTrue(!text.contains("Lorem"))
            }
        }
        assertNotNull(RegisterLadder.byId("bescheid"))
    }
}
