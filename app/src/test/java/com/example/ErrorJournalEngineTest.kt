package com.example

import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MASTERY_STREAK
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane H (new features), 2 Dec 2026 (Instinct): Fehler-Journal engine tests.
 */
class ErrorJournalEngineTest {

    private fun obs(
        category: MistakeCategory = MistakeCategory.GENDER_ARTICLE,
        skill: MistakeSkill = MistakeSkill.WRITING,
        wrong: String = "die Termin",
        correct: String = "der Termin",
        context: String = "Ich habe die Termin vergessen.",
        at: Long = 1_000L,
    ) = MistakeObservation(category, skill, wrong, correct, context, at)

    @Test
    fun `first sighting creates one record`() {
        val journal = ErrorJournalEngine.record(emptyList(), obs())
        assertEquals(1, journal.size)
        val record = journal.single()
        assertEquals(1, record.occurrences)
        assertEquals(setOf(MistakeSkill.WRITING), record.skills)
        assertEquals(1_000L, record.firstSeenEpochSec)
        assertEquals(1_000L, record.lastSeenEpochSec)
        assertFalse(record.mastered)
    }

    @Test
    fun `same mistake merges regardless of case and spacing`() {
        var journal = ErrorJournalEngine.record(emptyList(), obs(wrong = "die Termin", correct = "der Termin", at = 1_000L))
        journal = ErrorJournalEngine.record(journal, obs(wrong = "  Die   Termin ", correct = "DER Termin", at = 2_000L))
        assertEquals(1, journal.size)
        val record = journal.single()
        assertEquals(2, record.occurrences)
        assertEquals(1_000L, record.firstSeenEpochSec)
        assertEquals(2_000L, record.lastSeenEpochSec)
    }

    @Test
    fun `different categories of the same wrong form stay separate`() {
        var journal = ErrorJournalEngine.record(emptyList(), obs(category = MistakeCategory.GENDER_ARTICLE))
        journal = ErrorJournalEngine.record(journal, obs(category = MistakeCategory.SPELLING, skill = MistakeSkill.QUIZ, at = 2_000L))
        assertEquals(2, journal.size)
    }

    @Test
    fun `cross-skill sightings are tracked and flagged`() {
        var journal = ErrorJournalEngine.record(emptyList(), obs(skill = MistakeSkill.WRITING, at = 1_000L))
        journal = ErrorJournalEngine.record(journal, obs(skill = MistakeSkill.SPEAKING, at = 2_000L))
        val digest = ErrorJournalEngine.digest(journal, nowEpochSec = 2_000L)
        assertEquals(1, digest.size)
        assertTrue(digest.single().crossSkill)
        assertEquals(setOf(MistakeSkill.WRITING, MistakeSkill.SPEAKING), digest.single().record.skills)
    }

    @Test
    fun `mastery after streak and reset on new mistake`() {
        var journal = ErrorJournalEngine.record(emptyList(), obs())
        val key = journal.single().key
        repeat(MASTERY_STREAK) { journal = ErrorJournalEngine.markCorrect(journal, key) }
        assertTrue(journal.single().mastered)
        assertTrue(ErrorJournalEngine.digest(journal, nowEpochSec = 1_000L).isEmpty())

        journal = ErrorJournalEngine.record(journal, obs(at = 5_000L))
        assertFalse(journal.single().mastered)
        assertEquals(0, journal.single().consecutiveCorrect)
        assertEquals(1, ErrorJournalEngine.digest(journal, nowEpochSec = 5_000L).size)
    }

    @Test
    fun `markCorrect on unknown key leaves journal unchanged`() {
        val journal = ErrorJournalEngine.record(emptyList(), obs())
        assertEquals(journal, ErrorJournalEngine.markCorrect(journal, "no-such-key"))
    }

    @Test
    fun `recency beats stale frequency in ranking`() {
        val now = 30L * 86_400 // day 30
        // Old but very frequent mistake (last seen day 0, 8 sightings).
        var journal = emptyList<MistakeRecord>()
        repeat(8) { i ->
            journal = ErrorJournalEngine.record(
                journal,
                obs(wrong = "auf die Party gehen", correct = "zur Party gehen", at = i * 100L),
            )
        }
        // Fresh mistake from today (2 sightings).
        repeat(2) { i ->
            journal = ErrorJournalEngine.record(
                journal,
                obs(
                    category = MistakeCategory.WORD_ORDER,
                    wrong = "weil ich habe es nicht gewusst",
                    correct = "weil ich es nicht gewusst habe",
                    at = now - i * 100L,
                ),
            )
        }
        val digest = ErrorJournalEngine.digest(journal, nowEpochSec = now)
        assertEquals(2, digest.size)
        assertEquals(MistakeCategory.WORD_ORDER, digest.first().record.category)
    }

    @Test
    fun `digest limit and deterministic order`() {
        var journal = emptyList<MistakeRecord>()
        repeat(15) { i ->
            journal = ErrorJournalEngine.record(
                journal,
                obs(wrong = "fehler $i", correct = "korrekt $i", at = 1_000L + i),
            )
        }
        val digest = ErrorJournalEngine.digest(journal, nowEpochSec = 2_000L, limit = 10)
        assertEquals(10, digest.size)
        val priorities = digest.map { it.priority }
        assertEquals(priorities.sortedDescending(), priorities)
    }

    @Test
    fun `stats count active and mastered`() {
        var journal = emptyList<MistakeRecord>()
        repeat(2) { i ->
            journal = ErrorJournalEngine.record(journal, obs(wrong = "a$i", correct = "b$i", at = 100L + i))
        }
        journal = ErrorJournalEngine.record(
            journal,
            obs(wrong = "a0", correct = "b0", skill = MistakeSkill.QUIZ, at = 200L),
        )
        val masteredKey = journal.first { it.wrongForm == "a1" }.key
        repeat(MASTERY_STREAK) { journal = ErrorJournalEngine.markCorrect(journal, masteredKey) }

        val stats = ErrorJournalEngine.stats(journal)
        assertEquals(2, stats.total)
        assertEquals(1, stats.active)
        assertEquals(1, stats.mastered)
        assertEquals(1, stats.crossSkill)
    }
}
