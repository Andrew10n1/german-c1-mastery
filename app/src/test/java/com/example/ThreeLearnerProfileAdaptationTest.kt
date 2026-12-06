package com.example

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.CoachAdjustments
import com.example.domain.engine.CommanderOverrideConfig
import com.example.domain.engine.PillarDiagnosticSnapshot
import com.example.domain.engine.PillarStatusTag
import com.example.domain.engine.PrioritizedSrsCard
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PrioritizedPersonalizedExercise
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.WritingPromptSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The engine's core acceptance test: three learners with different weaknesses,
 * the same session duration and the same content library, must get three
 * meaningfully different, coherent session plans (MASTER-SPEC §7.8+).
 */
class ThreeLearnerProfileAdaptationTest {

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

    // Shared library: the same content pool for every profile.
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
            cefrLevel = "C1", wordCount = 420, source = "Süddeutsche Zeitung",
            title = "Digitalisierung der Hochschule", text = "Text …",
            comprehensionTasks = emptyList()
        )
    )
    private val writing = listOf(
        WritingPromptSpec(
            id = "wp1", goethePart = "Schreiben T2", topic = "Fernstudium",
            promptDe = "Erörtern Sie …", requiredRegister = "formell",
            minWords = 250, targetCollocations = emptyList(), trapCollocations = emptyList(),
            modelResponse = "Muster …", rubricVersion = "v1", contextTrack = com.example.domain.model.ContextTrack.GENERAL,
            difficulty = "C1"
        )
    )

    private fun planFor(
        snapshots: List<PillarDiagnosticSnapshot>,
        mistakes: List<MistakeLedgerEntity>,
        gapBonuses: Map<C1SkillDomain, Float>
    ) = StintSequenceOptimizer.buildOptimalStint(
        dailyGoalMinutes = 30,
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
        selectedTrack = com.example.domain.model.ContextTrack.GENERAL,
        stintOffset = 0,
        commanderOverride = CommanderOverrideConfig(),
        writingPrompts = writing,
        readingPassages = reading,
        skillGapBonuses = gapBonuses,
        coachAdjustments = CoachAdjustments()
    )

    // Three learners, one library, 30 minutes each.
    private val allSnapshots = C1Pillar.entries.map { snapshot(it, mastery = 0.72f) }

    private val listenerWeak = planFor(
        snapshots = allSnapshots.map {
            if (it.pillar == C1Pillar.KONJUNKTIV) snapshot(it.pillar, 0.42f) else it
        },
        mistakes = emptyList(),
        gapBonuses = mapOf(C1SkillDomain.LISTENING to 3f, C1SkillDomain.GRAMMAR to 2.5f)
    )

    private val repairHeavy = planFor(
        snapshots = allSnapshots,
        mistakes = listOf(
            mistake("m1", C1Pillar.KONJUNKTIV), mistake("m2", C1Pillar.KONJUNKTIV),
            mistake("m3", C1Pillar.KONJUNKTIV), mistake("m4", C1Pillar.KONJUNKTIV)
        ),
        gapBonuses = emptyMap()
    )

    private val strongConsolidator = planFor(
        snapshots = C1Pillar.entries.map { snapshot(it, mastery = 0.92f, tier = 4) },
        mistakes = emptyList(),
        gapBonuses = mapOf(C1SkillDomain.RETENTION to 3f)
    )

    @Test fun `every profile gets a non-empty plan that fits its 30 minutes`() {
        listOf(listenerWeak, repairHeavy, strongConsolidator).forEachIndexed { i, plan ->
            assertTrue("profile $i plan empty", plan.orderedBeats.isNotEmpty())
            val minutes = plan.orderedBeats.sumOf { it.estimatedMinutes }
            assertTrue("profile $i plan overruns goal: $minutes", minutes <= 30)
        }
    }

    @Test fun `each plan is coherent - unique beat ids and ordered sectors`() {
        listOf(listenerWeak, repairHeavy, strongConsolidator).forEachIndexed { i, plan ->
            val beats = plan.orderedBeats
            assertEquals("profile $i duplicate beat ids", beats.size, beats.map { it.id }.distinct().size)
            val sectors = beats.map { it.sectorNumber }
            assertTrue("profile $i sectors not ascending", sectors.zipWithNext().all { (a, b) -> a <= b })
        }
    }

    @Test fun `the repair learner gets the mistake-repair probe first`() {
        val first = repairHeavy.orderedBeats.first()
        assertTrue(
            "expected repair probe, got ${first.beatType} / ${first.title}",
            first.title.contains("Reparatur")
        )
    }

    @Test fun `the three profiles get meaningfully different sessions`() {
        val a = listenerWeak.orderedBeats.map { it.beatType to it.targetPillar }
        val b = repairHeavy.orderedBeats.map { it.beatType to it.targetPillar }
        val c = strongConsolidator.orderedBeats.map { it.beatType to it.targetPillar }
        assertNotEquals("weak-listener and repair plans identical", a, b)
        assertNotEquals("repair and consolidator plans identical", b, c)
        val firsts = setOf(
            listenerWeak.orderedBeats.first().id,
            repairHeavy.orderedBeats.first().id,
            strongConsolidator.orderedBeats.first().id
        )
        assertTrue("all three profiles start identically", firsts.size >= 2)
    }
}
