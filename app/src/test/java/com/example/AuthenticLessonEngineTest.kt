package com.example

import com.example.domain.engine.AuthenticLessonEngine
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionActivityDurationEstimator
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.*
import org.junit.Test

class AuthenticLessonEngineTest {

    private fun probe(id: String) = C1QuizItem(
        id = id, pillar = C1Pillar.SATZGEFUEGE, difficulty = 3,
        archetype = ErrorArchetype.WORD_ORDER_KLAMMER,
        promptDe = "Frage $id", contextSnippet = "Kontext $id",
        options = listOf("a", "b", "c", "d"), correctIndex = 1,
        visualDiagram = VisualDiagramType.SENTENCE_BRACKET_ARCH,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle"
    )

    private fun mission(id: String, pillar: C1Pillar, audioSeconds: Int = 300) = AuthenticListeningMission(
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
        transcriptDe = List(120) {
            "Der Beitrag beleuchtet die gesellschaftlichen Auswirkungen. Wir sollten in Betracht ziehen, der Entwicklung Rechnung tragen zu müssen."
        }.joinToString(" "),
        transcriptEn = "Transcript $id", transcriptOrigin = "PUBLISHER", publishedAt = 0L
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

    @Test fun weakPillarMissionOutranksOthers() {
        val pick = AuthenticLessonEngine.selectMission(missions, emptySet(), setOf(C1Pillar.KONJUNKTIV), 20780L)
        assertEquals(C1Pillar.KONJUNKTIV, pick!!.mappedPillar)
    }

    @Test fun selectionIsDeterministicAndVariesAcrossDays() {
        val first = AuthenticLessonEngine.selectMission(missions, emptySet(), emptySet(), 20780L)
        val again = AuthenticLessonEngine.selectMission(missions, emptySet(), emptySet(), 20780L)
        assertEquals(first!!.id, again!!.id)
        val picks = (20780L..20786L).mapNotNull {
            AuthenticLessonEngine.selectMission(missions, emptySet(), emptySet(), it)?.id
        }.toSet()
        assertTrue("One week should surface more than one mission", picks.size > 1)
    }

    @Test fun sevenStagesAreComposedInPedagogicalOrderAroundOneAnchor() {
        val anchor = missions.first()
        val plan = AuthenticLessonEngine.assembleFromMission(anchor, 20780L, 35)
        assertEquals(7, plan.beats.size)
        assertEquals(SessionPhase.LOOP, plan.beats.map { it.sessionPhase })
        assertEquals((0..6).toList(), plan.beats.map { it.authenticLessonStageOrdinal })
        assertTrue(plan.beats.all { it.sessionAnchorId == anchor.id })
        assertTrue(plan.beats.all { it.authenticLessonId == plan.beats.first().authenticLessonId })

        val input = plan.beats[1].adaptiveProductionPrompts.single()
        val language = plan.beats[2].adaptiveProductionPrompts.single()
        val listening = plan.beats[3]
        val produce = plan.beats[4].adaptiveProductionPrompts.single()
        val refine = plan.beats[5].adaptiveProductionPrompts.single()
        val retain = plan.beats[6].adaptiveProductionPrompts.single()

        assertEquals(C1SkillDomain.READING, input.skill)
        assertTrue(input.contextDe.contains("Der Beitrag beleuchtet"))
        assertTrue(language.contextDe.contains("in Betracht ziehen"))
        assertTrue(language.contextDe.contains("Rechnung tragen"))
        assertTrue(language.instructionDe.contains("grammatische Funktion"))
        assertEquals(DailyBeatType.NATIVE_MEDIA_IMMERSION, listening.beatType)
        assertEquals(anchor.id, listening.authenticListeningMission?.id)
        assertEquals(2, listening.quizProbes.size)
        assertEquals(C1SkillDomain.SPEAKING, produce.skill)
        assertTrue(produce.instructionDe.contains("eigenständig"))
        assertTrue(refine.instructionDe.contains("vorherige Antwort"))
        assertTrue(refine.contextDe.contains("Bewertung aus dem vorherigen Schritt"))
        assertEquals(C1SkillDomain.RETENTION, retain.skill)
        assertTrue(retain.contextDe.contains("Keine Quelle"))
        assertTrue(retain.instructionDe.contains("Ohne den Beitrag"))
    }

    @Test fun noTranscriptGetsOnlyUnscoredListeningPreparationWithoutChangingThePlaybackOrStageIds() {
        val anchor = missions.first()
        val publisher = AuthenticLessonEngine.assembleFromMission(anchor, 20780L, 35)
        val noTranscript = anchor.copy(transcriptDe = "", transcriptEn = "", transcriptOrigin = "NONE")
        val practice = AuthenticLessonEngine.assembleFromMission(noTranscript, 20780L, 35)
        assertEquals(publisher.beats.map { it.authenticLessonStageId }, practice.beats.map { it.authenticLessonStageId })
        assertFalse(publisher.beats[SessionPhase.INPUT.ordinal].authenticPracticeOnly)
        assertEquals(C1SkillDomain.READING, publisher.beats[SessionPhase.INPUT.ordinal].adaptiveProductionPrompts.single().skill)
        assertEquals(listOf(SessionPhase.DISCOVER, SessionPhase.INPUT, SessionPhase.LANGUAGE, SessionPhase.LISTEN, SessionPhase.RETAIN),
            practice.beats.filter { it.authenticPracticeOnly }.map { it.sessionPhase })
        for (beat in practice.beats.filter { it.authenticPracticeOnly }) {
            val prompt = beat.adaptiveProductionPrompts.single()
            assertEquals(if (beat.sessionPhase == SessionPhase.RETAIN) C1SkillDomain.RETENTION else C1SkillDomain.LISTENING, prompt.skill)
            assertFalse(prompt.instructionDe.contains("Lies den"))
            assertFalse(prompt.instructionDe.contains("grammatische Funktion"))
        }
        val selfCheck = practice.beats[SessionPhase.LISTEN.ordinal]
        assertEquals(noTranscript, selfCheck.authenticListeningMission)
        assertTrue(selfCheck.authenticPracticeOnly)
        assertTrue(selfCheck.quizProbes.isEmpty())
        assertTrue(selfCheck.adaptiveProductionPrompts.single().instructionDe.contains("ohne Wertung"))
        val recall = practice.beats[SessionPhase.RETAIN.ordinal]
        assertTrue(recall.authenticPracticeOnly)
        assertTrue(recall.adaptiveProductionPrompts.single().contextDe.isEmpty())
        assertTrue(recall.adaptiveProductionPrompts.single().instructionDe.contains("keine Bewertung"))
        assertFalse(publisher.beats[SessionPhase.RETAIN.ordinal].authenticPracticeOnly)
        assertFalse(publisher.beats[SessionPhase.LISTEN.ordinal].authenticPracticeOnly)
        assertTrue(publisher.beats[SessionPhase.LISTEN.ordinal].quizProbes.isNotEmpty())
        assertEquals(C1SkillDomain.SPEAKING, practice.beats[SessionPhase.PRODUCE.ordinal].adaptiveProductionPrompts.single().skill)
    }

    @Test fun blankOrSynthesizedPublisherTextCannotMakeAReadingStage() {
        val anchor = missions.first()
        listOf(anchor.copy(transcriptDe = ""), anchor.copy(transcriptOrigin = "AI_GENERATED")).forEach { invalid ->
            assertTrue(AuthenticLessonEngine.eligibleMissions(listOf(invalid)).isEmpty())
        }
    }

    @Test fun durationControlsContentDepthAndUsesActivityConfiguration() {
        val anchor = missions.first()
        val quick = AuthenticLessonEngine.assembleFromMission(anchor, 20780L, 15)
        val deep = AuthenticLessonEngine.assembleFromMission(anchor, 20780L, 60)
        assertEquals(7, quick.beats.size)
        assertEquals(7, deep.beats.size)
        assertTrue(deep.beats[1].adaptiveProductionPrompts.single().contextDe.length >=
            quick.beats[1].adaptiveProductionPrompts.single().contextDe.length)
        assertTrue(deep.beats[3].adaptation!!.modifiedConstraintDe.contains("3-mal"))
        assertTrue(quick.beats[3].adaptation!!.modifiedConstraintDe.contains("1-mal"))
        assertTrue(deep.playableSeconds >= quick.playableSeconds)
        assertEquals(deep.playableSeconds,
            SessionActivityDurationEstimator.totalSeconds(deep.beats))
        assertTrue("quick plan should fit its 15-minute budget", quick.playableSeconds <= 15 * 60)
    }

    @Test fun everyStandardDurationBuildsSevenStagesAndChangesTheConfiguredWork() {
        val source = missions.first()
        val durations = listOf(15, 25, 35, 45, 60)
        val plans = durations.map { AuthenticLessonEngine.assembleFromMission(source, 20780L, it) }
        plans.forEachIndexed { index, plan ->
            assertEquals(durations[index], plan.requestedMinutes)
            assertEquals(SessionPhase.LOOP, plan.beats.map { it.sessionPhase })
            assertEquals(7, plan.beats.size)
        }
        assertTrue(plans.zipWithNext().all { (shorter, longer) ->
            longer.beats[1].adaptiveProductionPrompts.single().contextDe.length >=
                shorter.beats[1].adaptiveProductionPrompts.single().contextDe.length
        })
        assertTrue(plans.zipWithNext().all { (shorter, longer) ->
            longer.playableSeconds >= shorter.playableSeconds
        })
    }

    @Test fun longTargetReportsRealUnderfillWhenTheSourceCannotSupplySixtyMinutes() {
        val plan = AuthenticLessonEngine.assembleFromMission(missions.first(), 20780L, 60)
        assertTrue(plan.playableMinutes < plan.requestedMinutes)
        assertTrue(plan.playableSeconds > 0)
        assertEquals(7, plan.beats.size)
    }

    @Test fun aFiveMinuteTargetReturnsOnlyWholeActivitiesThatFit() {
        val plan = AuthenticLessonEngine.assembleFromMission(missions.first(), 20780L, 5)
        val selected = com.example.domain.engine.AuthenticLessonQueuePolicy.select(
            ordinary = emptyList(), lesson = plan.beats, minutes = 5, maxBeats = 7, acuteOverride = false
        )
        assertNotNull(selected)
        assertTrue(selected!!.isNotEmpty())
        assertTrue(SessionActivityDurationEstimator.totalSeconds(selected) <= 5 * 60)
        assertTrue(selected.size < 7)
        assertEquals(plan.beats.take(selected.size).map { it.id }, selected.map { it.id })
    }

    @Test fun unverifiedOrInsufficientSourcesAreNotComposedIntoFakeLessons() {
        assertTrue(AuthenticLessonEngine.eligibleMissions(
            listOf(missions.first().copy(authenticityVerified = false))
        ).isEmpty())
        assertNull(AuthenticLessonEngine.selectMission(
            listOf(missions.first().copy(transcriptDe = "Too short")),
            emptySet(), emptySet(), 20780L
        ))
    }

    @Test fun beatIdsRemainStableForTheSameMissionAndDifferentAcrossDays() {
        val a = AuthenticLessonEngine.assembleFromMission(missions.first(), 20780L)
        val b = AuthenticLessonEngine.assembleFromMission(missions.first(), 20781L)
        assertNotEquals(a.beats.first().id, b.beats.first().id)
        assertTrue(a.beats.all { it.id.contains("20780") })
    }
}
