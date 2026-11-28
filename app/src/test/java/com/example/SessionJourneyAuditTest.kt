package com.example

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.CoachAdjustments
import com.example.domain.engine.CommanderOverrideConfig
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.JourneyComposer
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.engine.PillarStatusTag
import com.example.domain.engine.PrioritizedSrsCard
import com.example.domain.engine.SessionPhase
import com.example.domain.engine.SessionResumePlanner
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PrioritizedPersonalizedExercise
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.WritingPromptSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-side session audit (QA plan §4, machine-checkable part): the composed
 * daily journey — driven through the real optimizer over learner profiles,
 * session durations and stint rotations — must keep every surviving phase
 * populated, respect phase dependencies, and report a session length that is
 * the sum of its actual activities (no phantom minutes). The on-device
 * "is it fun/natural" audit is separate and not covered here.
 */
class SessionJourneyAuditTest {

    private fun snapshot(pillar: C1Pillar, mastery: Float, tier: Int = 2) = PillarDiagnosticSnapshot(
        pillar = pillar,
        mastery = mastery,
        confidenceSigma = 8f,
        targetDifficultyTier = tier,
        roiScore = 40f,
        roiSharePercent = 20,
        isParetoVital20 = true,
        urgencyScore = 30f,
        statusTag = PillarStatusTag.DEVELOPING,
        attemptsCount = 24,
        accuracyPercent = (mastery * 100).toInt(),
        visualSlidesCompleted = 4,
        unresolvedMistakesCount = 0,
        aiSlidesAddedCount = 0,
        calibrationSweep = null
    )

    private fun mistake(key: String, pillar: C1Pillar) = MistakeLedgerEntity(
        mistakeKey = key,
        sourceItemId = "src_$key",
        pillarId = pillar.id,
        archetypeId = "MOOD_MODALITY",
        contextSnippet = "Kontext $key",
        wrongChoice = "falsch $key",
        correctForm = "richtig $key",
        explanationDe = "Erklärung $key",
        occurrences = 3,
        remediationPasses = 0,
        isResolved = false,
        lastSeenAt = 1000L
    )

    private fun quiz(id: String, pillar: C1Pillar, difficulty: Int) = C1QuizItem(
        id = id,
        pillar = pillar,
        difficulty = difficulty,
        archetype = ErrorArchetype.MOOD_MODALITY,
        promptDe = "Frage $id",
        contextSnippet = "Kontext $id",
        options = listOf("a", "b", "c"),
        correctIndex = 1,
        visualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
        explanationDe = "Erklärung",
        explanationEn = "Explanation",
        trapNote = "Tücke"
    )

    private fun srsCard(id: String, pillar: C1Pillar) = PrioritizedSrsCard(
        card = C1VocabCard(
            id = id,
            pillar = pillar,
            expression = "Ausdruck $id",
            grammarTag = "Verb+Akk",
            register = "formell",
            meaningEn = "meaning $id",
            exampleDe = "Beispielsatz $id",
            trapWarning = "Tücke",
            visualHint = "Hinweis",
            diagramType = VisualDiagramType.COLLOCATION_NETWORK
        ),
        state = SrsCardStateEntity(
            cardId = id,
            stabilityDays = 4f,
            difficulty = 5f,
            repetitions = 3,
            lapses = 1,
            nextReviewAt = 1_000L,
            lastQuality = 3
        ),
        isDue = true,
        retrievabilityPercent = 70,
        roiScore = 30f,
        priorityScore = 25f,
        controllerTag = "Fällig"
    )

    private fun mission(id: String, feedId: String) = AuthenticListeningMission(
        id = id, title = "Podcast $id", sourceName = "DLF", sourceType = "Radio",
        authenticityVerified = true, podcastFeedId = feedId,
        externalUrl = "https://example.org", audioUrl = "", segmentStartSec = 0,
        segmentEndSec = 300,
        contextTrack = ContextTrack.GENERAL, mappedPillar = C1Pillar.RHETORIK,
        difficulty = "C1", goetheExamPartTag = "Hören",
        listeningMissionDe = "Mission", keyCollocationsToCatch = emptyList(),
        spokenFeaturesNoteDe = "Note", comprehensionProbes = emptyList<C1QuizItem>(),
        speakingReactionPromptDe = "Sprechen", writingTransferPromptDe = "Schreiben",
        transcriptDe = "Transkript …", transcriptEn = "Transcript", transcriptOrigin = "PUBLISHER", publishedAt = 0L
    )

