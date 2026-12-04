package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1SpeakingPromptSpec
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.FootballTacticalScenario
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.PrioritizedPersonalizedExercise
import com.example.domain.model.PrioritizedRepoUnit
import kotlin.math.roundToInt

data class OptimizedStintPlan(
    val orderedBeats: List<DailySessionBeat>,
    val decisionHeadlineDe: String,
    val modificationsCount: Int,
    val availableBeats: List<DailySessionBeat> = emptyList(),
    /** Phases that actually have a playable beat in this session. */
    val coveredPhases: Set<SessionPhase> = emptySet(),
    /** Phases of the full loop with no playable beat — explicit, not silently omitted. */
    val omittedPhases: Set<SessionPhase> = emptySet(),
    /** Thematic anchor/topic id shown to the learner, or null. */
    val anchorId: String? = null,
    /** Beats genuinely derived from the anchor source (not merely same-topic). */
    val sourceLinkedBeatIds: Set<String> = emptySet()
)

/**
 * Decisive Expected-Value-Per-Minute (EVPM) Knapsack, Dynamic Reorderer,
 * and On-the-Fly Content Adaptation Engine (Zero Initial Assessment — Seeded from Profile).
 */
object StintSequenceOptimizer {

    /** True only when the beat carries the selected authentic source itself. */
    fun isAnchorLinkedTo(beat: DailySessionBeat, anchorId: String): Boolean =
        anchorId.isNotBlank() && (
            beat.readingPassage?.id == anchorId ||
                beat.authenticListeningMission?.id == anchorId
            )

    // "anderes Thema" demotion weight: large enough to push the repeated pillars'
    // beats below fresh ones in EVPM order, small enough to never beat a hard
    // mistake-repair boost (pillarMistakeCount * 4.0f).
    private const val TOPIC_CHANGE_DEMOTE = 2.5f

    // Variety novelty bonus (3 Dec 2026, Instinct): formats/topics not played in the
    // last days rise in EVPM order. Bounded well below the mistake-repair weight
    // (4.0 per open mistake) so diagnosis still leads and novelty only breaks ties.
    private const val NOVELTY_FORMAT_BONUS = 1.5f
    private const val NOVELTY_TOPIC_BONUS = 1.0f

    /** The content identity a beat is built from; null when the beat has no topic source. */
    private fun beatTopicKey(beat: DailySessionBeat): String? =
        beat.readingPassage?.id
            ?: beat.authenticListeningMission?.id
            ?: beat.mediaMission?.id
            ?: beat.sessionAnchorId

    /**
     * Bounded novelty bonus: formats/topics absent from the recent log earn a lift;
     * empty recency sets mean "no history" and earn nothing (legacy behavior).
     */
    fun noveltyBonus(
        beatType: String,
        topicKey: String?,
        recentSessionFormats: Set<String>,
        recentSessionTopics: Set<String>
    ): Float {
        val formatBonus = if (recentSessionFormats.isNotEmpty() && beatType !in recentSessionFormats) NOVELTY_FORMAT_BONUS else 0f
        val topicBonus = if (recentSessionTopics.isNotEmpty() && topicKey != null && topicKey !in recentSessionTopics) NOVELTY_TOPIC_BONUS else 0f
        return formatBonus + topicBonus
    }

    fun buildOptimalStint(
        dailyGoalMinutes: Int,
        calibrated: Boolean,
        snapshots: List<PillarDiagnosticSnapshot>,
        unresolvedMistakes: List<MistakeLedgerEntity>,
        dominantError: ErrorArchetype?,
        cognitiveLoad: CognitiveLoadLevel,
        translationRiskDetected: Boolean,
        strategyMode: ControllerStrategyMode,
        prioritizedPersonalized: List<PrioritizedPersonalizedExercise>,
        prioritizedRepoUnits: List<PrioritizedRepoUnit>,
        orderedSrs: List<PrioritizedSrsCard>,
        activeQuizPool: List<C1QuizItem>,
        footballList: List<FootballTacticalScenario>,
        mediationList: List<MediationScenarioItem>,
        selectedTrack: ContextTrack,
        isAutoRotateTrack: Boolean = true,
        stintOffset: Int,
        mediaMissions: List<MediaImmersionMission> = emptyList(),
        completedMediaIds: Set<String> = emptySet(),
        commanderOverride: CommanderOverrideConfig = CommanderOverrideConfig(),
        remediationPlan: AdaptiveRemediationPlan? = null,
        adaptiveTask: AdaptiveLearningTaskEntity? = null,
        adaptiveProductionPrompts: List<AdaptiveProductionPrompt> = emptyList(),
        writingPrompts: List<WritingPromptSpec> = emptyList(),
        readingPassages: List<C1ReadingPassage> = emptyList(),
        authenticListeningMissions: List<AuthenticListeningMission> = emptyList(),
        weekdayFocusSkills: Set<C1SkillDomain> = emptySet(),
        // Vocab block (owner-approved, 4 Dec 2026, Instinct): known-vocab coverage
        // 0..1 shrinks the LANGUAGE floor; share stays a config parameter.
        vocabCoverage: Double = 0.0,
        vocabBlockShare: Float = VocabBlockPolicy.DEFAULT_SHARE,
        declaredInterestTopics: Set<String> = emptySet(),
        // Coverage-targeted input (4 Dec 2026, Instinct; owner-approved teaching fix):
        // tokens the learner already knows (VocabCoverage.knownTokens over cards
        // recalled at least once). Empty = coverage targeting off (interest pick only).
        knownVocabTokens: Set<String> = emptySet(),
        // Writing redesign (owner-approved, 4 Dec 2026, Instinct): short timed
        // writes only on WritingCadencePolicy days. -1 = cadence off (tests, other callers).
        todayEpochDay: Long = -1L,
        // Narrow reading (owner-approved, 4 Dec 2026, Instinct): passages the learner
        // already finished; a started series continues with its next part first.
        completedReadingPassageIds: Set<String> = emptySet(),
        authenticLessonBeats: List<DailySessionBeat> = emptyList(),
        speakingPrompts: List<C1SpeakingPromptSpec> = emptyList(),
        skillGapBonuses: Map<C1SkillDomain, Float> = emptyMap(),
        coachAdjustments: CoachAdjustments = CoachAdjustments(),
        lastSessionPillars: Set<C1Pillar> = emptySet(),
        evpmMultipliers: Map<String, Float> = emptyMap(),
        completedDiscussionTopicIds: Set<String> = emptySet(),
        liveDiscoverPick: com.example.data.resource.LiveResourcePool.Pick? = null,
        // Authentic-content-first (owner directive, 1 Dec 2026): unit writing
        // prompts grounded in the unit's verified authentic source, when the
        // curated anchor mapping provides one. Keyed by unit id.
        anchorWritingPrompts: Map<String, String> = emptyMap(),
        // Session variety (3 Dec 2026, Instinct): recency signals from the rolling
        // session-content log (SessionVarietyLog). Empty sets keep legacy behavior.
        recentSessionFormats: Set<String> = emptySet(),
        recentSessionTopics: Set<String> = emptySet(),
        usedAnchorIds: Set<String> = emptySet(),
        todayEpochDay: Long = 0L
    ): OptimizedStintPlan {
        // Content trust gating: untrusted provenance never reaches the selection path.
        val trust = ContentTrustGate.gate(readingPassages, authenticListeningMissions)
        val readingPassages = trust.passedReading
        val authenticListeningMissions = trust.passedListening
        // §7.19: an answered coach debrief can shrink/stretch the session and
        // re-weight skills ("mehr Sprechen" really adds speaking beats).
        val effectiveGoalMinutes = resolveGoalMinutes(dailyGoalMinutes, coachAdjustments.goalMinutesDelta)
        // §7.4: content depth scales with the chosen session length (5–60 min).
        val targetSectorCount = when {
            effectiveGoalMinutes <= 8 -> 2
            effectiveGoalMinutes <= 12 -> 3
            effectiveGoalMinutes <= 18 -> 4
            effectiveGoalMinutes <= 28 -> 5
            effectiveGoalMinutes <= 38 -> 6
            else -> 7
        }

        val activePinnedPillar = if (commanderOverride.commanderEnabled) commanderOverride.pinnedFocusPillar else null
        val topVital = activePinnedPillar?.let { p -> snapshots.find { it.pillar == p } }
            ?: remediationPlan?.let { plan -> snapshots.find { it.pillar == plan.targetPillar } }
            ?: snapshots.first()
        val pillarMap = snapshots.associateBy { it.pillar }
        val candidates = mutableListOf<DailySessionBeat>()

        // Interest-aware content selection is separate from the skill-adaptation
        // inputs above. Trusted sources are ranked by learner topics, then rotated
        // deterministically among equally scored candidates.
        val topicEngine = TopicInterestEngine()
        val interestProfile = topicEngine.buildProfile(declaredInterestTopics, emptyList())
        // Finished reading/listening anchors stay out until the pool is used up:
        // when the exclusion would empty a pool, the full pool returns (3 Dec, Instinct).
        val freshReadingPassages = readingPassages.filter { it.id !in usedAnchorIds }.ifEmpty { readingPassages }
        val readingCandidateTexts = freshReadingPassages.map { "${it.title} ${it.domain} ${it.text.take(1200)}" }
        // Listening sources need the richer transcript/probe/collocation contract
        // before they can serve as a coherent learning anchor.
        val eligibleListeningMissions = AuthenticLessonEngine.eligibleMissions(authenticListeningMissions)
        val freshListeningMissions = eligibleListeningMissions.filter { it.id !in usedAnchorIds }.ifEmpty { eligibleListeningMissions }
        val listeningCandidateTexts = freshListeningMissions.map {
            "${it.title} ${it.sourceName} ${it.contextTrack} ${it.listeningMissionDe}"
        }
        // Narrow reading (owner-approved, 4 Dec 2026, Instinct): when the learner has
        // started a topic/author series, its next unread part leads - staying with one
        // author and topic recycles vocabulary (narrow-reading evidence).
        val seriesContinuation = NarrowReadingPolicy.nextInSeries(readingPassages, completedReadingPassageIds)
        val interestPassageIndex = topicEngine.selectIndex(readingCandidateTexts, interestProfile, stintOffset)
        // Coverage-targeted input (owner-approved teaching fix, 4 Dec 2026, Instinct):
        // prefer a reading text at 95-98% known words. When nothing sits in the band
        // (or no known-vocab model exists yet) fall back to the interest pick - the
        // honest fallback, never a forced out-of-band text.
        val coveragePassage = CoverageBandSelector.pickInBand(
            // Integration s2: variety rotation: pick among not-yet-used anchors (freshReadingPassages).
            candidates = freshReadingPassages,
            textOf = { it.text },
            knownTokens = knownVocabTokens,
            minCoverage = CoverageBandSelector.READING_MIN,
            maxCoverage = CoverageBandSelector.READING_MAX,
            preferredIndex = interestPassageIndex ?: 0
        )?.item ?: interestPassageIndex?.let { freshReadingPassages[it] }
        // Integration s1: a started series wins over the coverage pick; otherwise the coverage pick stands.
        val selectedPassage = seriesContinuation ?: coveragePassage
        val interestMissionIndex = topicEngine.selectIndex(listeningCandidateTexts, interestProfile, stintOffset)
        // Listening at about 95% known: same selector, wider band around 0.95.
        val selectedMission = CoverageBandSelector.pickInBand(
            candidates = freshListeningMissions,
            // No transcript on the model: same surrogate text as the interest ranker.
            textOf = { "${it.title} ${it.sourceName} ${it.contextTrack} ${it.listeningMissionDe}" },
            knownTokens = knownVocabTokens,
            minCoverage = CoverageBandSelector.LISTENING_MIN,
            maxCoverage = CoverageBandSelector.LISTENING_MAX,
            preferredIndex = interestMissionIndex ?: 0
        )?.item ?: interestMissionIndex?.let { freshListeningMissions[it] }
        // Listening activities must be drawn from the TRUST-GATED mission pool,
        // not only from the stricter seven-stage lesson-eligible subset: a
        // verified episode without curated in-transcript collocations is still
        // valid authentic listening practice.
        val listeningBeatTexts = authenticListeningMissions.map {
            "${it.title} ${it.sourceName} ${it.listeningMissionDe}"
        }
        // One anchor: the listening beat must use the same mission the Discover
        // beat references (selectedMission: trust-gated AND lesson-eligible)
        // when one exists. Only when no eligible mission exists may it fall
        // back to the wider trust-gated pool, so the session never silently
        // mixes two missions. The wider pool still serves listening practice
        // on days without a lesson-eligible mission.
        val listeningBeatMission = selectedMission
            ?: topicEngine.selectIndex(listeningBeatTexts, interestProfile, stintOffset)
                ?.let { authenticListeningMissions[it] }

        // --- CANDIDATE D0: source-grounded DISCOVER prediction (§7.8) ---
        // The generic beat-type map deliberately has no DISCOVER type: authentic
        // media listening must never be mislabelled as discovery. The first
        // phase of the ordinary journey is therefore a real learner action
        // carrying an explicit sessionPhase, grounded in the selected anchor's
        // own title/source — a prediction prompt, never a lecture or filler.
        val discoverTitle: String?
        val discoverSource: String?
        val discoverId: String?
        val discoverUrl: String?
        when {
            // 30 Nov 2026: a fresh, verified live source (in-app reader/player)
            // leads the Discover beat; the local bank is the offline fallback.
            liveDiscoverPick != null -> {
                discoverId = liveDiscoverPick.id
                discoverTitle = liveDiscoverPick.title
                discoverSource = liveDiscoverPick.sourceName
                discoverUrl = liveDiscoverPick.url
            }
            selectedPassage != null -> {
                discoverId = selectedPassage.id
                discoverTitle = selectedPassage.title
                discoverSource = selectedPassage.source
                discoverUrl = null
            }
            selectedMission != null -> {
                discoverId = selectedMission.id
                discoverTitle = selectedMission.title
                discoverSource = selectedMission.sourceName
                discoverUrl = selectedMission.externalUrl
            }
            else -> {
                discoverId = null
                discoverTitle = null
                discoverSource = null
                discoverUrl = null
            }
        }
        // Repair days legitimately use fewer phases: with active unresolved
        // mistakes the urgent repair/production slots take precedence and the
        // short Discover prediction is omitted rather than displacing evidence.
        fun stintBlockDiscover() {
        if (discoverId != null && discoverTitle != null && discoverSource != null && unresolvedMistakes.isEmpty()) {
            val discoverMinutes = 2 // §7.8: max 3 min for Discover
            candidates.add(
                DailySessionBeat(
                    id = "beat_discover_${discoverId}_$stintOffset",
                    sectorNumber = 0,
                    beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
                    title = "Entdecken: $discoverTitle",
                    controllerReason = "Vorwissen aktivieren: eine Quelle, eine Provokation, eine Vorhersage (§7.8).",
                    estimatedMinutes = discoverMinutes,
                    playableDurationSeconds = discoverMinutes * 60,
                    targetPillar = topVital.pillar,
                    evPerMinute = 6f,
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "AUTO-MOD: VORHERSAGE",
                        modifiedConstraintDe = "Ohne Quelltext zuerst eigene Hypothesen und eine offene Frage formulieren.",
                        targetLatencySeconds = 12,
                        recommendedAudioRate = 1.0f,
                        scaffoldingLevel = 1
                    ),
                    sessionPhase = SessionPhase.DISCOVER,
                    adaptiveProductionPrompts = listOf(
                        AdaptiveProductionPrompt(
                            promptId = "discover_${discoverId}_$stintOffset",
                            promptIndex = 0,
                            skill = C1SkillDomain.SPEAKING,
                            titleDe = "Vorhersage zu „$discoverTitle“",
                            contextDe = "Quelle: $discoverSource · $discoverTitle. Weder Text noch Transkript öffnen.",
                            instructionDe = "Formuliere zwei Hypothesen zur möglichen Hauptaussage und eine konkrete Frage, die du beim Lesen oder Hören klären willst. Begründe kurz, worauf du die Vermutungen stützt.",
                            targetObjectiveDe = "Vorwissen aktivieren und eine prüfbare Vorhersage formulieren, bevor die Quelle geöffnet wird.",
                            sourceResourceTitle = discoverTitle,
                            sourceResourceUrl = discoverUrl,
                            sourceResourceId = discoverId
                        )
                    )
                )
            )
        }
        }
        stintBlockDiscover()

