package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PrunedContentEntity
import com.example.data.local.SrsCardStateEntity
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1VocabCard
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.SkillEvidenceSnapshot
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ConversationScenarioItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.FootballTacticalScenario
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.PrioritizedPersonalizedExercise
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.RoadmapStageGroup
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.YearReleaseAuditReport

enum class PillarStatusTag(val label: String) {
    VITAL_80_20("80/20 Vital ROI"),
    CRITICAL_GAP("Repair Priority"),
    CALIBRATING("Calibrating"),
    DEVELOPING("Developing"),
    MASTERED("C1 Mastered")
}

data class CalibrationPoint(
    val difficulty: Int,
    val predictedSuccess: Float
)

data class CalibrationSweep(
    val pillar: C1Pillar,
    val points: List<CalibrationPoint>,
    val estimatedTheta: Float,
    val thetaUncertainty: Float,
    val infoAtTheta: Float,
    val needsCalibration: Boolean
)

data class PillarDiagnosticSnapshot(
    val pillar: C1Pillar,
    val mastery: Float,
    val confidenceSigma: Float,
    val targetDifficultyTier: Int,
    val roiScore: Float,
    val roiSharePercent: Int,
    val isParetoVital20: Boolean,
    val urgencyScore: Float,
    val statusTag: PillarStatusTag,
    val attemptsCount: Int,
    val accuracyPercent: Int,
    val visualSlidesCompleted: Int,
    val unresolvedMistakesCount: Int,
    val aiSlidesAddedCount: Int,
    val calibrationSweep: CalibrationSweep? = null
)

/**
 * Exam-readiness forecast for one pillar: mastery discounted by the confidence
 * interval (±2σ), so a rarely-drilled pillar does not read as exam-ready.
 */
data class PillarReadiness(
    val pillar: C1Pillar,
    val masteryPercent: Int,
    val readinessPercent: Int,
    val attemptsCount: Int,
    val isWeakPoint: Boolean
)

data class ErrorArchetypeSnapshot(
    val archetype: ErrorArchetype,
    val errorCount: Int,
    val remediationCount: Int,
    val severityScore: Float
)

enum class DirectiveActionType {
    RUN_CALIBRATION_SWEEP,
    FIX_CRITICAL_MISTAKES,
    LAUNCH_PERSONALIZED_LAB,
    LAUNCH_REPO_UNIT,
    LAUNCH_SITUATIONS_SIMULATOR,
    LAUNCH_VISUAL_REPAIR,
    LAUNCH_TARGETED_DRILL,
    LAUNCH_SRS_CONSOLIDATION,
    LAUNCH_AI_WRITING_LAB
}

data class ControllerDirective(
    val actionType: DirectiveActionType,
    val headline: String,
    val rationale: String,
    val badgeText: String,
    val roiBadgeText: String,
    val targetPillar: C1Pillar,
    val targetModuleId: String?,
    val targetRepoUnitId: String? = null,
    val targetPersonalizedId: String? = null,
    val estimatedMinutes: Int
)

data class PrioritizedModule(
    val module: VisualLessonModule,
    val masteryPercent: Int,
    val targetDifficultyTier: Int,
    val roiScore: Float,
    val isParetoVital20: Boolean,
    val priorityRank: Int,
    val badgeLabel: String,
    val controllerReason: String,
    val slidesCompleted: Int,
    val aiSlidesCount: Int
)

data class PrioritizedSrsCard(
    val card: C1VocabCard,
    val state: SrsCardStateEntity?,
    val isDue: Boolean,
    val retrievabilityPercent: Int = 90,
    val roiScore: Float,
    val priorityScore: Float,
    val controllerTag: String,
    val masteryStage: com.example.domain.vocabulary.VocabularyMasteryStage = com.example.domain.vocabulary.VocabularyMasteryStage.NEW,
    val reviewPriorityTier: Int = 5
)