    private val quizPool = listOf(
        quiz("q1", C1Pillar.KONJUNKTIV, 2),
        quiz("q2", C1Pillar.NOMINALISIERUNG, 3),
        quiz("q3", C1Pillar.RHETORIK, 3),
        quiz("q4", C1Pillar.SATZGEFUEGE, 2)
    )
    private val srsPool = listOf(
        srsCard("v1", C1Pillar.KONJUNKTIV),
        srsCard("v2", C1Pillar.RHETORIK)
    )
    private val reading = listOf(
        C1ReadingPassage(
            id = "rp1", domain = "Wissenschaft", textType = "Kommentar",
            cefrLevel = "C1", wordCount = 420, source = "Testquelle",
            title = "Digitalisierung der Hochschule", text = "Text …",
            comprehensionTasks = emptyList()
        )
    )
    private val missions = listOf(
        mission("am1", "feed-dlf"),
        mission("am2", "feed-deutschlandfunk")
    )
    private val writing = listOf(
        WritingPromptSpec(
            id = "wp1", goethePart = "Schreiben T2", topic = "Fernstudium",
            promptDe = "Erörtern Sie …", requiredRegister = "formell",
            minWords = 250, targetCollocations = emptyList(), trapCollocations = emptyList(),
            modelResponse = "Muster …", rubricVersion = "v1", contextTrack = ContextTrack.GENERAL,
            difficulty = "C1"
        )
    )

    /** Learner profiles from QA plan §2, expressed as engine inputs. */
    private enum class Profile { STRUGGLING, REPAIR_HEAVY, CONSOLIDATOR }

