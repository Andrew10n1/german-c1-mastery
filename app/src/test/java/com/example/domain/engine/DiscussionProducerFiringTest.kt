package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Firing evidence for the discussion producer (completion run; MASTER-SPEC §19;
 * 28 Nov 2026, Worker C).
 *
 * Question under test: how often is the producer's beat actually OFFERED as a
 * candidate and SELECTED into the ordered beats across a representative session
 * set — not just in the single sparse fixture of DiscussionBeatProducerTest?
 *
 * Session set (this file): goalMinutes in {5, 15, 25, 35, 45, 60} (the
 * planner's realistic 5–60 min range; targetSectorCount 2/4/5/6/7/7) ×
 * stintOffset 0..5 × completedDiscussionTopicIds in {none, {first topic},
 * {all topics}} × cognitiveLoad in {OPTIMAL, FATIGUED} = 216 sessions, plus
 * EXAM_SPRINT / low-mastery spot checks. Fixtures mirror
 * DiscussionBeatProducerTest (one quiz, one trusted reading passage, no
 * unresolved mistakes, BALANCED_GROWTH unless stated). That fixture family is
 * SPARSE: the candidate pool is only Discover + probe + reading + discussion
 * (4 beats), so the top-N cut (2–7) rarely binds on EVPM alone.
 *
 * Analytic baseline (PRE-RULE, derived from StintSequenceOptimizer source at
 * HEAD a1a4e36c — NOT measured by running code, no JDK/SDK in this workspace;
 * CI is the arbiter):
 * - OFFER rate: 100% by construction. The producer's beat is added to the
 *   candidate pool unconditionally, and availableBeats is the full tuned
 *   candidate list, so the discussion beat is offered in every session
 *   regardless of completed topics (completed topics only change WHICH topic
 *   id is selected, never whether a beat is offered).
 * - SELECT rate, sparse family: 100% for goalMinutes >= 15 (only 4
 *   candidates, cut >= 4); 0% at 5 min (cut is 2: probe ~22.1 and reading
 *   ~21.3 outrank discussion ~19.1 on adaptive-weighted EVPM, and the
 *   guaranteed Discover slot takes the remaining place).
 * - SELECT rate, RICH (full-content) sessions — PREDICTED, not measured:
 *   ~0%. Base EVPMs (OPTIMAL, mastery 0.75): probe 20.8, reading 20.0,
 *   listening 21.0, writing 22.0, personalised speaking ~26.2, personalised
 *   listening ~28.6, media ~24.1, repo unit ~26.6, precision ~22.9, SRS
 *   ~19–25, tactical/mediation ~15–20, discussion 17.8 (adaptive-weighted
 *   ~19.1 with the +1.25 mastery-gap bonus — the same bonus lifts most
 *   rivals on the same pillar, so the ranking barely moves). Against a 6–7
 *   beat cut the discussion beat ranks ~9th–11th of ~12 and loses. A rich
 *   fixture needs PrioritizedPersonalizedExercise / PrioritizedRepoUnit /
 *   PrioritizedSrsCard / MediaImmersionMission / WritingPromptSpec /
 *   AuthenticListeningMission constructors, which were NOT fetched here
 *   (GitHub API rate-limited the fetch, HTTP 429 — hard stop); extending
 *   this set with rich fixtures is the follow-up that can measure the rich
 *   rate directly.
 * - Offer-rule change (28 Nov 2026, StintSequenceOptimizer): a targeted
 *   guaranteed Discussion slot mirroring the Discover slot — swaps the
 *   discussion beat in for the lowest-EVPM non-urgent selected beat, only in
 *   sessions long enough for a fourth sector, never displacing remediation /
 *   assessed production / translation-risk / Discover beats, changing NO
 *   EVPM weight. Its rich-session effect is NOT verified by this file (see
 *   above): in the sparse family the discussion beat already makes the cut,
 *   so the guarantee is a no-op there and these tests are regression guards,
 *   not proof the rule fires in rich sessions. The rule's only directly
 *   observable effect here is that it cannot change any sparse-family rate.
 *
 * MEASURED RATES (fill from the CI run of this file — NOT measured in this
 * workspace; println output below prints them into the CI log):
 * - offer rate over the 216-session set: ___% (expected 100%)
 * - select rate, guaranteed tier (goalMinutes >= 15): ___% (expected 100%)
 * - select rate, 5-min sessions: ___% (expected 0%, analytic; short sessions
 *   keep pure EVPM competition by design)
 * - select rate by completed-topic set (guaranteed tier): none ___% /
 *   first-complete ___% / all-complete ___% (expected equal)
 */
class DiscussionProducerFiringTest {

    private data class SessionCase(
        val goalMinutes: Int,
        val stintOffset: Int,
        val completedTopicIds: Set<String>,
        val load: CognitiveLoadLevel,
        val plan: OptimizedStintPlan
    )

    companion object {
        private val TOPIC_IDS: List<String> by lazy { DiscussionEngine.topics.map { it.id } }

        /** The 216-session representative set; built once per JVM run. */
        private val SESSION_SET: List<SessionCase> by lazy {
            val cases = mutableListOf<SessionCase>()
            val completedSets = listOf(
                emptySet(),
                setOf(TOPIC_IDS.first()),
                TOPIC_IDS.toSet()
            )
            for (goal in listOf(5, 15, 25, 35, 45, 60)) {
                for (offset in 0..5) {
                    for (completed in completedSets) {
                        for (load in listOf(CognitiveLoadLevel.OPTIMAL, CognitiveLoadLevel.FATIGUED)) {
                            cases += SessionCase(
                                goalMinutes = goal,
                                stintOffset = offset,
                                completedTopicIds = completed,
                                load = load,
                                plan = buildPlan(
                                    goalMinutes = goal,
                                    stintOffset = offset,
                                    completedDiscussionTopicIds = completed,
                                    cognitiveLoad = load
                                )
                            )
                        }
                    }
                }
            }
            cases
        }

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

        private fun buildPlan(
            goalMinutes: Int = 35,
            stintOffset: Int = 0,
            completedDiscussionTopicIds: Set<String> = emptySet(),
            cognitiveLoad: CognitiveLoadLevel = CognitiveLoadLevel.OPTIMAL,
            strategyMode: ControllerStrategyMode = ControllerStrategyMode.BALANCED_GROWTH,
            mastery: Float = 0.75f
        ) = StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = goalMinutes,
            calibrated = true,
            snapshots = C1Pillar.entries.map { snapshot(it, mastery) },
            unresolvedMistakes = emptyList<MistakeLedgerEntity>(),
            dominantError = null,
            cognitiveLoad = cognitiveLoad,
            translationRiskDetected = false,
            strategyMode = strategyMode,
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
    }

    private fun isOffered(plan: OptimizedStintPlan): Boolean =
        plan.availableBeats.any { it.discussionTopic != null }

    private fun isSelected(plan: OptimizedStintPlan): Boolean =
        plan.orderedBeats.any { it.discussionTopic != null }

    private fun rate(selected: Int, total: Int): String =
        if (total == 0) "n/a" else "$selected/$total (${"%.1f".format(selected * 100.0 / total)}%)"

    @Test
    fun `discussion beat is offered in every session of the representative set`() {
        val total = SESSION_SET.size
        val offered = SESSION_SET.count { isOffered(it.plan) }
        println("[DiscussionProducerFiring] OFFER rate over $total sessions: ${rate(offered, total)}")
        assertEquals(
            "The producer adds its beat to the candidate pool unconditionally, so it must be offered in every session",
            total, offered
        )
    }

    @Test
    fun `discussion beat is selected in every session long enough for the guaranteed slot`() {
        val tier = SESSION_SET.filter { it.goalMinutes >= 15 }
        val selected = tier.count { isSelected(it.plan) }
        println("[DiscussionProducerFiring] SELECT rate, guaranteed tier (goal >= 15 min, ${tier.size} sessions): ${rate(selected, tier.size)}")
        for (goal in listOf(15, 25, 35, 45, 60)) {
            val atGoal = tier.filter { it.goalMinutes == goal }
            val atGoalSelected = atGoal.count { isSelected(it.plan) }
            println("[DiscussionProducerFiring] SELECT rate at $goal min: ${rate(atGoalSelected, atGoal.size)}")
        }
        assertEquals(
            "In the sparse fixture family the discussion beat makes the top-N cut on EVPM alone, " +
                "and the 28 Nov 2026 guaranteed slot covers any session the cut would otherwise drop it from",
            tier.size, selected
        )
    }

    @Test
    fun `selection rate does not depend on completed topics`() {
        val tier = SESSION_SET.filter { it.goalMinutes >= 15 }
        val firstId = TOPIC_IDS.first()
        val allIds = TOPIC_IDS.toSet()
        val byCompleted = mapOf(
            "none" to tier.filter { it.completedTopicIds.isEmpty() },
            "first-complete" to tier.filter { it.completedTopicIds == setOf(firstId) },
            "all-complete" to tier.filter { it.completedTopicIds == allIds }
        )
        val counts = byCompleted.mapValues { (_, cases) -> cases.count { isSelected(it.plan) } }
        byCompleted.forEach { (label, cases) ->
            println("[DiscussionProducerFiring] SELECT rate, completed=$label: ${rate(counts.getValue(label), cases.size)}")
        }
        assertEquals(
            "Completed topics only change WHICH topic is selected, never whether the beat fires",
            counts.getValue("none"), counts.getValue("first-complete")
        )
        assertEquals(
            "Completed topics only change WHICH topic is selected, never whether the beat fires",
            counts.getValue("none"), counts.getValue("all-complete")
        )
        // The topic itself still rotates past completed ones.
        val completedFirst = buildPlan(completedDiscussionTopicIds = setOf(TOPIC_IDS.first()))
        val selectedTopic = completedFirst.orderedBeats.firstOrNull { it.discussionTopic != null }?.discussionTopic?.id
        assertEquals(
            "With the first topic complete, offset 0 selects the second curated topic",
            TOPIC_IDS[1], selectedTopic
        )
    }

    @Test
    fun `short sessions keep pure EVPM competition - offer measured, selection only logged`() {
        val short = SESSION_SET.filter { it.goalMinutes == 5 }
        val offered = short.count { isOffered(it.plan) }
        val selected = short.count { isSelected(it.plan) }
        println("[DiscussionProducerFiring] 5-min sessions OFFER rate: ${rate(offered, short.size)}")
        println("[DiscussionProducerFiring] 5-min sessions SELECT rate: ${rate(selected, short.size)} (analytic expectation 0%: cut is 2 beats and probe/reading outrank discussion; the guaranteed slot is deliberately off below 4 sectors)")
        assertEquals(
            "Even a 5-min session is offered the discussion beat as an available activity",
            short.size, offered
        )
        // No assertion on the 5-min select rate: it is the measurement this
        // test reports (see println above), and the value depends on the
        // phase-budget / JourneyComposer path, not on the offer rule.
    }

    @Test
    fun `discussion base EVPM trails the probe and reading beats it must beat on EVPM alone`() {
        // Default fixture, OPTIMAL load: availableBeats carry pre-adaptive
        // EVPMs, so these are the base values the top-N cut ranks on before
        // the (mostly pillar-shared) adaptive bonuses are layered on.
        val plan = buildPlan()
        val discussion = plan.availableBeats.first { it.discussionTopic != null }
        val probe = plan.availableBeats.first { it.id.startsWith("beat_probe_") }
        val reading = plan.availableBeats.first { it.id.startsWith("beat_reading_") }
        println(
            "[DiscussionProducerFiring] base EVPMs (OPTIMAL, mastery 0.75): " +
                "probe=${probe.evPerMinute} reading=${reading.evPerMinute} " +
                "discussion=${discussion.evPerMinute} discover=" +
                "${plan.availableBeats.first { it.id.startsWith("beat_discover_") }.evPerMinute}"
        )
        assertEquals(
            "Discussion base EVPM is the producer's authored 17.8",
            DiscussionBeatProducer.DISCUSSION_BEAT_EVPM, discussion.evPerMinute, 0.001f
        )
        assertTrue("probe base EVPM (20.8) outranks discussion (17.8)", probe.evPerMinute > discussion.evPerMinute)
        assertTrue("reading base EVPM (20.0) outranks discussion (17.8)", reading.evPerMinute > discussion.evPerMinute)
    }

    @Test
    fun `every selected discussion beat is stamped DISCUSSION_MAP`() {
        val selectedBeats = SESSION_SET.flatMap { it.plan.orderedBeats }.filter { it.discussionTopic != null }
        val offeredBeats = SESSION_SET.flatMap { it.plan.availableBeats }.filter { it.discussionTopic != null }
        assertTrue("The session set must contain selected discussion beats at all", selectedBeats.isNotEmpty())
        assertTrue("The session set must contain offered discussion beats at all", offeredBeats.isNotEmpty())
        assertTrue(
            "A selected discussion beat must carry the DISCUSSION_MAP stamp, never the speaking scaffold",
            selectedBeats.all { it.visualSupport == VisualSupportKind.DISCUSSION_MAP }
        )
        assertTrue(
            "An offered-but-unselected discussion beat is still stamped DISCUSSION_MAP in the available list",
            offeredBeats.all { it.visualSupport == VisualSupportKind.DISCUSSION_MAP }
        )
        println("[DiscussionProducerFiring] stamped discussion beats: selected=${selectedBeats.size} offered=${offeredBeats.size}, all DISCUSSION_MAP")
    }

    @Test
    fun `exam sprint and low mastery do not drop the discussion beat in the guaranteed tier`() {
        // EXAM_SPRINT lowers the probe EVPM to 17.6 (below discussion's 17.8
        // base); low mastery (0.40) lifts the mastery-gap bonus on the
        // top-vital pillar. Neither may drop the discussion beat.
        var selected = 0
        var total = 0
        for (offset in 0..2) {
            for (completed in listOf(emptySet(), setOf(TOPIC_IDS.first()))) {
                total++
                val plan = buildPlan(
                    goalMinutes = 35,
                    stintOffset = offset,
                    completedDiscussionTopicIds = completed,
                    strategyMode = ControllerStrategyMode.EXAM_SPRINT,
                    mastery = 0.40f
                )
                if (isSelected(plan)) selected++
            }
        }
        println("[DiscussionProducerFiring] SELECT rate, EXAM_SPRINT + mastery 0.40: ${rate(selected, total)}")
        assertEquals("Exam sprint / low mastery must not drop the discussion beat", total, selected)
    }
}