data class ParetoSummary(
    val vitalPillars: List<C1Pillar>,
    val vitalGainSharePercent: Int,
    val activeMistakesCount: Int,
    val resolvedMistakesCount: Int,
    val prunedItemsCount: Int,
    val minutesSavedByPruning: Int,
    val aiAddedContentCount: Int,
    val headlineSummary: String
)

/**
 * Visual support a beat can actually render. Stamped by
 * StintSequenceOptimizer.visualSupportFor from the beat's own payload —
 * never a label: a kind is present only when the data that visual needs
 * is in the beat (visual deck / collocations + transcript cues / writing
 * prompt / speaking prompt / SRS cards). Null means "no visual support
 * available for this beat", which the player must render honestly.
 * Kinds map to components in ui.components.visuallearning; SEMANTIC_MAP
 * renders through the existing VisualMemoryCard. DISCUSSION_MAP renders
 * through DiscussionMapCard (multi-perspective argument map).
 */
enum class VisualSupportKind(val labelDe: String) {
    GRAMMAR_DIAGRAM("Grammatik-Diagramm"),
    SEMANTIC_MAP("Wortschatz-Karte"),
    ARGUMENT_MAP("Argumentations-Karte"),
    LISTENING_FOCUS("Hör-Fokus"),
    SPEAKING_SCAFFOLD("Sprech-Gerüst"),
    // Worker B: the discussion track's own visual (multi-perspective
    // argument map, DiscussionMapCard) — distinct from SPEAKING_SCAFFOLD.
    DISCUSSION_MAP("Diskussions-Karte")
}

enum class DailyBeatType(val shortSectorLabel: String) {
    ADAPTIVE_PROBE_BURST("Präzision"),
    ADAPTIVE_PRODUCTION("Produktion"),
    BLIND_LISTENING_SCENE("Hören"),
    SPONTANEOUS_SPEAKING("Spontan"),
    NATIVE_MEDIA_IMMERSION("Echt-Podcast"),
    SRS_VOCAB_BURST("Satzrahmen"),
    TEXTBOOK_VISUAL_BLUEPRINT("Satzbau"),
    LIVE_TACTICAL_TRANSFER("Transfer"),
    DELAYED_TRANSFER("Transfer"),
    // 14 Dec 2026 (Feature.ECHTES_TEMPO_STEP): one real native-speed clip, a few lines heard and said back.
    NATIVE_SPEED_ECHO("Echtes Tempo")
}

/**
 * Real-time content modification overlay synthesized by DiagnosticController
 * to adapt difficulty, acoustic speed, production constraints, and scaffolding on the fly.
 */
data class BeatAdaptationSpec(
    val adaptationBadge: String,
    val modifiedConstraintDe: String,
    val targetLatencySeconds: Int = 7,
    val recommendedAudioRate: Float = 1.15f,
    val scaffoldingLevel: Int = 1 // 0 = Zero-Hint C1+ Pressure, 1 = Precision Contrast, 2 = Fatigue-Adjusted Guided
)

data class EnginePrecisionTelemetry(
    val diagnosticPrecisionPercent: Int = 74,
    val automaticityIndexPercent: Int? = null,
    val meanRetrievabilityPercent: Int? = null,
    val medianResponseSeconds: Float? = null,
    val translationRiskDetected: Boolean = false,
    val reorderedSectorsReason: String = "",
    val activeContentModificationsCount: Int = 0
)

/**
 * Commander Mode Overrides allowing the learner to take manual control over
 * focus pillar, active daily sector mix, audio tempo, and difficulty pressure.
 */
data class CommanderOverrideConfig(
    val commanderEnabled: Boolean = false,
    val pinnedFocusPillar: C1Pillar? = null,
    val enabledBeatTypes: Set<DailyBeatType> = DailyBeatType.entries.toSet(),
    val audioSpeedBias: Float = 1.0f,
    val difficultyOffset: Int = 0
)

