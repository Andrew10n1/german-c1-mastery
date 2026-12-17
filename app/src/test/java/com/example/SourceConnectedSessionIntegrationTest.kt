package com.example

import com.example.domain.engine.*
import com.example.domain.model.*
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.SrsCardStateEntity
import java.io.File
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/**
 * Task 2 integration tests: the ordinary daily session must be truthfully
 * source-connected. The selected anchor is retained, genuinely derived beats
 * carry source provenance, interests influence eligible source selection
 * without bypassing trust or measured need, and phase gaps are explicit.
 */
class SourceConnectedSessionIntegrationTest {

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
        wordCount = 420, source = source, title = title, text = "Ausführlicher Text zu $title mit genügend Inhalt für eine C1-Lektüre und Verstehen." ,
        comprehensionTasks = listOf(
            ReadingComprehensionTask("MC", "Was ist die Hauptaussage?", listOf("A", "B", "C", "D"), 0, "Erklärung")
        )
    )

    private fun mistake(id: String) = MistakeLedgerEntity(
        mistakeKey = id, sourceItemId = "item", pillarId = C1Pillar.KONJUNKTIV.id,
        archetypeId = "MOOD_MODALITY", contextSnippet = "Kontext", wrongChoice = "falsch",
        correctForm = "richtig", explanationDe = "Erklärung", occurrences = 2,
        remediationPasses = 0, isResolved = false, lastSeenAt = 1L
    )

    private fun listening(id: String, title: String, verified: Boolean = true, feedId: String = "feed") =
        AuthenticListeningMission(
            id = id, title = title, sourceName = "DLF", sourceType = "Radio",
            authenticityVerified = verified, podcastFeedId = feedId,
            externalUrl = "https://example.org", audioUrl = "", segmentStartSec = 0,
            segmentEndSec = 300, contextTrack = ContextTrack.GENERAL,
            mappedPillar = C1Pillar.RHETORIK, difficulty = "C1", goetheExamPartTag = "Hören",
            listeningMissionDe = "Mission", keyCollocationsToCatch = emptyList(),
            spokenFeaturesNoteDe = "Note", comprehensionProbes = emptyList<C1QuizItem>(),
            speakingReactionPromptDe = "Sprechen", writingTransferPromptDe = "Schreiben",
            transcriptDe = "Echtes Transkript …", transcriptEn = "Real transcript",
            transcriptOrigin = "PUBLISHER", publishedAt = 0L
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
        selectedTrack: ContextTrack = ContextTrack.GENERAL,
        interests: Set<String> = emptySet(),
        reading: List<C1ReadingPassage> = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
        missions: List<AuthenticListeningMission> = emptyList(),
        mistakes: List<MistakeLedgerEntity> = emptyList(),
        quizPool: List<C1QuizItem> = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
        placed: PlacementEngine.PlacementResult? = null,
        srs: List<PrioritizedSrsCard> = emptyList(),
        repair: com.example.data.local.AdaptiveLearningTaskEntity? = null
    ) = StintSequenceOptimizer.buildOptimalStint(
        dailyGoalMinutes = goalMinutes,
        calibrated = placed?.calibrated ?: true,
        snapshots = placed?.placedPillars?.map { entry ->
            snapshot(entry.pillar, entry.masteryScore).copy(
                confidenceSigma = entry.confidenceSigma, targetDifficultyTier = entry.targetDifficultyTier
            )
        } ?: C1Pillar.entries.map { snapshot(it) },
        unresolvedMistakes = mistakes,
        dominantError = null,
        cognitiveLoad = CognitiveLoadLevel.OPTIMAL,
        translationRiskDetected = false,
        strategyMode = ControllerStrategyMode.BALANCED_GROWTH,
        prioritizedPersonalized = emptyList(),
        prioritizedRepoUnits = emptyList(),
        orderedSrs = srs,
        activeQuizPool = quizPool,
        footballList = emptyList(),
        mediationList = emptyList(),
        selectedTrack = selectedTrack,
        stintOffset = stintOffset,
        declaredInterestTopics = interests,
        readingPassages = reading,
        authenticListeningMissions = missions,
        adaptiveTask = repair,
        remediationPlan = repair?.let(com.example.domain.engine.AdaptiveRemediationPlanner::toPlan),
        coachAdjustments = CoachAdjustments()
    )

    @Test fun aReviewedRepairIsTheExactNextBeatAndUnreviewedDecoysCannotSubstituteForIt() {
        val skill = com.example.domain.model.C1SkillDomain.PRAGMATICS
        val task = com.example.data.local.AdaptiveLearningTaskEntity(
            taskId = "text-review-fixture", planId = "fixture-plan", skillId = skill.id,
            targetPillarId = C1Pillar.RHETORIK.id, evidenceCount = 2,
            evidenceSummaryDe = "Zwei beobachtete Entscheidungen zum Gesprächsregister", objectiveDe = "Register wählen",
            scaffoldingLevel = 1, taskConstraintDe = "", successCriteriaDe = "", minimumScorePercent = 70,
            maxAttempts = 3, retryRuleDe = "", delayedTransferTaskDe = "", transferDelayHours = 24,
            interventionType = com.example.domain.model.AdaptiveInterventionType.CONTRASTIVE_REPAIR.name,
            stage = com.example.domain.engine.ADAPTIVE_STAGE_REMEDIATE, cycleNumber = 1, attemptedCount = 0,
            correctCount = 0, dueAt = 0L, status = com.example.domain.engine.ADAPTIVE_TASK_PENDING,
            sourceResourceTitle = null, sourceResourceUrl = null, sourceResourceSummary = null, createdAt = 0L, updatedAt = 0L
        )
        val candidate = quiz("reviewed-text-fixture", C1Pillar.RHETORIK).copy(
            remediationTaskId = task.taskId, remediationStage = task.stage, remediationCycle = task.cycleNumber,
            assessedSkillId = skill.id,
            repairReview = com.example.domain.model.RepairProbeReview("fixture/review-r1", com.example.domain.model.RepairProbeOperation.MEETING_REGISTER)
        )
        val decoy = candidate.copy(id = "unreviewed-decoy", repairReview = null)
        // Neither a source URL nor an explicit text-operation review is permission to score listening.
        val listening = task.copy(skillId = C1SkillDomain.LISTENING.id)
        val provenanceOnly = decoy.copy(assessedSkillId = listening.skillId,
            sourceResourceTitle = "Fixture recording", sourceResourceUrl = "https://example.org/fixture")
        assertTrue(ReviewedDailyRepair.select(listening, listOf(provenanceOnly)).isEmpty())
        assertTrue(!ReviewedDailyRepair.isEligible(provenanceOnly.copy(repairReview = candidate.repairReview)))
        val questions = (1..3).map { i -> candidate.copy(id = "reviewed-text-fixture-$i", promptDe = "Fixture context $i") }
        for (n in 0..2) {
            assertTrue(ReviewedDailyRepair.select(task, listOf(decoy) + questions.take(n)).isEmpty())
            val fallback = plan(quizPool = listOf(decoy) + questions.take(n), repair = task).availableBeats
                .first { it.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST && it.adaptiveTask?.taskId == task.taskId }
            assertTrue(fallback.quizProbes.isEmpty())
            assertTrue(fallback.title.contains("nicht verfügbar"))
            assertEquals("Geprüfte Übung nicht verfügbar", com.example.ui.screens.SessionStepTitles.coverRail(listOf(fallback)).single())
        }
        assertTrue(ReviewedDailyRepair.select(task, listOf(questions[0], questions[1], questions[1].copy(id = "duplicate-wording"))).isEmpty())
        val routed = plan(quizPool = listOf(decoy) + questions, repair = task).orderedBeats.first()
        assertEquals(questions.map { it.id }, routed.quizProbes.map { it.id })
        assertEquals(skill, routed.primarySkill())
        assertEquals(questions.map { it.id }, com.example.ui.screens.reviewedRepairQuestions(routed).map { it.id })
        assertTrue(!com.example.ui.screens.showGenericContinue(routed, false))
        assertTrue(!routed.offersCurriculumModule)
        assertTrue(!com.example.ui.screens.SessionStepTitles.isUnavailableRepair(routed))
        assertTrue(com.example.ui.screens.SessionStepTitles.coverRail(listOf(routed)).single().startsWith("Kurz testen"))
        val next = questions.map { it.copy(id = "next-${it.id}", remediationCycle = 2) }
        assertEquals(next.map { it.id }, plan(quizPool = listOf(decoy) + questions + next, repair = task.copy(cycleNumber = 2))
            .orderedBeats.first().quizProbes.map { it.id })
    }

    @Test
    fun `selected source is retained as anchor through the composed session`() {
        val result = plan(reading = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")))
        assertTrue("A session with reading content must be composed", result.orderedBeats.isNotEmpty())
        assertEquals("rp_tech", result.anchorId)
        assertTrue(
            "Every beat carries the session anchor",
            result.orderedBeats.all { it.sessionAnchorId == "rp_tech" }
        )
    }

    @Test
    fun `linked activities carry genuine source provenance while unrelated beats do not`() {
        val result = plan(reading = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")))
        val linked = result.orderedBeats.filter { it.sourceLinkedAnchorId != null }
        assertTrue("The reading beat derived from the anchor must be source-linked", linked.isNotEmpty())
        linked.forEach { beat ->
            assertEquals("rp_tech", beat.sourceLinkedAnchorId)
            assertNotNull("Source-linked beats must retain their source title", beat.sourceProvenanceDe)
            assertEquals("KI in der Medizin", beat.sourceProvenanceDe)
        }
        // Any claimed provenance must be backed by actual source content in the
        // beat (reading/listening/media/unit or an anchored production prompt).
        // The source-grounded Discover beat legitimately qualifies via its prompt.
        result.orderedBeats.forEach { beat ->
            if (beat.sourceLinkedAnchorId != null) {
                assertNotNull(
                    "${beat.id} claims provenance without source content",
                    com.example.domain.engine.SourceLinkage.sourceIdOf(beat)
                )
                assertEquals("rp_tech", beat.sourceLinkedAnchorId)
            }
        }
        assertEquals(
            "Reported linked ids must match the beats",
            linked.map { it.id }.toSet(),
            result.sourceLinkedBeatIds
        )
    }

    @Test
    fun `declared interests influence which eligible source becomes the anchor`() {
        val tech = passage("rp_tech", "Kuenstliche Intelligenz in der Medizin", "Technologie")
        val culture = passage("rp_culture", "Die Kunst der Renaissance", "Kultur")
        val techInterests = plan(interests = setOf("Technologie"), reading = listOf(tech, culture))
        val cultureInterests = plan(interests = setOf("Kultur"), reading = listOf(tech, culture))
        assertEquals("Technology interest should select the technology source", "rp_tech", techInterests.anchorId)
        assertEquals("Culture interest should select the culture source", "rp_culture", cultureInterests.anchorId)
    }

    @Test
    fun `matched eligible originals change material without changing assessed priorities or session structure`() {
        val asset = listOf(File("src/main/assets/lesen/lesetexte.json"), File("app/src/main/assets/lesen/lesetexte.json"))
            .first { it.isFile }
        val texts = JSONObject(asset.readText()).getJSONArray("texts")
        fun original(id: String, domain: String): C1ReadingPassage {
            val row = (0 until texts.length()).map { texts.getJSONObject(it) }.single { it.getString("id") == id }
            val paragraphs = row.getJSONArray("paragraphs")
            // Match excerpt sizes and exercise types so only source selection varies, not workload.
            val body = (0 until paragraphs.length()).joinToString(" ") { paragraphs.getString(it) }
                .trim().split(Regex("\\s+")).take(300).joinToString(" ")
            val title = row.getString("title")
            return passage(id, title, row.getJSONObject("source").getString("publisher")).copy(
                domain = domain, text = body, wordCount = 300
            )
        }
        val sourceA = original("einstein_relativitaet", "Relativität")
        val sourceB = original("benjamin_kunstwerk", "Reproduzierbarkeit")
        val reading = listOf(sourceA, sourceB)
        assertEquals(reading, ContentTrustGate.gate(reading, emptyList()).passedReading)
        val answers = C1Pillar.entries.flatMap { pillar ->
            (1..2).map { tier -> PlacementEngine.PlacementAnswer("${pillar.id}_$tier", pillar, tier, tier == 1) }
        }
        val placementBefore = PlacementEngine.score(answers)
        assertTrue(placementBefore.calibrated)
        val mistakes = listOf(mistake("m1"), mistake("m2"))
        fun srsCard(id: String, due: Boolean) = PrioritizedSrsCard(
            card = C1VocabCard(
                id = id, pillar = C1Pillar.KONJUNKTIV, expression = "x", grammarTag = "g", register = "r",
                meaningEn = "m", exampleDe = "e", trapWarning = "t", visualHint = "v",
                diagramType = VisualDiagramType.COLLOCATION_NETWORK
            ),
            state = SrsCardStateEntity(id, 4f, 5f, 3, 1, 1_000L, 3),
            isDue = due, roiScore = 1f, priorityScore = if (due) 2f else 1f, controllerTag = "t"
        )
        val reviews = listOf(srsCard("due", true), srsCard("later", false))
        val a = plan(goalMinutes = 60, interests = setOf("Relativität"), reading = reading, mistakes = mistakes, placed = placementBefore, srs = reviews)
        val b = plan(goalMinutes = 60, interests = setOf("Reproduzierbarkeit"), reading = reading, mistakes = mistakes, placed = placementBefore, srs = reviews)
        val planA = requireNotNull(a.sessionPlan)
        val planB = requireNotNull(b.sessionPlan)
        assertEquals(sourceA.id, a.anchorId)
        assertEquals(sourceB.id, b.anchorId)
        assertEquals(placementBefore, PlacementEngine.score(answers))
        assertEquals(planA.primarySkill, planB.primarySkill)
        assertEquals(planA.secondarySkill, planB.secondarySkill)
        assertEquals(planA.profile, planB.profile)
        assertEquals(planA.duration, planB.duration)
        assertEquals(planA.totalMinutes, planB.totalMinutes)
        assertEquals(planA.phases.map { it.phase to it.minutes }, planB.phases.map { it.phase to it.minutes })
        assertEquals(listOf("due"), planA.reviewItemIds)
        assertEquals(planA.reviewItemIds, planB.reviewItemIds)
        assertEquals(a.orderedBeats.map { it.beatType to it.sessionPhase }, b.orderedBeats.map { it.beatType to it.sessionPhase })
        assertEquals(a.orderedBeats.map { it.estimatedMinutes to it.playableDurationSeconds }, b.orderedBeats.map { it.estimatedMinutes to it.playableDurationSeconds })
        assertEquals(a.orderedBeats.map { it.targetPillar to it.adaptation }, b.orderedBeats.map { it.targetPillar to it.adaptation })
        assertEquals(a.orderedBeats.map { beat -> beat.quizProbes.map { it.difficulty } }, b.orderedBeats.map { beat -> beat.quizProbes.map { it.difficulty } })
        assertEquals(a.orderedBeats.flatMap { it.srsCards }.map { it.card.id to it.isDue }, b.orderedBeats.flatMap { it.srsCards }.map { it.card.id to it.isDue })
    }

    @Test
    fun `interests do not bypass trust gating or learning priority`() {
        val unverified = listening("untrusted", "KI Technologie", verified = false)
        val verified = listening("trusted", "Alltag", verified = true)
        val result = plan(
            interests = setOf("Technologie"),
            missions = listOf(unverified, verified),
            mistakes = listOf(mistake("m1"))
        )
        // The unverified mission must never reach the session regardless of interests.
        assertTrue(
            "Unverified source must not enter the session",
            result.orderedBeats.none { it.authenticListeningMission?.id == "untrusted" }
        )
        // A repair-driven session still exists (learning need preserved).
        assertTrue("Repair session must still compose beats", result.orderedBeats.isNotEmpty())
    }

    @Test
    fun `phase coverage is explicit and no filler beats are added`() {
        val result = plan(goalMinutes = 35, reading = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")))
        val covered = result.orderedBeats.mapNotNull { it.sessionPhase }.toSet()
        assertEquals("Covered phases must be reported", covered, result.coveredPhases)
        assertEquals(
            "Omitted phases must be the exact complement",
            SessionPhase.LOOP.toSet() - covered,
            result.omittedPhases
        )
        // Every beat must be a genuine activity type with real content, never filler.
        result.orderedBeats.forEach { beat ->
            assertNotNull("Beat must have a real activity type", beat.beatType)
            assertTrue("Beat must have a nonzero estimated duration", beat.estimatedMinutes > 0)
        }
    }

    @Test
    fun `short sessions remain intentionally composed with explicit omissions`() {
        val short = plan(goalMinutes = 15, reading = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")))
        assertTrue("Short session must still compose beats", short.orderedBeats.isNotEmpty())
        assertTrue(
            "Short session must explicitly report phase omissions",
            short.omittedPhases.isNotEmpty() || short.coveredPhases == SessionPhase.LOOP.toSet()
        )
    }

    @Test
    fun `learner evidence changes a subsequent session decision`() {
        val reading = listOf(passage("rp_tech", "KI in der Medizin", "Technologie"))
        val withoutMistakes = plan(reading = reading)
        val withMistakes = plan(
            reading = reading,
            mistakes = listOf(mistake("m1"), mistake("m2"))
        )
        // The mistake-driven REPAIR beat (id prefix beat_probe_repair) must
        // appear only when evidence exists; a generic calibration probe may
        // exist otherwise.
        val withoutRepair = withoutMistakes.orderedBeats.any { it.id.startsWith("beat_probe_repair") }
        val withRepair = withMistakes.orderedBeats.any { it.id.startsWith("beat_probe_repair") }
        assertFalse("No repair beat without mistake evidence", withoutRepair)
        assertTrue("Repair beat must appear with recurring mistake evidence", withRepair)
    }

    @Test
    fun `source linkage helper never fabricates a link from topic alone`() {
        val beat = DailySessionBeat(
            id = "b", sectorNumber = 1, beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
            title = "Sprechen", controllerReason = "test", estimatedMinutes = 3,
            targetPillar = C1Pillar.RHETORIK
        )
        assertNull("A beat without source content must not claim a source", SourceLinkage.sourceIdOf(beat))
        assertFalse("A beat without source content must not be linked", SourceLinkage.isLinkedTo(beat, "rp_tech"))
    }

    @Test
    fun `all configured context tracks survive session composition`() {
        ContextTrack.entries.forEach { track ->
            val result = plan(
                selectedTrack = track,
                interests = setOf(track.titleDe),
                reading = listOf(passage("rp_" + track.id.lowercase(), track.titleDe, track.shortLabel))
            )
            assertTrue("A playable session must compose for " + track.id, result.orderedBeats.isNotEmpty())
            assertTrue(
                "Every composed beat must retain the selected source anchor for " + track.id,
                result.orderedBeats.all { it.sessionAnchorId == result.anchorId }
            )
            assertEquals(
                "The source anchor must stay tied to the selected context " + track.id,
                "rp_" + track.id.lowercase(),
                result.anchorId
            )
        }
    }

    @Test
    fun `listening beat uses the same mission the interest ranking selected for Discover`() {
        // Both missions need a vetted audio host: ContentTrustGate drops
        // missions whose audioUrl is untrusted and whose feedId is not a
        // registered feed (the helper's "" / "feed" defaults fail the gate).
        val trustedAudioUrl = "https://podcast-mp3.dradio.de/podcast.mp3"
        // m_klima is lesson-eligible: verified, >=80-word transcript containing
        // both collocation terms, one comprehension probe, production prompt
        // (AuthenticLessonEngine.eligibleMissions criteria).
        val eligible = listening("m_klima", "Klima und Energie").copy(
            audioUrl = trustedAudioUrl,
            transcriptDe = "Klimaschutz und Energiewende prägen die Debatte. ".repeat(20),
            keyCollocationsToCatch = listOf("Energiewende", "Klimaschutz"),
            comprehensionProbes = listOf(quiz("q-probe", C1Pillar.RHETORIK)),
        )
        // m_tech matches the declared interest but is NOT lesson-eligible
        // (short transcript, no probes/collocations), so it must not win the
        // listening beat when an eligible mission exists.
        val techOnly = listening("m_tech", "Technologie und Zukunft")
            .copy(audioUrl = trustedAudioUrl)
        val result = plan(
            interests = setOf("Technologie"),
            reading = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
            missions = listOf(eligible, techOnly),
        )
        val listeningBeat = result.orderedBeats.firstOrNull {
            it.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION
        }
        assertNotNull("Session must contain an authentic listening beat", listeningBeat)
        assertEquals(
            "Listening beat must use the eligible mission, not the higher-interest ineligible one",
            "m_klima",
            listeningBeat?.authenticListeningMission?.id
        )
    }
}
