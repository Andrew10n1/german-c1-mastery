package com.example

import com.example.domain.engine.ListeningReconstructionEngine
import com.example.domain.engine.ReconstructionGap
import com.example.domain.model.TranscriptTurn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningReconstructionEngineTest {
    private val turns = listOf(
        TranscriptTurn("A", "Die Kündigungsfrist beträgt vier Wochen zum Monatsende.", "Auskunft"),
        TranscriptTurn("B", "Das ist eine sehr lange Frist für einen kurzen Vertrag.", "Reaktion"),
    )

    @Test
    fun `buildGaps hides content words not short function words`() {
        val gaps = ListeningReconstructionEngine.buildGaps(turns, perTurn = 2)
        assertEquals(2, gaps.size)
        assertEquals(2, gaps.first().hiddenWords.size)
        assertTrue(gaps.first().hiddenWords.all { it.length >= 4 })
        assertTrue(gaps.first().maskedLine.contains("____"))
    }

    @Test
    fun `exact reconstruction scores correct`() {
        val gap = ListeningReconstructionEngine.buildGaps(turns, perTurn = 1).first()
        val answer = gap.hiddenWords.joinToString(" ")
        val result = ListeningReconstructionEngine.score(gap, answer)
        assertTrue(result.correct)
        assertEquals(gap.hiddenWords.toSet(), result.matchedWords.toSet())
    }

    @Test
    fun `partial reconstruction is honestly not correct`() {
        val gap = ListeningReconstructionEngine.buildGaps(turns, perTurn = 2).first()
        val result = ListeningReconstructionEngine.score(gap, gap.hiddenWords.first())
        assertFalse(result.correct)
        assertEquals(1, result.matchedWords.size)
    }

    @Test
    fun `repeated hidden word needs repeated learner token`() {
        val gap = ReconstructionGap(
            turnIndex = 0,
            originalLine = "Wirtschaft Wirtschaft verändert den Alltag",
            maskedLine = "____ ____ verändert den Alltag",
            hiddenWords = listOf("Wirtschaft", "Wirtschaft")
        )
        val single = ListeningReconstructionEngine.score(gap, "Wirtschaft")
        assertFalse("One token must not satisfy two gaps", single.correct)
        assertEquals(1, single.matchedWords.size)
        val repeated = ListeningReconstructionEngine.score(gap, "Wirtschaft Wirtschaft")
        assertTrue(repeated.correct)
        assertEquals(2, repeated.matchedWords.size)
    }
}