/**
 * Visible diagnostic decision entry rendered live in the Engine Cockpit.
 */
data class ControllerDecisionEvent(
    val titleDe: String,
    val detailDe: String,
    val metricBadge: String,
    val isOverride: Boolean = false
)

data class LearningOutcomeSummary(
    val assessmentCount: Int,
    val averageScorePercent: Int?,
    val latestScorePercent: Int?,
    val modelVersions: List<String>
)

data class LearningTrendPoint(
    val weekStartEpochMs: Long,
    val averageScorePercent: Int,
    val observationCount: Int
)

data class DailySessionBeat(
    val id: String,
    val sectorNumber: Int,
    val beatType: DailyBeatType,
    val title: String,
    val controllerReason: String,
    val estimatedMinutes: Int,
    val targetPillar: C1Pillar,
    val evPerMinute: Float = 0f,
    val adaptation: BeatAdaptationSpec? = null,
    val personalizedExercise: PersonalizedExercise? = null,
    val mediaMission: MediaImmersionMission? = null,
    val repoUnit: PrioritizedRepoUnit? = null,
    val srsCards: List<PrioritizedSrsCard> = emptyList(),
    val quizProbes: List<C1QuizItem> = emptyList(),
    val footballScenario: FootballTacticalScenario? = null,
    val mediationScenario: MediationScenarioItem? = null,
    val writingPrompt: WritingPromptSpec? = null,
    val readingPassage: C1ReadingPassage? = null,
    val authenticListeningMission: AuthenticListeningMission? = null,
    val remediationPlan: AdaptiveRemediationPlan? = null,
    val adaptiveTask: AdaptiveLearningTaskEntity? = null,
    val adaptiveProductionPrompts: List<AdaptiveProductionPrompt> = emptyList(),
    val authenticLessonId: String? = null,
    val authenticLessonStageId: String? = null,
    val authenticLessonStageOrdinal: Int? = null,
    // Topic image for the beat's visual card (the owner's visual rule). Carried
    // from the anchor resource's own image; never stock, never off-topic.
    // Renders only with its credit line; icon band is the honest fallback.
    val anchorImageUrl: String? = null,
    val anchorImageCreditDe: String? = null,
    // Connected daily session (owner spec 24 Nov, §7.8–7.14): each beat carries
    // its phase in the one-topic learning loop, the session objective and the
    // authentic anchor id that ties reading/listening/vocabulary together.
    val sessionPhase: SessionPhase? = null,
    val sessionProfileId: String? = null,
    val sessionObjectiveDe: String? = null,
    val sessionAnchorId: String? = null,
    /** Content-derived expected play time; null keeps legacy authored-minute fallback. */
    val playableDurationSeconds: Int? = null,
    // Source-linked provenance (Task 2): set ONLY when this beat is genuinely
    // derived from the session's selected authentic anchor. A beat merely
    // sharing the thematic topic keeps a null value — the anchor/topic is
    // thematic, but source identity is not claimed. This keeps the displayed
    // anchor truthful and lets linked activities retain their provenance.
    val sourceLinkedAnchorId: String? = null,
    val sourceProvenanceDe: String? = null,
    // Truth in module offers (item 23 follow-up): an SRS beat offers the target
    // pillar's curriculum module only when a genuine curriculum or AI card of
    // that pillar drives the slice. A slice whose only targetPillar members are
    // learner-saved words carries placeholder taxonomy (NOMEN_VERB), and offering
    // that pillar's module would be unrelated content. True everywhere else.
    val offersCurriculumModule: Boolean = true,
    /**
     * Visual support this beat can render, stamped by the session
     * generator (StintSequenceOptimizer.visualSupportFor). Null = the beat
     * carries no data a visual component could render from.
     */
    val visualSupport: VisualSupportKind? = null,
    /**
     * Discussion topic carried by a discussion beat, if any. Null = this
     * beat is not a discussion. The DISCUSSION_MAP stamp fires only when
     * this is set; the discussion producer (DiscussionBeatProducer, wired
     * into StintSequenceOptimizer.buildOptimalStint) sets it on one
     * SPONTANEOUS_SPEAKING candidate per session.
     */
    val discussionTopic: DiscussionTopic? = null,
    /**
     * Real publisher video attached to a listening beat (8 Dec 2026). Null = no video today (offline, empty
     * pool, or not a listening day). Never changes beat count, order or id.
     */
    val realVideo: RealVideoAttachment? = null,
    /**
     * Real text of the day (8 Dec 2026), offered as a collapsed "Text des Tages" card with a few exercises. Null = none today
     * (nothing cached, nothing fitting). Never changes beat count, order or id.
     */
    val realText: RealTextAttachment? = null,
    /**
     * Id of the native-speed clip (assets native_speed/clips.json) an [DailyBeatType.NATIVE_SPEED_ECHO] beat plays; the
     * player resolves it. Null on every other beat.
     */
    val nativeSpeedClipId: String? = null,
    /** Persisted lesson navigation that creates no measured learning evidence. */
    val authenticPracticeOnly: Boolean = false
)

