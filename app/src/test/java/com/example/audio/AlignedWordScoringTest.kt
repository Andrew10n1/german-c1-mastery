package com.example.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Track H2 (6 Dec 2026, Instinct): on-device pronunciation scoring from
 * whisper word-level alignment. Scores come from mean token probability per
 * word; words without alignment stay honestly UNASSESSED; the report flags
 * itself as model-estimated.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AlignedWordScoringTest {

    private fun word(start: Double, end: Double, text: String, confidence: Float) =
        AlignedWord(start = start, end = end, text = text, confidence = confidence)

    @Test
    fun `aligned words score from model confidence and carry their audio span`() {
        val report = GermanPhonemeAnalyzer.analyzeWithAlignedAudio(
            transcript = "Ich mochte mich verbessern",
            alignedWords = listOf(
                word(0.0, 0.3, "Ich", 0.97f),
                word(0.3, 0.9, "mochte", 0.62f),
                word(0.9, 1.2, "mich", 0.95f),
                word(1.2, 2.0, "verbessern", 0.93f)
            )
        )
        val breakdown = report.wordBreakdown.associateBy { it.word }
        // "Ich"/"mich" classify to ICH_ACH_CH [ç]; "mochte" to [x].
        assertEquals(PhonemeStatus.CLEAR, breakdown.getValue("Ich").status)
        assertEquals(97, breakdown.getValue("Ich").scorePercent)
        assertEquals(0, breakdown.getValue("Ich").startMs)
        assertEquals(300, breakdown.getValue("Ich").endMs)
        assertEquals(PhonemeStatus.FOCUS, breakdown.getValue("mochte").status)
        assertEquals(62, breakdown.getValue("mochte").scorePercent)
        assertEquals(PhonemeStatus.CLEAR, breakdown.getValue("mich").status)
        assertTrue(report.hasModelEstimatedPhonemeAlignment)
        assertNotNull(report.overallAccuracyPercent)
        // The weakest word's tip leads, labelled as model-estimated.
        assertTrue(report.primaryCoachingTipDe.contains("modellgeschätzt"))
        assertTrue(report.primaryCoachingTipDe.contains("mochte"))
        // Alignment events cover only the non-CLEAR words.
        assertEquals(listOf("mochte"), report.alignmentEvents.map { it.word })
        assertEquals(62, report.alignmentEvents.single().scorePercent)
    }

    @Test
    fun `word without alignment stays unassessed with no invented score`() {
        val report = GermanPhonemeAnalyzer.analyzeWithAlignedAudio(
            transcript = "Ich übe weiter",
            alignedWords = listOf(
                word(0.0, 0.4, "Ich", 0.9f),
                word(0.4, 0.8, "weiter", 0.9f)
                // "übe" missing from the alignment: the ASR heard something else.
            )
        )
        val breakdown = report.wordBreakdown.associateBy { it.word }
        assertEquals(PhonemeStatus.UNASSESSED, breakdown.getValue("übe").status)
        assertNull(breakdown.getValue("übe").scorePercent)
        // UNASSESSED words never produce alignment events.
        assertTrue(report.alignmentEvents.none { it.word == "übe" })
    }

    @Test
    fun `empty alignment falls back to the unassessed transcript report`() {
        val report = GermanPhonemeAnalyzer.analyzeWithAlignedAudio(
            transcript = "Ich mochte mich verbessern",
            alignedWords = emptyList()
        )
        assertTrue(report.wordBreakdown.isNotEmpty())
        assertTrue(report.wordBreakdown.all { it.status == PhonemeStatus.UNASSESSED })
        assertNull(report.overallAccuracyPercent)
        assertTrue(!report.hasModelEstimatedPhonemeAlignment)
    }

    @Test
    fun `very short aligned span keeps the word out of the clear band`() {
        // 16000 samples of low-amplitude noise = 0.5 s; "Ich" spans 30 ms.
        val pcm = ByteArray(16000) { i -> (if (i % 3 == 0) 40 else -40).toByte() }
        val report = GermanPhonemeAnalyzer.analyzeWithAlignedAudio(
            transcript = "Ich lerne",
            alignedWords = listOf(
                word(0.0, 0.03, "Ich", 0.99f),
                word(0.05, 0.4, "lerne", 0.95f)
            ),
            pcm16Mono = pcm
        )
        val ich = report.wordBreakdown.first { it.word == "Ich" }
        assertTrue("score ${ich.scorePercent} must be capped below CLEAR", (ich.scorePercent ?: 100) < 84)
        assertNotEquals(PhonemeStatus.CLEAR, ich.status)
    }
}
