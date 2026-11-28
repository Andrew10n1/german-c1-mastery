package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the discussion producer (completion run; MASTER-SPEC §19).
 *
 * Claim under test: the session generator now sets a curated discussion
 * topic on a session beat, so the DISCUSSION_MAP stamp fires on a real
 * generated session — not just on a hand-built beat (that unit-level
 * stamp is covered by VisualBeatSelectionTest).
 *
 * Fixtures mirror VisualBeatSelectionTest (same trusted reading source,
 * same plan defaults). NOT run here: no JDK/SDK in this workspace. CI is
 * the arbiter.
 */
class DiscussionBeatProducerTest {

    private fun snapshot(pillar: C1Pillar, mastery: Float = 0.75f) = PillarDiagnosticSnapshot(
        pillar = pillar, mastery = mastery, confidenceSigma = 8f, roiScore = 50f,
        roiSharePercent = 16, targetDifficultyTier = 2, isParetoVital20 = false,
        urgencyScore = 30f, statusTag = PillarStatusTag.DEVELOPING,
        attemptsCount = 4, accuracyPercent = (mastery * 100).toInt(),
        visualSlidesCompleted = 0, unresolvedMistakesCount = 0,
        aiSlidesAddedCount = 0, calibrationSweep = null
    )

    private fun passage(id: String, title: String, source: String) = C1ReadingPassage(
        id = id, domain = source, textType = "Kommentar", cefrLevel = "C1",
        wordCount = 420, source = source, title = title,
        text = "Ausführlicher Text zu $title mit genügend Inhalt für eine C1-Lektüre und Verstehen.",
        comprehensionTasks = listOf(
            ReadingComprehensionTask("MC", "Was ist die Hauptaussage?", listOf("A", "B", "C", "D"), 0, "Erklärung")
        )
    )

    private fun quiz(id: String, pillar: C1Pillar, difficulty: Int = 2) = C1QuizItem(
        id = id, pillar = pillar, difficulty = difficulty, promptDe = "Frage $id",
        contextSnippet = "Kontext", options = listOf("a", "b", "c", "d"), correctIndex = 0,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle",
        archetype = ErrorArchetype.MOOD_MODALITY, visualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM
    )

    private fun plan(
        goalMinutes: Int = 35,
        stintOffset: Int = 0,
        completedDiscussionTopicIds: Set<String> = emptySet()
    ) = StintSequenceOptimizer.buildOptimalStint(
        dailyGoalMinutes = goalMinutes,
        calibrated = true,
        snapshots = C1Pillar.entries.map { snapshot(it) },
        unresolvedMistakes = emptyList<MistakeLedgerEntity>(),
        dominantError = null,
        cognitiveLoad = CognitiveLoadLevel.OPTIMAL,
        translationRiskDetected = false,
        strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
        prioritizedPersonalized = emptyList(),
        prioritizedRepoUnits = emptyList(),
        orderedSrs = emptyList(),
        activeQuizPool = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
        footballList = emptyList(),
        mediationList = emptyList(),
        selectedTrack = ContextTrack.GENERAL,
        stintOffset = stintOffset,
        declaredInterestTopics = emptySet(),
        authenticLessonBeats = emptyList(),
        readingPassages = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
        authenticListeningMissions = emptyList(),
        writingPrompts = emptyList(),
        coachAdjustments = CoachAdjustments(),
        completedDiscussionTopicIds = completedDiscussionTopicIds
    )

    @Test
    fun `topic selection rotates deterministically by stint offset`() {
        val topics = DiscussionEngine.topics
        assertTrue("The curated list is what rotation draws from", topics.size >= 3)
        assertEquals(topics[0].id, DiscussionBeatProducer.selectTopic(0).id)
        assertEquals(topics[1].id, DiscussionBeatProducer.selectTopic(1).id)
        assertEquals(topics[0].id, DiscussionBeatProducer.selectTopic(topics.size).id)
        assertEquals(
            "same inputs select the same topic",
            DiscussionBeatProducer.selectTopic(3).id,
            DiscussionBeatProducer.selectTopic(3).id
        )
    }

