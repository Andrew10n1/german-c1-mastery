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
    fun `every starter entry spans the full register spread`() {
        // Audit fix (3 Dec 2026, Instinct): the weak ladders (aerger/problem,
        // meinen/sagen, sich treffen) were replaced by full-spread ones.
        val full = RegisterLadder.fullSpreadEntries()
        assertEquals(RegisterLadder.entries.size, full.size)
        RegisterLadder.entries.forEach {
            assertNotEquals(it.colloquial, it.neutral)
            assertNotEquals(it.colloquial, it.formal)
            assertNotEquals(it.neutral, it.formal)
        }
    }

    @Test
    fun `replaced ladders are strong register triples`() {
        val bekommen = RegisterLadder.byId("bekommen")!!
        assertEquals("kriegen", bekommen.colloquial)
        assertEquals("bekommen", bekommen.neutral)
        assertEquals("erhalten", bekommen.formal)
        val essen = RegisterLadder.byId("essen")!!
        assertEquals("futtern", essen.colloquial)
        assertEquals("speisen", essen.formal)
        val sterben = RegisterLadder.byId("sterben")!!
        assertEquals("abkratzen", sterben.colloquial)
        assertEquals("versterben", sterben.formal)
    }

    @Test
    fun `weak ladders are gone`() {
        assertNull(RegisterLadder.byId("sagen"))
        assertNull(RegisterLadder.byId("problem"))
        assertNull(RegisterLadder.byId("treffen"))
    }

    @Test
    fun `content carries a machine-reviewed marker`() {
        assertTrue(RegisterLadder.CONTENT_REVIEW_NOTE.contains("maschinell"))
        assertTrue(RegisterLadder.CONTENT_REVIEW_NOTE.contains("2026"))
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
