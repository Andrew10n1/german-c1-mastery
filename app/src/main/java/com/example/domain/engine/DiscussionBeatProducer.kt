package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain

/**
 * Discussion producer (completion run; MASTER-SPEC §19).
 *
 * Until now the DISCUSSION_MAP stamp was dormant: [DailySessionBeat.discussionTopic]
 * existed and [StintSequenceOptimizer.visualSupportFor] stamped it, but no producer
 * ever set a topic on a beat. This object is that producer. It selects ONLY from
 * the engine's own curated topics ([DiscussionEngine.topics]) — no topic, claim or
 * perspective is ever invented — and builds the session beat that carries the
 * selected topic into the generator's candidate pool.
 *
 * Selection is deterministic: topics rotate by [stintOffset] (the same rotation
 * idiom the generator already uses for repo units, missions and scenarios), and
 * topics the learner has already completed ([DiscussionProgress.isTopicComplete],
 * supplied by the caller as [completedTopicIds]) are skipped so a session
 * re-discusses a finished topic only once every topic is complete. The same
 * inputs always select the same topic.
 *
 * Wiring: [StintSequenceOptimizer.buildOptimalStint] adds the beat this object
 * builds as an ordinary EVPM candidate (see its CANDIDATE: Discussion block).
 * It competes on EVPM like every other candidate — no guaranteed slot, no
 * planner weight — and is stamped DISCUSSION_MAP by `visualSupportFor` in both
 * the ordered queue and the available-candidates list, exactly like the other
 * visual beats.
 */
object DiscussionBeatProducer {

    /** Authored minutes for a discussion beat (the duration estimator derives 3 min from its single PRODUCE prompt). */
    const val DISCUSSION_BEAT_MINUTES = 6

    /** Base EVPM: the same base as the generic spontaneous-speaking beat — a discussion is speaking practice, not a repair slot. */
    const val DISCUSSION_BEAT_EVPM = 17.8f

    /**
     * Deterministically selects the discussion topic for a session offset.
     * Completed topics are skipped; when every topic is complete the rotation
     * wraps over all topics again (re-discussion, never an invented topic).
     */
    fun selectTopic(stintOffset: Int, completedTopicIds: Set<String> = emptySet()): DiscussionTopic {
        val topics = DiscussionEngine.topics
        val open = topics.filter { it.id !in completedTopicIds }
        val pool = open.ifEmpty { topics }
        return pool[Math.floorMod(stintOffset, pool.size)]
    }

    /**
     * Builds the discussion session beat for [topic]: a SPONTANEOUS_SPEAKING
     * beat (so [naturalPhase] places it in PRODUCE and [DailySessionBeat.primarySkill]
     * reports SPEAKING) carrying the topic plus one SPEAKING production prompt
     * whose context is the topic's own curated perspectives. The prompt text is
     * instructional framing only; every claim the learner argues comes from the
     * curated perspectives.
     */
    fun discussionBeat(
        topic: DiscussionTopic,
        stintOffset: Int,
        targetPillar: C1Pillar
    ): DailySessionBeat = DailySessionBeat(
        id = "beat_discussion_${topic.id}_$stintOffset",
        sectorNumber = 0,
        beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
        title = "Diskussion: ${topic.titleDe}",
        controllerReason = "Diskussion (§19) · ${topic.perspectives.size} Perspektiven · " +
            "Argumentations-Moves üben (Gegenargument / Zugeständnis)",
        estimatedMinutes = DISCUSSION_BEAT_MINUTES,
        targetPillar = targetPillar,
        evPerMinute = DISCUSSION_BEAT_EVPM,
        adaptation = BeatAdaptationSpec(
            adaptationBadge = "DISKUSSION · §19",
            modifiedConstraintDe = "Vertrete bewusst auch eine Gegenposition: " +
                "nutze mindestens einen Gegenargument- oder Zugeständnis-Move " +
                "aus der Diskussions-Karte.",
            targetLatencySeconds = 12,
            recommendedAudioRate = 1.0f,
            scaffoldingLevel = 1
        ),
        adaptiveProductionPrompts = listOf(
            AdaptiveProductionPrompt(
                promptId = "discussion_${topic.id}_$stintOffset",
                promptIndex = 0,
                skill = C1SkillDomain.SPEAKING,
                titleDe = "Diskussion: ${topic.titleDe}",
                contextDe = topic.perspectives.joinToString("\n") { "${it.labelDe}: ${it.claimDe}" },
                instructionDe = "Wähle eine Perspektive und argumentiere dafür. " +
                    "Wechsle dann bewusst die Seite und widersprich begründet — " +
                    "nutze die Moves aus der Diskussions-Karte.",
                targetObjectiveDe = "Mindestens 3 Beiträge mit mindestens 2 verschiedenen " +
                    "Moves, darunter ein Gegenargument oder ein Zugeständnis.",
                sourceResourceTitle = "Diskussion (§19)"
            )
        ),
        discussionTopic = topic
    )
}