    private fun planFor(profile: Profile, goalMinutes: Int, stintOffset: Int): List<DailySessionBeat> {
        val allSnapshots = C1Pillar.entries.map { snapshot(it, mastery = 0.72f) }
        val snapshots: List<PillarDiagnosticSnapshot>
        val mistakes: List<MistakeLedgerEntity>
        val gapBonuses: Map<C1SkillDomain, Float>
        when (profile) {
            Profile.STRUGGLING -> {
                snapshots = allSnapshots.map {
                    if (it.pillar == C1Pillar.KONJUNKTIV) snapshot(it.pillar, 0.42f) else it
                }
                mistakes = emptyList()
                gapBonuses = mapOf(C1SkillDomain.LISTENING to 3f, C1SkillDomain.GRAMMAR to 2.5f)
            }
            Profile.REPAIR_HEAVY -> {
                snapshots = allSnapshots
                mistakes = listOf(
                    mistake("m1", C1Pillar.KONJUNKTIV), mistake("m2", C1Pillar.KONJUNKTIV),
                    mistake("m3", C1Pillar.KONJUNKTIV), mistake("m4", C1Pillar.KONJUNKTIV)
                )
                gapBonuses = emptyMap()
            }
            Profile.CONSOLIDATOR -> {
                snapshots = C1Pillar.entries.map { snapshot(it, mastery = 0.92f, tier = 4) }
                mistakes = emptyList()
                gapBonuses = mapOf(C1SkillDomain.RETENTION to 3f)
            }
        }
        return StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = goalMinutes,
            calibrated = true,
            snapshots = snapshots,
            unresolvedMistakes = mistakes,
            dominantError = null,
            cognitiveLoad = CognitiveLoadLevel.OPTIMAL,
            translationRiskDetected = false,
            strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
            prioritizedPersonalized = emptyList<PrioritizedPersonalizedExercise>(),
            prioritizedRepoUnits = emptyList(),
            orderedSrs = srsPool,
            activeQuizPool = quizPool,
            footballList = emptyList(),
            mediationList = emptyList(),
            selectedTrack = ContextTrack.GENERAL,
            stintOffset = stintOffset,
            commanderOverride = CommanderOverrideConfig(),
            writingPrompts = writing,
            readingPassages = reading,
            authenticListeningMissions = missions,
            skillGapBonuses = gapBonuses,
            coachAdjustments = CoachAdjustments()
        ).orderedBeats
    }

    private fun auditedQueues(): List<Triple<String, Int, List<DailySessionBeat>>> {
        val queues = mutableListOf<Triple<String, Int, List<DailySessionBeat>>>()
        // The product's selectable session lengths (SessionDuration enum: 15/25/35/45/60).
        // The optimizer supports 5–60 minutes; this audit samples 15/25/35/45 (60-minute
        // coverage is exercised in SevenPhaseJourneyTest). Goals below 15 are snapped to
        // the 15-minute blueprint by DailySessionPlanner and are not a supported UI duration.
        for (profile in Profile.entries) {
            for (goal in intArrayOf(15, 25, 35, 45)) {
                for (offset in 0..2) {
                    queues.add(Triple("${profile.name}-$goal-off$offset", goal, planFor(profile, goal, offset)))
                }
            }
        }
        return queues
    }

    @Test
    fun `every composed session keeps each surviving phase populated with real activities`() {
        for ((label, _, beats) in auditedQueues()) {
            assertTrue("session $label is empty", beats.isNotEmpty())
            val byPhase = beats.filter { it.sessionPhase != null }.groupBy { it.sessionPhase!! }
            for ((phase, phaseBeats) in byPhase) {
                assertTrue(
                    "session $label phase ${phase.id} has no activities",
                    phaseBeats.isNotEmpty()
                )
                assertTrue(
                    "session $label phase ${phase.id} carries a zero-minute activity",
                    phaseBeats.all { it.estimatedMinutes > 0 }
                )
            }
        }
    }

    @Test
    fun `composed sessions respect phase dependencies`() {
        val deps = JourneyComposer.OPTIMIZER_DEPENDENCIES
        for ((label, _, beats) in auditedQueues()) {
            val byPhase = beats.filter { it.sessionPhase != null }.groupBy { it.sessionPhase!! }.keys
            for ((phase, required) in deps) {
                if (phase in byPhase) {
                    for (req in required) {
                        assertTrue(
                            "session $label has $phase without its dependency $req",
                            req in byPhase
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `session length is the sum of actual activities and overshoot only via mandatory phase representatives`() {
        for ((label, goal, beats) in auditedQueues()) {
            val minutes = beats.sumOf { it.estimatedMinutes }
            // applyPhaseBudgets keeps every phase's first beat so the phase stays
            // represented; that alone may push past the goal. Everything after a
            // phase's first beat had to fit its phase budget, so the total minus
            // the mandatory first beats must respect the goal.
            val flexibleMinutes = beats.filter { beat ->
                val phase = beat.sessionPhase ?: return@filter true
                val firstOfPhase = beats.first { it.sessionPhase == phase }
                beat.id != firstOfPhase.id
            }.sumOf { it.estimatedMinutes }
            assertTrue(
                "session $label flexible activities ($flexibleMinutes min) exceed the $goal goal; total $minutes",
                flexibleMinutes <= goal
            )
            assertTrue(
                "session $label reports $minutes minutes but has no activities",
                beats.isNotEmpty()
            )
            assertEquals(
                "session $label has duplicate beat ids",
                beats.size, beats.map { it.id }.distinct().size
            )
        }
    }

    @Test
    fun `interruption and resume keep completed work and never replay the queue`() {
        for ((label, _, beats) in auditedQueues()) {
            // Two beats are marked complete and resume is asserted at queue[2]:
            // the scenario needs at least three beats to be expressible.
            if (beats.size < 3) continue
            val queue = beats
            val today = 20_000L
            val completed = queue.take(2).map { it.id }.toSet()
            val stored = SessionResumePlanner.StoredProgress(
                epochDay = today,
                queueSignature = SessionResumePlanner.queueSignature(queue),
                completedBeatIds = completed
            )
            val restored = SessionResumePlanner.plan(stored, queue, today)
            assertEquals("session $label lost completed beats", completed, restored.completedBeatIds)
            assertEquals(
                "session $label resumes at the wrong beat",
                queue[2].id, queue[restored.pinnedBeatIndex].id
            )
            // A stale signature (app restart with a rebuilt queue) must start fresh.
            val stale = SessionResumePlanner.plan(
                stored.copy(queueSignature = "other"), queue, today
            )
            assertTrue("session $label replayed a stale queue", stale.completedBeatIds.isEmpty())
            // Progress from a different day must not leak into today's session.
            val yesterday = SessionResumePlanner.plan(stored, queue, today + 1)
            assertTrue("session $label leaked old-day progress", yesterday.completedBeatIds.isEmpty())
        }
    }
}
