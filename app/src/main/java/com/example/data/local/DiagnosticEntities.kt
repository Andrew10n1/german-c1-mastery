package com.example.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "pillar_mastery")
data class PillarMasteryEntity(
    @PrimaryKey val pillarId: String,
    val masteryScore: Float,
    val confidenceSigma: Float,
    val targetDifficultyTier: Int = 2,
    val attemptsCount: Int,
    val correctCount: Int,
    val recentStreak: Int,
    val visualSlidesCompleted: Int,
    val lastPracticedAt: Long,
    /** Completion is engagement evidence, not demonstrated language mastery. */
    @ColumnInfo(defaultValue = "0")
    val activityCompletionCount: Int = 0
)

@Entity(
    tableName = "assessment_results",
    // D14 (29 Nov 2026): queried by assessmentType (AVG(scorePercent) per type).
    indices = [Index(value = ["assessmentType"])]
)
data class AssessmentResultEntity(
    @PrimaryKey val assessmentId: String,
    val assessmentType: String,
    val pillarId: String?,
    val scorePercent: Int,
    val durationMs: Long?,
    val structuredPayload: String,
    val modelVersion: String,
    val provenance: String,
    val createdAt: Long,
    val rubricVersion: String = "legacy-unversioned"
)

@Entity(tableName = "speaking_benchmark_ratings")
data class SpeakingBenchmarkRatingEntity(
    @PrimaryKey val recordingId: String,
    val transcript: String,
    val promptId: String,
    val humanRaterId: String,
    val fluencyRating: Int,
    val pronunciationRating: Int,
    val interactionRating: Int,
    val notes: String,
    val createdAt: Long
)

@Entity(
    tableName = "learning_observations",
    // D14 (29 Nov 2026): queried by (taskType, itemVersion, createdAt).
    indices = [Index(value = ["taskType", "itemVersion", "createdAt"])]
)
data class LearningObservationEntity(
    @PrimaryKey val observationId: String,
    val sessionId: String?,
    val taskType: String,
    val itemVersion: String,
    val pillarId: String?,
    val scorePercent: Int?,
    val dimensionsJson: String,
    val rawEvidenceJson: String,
    val evaluatorVersion: String,
    val confidence: Float,
    val isValid: Boolean,
    val validityReason: String?,
    val promptId: String?,
    val recordingUri: String?,
    val createdAt: Long,
    val skillId: String? = null
)

@Entity(
    tableName = "adaptive_learning_tasks",
    indices = [
        Index(value = ["status", "dueAt"]),
        Index(value = ["skillId", "status"])
    ]
)
data class AdaptiveLearningTaskEntity(
    @PrimaryKey val taskId: String,
    val planId: String,
    val skillId: String,
    val targetPillarId: String,
    val evidenceCount: Int,
    val evidenceSummaryDe: String,
    val objectiveDe: String,
    val scaffoldingLevel: Int,
    val taskConstraintDe: String,
    val successCriteriaDe: String,
    val minimumScorePercent: Int,
    val maxAttempts: Int,
    val retryRuleDe: String,
    val delayedTransferTaskDe: String,
    val transferDelayHours: Int,
    val interventionType: String,
    val stage: String,
    val cycleNumber: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val dueAt: Long,
    val status: String,
    val sourceResourceTitle: String?,
    val sourceResourceUrl: String?,
    val sourceResourceSummary: String?,
    val sourceResourceAccessNote: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "adaptive_task_evidence",
    primaryKeys = ["taskId", "stage", "cycleNumber", "itemId"],
    indices = [Index(value = ["taskId", "stage", "cycleNumber"])]
)
data class AdaptiveTaskEvidenceEntity(
    val taskId: String,
    val stage: String,
    val cycleNumber: Int,
    val itemId: String,
    val isCorrect: Boolean,
    val scorePercent: Int? = null,
    val observedAt: Long
)

@Entity(
    tableName = "adaptive_task_prompts",
    primaryKeys = ["taskId", "stage", "cycleNumber", "promptIndex"],
    indices = [Index(value = ["taskId", "stage", "cycleNumber"])]
)
data class AdaptiveTaskPromptEntity(
    val taskId: String,
    val stage: String,
    val cycleNumber: Int,
    val promptIndex: Int,
    val promptId: String,
    val skillId: String,
    val titleDe: String,
    val contextDe: String,
    val instructionDe: String,
    val targetObjectiveDe: String,
    val sourceResourceTitle: String?,
    val sourceResourceUrl: String?,
    val sourceResourceAccessNote: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "speaking_recordings",
    // D14 (29 Nov 2026): queried by promptId.
    indices = [Index(value = ["promptId"])]
)
data class SpeakingRecordingEntity(
    @PrimaryKey val recordingId: String,
    val promptId: String,
    val taskType: String,
    val audioUri: String?,
    val transcript: String,
    val assessmentObservationId: String?,
    val evaluatorVersion: String,
    val createdAt: Long
)

