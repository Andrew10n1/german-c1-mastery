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
    val sampleSovereignReactionDe: String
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
    val controllerDecisionHeadlineDe: String = ""
)
