package com.example

import com.example.domain.dictation.DictationResult
import com.example.domain.dictation.DictationScorer
import com.example.domain.dictation.DictationWordStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane H (new features), 2 Dec 2026 (Instinct): Diktat-Modus scorer tests.
 */
class DictationScorerTest {

    @Test
    fun `perfect transcription scores 1 with case and punctuation ignored`() {
        val result = DictationScorer.score(
            reference = "Die Kündigungsfrist beträgt vier Wochen.",
            answer = "die kündigungsfrist beträgt vier wochen",
        )
        assertEquals(1.0, result.score, 1e-9)
        assertTrue(result.perfect)
        assertEquals(5, result.correctWords)
    }

    @Test
    fun `missing word is localized and costs one word`() {
        val result = DictationScorer.score(
            reference = "Die Regierung plant weitreichende Reformen für nächstes Jahr",
            answer = "Die Regierung plant Reformen für nächstes Jahr",
        )
        assertEquals(7.0 / 8.0, result.score, 1e-9)
        assertFalse(result.perfect)
        val missing = result.wordResults.filter { it.status == DictationWordStatus.MISSING }
        assertEquals(1, missing.size)
        assertEquals("weitreichende", missing.single().reference)
    }

    @Test
    fun `extra words do not shift later alignment`() {
        val result = DictationScorer.score(
            reference = "Sie betreffen viele Bereiche",
            answer = "Sie betreffen ganz viele Bereiche",
        )
        assertEquals(4.0 / 5.0, result.score, 1e-9)
        assertFalse(result.perfect)
        assertEquals(4, result.correctWords)
        assertEquals(1, result.wordResults.count { it.status == DictationWordStatus.EXTRA })
        assertEquals(4, result.wordResults.count { it.status == DictationWordStatus.CORRECT })
    }

    @Test
    fun `wrong word is marked wrong not missing plus extra`() {
        val result = DictationScorer.score(
            reference = "Der Zug fährt pünktlich ab",
            answer = "Der Zug kommt pünktlich ab",
        )
        assertEquals(1, result.wordResults.count { it.status == DictationWordStatus.WRONG })
        assertEquals(0, result.wordResults.count { it.status == DictationWordStatus.MISSING })
        assertEquals(4.0 / 5.0, result.score, 1e-9)
    }

    @Test
    fun `umlaut tolerance is opt-in`() {
        val reference = "Müller öffnet die Tür"
        val strict = DictationScorer.score(reference, "Muller offnet die Tur")
        assertTrue(strict.score < 1.0)
        val tolerant = DictationScorer.score(reference, "Muller offnet die Tur", DictationScorer.Options(umlautTolerant = true))
        assertEquals(1.0, tolerant.score, 1e-9)
        assertTrue(tolerant.perfect)
    }

    @Test
    fun `eszett becomes ss in tolerant mode`() {
        val tolerant = DictationScorer.score(
            reference = "Er heißt Strauß",
            answer = "er heisst strauss",
            options = DictationScorer.Options(umlautTolerant = true),
        )
        assertEquals(1.0, tolerant.score, 1e-9)
    }

    @Test
    fun `case-sensitive mode marks noun capitalization as CASE and scores it`() {
        val result = DictationScorer.score(
            reference = "Die Miete steigt",
            answer = "die Miete steigt",
            options = DictationScorer.Options(caseSensitive = true),
        )
        assertEquals(2.0 / 3.0, result.score, 1e-9)
        assertFalse(result.perfect)
        val caseMisses = result.wordResults.filter { it.status == DictationWordStatus.CASE }
        assertEquals(1, caseMisses.size)
        assertEquals("Die", caseMisses.single().reference)
        assertEquals("die", caseMisses.single().answer)
    }

    @Test
    fun `case-sensitive mode still ignores punctuation`() {
        val result = DictationScorer.score(
            reference = "Der Zug fährt ab.",
            answer = "Der Zug fährt ab",
            options = DictationScorer.Options(caseSensitive = true),
        )
        assertEquals(1.0, result.score, 1e-9)
        assertTrue(result.perfect)
    }

    @Test
    fun `case-sensitive mode respects umlaut tolerance in the case fold`() {
        val result = DictationScorer.score(
            reference = "Müller kommt",
            answer = "muller kommt",
            options = DictationScorer.Options(umlautTolerant = true, caseSensitive = true),
        )
        assertEquals(0.5, result.score, 1e-9)
        assertEquals(1, result.wordResults.count { it.status == DictationWordStatus.CASE })
    }

    @Test
    fun `default mode ignores case entirely`() {
        val result = DictationScorer.score(
            reference = "Die Miete steigt",
            answer = "die miete steigt",
        )
        assertEquals(1.0, result.score, 1e-9)
        assertTrue(result.perfect)
        assertEquals(0, result.wordResults.count { it.status == DictationWordStatus.CASE })
    }

    @Test
    fun `empty answer scores zero, empty reference scores one`() {
        val zero = DictationScorer.score("Ein echter Satz", "")
        assertEquals(0.0, zero.score, 1e-9)
        assertFalse(zero.perfect)
        val empty = DictationScorer.score("  ", "anything")
        assertEquals(1.0, empty.score, 1e-9)
        assertFalse(empty.perfect)
    }

    @Test
    fun `normalize strips punctuation and collapses whitespace`() {
        assertEquals(
            listOf("das", "ist", "ein", "test"),
            DictationScorer.normalize("  Das   ist… ein Test! "),
        )
    }
}
