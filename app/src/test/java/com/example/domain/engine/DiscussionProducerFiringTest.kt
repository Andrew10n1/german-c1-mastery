package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1VocabCard
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ComprehensionProbe
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PrioritizedPersonalizedExercise
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.engine.PrioritizedSrsCard
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.RegisterAlternative
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.RepoUnitContent
import com.example.domain.model.SpeakerPersona
import com.example.domain.model.SpeechReductionPair
import com.example.domain.model.TranscriptTurn
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualSceneType
import com.example.domain.model.WritingPromptSpec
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
 * Rich set (G15, this file): goals {15,25,35,45,60} × offsets 0..2 × loads
 * {OPTIMAL, FATIGUED} = 30 sessions with the full rival pool, so the cut
 * (4–7) binds on EVPM and the discussion beat ranks below it on base EVPM
 * in every session; the guaranteed slot is the only way it can be selected,
 * and whether it survives the downstream budgets is what the println-only
 * select-rate test measures.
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
 * - SELECT rate, RICH (full-content) sessions — MEASURED by the rich
 *   fixture below (29 Nov 2026, W6a, G15), NOT asserted: the 30-session
 *   rich set (goals {15,25,35,45,60} × offsets 0..2 × loads
 *   {OPTIMAL, FATIGUED}) carries one personalised exercise, one repo unit
 *   (Pareto, 0 steps done, non-blank controlledPrompt), 3 SRS cards
 *   (retrievability 75), one media mission, one gate-passing authentic
 *   listening mission and one writing prompt, on top of the sparse
 *   fixture's probe + reading. Base EVPMs on availableBeats (OPTIMAL,
 *   mastery 0.75, from StintSequenceOptimizer source at HEAD a61460ff):
 *   probe 20.8, reading 20.0, listening 21.0, writing 22.0, personalised
 *   speaking 26.2, personalised listening 28.6, media 24.1, repo unit
 *   30.8, precision 25.5, SRS 18.08, discussion 17.8 — ten rivals above
 *   discussion against a cut of 4–7. Under FATIGUED the load multipliers
 *   apply at candidate construction (probe ×0.90 → 18.72, the lowest
 *   rival; reading/listening/writing carry no multiplier), so at least
 *   nine rivals stay above discussion in both loads. The rank-below-cut
 *   assertion below is therefore safe in both loads — but the SELECT rate
 *   itself is NOT asserted: the guaranteed slot can be defeated
 *   downstream by applyPhaseBudgets / JourneyComposer, so the rate is
 *   genuinely unknown until CI runs this fixture (see the println-only
 *   test). Earlier estimates in this comment (repo ~26.6, precision
 *   ~22.9) were low; the corrected values above leave the rank
 *   conclusion unchanged.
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
 * - RICH set (30 sessions): offer rate ___% (expected 100%) / select rate
 *   ___% (MEASURED, not asserted — see above) / rivals-above-cut per
 *   session ___ (expected >= cut in every session)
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

        // ---- G15 rich fixtures (29 Nov 2026, W6a) ----
        // One of each rival type, with values chosen so every rival's base
        // EVPM is computable from StintSequenceOptimizer source (see the file
        // header): personalised listening 28.6 / speaking 26.2 (track GENERAL
        // matches selectedTrack, nothing done yet, mastery 0.75), media 24.1
        // (fresh, track match), repo unit 30.8 + precision 25.5 (Pareto, 0
        // steps done, roiScore 50, non-blank controlledPrompt), SRS 18.08
        // (3 cards, retrievability 75, no lapses, not AI-generated), writing
        // 22.0, authentic listening 21.0, reading 20.0, probe 20.8.
        private fun richPersonalized() = PrioritizedPersonalizedExercise(
            exercise = PersonalizedExercise(
                id = "rich_pers_1",
                scenarioFamilyId = "rich_family",
                title = "Spontan reagieren im Teammeeting",
                skill = "SPONTANEOUS_SPEAKING",
                subskill = "Spontane Stellungnahme",
                context = "GENERAL",
                subRegister = "neutral",
                difficulty = "C1",
                visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
                learningObjective = "Auf eine unerwartete Frage im Meeting frei und präzise reagieren.",
                germanInput = "Die Deadline wurde um eine Woche vorgezogen. Was schlagen Sie vor?",
                audioRequirements = AudioDeliverySpec(
                    deliveryStyle = "Mehrsprecher-Dialog",
                    speakerCount = 2,
                    regionalVariety = "Standarddeutsch",
                    ttsDisclosure = "KI-Stimmen",
                    nativeAudioAsset = ""
                ),
                speakers = listOf(
                    SpeakerPersona(
                        name = "Leiterin", role = "Projektleitung",
                        personality = "sachlich", variety = "Standarddeutsch"
                    )
                ),
                transcriptTurns = listOf(
                    TranscriptTurn(
                        speaker = "Leiterin",
                        line = "Die Deadline wurde um eine Woche vorgezogen.",
                        cue = "Ankündigung"
                    )
                ),
                transcript = "Leiterin: Die Deadline wurde um eine Woche vorgezogen.",
                connectedSpeechReductions = listOf(
                    SpeechReductionPair(spoken = "hamwer", standard = "haben wir", note = "Reduktion im schnellen Sprechen")
                ),
                vocabulary = listOf("die Deadline", "vorziehen"),
                usefulExpressions = listOf("Wenn ich das richtig verstehe, …"),
                grammarPatterns = listOf("Konjunktiv II für Vorschläge"),
                comprehensionTasks = listOf(
                    ComprehensionProbe(
                        type = "COMPREHENSION",
                        question = "Was wurde vorgezogen?",
                        options = listOf("Die Deadline", "Das Meeting", "Das Budget"),
                        correctIndex = 0,
                        acceptableInterpretations = listOf("Die Deadline wurde vorgezogen.")
                    )
                ),
                speakingTask = "Reagiere spontan: Schlage eine Lösung vor und begründe sie in zwei Sätzen.",
                interactionTask = "Stelle eine Rückfrage zur neuen Deadline.",
                expectedResponseCharacteristics = listOf("Vorschlag", "Begründung"),
                understandableBaseline = UnderstandableBaseline(
                    userPhrase = "Ich denke, wir schaffen das.", verdict = "verständlich"
                ),
                acceptableAlternatives = listOf(
                    RegisterAlternative(
                        register = "neutral",
                        text = "Ich schlage vor, wir priorisieren die Kernaufgaben neu."
                    )
                ),
                errorClassifications = listOf("Register"),
                correctionGuidance = "Formuliere den Vorschlag mit Konjunktiv II.",
                transferTask = "Übertrage den Vorschlag auf ein anderes Meeting.",
                delayedRetrievalTarget = "Ich schlage vor, …",
                reviewSchedule = "SRS"
            ),
            familyTitle = "Teammeeting",
            priorityScore = 80f,
            blindListeningDone = false,
            spontaneousSpeakingDone = false,
            transferDone = false
        )

        private fun richRepoUnit() = PrioritizedRepoUnit(
            unit = RepoCurriculumUnit(
                id = "rich_unit_1",
                stage = 1,
                stageTitle = "Stufe 1",
                title = "Nominalisierung im Bericht",
                objectives = listOf("Nominalisierungen sicher bilden"),
                contexts = mapOf(ContextTrack.GENERAL to "Berichtswesen im Team"),
                prerequisites = emptyList(),
                mappedPillar = C1Pillar.NOMINALISIERUNG,
                content = RepoUnitContent(
                    reading = "Ausführlicher Lesetext zur Nominalisierung im Berichtswesen mit genügend Inhalt für eine C1-Lektüre.",
                    listening = "Hörtext zur Nominalisierung.",
                    expressions = listOf("zur Kenntnis nehmen"),
                    grammar = "Nominalisierung: Verb → Nomen.",
                    question = "Was ist Nominalisierung?",
                    options = listOf("Verb → Nomen", "Nomen → Verb", "Adjektiv → Verb", "Keine Umformung"),
                    correctOption = 0,
                    explanation = "Nominalisierung bildet aus Verben Nomen.",
                    controlledPrompt = "Formuliere den Satz mit einer Nominalisierung neu: Man muss den Bericht prüfen.",
                    controlledModel = "Die Prüfung des Berichts ist erforderlich.",
                    speaking = "Diskutiere Nominalisierungen im Bericht.",
                    interaction = "Frage nach der Nominalisierung.",
                    writing = "Schreibe einen kurzen Bericht mit Nominalisierungen.",
                    transfer = "Übertrage die Nominalisierung auf eine E-Mail.",
                    feedback = "Achte auf die korrekte Kasusendung."
                ),
                visualDeck = null,
                bookBridge = null,
                listeningEpisode = null
            ),
            masteryPercent = 40,
            roiScore = 50f,
            isParetoVital20 = true,
            targetDifficultyTier = 2,
            visualDone = false,
            puzzleDone = false,
            bookDone = false,
            situationDone = false,
            completedStepsCount = 0,
            statusBadge = "rich-fixture"
        )

        private fun richSrsCards(): List<PrioritizedSrsCard> = listOf("a", "b", "c").map { suffix ->
            PrioritizedSrsCard(
                card = C1VocabCard(
                    id = "rich_srs_$suffix",
                    pillar = C1Pillar.NOMEN_VERB,
                    expression = "zur Kenntnis nehmen",
                    grammarTag = "Nomen-Verb-Verbindung",
                    register = "formal",
                    meaningEn = "to take note of",
                    exampleDe = "Ich nehme Ihren Hinweis zur Kenntnis.",
                    trapWarning = "Nicht mit 'wissen' verwechseln.",
                    visualHint = "Notiz",
                    diagramType = VisualDiagramType.KONJUNKTIV_SPECTRUM
                ),
                state = null,
                isDue = true,
                retrievabilityPercent = 75,
                roiScore = 50f,
                priorityScore = 50f,
                controllerTag = "rich-fixture"
            )
        }

        private fun richMediaMission() = MediaImmersionMission(
            id = "rich_media_1",
            title = "Tagesschau: KI in der Medizin",
            sourceName = "Tagesschau",
            sourceType = "PODCAST_EPISODE",
            podcastFeedId = "tagesschau_100s",
            externalUrl = "https://www.tagesschau.de/",
            contextTrack = ContextTrack.GENERAL,
            mappedPillar = C1Pillar.SATZGEFUEGE,
            difficulty = "C1",
            goetheExamPartTag = "Hören Teil 2",
            listeningMissionDe = "Höre den Beitrag und notiere die Kernaussagen.",
            keyCollocationsToCatch = listOf("zur Kenntnis nehmen"),
            spokenFeaturesNoteDe = "Schnelles Sprechen, Reduktionen.",
            checkQuestionDe = "Was ist die Kernaussage?",
            checkOptions = listOf("A", "B", "C"),
            correctOptionIndex = 0,
            checkExplanationDe = "Die Kernaussage steht im ersten Satz.",
            activeReactionPromptDe = "Reagiere spontan auf den Beitrag.",
            sampleSovereignReactionDe = "Ich finde, …"
        )

        // Gate-passing by construction (ContentTrustGate): verified source,
        // audio on an allowlisted publisher host, PUBLISHER transcript that
        // is non-blank, segment end after start. The listening beat falls
        // back to the trust-gated pool even when the mission is not
        // lesson-eligible, so no eligibility assumption is needed here.
        private fun richListeningMission() = AuthenticListeningMission(
            id = "rich_listen_1",
            title = "Deutschlandfunk: KI in der Medizin",
            sourceName = "Deutschlandfunk",
            sourceType = "PODCAST_EPISODE",
            authenticityVerified = true,
            podcastFeedId = "",
            externalUrl = "https://www.deutschlandfunk.de/",
            audioUrl = "https://podcast-mp3.dradio.de/rich-fixture.mp3",
            segmentStartSec = 0,
            segmentEndSec = 120,
            contextTrack = ContextTrack.GENERAL,
            mappedPillar = C1Pillar.SATZGEFUEGE,
            difficulty = "C1",
            goetheExamPartTag = "Hören Teil 2",
            listeningMissionDe = "Höre den Beitrag und notiere die Kernaussagen.",
            keyCollocationsToCatch = listOf("zur Kenntnis nehmen"),
            spokenFeaturesNoteDe = "Schnelles Sprechen.",
            comprehensionProbes = listOf(quiz("rich_probe_1", C1Pillar.SATZGEFUEGE)),
            speakingReactionPromptDe = "Reagiere spontan auf den Beitrag.",
            writingTransferPromptDe = "Fasse den Beitrag schriftlich zusammen.",
            transcriptDe = "Ausführliches Transkript des Beitrags zur KI in der Medizin.",
            transcriptEn = "Transcript of the segment on AI in medicine.",
            transcriptOrigin = "PUBLISHER",
            publishedAt = 0L
        )

        private fun richWritingPrompt() = WritingPromptSpec(
            id = "rich_write_1",
            goethePart = "Schreiben Teil 1",
            topic = "KI in der Medizin",
            promptDe = "Nehmen Sie Stellung zur Frage, ob KI in der Medizin stärker reguliert werden sollte.",
            requiredRegister = "formal",
            minWords = 220,
            targetCollocations = listOf("zur Kenntnis nehmen"),
            trapCollocations = listOf("falsche Kollokation"),
            modelResponse = "Modellantwort zur KI in der Medizin.",
            rubricVersion = "v1",
            contextTrack = ContextTrack.GENERAL,
            difficulty = "C1"
        )

        /** The 30-session rich set (G15): goals × offsets × loads. */
        private val RICH_SESSION_SET: List<SessionCase> by lazy {
            val cases = mutableListOf<SessionCase>()
            for (goal in listOf(15, 25, 35, 45, 60)) {
                for (offset in 0..2) {
                    for (load in listOf(CognitiveLoadLevel.OPTIMAL, CognitiveLoadLevel.FATIGUED)) {
                        cases += SessionCase(
                            goalMinutes = goal,
                            stintOffset = offset,
                            completedTopicIds = emptySet(),
                            load = load,
                            plan = buildPlan(
                                goalMinutes = goal,
                                stintOffset = offset,
                                cognitiveLoad = load,
                                rich = true
                            )
                        )
                    }
                }
            }
            cases
        }

        /** The optimizer's top-N cut, mirrored here so the test can name it. */
        private fun targetSectorCount(goalMinutes: Int): Int = when {
            goalMinutes <= 8 -> 2
            goalMinutes <= 12 -> 3
            goalMinutes <= 18 -> 4
            goalMinutes <= 28 -> 5
            goalMinutes <= 38 -> 6
            else -> 7
        }

        private fun buildPlan(
            goalMinutes: Int = 35,
            stintOffset: Int = 0,
            completedDiscussionTopicIds: Set<String> = emptySet(),
            cognitiveLoad: CognitiveLoadLevel = CognitiveLoadLevel.OPTIMAL,
            strategyMode: ControllerStrategyMode = ControllerStrategyMode.BALANCED_GROWTH,
            mastery: Float = 0.75f,
            rich: Boolean = false
        ) = StintSequenceOptimizer.buildOptimalStint(
            dailyGoalMinutes = goalMinutes,
            calibrated = true,
            snapshots = C1Pillar.entries.map { snapshot(it, mastery) },
            unresolvedMistakes = emptyList<MistakeLedgerEntity>(),
            dominantError = null,
            cognitiveLoad = cognitiveLoad,
            translationRiskDetected = false,
            strategyMode = strategyMode,
            prioritizedPersonalized = if (rich) listOf(richPersonalized()) else emptyList(),
            prioritizedRepoUnits = if (rich) listOf(richRepoUnit()) else emptyList(),
            orderedSrs = if (rich) richSrsCards() else emptyList(),
            activeQuizPool = listOf(quiz("q1", C1Pillar.KONJUNKTIV)),
            footballList = emptyList(),
            mediationList = emptyList(),
            selectedTrack = ContextTrack.GENERAL,
            stintOffset = stintOffset,
            mediaMissions = if (rich) listOf(richMediaMission()) else emptyList(),
            declaredInterestTopics = emptySet(),
            authenticLessonBeats = emptyList(),
            readingPassages = listOf(passage("rp_tech", "KI in der Medizin", "Technologie")),
            authenticListeningMissions = if (rich) listOf(richListeningMission()) else emptyList(),
            writingPrompts = if (rich) listOf(richWritingPrompt()) else emptyList(),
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

    // ---- G15 rich set (29 Nov 2026, W6a) ----
    // The rich set is the case the sparse family cannot make: the cut binds
    // on EVPM, the discussion beat ranks below it on base EVPM, and only the
    // guaranteed slot can select it. Offer + rank-below-cut + stamp are
    // asserted; the SELECT rate is MEASURED via println and deliberately NOT
    // asserted — the guarantee can be defeated downstream
    // (applyPhaseBudgets / JourneyComposer), so the rate is genuinely
    // unknown until CI runs this fixture, and prejudging it would fake the
    // measurement (same convention as the 5-min test above).

    @Test
    fun `rich sessions offer the discussion beat in every session`() {
        val total = RICH_SESSION_SET.size
        val offered = RICH_SESSION_SET.count { isOffered(it.plan) }
        println("[DiscussionProducerFiring] RICH OFFER rate over $total sessions: ${rate(offered, total)}")
        assertEquals(
            "The producer adds its beat to the candidate pool unconditionally, so it must be offered in every rich session too",
            total, offered
        )
    }

    @Test
    fun `rich sessions rank the discussion beat below the top-N cut on base EVPM`() {
        // availableBeats carry the candidate-construction EVPMs (pre-adaptive
        // bonuses): ten rivals above discussion under OPTIMAL, at least nine
        // under FATIGUED (lowest rival: probe 20.8 × 0.90 = 18.72), against a
        // cut of 4–7. If this fails, the rich fixture is not rich — the
        // discussion beat would make the cut on EVPM alone and the test
        // below would measure the wrong thing.
        for (case in RICH_SESSION_SET) {
            val cut = targetSectorCount(case.goalMinutes)
            val discussion = case.plan.availableBeats.first { it.discussionTopic != null }
            val rivalsAbove = case.plan.availableBeats.count { it.evPerMinute > discussion.evPerMinute }
            println(
                "[DiscussionProducerFiring] RICH rank, goal=${case.goalMinutes} load=${case.load}: " +
                    "rivals above discussion=$rivalsAbove cut=$cut discussion=${discussion.evPerMinute}"
            )
            assertTrue(
                "Rich session (goal=${case.goalMinutes}, load=${case.load}) must rank the discussion beat " +
                    "below the top-$cut cut on base EVPM: $rivalsAbove rivals above it, cut is $cut",
                rivalsAbove >= cut
            )
        }
    }

    @Test
    fun `every selected rich discussion beat is stamped DISCUSSION_MAP`() {
        val selectedBeats = RICH_SESSION_SET.flatMap { it.plan.orderedBeats }.filter { it.discussionTopic != null }
        val offeredBeats = RICH_SESSION_SET.flatMap { it.plan.availableBeats }.filter { it.discussionTopic != null }
        assertTrue("The rich set must contain offered discussion beats at all", offeredBeats.isNotEmpty())
        assertTrue(
            "An offered-but-unselected rich discussion beat is still stamped DISCUSSION_MAP in the available list",
            offeredBeats.all { it.visualSupport == VisualSupportKind.DISCUSSION_MAP }
        )
        // Selected beats are stamped too — but only if any were selected: an
        // empty selection is a legitimate measurement outcome here (the
        // downstream budgets may defeat the guarantee), not a failure, so the
        // stamp check on selected beats is conditional on a non-empty set.
        if (selectedBeats.isNotEmpty()) {
            assertTrue(
                "A selected rich discussion beat must carry the DISCUSSION_MAP stamp, never the speaking scaffold",
                selectedBeats.all { it.visualSupport == VisualSupportKind.DISCUSSION_MAP }
            )
        }
        println("[DiscussionProducerFiring] RICH stamped discussion beats: selected=${selectedBeats.size} offered=${offeredBeats.size}, all DISCUSSION_MAP")
    }

    @Test
    fun `rich select rate is measured, not asserted`() {
        val total = RICH_SESSION_SET.size
        val selected = RICH_SESSION_SET.count { isSelected(it.plan) }
        println("[DiscussionProducerFiring] RICH SELECT rate over $total sessions: ${rate(selected, total)} (MEASURED — no assertion: the guaranteed slot can be defeated downstream by applyPhaseBudgets / JourneyComposer, so the value is genuinely unknown until CI runs this fixture)")
        for (goal in listOf(15, 25, 35, 45, 60)) {
            val atGoal = RICH_SESSION_SET.filter { it.goalMinutes == goal }
            val atGoalSelected = atGoal.count { isSelected(it.plan) }
            println("[DiscussionProducerFiring] RICH SELECT rate at $goal min: ${rate(atGoalSelected, atGoal.size)}")
        }
        for (load in listOf(CognitiveLoadLevel.OPTIMAL, CognitiveLoadLevel.FATIGUED)) {
            val atLoad = RICH_SESSION_SET.filter { it.load == load }
            val atLoadSelected = atLoad.count { isSelected(it.plan) }
            println("[DiscussionProducerFiring] RICH SELECT rate, load=$load: ${rate(atLoadSelected, atLoad.size)}")
        }
        // Deliberately NO assertion on the rich select rate: it is the
        // measurement this test reports (see println above), and the value
        // depends on the phase-budget / JourneyComposer path, not on the
        // offer rule or the rank-below-cut premise asserted above.
    }
}