        // --- CANDIDATE A: Surgical Mistake Repair / Targeted 3PL-IRT Probe ---
        val productionTask = adaptiveTask?.takeIf {
            it.skillId == C1SkillDomain.SPEAKING.id || it.skillId == C1SkillDomain.WRITING.id
        }
        if (activeQuizPool.isNotEmpty() && productionTask == null) {
            val mistakeSourceIds = unresolvedMistakes.map { it.sourceItemId }.toSet()
            val mistakeArchetypeIds = unresolvedMistakes.map { it.archetypeId }.toSet()
            val mistakePillarIds = unresolvedMistakes.map { it.pillarId }.toSet()

            val taskProbes = adaptiveTask?.let { task ->
                activeQuizPool.filter {
                    it.remediationTaskId == task.taskId &&
                        it.remediationStage == task.stage &&
                        it.remediationCycle == task.cycleNumber
                }
            }.orEmpty()
            val selectedProbes = if (taskProbes.isNotEmpty()) {
                taskProbes.take(3)
            } else if (unresolvedMistakes.isNotEmpty()) {
                val exactMatches = activeQuizPool.filter { it.id in mistakeSourceIds }
                val archetypeMatches = activeQuizPool.filter {
                    it.id !in mistakeSourceIds && it.archetype.id in mistakeArchetypeIds
                }.sortedByDescending { if (it.isAiGenerated) 2 else 1 }
                val pillarFallback = if (archetypeMatches.isEmpty()) {
                    activeQuizPool.filter {
                        it.id !in mistakeSourceIds &&
                            it.pillar.id in mistakePillarIds
                    }.sortedByDescending { if (it.isAiGenerated) 2 else 1 }
                } else {
                    emptyList()
                }
                (exactMatches + archetypeMatches + pillarFallback)
                    .distinctBy { it.id }
                    .take(3)
            } else if (remediationPlan != null) {
                val targetedPool = activeQuizPool.filter { it.pillar == remediationPlan.targetPillar }
                (targetedPool.ifEmpty { activeQuizPool })
                    .sortedBy { kotlin.math.abs(it.difficulty - topVital.targetDifficultyTier) }
                    .take(3)
            } else {
                val baseTier = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) {
                    (topVital.targetDifficultyTier - 1).coerceAtLeast(1)
                } else {
                    topVital.targetDifficultyTier
                }
                val effectiveTier = (baseTier + if (commanderOverride.commanderEnabled) commanderOverride.difficultyOffset else 0)
                    .coerceIn(1, 4)
                val theta = PsychometricMathEngine.masteryToTheta(topVital.mastery) +
                    (if (commanderOverride.commanderEnabled) commanderOverride.difficultyOffset * 0.45f else 0f)
                val ranked = activeQuizPool
                    .sortedByDescending { q ->
                        val a = PsychometricMathEngine.difficultyToDiscrimination(q.difficulty, q.isAiGenerated)
                        val b = PsychometricMathEngine.difficultyToBeta(q.difficulty)
                        val info = PsychometricMathEngine.fisherInformation3Pl(theta, a, b)
                        val pillarBoost = if (q.pillar == topVital.pillar) 2.4f else 0.85f
                        val tierBoost = if (q.difficulty == effectiveTier) 1.38f else 1.0f
                        val aiBoost = if (q.isAiGenerated) 1.30f else 1.0f
                        info * pillarBoost * tierBoost * aiBoost
                    }
                val offsetIdx = (stintOffset * 3) % ranked.size.coerceAtLeast(1)
                (ranked.drop(offsetIdx) + ranked.take(offsetIdx)).take(3)
            }

            val probeEvpm = when {
                unresolvedMistakes.isNotEmpty() -> 26.5f + unresolvedMistakes.size * 5.2f
                strategyMode == ControllerStrategyMode.INTENSIVE_REPAIR -> 19.5f
                strategyMode == ControllerStrategyMode.EXAM_SPRINT -> 17.6f
                else -> 13.8f + (topVital.roiScore * 0.14f)
            } * cognitiveFitMultiplier(DailyBeatType.ADAPTIVE_PROBE_BURST, cognitiveLoad)

            val baseProbeAdaptation = craftProbeAdaptation(
                mistakesCount = unresolvedMistakes.size,
                topVital = topVital,
                cognitiveLoad = cognitiveLoad,
                translationRisk = translationRiskDetected
            )
            val probeAdaptation = remediationPlan?.let { plan ->
                baseProbeAdaptation.copy(
                    adaptationBadge = "EVIDENZ-REMEDIATION · ${plan.skill.labelDe}",
                    modifiedConstraintDe = plan.taskConstraintDe,
                    scaffoldingLevel = plan.scaffoldingLevel
                )
            } ?: baseProbeAdaptation

