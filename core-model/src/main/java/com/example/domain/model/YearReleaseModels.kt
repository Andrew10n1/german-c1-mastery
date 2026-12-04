package com.example.domain.model

data class AuditGapResolutionItem(
    val dimension: String,
    val previousStatus: String,
    val finalReleaseSolution: String,
    val itemCountDelivered: Int
)

data class GoetheExamModuleAudit(
    val moduleCode: String,
    val officialFormatDe: String,
    val targetedSubskillsDe: String,
    val embeddedPracticeCount: Int
)

data class YearReleaseAuditReport(
    val releaseVersion: String,
    val totalAnnualCapacityDays: Int,
    val totalMultiSpeakerScenarios: Int,
    val totalContextualVocabChunks: Int,
    val totalAdaptiveIrtProbes: Int,
    val totalTextbookUnits: Int,
    val totalLiveMediaMissions: Int,
    val audioArchitectureSummaryDe: String,
    val gapResolutions: List<AuditGapResolutionItem>,
    val goetheExamMatrix: List<GoetheExamModuleAudit>
)

data class MediaImmersionMission(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceType: String,
    val podcastFeedId: String,
    val externalUrl: String,
    val contextTrack: ContextTrack,
    val mappedPillar: C1Pillar,
    val difficulty: String,
    val goetheExamPartTag: String,
    val listeningMissionDe: String,
    val keyCollocationsToCatch: List<String>,
    val spokenFeaturesNoteDe: String,
    val checkQuestionDe: String,
    val checkOptions: List<String>,
    val correctOptionIndex: Int,
    val checkExplanationDe: String,
    val activeReactionPromptDe: String,
    val sampleSovereignReactionDe: String,
    val segmentStartSec: Int = -1,
    val segmentEndSec: Int = -1
)

data class AuthenticListeningMission(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceType: String,
    val authenticityVerified: Boolean = false,
    val speakerCount: Int = 1,
    val voiceVariety: String = "Nicht unabhängig verifiziert",
    val listeningConditions: String = "Natürlicher extern bereitgestellter Radiobeitrag",
    val podcastFeedId: String,
    val externalUrl: String,
    val audioUrl: String,
    val segmentStartSec: Int,
    val segmentEndSec: Int,
    val contextTrack: ContextTrack,
    val mappedPillar: C1Pillar,
    val difficulty: String,
    val goetheExamPartTag: String,
    val listeningMissionDe: String,
    val keyCollocationsToCatch: List<String>,
    val spokenFeaturesNoteDe: String,
    val comprehensionProbes: List<C1QuizItem>,
    val speakingReactionPromptDe: String,
    val writingTransferPromptDe: String,
    val transcriptDe: String,
    val transcriptEn: String,
    /**
     * Provenance of the transcript: PUBLISHER (real provider transcript),
     * AI_GENERATED (synthetic practice, never the authentic episode), NONE
     * (no transcript — listen without one). Defaults to UNKNOWN so missing
     * provenance fails closed at ContentTrustGate instead of being trusted.
     */
    val transcriptOrigin: String = "UNKNOWN",
    val publishedAt: Long
)

enum class ScenarioFormat(
    val id: String,
    val labelDe: String
) {
    WORKPLACE_BRANCHING("workplace_branching", "Arbeitsplatz-Simulation"),
    GOETHE_SPEAKEN_T1("goethe_speaking_t1", "Goethe Sprechen Teil 1 (Monolog)"),
    GOETHE_SPEAKEN_T2("goethe_speaking_t2", "Goethe Sprechen Teil 2 (Verhandlung)"),
    GOETHE_SPEAKEN_T1_SIM("goethe_speaking_t1_sim", "Goethe Sprechen T1 Simulation (ASR)"),
    GOETHE_SPEAKEN_T2_SIM("goethe_speaking_t2_sim", "Goethe Sprechen T2 Simulation (ASR)")
}

data class GoetheSpeakingScenario(
    val id: String,
    val format: ScenarioFormat,
    val topic: String,
    val promptDe: String,
    val expectedStructure: List<String>,
    val keyCollocations: List<String>,
    val followUpQuestions: List<String>,
    val rubricWeights: Map<String, Float>,
    val modelResponse: String,
    val contextTrack: ContextTrack,
    val difficulty: String
)