/** A real text (cached article or Originaltext) for the daily card; credit is always shown, [band] is the "Schätzung" or null. */
data class RealTextAttachment(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceUrl: String,
    val text: String,
    val band: TextLevelEstimator.Band? = null,
    /** Why the ranker chose this text for the learner (real counts only, see [ResourceRoiRanker]); null when not ranked. */
    val whyDe: String? = null,
    /** What the text is: an article body, or the transcript of a video / podcast that plays in the app. */
    val media: StudyMediaKind = StudyMediaKind.ARTICLE,
    /** YouTube video id when [media] is VIDEO from a channel (official embed player in the app). */
    val youTubeId: String? = null,
    /** Direct publisher audio/video file for in-app playback when known. */
    val mediaUrl: String? = null,
    /** Provenance notice of a transcript (publisher captions, automatic captions); shown next to the source credit. */
    val noticeDe: String? = null,
    /** Publisher transcript URL of a PODCAST, so the in-app player can show the same transcript while playing. */
    val transcriptUrl: String? = null,
    /** Spoken register of the source (feed registry / channel tags); null = not known. Articles are written standard German. */
    val register: TextRegister? = null
)

/**
 * Register of a study text's source (12 Dec 2026). The owner's stated weak spot is fast, informal everyday speech, so the
 * ranker can favour [INFORMAL] spoken material, see [ResourceRoiRanker.REGISTER_BONUS_INFORMAL].
 */
enum class TextRegister(val labelDe: String) {
    STANDARD("Standardsprache"),
    MIXED("locker bis sachlich"),
    INFORMAL("umgangssprachlich");

    companion object {
        /** Maps the feed registry values ("umgangssprachlich", "gemischt", "standardsprachlich"); anything else is null. */
        fun fromFeed(value: String?): TextRegister? = when (value?.trim()?.lowercase()) {
            "umgangssprachlich" -> INFORMAL
            "gemischt" -> MIXED
            "standardsprachlich" -> STANDARD
            else -> null
        }
    }
}

/** Medium of a [RealTextAttachment]; transcripts of VIDEO and PODCAST go through the same vet/rank/extract path as articles. */
enum class StudyMediaKind(val headerDe: String) {
    ARTICLE("TEXT DES TAGES"),
    VIDEO("VIDEO DES TAGES"),
    PODCAST("PODCAST DES TAGES")
}

/** A publisher video file (permitted direct media only) offered next to a listening beat; credit is always shown. */
data class RealVideoAttachment(
    val id: String,
    val title: String,
    val sourceName: String,
    val pageUrl: String,
    val videoUrl: String,
    /** Set for a YouTube channel video (official IFrame embed only); [videoUrl] is then the embed URL, not a direct file. */
    val youTubeId: String? = null,
    /** Interest topics declared by the source (YouTube channel registry); added to the keyword topics of the title. */
    val topics: Set<String> = emptySet()
)

