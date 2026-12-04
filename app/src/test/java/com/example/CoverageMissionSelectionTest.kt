package com.example

import com.example.domain.coverage.CoverageLexicon
import com.example.domain.coverage.KnownVocabulary
import com.example.domain.engine.AuthenticLessonEngine
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Test

/** Coverage tie-break in mission selection (own file). Listening band 90-95 percent, ASSUMED. */
class CoverageMissionSelectionTest {
    private fun probe(id: String) = C1QuizItem(
        id = id, pillar = C1Pillar.SATZGEFUEGE, difficulty = 3,
        archetype = ErrorArchetype.WORD_ORDER_KLAMMER,
        promptDe = "Frage $id", contextSnippet = "Kontext $id",
        options = listOf("a", "b", "c", "d"), correctIndex = 1,
        visualDiagram = VisualDiagramType.SENTENCE_BRACKET_ARCH,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle"
    )

    private fun mission(id: String, pillar: C1Pillar, transcript: String, audioSeconds: Int = 300) = AuthenticListeningMission(
        id = id, title = "Beitrag $id", sourceName = "Deutschlandfunk",
        sourceType = "PODCAST", authenticityVerified = true, podcastFeedId = "dlf",
        externalUrl = "https://www.deutschlandfunk.de/$id",
        audioUrl = "https://download.deutschlandfunk.de/$id.mp3",
        segmentStartSec = 0, segmentEndSec = audioSeconds,
        contextTrack = ContextTrack.GENERAL, mappedPillar = pillar, difficulty = "C1.1",
        goetheExamPartTag = "", listeningMissionDe = "Hören und zusammenfassen.",
        keyCollocationsToCatch = listOf("in Betracht ziehen", "Rechnung tragen"),
        spokenFeaturesNoteDe = "Natürliche Reduktionen.",
        comprehensionProbes = listOf(probe("${id}_q1"), probe("${id}_q2")),
        speakingReactionPromptDe = "Reagieren Sie auf den Beitrag $id.",
        writingTransferPromptDe = "Übertragen Sie $id schriftlich.",
        transcriptDe = transcript,
        transcriptEn = "Transcript $id", transcriptOrigin = "PUBLISHER", publishedAt = 0L
    )


    private val sentence = "Der Beitrag beleuchtet die gesellschaftlichen Auswirkungen. Wir sollten in Betracht ziehen, der Entwicklung Rechnung tragen zu müssen."
    private val base = List(120) { sentence }.joinToString(" ")
    private val lexicon = CoverageLexicon.parse(
        Regex("[\\p{L}]+").findAll(sentence).map { it.value.lowercase() }.distinct()
            .map { "$it\t$it\t1" }.asSequence()
    )
    private val known = KnownVocabulary(rankCeiling = 100)
    // 120 sentences are about 1,900 tokens; 130 unknown tokens put coverage near 93 percent.
    private val hardText = base + " " + List(130) { "zzzwort" }.joinToString(" ")

    @Test fun listeningBandMissionWinsTheTieInsideTheBestTier() {
        val easy = mission("a_easy", C1Pillar.KONJUNKTIV, base)
        val inBand = mission("b_band", C1Pillar.KONJUNKTIV, hardText)
        val ctx = AuthenticLessonEngine.CoverageContext(lexicon, known)
        for (day in 20780L..20790L) {
            val pick = AuthenticLessonEngine.selectMission(listOf(easy, inBand), emptySet(), setOf(C1Pillar.KONJUNKTIV), day, ctx)
            assertEquals("b_band", pick!!.id)
        }
    }
}
