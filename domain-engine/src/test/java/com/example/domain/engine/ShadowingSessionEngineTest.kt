package com.example.domain.engine

import com.example.audio.GermanPhonemeCategory
import com.example.audio.PhonemeStatus
import com.example.audio.PhonemeWordFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowingSessionEngineTest {

    private val cue = ShadowingCue(
        id = "cue-1",
        referenceText = "Der Kompromiss lebt von der Achtung der gegnerischen Positionen.",
        audioRef = "https://example.invalid/episode.mp3#t=12.0,18.0",
        sourceLabel = "Podcast"
    )

    private fun feedback(word: String, status: PhonemeStatus, score: Int?) = PhonemeWordFeedback(
        word = word,
        targetPhonemeSpan = word,
        ipaSymbol = "[ç]",
        category = GermanPhonemeCategory.ICH_ACH_CH,
        status = status,
        tipDe = "Zungenrücken weich heben.",
        scorePercent = score
    )

    @Test
    fun fullCoverageWithoutFocusGivesStrongVerdict() {
        val result = ShadowingSessionEngine.scoreCue(
            cue,
            ShadowingCueAttempt(
                cueId = cue.id,
                hypothesis = cue.referenceText,
                wordFeedback = listOf(feedback("Achtung", PhonemeStatus.CLEAR, 95))
            )
        )
        assertEquals(100, result.coverage.coveragePercent)
        assertTrue(result.focusWords.isEmpty())
        assertTrue(result.verdictDe.startsWith("Stark"))
        assertTrue(result.acousticNoteDe.contains("modellgeschätzt"))
    }

    @Test
    fun focusWordsAreSortedWeakestFirstAndCapped() {
        val focus = (1..6).map { feedback("wort$it", PhonemeStatus.FOCUS, 100 - it) }
        val result = ShadowingSessionEngine.scoreCue(
            cue,
            ShadowingCueAttempt(cueId = cue.id, hypothesis = cue.referenceText, wordFeedback = focus)
        )
        assertEquals(4, result.focusWords.size)
        assertEquals("wort6", result.focusWords.first().word)
    }

    @Test
    fun unassessedFeedbackIsIgnored() {
        val result = ShadowingSessionEngine.scoreCue(
            cue,
            ShadowingCueAttempt(
                cueId = cue.id,
                hypothesis = cue.referenceText,
                wordFeedback = listOf(feedback("x", PhonemeStatus.UNASSESSED, null))
            )
        )
        assertTrue(result.focusWords.isEmpty())
        assertTrue(result.borderlineWords.isEmpty())
        assertTrue(result.verdictDe.contains("keine Ausspracheevidenz"))
    }

    @Test
    fun partialCoverageLowersVerdict() {
        val result = ShadowingSessionEngine.scoreCue(
            cue,
            ShadowingCueAttempt(cueId = cue.id, hypothesis = "Der Kompromiss lebt")
        )
        assertTrue(result.coverage.coveragePercent in 40..80)
    }

    @Test
    fun summaryAggregatesCoverageAndTopFocus() {
        val r1 = ShadowingSessionEngine.scoreCue(
            cue,
            ShadowingCueAttempt(
                cueId = cue.id,
                hypothesis = cue.referenceText,
                wordFeedback = listOf(
                    feedback("Achtung", PhonemeStatus.FOCUS, 60),
                    feedback("Positionen", PhonemeStatus.BORDERLINE, 72)
                )
            )
        )
        val cue2 = cue.copy(id = "cue-2", referenceText = "Übung macht den Meister.")
        val r2 = ShadowingSessionEngine.scoreCue(
            cue2,
            ShadowingCueAttempt(
                cueId = cue2.id,
                hypothesis = "Übung macht",
                wordFeedback = listOf(feedback("Achtung", PhonemeStatus.FOCUS, 55))
            )
        )
        val summary = ShadowingSessionEngine.summarize(listOf(r1, r2), totalCues = 3)
        assertEquals(3, summary.totalCues)
        assertEquals(2, summary.completedCues)
        assertEquals((r1.coverage.coveragePercent + r2.coverage.coveragePercent) / 2, summary.overallCoveragePercent)
        assertEquals(listOf("achtung"), summary.topFocusWords)
        assertTrue(summary.noteDe.contains("modellgeschätzt"))
    }

    @Test
    fun emptySessionSummarizesToZero() {
        val summary = ShadowingSessionEngine.summarize(emptyList(), totalCues = 4)
        assertEquals(0, summary.overallCoveragePercent)
        assertEquals(0, summary.completedCues)
        assertTrue(summary.topFocusWords.isEmpty())
    }
}