data class ReadingComprehensionTask(
    val type: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class C1ReadingPassage(
    val id: String,
    val domain: String,
    val textType: String,
    val cefrLevel: String,
    val wordCount: Int,
    val source: String,
    val title: String,
    val text: String,
    val comprehensionTasks: List<ReadingComprehensionTask>,
    /** Narrow reading (owner-approved, 4 Dec 2026, Instinct): topic/author series. */
    val seriesId: String? = null,
    val seriesTitle: String? = null,
    val seriesOrder: Int = 0,
    val seriesAuthor: String? = null
)

data class WritingPromptSpec(
    val id: String,
    val goethePart: String,
    val writingType: String = "FORMAL_STELLUNGNAHME",
    val topic: String,
    val promptDe: String,
    val requiredRegister: String,
    val minWords: Int,
    val targetCollocations: List<String>,
    val trapCollocations: List<String>,
    val modelResponse: String,
    val rubricVersion: String,
    val contextTrack: ContextTrack,
    val difficulty: String
)

data class PhoneticFocusWord(
    val word: String,
    val ipa: String,
    val focusArea: String,
    val tipDe: String
)

data class C1SpeakingPromptSpec(
    val id: String,
    val title: String,
    val targetSentence: String,
    val category: String,
    val contextBrief: String,
    val difficultyLevel: String,
    val phoneticFocusWords: List<PhoneticFocusWord>,
    val audioPromptSpeed: Float,
    /** Fachgebiet ids and topic names for PersonalisationProfile.pick() (3 Dec 2026, Instinct). */
    val tags: Set<String> = emptySet(),
    /** Informell variant of the target sentence; blank = none authored. */
    val targetSentenceInformell: String = ""
)

data class AssessmentPart(
    val partId: String,
    val kind: String,
    val instructionDe: String,
    val minWords: Int = 0,
    val rubricDescriptors: List<String>
)

data class C1AssessmentTask(
    val taskId: String,
    val stream: String,
    val context: String,
    val title: String,
    val sourceReading: String,
    val sourceListening: String,
    val parts: List<AssessmentPart>,
    val reviewerChecklist: List<String>,
    val modelResponse: String = ""
)

data class DialogueSpeakerSpec(
    val label: String,
    val roleDe: String,
    val personalityNote: String
)

data class C1OwnedDialogueBrief(
    val id: String,
    val situation: String,
    val context: String,
    val speakers: List<DialogueSpeakerSpec>,
    val targetSignals: List<String>,
    val requirements: List<String>
)

data class PostSessionAdaptationSummary(
    val completedSectorsCount: Int,
    val sessionAccuracyPercent: Int?,
    val medianLatencySeconds: Float?,
    val strategyModeAfter: ControllerStrategyMode,
    val strategyChanged: Boolean,
    val adjustedPillarsSummary: List<String>,
    val prunedLowRoiCount: Int,
    val primaryAdaptationReasonDe: String,
    val nextStintPreviewTitles: List<String>,
    val aiOptimizationTriggered: Boolean,
    val plannedDurationMinutes: Int = 0,
    val elapsedDurationMinutes: Int = 0,
    val scoredAssessmentCount: Int = 0,
    val averageScorePercent: Int? = null,
    val previousComparableScorePercent: Int? = null,
    val comparableScoreChangePoints: Int? = null,
    val retentionReviewCount: Int = 0,
    val retentionAccuracyPercent: Int? = null,
    val transferAssessmentCount: Int = 0,
    val transferAverageScorePercent: Int? = null,
    val c1TrajectoryPercent: Int = 0,
    val functionalC1AfterPercent: Int = 0,
    val examReadinessAfterPercent: Int = 0,
    val cefrLevelAfter: String = "C1.1",
    val weakestPillarLabel: String = "",
    val strongestPillarLabel: String = "",
    val unresolvedMistakesCount: Int = 0,
    val automaticityVerdictDe: String = "",
    val controllerDecisionHeadlineDe: String = "",
    /** Evidence-based AI Coach Debrief shown after the session (§7.15–7.20). */
    val coachDebrief: com.example.domain.engine.CoachDebrief? = null,
    /** What the next session actually inherits from the learner's debrief answer (§7.19). */
    val coachAdjustmentSummaryDe: String? = null
)