@Entity(
    tableName = "writing_submissions",
    // D14 (29 Nov 2026): queried by promptId.
    indices = [Index(value = ["promptId"])]
)
data class WritingSubmissionEntity(
    @PrimaryKey val submissionId: String,
    val promptId: String,
    val writingType: String,
    val draftText: String,
    val feedbackJson: String,
    val rewrittenText: String?,
    val scorePercent: Int,
    val attemptNumber: Int,
    val createdAt: Long
)

@Entity(tableName = "error_patterns")
data class ErrorPatternEntity(
    @PrimaryKey val archetypeId: String,
    val errorCount: Int,
    val remediationCount: Int,
    val lastTriggeredAt: Long
)

@Entity(
    tableName = "srs_card_state",
    // D14 (29 Nov 2026): queried by nextReviewAt <= :now (due counts).
    indices = [Index(value = ["nextReviewAt"])]
)
data class SrsCardStateEntity(
    @PrimaryKey val cardId: String,
    val stabilityDays: Float,
    val difficulty: Float,
    val repetitions: Int,
    val lapses: Int,
    val nextReviewAt: Long,
    val lastQuality: Int,
    @ColumnInfo(defaultValue = "0") val lastReviewedAt: Long = 0L
)

@Entity(
    tableName = "mastery_events",
    indices = [
        Index(value = ["occurredAt"]),
        Index(value = ["eventType", "occurredAt"]),
        Index(value = ["observationId"])
    ]
)
data class MasteryEventEntity(
    @PrimaryKey val eventId: String,
    val eventType: String,
    val observationId: String?,
    val skillId: String?,
    val pillarId: String?,
    val scorePercent: Int?,
    val assisted: Boolean,
    val masteryBefore: Float?,
    val masteryAfter: Float?,
    val sigmaBefore: Float?,
    val sigmaAfter: Float?,
    val occurredAt: Long
)

@Entity(
    tableName = "diagnostic_session_logs",
    // D14 (29 Nov 2026): queried by timestamp >= :startedAt.
    indices = [Index(value = ["timestamp"])]
)
data class DiagnosticSessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val pillarId: String,
    val difficulty: Int,
    val isCorrect: Boolean,
    val responseTimeMs: Long,
    val archetypeId: String
)

@Entity(tableName = "controller_config")
data class ControllerConfigEntity(
    @PrimaryKey val id: Int = 1,
    val strategyModeId: String,
    val dailyGoalMinutes: Int,
    val minutesToday: Int,
    val streakDays: Int,
    val totalXp: Int,
    val lastActiveEpochDay: Long,
    val diagnosticCalibrated: Boolean,
    val selectedContextTrackId: String = "GENERAL",
    // StrategyModePolicy persistence counters: consecutive evaluations requesting repair /
    // consecutive recovered evaluations while in repair. Kept here so the mode survives
    // process death mid-gate instead of resetting the oscillation guard.
    val repairRequestSessions: Int = 0,
    val recoverySessions: Int = 0,
    // Consecutive evaluations in repair without a recovered one. At STUCK_REASSESS_SESSIONS
    // the controller flags difficulty/support for reassessment instead of holding the same
    // repair loop indefinitely.
    val repairStuckSessions: Int = 0
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val epochDay: Long,
    val activityCount: Int,
    val lastActivityAt: Long
)

@Entity(tableName = "mistake_ledger")
data class MistakeLedgerEntity(
    @PrimaryKey val mistakeKey: String,
    val sourceItemId: String,
    val pillarId: String,
    val archetypeId: String,
    val contextSnippet: String,
    val wrongChoice: String,
    val correctForm: String,
    val explanationDe: String,
    val occurrences: Int,
    val remediationPasses: Int,
    val isResolved: Boolean,
    val lastSeenAt: Long
)

@Entity(tableName = "pruned_content")
data class PrunedContentEntity(
    @PrimaryKey val contentId: String,
    val contentType: String, // "QUIZ", "VOCAB", "SLIDE"
    val pillarId: String,
    val titleLabel: String,
    val reason: String,
    val minutesSaved: Int,
    val prunedAt: Long
)

@Entity(tableName = "ai_generated_slides")
data class AiGeneratedSlideEntity(
    @PrimaryKey val id: String,
    val pillarId: String,
    val headline: String,
    val subheadline: String,
    val diagramTypeName: String,
    val formulaBefore: String,
    val formulaAfter: String,
    val highlightRule: String,
    val keyInsight: String,
    val microExampleDe: String,
    val microExampleGloss: String,
    val commonTrap: String,
    val createdAt: Long
)