    @Test
    fun `topic selection skips completed topics and wraps when all are complete`() {
        val topics = DiscussionEngine.topics
        assertEquals(
            "a completed first topic is skipped at offset 0",
            topics[1].id,
            DiscussionBeatProducer.selectTopic(0, completedTopicIds = setOf(topics[0].id)).id
        )
        assertEquals(
            "when every topic is complete the rotation wraps over all topics (re-discussion, never an invented topic)",
            topics[0].id,
            DiscussionBeatProducer.selectTopic(0, completedTopicIds = topics.map { it.id }.toSet()).id
        )
        assertTrue(
            "selection never invents a topic id",
            DiscussionBeatProducer.selectTopic(2, completedTopicIds = setOf(topics[0].id, topics[1].id)).id in topics.map { it.id }
        )
    }

    @Test
    fun `discussion beat carries the curated topic as speaking practice`() {
        val topic = DiscussionEngine.topics.first()
        val beat = DiscussionBeatProducer.discussionBeat(topic, stintOffset = 0, targetPillar = C1Pillar.RHETORIK)
        assertEquals("beat_discussion_ai_0", beat.id)
        assertEquals(DailyBeatType.SPONTANEOUS_SPEAKING, beat.beatType)
        assertEquals(topic, beat.discussionTopic)
        assertEquals(C1SkillDomain.SPEAKING, beat.primarySkill())
        assertEquals("a discussion beat is PRODUCE-phase work", SessionPhase.PRODUCE, StintSequenceOptimizer.naturalPhase(beat))
        assertEquals(1, beat.adaptiveProductionPrompts.size)
        assertEquals(C1SkillDomain.SPEAKING, beat.adaptiveProductionPrompts.first().skill)
        assertTrue(
            "the prompt context names the topic's own curated perspectives, not invented claims",
            topic.perspectives.all { beat.adaptiveProductionPrompts.first().contextDe.contains(it.claimDe) }
        )
    }

    @Test
    fun `generator emits a discussion beat stamped discussion map in the ordered queue`() {
        val result = plan()
        val discussionBeat = result.orderedBeats.firstOrNull { it.discussionTopic != null }
        assertNotNull("The generator must set a discussion topic on a session beat", discussionBeat)
        assertEquals("offset 0 rotates to the first curated topic", "ai", discussionBeat?.discussionTopic?.id)
        assertEquals(
            "The DISCUSSION_MAP stamp must fire on the generated beat",
            VisualSupportKind.DISCUSSION_MAP, discussionBeat?.visualSupport
        )
        assertEquals(
            "The discussion beat is PRODUCE-phase work in the queue",
            SessionPhase.PRODUCE, discussionBeat?.sessionPhase
        )
        assertTrue(
            "The discussion beat is also visible as an available activity",
            result.availableBeats.any { it.discussionTopic?.id == "ai" && it.visualSupport == VisualSupportKind.DISCUSSION_MAP }
        )
    }

    @Test
    fun `generator skips completed discussion topics`() {
        val result = plan(completedDiscussionTopicIds = setOf("ai"))
        val discussionBeat = result.orderedBeats.firstOrNull { it.discussionTopic != null }
        assertNotNull("A discussion beat must still be produced when one topic is complete", discussionBeat)
        assertEquals("mobility", discussionBeat?.discussionTopic?.id)
        assertEquals(
            VisualSupportKind.DISCUSSION_MAP, discussionBeat?.visualSupport
        )
    }

    @Test
    fun `generator rotates discussion topics with the session offset`() {
        val first = plan(stintOffset = 0).orderedBeats.firstOrNull { it.discussionTopic != null }
        val second = plan(stintOffset = 1).orderedBeats.firstOrNull { it.discussionTopic != null }
        assertEquals("ai", first?.discussionTopic?.id)
        assertEquals("mobility", second?.discussionTopic?.id)
    }
}
