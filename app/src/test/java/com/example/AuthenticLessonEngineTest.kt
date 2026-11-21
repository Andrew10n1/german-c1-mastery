package com.example

import com.example.domain.engine.AuthenticLessonEngine
import com.example.domain.engine.primarySkill
import com.example.domain.engine.DailyBeatType
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase A of the Authentic Learning Session engine: deterministic selection
 * and assembly of one multi-skill lesson per day from the repo bundle's
 * authentic listening missions.
 */
class AuthenticLessonEngineTest {

    private fun probe(id: String) = C1QuizItem(
        id = id,
        pillar = C1Pillar.SATZGEFUEGE,
        difficulty = 3,
        archetype = ErrorArchetype.WORD_ORDER_KLAMMER,
        promptDe = "Frage $id",
        contextSnippet = "Kontext $id",
        options = listOf("a", "b", "c", "d"),
        correctIndex = 1,
        visualDiagram = VisualDiagramType.SENTENCE_BRACKET_ARCH,
        explanationDe = "Erklärung",
        explanationEn = "Explanation",
        trapNote = "Falle"
    )

    private fun mission(id: String, pillar: C1Pillar) = AuthenticListeningMission(
        id = id,
        title = "Beitrag $id",
        sourceName = "Deutschlandfunk",
        sourceType = "PODCAST",
        podcastFeedId = "dlf",
        externalUrl = "https://example.de/$id",
        audioUrl = "https://example.de/$id.mp3",
        segmentStartSec = 0,
        segmentEndSec = 300,
        contextTrack = ContextTrack.GENERAL,
        mappedPillar = pillar,
        difficulty = "C1.1",
        goetheExamPartTag = "",
        listeningMissionDe = "Hören und zusammenfassen.",
        keyCollocationsToCatch = listOf("in Betracht ziehen", "Rechnung tragen"),
        spokenFeaturesNoteDe = "Natürliche Reduktionen.",
        comprehensionProbes = listOf(probe("${id}_q1"), probe("${id}_q2")),
        speakingReactionPromptDe = "Reagieren Sie auf den Beitrag $id.",
        writingTransferPromptDe = "Übertragen Sie $id schriftlich.",
        transcriptDe = "Transkript $id",
        transcriptEn = "Transcript $id",
        publishedAt = 0L
    )

    private val missions = listOf(
        mission("m_sat", C1Pillar.SATZGEFUEGE),
        mission("m_konj", C1Pillar.KONJUNKTIV),
        mission("m_nom", C1Pillar.NOMINALISIERUNG),
        mission("m_mod", C1Pillar.MODALPARTIKELN),
        mission("m_rhet", C1Pillar.RHETORIK),
        mission("m_nv", C1Pillar.NOMEN_VERB),
        mission("m_sat2", C1Pillar.SATZGEFUEGE),
        mission("m_konj2", C1Pillar.KONJUNKTIV),
        mission("m_nom2", C1Pillar.NOMINALISIERUNG),
        mission("m_mod2", C1Pillar.MODALPARTIKELN)
    )

    @Test
    fun `weak pillar mission outranks others`() {
        val pick = AuthenticLessonEngine.selectMission(
            missions = missions,
            focusSkills = emptySet(),
            weakPillars = setOf(C1Pillar.KONJUNKTIV),
            epochDay = 20780L
        )
        assertEquals(C1Pillar.KONJUNKTIV, pick!!.mappedPillar)
    }

    @Test
    fun `selection is deterministic per day and varies across days`() {
        val day1 = AuthenticLessonEngine.selectMission(missions, emptySet(), emptySet(), 20780L)
        val day1Again = AuthenticLessonEngine.selectMission(missions, emptySet(), emptySet(), 20780L)
        assertEquals(day1!!.id, day1Again!!.id)
        val picks = (20780L..20786L).mapNotNull {
            AuthenticLessonEngine.selectMission(missions, emptySet(), emptySet(), it)?.id
        }.toSet()
        assertTrue("One week should surface more than one mission", picks.size > 1)
    }

    @Test
    fun `sunday has no new authentic lesson`() {
        // 20786 = Sunday 2026-11-29
        val plan = AuthenticLessonEngine.todaysLesson(
            missions = missions,
            focusSkills = setOf(C1SkillDomain.RETENTION),
            weakPillars = emptySet(),
            epochDay = 20786L
        )
        assertNull(plan)
    }

    @Test
    fun `assembled lesson carries listening production and precision beats`() {
        val plan = AuthenticLessonEngine.assembleFromMission(missions.first(), 20780L)
        assertEquals(3, plan.beats.size)
        val types = plan.beats.map { it.beatType }
        assertTrue(DailyBeatType.NATIVE_MEDIA_IMMERSION in types)
        assertTrue(DailyBeatType.SPONTANEOUS_SPEAKING in types)
        assertTrue(DailyBeatType.ADAPTIVE_PRODUCTION in types)
        val listening = plan.beats.first { it.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION }
        assertEquals(2, listening.quizProbes.size)
        assertEquals(missions.first().id, listening.authenticListeningMission?.id)
        val precision = plan.beats.first { it.beatType == DailyBeatType.ADAPTIVE_PRODUCTION }
        assertTrue(
            precision.adaptiveProductionPrompts.first().contextDe.contains("in Betracht ziehen")
        )
        assertTrue(plan.beats.all { it.id.endsWith("20780") })
    }

    @Test
    fun `different days produce different lesson beat ids`() {
        val a = AuthenticLessonEngine.assembleFromMission(missions.first(), 20780L)
        val b = AuthenticLessonEngine.assembleFromMission(missions.first(), 20781L)
        assertNotEquals(a.beats.first().id, b.beats.first().id)
    }
    @Test
    fun `resource provenance does not turn production into listening`() {
        val plan = AuthenticLessonEngine.assembleFromMission(missions.first(), 20780L)
        val production = plan.beats.first { it.beatType == DailyBeatType.SPONTANEOUS_SPEAKING }
        assertEquals(C1SkillDomain.SPEAKING, production.primarySkill())
        val listening = plan.beats.first { it.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION }
        assertEquals(C1SkillDomain.LISTENING, listening.primarySkill())
    }
}