@Entity(tableName = "ai_generated_vocab")
data class AiGeneratedVocabEntity(
    @PrimaryKey val id: String,
    val pillarId: String,
    val expression: String,
    val grammarTag: String,
    val register: String,
    val meaningEn: String,
    val exampleDe: String,
    val trapWarning: String,
    val visualHint: String,
    val diagramTypeName: String,
    val createdAt: Long
)

@Entity(tableName = "ai_generated_quiz")
data class AiGeneratedQuizEntity(
    @PrimaryKey val id: String,
    val pillarId: String,
    val difficulty: Int,
    val archetypeId: String,
    val promptDe: String,
    val contextSnippet: String,
    val option0: String,
    val option1: String,
    val option2: String,
    val option3: String,
    val correctIndex: Int,
    val explanationDe: String,
    val explanationEn: String,
    val trapNote: String,
    val createdAt: Long,
    val remediationTaskId: String? = null,
    val remediationStage: String? = null,
    val remediationCycle: Int? = null,
    val assessedSkillId: String? = null,
    val sourceResourceTitle: String? = null,
    val sourceResourceUrl: String? = null,
    val generatedContentKey: String? = null,
    val sourceResourceAccessNote: String? = null
)

@Entity(
    tableName = "generated_content_versions",
    indices = [
        Index(value = ["contentKey", "versionNumber"], unique = true),
        Index(value = ["contentKey", "createdAt"])
    ]
)
data class GeneratedContentVersionEntity(
    @PrimaryKey val versionId: String,
    val contentKey: String,
    val versionNumber: Int,
    val contentType: String,
    val payloadJson: String,
    val modelVersion: String,
    val promptVersion: String,
    val sourceResourceTitle: String?,
    val sourceResourceUrl: String?,
    val qualityStatus: String,
    val qualityDetails: String,
    val isActive: Boolean,
    val createdAt: Long
)

@Entity(
    tableName = "content_gate_results",
    indices = [Index(value = ["contentKey", "createdAt"])]
)
data class ContentGateResultEntity(
    @PrimaryKey val resultId: String,
    val contentKey: String,
    val versionNumber: Int,
    val qualityStatus: String,
    val checksJson: String,
    val evaluatorVersion: String,
    val createdAt: Long
)

@Entity(
    tableName = "controller_decision_records",
    indices = [Index(value = ["decisionType", "createdAt"])]
)
data class ControllerDecisionRecordEntity(
    @PrimaryKey val decisionId: String,
    val decisionType: String,
    val selectedAction: String,
    val rationale: String,
    val evidenceObservationIdsJson: String,
    val controllerVersion: String,
    val createdAt: Long,
    val confidence: Float = 1.0f,
    val metadataJson: String = "{}"
)

@Entity(
    tableName = "reading_mission_steps",
    primaryKeys = ["taskId", "stepNumber"],
    indices = [Index(value = ["taskId", "stepNumber"], unique = true)]
)
data class ReadingMissionStepEntity(
    val taskId: String,
    val stepNumber: Int,
    val stepId: String,
    val instruction: String,
    val status: String,
    val createdAt: Long
)

@Entity(
    tableName = "offline_assessment_queue",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["taskId", "stage", "cycleNumber"])
    ]
)
data class OfflineAssessmentQueueEntity(
    @PrimaryKey val queueId: String,
    val taskId: String,
    val stage: String,
    val cycleNumber: Int,
    val promptId: String,
    val response: String,
    val createdAt: Long,
    val attemptsCount: Int = 0
)

@Entity(tableName = "repo_unit_progress")
data class RepoUnitProgressEntity(
    @PrimaryKey val unitId: String,
    val masteryScore: Float,
    val visualDone: Boolean,
    val puzzleDone: Boolean,
    val bookDone: Boolean,
    val situationDone: Boolean,
    val lastPracticedAt: Long
)

@Entity(tableName = "story_arc_progress")
data class StoryArcProgressEntity(
    @PrimaryKey val contextTrack: String,
    val arcTitleDe: String,
    val recurringCharacterDe: String,
    val completedScenarioIds: String,
    val lastBeatAt: Long
)

/**
 * One learner turn in a discussion (completion run; MASTER-SPEC §19).
 * Durable form of [com.example.domain.engine.DiscussionTurn]: the topic
 * it argues, its position in that topic's turn order, the perspective
 * the learner chose for it (null = none chosen), and the reply text
 * verbatim. [recordedAt] is when the turn was SAVED, not taken — turns
 * carry no per-turn timestamp in memory. Completion is never stored:
 * it is re-derived from these rows by DiscussionProgress.
 */
@Entity(
    tableName = "discussion_turns",
    primaryKeys = ["topicId", "turnIndex"],
    indices = [Index(value = ["topicId"])]
)
data class DiscussionTurnEntity(
    val topicId: String,
    val turnIndex: Int,
    val perspectiveId: String?,
    val replyText: String,
    val recordedAt: Long
)
