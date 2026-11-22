package com.example

import com.example.domain.engine.ShadowingCoverageScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowingCoverageScorerTest {

    private val reference = "Die langfristigen Folgen von Schlafmangel unterschätzen viele Menschen deutlich"

    @Test
    fun `a verbatim repetition scores full coverage`() {
        val r = ShadowingCoverageScorer.score(reference, reference)
        assertEquals(100, r.coveragePercent)
        assertEquals(10, r.matchedTokenCount)
        assertTrue(r.missedWords.isEmpty())
        assertEquals(0, r.insertedCount)
    }

    @Test
    fun `case and punctuation differences do not cost coverage`() {
        val r = ShadowingCoverageScorer.score(
            reference,
            "die langfristigen Folgen von Schlafmangel, unterschätzen viele Menschen deutlich."
        )
        assertEquals(100, r.coveragePercent)
    }

    @Test
    fun `missed words are reported in order with honest coverage`() {
        val r = ShadowingCoverageScorer.score(
            reference,
            "Die Folgen von Schlafmangel unterschätzen viele Menschen deutlich"
        )
        assertEquals(9, r.matchedTokenCount)
        assertEquals(90, r.coveragePercent)
        assertEquals(listOf("langfristigen"), r.missedWords)
    }

    @Test
    fun `insertions are tolerated but counted`() {
        val r = ShadowingCoverageScorer.score(
            reference,
            "Die äh langfristigen Folgen von Schlafmangel unterschätzen viele viele Menschen deutlich"
        )
        assertEquals(100, r.coveragePercent)
        assertEquals(2, r.insertedCount)
    }

    @Test
    fun `scrambled order loses coverage`() {
        val r = ShadowingCoverageScorer.score(
            reference,
            "Menschen deutlich unterschätzen die langfristigen Folgen von Schlafmangel viele"
        )
        assertTrue(r.coveragePercent < 100)
        assertTrue(r.missedWords.isNotEmpty())
    }

    @Test
    fun `an empty transcript is an honest zero`() {
        val r = ShadowingCoverageScorer.score(reference, "   ")
        assertEquals(0, r.coveragePercent)
        assertEquals(10, r.missedWords.size)
    }

    @Test
    fun `every report carries the not-a-pronunciation-score note`() {
        val r = ShadowingCoverageScorer.score(reference, reference)
        assertTrue(r.noteDe.contains("Keine Aussprachebewertung"))
    }
}