data class MasterControlState(
    val overallC1Index: Float,
    val cefrLevel: String,
    val functionalC1ReadinessPercent: Int,
    val examReadinessPercent: Int,
    val precisionTelemetry: EnginePrecisionTelemetry = EnginePrecisionTelemetry(),
    val selectedContextTrack: ContextTrack,
    val isAutoRotateTrack: Boolean = true,
    val strategyMode: ControllerStrategyMode,
    val cognitiveLoad: CognitiveLoadLevel,
    val calibrated: Boolean,
    val paretoSummary: ParetoSummary,
    val pillarSnapshots: List<PillarDiagnosticSnapshot>,
    val stagesRoadmap: List<RoadmapStageGroup>,
    val prioritizedRepoUnits: List<PrioritizedRepoUnit>,
    val personalizedLibrary: PersonalizedLibraryBundle,
    val prioritizedPersonalizedExercises: List<PrioritizedPersonalizedExercise>,
    val mediaMissions: List<MediaImmersionMission> = emptyList(),
    val yearAuditReport: YearReleaseAuditReport? = null,
    val conversations: List<ConversationScenarioItem>,
    val mediations: List<MediationScenarioItem>,
    val footballScenarios: List<FootballTacticalScenario>,
    val errorStats: List<ErrorArchetypeSnapshot>,
    val dominantErrorArchetype: ErrorArchetype?,
    val unresolvedMistakes: List<MistakeLedgerEntity>,
    val resolvedMistakes: List<MistakeLedgerEntity> = emptyList(),
    val prunedItems: List<PrunedContentEntity>,
    val directive: ControllerDirective,
    val dailySessionQueue: List<DailySessionBeat> = emptyList(),
    /** Planner blueprint with structured reasons ("Warum heute"); null when the day is a pre-composed journey. */
    val sessionPlan: DailySessionBlueprint? = null,
    val orderedModules: List<PrioritizedModule>,
    val orderedSrsCards: List<PrioritizedSrsCard>,
    /** Cards available for recall practice, INCLUDING first-time introductions
     * (no SRS row counts as due). Queue scheduling semantics; unchanged. */
    val dueSrsCount: Int,
    /** Genuinely due reviews: has SRS state AND is due now / retrievability <= 90%. */
    val reviewDueSrsCount: Int = 0,
    /** First-time introductions available now (never studied, no SRS row). */
    val newSrsCount: Int = 0,
    val dailyGoalMinutes: Int,
    val minutesToday: Int,
    val streakDays: Int,
    val totalXp: Int,
    val aiDiagnosticBriefing: String,
    val commanderConfig: CommanderOverrideConfig = CommanderOverrideConfig(),
    val decisionFeed: List<ControllerDecisionEvent> = emptyList(),
    val skillEvidence: List<SkillEvidenceSnapshot> = emptyList(),
    /** Longitudinal evidence answers for the coach's seven questions (spec 25 Nov 2026). */
    val learnerEvidenceReport: LearnerEvidenceEngine.LearnerEvidenceReport? = null,
    val contentLibrarySummary: ContentAssetPipeline.ContentAssetLibrarySummary? = null,
    /** Per-pillar exam-readiness forecast: mastery minus uncertainty discount. */
    val pillarReadiness: List<PillarReadiness> = emptyList(),
    val remediationPlan: AdaptiveRemediationPlan? = null,
    val activeAdaptiveTask: AdaptiveLearningTaskEntity? = null,
    val activeAdaptiveProductionPrompts: List<AdaptiveProductionPrompt> = emptyList(),
    val errorPatternDiagnoses: List<ErrorPatternDiagnosis> = emptyList(),
    val recentStudyDaysActive: List<Boolean> = List(7) { false },
    val hasScoredSkillEvidence: Boolean = false,
    val scoredAssessmentCount: Int = 0,
    val scoredSkillCount: Int = 0,
    val hasFunctionalReadinessEvidence: Boolean = false,
    val hasExamReadinessEvidence: Boolean = false,
    // Current, playable candidates only; never hold a stale copy of generated content.
    val availableSessionBeats: List<DailySessionBeat> = emptyList(),
    val manualSessionQueueActive: Boolean = false,
    /** The actual UI queue’s rotation, so a debrief never displays a stale queue as next. */
    val dailyStintOffset: Int = 0,
    /** Saved vocabulary words, for inline Antique Gold glow in transcripts and readers. (29 Nov 2026: was "lime" — corrected; the words render via TappableGermanText's primaryAccent highlight, Antique Gold #D2A452. Comment only.) */
    val savedVocabularyWords: List<String> = emptyList()
)