            candidates.add(
                DailySessionBeat(
                    id = "beat_probe_${if (unresolvedMistakes.isNotEmpty()) "repair_${unresolvedMistakes.size}" else "cat"}_$stintOffset",
                    sectorNumber = 1,
                    beatType = DailyBeatType.ADAPTIVE_PROBE_BURST,
                    title = if (unresolvedMistakes.isNotEmpty()) {
                        "Präzisions-Reparatur: ${unresolvedMistakes.size} aktive Fehler"
                    } else if (adaptiveTask?.stage == "DELAYED_TRANSFER" || adaptiveTask?.stage == "WEEKLY_TRANSFER") {
                        "Verzögerter Transfer · ${remediationPlan?.skill?.labelDe ?: topVital.pillar.shortLabel}"
                    } else if (adaptiveTask != null) {
                        "${remediationPlan?.skill?.labelDe ?: topVital.pillar.shortLabel}: ${remediationPlan?.interventionType?.labelDe ?: "gezielte Reparatur"}"
                    } else if (remediationPlan != null) {
                        "${remediationPlan.skill.labelDe}: gezielte Reparatur"
                    } else {
                        "Goethe & C1 Präzisions-Impuls: ${topVital.pillar.shortLabel} (L${topVital.targetDifficultyTier})"
                    },
                    controllerReason = if (unresolvedMistakes.isNotEmpty()) {
                        "Höchster Grenz-ROI (${probeEvpm.roundToInt()} EV/m) · Eliminiert wiederkehrende Fehlermuster"
                    } else if (remediationPlan != null) {
                        "${remediationPlan.evidenceSummaryDe} · ${remediationPlan.objectiveDe}"
                    } else {
                        "80/20 Vital-Hebel · Deckt ${topVital.roiSharePercent}% Ihres nächsten C1-Sprungs ab"
                    },
                    estimatedMinutes = 3,
                    targetPillar = selectedProbes.firstOrNull()?.pillar ?: topVital.pillar,
                    evPerMinute = probeEvpm,
                    adaptation = probeAdaptation,
                    quizProbes = selectedProbes,
                    remediationPlan = remediationPlan,
                    adaptiveTask = adaptiveTask
                )
            )
        }

        if (productionTask != null && adaptiveProductionPrompts.size == 3 && remediationPlan != null) {
            val label = remediationPlan.skill.labelDe
            candidates.add(
                DailySessionBeat(
                    id = "beat_production_${productionTask.taskId}_${productionTask.stage}_${productionTask.cycleNumber}",
                    sectorNumber = 0,
                    beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
                    title = "$label · ${if (productionTask.stage == "DELAYED_TRANSFER" || productionTask.stage == "WEEKLY_TRANSFER") "Transfer" else "gezielte Praxis"}",
                    controllerReason = "${remediationPlan.evidenceSummaryDe} · ${remediationPlan.objectiveDe}",
                    estimatedMinutes = 8,
                    targetPillar = remediationPlan.targetPillar,
                    evPerMinute = 1_000f,
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "NATIVE ${label.uppercase()} · ${remediationPlan.interventionType.labelDe.uppercase()}",
                        modifiedConstraintDe = remediationPlan.taskConstraintDe,
                        scaffoldingLevel = remediationPlan.scaffoldingLevel
                    ),
                    remediationPlan = remediationPlan,
                    adaptiveTask = productionTask,
                    adaptiveProductionPrompts = adaptiveProductionPrompts
                )
            )
        }

        // Writing redesign (owner-approved, 4 Dec 2026, Instinct): 2-3 short timed
        // writes per week (Mon/Wed/Fri) replace the weekly long write; immediate AI
        // feedback + same-session rewrite happen in the writing flow itself.
        if (writingPrompts.isNotEmpty() && (todayEpochDay < 0 || WritingCadencePolicy.isShortWriteDay(todayEpochDay))) {
            val prompt = writingPrompts[(stintOffset + topVital.targetDifficultyTier) % writingPrompts.size]
            candidates.add(
                DailySessionBeat(
                    id = "beat_writing_${prompt.id}_$stintOffset",
                    sectorNumber = 0,
                    beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
                    title = "Kurzschreiben (${WritingCadencePolicy.SHORT_WRITE_MINUTES} Min): ${prompt.topic}",
                    controllerReason = "Kurzer zeitbegrenzter Text mit direkter Rückmeldung und Überarbeitung im selben Durchgang",
                    estimatedMinutes = WritingCadencePolicy.SHORT_WRITE_MINUTES,
                    targetPillar = C1Pillar.RHETORIK,
                    evPerMinute = 22f,
                    writingPrompt = prompt,
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "SCHREIBEN · ${prompt.writingType.replace('_', ' ')}",
                        modifiedConstraintDe = "Unabhängig entwerfen, bewerten lassen, Fehlerklasse wiederholen und neu schreiben.",
                        scaffoldingLevel = 1
                    )
                )
            )
        }

        if (selectedPassage != null) {
            val passage = selectedPassage
            candidates.add(
                DailySessionBeat(
                    id = "beat_reading_${passage.id}_$stintOffset",
                    sectorNumber = 0,
                    beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
                    title = "Leseverstehen: ${passage.title}",
                    controllerReason = "Langtext mit Behauptung, Evidenz, Implikation und Textstruktur verarbeiten",
                    estimatedMinutes = 10,
                    targetPillar = C1Pillar.RHETORIK,
                    evPerMinute = 20f,
                    readingPassage = passage
                )
            )
        }

        if (listeningBeatMission != null) {
            val mission = listeningBeatMission
            candidates.add(
                DailySessionBeat(
                    id = "beat_auth_listening_${mission.id}_$stintOffset",
                    sectorNumber = 0,
                    beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION,
                    title = "Authentisches Hören: ${mission.title}",
                    controllerReason = "Mehrfachhören, Notizen und Transkriptkontrolle in schwierigerem Echtkontext",
                    estimatedMinutes = 8,
                    targetPillar = mission.mappedPillar,
                    evPerMinute = 21f,
                    authenticListeningMission = mission
                )
            )
        }

        // --- CANDIDATE H: Delayed Transfer (when adaptive task is in a transfer stage) ---
        fun stintBlockTransfer() {
        if (adaptiveTask != null && (adaptiveTask.stage == "DELAYED_TRANSFER" || adaptiveTask.stage == "WEEKLY_TRANSFER") && remediationPlan != null) {
            val label = remediationPlan.skill.labelDe
            // Transfer uses the same production prompts but with transfer-specific adaptation
            candidates.add(
                DailySessionBeat(
                    id = "beat_transfer_${adaptiveTask.taskId}_${adaptiveTask.stage}_${adaptiveTask.cycleNumber}",
                    sectorNumber = 0,
                    beatType = DailyBeatType.DELAYED_TRANSFER,
                    title = "Verzögerter Transfer · $label",
                    controllerReason = "Transfer nach ${if (adaptiveTask.stage == "WEEKLY_TRANSFER") 168 else adaptiveTask.transferDelayHours}h · ${remediationPlan.delayedTransferTaskDe}",
                    estimatedMinutes = 8,
                    targetPillar = remediationPlan.targetPillar,
                    evPerMinute = 900f, // High priority but slightly below active production
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "NATIVE ${label.uppercase()} · VERZÖGERTE ÜBERTRAGUNG",
                        modifiedConstraintDe = remediationPlan.delayedTransferTaskDe,
                        scaffoldingLevel = remediationPlan.scaffoldingLevel,
                        targetLatencySeconds = 10,
                        recommendedAudioRate = 1.0f
                    ),
                    remediationPlan = remediationPlan,
                    adaptiveTask = adaptiveTask,
                    adaptiveProductionPrompts = adaptiveProductionPrompts
                )
            )
        }
        }
        stintBlockTransfer()

        // --- CANDIDATE B & C: Priority 1 Blind Listening (Gemini Studio Multi-Speaker) & Priority 2 Spontaneous Speaking ---
        fun stintBlockPersonalized() {
        if (prioritizedPersonalized.isNotEmpty()) {
            val rankedEx = prioritizedPersonalized[stintOffset % prioritizedPersonalized.size]
            val ex = rankedEx.exercise
            val exSnap = pillarMap[ex.mappedPillar] ?: topVital

            val listeningEvpm = (
                18.4f +
                    (if (!rankedEx.blindListeningDone) 4.8f else 0.8f) +
                    (if (ex.mappedContextTrack == selectedTrack) 3.4f else 0f) +
                    ((100f - exSnap.mastery) * 0.08f)
                ) * cognitiveFitMultiplier(DailyBeatType.BLIND_LISTENING_SCENE, cognitiveLoad)

            val listenAdaptation = craftListeningAdaptation(
                pillarMastery = exSnap.mastery,
                cognitiveLoad = cognitiveLoad,
                reductionCount = ex.connectedSpeechReductions.size
            )

            candidates.add(
                DailySessionBeat(
                    id = "beat_listen_${ex.id}_$stintOffset",
                    sectorNumber = 2,
                    beatType = DailyBeatType.BLIND_LISTENING_SCENE,
                    title = ex.title,
                    controllerReason = "Prio 1 Studio-Mehrsprecher (${listeningEvpm.roundToInt()} EV/m) · ${ex.connectedSpeechReductions.size} Verschleifungen",
                    estimatedMinutes = 4,
                    targetPillar = ex.mappedPillar,
                    evPerMinute = listeningEvpm,
                    adaptation = listenAdaptation,
                    personalizedExercise = ex
                )
            )

            val speakingEvpm = (
                17.8f +
                    (if (translationRiskDetected) 5.8f else 1.4f) +
                    (if (!rankedEx.spontaneousSpeakingDone) 4.2f else 0.8f) +
                    (if (ex.mappedContextTrack == selectedTrack) 2.8f else 0f)
                ) * cognitiveFitMultiplier(DailyBeatType.SPONTANEOUS_SPEAKING, cognitiveLoad)

            val speakAdaptation = craftSpeakingAdaptation(
                selectedTrack = selectedTrack,
                dominantError = dominantError,
                translationRisk = translationRiskDetected,
                cognitiveLoad = cognitiveLoad
            )

            candidates.add(
                DailySessionBeat(
                    id = "beat_speak_${ex.id}_$stintOffset",
                    sectorNumber = 3,
                    beatType = DailyBeatType.SPONTANEOUS_SPEAKING,
                    title = "Spontan-Reaktion: ${ex.subskill}",
                    controllerReason = if (translationRiskDetected) {
                        "Übersetzungs-Latenz erkannt (${speakingEvpm.roundToInt()} EV/m) · Erzwingt Direkt-Abruf"
                    } else {
                        "Prio 2 Spontanität (${speakingEvpm.roundToInt()} EV/m) · Frei reagieren + Register-Regler"
                    },
                    estimatedMinutes = 4,
                    targetPillar = ex.mappedPillar,
                    evPerMinute = speakingEvpm,
                    adaptation = speakAdaptation,
                    personalizedExercise = ex
                )
            )
        }
        }
        stintBlockPersonalized()

        // --- CANDIDATE: Discussion (§19) ---
        // The discussion producer (DiscussionBeatProducer) selects one curated
        // topic and builds the beat that carries it. It is an ordinary EVPM
        // candidate: it competes with the other speaking beats, wins no
        // guaranteed slot, and is stamped DISCUSSION_MAP by visualSupportFor
        // (ordered queue and available candidates alike). Completed topics
        // are skipped when the caller passes them, so rotation never
        // re-serves a finished topic while an open one exists.
        candidates.add(
            DiscussionBeatProducer.discussionBeat(
                topic = DiscussionBeatProducer.selectTopic(
                    stintOffset = stintOffset,
                    completedTopicIds = completedDiscussionTopicIds
                ),
                stintOffset = stintOffset,
                targetPillar = topVital.pillar
            )
        )

        // --- CANDIDATE D: Real German Broadcast / Podcast / Book Immersion (Zero TTS!) ---
        fun stintBlockMedia() {
        if (mediaMissions.isNotEmpty()) {
            val rankedMissions = mediaMissions.sortedByDescending { m ->
                val trackScore = if (m.contextTrack == selectedTrack) 18f else 4f
                val freshBonus = if (m.id !in completedMediaIds) 12f else 0f
                val pillarGap = 100f - (pillarMap[m.mappedPillar]?.mastery ?: 52f)
                trackScore + freshBonus + pillarGap * 0.18f
            }
            val pickedMission = rankedMissions[stintOffset % rankedMissions.size]
            val mSnap = pillarMap[pickedMission.mappedPillar] ?: topVital

            val mediaEvpm = (
                16.6f +
                    (if (pickedMission.id !in completedMediaIds) 3.4f else 0.8f) +
                    (if (pickedMission.contextTrack == selectedTrack) 2.6f else 0.5f) +
                    (if (strategyMode == ControllerStrategyMode.EXAM_SPRINT) 2.2f else 0f) +
                    ((100f - mSnap.mastery) * 0.06f)
                ) * cognitiveFitMultiplier(DailyBeatType.NATIVE_MEDIA_IMMERSION, cognitiveLoad)

            candidates.add(
                DailySessionBeat(
                    id = "beat_media_${pickedMission.id}_$stintOffset",
                    sectorNumber = 4,
                    beatType = DailyBeatType.NATIVE_MEDIA_IMMERSION,
                    title = pickedMission.title,
                    controllerReason = "Echt-Audio & ${pickedMission.goetheExamPartTag} (${mediaEvpm.roundToInt()} EV/m)",
                    estimatedMinutes = 4,
                    targetPillar = pickedMission.mappedPillar,
                    evPerMinute = mediaEvpm,
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "ECHT-RUNDFUNK & PODCAST",
                        modifiedConstraintDe = "100% echtes Muttersprachler-Audio: Streame die aktuelle Folge direkt ohne Transkript und achte auf die 4 Ziel-Kollokationen.",
                        targetLatencySeconds = 8,
                        recommendedAudioRate = 1.0f,
                        scaffoldingLevel = 1
                    ),
                    mediaMission = pickedMission
                )
            )
        }
        }
        stintBlockMedia()

        // --- CANDIDATE E: Local SRS contextual sentence frames ---
        fun stintBlockSrs() {
        if (orderedSrs.isNotEmpty()) {
            val start = (stintOffset * 3) % orderedSrs.size
            val srsSlice = (0 until 3)
                .map { idx -> orderedSrs[(start + idx) % orderedSrs.size] }
                .distinctBy { it.card.id }

            val avgRet = srsSlice.map { it.retrievabilityPercent }.average().toFloat()
            val lapseCount = srsSlice.sumOf { it.state?.lapses ?: 0 }
            val aiCount = srsSlice.count { it.card.isAiGenerated }

            val srsEvpm = (
                14.0f +
                    ((92f - avgRet).coerceAtLeast(0f) * 0.24f) +
                    lapseCount * 3.4f +
                    aiCount * 2.5f
                ) * cognitiveFitMultiplier(DailyBeatType.SRS_VOCAB_BURST, cognitiveLoad)

            val srsAdaptation = BeatAdaptationSpec(
                adaptationBadge = if (avgRet < 80f) {
                    "AUTO-MOD: VERGESSENS-KANTE (${avgRet.roundToInt()}% R)"
                } else {
                    "AUTO-MOD: AKTIV-SATZRAHMEN"
                },
                modifiedConstraintDe = if (translationRiskDetected) {
                    "Direkt-Abruf (<5s): Bilde sofort 1 eigenen Satz für ${selectedTrack.shortLabel} laut, bevor du die Karte umdrehst."
                } else {
                    "Satzrahmen statt Einzelwort: Achte beim Umdrehen exakt auf Kasus-Regierung und Funktionsverb."
                },
                targetLatencySeconds = 5,
                recommendedAudioRate = 1.0f,
                scaffoldingLevel = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 2 else 1
            )

            candidates.add(
                DailySessionBeat(
                    id = "beat_srs_$stintOffset",
                    sectorNumber = 5,
                    beatType = DailyBeatType.SRS_VOCAB_BURST,
                    title = "Lokaler SRS-Satzrahmen-Anker (${srsSlice.size} Kollokationen)",
                    controllerReason = "Abrufwahrscheinlichkeit Ø ${avgRet.roundToInt()}% (${srsEvpm.roundToInt()} EV/m) · Keine Wortlisten",
                    estimatedMinutes = 3,
                    targetPillar = srsSlice.first().card.pillar,
                    // Only a genuine curriculum or AI card of the target pillar justifies
                    // offering its module. Saved-word cards carry placeholder NOMEN_VERB
                    // taxonomy; a slice driven only by them must not offer that module.
                    offersCurriculumModule = srsSlice.any {
                        !SavedWordSessionInjection.isSavedWordCardId(it.card.id) &&
                            it.card.pillar == srsSlice.first().card.pillar
                    },
                    evPerMinute = srsEvpm,
                    adaptation = srsAdaptation,
                    srsCards = srsSlice
                )
            )
        }
        }
        stintBlockSrs()

        // --- CANDIDATE F: Textbook Visual Blueprint & Clause-Snap (Aspekte neu / Sicher! / Erkundungen) ---
        fun stintBlockRepoUnits() {
        if (prioritizedRepoUnits.isNotEmpty()) {
            val pickedUnit = prioritizedRepoUnits[stintOffset % prioritizedRepoUnits.size]
            val uSnap = pillarMap[pickedUnit.unit.mappedPillar] ?: topVital
            val bookBadge = pickedUnit.unit.bookBridge?.shortBookBadge ?: "C1 Struktur"

            val unitEvpm = (
                14.5f +
                    (if (pickedUnit.isParetoVital20) 5.2f else 1.0f) +
                    ((4 - pickedUnit.completedStepsCount) * 1.4f) +
                    (uSnap.roiScore * 0.11f)
                ) * cognitiveFitMultiplier(DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT, cognitiveLoad)

            val unitAdaptation = BeatAdaptationSpec(
                adaptationBadge = "AUTO-MOD: ${selectedTrack.shortLabel.uppercase()}-TRANSFER",
                modifiedConstraintDe = "Struktur-Modifikation: Übertrage das Vorher→Nachher-Muster mental auf ${
                    when (selectedTrack) {
                        ContextTrack.ENGINEERING -> "ein technisches AMG/911-Abstimmungsmeeting"
                        ContextTrack.COACHING -> "eine präzise BVB/F-Jugend-Spielanalyse"
                        ContextTrack.SOCIAL -> "eine spontane Diskussion im Freundeskreis in Esslingen"
                        ContextTrack.UNIVERSITY -> "ein Beratungsgespräch am Prüfungsamt oder in der Sprechstunde"
                        ContextTrack.WORKPLACE -> "eine Deadline-Verhandlung mit der Projektleitung"
                        ContextTrack.GENERAL -> "eine souveräne C1-Alltagsverhandlung"
                    }
                } und löse danach den Satzklammer-Snap fehlerfrei.",
                targetLatencySeconds = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 12 else 8,
                recommendedAudioRate = 0.98f,
                scaffoldingLevel = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 2 else 1
            )

            candidates.add(
                DailySessionBeat(
                    id = "beat_unit_${pickedUnit.unit.id}_$stintOffset",
                    sectorNumber = 6,
                    beatType = DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
                    title = pickedUnit.unit.title,
                    controllerReason = "$bookBadge (${unitEvpm.roundToInt()} EV/m) · 80/20 Satzbau-Transformation",
                    estimatedMinutes = 5,
                    targetPillar = pickedUnit.unit.mappedPillar,
                    evPerMinute = unitEvpm,
                    adaptation = unitAdaptation,
                    repoUnit = pickedUnit
                )
            )

            // --- CANDIDATE F2: Controlled precision/reformulation challenge ---
            // Surfaces the unit's parsed-but-unused controlledPrompt/controlledModel
            // fields as a production beat: free production, compare with the model,
            // reformulate. Weakness weighting happens in the shared adaptive pass.
            val controlledTask = pickedUnit.unit.content.controlledPrompt
            if (controlledTask.isNotBlank()) {
                val precisionEvpm = (
                    13.2f +
                        (if (pickedUnit.isParetoVital20) 3.4f else 0.8f) +
                        ((4 - pickedUnit.completedStepsCount) * 1.1f) +
                        (uSnap.roiScore * 0.09f)
                    ) * cognitiveFitMultiplier(DailyBeatType.ADAPTIVE_PRODUCTION, cognitiveLoad)
                val precisionPrompts = mutableListOf(
                    AdaptiveProductionPrompt(
                        promptId = "uprec_${pickedUnit.unit.id}_$stintOffset",
                        promptIndex = 0,
                        skill = C1SkillDomain.SPEAKING,
                        titleDe = "Präzisions-Check: ${pickedUnit.unit.title}",
                        contextDe = pickedUnit.unit.contexts[selectedTrack]?.takeIf { it.isNotBlank() }
                            ?: pickedUnit.unit.contexts[ContextTrack.GENERAL].orEmpty(),
                        instructionDe = controlledTask,
                        targetObjectiveDe = pickedUnit.unit.content.controlledModel
                            .ifBlank { pickedUnit.unit.content.grammar },
                        sourceResourceTitle = pickedUnit.unit.bookBridge?.shortBookBadge
                    )
                )
                val unitWriting = anchorWritingPrompts[pickedUnit.unit.id]
                    ?.takeIf { it.isNotBlank() }
                    ?: pickedUnit.unit.content.writing
                if (unitWriting.isNotBlank()) {
                    precisionPrompts.add(
                        AdaptiveProductionPrompt(
                            promptId = "uwrit_${pickedUnit.unit.id}_$stintOffset",
                            promptIndex = 1,
                            skill = C1SkillDomain.WRITING,
                            titleDe = "Kurzschreiben: ${pickedUnit.unit.title}",
                            contextDe = precisionPrompts.first().contextDe,
                            instructionDe = unitWriting,
                            targetObjectiveDe = pickedUnit.unit.content.grammar,
                            sourceResourceTitle = pickedUnit.unit.bookBridge?.shortBookBadge
                        )
                    )
                }
                candidates.add(
                    DailySessionBeat(
                        id = "beat_precision_${pickedUnit.unit.id}_$stintOffset",
                        sectorNumber = 6,
                        beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
                        title = "Präzisions-Check: ${pickedUnit.unit.title}",
                        controllerReason = "$bookBadge (${precisionEvpm.roundToInt()} EV/m) · kontrollierte Reformulierung",
                        estimatedMinutes = 4,
                        targetPillar = pickedUnit.unit.mappedPillar,
                        evPerMinute = precisionEvpm,
                        adaptation = BeatAdaptationSpec(
                            adaptationBadge = "AUTO-MOD: PRÄZISION + REFORMULIERUNG",
                            modifiedConstraintDe = "Produziere zuerst frei, vergleiche dann mit dem Muster und reformuliere deine Antwort in einem Zug fehlerfrei.",
                            targetLatencySeconds = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 12 else 8,
                            recommendedAudioRate = 1.0f,
                            scaffoldingLevel = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 2 else 1
                        ),
                        repoUnit = pickedUnit,
                        adaptiveProductionPrompts = precisionPrompts
                    )
                )
            }
        }
        }
        stintBlockRepoUnits()

        // --- CANDIDATE G: Live Tactical Pitch or Mediation Transfer ---
        val useFootball = selectedTrack == ContextTrack.COACHING ||
            (selectedTrack != ContextTrack.ENGINEERING && stintOffset % 2 == 1 && footballList.isNotEmpty())
        fun stintBlockFootball() {
        if (useFootball && footballList.isNotEmpty()) {
            val fb = footballList[stintOffset % footballList.size]
            val tacEvpm = (
                13.8f +
                    (if (selectedTrack == ContextTrack.COACHING) 6.5f else 1.5f) +
                    (if (strategyMode == ControllerStrategyMode.EXAM_SPRINT) 2.5f else 0f)
                ) * cognitiveFitMultiplier(DailyBeatType.LIVE_TACTICAL_TRANSFER, cognitiveLoad)

            candidates.add(
                DailySessionBeat(
                    id = "beat_tactical_${fb.id}_$stintOffset",
                    sectorNumber = 7,
                    beatType = DailyBeatType.LIVE_TACTICAL_TRANSFER,
                    title = fb.title,
                    controllerReason = "Doppel-Register Transfer (${tacEvpm.roundToInt()} EV/m) · F-Jugend Ruf vs. Trainer-Analyse",
                    estimatedMinutes = 4,
                    targetPillar = C1Pillar.MODALPARTIKELN,
                    evPerMinute = tacEvpm,
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "AUTO-MOD: DOPPEL-REGISTER",
                        modifiedConstraintDe = "Register-Wechsel unter Zeitdruck: Erst ultrakurzes Kinder-Kommando (max. 6 Wörter), dann präzise taktische Trainer-Begründung.",
                        targetLatencySeconds = 6,
                        recommendedAudioRate = 1.05f,
                        scaffoldingLevel = 0
                    ),
                    footballScenario = fb
                )
            )
        } else if (mediationList.isNotEmpty()) {
            val med = mediationList[stintOffset % mediationList.size]
            val medEvpm = (
                14.0f +
                    (if (selectedTrack == ContextTrack.ENGINEERING) 4.8f else 1.8f) +
                    (if (strategyMode == ControllerStrategyMode.EXAM_SPRINT) 3.2f else 0f)
                ) * cognitiveFitMultiplier(DailyBeatType.LIVE_TACTICAL_TRANSFER, cognitiveLoad)

            candidates.add(
                DailySessionBeat(
                    id = "beat_mediation_${med.id}_$stintOffset",
                    sectorNumber = 7,
                    beatType = DailyBeatType.LIVE_TACTICAL_TRANSFER,
                    title = med.title,
                    controllerReason = "Sprachmittlung (${medEvpm.roundToInt()} EV/m) · Kernaussagen adressatengerecht komprimieren",
                    estimatedMinutes = 4,
                    targetPillar = C1Pillar.KONJUNKTIV,
                    evPerMinute = medEvpm,
                    adaptation = BeatAdaptationSpec(
                        adaptationBadge = "AUTO-MOD: KONJUNKTIV-DISTANZ",
                        modifiedConstraintDe = "Präzisions-Filter: Komprimiere die 3 Kernfakten ohne wörtliches Nachsprechen und nutze mindestens 1 indirekte Redewendung oder Nominalphrase.",
                        targetLatencySeconds = 9,
                        recommendedAudioRate = 1.0f,
                        scaffoldingLevel = 1
                    ),
                    mediationScenario = med
                )
            )
        }
        }
        stintBlockFootball()

        // Authentic lesson of the day: assembled beats enter the same
        // selection pool; weakness and rhythm weighting applies to them too.
        candidates.addAll(authenticLessonBeats)

        if (speakingPrompts.isNotEmpty()) {
            val prompt = speakingPrompts[Math.floorMod(stintOffset, speakingPrompts.size)]
            val pronunciation = AdaptiveProductionPrompt(
                promptId = "pron_${prompt.id}_$stintOffset",
                promptIndex = 0,
                skill = C1SkillDomain.SPEAKING,
                titleDe = "Aussprache und Register: ${prompt.title}",
                contextDe = "${prompt.contextBrief}\nZielsatz: ${prompt.targetSentence}\n" +
                    prompt.phoneticFocusWords.joinToString("\n") { word ->
                        "${word.word} [${word.ipa}]: ${word.tipDe}"
                    },
                instructionDe = "Sprich den Zielsatz, nimm dich auf und reagiere danach frei auf die Situation.",
                targetObjectiveDe = "Verständliche Aussprache und situationsgerechtes Register.",
                sourceResourceTitle = "Eigene fiktive Ausspracheübung"
            )
            for (i in candidates.indices) {
                val beat = candidates[i]
                if (beat.beatType == DailyBeatType.SPONTANEOUS_SPEAKING) {
                    // 4/3/2 repeat-retell drill (owner-approved teaching fix,
                    // 4 Dec 2026, Instinct): retell today's anchor content three
                    // times under shrinking time (4/3/2 min) on speaking days.
                    val retell = RetellDrillPolicy.drillPrompt(
                        sourceTitle = selectedPassage?.title ?: selectedMission?.title ?: prompt.title,
                        stimulusDe = selectedPassage?.text ?: selectedMission?.listeningMissionDe ?: prompt.contextBrief,
                        promptIndex = beat.adaptiveProductionPrompts.size,
                        idSuffix = "${prompt.id}_$stintOffset"
                    )
                    candidates[i] = beat.copy(
                        adaptiveProductionPrompts = beat.adaptiveProductionPrompts +
                            pronunciation.copy(promptIndex = beat.adaptiveProductionPrompts.size) +
                            retell.copy(promptIndex = beat.adaptiveProductionPrompts.size + 1)
                    )
                }
            }
        }

        // --- STEP 2: Commander Filter + Decisive EVPM Selection ---
        // EVPM feedback loop first: outcome calibration re-prices each beat's *predicted*
        // EVPM (bounded 0.7–1.4), so a beat type that systematically over-delivers against
        // its prediction rises in selection order and an under-deliverer falls — before
        // any commander or diagnosis boosts are layered on top.
        val evpmCalibrated = if (evpmMultipliers.isEmpty()) candidates else candidates.map { beat ->
            beat.copy(
                evPerMinute = EvpmCalibrationEngine.calibratedEvpm(
                    beat.evPerMinute, beat.beatType.name, evpmMultipliers
                )
            )
        }
        val commanderFiltered = if (commanderOverride.commanderEnabled && commanderOverride.enabledBeatTypes.isNotEmpty()) {
            evpmCalibrated.filter { it.beatType in commanderOverride.enabledBeatTypes }.ifEmpty { evpmCalibrated }
        } else {
            evpmCalibrated
        }

        val tunedCandidates = if (commanderOverride.commanderEnabled) {
            commanderFiltered.map { beat ->
                val pinBonus = if (activePinnedPillar != null && beat.targetPillar == activePinnedPillar) 16.0f else 0f
                val oldAdapt = beat.adaptation
                val speedBias = commanderOverride.audioSpeedBias.coerceIn(0.85f, 1.30f)
                val updatedAdapt = if (oldAdapt != null) {
                    val tunedRate = (oldAdapt.recommendedAudioRate * speedBias).coerceIn(0.85f, 1.30f)
                    val speedLabel = if (kotlin.math.abs(speedBias - 1.0f) > 0.04f) " · ${((speedBias * 100).roundToInt() / 100f)}×" else ""
                    val pinTag = if (activePinnedPillar != null && beat.targetPillar == activePinnedPillar) {
                        "CMD-LOCK: ${activePinnedPillar.shortLabel.uppercase()}$speedLabel"
                    } else {
                        oldAdapt.adaptationBadge + speedLabel
                    }
                    oldAdapt.copy(
                        adaptationBadge = pinTag,
                        recommendedAudioRate = tunedRate,
                        scaffoldingLevel = (oldAdapt.scaffoldingLevel - commanderOverride.difficultyOffset).coerceIn(0, 2)
                    )
                } else null
                beat.copy(
                    evPerMinute = beat.evPerMinute + pinBonus,
                    adaptation = updatedAdapt
                )
            }
        } else {
            commanderFiltered
        }

        // Adaptive weighting: beats serving pillars with unresolved mistakes or low mastery
        // earn a bounded bonus, so selection follows diagnosis instead of fixed EVPM alone.
        // Weekly-rhythm focus skills earn a smaller bounded bonus on top.
        // §7.19 difficulty intent: "leichtere Inhalte" adds scaffolding and slows audio,
        // "schwerere Inhalte" removes scaffolding and pushes the rate — applied to every
        // adapted beat, the same lever the Commander override uses, so the promise is real.
        val difficultyAdjusted = if (!coachAdjustments.easierDifficulty && !coachAdjustments.harderDifficulty) {
            tunedCandidates
        } else {
            // +1 = harder (less scaffolding, faster audio), -1 = easier.
            val harderOffset = if (coachAdjustments.harderDifficulty) 1 else -1
            tunedCandidates.map { beat ->
                val oldAdapt = beat.adaptation ?: return@map beat
                beat.copy(
                    adaptation = oldAdapt.copy(
                        scaffoldingLevel = (oldAdapt.scaffoldingLevel - harderOffset).coerceIn(0, 2),
                        recommendedAudioRate = (oldAdapt.recommendedAudioRate + harderOffset * 0.1f).coerceIn(0.85f, 1.30f),
                        adaptationBadge = when {
                            coachAdjustments.harderDifficulty -> oldAdapt.adaptationBadge + " · schwerer (dein Wunsch)"
                            else -> oldAdapt.adaptationBadge + " · leichter (dein Wunsch)"
                        }
                    )
                )
            }
        }

        // "anderes Thema": the learner wants different content, so beats from the pillars
        // that dominated the last session are demoted and fresh pillars rise instead.
        val topicAdjusted = if (!coachAdjustments.topicChange || lastSessionPillars.isEmpty()) {
            difficultyAdjusted
        } else {
            difficultyAdjusted.map { beat ->
                if (beat.targetPillar in lastSessionPillars) {
                    beat.copy(evPerMinute = beat.evPerMinute - TOPIC_CHANGE_DEMOTE)
                } else beat
            }
        }

        val adaptiveWeighted = topicAdjusted.map { beat ->
            val pillarMistakeCount = unresolvedMistakes.count { it.pillarId == beat.targetPillar.id }
            val masteryGap = 100f - (pillarMap[beat.targetPillar]?.mastery ?: 52f)
            val srsDueBoost = if (beat.beatType == DailyBeatType.SRS_VOCAB_BURST) {
                (orderedSrs.size.coerceAtMost(24)) * 0.25f
            } else 0f
            // Rhythm emphasis only when no acute adaptive state is driving the
            // session: weakness, translation risk and commander locks override
            // the weekly schedule, so the boost stays out of their way.
            val rhythmBoost = if (
                beat.primarySkill() in weekdayFocusSkills &&
                unresolvedMistakes.isEmpty() &&
                !translationRiskDetected &&
                !commanderOverride.commanderEnabled
            ) {
                WeeklyRhythm.FOCUS_EVPM_BONUS
            } else 0f
            // Skill-level gap (weak Hören/Lesen/Sprechen/Schreiben) steers the plan even
            // when mistakes are open; bounded below the mistake-repair weight.
            val skillGapBoost = skillGapBonuses[beat.primarySkill()] ?: 0f
            // The learner's own debrief answer overrides everything above — it is
            // explicit intent, not a diagnosis (§7.19).
            val coachBoost = coachAdjustments.skillBonuses[beat.primarySkill()] ?: 0f
            // Variety: formats and topics not played in the last days earn a bounded
            // novelty bonus (3 Dec 2026, Instinct). It never overrides diagnosis.
            val noveltyBoost = noveltyBonus(
                beat.beatType.name, beatTopicKey(beat), recentSessionFormats, recentSessionTopics
            )
            beat.copy(
                evPerMinute = beat.evPerMinute +
                    pillarMistakeCount * 4.0f +
                    (masteryGap.coerceAtLeast(0f) * 0.05f) +
                    srsDueBoost +
                    rhythmBoost +
                    skillGapBoost +
                    coachBoost +
                    noveltyBoost
            )
        }

        val lessonCandidates = adaptiveWeighted.filter { it.authenticLessonId != null }
        val ordinaryCandidates = adaptiveWeighted.filter { it.authenticLessonId == null }
        val lessonUnit = AuthenticLessonQueuePolicy.select(
            ordinaryCandidates, lessonCandidates, effectiveGoalMinutes, SessionPhase.LOOP.size,
            acuteOverride = unresolvedMistakes.isNotEmpty() || translationRiskDetected ||
                commanderOverride.commanderEnabled || remediationPlan != null ||
                cognitiveLoad == CognitiveLoadLevel.FATIGUED
        )
        val topSelected = ordinaryCandidates
            .sortedByDescending { it.evPerMinute }
            .take(targetSectorCount)
            .toMutableList()

        // Guaranteed remediation slot: a beat carrying the active remediation plan
        // must always reach the queue, so weak scored evidence changes the next session.
        val remediationBeat = adaptiveWeighted
            .filter { it.remediationPlan != null }
            .maxByOrNull { it.evPerMinute }
        if (remediationBeat != null && topSelected.isNotEmpty() &&
            topSelected.none { it.remediationPlan != null }
        ) {
            topSelected[topSelected.lastIndex] = remediationBeat
        }

        // Guaranteed Discover slot (§7.8): a source-grounded prediction must
        // reach the queue whenever an anchor exists. It is the phase that
        // activates prior knowledge; it never displaces remediation or the
        // assessed production beat. The phase-loop sequencing later places it
        // first regardless of cognitive interleaving.
        val discoverBeat = adaptiveWeighted.firstOrNull { it.sessionPhase == SessionPhase.DISCOVER }
        if (discoverBeat != null && topSelected.isNotEmpty() &&
            topSelected.none { it.id == discoverBeat.id }
        ) {
            // Never displace a remediation, assessed production, or translation-
            // risk response beat; those are the learner-specific urgent slots.
            val replaceIdx = topSelected
                .filter {
                    it.remediationPlan == null &&
                        !it.id.startsWith("beat_probe_repair") &&
                        it.beatType != DailyBeatType.ADAPTIVE_PRODUCTION &&
                        it.adaptation?.adaptationBadge?.contains("ANTI-ÜBERSETZUNG") != true
                }
                .minByOrNull { it.evPerMinute }
                ?.let { topSelected.indexOf(it) }
            if (replaceIdx == null || replaceIdx < 0) topSelected.add(0, discoverBeat)
            else topSelected[replaceIdx] = discoverBeat
        }

        // Guaranteed Discussion slot (§19; 28 Nov 2026, Worker C firing evidence).
        // The producer offers the discussion beat in EVERY session (unconditional
        // candidate), but as an ordinary EVPM candidate it almost never survives
        // the top-N cut once a session has real content: its base EVPM is 17.8
        // against probe ~20.8, reading 20.0, listening 21.0, writing 22.0 and
        // personalised speaking/listening ~26–28, and the cut is 6–7 beats — so
        // in a full session the DISCUSSION_MAP visual never renders and the
        // curated-topic rotation never advances. This targeted offer rule mirrors
        // the guaranteed Discover slot above: it swaps the discussion beat in for
        // the lowest-EVPM non-urgent selected beat. It changes NO EVPM weight and
        // no other candidate's EVPM; the displaced beat stays in availableBeats.
        // It never displaces remediation, assessed production, a translation-risk
        // response, or the Discover beat, and it only applies in sessions long
        // enough for a fourth sector (goal > 12 min), so short sessions keep pure
        // EVPM competition. Final presence is still subject to the phase budgets
        // and JourneyComposer downstream, like every other beat; the firing test
        // (DiscussionProducerFiringTest) measures the resulting rates in CI.
        val discussionBeat = adaptiveWeighted.firstOrNull { it.discussionTopic != null }
        if (discussionBeat != null && topSelected.size >= 4 &&
            topSelected.none { it.id == discussionBeat.id }
        ) {
            val discussionReplaceIdx = topSelected
                .filter {
                    it.remediationPlan == null &&
                        !it.id.startsWith("beat_probe_repair") &&
                        it.beatType != DailyBeatType.ADAPTIVE_PRODUCTION &&
                        it.adaptation?.adaptationBadge?.contains("ANTI-ÜBERSETZUNG") != true &&
                        it.sessionPhase != SessionPhase.DISCOVER
                }
                .minByOrNull { it.evPerMinute }
                ?.let { topSelected.indexOf(it) }
            if (discussionReplaceIdx != null && discussionReplaceIdx >= 0) {
                topSelected[discussionReplaceIdx] = discussionBeat
            }
        }

        // Guaranteed Refine slot for full-length sessions (seven slots = seven loop
        // phases): the Refine phase has one candidate (mediation / tactical transfer)
        // that ranks lowest on EVPM, so it never survived the cut and the loop lost
        // its sixth phase. When the queue has no Refine beat and one exists, it
        // replaces the lowest-EVPM beat whose phase is held by another beat too.
        // Never displaces remediation, assessed production, translation-risk
        // response or Discover.
        if (targetSectorCount >= SessionPhase.LOOP.size &&
            topSelected.none { (it.sessionPhase ?: naturalPhase(it)) == SessionPhase.REFINE }
        ) {
            val refineBeat = adaptiveWeighted
                .filter { (it.sessionPhase ?: naturalPhase(it)) == SessionPhase.REFINE }
                .maxByOrNull { it.evPerMinute }
            if (refineBeat != null) {
                val refineReplaceIdx = topSelected
                    .filter {
                        it.remediationPlan == null &&
                            !it.id.startsWith("beat_probe_repair") &&
                            it.beatType != DailyBeatType.ADAPTIVE_PRODUCTION &&
                            it.adaptation?.adaptationBadge?.contains("ANTI-ÜBERSETZUNG") != true &&
                            it.sessionPhase != SessionPhase.DISCOVER &&
                            topSelected.count { other ->
                                (other.sessionPhase ?: naturalPhase(other)) == (it.sessionPhase ?: naturalPhase(it))
                            } > 1
                    }
                    .minByOrNull { it.evPerMinute }
                    ?.let { topSelected.indexOf(it) }
                if (refineReplaceIdx != null && refineReplaceIdx >= 0) topSelected[refineReplaceIdx] = refineBeat
            }
        }

        // --- STEP 3: Cognitive-Ergonomic Interleaving & Urgency Ordering ---
        val ordered = (lessonUnit ?: reorderForCognitiveErgonomics(
            selected = topSelected,
            cognitiveLoad = cognitiveLoad,
            hasUrgentMistakes = unresolvedMistakes.isNotEmpty()
        )).mapIndexed { idx, beat ->
            beat.copy(sectorNumber = idx + 1)
        }

        val modCount = ordered.count { it.adaptation != null }
        val topBeat = ordered.firstOrNull()
        val reasonDe = when {
            lessonUnit != null -> "Zusammenhängende Lektion · ${lessonUnit.size} geordnete Schritte · später fortsetzbar"
            commanderOverride.commanderEnabled && activePinnedPillar != null ->
                "Commander Lock aktiv: ${activePinnedPillar.shortLabel} priorisiert (${topBeat?.evPerMinute?.roundToInt() ?: 25} EV/m)"
            commanderOverride.commanderEnabled ->
                "Commander-Mix aktiv (${ordered.size} Sektoren · Tempo ${commanderOverride.audioSpeedBias}×)"
            unresolvedMistakes.isNotEmpty() ->
                "Fehlerspeicher aktiv (${unresolvedMistakes.size}) → Reparatur auf Sektor 1 gezogen"
            cognitiveLoad == CognitiveLoadLevel.FATIGUED ->
                "Ermüdung erkannt → Akustik & Echt-Podcast vorgezogen, Schwierigkeit gedämpft"
            translationRiskDetected ->
                "Übersetzungs-Latenz erkannt → Spontan-Direktabruf (<7s) scharfgeschaltet"
            topBeat != null && (skillGapBonuses[topBeat.primarySkill()] ?: 0f) >= 2.4f ->
                "Skill-Lücke: ${topBeat.primarySkill().labelDe} ist aktuell dein schwächster Bereich → Sektor 1 · " +
                    if (isAutoRotateTrack) "Auto-Rotation (${selectedTrack.shortLabel})"
                    else "Kontext fixiert (${selectedTrack.shortLabel})"
            isAutoRotateTrack ->
                "Auto-Rotation (${selectedTrack.shortLabel}) · EV/min-Optimum (${topBeat?.evPerMinute?.roundToInt() ?: 19} EV/m)"
            else ->
                "Kontext fixiert (${selectedTrack.shortLabel}) · EV/min-Optimum (${topBeat?.evPerMinute?.roundToInt() ?: 19} EV/m)"
        }

        // --- STEP 4: Connected-session annotation (owner spec 24 Nov, §7.8–7.14) ---
        // The EVPM-ranked beats above are re-framed as one connected learning loop:
        // Discover → Input → Language → Listen → Produce → Refine → Retain, around
        // one authentic anchor. Beats are ordered into the phase loop by content type.
        val annotated = annotateConnectedSession(
            ordered = ordered,
            dailyGoalMinutes = effectiveGoalMinutes,
            effectiveGoalMinutes = effectiveGoalMinutes,
            vocabCoverage = vocabCoverage,
            vocabBlockShare = vocabBlockShare,
            snapshots = snapshots,
            unresolvedMistakes = unresolvedMistakes,
            orderedSrs = orderedSrs,
            weekdayFocusSkills = weekdayFocusSkills,
            declaredInterestTopics = declaredInterestTopics,
            skillGapBonuses = skillGapBonuses,
            readingPassages = readingPassages,
            authenticListeningMissions = authenticListeningMissions,
            stintOffset = stintOffset,
            todayEpochDay = todayEpochDay
        )

        // §7.19: the debrief request is explicit learner intent and must actually
        // change the queue. The EV bonus (MAX_BONUS = 2.5) alone drowns in the
        // ~26 EV/m spread between candidates, and a connected-lesson journey
        // (handled by the early return in annotateConnectedSession) never contains
        // adaptive beats, so the requested skill is guaranteed a slot here, after
        // sequencing, for both paths. The swap replaces the least urgent loop beat
        // (never a remediation or production beat); a single-lesson journey keeps
        // its validated stage order and instead gains the requested beat after its
        // Produce stage, or at the end when it has none.
        val coachSkill = coachAdjustments.skillBonuses
            .filterValues { it > 0f }
            .maxByOrNull { it.value }?.key
        val withCoachSkill = if (coachSkill != null && annotated.none { it.primarySkill() == coachSkill }) {
            val replacement = adaptiveWeighted
                .filter { it.primarySkill() == coachSkill && it.remediationPlan == null }
                .maxByOrNull { it.evPerMinute }
            if (replacement != null) {
                val seconds = SessionActivityDurationEstimator.estimateSeconds(replacement)
                val staged = replacement.copy(
                    sessionPhase = naturalPhase(replacement),
                    playableDurationSeconds = seconds,
                    estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds)
                )
                val isJourney = annotated.any { it.authenticLessonId != null }
                if (isJourney) {
                    val insertAt = (annotated.indexOfLast { it.sessionPhase == SessionPhase.PRODUCE } + 1)
                        .takeIf { it > 0 } ?: annotated.size
                    annotated.toMutableList().apply { add(insertAt, staged) }
                } else {
                    val swapIdx = annotated.indexOfLast {
                        it.remediationPlan == null && it.beatType != DailyBeatType.ADAPTIVE_PRODUCTION
                    }
                    if (swapIdx >= 0) annotated.mapIndexed { i, b -> if (i == swapIdx) staged else b }
                    else annotated + staged
                }
            } else annotated
        } else annotated
        // Task 2: report phase coverage explicitly. Omitted phases are real
        // limitations of available source material / short or repair sessions,
        // never silently dropped stages. The UI can show this honestly.
        val coveredPhases = withCoachSkill.mapNotNull { it.sessionPhase }.toSet()
        val omittedPhases = SessionPhase.LOOP.toSet() - coveredPhases
        // Visual stamping (last step, both paths): every beat that leaves
        // the generator carries the visual support its own payload can
        // render, or null. No planner weight, EVPM value or ordering is
        // changed here — stamping only annotates what selection produced.
        // The ordered queue and the available-candidates list are stamped
        // alike, so a visual beat that loses the top-N cut is still
        // visible to the UI as an available activity.
        val stampedBeats = withCoachSkill.map { it.copy(visualSupport = visualSupportFor(it)) }
        val stampedAvailable = tunedCandidates.map { it.copy(visualSupport = visualSupportFor(it)) }
        return OptimizedStintPlan(
            orderedBeats = stampedBeats,
            decisionHeadlineDe = reasonDe,
            modificationsCount = modCount,
            availableBeats = stampedAvailable,
            coveredPhases = coveredPhases,
            omittedPhases = omittedPhases,
            anchorId = stampedBeats.firstNotNullOfOrNull { it.sessionAnchorId },
            sourceLinkedBeatIds = stampedBeats.filter { it.sourceLinkedAnchorId != null }.map { it.id }.toSet()
        )
    }

    fun resolveGoalMinutes(requestedMinutes: Int, coachDeltaMinutes: Int): Int =
        (requestedMinutes + coachDeltaMinutes).coerceIn(5, 60)

    /**
     * Builds a DailySessionPlanner blueprint, allocates the selected beats to its
     * phase loop, enforces the exact time limit, and stamps the shared objective/anchor.
     */
    private fun annotateConnectedSession(
        ordered: List<DailySessionBeat>,
        dailyGoalMinutes: Int,
        snapshots: List<PillarDiagnosticSnapshot>,
        unresolvedMistakes: List<MistakeLedgerEntity>,
        orderedSrs: List<PrioritizedSrsCard>,
        weekdayFocusSkills: Set<C1SkillDomain>,
        declaredInterestTopics: Set<String>,
        skillGapBonuses: Map<C1SkillDomain, Float>,
        readingPassages: List<C1ReadingPassage>,
        authenticListeningMissions: List<AuthenticListeningMission>,
        stintOffset: Int,
        effectiveGoalMinutes: Int,
        vocabCoverage: Double = 0.0,
        vocabBlockShare: Float = VocabBlockPolicy.DEFAULT_SHARE,
        todayEpochDay: Long = 0L
    ): List<DailySessionBeat> {
        if (ordered.isEmpty()) return ordered

        // A pre-composed source journey already has validated phase order and
        // content-derived seconds. Re-budgeting it by generic phase shares would
        // silently delete pedagogical stages, so preserve its ordered activities.
        val journeyId = ordered.mapNotNull { it.authenticLessonId }.distinct().singleOrNull()
        val journey = ordered.sortedBy { it.authenticLessonStageOrdinal ?: Int.MAX_VALUE }
        val journeyOrdinals = journey.mapNotNull { it.authenticLessonStageOrdinal }
        val isConnectedJourney = journeyId != null &&
            journey.size == ordered.size &&
            journey.all { it.authenticLessonId == journeyId && it.sessionPhase != null } &&
            journeyOrdinals.size == journey.size &&
            journeyOrdinals.zipWithNext().all { (a, b) -> b > a } &&
            journey.all { beat ->
                val ordinal = beat.authenticLessonStageOrdinal ?: -1
                SessionPhase.LOOP.getOrNull(ordinal) == beat.sessionPhase
            }
        if (isConnectedJourney) {
            val objective = journey.firstNotNullOfOrNull { it.sessionObjectiveDe }
                ?: "Ein Thema aus einer Quelle verstehen, sprachlich analysieren und eigenständig verwenden."
            val anchor = journey.firstNotNullOfOrNull { it.sessionAnchorId }
            val profile = journey.firstNotNullOfOrNull { it.sessionProfileId } ?: SessionProfile.IMMERSION.id
            return journey.mapIndexed { index, beat ->
                val seconds = SessionActivityDurationEstimator.estimateSeconds(beat)
                beat.copy(
                    sectorNumber = index + 1,
                    sessionProfileId = profile,
                    sessionObjectiveDe = objective,
                    sessionAnchorId = anchor,
                    playableDurationSeconds = seconds,
                    estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds)
                )
            }
        }


        // Weakness signals: open mistakes per pillar + skill gaps.
        val weakness = snapshots.associate { snap ->
            val mistakes = unresolvedMistakes.count { it.pillarId == snap.pillar.id }
            val gap = skillGapBonuses[C1Taxonomy.skillFor(snap.pillar)] ?: 0f
            snap.pillar to ((mistakes * 12 + (gap * 10).toInt()).coerceAtMost(100) / 100f)
        }.filterValues { it > 0f }
        val evidence = snapshots.associate { snap ->
            snap.pillar to unresolvedMistakes.count { it.pillarId == snap.pillar.id }
        }
        // Planner works in C1SkillDomain; all cross-taxonomy lookups use the
        // shared explicit mapping (pillar ids are lowercase, skill ids uppercase).
        val weaknessBySkill = weakness.mapKeys { C1Taxonomy.skillFor(it.key) }
            .toList().groupBy({ it.first }, { it.second }).mapValues { it.value.maxOrNull() ?: 0f }
            .toMutableMap()
        val evidenceBySkill = evidence.mapKeys { C1Taxonomy.skillFor(it.key) }
            .toList().groupBy({ it.first }, { it.second }).mapValues { it.value.maxOrNull() ?: 0 }
            .toMutableMap()
        // Skill-gap evidence must reach the planner for EVERY skill, including
        // LISTENING/READING which have no pillar counterpart. It is measured
        // evidence (not a random nudge): it enters weaknessScores with a bounded
        // weight and at least two observations so a one-off dip cannot dominate.
        skillGapBonuses.forEach { (skill, bonus) ->
            if (bonus > 0f) {
                weaknessBySkill[skill] = maxOf(weaknessBySkill[skill] ?: 0f, (bonus / 4f).coerceIn(0f, 1f))
                evidenceBySkill[skill] = maxOf(evidenceBySkill[skill] ?: 0, 2)
            }
        }
        val masteryGap = snapshots.filter { it.mastery < 72f }.maxByOrNull { 72f - it.mastery }
        val recentBySkill = masteryGap?.let { mapOf(C1Taxonomy.skillFor(it.pillar) to ((72f - it.mastery) / 72f)) }.orEmpty()
        val dueRatio = orderedSrs.filter { it.isDue }.size.toFloat() / orderedSrs.size.coerceAtLeast(1)
        val weeklyProfile = weekdayFocusSkills.firstOrNull()?.let { focus ->
            when (focus) {
                C1SkillDomain.READING -> SessionProfile.READING
                C1SkillDomain.LISTENING -> SessionProfile.LISTENING
                C1SkillDomain.SPEAKING -> SessionProfile.SPEAKING
                C1SkillDomain.WRITING -> SessionProfile.WRITING
                C1SkillDomain.GRAMMAR, C1SkillDomain.VOCABULARY -> SessionProfile.SPRACHGEFUEHL
                else -> SessionProfile.IMMERSION
            }
        } ?: SessionProfile.BALANCED

        val input = PlannerInput(
            duration = SessionDuration.fromMinutes(effectiveGoalMinutes),
            targetMinutes = effectiveGoalMinutes,
            weeklyProfile = weeklyProfile,
            weaknessScores = weaknessBySkill,
            weaknessEvidenceCounts = evidenceBySkill,
            recentPerformanceScores = recentBySkill,
            dueSrsRatio = dueRatio,
            vocabCoverage = vocabCoverage,
            vocabBlockShare = vocabBlockShare,
            interestScores = DailySessionPlanner.interestScoresFor(declaredInterestTopics),
            epochDay = todayEpochDay
        )

        // Candidate beats already carry the interest-ranked sources chosen above.
        // Resolve the anchor from those concrete sources rather than inventing a
        // separate source identity that the player queue cannot actually contain.
        // A short budget can cut the reading and listening beats while the guaranteed
        // Discover beat (grounded in the interest-ranked source) survives. The anchor
        // then falls back to that Discover source instead of an unanchored session.
        val discoverSourceId = ordered
            .firstOrNull { it.sessionPhase == SessionPhase.DISCOVER }
            ?.adaptiveProductionPrompts?.firstOrNull()?.sourceResourceId
        val selectedPassage = ordered.firstNotNullOfOrNull { it.readingPassage }
            ?: readingPassages.firstOrNull { it.id == discoverSourceId }
        val selectedMission = ordered.firstNotNullOfOrNull { it.authenticListeningMission }
            ?: authenticListeningMissions.firstOrNull { it.id == discoverSourceId }
        // Choose one anchor by the session focus. A listening-focused session uses
        // authentic audio; otherwise the reading source leads, with honest fallback.
        val prefersListening = weeklyProfile == SessionProfile.LISTENING || weeklyProfile == SessionProfile.IMMERSION
        val anchorPassage = when {
            prefersListening && selectedMission != null -> null
            else -> selectedPassage
        }
        val anchorMission = when {
            prefersListening -> selectedMission
            anchorPassage == null -> selectedMission
            else -> null
        }
        val anchorId = anchorPassage?.id ?: anchorMission?.id ?: "session_anchor"
        val anchorType = when {
            anchorPassage != null -> "C1ReadingPassage"
            anchorMission != null -> "AuthenticListeningMission"
            else -> "UnanchoredSession"
        }
        val topic = anchorPassage?.title ?: anchorMission?.title ?: ordered.first().title

        val blueprint = DailySessionPlanner.build(
            topic = topic, anchorId = anchorId, anchorType = anchorType, input = input,
            reviewItemIds = orderedSrs.filter { it.isDue }.take(3).map { it.card.id }
        )

        // Stamp phases, apply both per-phase and whole-session time limits, then
        // sequence the playable queue in the blueprint's actual learning-loop order.
        // EVPM/cognitive ranking is preserved within each phase. The cut is a stable
        // filter — EVPM ranking and the ascending sector (curriculum) order of the
        // surviving beats are preserved, since curriculum coherence outranks
        // re-sorting beats across sectors.
        val phased = ordered.map { beat -> beat.copy(sessionPhase = beat.sessionPhase ?: naturalPhase(beat)) }
        val phaseBudgets = blueprint.phases.associate { it.phase to it.minutes }
        val budgeted = applyPhaseBudgets(
            ordered = phased,
            budgets = phaseBudgets,
            plannedMinutes = effectiveGoalMinutes
        )
        // Compose the journey around the anchor: activities whose phase dependency
        // (e.g. vocab extraction without input, refine without produced output) has
        // no selected activity are dropped, so the session never fakes a stage of
        // the loop. The surviving configuration IS the session length: the UI sums
        // the kept beats' minutes, so missing material shows an honestly shorter
        // session instead of the requested duration. applyPhaseBudgets is the single
        // budget authority (seconds-exact); its surviving per-phase totals are the
        // journey's budgets so composition only adds dependency gating.
        val survivedBudgets = budgeted
            .groupBy { it.sessionPhase!! }
            .mapValues { (_, beats) -> beats.sumOf { it.estimatedMinutes } }
        val composed = JourneyComposer.compose(
            anchorId = anchorId,
            requestedMinutes = effectiveGoalMinutes,
            budgets = survivedBudgets,
            candidates = budgeted.map { beat ->
                JourneyActivity(
                    id = beat.id,
                    phase = beat.sessionPhase ?: SessionPhase.RETAIN,
                    baseMinutes = beat.estimatedMinutes,
                    // Source linkage is derived from the beat's actual content
                    // source (superset: reading, listening, media, unit, prompts),
                    // never from a shared topic label.
                    anchorLinked = SourceLinkage.isLinkedTo(beat, anchorId)
                )
            },
            depth = JourneyComposer.depthFor(input.duration),
            dependencies = JourneyComposer.OPTIMIZER_DEPENDENCIES
        )
        val selectedIds = composed.phases.flatMap { it.activities }.map { it.id }.toSet()
        val sequenced = budgeted
            .filter { it.sessionPhase == null || it.id in selectedIds }
            .toMutableList()
        // §7.4 floor: content depth scales with the chosen session length, so a
        // session keeps at least its tier's minimum beat count even when the
        // seconds-exact budgets cut the queue. Backfilled beats follow the phase
        // loop and only join when their phase dependencies are already covered.
        val minimumBeats = minimumBeatCount(effectiveGoalMinutes)
        if (sequenced.size < minimumBeats) {
            val coveredPhases = sequenced.mapNotNull { it.sessionPhase }.toMutableSet()
            phased.forEach { beat ->
                if (sequenced.size >= minimumBeats) return@forEach
                if (sequenced.any { it.id == beat.id }) return@forEach
                val phase = beat.sessionPhase ?: return@forEach
                val depsMet = JourneyComposer.dependenciesSatisfied(
                    phase = phase,
                    coveredPhases = coveredPhases,
                    dependencies = JourneyComposer.OPTIMIZER_DEPENDENCIES
                )
                if (depsMet) {
                    coveredPhases += phase
                    val seconds = SessionActivityDurationEstimator.estimateSeconds(beat)
                    sequenced += beat.copy(
                        playableDurationSeconds = seconds,
                        estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds)
                    )
                }
            }
        }

        // Urgent-beat override: a repair probe or an adaptive production beat is
        // lifted to Sector 1 because measured learner need outranks the nominal
        // phase order. Discover is still composed as a real activity; it simply
        // follows the urgent repair beat on remediation days.
        if (sequenced.size > 1) {
            val probeIdx = sequenced.indexOfFirst { it.id.startsWith("beat_probe_repair") }
            val urgentIdx = if (probeIdx >= 0) probeIdx else sequenced.indexOfFirst {
                it.beatType == DailyBeatType.ADAPTIVE_PRODUCTION ||
                    it.remediationPlan != null
            }
            if (urgentIdx > 0) sequenced.add(0, sequenced.removeAt(urgentIdx))
        }
        return sequenced
            .mapIndexed { index, beat ->
                val genuinelyLinked = SourceLinkage.isLinkedTo(beat, anchorId)
                beat.copy(
                    sectorNumber = index + 1,
                    sessionProfileId = blueprint.profile.id,
                    sessionObjectiveDe = blueprint.objectiveDe,
                    sessionAnchorId = anchorId,
                    sourceLinkedAnchorId = if (genuinelyLinked) anchorId else null,
                    sourceProvenanceDe = if (genuinelyLinked) SourceLinkage.sourceTitleOf(beat) else null
                )
            }
    }

    /**
     * Enforce the planner's phase budgets on the ordered queue: keep each phase's
     * beats while their cumulative estimatedMinutes fits the phase's budgeted share
     * of plannedMinutes; the first beat of an over-budget phase is always kept (the
     * phase is represented), the rest is cut. Dropped beats return the next run with
     * fresh EVPM evidence. Pre-stamped copy fields are preserved.
     */
    /** §7.4: content depth scales with the chosen session length (5–60 min). */
    fun minimumBeatCount(plannedMinutes: Int): Int = when {
        plannedMinutes <= 8 -> 2
        plannedMinutes <= 12 -> 3
        plannedMinutes <= 18 -> 4
        plannedMinutes <= 28 -> 5
        plannedMinutes <= 38 -> 6
        else -> 7
    }

    fun applyPhaseBudgets(
        ordered: List<DailySessionBeat>,
        budgets: Map<SessionPhase, Int>,
        plannedMinutes: Int
    ): List<DailySessionBeat> {
        if (ordered.isEmpty() || plannedMinutes <= 0) return emptyList()
        val totalBudgetSeconds = plannedMinutes * 60
        fun duration(beat: DailySessionBeat) = SessionActivityDurationEstimator.estimateSeconds(beat)

        if (budgets.isEmpty()) {
            var spent = 0
            return ordered.mapNotNull { beat ->
                val seconds = duration(beat)
                if (spent + seconds <= totalBudgetSeconds) {
                    spent += seconds
                    beat.copy(
                        playableDurationSeconds = seconds,
                        estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds)
                    )
                } else null
            }
        }

        val phaseGroups = ordered.filter { it.sessionPhase != null }.groupBy { it.sessionPhase!! }
        val selected = mutableListOf<DailySessionBeat>()
        val phaseSpent = mutableMapOf<SessionPhase, Int>()
        var totalSpentSeconds = 0
        // D-38 (29 Nov 2026): at most one urgent beat per session may exceed the
        // total session budget. Urgent beats still bypass the PHASE budget (the
        // stated intent above), but the old code let every urgent beat bypass
        // the TOTAL budget too, so a session could run arbitrarily long.
        var urgentOverruns = 0

        SessionPhase.LOOP.forEach { phase ->
            val budgetSeconds = (budgets[phase] ?: 0).coerceAtLeast(0) * 60
            // A phase the planner gave no minutes is skipped, except for measured
            // learner need: a repair probe or remediation beat must not vanish
            // because its phase (typically Retain) was budgeted at zero.
            val phaseBeats = phaseGroups[phase].orEmpty().let { group ->
                if (budgetSeconds == 0) {
                    group.filter { it.remediationPlan != null || it.id.startsWith("beat_probe_repair") }
                } else group
            }
            if (phaseBeats.isEmpty()) return@forEach
            phaseBeats.forEach { beat ->
                val seconds = duration(beat)
                val usedInPhase = phaseSpent[phase] ?: 0
                val isFirstInPhase = usedInPhase == 0
                // Measured learner need outranks nominal phase budgets: a repair
                // probe or remediation beat must never be cut just because an
                // additional phase (e.g. Discover) consumed part of the budget.
                val isUrgent = beat.remediationPlan != null || beat.id.startsWith("beat_probe_repair")
                val fitsPhase = isUrgent || isFirstInPhase || usedInPhase + seconds <= budgetSeconds
                val overrunsSession = totalSpentSeconds + seconds > totalBudgetSeconds
                val fitsSession = !overrunsSession || (isUrgent && urgentOverruns == 0)
                if (fitsPhase && fitsSession) {
                    if (isUrgent && overrunsSession) urgentOverruns++
                    selected += beat.copy(
                        playableDurationSeconds = seconds,
                        estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds)
                    )
                    phaseSpent[phase] = usedInPhase + seconds
                    totalSpentSeconds += seconds
                }
            }
        }

        ordered.filter { it.sessionPhase == null }.forEach { beat ->
            val seconds = duration(beat)
            if (totalSpentSeconds + seconds <= totalBudgetSeconds) {
                selected += beat.copy(
                    playableDurationSeconds = seconds,
                    estimatedMinutes = SessionActivityDurationEstimator.ceilMinutes(seconds)
                )
                totalSpentSeconds += seconds
            }
        }
        return selected
    }

    /**
     * Visual support a beat can actually render, derived from its own
     * payload — never from its label. Before this resolver existed, a
     * session only ever carried a visual phase LABEL: the player mapped
     * every beatType to a VisualBeatType and inferred visuals from
     * payload presence, with no generator-side guarantee that a visual
     * activity was ever selected. Now the generator stamps the kind:
     *
     * - GRAMMAR_DIAGRAM: TEXTBOOK_VISUAL_BLUEPRINT beat whose repo unit
     *   carries a structured UnitVisualDeck (steps / surgery / puzzle).
     *   A blueprint beat without a deck gets nothing — the deck is the data.
     * - LISTENING_FOCUS: a listening beat carrying an authentic mission
     *   (transcript cues: collocations, probes, spoken-features note) or a
     *   media mission, or a blind-listening exercise with transcript turns.
     * - ARGUMENT_MAP: a beat carrying a real WritingPromptSpec, or any
     *   WRITING production prompt (lesson REFINE stage included).
     * - SPEAKING_SCAFFOLD: a beat carrying a SPEAKING production prompt
     *   (lesson PRODUCE / DISCOVER stages included) or a personalized
     *   exercise with a speaking task.
     * - SEMANTIC_MAP: an SRS burst carrying real cards.
     * - DISCUSSION_MAP: a beat carrying a DiscussionTopic (curated
     *   multi-perspective topic). The discussion producer
     *   (DiscussionBeatProducer, wired into buildOptimalStint) sets the
     *   topic on one SPONTANEOUS_SPEAKING candidate per session; a
     *   speaking beat without a topic keeps SPEAKING_SCAFFOLD.
     *
     * Deliberately null: the authentic-lesson INPUT beat (blueprint type
     * but no repo unit / passage — its content is prompt text only) and
     * the LANGUAGE beat (collocations live inside prompt text, not as
     * structured data). Flagging those would claim a visual the data
     * cannot render. Exposing the LANGUAGE terms as structured data is a
     * follow-up for the grammar worker; see the eight-track audit.
     */
    fun visualSupportFor(beat: DailySessionBeat): VisualSupportKind? {
        if (beat.beatType == DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT &&
            beat.repoUnit?.unit?.visualDeck != null
        ) return VisualSupportKind.GRAMMAR_DIAGRAM
        if (beat.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION &&
            (beat.authenticListeningMission != null || beat.mediaMission != null)
        ) return VisualSupportKind.LISTENING_FOCUS
        if (beat.beatType == DailyBeatType.BLIND_LISTENING_SCENE &&
            beat.personalizedExercise != null
        ) return VisualSupportKind.LISTENING_FOCUS
        if (beat.writingPrompt != null) return VisualSupportKind.ARGUMENT_MAP
        if (beat.adaptiveProductionPrompts.any { it.skill == C1SkillDomain.WRITING }) {
            return VisualSupportKind.ARGUMENT_MAP
        }
        // Discussion beats carry their own visual, not the speaking
        // scaffold. Checked before the SPEAKING branches so a discussion
        // beat is never swallowed by them.
        if (beat.discussionTopic != null) return VisualSupportKind.DISCUSSION_MAP
        if (beat.adaptiveProductionPrompts.any { it.skill == C1SkillDomain.SPEAKING }) {
            return VisualSupportKind.SPEAKING_SCAFFOLD
        }
        if (beat.beatType == DailyBeatType.SPONTANEOUS_SPEAKING &&
            beat.personalizedExercise != null
        ) return VisualSupportKind.SPEAKING_SCAFFOLD
        if (beat.beatType == DailyBeatType.SRS_VOCAB_BURST && beat.srsCards.isNotEmpty()) {
            return VisualSupportKind.SEMANTIC_MAP
        }
        return null
    }

    /** The session phase a beat's content naturally belongs to (§7.9 activity layouts). */
    fun naturalPhase(beat: DailySessionBeat): SessionPhase = when (beat.beatType) {
        DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> SessionPhase.INPUT
        DailyBeatType.SRS_VOCAB_BURST -> SessionPhase.LANGUAGE
        DailyBeatType.BLIND_LISTENING_SCENE -> SessionPhase.LISTEN
        DailyBeatType.NATIVE_MEDIA_IMMERSION -> SessionPhase.LISTEN
        DailyBeatType.SPONTANEOUS_SPEAKING,
        DailyBeatType.ADAPTIVE_PRODUCTION -> SessionPhase.PRODUCE
        DailyBeatType.LIVE_TACTICAL_TRANSFER,
        DailyBeatType.DELAYED_TRANSFER -> SessionPhase.REFINE
        DailyBeatType.ADAPTIVE_PROBE_BURST -> SessionPhase.RETAIN
    }

    private fun cognitiveFitMultiplier(
        beatType: DailyBeatType,
        load: CognitiveLoadLevel
    ): Float = when (load) {
        CognitiveLoadLevel.UNKNOWN -> 1.0f
        CognitiveLoadLevel.FATIGUED -> when (beatType) {
            DailyBeatType.BLIND_LISTENING_SCENE -> 1.18f
            DailyBeatType.NATIVE_MEDIA_IMMERSION -> 1.16f
            DailyBeatType.SRS_VOCAB_BURST -> 1.15f
            DailyBeatType.SPONTANEOUS_SPEAKING -> 0.96f
            DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT -> 0.82f
            DailyBeatType.ADAPTIVE_PROBE_BURST -> 0.90f
            DailyBeatType.ADAPTIVE_PRODUCTION -> 0.88f
            DailyBeatType.LIVE_TACTICAL_TRANSFER -> 0.88f
            DailyBeatType.DELAYED_TRANSFER -> 1.05f
        }
        CognitiveLoadLevel.ELEVATED -> when (beatType) {
            DailyBeatType.BLIND_LISTENING_SCENE,
            DailyBeatType.NATIVE_MEDIA_IMMERSION,
            DailyBeatType.SRS_VOCAB_BURST,
            DailyBeatType.DELAYED_TRANSFER -> 1.06f
            else -> 0.98f
        }
        CognitiveLoadLevel.FRESH -> when (beatType) {
            DailyBeatType.SPONTANEOUS_SPEAKING,
            DailyBeatType.LIVE_TACTICAL_TRANSFER,
            DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT,
            DailyBeatType.DELAYED_TRANSFER -> 1.08f
            else -> 1.02f
        }
        CognitiveLoadLevel.OPTIMAL -> 1.0f
    }

    private fun reorderForCognitiveErgonomics(
        selected: List<DailySessionBeat>,
        cognitiveLoad: CognitiveLoadLevel,
        hasUrgentMistakes: Boolean
    ): List<DailySessionBeat> {
        if (selected.size <= 1) return selected

        val pool = selected.toMutableList()
        val result = mutableListOf<DailySessionBeat>()

        val anchorFirst = when {
            hasUrgentMistakes ->
                pool.firstOrNull { it.beatType == DailyBeatType.ADAPTIVE_PROBE_BURST }
            cognitiveLoad == CognitiveLoadLevel.FATIGUED ->
                pool.firstOrNull {
                    it.beatType == DailyBeatType.BLIND_LISTENING_SCENE ||
                        it.beatType == DailyBeatType.NATIVE_MEDIA_IMMERSION ||
                        it.beatType == DailyBeatType.SRS_VOCAB_BURST ||
                        it.beatType == DailyBeatType.DELAYED_TRANSFER
                }
            else -> pool.maxByOrNull { it.evPerMinute }
        }
        if (anchorFirst != null) {
            result.add(anchorFirst)
            pool.remove(anchorFirst)
        }

        while (pool.isNotEmpty()) {
            val prev = result.lastOrNull()
            val pairedSpeaking = if (prev?.beatType == DailyBeatType.BLIND_LISTENING_SCENE) {
                pool.firstOrNull {
                    it.beatType == DailyBeatType.SPONTANEOUS_SPEAKING &&
                        it.personalizedExercise?.id == prev.personalizedExercise?.id
                }
            } else null

            val nextPick = pairedSpeaking ?: pool.maxByOrNull { cand ->
                val sameCategoryPenalty = if (prev != null && isHeavyAnalytical(prev.beatType) && isHeavyAnalytical(cand.beatType)) {
                    0.80f
                } else 1.0f
                val prematureSpeakPenalty = if (
                    cand.beatType == DailyBeatType.SPONTANEOUS_SPEAKING &&
                    pool.any {
                        it.beatType == DailyBeatType.BLIND_LISTENING_SCENE &&
                            it.personalizedExercise?.id == cand.personalizedExercise?.id
                    }
                ) 0.55f else 1.0f

                cand.evPerMinute * sameCategoryPenalty * prematureSpeakPenalty
            }!!

            result.add(nextPick)
            pool.remove(nextPick)
        }

        return result
    }

    private fun isHeavyAnalytical(type: DailyBeatType): Boolean =
        type == DailyBeatType.ADAPTIVE_PROBE_BURST || type == DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT

    private fun craftProbeAdaptation(
        mistakesCount: Int,
        topVital: PillarDiagnosticSnapshot,
        cognitiveLoad: CognitiveLoadLevel,
        translationRisk: Boolean
    ): BeatAdaptationSpec {
        val targetSec = when {
            cognitiveLoad == CognitiveLoadLevel.FATIGUED -> 11
            topVital.targetDifficultyTier >= 3 -> 6
            else -> 8
        }
        val badge = when {
            mistakesCount > 0 -> "AUTO-MOD: MINIMALPAAR-REPARATUR"
            translationRisk -> "AUTO-MOD: <${targetSec}s AUTOMATIK-DRUCK"
            cognitiveLoad == CognitiveLoadLevel.FATIGUED -> "AUTO-MOD: FOKUS-ENTLASTUNG"
            else -> "AUTO-MOD: TIER-L${topVital.targetDifficultyTier} PRÄZISION"
        }
        val note = when {
            mistakesCount > 0 ->
                "Controller hat deine letzten Fehlgriffe als Kontrast-Impulse geladen. Entscheide präzise nach Struktur-Signalwort."
            translationRisk ->
                "Zielzeit <${targetSec}s pro Impuls: Erkenne das deutsche Strukturmuster direkt, ohne innerlich ins Englische zu übersetzen."
            cognitiveLoad == CognitiveLoadLevel.FATIGUED ->
                "Schwierigkeit um 1 Stufe stabilisiert für saubere Trefferquote trotz hoher kognitiver Last."
            else ->
                "Kalibriert auf 72%-Erfolgszone (${topVital.pillar.shortLabel} · ±${topVital.confidenceSigma.roundToInt()}% Sigma)."
        }
        return BeatAdaptationSpec(
            adaptationBadge = badge,
            modifiedConstraintDe = note,
            targetLatencySeconds = targetSec,
            recommendedAudioRate = 1.0f,
            scaffoldingLevel = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 2 else if (topVital.targetDifficultyTier >= 3) 0 else 1
        )
    }

    private fun craftListeningAdaptation(
        pillarMastery: Float,
        cognitiveLoad: CognitiveLoadLevel,
        reductionCount: Int
    ): BeatAdaptationSpec {
        return when {
            cognitiveLoad == CognitiveLoadLevel.FATIGUED || pillarMastery < 52f -> BeatAdaptationSpec(
                adaptationBadge = "AUTO-MOD: 0.94× → 1.05× STUDIO-AUDIO",
                modifiedConstraintDe = "Gemini Mehrsprecher-Audio: Höre zuerst klar strukturiert auf Sprecherabsicht, danach im echten Umgangstempo ($reductionCount Reduktionen).",
                targetLatencySeconds = 10,
                recommendedAudioRate = 0.94f,
                scaffoldingLevel = 2
            )
            pillarMastery >= 72f -> BeatAdaptationSpec(
                adaptationBadge = "AUTO-MOD: 1.15× BLIND-SCHNELLSPRECH",
                modifiedConstraintDe = "C1+ Echtzeit-Modus: Transkript gesperrt bei erhöhtem Sprechtempo — filtere Subtext und Modalpartikeln beim ersten Hören.",
                targetLatencySeconds = 6,
                recommendedAudioRate = 1.15f,
                scaffoldingLevel = 0
            )
            else -> BeatAdaptationSpec(
                adaptationBadge = "AUTO-MOD: 1.05× STUDIO-DIALOG",
                modifiedConstraintDe = "Blind-First Fokus: Achte gezielt auf verschliffene Endungen ($reductionCount Kurzformen) vor dem Öffnen der Sprechblasen.",
                targetLatencySeconds = 8,
                recommendedAudioRate = 1.05f,
                scaffoldingLevel = 1
            )
        }
    }

    private fun craftSpeakingAdaptation(
        selectedTrack: ContextTrack,
        dominantError: ErrorArchetype?,
        translationRisk: Boolean,
        cognitiveLoad: CognitiveLoadLevel
    ): BeatAdaptationSpec {
        val trackFlavor = when (selectedTrack) {
            ContextTrack.ENGINEERING -> "Mercedes-AMG / 911 Ingenieurs-Präzision"
            ContextTrack.COACHING -> "BVB / SV 1845 Trainer-Klarheit"
            ContextTrack.SOCIAL -> "natürlicher Esslinger Umgangston"
            ContextTrack.UNIVERSITY -> "klares akademisches C1 (Seminar, Amt, WG)"
            ContextTrack.WORKPLACE -> "präzises Berufs-C1 (Meeting, Mail, Verhandlung)"
            ContextTrack.GENERAL -> "souveränes Alltags-C1"
        }
        val grammarConstraint = when {
            translationRisk ->
                "Sofort-Einstieg ohne Übersetzen: Beginne mit einem natürlichen Gesprächsanker (z. B. „Ich schätze mal …“ / „Unterm Strich …“) + $trackFlavor."
            dominantError == ErrorArchetype.WORD_ORDER_KLAMMER ->
                "Live-Vorgabe (Satzklammer): Nutze 1 konzessive Struktur („Zwar …, allerdings …“) mit stabiler Verb-Endstellung ($trackFlavor)."
            dominantError == ErrorArchetype.CASE_GOVERNMENT ->
                "Live-Vorgabe (Kasus): Baue 1 präzise Genitiv-/Präpositionalverbindung („angesichts“, „infolge“) ein ($trackFlavor)."
            dominantError == ErrorArchetype.MOOD_MODALITY ->
                "Live-Vorgabe (Modalität): Abtönung durch mindestens 1 Modalpartikel („doch“, „halt“, „eigentlich“, „wohl“) für $trackFlavor."
            else ->
                "Live-Vorgabe (Register): Reagiere auf den Gegenwind ohne Lehnübersetzung — erst Verständnis signalisieren, dann präzise nachsteuern ($trackFlavor)."
        }
        return BeatAdaptationSpec(
            adaptationBadge = if (translationRisk) "AUTO-MOD: ANTI-ÜBERSETZUNG" else "AUTO-MOD: LIVE-VORGABE",
            modifiedConstraintDe = grammarConstraint,
            targetLatencySeconds = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 10 else 7,
            recommendedAudioRate = 1.05f,
            scaffoldingLevel = if (cognitiveLoad == CognitiveLoadLevel.FATIGUED) 2 else 0
        )
    }
}
