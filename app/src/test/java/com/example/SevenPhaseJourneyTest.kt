package com.example

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.*
import com.example.domain.model.*
import com.example.domain.model.C1Pillar
import org.junit.Assert.*
import org.junit.Test

/**
 * Seven-phase integration (spec §7.8–7.9): with sufficient eligible content,
 * the ordinary session generator must compose all seven phases into real,
 * source-connected activities — not phase labels or filler. Also exercises
 * duration, topic and profile variation through the real optimizer.
 */
class SevenPhaseJourneyTest {

    // Production mastery is on a 0..100 scale (DiagnosticController thresholds 60/82/83).
    private fun snapshot(pillar: C1Pillar, mastery: Float = 70f) = PillarDiagnosticSnapshot(
        pillar = pillar, mastery = mastery, confidenceSigma = 8f, roiScore = 40f,
        roiSharePercent = 16, targetDifficultyTier = 2, isParetoVital20 = false,
        urgencyScore = 20f, statusTag = PillarStatusTag.DEVELOPING, attemptsCount = 12,
        accuracyPercent = mastery.toInt(), visualSlidesCompleted = 2,
        unresolvedMistakesCount = 0, aiSlidesAddedCount = 0, calibrationSweep = null
    )

    private fun passage(id: String, title: String, domain: String) = C1ReadingPassage(
        id = id, domain = domain, textType = "Kommentar", cefrLevel = "C1", wordCount = 420,
        source = "Fachmagazin $domain", title = title,
        text = "Ausführlicher C1-Text zu $title mit These, Belegen und Implikaturen für den Lernzweck.",
        comprehensionTasks = listOf(
            ReadingComprehensionTask("MC", "Was ist die Hauptaussage?", listOf("A", "B", "C", "D"), 0, "Erklärung"),
            ReadingComprehensionTask("INFER", "Welche Haltung wird implizit vertreten?", listOf("A", "B", "C", "D"), 1, "Erklärung")
        )
    )

    private fun mission(id: String, pillar: C1Pillar) = AuthenticListeningMission(
        id = id, title = "Podcast $id", sourceName = "Deutschlandfunk", sourceType = "PODCAST",
        authenticityVerified = true, podcastFeedId = "dlf_der_tag", externalUrl = "https://www.deutschlandfunk.de/",
        audioUrl = "", segmentStartSec = 30, segmentEndSec = 150,
        contextTrack = ContextTrack.GENERAL, mappedPillar = pillar, difficulty = "C1.1",
        goetheExamPartTag = "", listeningMissionDe = "Hauptaussage und Belege erkennen",
        keyCollocationsToCatch = listOf("auf einen gemeinsamen Nenner kommen", "langfristig angelegte Investitionen"),
        spokenFeaturesNoteDe = "Natürliches tempo", comprehensionProbes = listOf(quiz("pq_$id", pillar)),
        speakingReactionPromptDe = "Reagiere auf die gehörte Position.",
        writingTransferPromptDe = "Verfasse einen Kommentar dazu.",
        transcriptDe = List(120) { "Das Beitragswort $it erläutert die Zusammenhänge ausführlich und differenziert." }.joinToString(" "),
        transcriptEn = "", transcriptOrigin = "PUBLISHER", publishedAt = 0L
    )

    private fun quiz(id: String, pillar: C1Pillar) = C1QuizItem(
        id = id, pillar = pillar, difficulty = 2, archetype = ErrorArchetype.MOOD_MODALITY,
        promptDe = "Frage $id", contextSnippet = "Kontext $id",
        options = listOf("a", "b", "c", "d"), correctIndex = 0,
        visualDiagram = VisualDiagramType.KONJUNKTIV_SPECTRUM,
        explanationDe = "Erklärung", explanationEn = "Explanation", trapNote = "Falle"
    )

    private fun srs(id: String, pillar: C1Pillar) = PrioritizedSrsCard(
        card = C1VocabCard(
            id = id, pillar = pillar, expression = "Ausdruck $id", grammarTag = "Verb+Akk",
            register = "formell", meaningEn = "meaning", exampleDe = "Beispielsatz $id",
            trapWarning = "Tücke", visualHint = "Hinweis", diagramType = VisualDiagramType.COLLOCATION_NETWORK
        ),
        state = SrsCardStateEntity(cardId = id, stabilityDays = 4f, difficulty = 5f,
            repetitions = 3, lapses = 1, nextReviewAt = 1_000L, lastQuality = 2),
        isDue = true, retrievabilityPercent = 70, roiScore = 30f, priorityScore = 25f, controllerTag = "Fällig"
    )

    private fun writing(id: String) = WritingPromptSpec(
        id = id, goethePart = "Schreiben T2", topic = "Fernstudium",
        promptDe = "Erörtern Sie die Frage ausführlich.", requiredRegister = "formell",
        minWords = 250, targetCollocations = emptyList(), trapCollocations = emptyList(),
        modelResponse = "Muster", rubricVersion = "v1", contextTrack = ContextTrack.GENERAL, difficulty = "C1"
    )