/**
 * Exit-competency phrasing per skill: what "demonstrated" means for the
 * profile/stats surface. Progress is valid scored evidence, never completion.
 */
fun C1SkillDomain.exitCompetencyLabelDe(): String = when (this) {
    C1SkillDomain.LISTENING -> "Einem Podcast oder Radiobeitrag ohne mentales Übersetzen folgen"
    C1SkillDomain.READING -> "Einen anspruchsvollen Artikel flüssig lesen und Implizites erschließen"
    C1SkillDomain.SPEAKING -> "In einer ernsthaften Diskussion spontan bestehen"
    C1SkillDomain.WRITING -> "Eine strukturierte Stellungnahme mit sauberer Registersteuerung schreiben"
    C1SkillDomain.GRAMMAR -> "C1-Strukturen (Nominalisierung, Konjunktiv, Satzgefüge) sicher steuern"
    C1SkillDomain.VOCABULARY -> "Kollokationen und feste Wendungen treffsicher einsetzen"
    C1SkillDomain.PRAGMATICS -> "Ton, Register und Höflichkeitsstrategien situationsgerecht wählen"
    C1SkillDomain.TRANSFER -> "Gelerntes verzögert und in neuen Kontexten anwenden"
    C1SkillDomain.COLLOCATIONS -> "Feste Wortverbindungen treffsicher und registergerecht kombinieren"
    C1SkillDomain.RETENTION -> "Inhalte nach Tagen noch zuverlässig abrufen"
}

data class DemonstratedCompetency(
    val skill: C1SkillDomain,
    val competencyLabelDe: String,
    val averageScorePercent: Int,
    val assessmentCount: Int,
    val lastObservedAt: Long?
)

/** Where the learner stands in a track's continuing story (narrative persistence). */
data class StoryArcState(
    val arcTitleDe: String,
    val recurringCharacterDe: String,
    val chapter: Int,
    val totalChapters: Int,
    val summaryDe: String
)

data class RetiredErrorPattern(
    val archetypeId: String,
    val pillarId: String,
    val wrongExample: String,
    val correctForm: String,
    val occurrences: Int,
    val remediationPasses: Int
)

data class MistakeExample(
    val wrongChoice: String,
    val correctForm: String,
    val contextSnippet: String,
    val occurrences: Int
)

data class PillarWeaknessEvidence(
    val pillar: C1Pillar,
    val mastery: Float,
    val accuracyPercent: Int,
    val targetDifficultyTier: Int,
    val openMistakeExamples: List<MistakeExample>,
    val evidenceSummaryDe: String,
    // 26 Nov 2026 (Instinct): exposed so UI can label unassessed pillars as estimates.
    // When 0, accuracyPercent is the temporal mastery prior, not measured accuracy.
    val attemptsCount: Int = 0
)

/**
 * Proficiency-evidence projection of [MasterControlState] for the profile/stats
 * surface: demonstrated competencies (valid scored evidence only), retired
 * error patterns, and remaining weaknesses with their evidence. Practice
 * activity (XP, minutes, completions) is deliberately excluded.
 */
