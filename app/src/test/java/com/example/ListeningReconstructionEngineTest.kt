package com.example

import com.example.domain.engine.ListeningReconstructionEngine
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
}