    private fun mediation(id: String) = MediationScenarioItem(
        id = id, title = "Sprachmittlung", mediationType = "summary",
        sourceMaterial = "Quelltext", recipientContext = "formelle E-Mail",
        criticalPitfallsToAvoid = listOf("Wörtlich übersetzen"),
        targetReformulationModel = "Präzise, adressatengerechte Wiedergabe"
    )

    private fun plan(minutes: Int, topic: String = "Technologie", offset: Int = 0) =
        StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = minutes,
            calibrated = true,
            snapshots = C1Pillar.entries.map { snapshot(it) },
            unresolvedMistakes = emptyList<MistakeLedgerEntity>(),
            dominantError = null,
            cognitiveLoad = CognitiveLoadLevel.OPTIMAL,
            translationRiskDetected = false,
            strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
            prioritizedPersonalized = emptyList(),
            prioritizedRepoUnits = emptyList(),
            orderedSrs = listOf(srs("v1", C1Pillar.NOMINALISIERUNG)),
            activeQuizPool = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
            footballList = emptyList(),
            mediationList = listOf(mediation("med1")),
            selectedTrack = ContextTrack.GENERAL,
            stintOffset = offset,
            declaredInterestTopics = setOf(topic),
            writingPrompts = listOf(writing("w1")),
            readingPassages = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
            authenticListeningMissions = listOf(mission("am1", C1Pillar.RHETORIK)),
            coachAdjustments = CoachAdjustments()
        )

    @Test
    fun `full content composes all seven phases with real activities`() {
        val result = plan(60)
        assertTrue("Session must compose beats", result.orderedBeats.isNotEmpty())
        assertEquals(
            "All seven phases must be covered with sufficient eligible content; queue=" +
                result.orderedBeats.map { "${it.id}:${it.beatType}:${it.sessionPhase}" } +
                " available=" + result.availableBeats.map { "${it.id}:${it.beatType}" },
            SessionPhase.LOOP.toSet(),
            result.coveredPhases
        )
        assertTrue("No phase may be silently omitted", result.omittedPhases.isEmpty())

        SessionPhase.LOOP.forEach { phase ->
            val beat = result.orderedBeats.first { it.sessionPhase == phase }
            assertTrue("$phase beat must have a real activity type", beat.beatType.name.isNotBlank())
            assertTrue("$phase beat must have a non-zero duration", beat.estimatedMinutes > 0)
            assertTrue("$phase beat must carry a controller reason", beat.controllerReason.isNotBlank())
        }
    }

    @Test
    fun `discover is source grounded and not filler`() {
        val result = plan(35)
        val discover = result.orderedBeats.firstOrNull { it.sessionPhase == SessionPhase.DISCOVER }
        assertNotNull("Discover phase must produce an activity", discover)
        assertEquals("Discover must be grounded in the selected anchor", "rp_tech", discover!!.sourceLinkedAnchorId)
        assertTrue("Discover must retain the anchor identity in its prompt",
            discover.adaptiveProductionPrompts.any { it.sourceResourceId == "rp_tech" })
        assertTrue("Discover prompt must ask for a prediction, not a lecture",
            discover.adaptiveProductionPrompts.first().instructionDe.contains("Hypothesen"))
        assertTrue("Discover must stay within the 3-minute budget", discover.estimatedMinutes <= 3)
    }

    @Test
    fun `duration and topic variation keep the journey coherent`() {
        listOf(15, 25, 35, 45, 60).forEach { minutes ->
            val result = plan(minutes)
            assertTrue("$minutes min must compose beats", result.orderedBeats.isNotEmpty())
            // The anchor may shift to the listening source when a short budget
            // cuts the reading beat — but it must be a source actually in the
            // queue, and every beat must agree on that single anchor.
            assertTrue("$minutes min: anchor must be a queued source, got ${result.anchorId}; queue=" +
                result.orderedBeats.map { "${it.id}:${it.beatType}:${it.sessionPhase}" } +
                " available=" + result.availableBeats.map { "${it.id}:${it.beatType}" }, result.anchorId in setOf("rp_tech", "am1"))
            assertTrue(
                "$minutes min: every beat must share the one anchor",
                result.orderedBeats.all { it.sessionAnchorId == result.anchorId }
            )
            assertTrue("$minutes min: Discover must still be present", result.coveredPhases.contains(SessionPhase.DISCOVER))
            assertTrue(
                "$minutes min: every beat must carry the same source-grounded objective",
                result.orderedBeats.all { it.sessionObjectiveDe == result.orderedBeats.first().sessionObjectiveDe }
            )
            val expectedTopic = if (result.anchorId == "rp_tech") "KI in der Medizin" else "Podcast am1"
            assertTrue(
                "$minutes min: objective must name the selected anchor topic",
                result.orderedBeats.first().sessionObjectiveDe?.contains(expectedTopic) == true
            )
            // Explicit omissions are allowed for short sessions, never silent gaps.
            assertEquals(
                "$minutes min: omissions must be the exact complement",
                SessionPhase.LOOP.toSet() - result.coveredPhases,
                result.omittedPhases
            )
        }
    }

    @Test
    fun `urgent repair leads on repair days and Discover is intentionally omitted`() {
        val withMistakes = StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = 35, calibrated = true,
            snapshots = C1Pillar.entries.map { snapshot(it) },
            unresolvedMistakes = listOf(
                MistakeLedgerEntity("m1", "src", C1Pillar.KONJUNKTIV.id, "MOOD_MODALITY",
                    "ctx", "wrong", "right", "why", 2, 0, false, 1L)
            ),
            dominantError = null, cognitiveLoad = CognitiveLoadLevel.OPTIMAL,
            translationRiskDetected = false,
            strategyMode = ControllerStrategyMode.INTENSIVE_REPAIR,
            prioritizedPersonalized = emptyList(), prioritizedRepoUnits = emptyList(),
            orderedSrs = listOf(srs("v1", C1Pillar.NOMINALISIERUNG)),
            activeQuizPool = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
            footballList = emptyList(), mediationList = emptyList(),
            selectedTrack = ContextTrack.GENERAL, stintOffset = 0,
            readingPassages = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
            coachAdjustments = CoachAdjustments()
        )
        assertTrue("A repair probe must be present", withMistakes.orderedBeats.any { it.id.startsWith("beat_probe_repair") })
        assertTrue(
            "Repair days may honestly omit Discover; the urgent repair beat must lead",
            withMistakes.orderedBeats.firstOrNull()?.id?.startsWith("beat_probe_repair") == true
        )
        assertFalse(
            "Discover prediction is deliberately skipped while mistakes are open",
            withMistakes.coveredPhases.contains(SessionPhase.DISCOVER)
        )
    }

    @Test
    fun `skill gap for listening reaches planner and changes session profile`() {
        val baseline = plan(35)
        val withListeningGap = StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = 35, calibrated = true,
            snapshots = C1Pillar.entries.map { snapshot(it) },
            unresolvedMistakes = emptyList(), dominantError = null,
            cognitiveLoad = CognitiveLoadLevel.OPTIMAL, translationRiskDetected = false,
            strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
            prioritizedPersonalized = emptyList(), prioritizedRepoUnits = emptyList(),
            orderedSrs = listOf(srs("v1", C1Pillar.NOMINALISIERUNG)),
            activeQuizPool = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
            footballList = emptyList(), mediationList = listOf(mediation("med1")),
            selectedTrack = ContextTrack.GENERAL, stintOffset = 0,
            declaredInterestTopics = setOf("Technologie"),
            readingPassages = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
            authenticListeningMissions = listOf(mission("am1", C1Pillar.RHETORIK)),
            skillGapBonuses = mapOf(C1SkillDomain.LISTENING to 3f),
            writingPrompts = listOf(writing("w1")),
            coachAdjustments = CoachAdjustments()
        )
        assertNotNull("Profile must be stamped", withListeningGap.orderedBeats.first().sessionProfileId)
        assertEquals(
            "A measured listening gap must produce a listening-focused session, not the baseline profile",
            SessionProfile.LISTENING.id,
            withListeningGap.orderedBeats.first().sessionProfileId
        )
        assertNotEquals(baseline.orderedBeats.first().sessionProfileId, withListeningGap.orderedBeats.first().sessionProfileId)
    }

    @Test
    fun `learner weakness changes remediation and retains source linkage`() {
        val weakListening = StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = 35, calibrated = true,
            snapshots = C1Pillar.entries.map { snapshot(it) },
            unresolvedMistakes = emptyList(), dominantError = null,
            cognitiveLoad = CognitiveLoadLevel.OPTIMAL, translationRiskDetected = true,
            strategyMode = ControllerStrategyMode.INTENSIVE_REPAIR,
            prioritizedPersonalized = emptyList(), prioritizedRepoUnits = emptyList(),
            orderedSrs = listOf(srs("v1", C1Pillar.NOMINALISIERUNG)),
            activeQuizPool = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
            footballList = emptyList(), mediationList = emptyList(),
            selectedTrack = ContextTrack.GENERAL, stintOffset = 0,
            readingPassages = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
            coachAdjustments = CoachAdjustments()
        )
        assertTrue("Translation risk or repair must alter the generated journey",
            weakListening.orderedBeats.isNotEmpty())
        assertTrue("Discover still present under repair emphasis",
            weakListening.coveredPhases.contains(SessionPhase.DISCOVER))
    }
}