data class ProficiencyProfileSnapshot(
    val demonstratedCompetencies: List<DemonstratedCompetency>,
    val retiredErrorPatterns: List<RetiredErrorPattern>,
    val remainingWeaknesses: List<PillarWeaknessEvidence>,
    val validScoredSkillCount: Int,
    val generatedAt: Long
)

fun MasterControlState.toProficiencyProfile(
    now: Long = System.currentTimeMillis()
): ProficiencyProfileSnapshot {
    val demonstrated = skillEvidence
        .filter { it.assessmentCount >= 2 && (it.averageScorePercent ?: 0) >= 70 }
        .sortedByDescending { it.averageScorePercent }
        .map { ev ->
            DemonstratedCompetency(
                skill = ev.skill,
                competencyLabelDe = ev.skill.exitCompetencyLabelDe(),
                averageScorePercent = ev.averageScorePercent ?: 0,
                assessmentCount = ev.assessmentCount,
                lastObservedAt = ev.lastObservedAt
            )
        }

    val retired = resolvedMistakes
        .filter { it.remediationPasses >= 1 }
        .sortedWith(compareBy({ it.pillarId }, { it.archetypeId }))
        .map { m ->
            RetiredErrorPattern(
                archetypeId = m.archetypeId,
                pillarId = m.pillarId,
                wrongExample = m.wrongChoice,
                correctForm = m.correctForm,
                occurrences = m.occurrences,
                remediationPasses = m.remediationPasses
            )
        }

    val weaknesses = pillarSnapshots
        .map { snap ->
            val open = unresolvedMistakes.filter { it.pillarId == snap.pillar.id }
            snap to open
        }
        .filter { (snap, open) -> snap.mastery < 72f || open.isNotEmpty() }
        .sortedWith(
            compareByDescending<Pair<PillarDiagnosticSnapshot, List<MistakeLedgerEntity>>> { (snap, _) -> 100f - snap.mastery }
                .thenByDescending { (_, open) -> open.size }
        )
        .map { (snap, open) ->
            PillarWeaknessEvidence(
                pillar = snap.pillar,
                mastery = snap.mastery,
                accuracyPercent = snap.accuracyPercent,
                targetDifficultyTier = snap.targetDifficultyTier,
                openMistakeExamples = open.take(2).map { m ->
                    MistakeExample(
                        wrongChoice = m.wrongChoice,
                        correctForm = m.correctForm,
                        contextSnippet = m.contextSnippet,
                        occurrences = m.occurrences
                    )
                },
                // 26 Nov 2026 (Instinct): with zero attempts the % is the mastery prior,
                // not demonstrated accuracy, so the label must say estimate (Schätzung).
                evidenceSummaryDe = buildString {
                    if (open.isNotEmpty()) {
                        append(open.size)
                        append(if (open.size == 1) " ungelöster Fehler" else " ungelöste Fehler")
                    } else {
                        append("Keine offenen Fehler")
                    }
                    if (snap.attemptsCount > 0) {
                        append(" · Genauigkeit ")
                        append(snap.accuracyPercent)
                        append(" % · ")
                        append(snap.attemptsCount)
                        append(if (snap.attemptsCount == 1) " gültiger Beleg" else " gültige Belege")
                    } else {
                        // 2 Dec 2026 (Instinct, audit G5): no invented estimate clause;
                        // zero-attempt pillars carry no percentage at all.
                        append(" · noch keine bewerteten Belege")
                    }
                },
                attemptsCount = snap.attemptsCount
            )
        }

    return ProficiencyProfileSnapshot(
        demonstratedCompetencies = demonstrated,
        retiredErrorPatterns = retired,
        remainingWeaknesses = weaknesses,
        validScoredSkillCount = skillEvidence.count { it.assessmentCount > 0 },
        generatedAt = now
    )
}
