package com.example

import com.example.data.curriculum.ExamQuestion
import com.example.data.curriculum.ExamTask
import com.example.data.curriculum.ExamTaskFormat
import com.example.data.curriculum.ExamTaskScoring
import com.example.data.curriculum.ExamTaskSkill
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Scoring edge cases for the Prüfungstraining (4 Dec 2026, Instinct). */
class ExamTaskScoringTest {
    private val task = ExamTask(
        "t", ExamTaskSkill.LESEN, 3, ExamTaskFormat.MC, "D", "T", "I", "P", null,
        listOf(
            ExamQuestion("q1", "s", listOf("a", "b", "c"), 1, "e"),
            ExamQuestion("q2", "s", listOf("a", "b", "c"), 2, "e")
        )
    )

    @Test fun allCorrect() {
        val r = ExamTaskScoring.score(task, mapOf("q1" to 1, "q2" to 2))
        assertEquals(2, r.correctCount); assertTrue(r.allCorrect)
    }

    @Test fun unansweredAndOutOfRangeCountAsWrong() {
        val r = ExamTaskScoring.score(task, mapOf("q1" to 7))
        assertEquals(0, r.correctCount); assertFalse(r.allCorrect)
        assertNull(r.outcomes[0].chosenIndex); assertNull(r.outcomes[1].chosenIndex)
    }

    @Test fun partialScore() {
        val r = ExamTaskScoring.score(task, mapOf("q1" to 1, "q2" to 0))
        assertEquals(1, r.correctCount); assertEquals(2, r.total)
        assertEquals(0, r.outcomes[1].chosenIndex)
    }

    @Test fun emptyTaskIsNeverAllCorrect() {
        val r = ExamTaskScoring.score(task.copy(questions = emptyList()), emptyMap())
        assertFalse(r.allCorrect)
    }

    @Test fun everyFormatHasAGermanLabel() {
        ExamTaskFormat.entries.forEach { assertTrue(ExamTaskScoring.formatLabelDe(it).isNotBlank()) }
    }
}
