package com.example

import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.FsrsDueItem
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import com.example.domain.errorjournal.WeakSpotQueue
import com.example.domain.errorjournal.WeakSpotRound

import com.example.domain.engine.ArticleExercise
import com.example.domain.engine.SessionExercisePicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeakSpotQueueTest {
    private val day = 86_400L
    private val now = 100 * day

    private fun rec(
        wrong: String, correct: String, occ: Int, lastAgo: Long, spanDays: Long = 10,
        cat: MistakeCategory = MistakeCategory.CASE_ENDING, mastered: Boolean = false,
    ) = MistakeRecord(
        key = ErrorJournalEngine.keyOf(cat, wrong, correct), category = cat, wrongForm = wrong, correctForm = correct,
        exampleContext = "", occurrences = occ, skills = setOf(MistakeSkill.WRITING),
        firstSeenEpochSec = now - (lastAgo + spanDays) * day, lastSeenEpochSec = now - lastAgo * day, mastered = mastered,
    )

    @Test fun emptyWhenNothingRepeats() {
        assertTrue(WeakSpotQueue.build(emptyList(), emptyList(), now).isEmpty())
        assertTrue(WeakSpotQueue.build(listOf(rec("dem", "den", 1, 0)), emptyList(), now).isEmpty())
    }

    @Test fun masteredAndStaleAreExcluded() {
        val out = WeakSpotQueue.build(
            listOf(rec("a", "b", 5, 0, mastered = true), rec("c", "d", 5, 31), rec("e", "f", 2, 30)), emptyList(), now,
        )
        assertEquals(listOf("e"), out.flatMap { it.spots }.map { it.record.wrongForm })
    }

    @Test fun repeatCountAndRecencyRank() {
        val many = rec("x1", "y1", 6, 1)
        val few = rec("x2", "y2", 2, 1)
        val old = rec("x3", "y3", 6, 28)
        val top = WeakSpotQueue.top(WeakSpotQueue.build(listOf(old, few, many), emptyList(), now), 3)
        assertEquals(listOf("x1", "x2", "x3"), top.map { it.record.wrongForm })
    }

    @Test fun fsrsLapsesAndDueLiftASpot() {
        val a = rec("wegen dem", "wegen des", 3, 2, cat = MistakeCategory.GRAMMAR)
        val b = rec("Bank", "Banc", 3, 2, cat = MistakeCategory.SPELLING)
        val base = WeakSpotQueue.top(WeakSpotQueue.build(listOf(a, b), emptyList(), now), 2)
        assertEquals("wegen dem", base[0].record.wrongForm) // tie broken by key: GRAMMAR < SPELLING
        val boosted = WeakSpotQueue.top(
            WeakSpotQueue.build(listOf(a, b), listOf(FsrsDueItem("bank", lapses = 2, due = true)), now), 2,
        )
        assertEquals("Bank", boosted[0].record.wrongForm)
        assertEquals(2, boosted[0].fsrsLapses)
        assertTrue(boosted[0].reasonDe.endsWith("Karte 2× vergessen"))
    }

    @Test fun groupsByCategoryOrderedByTopScore() {
        val groups = WeakSpotQueue.build(
            listOf(rec("a", "b", 2, 1, cat = MistakeCategory.GRAMMAR), rec("c", "d", 5, 1, cat = MistakeCategory.WORD_ORDER),
                rec("e", "f", 3, 1, cat = MistakeCategory.WORD_ORDER)),
            emptyList(), now,
        )
        assertEquals(listOf(MistakeCategory.WORD_ORDER, MistakeCategory.GRAMMAR), groups.map { it.category })
        assertEquals(listOf("c", "e"), groups[0].spots.map { it.record.wrongForm })
        assertEquals("Wortstellung", groups[0].labelDe)
    }

    @Test fun reasonIsPlainGerman() {
        assertEquals("3× in 10 Tagen: Kasus", WeakSpotQueue.reasonDe(rec("a", "b", 3, 0, spanDays = 10), 0))
        assertEquals("2× in 1 Tag: Kasus", WeakSpotQueue.reasonDe(rec("a", "b", 2, 0, spanDays = 0), 0))
    }

    @Test fun roundUsesRealSentenceOnlyWhenItContainsTheForm() {
        val spots = WeakSpotQueue.top(
            WeakSpotQueue.build(listOf(rec("dem Haus", "das Haus", 4, 0), rec("gestern", "gestrn", 3, 0)), emptyList(), now), 2,
        )
        val ex = ArticleExercise("e1", "Sie kaufte _____ Haus am See.", "Sie kaufte das Haus am See.", listOf("das", "dem", "den", "des"), 0, "das")
        val picker = SessionExercisePicker { _, _ -> listOf(ex) }
        val round = WeakSpotRound.build(spots, listOf("irgendein Text"), picker)
        assertEquals(2, round.size)
        assertNotNull(round[0].exercise)
        assertNull(round[1].exercise)
        assertTrue(WeakSpotRound.build(spots, listOf("t"), null).all { it.exercise == null })
    }

    @Test fun exerciseIsNotReusedAcrossSpots() {
        val spots = WeakSpotQueue.top(
            WeakSpotQueue.build(listOf(rec("dem Haus", "das Haus", 4, 0), rec("dem Haus", "das Haus", 4, 0, cat = MistakeCategory.GRAMMAR)), emptyList(), now), 2,
        )
        val ex = ArticleExercise("e1", "_____ Haus", "Das Haus am See ist schön.", listOf("das", "dem", "den", "des"), 0, "das")
        val round = WeakSpotRound.build(spots, listOf("t"), SessionExercisePicker { _, _ -> listOf(ex) })
        assertEquals(1, round.count { it.exercise != null })
    }
}
