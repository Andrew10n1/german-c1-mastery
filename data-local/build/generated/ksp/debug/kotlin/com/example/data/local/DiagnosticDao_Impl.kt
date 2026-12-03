package com.example.`data`.local

import androidx.collection.ArrayMap
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.appendPlaceholders
import androidx.room.util.getColumnIndex
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performInTransactionSuspending
import androidx.room.util.performSuspending
import androidx.room.util.recursiveFetchArrayMap
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Float
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlin.text.StringBuilder
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class DiagnosticDao_Impl(
  __db: RoomDatabase,
) : DiagnosticDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfMasteryEventEntity: EntityInsertAdapter<MasteryEventEntity>

  private val __insertAdapterOfDailyActivityEntity: EntityInsertAdapter<DailyActivityEntity>

  private val __insertAdapterOfAdaptiveLearningTaskEntity:
      EntityInsertAdapter<AdaptiveLearningTaskEntity>

  private val __insertAdapterOfAdaptiveTaskPromptEntity:
      EntityInsertAdapter<AdaptiveTaskPromptEntity>

  private val __insertAdapterOfAdaptiveTaskEvidenceEntity:
      EntityInsertAdapter<AdaptiveTaskEvidenceEntity>

  private val __insertAdapterOfLearningObservationEntity:
      EntityInsertAdapter<LearningObservationEntity>

  private val __insertAdapterOfSpeakingRecordingEntity: EntityInsertAdapter<SpeakingRecordingEntity>

  private val __insertAdapterOfWritingSubmissionEntity: EntityInsertAdapter<WritingSubmissionEntity>

  private val __insertAdapterOfAssessmentResultEntity: EntityInsertAdapter<AssessmentResultEntity>

  private val __insertAdapterOfSpeakingBenchmarkRatingEntity:
      EntityInsertAdapter<SpeakingBenchmarkRatingEntity>

  private val __insertAdapterOfPillarMasteryEntity: EntityInsertAdapter<PillarMasteryEntity>

  private val __insertAdapterOfErrorPatternEntity: EntityInsertAdapter<ErrorPatternEntity>

  private val __insertAdapterOfSrsCardStateEntity: EntityInsertAdapter<SrsCardStateEntity>

  private val __insertAdapterOfDiagnosticSessionLogEntity:
      EntityInsertAdapter<DiagnosticSessionLogEntity>

  private val __insertAdapterOfControllerConfigEntity: EntityInsertAdapter<ControllerConfigEntity>

  private val __insertAdapterOfMistakeLedgerEntity: EntityInsertAdapter<MistakeLedgerEntity>

  private val __insertAdapterOfPrunedContentEntity: EntityInsertAdapter<PrunedContentEntity>

  private val __insertAdapterOfAiGeneratedSlideEntity: EntityInsertAdapter<AiGeneratedSlideEntity>

  private val __insertAdapterOfAiGeneratedVocabEntity: EntityInsertAdapter<AiGeneratedVocabEntity>

  private val __insertAdapterOfAiGeneratedQuizEntity: EntityInsertAdapter<AiGeneratedQuizEntity>

  private val __insertAdapterOfGeneratedContentVersionEntity:
      EntityInsertAdapter<GeneratedContentVersionEntity>

  private val __insertAdapterOfContentGateResultEntity: EntityInsertAdapter<ContentGateResultEntity>

  private val __insertAdapterOfControllerDecisionRecordEntity:
      EntityInsertAdapter<ControllerDecisionRecordEntity>

  private val __insertAdapterOfControllerDecisionRecordEntity_1:
      EntityInsertAdapter<ControllerDecisionRecordEntity>

  private val __insertAdapterOfReadingMissionStepEntity:
      EntityInsertAdapter<ReadingMissionStepEntity>

  private val __insertAdapterOfOfflineAssessmentQueueEntity:
      EntityInsertAdapter<OfflineAssessmentQueueEntity>

  private val __insertAdapterOfRepoUnitProgressEntity: EntityInsertAdapter<RepoUnitProgressEntity>

  private val __insertAdapterOfStoryArcProgressEntity: EntityInsertAdapter<StoryArcProgressEntity>

  private val __insertAdapterOfDiscussionTurnEntity: EntityInsertAdapter<DiscussionTurnEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfMasteryEventEntity = object : EntityInsertAdapter<MasteryEventEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `mastery_events` (`eventId`,`eventType`,`observationId`,`skillId`,`pillarId`,`scorePercent`,`assisted`,`masteryBefore`,`masteryAfter`,`sigmaBefore`,`sigmaAfter`,`occurredAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: MasteryEventEntity) {
        statement.bindText(1, entity.eventId)
        statement.bindText(2, entity.eventType)
        val _tmpObservationId: String? = entity.observationId
        if (_tmpObservationId == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpObservationId)
        }
        val _tmpSkillId: String? = entity.skillId
        if (_tmpSkillId == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpSkillId)
        }
        val _tmpPillarId: String? = entity.pillarId
        if (_tmpPillarId == null) {
          statement.bindNull(5)
        } else {
          statement.bindText(5, _tmpPillarId)
        }
        val _tmpScorePercent: Int? = entity.scorePercent
        if (_tmpScorePercent == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpScorePercent.toLong())
        }
        val _tmp: Int = if (entity.assisted) 1 else 0
        statement.bindLong(7, _tmp.toLong())
        val _tmpMasteryBefore: Float? = entity.masteryBefore
        if (_tmpMasteryBefore == null) {
          statement.bindNull(8)
        } else {
          statement.bindDouble(8, _tmpMasteryBefore.toDouble())
        }
        val _tmpMasteryAfter: Float? = entity.masteryAfter
        if (_tmpMasteryAfter == null) {
          statement.bindNull(9)
        } else {
          statement.bindDouble(9, _tmpMasteryAfter.toDouble())
        }
        val _tmpSigmaBefore: Float? = entity.sigmaBefore
        if (_tmpSigmaBefore == null) {
          statement.bindNull(10)
        } else {
          statement.bindDouble(10, _tmpSigmaBefore.toDouble())
        }
        val _tmpSigmaAfter: Float? = entity.sigmaAfter
        if (_tmpSigmaAfter == null) {
          statement.bindNull(11)
        } else {
          statement.bindDouble(11, _tmpSigmaAfter.toDouble())
        }
        statement.bindLong(12, entity.occurredAt)
      }
    }
    this.__insertAdapterOfDailyActivityEntity = object : EntityInsertAdapter<DailyActivityEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `daily_activity` (`epochDay`,`activityCount`,`lastActivityAt`) VALUES (?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DailyActivityEntity) {
        statement.bindLong(1, entity.epochDay)
        statement.bindLong(2, entity.activityCount.toLong())
        statement.bindLong(3, entity.lastActivityAt)
      }
    }
    this.__insertAdapterOfAdaptiveLearningTaskEntity = object :
        EntityInsertAdapter<AdaptiveLearningTaskEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `adaptive_learning_tasks` (`taskId`,`planId`,`skillId`,`targetPillarId`,`evidenceCount`,`evidenceSummaryDe`,`objectiveDe`,`scaffoldingLevel`,`taskConstraintDe`,`successCriteriaDe`,`minimumScorePercent`,`maxAttempts`,`retryRuleDe`,`delayedTransferTaskDe`,`transferDelayHours`,`interventionType`,`stage`,`cycleNumber`,`attemptedCount`,`correctCount`,`dueAt`,`status`,`sourceResourceTitle`,`sourceResourceUrl`,`sourceResourceSummary`,`sourceResourceAccessNote`,`createdAt`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AdaptiveLearningTaskEntity) {
        statement.bindText(1, entity.taskId)
        statement.bindText(2, entity.planId)
        statement.bindText(3, entity.skillId)
        statement.bindText(4, entity.targetPillarId)
        statement.bindLong(5, entity.evidenceCount.toLong())
        statement.bindText(6, entity.evidenceSummaryDe)
        statement.bindText(7, entity.objectiveDe)
        statement.bindLong(8, entity.scaffoldingLevel.toLong())
        statement.bindText(9, entity.taskConstraintDe)
        statement.bindText(10, entity.successCriteriaDe)
        statement.bindLong(11, entity.minimumScorePercent.toLong())
        statement.bindLong(12, entity.maxAttempts.toLong())
        statement.bindText(13, entity.retryRuleDe)
        statement.bindText(14, entity.delayedTransferTaskDe)
        statement.bindLong(15, entity.transferDelayHours.toLong())
        statement.bindText(16, entity.interventionType)
        statement.bindText(17, entity.stage)
        statement.bindLong(18, entity.cycleNumber.toLong())
        statement.bindLong(19, entity.attemptedCount.toLong())
        statement.bindLong(20, entity.correctCount.toLong())
        statement.bindLong(21, entity.dueAt)
        statement.bindText(22, entity.status)
        val _tmpSourceResourceTitle: String? = entity.sourceResourceTitle
        if (_tmpSourceResourceTitle == null) {
          statement.bindNull(23)
        } else {
          statement.bindText(23, _tmpSourceResourceTitle)
        }
        val _tmpSourceResourceUrl: String? = entity.sourceResourceUrl
        if (_tmpSourceResourceUrl == null) {
          statement.bindNull(24)
        } else {
          statement.bindText(24, _tmpSourceResourceUrl)
        }
        val _tmpSourceResourceSummary: String? = entity.sourceResourceSummary
        if (_tmpSourceResourceSummary == null) {
          statement.bindNull(25)
        } else {
          statement.bindText(25, _tmpSourceResourceSummary)
        }
        val _tmpSourceResourceAccessNote: String? = entity.sourceResourceAccessNote
        if (_tmpSourceResourceAccessNote == null) {
          statement.bindNull(26)
        } else {
          statement.bindText(26, _tmpSourceResourceAccessNote)
        }
        statement.bindLong(27, entity.createdAt)
        statement.bindLong(28, entity.updatedAt)
      }
    }
    this.__insertAdapterOfAdaptiveTaskPromptEntity = object :
        EntityInsertAdapter<AdaptiveTaskPromptEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `adaptive_task_prompts` (`taskId`,`stage`,`cycleNumber`,`promptIndex`,`promptId`,`skillId`,`titleDe`,`contextDe`,`instructionDe`,`targetObjectiveDe`,`sourceResourceTitle`,`sourceResourceUrl`,`sourceResourceAccessNote`,`createdAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AdaptiveTaskPromptEntity) {
        statement.bindText(1, entity.taskId)
        statement.bindText(2, entity.stage)
        statement.bindLong(3, entity.cycleNumber.toLong())
        statement.bindLong(4, entity.promptIndex.toLong())
        statement.bindText(5, entity.promptId)
        statement.bindText(6, entity.skillId)
        statement.bindText(7, entity.titleDe)
        statement.bindText(8, entity.contextDe)
        statement.bindText(9, entity.instructionDe)
        statement.bindText(10, entity.targetObjectiveDe)
        val _tmpSourceResourceTitle: String? = entity.sourceResourceTitle
        if (_tmpSourceResourceTitle == null) {
          statement.bindNull(11)
        } else {
          statement.bindText(11, _tmpSourceResourceTitle)
        }
        val _tmpSourceResourceUrl: String? = entity.sourceResourceUrl
        if (_tmpSourceResourceUrl == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpSourceResourceUrl)
        }
        val _tmpSourceResourceAccessNote: String? = entity.sourceResourceAccessNote
        if (_tmpSourceResourceAccessNote == null) {
          statement.bindNull(13)
        } else {
          statement.bindText(13, _tmpSourceResourceAccessNote)
        }
        statement.bindLong(14, entity.createdAt)
      }
    }
    this.__insertAdapterOfAdaptiveTaskEvidenceEntity = object :
        EntityInsertAdapter<AdaptiveTaskEvidenceEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `adaptive_task_evidence` (`taskId`,`stage`,`cycleNumber`,`itemId`,`isCorrect`,`scorePercent`,`observedAt`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AdaptiveTaskEvidenceEntity) {
        statement.bindText(1, entity.taskId)
        statement.bindText(2, entity.stage)
        statement.bindLong(3, entity.cycleNumber.toLong())
        statement.bindText(4, entity.itemId)
        val _tmp: Int = if (entity.isCorrect) 1 else 0
        statement.bindLong(5, _tmp.toLong())
        val _tmpScorePercent: Int? = entity.scorePercent
        if (_tmpScorePercent == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpScorePercent.toLong())
        }
        statement.bindLong(7, entity.observedAt)
      }
    }
    this.__insertAdapterOfLearningObservationEntity = object :
        EntityInsertAdapter<LearningObservationEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `learning_observations` (`observationId`,`sessionId`,`taskType`,`itemVersion`,`pillarId`,`scorePercent`,`dimensionsJson`,`rawEvidenceJson`,`evaluatorVersion`,`confidence`,`isValid`,`validityReason`,`promptId`,`recordingUri`,`createdAt`,`skillId`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: LearningObservationEntity) {
        statement.bindText(1, entity.observationId)
        val _tmpSessionId: String? = entity.sessionId
        if (_tmpSessionId == null) {
          statement.bindNull(2)
        } else {
          statement.bindText(2, _tmpSessionId)
        }
        statement.bindText(3, entity.taskType)
        statement.bindText(4, entity.itemVersion)
        val _tmpPillarId: String? = entity.pillarId
        if (_tmpPillarId == null) {
          statement.bindNull(5)
        } else {
          statement.bindText(5, _tmpPillarId)
        }
        val _tmpScorePercent: Int? = entity.scorePercent
        if (_tmpScorePercent == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpScorePercent.toLong())
        }
        statement.bindText(7, entity.dimensionsJson)
        statement.bindText(8, entity.rawEvidenceJson)
        statement.bindText(9, entity.evaluatorVersion)
        statement.bindDouble(10, entity.confidence.toDouble())
        val _tmp: Int = if (entity.isValid) 1 else 0
        statement.bindLong(11, _tmp.toLong())
        val _tmpValidityReason: String? = entity.validityReason
        if (_tmpValidityReason == null) {
          statement.bindNull(12)
        } else {
          statement.bindText(12, _tmpValidityReason)
        }
        val _tmpPromptId: String? = entity.promptId
        if (_tmpPromptId == null) {
          statement.bindNull(13)
        } else {
          statement.bindText(13, _tmpPromptId)
        }
        val _tmpRecordingUri: String? = entity.recordingUri
        if (_tmpRecordingUri == null) {
          statement.bindNull(14)
        } else {
          statement.bindText(14, _tmpRecordingUri)
        }
        statement.bindLong(15, entity.createdAt)
        val _tmpSkillId: String? = entity.skillId
        if (_tmpSkillId == null) {
          statement.bindNull(16)
        } else {
          statement.bindText(16, _tmpSkillId)
        }
      }
    }
    this.__insertAdapterOfSpeakingRecordingEntity = object :
        EntityInsertAdapter<SpeakingRecordingEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `speaking_recordings` (`recordingId`,`promptId`,`taskType`,`audioUri`,`transcript`,`assessmentObservationId`,`evaluatorVersion`,`createdAt`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SpeakingRecordingEntity) {
        statement.bindText(1, entity.recordingId)
        statement.bindText(2, entity.promptId)
        statement.bindText(3, entity.taskType)
        val _tmpAudioUri: String? = entity.audioUri
        if (_tmpAudioUri == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpAudioUri)
        }
        statement.bindText(5, entity.transcript)
        val _tmpAssessmentObservationId: String? = entity.assessmentObservationId
        if (_tmpAssessmentObservationId == null) {
          statement.bindNull(6)
        } else {
          statement.bindText(6, _tmpAssessmentObservationId)
        }
        statement.bindText(7, entity.evaluatorVersion)
        statement.bindLong(8, entity.createdAt)
      }
    }
    this.__insertAdapterOfWritingSubmissionEntity = object :
        EntityInsertAdapter<WritingSubmissionEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `writing_submissions` (`submissionId`,`promptId`,`writingType`,`draftText`,`feedbackJson`,`rewrittenText`,`scorePercent`,`attemptNumber`,`createdAt`) VALUES (?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: WritingSubmissionEntity) {
        statement.bindText(1, entity.submissionId)
        statement.bindText(2, entity.promptId)
        statement.bindText(3, entity.writingType)
        statement.bindText(4, entity.draftText)
        statement.bindText(5, entity.feedbackJson)
        val _tmpRewrittenText: String? = entity.rewrittenText
        if (_tmpRewrittenText == null) {
          statement.bindNull(6)
        } else {
          statement.bindText(6, _tmpRewrittenText)
        }
        statement.bindLong(7, entity.scorePercent.toLong())
        statement.bindLong(8, entity.attemptNumber.toLong())
        statement.bindLong(9, entity.createdAt)
      }
    }
    this.__insertAdapterOfAssessmentResultEntity = object :
        EntityInsertAdapter<AssessmentResultEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `assessment_results` (`assessmentId`,`assessmentType`,`pillarId`,`scorePercent`,`durationMs`,`structuredPayload`,`modelVersion`,`provenance`,`createdAt`,`rubricVersion`) VALUES (?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AssessmentResultEntity) {
        statement.bindText(1, entity.assessmentId)
        statement.bindText(2, entity.assessmentType)
        val _tmpPillarId: String? = entity.pillarId
        if (_tmpPillarId == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpPillarId)
        }
        statement.bindLong(4, entity.scorePercent.toLong())
        val _tmpDurationMs: Long? = entity.durationMs
        if (_tmpDurationMs == null) {
          statement.bindNull(5)
        } else {
          statement.bindLong(5, _tmpDurationMs)
        }
        statement.bindText(6, entity.structuredPayload)
        statement.bindText(7, entity.modelVersion)
        statement.bindText(8, entity.provenance)
        statement.bindLong(9, entity.createdAt)
        statement.bindText(10, entity.rubricVersion)
      }
    }
    this.__insertAdapterOfSpeakingBenchmarkRatingEntity = object :
        EntityInsertAdapter<SpeakingBenchmarkRatingEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `speaking_benchmark_ratings` (`recordingId`,`transcript`,`promptId`,`humanRaterId`,`fluencyRating`,`pronunciationRating`,`interactionRating`,`notes`,`createdAt`) VALUES (?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement,
          entity: SpeakingBenchmarkRatingEntity) {
        statement.bindText(1, entity.recordingId)
        statement.bindText(2, entity.transcript)
        statement.bindText(3, entity.promptId)
        statement.bindText(4, entity.humanRaterId)
        statement.bindLong(5, entity.fluencyRating.toLong())
        statement.bindLong(6, entity.pronunciationRating.toLong())
        statement.bindLong(7, entity.interactionRating.toLong())
        statement.bindText(8, entity.notes)
        statement.bindLong(9, entity.createdAt)
      }
    }
    this.__insertAdapterOfPillarMasteryEntity = object : EntityInsertAdapter<PillarMasteryEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `pillar_mastery` (`pillarId`,`masteryScore`,`confidenceSigma`,`targetDifficultyTier`,`attemptsCount`,`correctCount`,`recentStreak`,`visualSlidesCompleted`,`lastPracticedAt`,`activityCompletionCount`) VALUES (?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PillarMasteryEntity) {
        statement.bindText(1, entity.pillarId)
        statement.bindDouble(2, entity.masteryScore.toDouble())
        statement.bindDouble(3, entity.confidenceSigma.toDouble())
        statement.bindLong(4, entity.targetDifficultyTier.toLong())
        statement.bindLong(5, entity.attemptsCount.toLong())
        statement.bindLong(6, entity.correctCount.toLong())
        statement.bindLong(7, entity.recentStreak.toLong())
        statement.bindLong(8, entity.visualSlidesCompleted.toLong())
        statement.bindLong(9, entity.lastPracticedAt)
        statement.bindLong(10, entity.activityCompletionCount.toLong())
      }
    }
    this.__insertAdapterOfErrorPatternEntity = object : EntityInsertAdapter<ErrorPatternEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `error_patterns` (`archetypeId`,`errorCount`,`remediationCount`,`lastTriggeredAt`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ErrorPatternEntity) {
        statement.bindText(1, entity.archetypeId)
        statement.bindLong(2, entity.errorCount.toLong())
        statement.bindLong(3, entity.remediationCount.toLong())
        statement.bindLong(4, entity.lastTriggeredAt)
      }
    }
    this.__insertAdapterOfSrsCardStateEntity = object : EntityInsertAdapter<SrsCardStateEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `srs_card_state` (`cardId`,`stabilityDays`,`difficulty`,`repetitions`,`lapses`,`nextReviewAt`,`lastQuality`,`lastReviewedAt`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SrsCardStateEntity) {
        statement.bindText(1, entity.cardId)
        statement.bindDouble(2, entity.stabilityDays.toDouble())
        statement.bindDouble(3, entity.difficulty.toDouble())
        statement.bindLong(4, entity.repetitions.toLong())
        statement.bindLong(5, entity.lapses.toLong())
        statement.bindLong(6, entity.nextReviewAt)
        statement.bindLong(7, entity.lastQuality.toLong())
        statement.bindLong(8, entity.lastReviewedAt)
      }
    }
    this.__insertAdapterOfDiagnosticSessionLogEntity = object :
        EntityInsertAdapter<DiagnosticSessionLogEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `diagnostic_session_logs` (`id`,`timestamp`,`pillarId`,`difficulty`,`isCorrect`,`responseTimeMs`,`archetypeId`) VALUES (nullif(?, 0),?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DiagnosticSessionLogEntity) {
        statement.bindLong(1, entity.id)
        statement.bindLong(2, entity.timestamp)
        statement.bindText(3, entity.pillarId)
        statement.bindLong(4, entity.difficulty.toLong())
        val _tmp: Int = if (entity.isCorrect) 1 else 0
        statement.bindLong(5, _tmp.toLong())
        statement.bindLong(6, entity.responseTimeMs)
        statement.bindText(7, entity.archetypeId)
      }
    }
    this.__insertAdapterOfControllerConfigEntity = object :
        EntityInsertAdapter<ControllerConfigEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `controller_config` (`id`,`strategyModeId`,`dailyGoalMinutes`,`minutesToday`,`streakDays`,`totalXp`,`lastActiveEpochDay`,`diagnosticCalibrated`,`selectedContextTrackId`,`repairRequestSessions`,`recoverySessions`,`repairStuckSessions`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ControllerConfigEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindText(2, entity.strategyModeId)
        statement.bindLong(3, entity.dailyGoalMinutes.toLong())
        statement.bindLong(4, entity.minutesToday.toLong())
        statement.bindLong(5, entity.streakDays.toLong())
        statement.bindLong(6, entity.totalXp.toLong())
        statement.bindLong(7, entity.lastActiveEpochDay)
        val _tmp: Int = if (entity.diagnosticCalibrated) 1 else 0
        statement.bindLong(8, _tmp.toLong())
        statement.bindText(9, entity.selectedContextTrackId)
        statement.bindLong(10, entity.repairRequestSessions.toLong())
        statement.bindLong(11, entity.recoverySessions.toLong())
        statement.bindLong(12, entity.repairStuckSessions.toLong())
      }
    }
    this.__insertAdapterOfMistakeLedgerEntity = object : EntityInsertAdapter<MistakeLedgerEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `mistake_ledger` (`mistakeKey`,`sourceItemId`,`pillarId`,`archetypeId`,`contextSnippet`,`wrongChoice`,`correctForm`,`explanationDe`,`occurrences`,`remediationPasses`,`isResolved`,`lastSeenAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: MistakeLedgerEntity) {
        statement.bindText(1, entity.mistakeKey)
        statement.bindText(2, entity.sourceItemId)
        statement.bindText(3, entity.pillarId)
        statement.bindText(4, entity.archetypeId)
        statement.bindText(5, entity.contextSnippet)
        statement.bindText(6, entity.wrongChoice)
        statement.bindText(7, entity.correctForm)
        statement.bindText(8, entity.explanationDe)
        statement.bindLong(9, entity.occurrences.toLong())
        statement.bindLong(10, entity.remediationPasses.toLong())
        val _tmp: Int = if (entity.isResolved) 1 else 0
        statement.bindLong(11, _tmp.toLong())
        statement.bindLong(12, entity.lastSeenAt)
      }
    }
    this.__insertAdapterOfPrunedContentEntity = object : EntityInsertAdapter<PrunedContentEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `pruned_content` (`contentId`,`contentType`,`pillarId`,`titleLabel`,`reason`,`minutesSaved`,`prunedAt`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PrunedContentEntity) {
        statement.bindText(1, entity.contentId)
        statement.bindText(2, entity.contentType)
        statement.bindText(3, entity.pillarId)
        statement.bindText(4, entity.titleLabel)
        statement.bindText(5, entity.reason)
        statement.bindLong(6, entity.minutesSaved.toLong())
        statement.bindLong(7, entity.prunedAt)
      }
    }
    this.__insertAdapterOfAiGeneratedSlideEntity = object :
        EntityInsertAdapter<AiGeneratedSlideEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `ai_generated_slides` (`id`,`pillarId`,`headline`,`subheadline`,`diagramTypeName`,`formulaBefore`,`formulaAfter`,`highlightRule`,`keyInsight`,`microExampleDe`,`microExampleGloss`,`commonTrap`,`createdAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AiGeneratedSlideEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.pillarId)
        statement.bindText(3, entity.headline)
        statement.bindText(4, entity.subheadline)
        statement.bindText(5, entity.diagramTypeName)
        statement.bindText(6, entity.formulaBefore)
        statement.bindText(7, entity.formulaAfter)
        statement.bindText(8, entity.highlightRule)
        statement.bindText(9, entity.keyInsight)
        statement.bindText(10, entity.microExampleDe)
        statement.bindText(11, entity.microExampleGloss)
        statement.bindText(12, entity.commonTrap)
        statement.bindLong(13, entity.createdAt)
      }
    }
    this.__insertAdapterOfAiGeneratedVocabEntity = object :
        EntityInsertAdapter<AiGeneratedVocabEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `ai_generated_vocab` (`id`,`pillarId`,`expression`,`grammarTag`,`register`,`meaningEn`,`exampleDe`,`trapWarning`,`visualHint`,`diagramTypeName`,`createdAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AiGeneratedVocabEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.pillarId)
        statement.bindText(3, entity.expression)
        statement.bindText(4, entity.grammarTag)
        statement.bindText(5, entity.register)
        statement.bindText(6, entity.meaningEn)
        statement.bindText(7, entity.exampleDe)
        statement.bindText(8, entity.trapWarning)
        statement.bindText(9, entity.visualHint)
        statement.bindText(10, entity.diagramTypeName)
        statement.bindLong(11, entity.createdAt)
      }
    }
    this.__insertAdapterOfAiGeneratedQuizEntity = object :
        EntityInsertAdapter<AiGeneratedQuizEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `ai_generated_quiz` (`id`,`pillarId`,`difficulty`,`archetypeId`,`promptDe`,`contextSnippet`,`option0`,`option1`,`option2`,`option3`,`correctIndex`,`explanationDe`,`explanationEn`,`trapNote`,`createdAt`,`remediationTaskId`,`remediationStage`,`remediationCycle`,`assessedSkillId`,`sourceResourceTitle`,`sourceResourceUrl`,`generatedContentKey`,`sourceResourceAccessNote`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AiGeneratedQuizEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.pillarId)
        statement.bindLong(3, entity.difficulty.toLong())
        statement.bindText(4, entity.archetypeId)
        statement.bindText(5, entity.promptDe)
        statement.bindText(6, entity.contextSnippet)
        statement.bindText(7, entity.option0)
        statement.bindText(8, entity.option1)
        statement.bindText(9, entity.option2)
        statement.bindText(10, entity.option3)
        statement.bindLong(11, entity.correctIndex.toLong())
        statement.bindText(12, entity.explanationDe)
        statement.bindText(13, entity.explanationEn)
        statement.bindText(14, entity.trapNote)
        statement.bindLong(15, entity.createdAt)
        val _tmpRemediationTaskId: String? = entity.remediationTaskId
        if (_tmpRemediationTaskId == null) {
          statement.bindNull(16)
        } else {
          statement.bindText(16, _tmpRemediationTaskId)
        }
        val _tmpRemediationStage: String? = entity.remediationStage
        if (_tmpRemediationStage == null) {
          statement.bindNull(17)
        } else {
          statement.bindText(17, _tmpRemediationStage)
        }
        val _tmpRemediationCycle: Int? = entity.remediationCycle
        if (_tmpRemediationCycle == null) {
          statement.bindNull(18)
        } else {
          statement.bindLong(18, _tmpRemediationCycle.toLong())
        }
        val _tmpAssessedSkillId: String? = entity.assessedSkillId
        if (_tmpAssessedSkillId == null) {
          statement.bindNull(19)
        } else {
          statement.bindText(19, _tmpAssessedSkillId)
        }
        val _tmpSourceResourceTitle: String? = entity.sourceResourceTitle
        if (_tmpSourceResourceTitle == null) {
          statement.bindNull(20)
        } else {
          statement.bindText(20, _tmpSourceResourceTitle)
        }
        val _tmpSourceResourceUrl: String? = entity.sourceResourceUrl
        if (_tmpSourceResourceUrl == null) {
          statement.bindNull(21)
        } else {
          statement.bindText(21, _tmpSourceResourceUrl)
        }
        val _tmpGeneratedContentKey: String? = entity.generatedContentKey
        if (_tmpGeneratedContentKey == null) {
          statement.bindNull(22)
        } else {
          statement.bindText(22, _tmpGeneratedContentKey)
        }
        val _tmpSourceResourceAccessNote: String? = entity.sourceResourceAccessNote
        if (_tmpSourceResourceAccessNote == null) {
          statement.bindNull(23)
        } else {
          statement.bindText(23, _tmpSourceResourceAccessNote)
        }
      }
    }
    this.__insertAdapterOfGeneratedContentVersionEntity = object :
        EntityInsertAdapter<GeneratedContentVersionEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `generated_content_versions` (`versionId`,`contentKey`,`versionNumber`,`contentType`,`payloadJson`,`modelVersion`,`promptVersion`,`sourceResourceTitle`,`sourceResourceUrl`,`qualityStatus`,`qualityDetails`,`isActive`,`createdAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement,
          entity: GeneratedContentVersionEntity) {
        statement.bindText(1, entity.versionId)
        statement.bindText(2, entity.contentKey)
        statement.bindLong(3, entity.versionNumber.toLong())
        statement.bindText(4, entity.contentType)
        statement.bindText(5, entity.payloadJson)
        statement.bindText(6, entity.modelVersion)
        statement.bindText(7, entity.promptVersion)
        val _tmpSourceResourceTitle: String? = entity.sourceResourceTitle
        if (_tmpSourceResourceTitle == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpSourceResourceTitle)
        }
        val _tmpSourceResourceUrl: String? = entity.sourceResourceUrl
        if (_tmpSourceResourceUrl == null) {
          statement.bindNull(9)
        } else {
          statement.bindText(9, _tmpSourceResourceUrl)
        }
        statement.bindText(10, entity.qualityStatus)
        statement.bindText(11, entity.qualityDetails)
        val _tmp: Int = if (entity.isActive) 1 else 0
        statement.bindLong(12, _tmp.toLong())
        statement.bindLong(13, entity.createdAt)
      }
    }
    this.__insertAdapterOfContentGateResultEntity = object :
        EntityInsertAdapter<ContentGateResultEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `content_gate_results` (`resultId`,`contentKey`,`versionNumber`,`qualityStatus`,`checksJson`,`evaluatorVersion`,`createdAt`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ContentGateResultEntity) {
        statement.bindText(1, entity.resultId)
        statement.bindText(2, entity.contentKey)
        statement.bindLong(3, entity.versionNumber.toLong())
        statement.bindText(4, entity.qualityStatus)
        statement.bindText(5, entity.checksJson)
        statement.bindText(6, entity.evaluatorVersion)
        statement.bindLong(7, entity.createdAt)
      }
    }
    this.__insertAdapterOfControllerDecisionRecordEntity = object :
        EntityInsertAdapter<ControllerDecisionRecordEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `controller_decision_records` (`decisionId`,`decisionType`,`selectedAction`,`rationale`,`evidenceObservationIdsJson`,`controllerVersion`,`createdAt`,`confidence`,`metadataJson`) VALUES (?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement,
          entity: ControllerDecisionRecordEntity) {
        statement.bindText(1, entity.decisionId)
        statement.bindText(2, entity.decisionType)
        statement.bindText(3, entity.selectedAction)
        statement.bindText(4, entity.rationale)
        statement.bindText(5, entity.evidenceObservationIdsJson)
        statement.bindText(6, entity.controllerVersion)
        statement.bindLong(7, entity.createdAt)
        statement.bindDouble(8, entity.confidence.toDouble())
        statement.bindText(9, entity.metadataJson)
      }
    }
    this.__insertAdapterOfControllerDecisionRecordEntity_1 = object :
        EntityInsertAdapter<ControllerDecisionRecordEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR IGNORE INTO `controller_decision_records` (`decisionId`,`decisionType`,`selectedAction`,`rationale`,`evidenceObservationIdsJson`,`controllerVersion`,`createdAt`,`confidence`,`metadataJson`) VALUES (?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement,
          entity: ControllerDecisionRecordEntity) {
        statement.bindText(1, entity.decisionId)
        statement.bindText(2, entity.decisionType)
        statement.bindText(3, entity.selectedAction)
        statement.bindText(4, entity.rationale)
        statement.bindText(5, entity.evidenceObservationIdsJson)
        statement.bindText(6, entity.controllerVersion)
        statement.bindLong(7, entity.createdAt)
        statement.bindDouble(8, entity.confidence.toDouble())
        statement.bindText(9, entity.metadataJson)
      }
    }
    this.__insertAdapterOfReadingMissionStepEntity = object :
        EntityInsertAdapter<ReadingMissionStepEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `reading_mission_steps` (`taskId`,`stepNumber`,`stepId`,`instruction`,`status`,`createdAt`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ReadingMissionStepEntity) {
        statement.bindText(1, entity.taskId)
        statement.bindLong(2, entity.stepNumber.toLong())
        statement.bindText(3, entity.stepId)
        statement.bindText(4, entity.instruction)
        statement.bindText(5, entity.status)
        statement.bindLong(6, entity.createdAt)
      }
    }
    this.__insertAdapterOfOfflineAssessmentQueueEntity = object :
        EntityInsertAdapter<OfflineAssessmentQueueEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `offline_assessment_queue` (`queueId`,`taskId`,`stage`,`cycleNumber`,`promptId`,`response`,`createdAt`,`attemptsCount`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement,
          entity: OfflineAssessmentQueueEntity) {
        statement.bindText(1, entity.queueId)
        statement.bindText(2, entity.taskId)
        statement.bindText(3, entity.stage)
        statement.bindLong(4, entity.cycleNumber.toLong())
        statement.bindText(5, entity.promptId)
        statement.bindText(6, entity.response)
        statement.bindLong(7, entity.createdAt)
        statement.bindLong(8, entity.attemptsCount.toLong())
      }
    }
    this.__insertAdapterOfRepoUnitProgressEntity = object :
        EntityInsertAdapter<RepoUnitProgressEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `repo_unit_progress` (`unitId`,`masteryScore`,`visualDone`,`puzzleDone`,`bookDone`,`situationDone`,`lastPracticedAt`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: RepoUnitProgressEntity) {
        statement.bindText(1, entity.unitId)
        statement.bindDouble(2, entity.masteryScore.toDouble())
        val _tmp: Int = if (entity.visualDone) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        val _tmp_1: Int = if (entity.puzzleDone) 1 else 0
        statement.bindLong(4, _tmp_1.toLong())
        val _tmp_2: Int = if (entity.bookDone) 1 else 0
        statement.bindLong(5, _tmp_2.toLong())
        val _tmp_3: Int = if (entity.situationDone) 1 else 0
        statement.bindLong(6, _tmp_3.toLong())
        statement.bindLong(7, entity.lastPracticedAt)
      }
    }
    this.__insertAdapterOfStoryArcProgressEntity = object :
        EntityInsertAdapter<StoryArcProgressEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `story_arc_progress` (`contextTrack`,`arcTitleDe`,`recurringCharacterDe`,`completedScenarioIds`,`lastBeatAt`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: StoryArcProgressEntity) {
        statement.bindText(1, entity.contextTrack)
        statement.bindText(2, entity.arcTitleDe)
        statement.bindText(3, entity.recurringCharacterDe)
        statement.bindText(4, entity.completedScenarioIds)
        statement.bindLong(5, entity.lastBeatAt)
      }
    }
    this.__insertAdapterOfDiscussionTurnEntity = object :
        EntityInsertAdapter<DiscussionTurnEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `discussion_turns` (`topicId`,`turnIndex`,`perspectiveId`,`replyText`,`recordedAt`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DiscussionTurnEntity) {
        statement.bindText(1, entity.topicId)
        statement.bindLong(2, entity.turnIndex.toLong())
        val _tmpPerspectiveId: String? = entity.perspectiveId
        if (_tmpPerspectiveId == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpPerspectiveId)
        }
        statement.bindText(4, entity.replyText)
        statement.bindLong(5, entity.recordedAt)
      }
    }
  }

  public override suspend fun insertMasteryEvent(event: MasteryEventEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfMasteryEventEntity.insert(_connection, event)
  }

  public override suspend fun upsertDailyActivity(activity: DailyActivityEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDailyActivityEntity.insert(_connection, activity)
  }

  public override suspend fun upsertAdaptiveLearningTask(task: AdaptiveLearningTaskEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAdaptiveLearningTaskEntity.insert(_connection, task)
  }

  public override suspend fun upsertAdaptiveTaskPrompts(prompts: List<AdaptiveTaskPromptEntity>):
      Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAdaptiveTaskPromptEntity.insert(_connection, prompts)
  }

  public override suspend fun upsertAdaptiveTaskEvidence(evidence: AdaptiveTaskEvidenceEntity): Unit
      = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAdaptiveTaskEvidenceEntity.insert(_connection, evidence)
  }

  public override suspend fun upsertLearningObservation(entity: LearningObservationEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfLearningObservationEntity.insert(_connection, entity)
  }

  public override suspend fun upsertSpeakingRecording(entity: SpeakingRecordingEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSpeakingRecordingEntity.insert(_connection, entity)
  }

  public override suspend fun upsertWritingSubmission(entity: WritingSubmissionEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfWritingSubmissionEntity.insert(_connection, entity)
  }

  public override suspend fun upsertAssessmentResult(entity: AssessmentResultEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAssessmentResultEntity.insert(_connection, entity)
  }

  public override suspend fun upsertSpeakingBenchmarkRating(entity: SpeakingBenchmarkRatingEntity):
      Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSpeakingBenchmarkRatingEntity.insert(_connection, entity)
  }

  public override suspend fun upsertPillarMastery(entity: PillarMasteryEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPillarMasteryEntity.insert(_connection, entity)
  }

  public override suspend fun upsertAllPillarMastery(entities: List<PillarMasteryEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPillarMasteryEntity.insert(_connection, entities)
  }

  public override suspend fun upsertErrorPattern(entity: ErrorPatternEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfErrorPatternEntity.insert(_connection, entity)
  }

  public override suspend fun upsertAllErrorPatterns(entities: List<ErrorPatternEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfErrorPatternEntity.insert(_connection, entities)
  }

  public override suspend fun upsertSrsState(entity: SrsCardStateEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSrsCardStateEntity.insert(_connection, entity)
  }

  public override suspend fun insertSessionLog(log: DiagnosticSessionLogEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDiagnosticSessionLogEntity.insert(_connection, log)
  }

  public override suspend fun upsertControllerConfig(config: ControllerConfigEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfControllerConfigEntity.insert(_connection, config)
  }

  public override suspend fun upsertMistake(entity: MistakeLedgerEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfMistakeLedgerEntity.insert(_connection, entity)
  }

  public override suspend fun upsertPrunedContent(entity: PrunedContentEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPrunedContentEntity.insert(_connection, entity)
  }

  public override suspend fun upsertAllPrunedContent(entities: List<PrunedContentEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPrunedContentEntity.insert(_connection, entities)
  }

  public override suspend fun insertAiSlide(entity: AiGeneratedSlideEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAiGeneratedSlideEntity.insert(_connection, entity)
  }

  public override suspend fun insertAiVocab(entity: AiGeneratedVocabEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAiGeneratedVocabEntity.insert(_connection, entity)
  }

  public override suspend fun insertAllAiQuiz(entities: List<AiGeneratedQuizEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAiGeneratedQuizEntity.insert(_connection, entities)
  }

  public override suspend fun insertAiQuiz(entity: AiGeneratedQuizEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAiGeneratedQuizEntity.insert(_connection, entity)
  }

  public override suspend fun insertGeneratedContentVersion(version: GeneratedContentVersionEntity):
      Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfGeneratedContentVersionEntity.insert(_connection, version)
  }

  public override suspend fun insertContentGateResult(result: ContentGateResultEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfContentGateResultEntity.insert(_connection, result)
  }

  public override suspend
      fun insertControllerDecisionRecord(record: ControllerDecisionRecordEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfControllerDecisionRecordEntity.insert(_connection, record)
  }

  public override suspend
      fun insertControllerDecisionRecords(records: List<ControllerDecisionRecordEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfControllerDecisionRecordEntity_1.insert(_connection, records)
  }

  public override suspend fun insertReadingMissionSteps(steps: List<ReadingMissionStepEntity>): Unit
      = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfReadingMissionStepEntity.insert(_connection, steps)
  }

  public override suspend fun upsertOfflineAssessmentQueueItem(item: OfflineAssessmentQueueEntity):
      Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfOfflineAssessmentQueueEntity.insert(_connection, item)
  }

  public override suspend fun upsertRepoUnitProgress(entity: RepoUnitProgressEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfRepoUnitProgressEntity.insert(_connection, entity)
  }

  public override suspend fun upsertStoryArcProgress(progress: StoryArcProgressEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfStoryArcProgressEntity.insert(_connection, progress)
  }

  public override suspend fun upsertDiscussionTurn(turn: DiscussionTurnEntity): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDiscussionTurnEntity.insert(_connection, turn)
  }

  public override suspend fun upsertDiscussionTurns(turns: List<DiscussionTurnEntity>): Unit =
      performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDiscussionTurnEntity.insert(_connection, turns)
  }

  public override suspend fun persistEvidenceEvent(observation: LearningObservationEntity,
      event: MasteryEventEntity): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.persistEvidenceEvent(observation, event)
  }

  public override suspend fun persistMasteryUpdate(
    observation: LearningObservationEntity,
    event: MasteryEventEntity,
    pillar: PillarMasteryEntity,
  ): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.persistMasteryUpdate(observation, event, pillar)
  }

  public override suspend fun recordDailyActivity(epochDay: Long, timestamp: Long): Unit =
      performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.recordDailyActivity(epochDay, timestamp)
  }

  public override suspend fun saveGeneratedQuizVersion(
    contentKey: String,
    quiz: AiGeneratedQuizEntity,
    version: GeneratedContentVersionEntity,
    gateResult: ContentGateResultEntity?,
  ): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.saveGeneratedQuizVersion(contentKey, quiz, version, gateResult)
  }

  public override suspend fun saveGeneratedProductionPromptVersion(
    contentKey: String,
    prompt: AdaptiveTaskPromptEntity,
    version: GeneratedContentVersionEntity,
  ): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.saveGeneratedProductionPromptVersion(contentKey, prompt, version)
  }

  public override suspend fun restoreGeneratedQuizVersion(
    contentKey: String,
    version: GeneratedContentVersionEntity,
    quiz: AiGeneratedQuizEntity,
  ): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.restoreGeneratedQuizVersion(contentKey, version, quiz)
  }

  public override suspend fun restoreGeneratedProductionPromptVersion(
    contentKey: String,
    version: GeneratedContentVersionEntity,
    prompt: AdaptiveTaskPromptEntity,
  ): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.restoreGeneratedProductionPromptVersion(contentKey, version, prompt)
  }

  public override suspend fun rejectAndRestoreGeneratedQuizVersion(
    rejectedVersionId: String,
    reason: String,
    contentKey: String,
    fallbackVersion: GeneratedContentVersionEntity?,
    fallbackQuiz: AiGeneratedQuizEntity?,
  ): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.rejectAndRestoreGeneratedQuizVersion(rejectedVersionId, reason,
        contentKey, fallbackVersion, fallbackQuiz)
  }

  public override suspend fun rejectAndRestoreGeneratedProductionPromptVersion(
    rejectedVersionId: String,
    reason: String,
    contentKey: String,
    taskId: String,
    stage: String,
    cycle: Int,
    promptIndex: Int,
    fallbackVersion: GeneratedContentVersionEntity?,
    fallbackPrompt: AdaptiveTaskPromptEntity?,
  ): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.rejectAndRestoreGeneratedProductionPromptVersion(rejectedVersionId,
        reason, contentKey, taskId, stage, cycle, promptIndex, fallbackVersion, fallbackPrompt)
  }

  public override suspend fun deleteAllLearnerData(): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.deleteAllLearnerData()
  }

  public override suspend fun replaceDiscussionTurnsForTopic(topicId: String,
      turns: List<DiscussionTurnEntity>): Unit = performInTransactionSuspending(__db) {
    super@DiagnosticDao_Impl.replaceDiscussionTurnsForTopic(topicId, turns)
  }

  public override suspend fun getMasteryEvents(): List<MasteryEventEntity> {
    val _sql: String = "SELECT * FROM mastery_events ORDER BY occurredAt, eventId"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfEventId: Int = getColumnIndexOrThrow(_stmt, "eventId")
        val _columnIndexOfEventType: Int = getColumnIndexOrThrow(_stmt, "eventType")
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfAssisted: Int = getColumnIndexOrThrow(_stmt, "assisted")
        val _columnIndexOfMasteryBefore: Int = getColumnIndexOrThrow(_stmt, "masteryBefore")
        val _columnIndexOfMasteryAfter: Int = getColumnIndexOrThrow(_stmt, "masteryAfter")
        val _columnIndexOfSigmaBefore: Int = getColumnIndexOrThrow(_stmt, "sigmaBefore")
        val _columnIndexOfSigmaAfter: Int = getColumnIndexOrThrow(_stmt, "sigmaAfter")
        val _columnIndexOfOccurredAt: Int = getColumnIndexOrThrow(_stmt, "occurredAt")
        val _result: MutableList<MasteryEventEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: MasteryEventEntity
          val _tmpEventId: String
          _tmpEventId = _stmt.getText(_columnIndexOfEventId)
          val _tmpEventType: String
          _tmpEventType = _stmt.getText(_columnIndexOfEventType)
          val _tmpObservationId: String?
          if (_stmt.isNull(_columnIndexOfObservationId)) {
            _tmpObservationId = null
          } else {
            _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          }
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpAssisted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfAssisted).toInt()
          _tmpAssisted = _tmp != 0
          val _tmpMasteryBefore: Float?
          if (_stmt.isNull(_columnIndexOfMasteryBefore)) {
            _tmpMasteryBefore = null
          } else {
            _tmpMasteryBefore = _stmt.getDouble(_columnIndexOfMasteryBefore).toFloat()
          }
          val _tmpMasteryAfter: Float?
          if (_stmt.isNull(_columnIndexOfMasteryAfter)) {
            _tmpMasteryAfter = null
          } else {
            _tmpMasteryAfter = _stmt.getDouble(_columnIndexOfMasteryAfter).toFloat()
          }
          val _tmpSigmaBefore: Float?
          if (_stmt.isNull(_columnIndexOfSigmaBefore)) {
            _tmpSigmaBefore = null
          } else {
            _tmpSigmaBefore = _stmt.getDouble(_columnIndexOfSigmaBefore).toFloat()
          }
          val _tmpSigmaAfter: Float?
          if (_stmt.isNull(_columnIndexOfSigmaAfter)) {
            _tmpSigmaAfter = null
          } else {
            _tmpSigmaAfter = _stmt.getDouble(_columnIndexOfSigmaAfter).toFloat()
          }
          val _tmpOccurredAt: Long
          _tmpOccurredAt = _stmt.getLong(_columnIndexOfOccurredAt)
          _item =
              MasteryEventEntity(_tmpEventId,_tmpEventType,_tmpObservationId,_tmpSkillId,_tmpPillarId,_tmpScorePercent,_tmpAssisted,_tmpMasteryBefore,_tmpMasteryAfter,_tmpSigmaBefore,_tmpSigmaAfter,_tmpOccurredAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun countMasteryEvents(eventType: String): Int {
    val _sql: String = "SELECT COUNT(*) FROM mastery_events WHERE eventType = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, eventType)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDailyActivity(): Flow<List<DailyActivityEntity>> {
    val _sql: String = "SELECT * FROM daily_activity ORDER BY epochDay"
    return createFlow(__db, false, arrayOf("daily_activity")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfEpochDay: Int = getColumnIndexOrThrow(_stmt, "epochDay")
        val _columnIndexOfActivityCount: Int = getColumnIndexOrThrow(_stmt, "activityCount")
        val _columnIndexOfLastActivityAt: Int = getColumnIndexOrThrow(_stmt, "lastActivityAt")
        val _result: MutableList<DailyActivityEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DailyActivityEntity
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpActivityCount: Int
          _tmpActivityCount = _stmt.getLong(_columnIndexOfActivityCount).toInt()
          val _tmpLastActivityAt: Long
          _tmpLastActivityAt = _stmt.getLong(_columnIndexOfLastActivityAt)
          _item = DailyActivityEntity(_tmpEpochDay,_tmpActivityCount,_tmpLastActivityAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getDailyActivity(epochDay: Long): DailyActivityEntity? {
    val _sql: String = "SELECT * FROM daily_activity WHERE epochDay = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, epochDay)
        val _columnIndexOfEpochDay: Int = getColumnIndexOrThrow(_stmt, "epochDay")
        val _columnIndexOfActivityCount: Int = getColumnIndexOrThrow(_stmt, "activityCount")
        val _columnIndexOfLastActivityAt: Int = getColumnIndexOrThrow(_stmt, "lastActivityAt")
        val _result: DailyActivityEntity?
        if (_stmt.step()) {
          val _tmpEpochDay: Long
          _tmpEpochDay = _stmt.getLong(_columnIndexOfEpochDay)
          val _tmpActivityCount: Int
          _tmpActivityCount = _stmt.getLong(_columnIndexOfActivityCount).toInt()
          val _tmpLastActivityAt: Long
          _tmpLastActivityAt = _stmt.getLong(_columnIndexOfLastActivityAt)
          _result = DailyActivityEntity(_tmpEpochDay,_tmpActivityCount,_tmpLastActivityAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAdaptiveLearningTasks(): Flow<List<AdaptiveLearningTaskEntity>> {
    val _sql: String = "SELECT * FROM adaptive_learning_tasks ORDER BY dueAt ASC"
    return createFlow(__db, false, arrayOf("adaptive_learning_tasks")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfPlanId: Int = getColumnIndexOrThrow(_stmt, "planId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTargetPillarId: Int = getColumnIndexOrThrow(_stmt, "targetPillarId")
        val _columnIndexOfEvidenceCount: Int = getColumnIndexOrThrow(_stmt, "evidenceCount")
        val _columnIndexOfEvidenceSummaryDe: Int = getColumnIndexOrThrow(_stmt, "evidenceSummaryDe")
        val _columnIndexOfObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "objectiveDe")
        val _columnIndexOfScaffoldingLevel: Int = getColumnIndexOrThrow(_stmt, "scaffoldingLevel")
        val _columnIndexOfTaskConstraintDe: Int = getColumnIndexOrThrow(_stmt, "taskConstraintDe")
        val _columnIndexOfSuccessCriteriaDe: Int = getColumnIndexOrThrow(_stmt, "successCriteriaDe")
        val _columnIndexOfMinimumScorePercent: Int = getColumnIndexOrThrow(_stmt,
            "minimumScorePercent")
        val _columnIndexOfMaxAttempts: Int = getColumnIndexOrThrow(_stmt, "maxAttempts")
        val _columnIndexOfRetryRuleDe: Int = getColumnIndexOrThrow(_stmt, "retryRuleDe")
        val _columnIndexOfDelayedTransferTaskDe: Int = getColumnIndexOrThrow(_stmt,
            "delayedTransferTaskDe")
        val _columnIndexOfTransferDelayHours: Int = getColumnIndexOrThrow(_stmt,
            "transferDelayHours")
        val _columnIndexOfInterventionType: Int = getColumnIndexOrThrow(_stmt, "interventionType")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfAttemptedCount: Int = getColumnIndexOrThrow(_stmt, "attemptedCount")
        val _columnIndexOfCorrectCount: Int = getColumnIndexOrThrow(_stmt, "correctCount")
        val _columnIndexOfDueAt: Int = getColumnIndexOrThrow(_stmt, "dueAt")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceSummary: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceSummary")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<AdaptiveLearningTaskEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AdaptiveLearningTaskEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpPlanId: String
          _tmpPlanId = _stmt.getText(_columnIndexOfPlanId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTargetPillarId: String
          _tmpTargetPillarId = _stmt.getText(_columnIndexOfTargetPillarId)
          val _tmpEvidenceCount: Int
          _tmpEvidenceCount = _stmt.getLong(_columnIndexOfEvidenceCount).toInt()
          val _tmpEvidenceSummaryDe: String
          _tmpEvidenceSummaryDe = _stmt.getText(_columnIndexOfEvidenceSummaryDe)
          val _tmpObjectiveDe: String
          _tmpObjectiveDe = _stmt.getText(_columnIndexOfObjectiveDe)
          val _tmpScaffoldingLevel: Int
          _tmpScaffoldingLevel = _stmt.getLong(_columnIndexOfScaffoldingLevel).toInt()
          val _tmpTaskConstraintDe: String
          _tmpTaskConstraintDe = _stmt.getText(_columnIndexOfTaskConstraintDe)
          val _tmpSuccessCriteriaDe: String
          _tmpSuccessCriteriaDe = _stmt.getText(_columnIndexOfSuccessCriteriaDe)
          val _tmpMinimumScorePercent: Int
          _tmpMinimumScorePercent = _stmt.getLong(_columnIndexOfMinimumScorePercent).toInt()
          val _tmpMaxAttempts: Int
          _tmpMaxAttempts = _stmt.getLong(_columnIndexOfMaxAttempts).toInt()
          val _tmpRetryRuleDe: String
          _tmpRetryRuleDe = _stmt.getText(_columnIndexOfRetryRuleDe)
          val _tmpDelayedTransferTaskDe: String
          _tmpDelayedTransferTaskDe = _stmt.getText(_columnIndexOfDelayedTransferTaskDe)
          val _tmpTransferDelayHours: Int
          _tmpTransferDelayHours = _stmt.getLong(_columnIndexOfTransferDelayHours).toInt()
          val _tmpInterventionType: String
          _tmpInterventionType = _stmt.getText(_columnIndexOfInterventionType)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpAttemptedCount: Int
          _tmpAttemptedCount = _stmt.getLong(_columnIndexOfAttemptedCount).toInt()
          val _tmpCorrectCount: Int
          _tmpCorrectCount = _stmt.getLong(_columnIndexOfCorrectCount).toInt()
          val _tmpDueAt: Long
          _tmpDueAt = _stmt.getLong(_columnIndexOfDueAt)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceSummary: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceSummary)) {
            _tmpSourceResourceSummary = null
          } else {
            _tmpSourceResourceSummary = _stmt.getText(_columnIndexOfSourceResourceSummary)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              AdaptiveLearningTaskEntity(_tmpTaskId,_tmpPlanId,_tmpSkillId,_tmpTargetPillarId,_tmpEvidenceCount,_tmpEvidenceSummaryDe,_tmpObjectiveDe,_tmpScaffoldingLevel,_tmpTaskConstraintDe,_tmpSuccessCriteriaDe,_tmpMinimumScorePercent,_tmpMaxAttempts,_tmpRetryRuleDe,_tmpDelayedTransferTaskDe,_tmpTransferDelayHours,_tmpInterventionType,_tmpStage,_tmpCycleNumber,_tmpAttemptedCount,_tmpCorrectCount,_tmpDueAt,_tmpStatus,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceSummary,_tmpSourceResourceAccessNote,_tmpCreatedAt,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAdaptiveLearningTask(taskId: String): AdaptiveLearningTaskEntity? {
    val _sql: String = "SELECT * FROM adaptive_learning_tasks WHERE taskId = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfPlanId: Int = getColumnIndexOrThrow(_stmt, "planId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTargetPillarId: Int = getColumnIndexOrThrow(_stmt, "targetPillarId")
        val _columnIndexOfEvidenceCount: Int = getColumnIndexOrThrow(_stmt, "evidenceCount")
        val _columnIndexOfEvidenceSummaryDe: Int = getColumnIndexOrThrow(_stmt, "evidenceSummaryDe")
        val _columnIndexOfObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "objectiveDe")
        val _columnIndexOfScaffoldingLevel: Int = getColumnIndexOrThrow(_stmt, "scaffoldingLevel")
        val _columnIndexOfTaskConstraintDe: Int = getColumnIndexOrThrow(_stmt, "taskConstraintDe")
        val _columnIndexOfSuccessCriteriaDe: Int = getColumnIndexOrThrow(_stmt, "successCriteriaDe")
        val _columnIndexOfMinimumScorePercent: Int = getColumnIndexOrThrow(_stmt,
            "minimumScorePercent")
        val _columnIndexOfMaxAttempts: Int = getColumnIndexOrThrow(_stmt, "maxAttempts")
        val _columnIndexOfRetryRuleDe: Int = getColumnIndexOrThrow(_stmt, "retryRuleDe")
        val _columnIndexOfDelayedTransferTaskDe: Int = getColumnIndexOrThrow(_stmt,
            "delayedTransferTaskDe")
        val _columnIndexOfTransferDelayHours: Int = getColumnIndexOrThrow(_stmt,
            "transferDelayHours")
        val _columnIndexOfInterventionType: Int = getColumnIndexOrThrow(_stmt, "interventionType")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfAttemptedCount: Int = getColumnIndexOrThrow(_stmt, "attemptedCount")
        val _columnIndexOfCorrectCount: Int = getColumnIndexOrThrow(_stmt, "correctCount")
        val _columnIndexOfDueAt: Int = getColumnIndexOrThrow(_stmt, "dueAt")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceSummary: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceSummary")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: AdaptiveLearningTaskEntity?
        if (_stmt.step()) {
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpPlanId: String
          _tmpPlanId = _stmt.getText(_columnIndexOfPlanId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTargetPillarId: String
          _tmpTargetPillarId = _stmt.getText(_columnIndexOfTargetPillarId)
          val _tmpEvidenceCount: Int
          _tmpEvidenceCount = _stmt.getLong(_columnIndexOfEvidenceCount).toInt()
          val _tmpEvidenceSummaryDe: String
          _tmpEvidenceSummaryDe = _stmt.getText(_columnIndexOfEvidenceSummaryDe)
          val _tmpObjectiveDe: String
          _tmpObjectiveDe = _stmt.getText(_columnIndexOfObjectiveDe)
          val _tmpScaffoldingLevel: Int
          _tmpScaffoldingLevel = _stmt.getLong(_columnIndexOfScaffoldingLevel).toInt()
          val _tmpTaskConstraintDe: String
          _tmpTaskConstraintDe = _stmt.getText(_columnIndexOfTaskConstraintDe)
          val _tmpSuccessCriteriaDe: String
          _tmpSuccessCriteriaDe = _stmt.getText(_columnIndexOfSuccessCriteriaDe)
          val _tmpMinimumScorePercent: Int
          _tmpMinimumScorePercent = _stmt.getLong(_columnIndexOfMinimumScorePercent).toInt()
          val _tmpMaxAttempts: Int
          _tmpMaxAttempts = _stmt.getLong(_columnIndexOfMaxAttempts).toInt()
          val _tmpRetryRuleDe: String
          _tmpRetryRuleDe = _stmt.getText(_columnIndexOfRetryRuleDe)
          val _tmpDelayedTransferTaskDe: String
          _tmpDelayedTransferTaskDe = _stmt.getText(_columnIndexOfDelayedTransferTaskDe)
          val _tmpTransferDelayHours: Int
          _tmpTransferDelayHours = _stmt.getLong(_columnIndexOfTransferDelayHours).toInt()
          val _tmpInterventionType: String
          _tmpInterventionType = _stmt.getText(_columnIndexOfInterventionType)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpAttemptedCount: Int
          _tmpAttemptedCount = _stmt.getLong(_columnIndexOfAttemptedCount).toInt()
          val _tmpCorrectCount: Int
          _tmpCorrectCount = _stmt.getLong(_columnIndexOfCorrectCount).toInt()
          val _tmpDueAt: Long
          _tmpDueAt = _stmt.getLong(_columnIndexOfDueAt)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceSummary: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceSummary)) {
            _tmpSourceResourceSummary = null
          } else {
            _tmpSourceResourceSummary = _stmt.getText(_columnIndexOfSourceResourceSummary)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _result =
              AdaptiveLearningTaskEntity(_tmpTaskId,_tmpPlanId,_tmpSkillId,_tmpTargetPillarId,_tmpEvidenceCount,_tmpEvidenceSummaryDe,_tmpObjectiveDe,_tmpScaffoldingLevel,_tmpTaskConstraintDe,_tmpSuccessCriteriaDe,_tmpMinimumScorePercent,_tmpMaxAttempts,_tmpRetryRuleDe,_tmpDelayedTransferTaskDe,_tmpTransferDelayHours,_tmpInterventionType,_tmpStage,_tmpCycleNumber,_tmpAttemptedCount,_tmpCorrectCount,_tmpDueAt,_tmpStatus,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceSummary,_tmpSourceResourceAccessNote,_tmpCreatedAt,_tmpUpdatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun adaptiveTaskWithChildren(taskId: String): AdaptiveTaskWithChildren? {
    val _sql: String = "SELECT * FROM adaptive_learning_tasks WHERE taskId = ? LIMIT 1"
    return performSuspending(__db, true, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfPlanId: Int = getColumnIndexOrThrow(_stmt, "planId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTargetPillarId: Int = getColumnIndexOrThrow(_stmt, "targetPillarId")
        val _columnIndexOfEvidenceCount: Int = getColumnIndexOrThrow(_stmt, "evidenceCount")
        val _columnIndexOfEvidenceSummaryDe: Int = getColumnIndexOrThrow(_stmt, "evidenceSummaryDe")
        val _columnIndexOfObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "objectiveDe")
        val _columnIndexOfScaffoldingLevel: Int = getColumnIndexOrThrow(_stmt, "scaffoldingLevel")
        val _columnIndexOfTaskConstraintDe: Int = getColumnIndexOrThrow(_stmt, "taskConstraintDe")
        val _columnIndexOfSuccessCriteriaDe: Int = getColumnIndexOrThrow(_stmt, "successCriteriaDe")
        val _columnIndexOfMinimumScorePercent: Int = getColumnIndexOrThrow(_stmt,
            "minimumScorePercent")
        val _columnIndexOfMaxAttempts: Int = getColumnIndexOrThrow(_stmt, "maxAttempts")
        val _columnIndexOfRetryRuleDe: Int = getColumnIndexOrThrow(_stmt, "retryRuleDe")
        val _columnIndexOfDelayedTransferTaskDe: Int = getColumnIndexOrThrow(_stmt,
            "delayedTransferTaskDe")
        val _columnIndexOfTransferDelayHours: Int = getColumnIndexOrThrow(_stmt,
            "transferDelayHours")
        val _columnIndexOfInterventionType: Int = getColumnIndexOrThrow(_stmt, "interventionType")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfAttemptedCount: Int = getColumnIndexOrThrow(_stmt, "attemptedCount")
        val _columnIndexOfCorrectCount: Int = getColumnIndexOrThrow(_stmt, "correctCount")
        val _columnIndexOfDueAt: Int = getColumnIndexOrThrow(_stmt, "dueAt")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceSummary: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceSummary")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _collectionEvidence: ArrayMap<String, MutableList<AdaptiveTaskEvidenceEntity>> =
            ArrayMap<String, MutableList<AdaptiveTaskEvidenceEntity>>()
        val _collectionPrompts: ArrayMap<String, MutableList<AdaptiveTaskPromptEntity>> =
            ArrayMap<String, MutableList<AdaptiveTaskPromptEntity>>()
        while (_stmt.step()) {
          val _tmpKey: String
          _tmpKey = _stmt.getText(_columnIndexOfTaskId)
          if (!_collectionEvidence.containsKey(_tmpKey)) {
            _collectionEvidence.put(_tmpKey, mutableListOf())
          }
          val _tmpKey_1: String
          _tmpKey_1 = _stmt.getText(_columnIndexOfTaskId)
          if (!_collectionPrompts.containsKey(_tmpKey_1)) {
            _collectionPrompts.put(_tmpKey_1, mutableListOf())
          }
        }
        _stmt.reset()
        __fetchRelationshipadaptiveTaskEvidenceAscomExampleDataLocalAdaptiveTaskEvidenceEntity(_connection,
            _collectionEvidence)
        __fetchRelationshipadaptiveTaskPromptsAscomExampleDataLocalAdaptiveTaskPromptEntity(_connection,
            _collectionPrompts)
        val _result: AdaptiveTaskWithChildren?
        if (_stmt.step()) {
          val _tmpTask: AdaptiveLearningTaskEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpPlanId: String
          _tmpPlanId = _stmt.getText(_columnIndexOfPlanId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTargetPillarId: String
          _tmpTargetPillarId = _stmt.getText(_columnIndexOfTargetPillarId)
          val _tmpEvidenceCount: Int
          _tmpEvidenceCount = _stmt.getLong(_columnIndexOfEvidenceCount).toInt()
          val _tmpEvidenceSummaryDe: String
          _tmpEvidenceSummaryDe = _stmt.getText(_columnIndexOfEvidenceSummaryDe)
          val _tmpObjectiveDe: String
          _tmpObjectiveDe = _stmt.getText(_columnIndexOfObjectiveDe)
          val _tmpScaffoldingLevel: Int
          _tmpScaffoldingLevel = _stmt.getLong(_columnIndexOfScaffoldingLevel).toInt()
          val _tmpTaskConstraintDe: String
          _tmpTaskConstraintDe = _stmt.getText(_columnIndexOfTaskConstraintDe)
          val _tmpSuccessCriteriaDe: String
          _tmpSuccessCriteriaDe = _stmt.getText(_columnIndexOfSuccessCriteriaDe)
          val _tmpMinimumScorePercent: Int
          _tmpMinimumScorePercent = _stmt.getLong(_columnIndexOfMinimumScorePercent).toInt()
          val _tmpMaxAttempts: Int
          _tmpMaxAttempts = _stmt.getLong(_columnIndexOfMaxAttempts).toInt()
          val _tmpRetryRuleDe: String
          _tmpRetryRuleDe = _stmt.getText(_columnIndexOfRetryRuleDe)
          val _tmpDelayedTransferTaskDe: String
          _tmpDelayedTransferTaskDe = _stmt.getText(_columnIndexOfDelayedTransferTaskDe)
          val _tmpTransferDelayHours: Int
          _tmpTransferDelayHours = _stmt.getLong(_columnIndexOfTransferDelayHours).toInt()
          val _tmpInterventionType: String
          _tmpInterventionType = _stmt.getText(_columnIndexOfInterventionType)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpAttemptedCount: Int
          _tmpAttemptedCount = _stmt.getLong(_columnIndexOfAttemptedCount).toInt()
          val _tmpCorrectCount: Int
          _tmpCorrectCount = _stmt.getLong(_columnIndexOfCorrectCount).toInt()
          val _tmpDueAt: Long
          _tmpDueAt = _stmt.getLong(_columnIndexOfDueAt)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceSummary: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceSummary)) {
            _tmpSourceResourceSummary = null
          } else {
            _tmpSourceResourceSummary = _stmt.getText(_columnIndexOfSourceResourceSummary)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _tmpTask =
              AdaptiveLearningTaskEntity(_tmpTaskId,_tmpPlanId,_tmpSkillId,_tmpTargetPillarId,_tmpEvidenceCount,_tmpEvidenceSummaryDe,_tmpObjectiveDe,_tmpScaffoldingLevel,_tmpTaskConstraintDe,_tmpSuccessCriteriaDe,_tmpMinimumScorePercent,_tmpMaxAttempts,_tmpRetryRuleDe,_tmpDelayedTransferTaskDe,_tmpTransferDelayHours,_tmpInterventionType,_tmpStage,_tmpCycleNumber,_tmpAttemptedCount,_tmpCorrectCount,_tmpDueAt,_tmpStatus,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceSummary,_tmpSourceResourceAccessNote,_tmpCreatedAt,_tmpUpdatedAt)
          val _tmpEvidenceCollection: MutableList<AdaptiveTaskEvidenceEntity>
          val _tmpKey_2: String
          _tmpKey_2 = _stmt.getText(_columnIndexOfTaskId)
          _tmpEvidenceCollection = _collectionEvidence.getValue(_tmpKey_2)
          val _tmpPromptsCollection: MutableList<AdaptiveTaskPromptEntity>
          val _tmpKey_3: String
          _tmpKey_3 = _stmt.getText(_columnIndexOfTaskId)
          _tmpPromptsCollection = _collectionPrompts.getValue(_tmpKey_3)
          _result = AdaptiveTaskWithChildren(_tmpTask,_tmpEvidenceCollection,_tmpPromptsCollection)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPendingAdaptiveTaskForSkill(skillId: String):
      AdaptiveLearningTaskEntity? {
    val _sql: String =
        "SELECT * FROM adaptive_learning_tasks WHERE skillId = ? AND status = 'PENDING' ORDER BY createdAt DESC LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, skillId)
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfPlanId: Int = getColumnIndexOrThrow(_stmt, "planId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTargetPillarId: Int = getColumnIndexOrThrow(_stmt, "targetPillarId")
        val _columnIndexOfEvidenceCount: Int = getColumnIndexOrThrow(_stmt, "evidenceCount")
        val _columnIndexOfEvidenceSummaryDe: Int = getColumnIndexOrThrow(_stmt, "evidenceSummaryDe")
        val _columnIndexOfObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "objectiveDe")
        val _columnIndexOfScaffoldingLevel: Int = getColumnIndexOrThrow(_stmt, "scaffoldingLevel")
        val _columnIndexOfTaskConstraintDe: Int = getColumnIndexOrThrow(_stmt, "taskConstraintDe")
        val _columnIndexOfSuccessCriteriaDe: Int = getColumnIndexOrThrow(_stmt, "successCriteriaDe")
        val _columnIndexOfMinimumScorePercent: Int = getColumnIndexOrThrow(_stmt,
            "minimumScorePercent")
        val _columnIndexOfMaxAttempts: Int = getColumnIndexOrThrow(_stmt, "maxAttempts")
        val _columnIndexOfRetryRuleDe: Int = getColumnIndexOrThrow(_stmt, "retryRuleDe")
        val _columnIndexOfDelayedTransferTaskDe: Int = getColumnIndexOrThrow(_stmt,
            "delayedTransferTaskDe")
        val _columnIndexOfTransferDelayHours: Int = getColumnIndexOrThrow(_stmt,
            "transferDelayHours")
        val _columnIndexOfInterventionType: Int = getColumnIndexOrThrow(_stmt, "interventionType")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfAttemptedCount: Int = getColumnIndexOrThrow(_stmt, "attemptedCount")
        val _columnIndexOfCorrectCount: Int = getColumnIndexOrThrow(_stmt, "correctCount")
        val _columnIndexOfDueAt: Int = getColumnIndexOrThrow(_stmt, "dueAt")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceSummary: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceSummary")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: AdaptiveLearningTaskEntity?
        if (_stmt.step()) {
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpPlanId: String
          _tmpPlanId = _stmt.getText(_columnIndexOfPlanId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTargetPillarId: String
          _tmpTargetPillarId = _stmt.getText(_columnIndexOfTargetPillarId)
          val _tmpEvidenceCount: Int
          _tmpEvidenceCount = _stmt.getLong(_columnIndexOfEvidenceCount).toInt()
          val _tmpEvidenceSummaryDe: String
          _tmpEvidenceSummaryDe = _stmt.getText(_columnIndexOfEvidenceSummaryDe)
          val _tmpObjectiveDe: String
          _tmpObjectiveDe = _stmt.getText(_columnIndexOfObjectiveDe)
          val _tmpScaffoldingLevel: Int
          _tmpScaffoldingLevel = _stmt.getLong(_columnIndexOfScaffoldingLevel).toInt()
          val _tmpTaskConstraintDe: String
          _tmpTaskConstraintDe = _stmt.getText(_columnIndexOfTaskConstraintDe)
          val _tmpSuccessCriteriaDe: String
          _tmpSuccessCriteriaDe = _stmt.getText(_columnIndexOfSuccessCriteriaDe)
          val _tmpMinimumScorePercent: Int
          _tmpMinimumScorePercent = _stmt.getLong(_columnIndexOfMinimumScorePercent).toInt()
          val _tmpMaxAttempts: Int
          _tmpMaxAttempts = _stmt.getLong(_columnIndexOfMaxAttempts).toInt()
          val _tmpRetryRuleDe: String
          _tmpRetryRuleDe = _stmt.getText(_columnIndexOfRetryRuleDe)
          val _tmpDelayedTransferTaskDe: String
          _tmpDelayedTransferTaskDe = _stmt.getText(_columnIndexOfDelayedTransferTaskDe)
          val _tmpTransferDelayHours: Int
          _tmpTransferDelayHours = _stmt.getLong(_columnIndexOfTransferDelayHours).toInt()
          val _tmpInterventionType: String
          _tmpInterventionType = _stmt.getText(_columnIndexOfInterventionType)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpAttemptedCount: Int
          _tmpAttemptedCount = _stmt.getLong(_columnIndexOfAttemptedCount).toInt()
          val _tmpCorrectCount: Int
          _tmpCorrectCount = _stmt.getLong(_columnIndexOfCorrectCount).toInt()
          val _tmpDueAt: Long
          _tmpDueAt = _stmt.getLong(_columnIndexOfDueAt)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceSummary: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceSummary)) {
            _tmpSourceResourceSummary = null
          } else {
            _tmpSourceResourceSummary = _stmt.getText(_columnIndexOfSourceResourceSummary)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _result =
              AdaptiveLearningTaskEntity(_tmpTaskId,_tmpPlanId,_tmpSkillId,_tmpTargetPillarId,_tmpEvidenceCount,_tmpEvidenceSummaryDe,_tmpObjectiveDe,_tmpScaffoldingLevel,_tmpTaskConstraintDe,_tmpSuccessCriteriaDe,_tmpMinimumScorePercent,_tmpMaxAttempts,_tmpRetryRuleDe,_tmpDelayedTransferTaskDe,_tmpTransferDelayHours,_tmpInterventionType,_tmpStage,_tmpCycleNumber,_tmpAttemptedCount,_tmpCorrectCount,_tmpDueAt,_tmpStatus,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceSummary,_tmpSourceResourceAccessNote,_tmpCreatedAt,_tmpUpdatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getDueAdaptiveLearningTasks(now: Long):
      List<AdaptiveLearningTaskEntity> {
    val _sql: String =
        "SELECT * FROM adaptive_learning_tasks WHERE status = 'PENDING' AND dueAt <= ? ORDER BY dueAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, now)
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfPlanId: Int = getColumnIndexOrThrow(_stmt, "planId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTargetPillarId: Int = getColumnIndexOrThrow(_stmt, "targetPillarId")
        val _columnIndexOfEvidenceCount: Int = getColumnIndexOrThrow(_stmt, "evidenceCount")
        val _columnIndexOfEvidenceSummaryDe: Int = getColumnIndexOrThrow(_stmt, "evidenceSummaryDe")
        val _columnIndexOfObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "objectiveDe")
        val _columnIndexOfScaffoldingLevel: Int = getColumnIndexOrThrow(_stmt, "scaffoldingLevel")
        val _columnIndexOfTaskConstraintDe: Int = getColumnIndexOrThrow(_stmt, "taskConstraintDe")
        val _columnIndexOfSuccessCriteriaDe: Int = getColumnIndexOrThrow(_stmt, "successCriteriaDe")
        val _columnIndexOfMinimumScorePercent: Int = getColumnIndexOrThrow(_stmt,
            "minimumScorePercent")
        val _columnIndexOfMaxAttempts: Int = getColumnIndexOrThrow(_stmt, "maxAttempts")
        val _columnIndexOfRetryRuleDe: Int = getColumnIndexOrThrow(_stmt, "retryRuleDe")
        val _columnIndexOfDelayedTransferTaskDe: Int = getColumnIndexOrThrow(_stmt,
            "delayedTransferTaskDe")
        val _columnIndexOfTransferDelayHours: Int = getColumnIndexOrThrow(_stmt,
            "transferDelayHours")
        val _columnIndexOfInterventionType: Int = getColumnIndexOrThrow(_stmt, "interventionType")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfAttemptedCount: Int = getColumnIndexOrThrow(_stmt, "attemptedCount")
        val _columnIndexOfCorrectCount: Int = getColumnIndexOrThrow(_stmt, "correctCount")
        val _columnIndexOfDueAt: Int = getColumnIndexOrThrow(_stmt, "dueAt")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceSummary: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceSummary")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<AdaptiveLearningTaskEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AdaptiveLearningTaskEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpPlanId: String
          _tmpPlanId = _stmt.getText(_columnIndexOfPlanId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTargetPillarId: String
          _tmpTargetPillarId = _stmt.getText(_columnIndexOfTargetPillarId)
          val _tmpEvidenceCount: Int
          _tmpEvidenceCount = _stmt.getLong(_columnIndexOfEvidenceCount).toInt()
          val _tmpEvidenceSummaryDe: String
          _tmpEvidenceSummaryDe = _stmt.getText(_columnIndexOfEvidenceSummaryDe)
          val _tmpObjectiveDe: String
          _tmpObjectiveDe = _stmt.getText(_columnIndexOfObjectiveDe)
          val _tmpScaffoldingLevel: Int
          _tmpScaffoldingLevel = _stmt.getLong(_columnIndexOfScaffoldingLevel).toInt()
          val _tmpTaskConstraintDe: String
          _tmpTaskConstraintDe = _stmt.getText(_columnIndexOfTaskConstraintDe)
          val _tmpSuccessCriteriaDe: String
          _tmpSuccessCriteriaDe = _stmt.getText(_columnIndexOfSuccessCriteriaDe)
          val _tmpMinimumScorePercent: Int
          _tmpMinimumScorePercent = _stmt.getLong(_columnIndexOfMinimumScorePercent).toInt()
          val _tmpMaxAttempts: Int
          _tmpMaxAttempts = _stmt.getLong(_columnIndexOfMaxAttempts).toInt()
          val _tmpRetryRuleDe: String
          _tmpRetryRuleDe = _stmt.getText(_columnIndexOfRetryRuleDe)
          val _tmpDelayedTransferTaskDe: String
          _tmpDelayedTransferTaskDe = _stmt.getText(_columnIndexOfDelayedTransferTaskDe)
          val _tmpTransferDelayHours: Int
          _tmpTransferDelayHours = _stmt.getLong(_columnIndexOfTransferDelayHours).toInt()
          val _tmpInterventionType: String
          _tmpInterventionType = _stmt.getText(_columnIndexOfInterventionType)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpAttemptedCount: Int
          _tmpAttemptedCount = _stmt.getLong(_columnIndexOfAttemptedCount).toInt()
          val _tmpCorrectCount: Int
          _tmpCorrectCount = _stmt.getLong(_columnIndexOfCorrectCount).toInt()
          val _tmpDueAt: Long
          _tmpDueAt = _stmt.getLong(_columnIndexOfDueAt)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceSummary: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceSummary)) {
            _tmpSourceResourceSummary = null
          } else {
            _tmpSourceResourceSummary = _stmt.getText(_columnIndexOfSourceResourceSummary)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item =
              AdaptiveLearningTaskEntity(_tmpTaskId,_tmpPlanId,_tmpSkillId,_tmpTargetPillarId,_tmpEvidenceCount,_tmpEvidenceSummaryDe,_tmpObjectiveDe,_tmpScaffoldingLevel,_tmpTaskConstraintDe,_tmpSuccessCriteriaDe,_tmpMinimumScorePercent,_tmpMaxAttempts,_tmpRetryRuleDe,_tmpDelayedTransferTaskDe,_tmpTransferDelayHours,_tmpInterventionType,_tmpStage,_tmpCycleNumber,_tmpAttemptedCount,_tmpCorrectCount,_tmpDueAt,_tmpStatus,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceSummary,_tmpSourceResourceAccessNote,_tmpCreatedAt,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAdaptiveTaskPrompts(): Flow<List<AdaptiveTaskPromptEntity>> {
    val _sql: String = "SELECT * FROM adaptive_task_prompts"
    return createFlow(__db, false, arrayOf("adaptive_task_prompts")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfPromptIndex: Int = getColumnIndexOrThrow(_stmt, "promptIndex")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTitleDe: Int = getColumnIndexOrThrow(_stmt, "titleDe")
        val _columnIndexOfContextDe: Int = getColumnIndexOrThrow(_stmt, "contextDe")
        val _columnIndexOfInstructionDe: Int = getColumnIndexOrThrow(_stmt, "instructionDe")
        val _columnIndexOfTargetObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "targetObjectiveDe")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<AdaptiveTaskPromptEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AdaptiveTaskPromptEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpPromptIndex: Int
          _tmpPromptIndex = _stmt.getLong(_columnIndexOfPromptIndex).toInt()
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTitleDe: String
          _tmpTitleDe = _stmt.getText(_columnIndexOfTitleDe)
          val _tmpContextDe: String
          _tmpContextDe = _stmt.getText(_columnIndexOfContextDe)
          val _tmpInstructionDe: String
          _tmpInstructionDe = _stmt.getText(_columnIndexOfInstructionDe)
          val _tmpTargetObjectiveDe: String
          _tmpTargetObjectiveDe = _stmt.getText(_columnIndexOfTargetObjectiveDe)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              AdaptiveTaskPromptEntity(_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpPromptIndex,_tmpPromptId,_tmpSkillId,_tmpTitleDe,_tmpContextDe,_tmpInstructionDe,_tmpTargetObjectiveDe,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceAccessNote,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAdaptiveTaskPrompts(
    taskId: String,
    stage: String,
    cycleNumber: Int,
  ): List<AdaptiveTaskPromptEntity> {
    val _sql: String =
        "SELECT * FROM adaptive_task_prompts WHERE taskId = ? AND stage = ? AND cycleNumber = ? ORDER BY promptIndex"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        _argIndex = 2
        _stmt.bindText(_argIndex, stage)
        _argIndex = 3
        _stmt.bindLong(_argIndex, cycleNumber.toLong())
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfPromptIndex: Int = getColumnIndexOrThrow(_stmt, "promptIndex")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTitleDe: Int = getColumnIndexOrThrow(_stmt, "titleDe")
        val _columnIndexOfContextDe: Int = getColumnIndexOrThrow(_stmt, "contextDe")
        val _columnIndexOfInstructionDe: Int = getColumnIndexOrThrow(_stmt, "instructionDe")
        val _columnIndexOfTargetObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "targetObjectiveDe")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<AdaptiveTaskPromptEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AdaptiveTaskPromptEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpPromptIndex: Int
          _tmpPromptIndex = _stmt.getLong(_columnIndexOfPromptIndex).toInt()
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTitleDe: String
          _tmpTitleDe = _stmt.getText(_columnIndexOfTitleDe)
          val _tmpContextDe: String
          _tmpContextDe = _stmt.getText(_columnIndexOfContextDe)
          val _tmpInstructionDe: String
          _tmpInstructionDe = _stmt.getText(_columnIndexOfInstructionDe)
          val _tmpTargetObjectiveDe: String
          _tmpTargetObjectiveDe = _stmt.getText(_columnIndexOfTargetObjectiveDe)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              AdaptiveTaskPromptEntity(_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpPromptIndex,_tmpPromptId,_tmpSkillId,_tmpTitleDe,_tmpContextDe,_tmpInstructionDe,_tmpTargetObjectiveDe,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceAccessNote,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRecentAdaptiveTaskPrompts(limit: Int):
      List<AdaptiveTaskPromptEntity> {
    val _sql: String = "SELECT * FROM adaptive_task_prompts ORDER BY createdAt DESC LIMIT ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfPromptIndex: Int = getColumnIndexOrThrow(_stmt, "promptIndex")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _columnIndexOfTitleDe: Int = getColumnIndexOrThrow(_stmt, "titleDe")
        val _columnIndexOfContextDe: Int = getColumnIndexOrThrow(_stmt, "contextDe")
        val _columnIndexOfInstructionDe: Int = getColumnIndexOrThrow(_stmt, "instructionDe")
        val _columnIndexOfTargetObjectiveDe: Int = getColumnIndexOrThrow(_stmt, "targetObjectiveDe")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<AdaptiveTaskPromptEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AdaptiveTaskPromptEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpPromptIndex: Int
          _tmpPromptIndex = _stmt.getLong(_columnIndexOfPromptIndex).toInt()
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTitleDe: String
          _tmpTitleDe = _stmt.getText(_columnIndexOfTitleDe)
          val _tmpContextDe: String
          _tmpContextDe = _stmt.getText(_columnIndexOfContextDe)
          val _tmpInstructionDe: String
          _tmpInstructionDe = _stmt.getText(_columnIndexOfInstructionDe)
          val _tmpTargetObjectiveDe: String
          _tmpTargetObjectiveDe = _stmt.getText(_columnIndexOfTargetObjectiveDe)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              AdaptiveTaskPromptEntity(_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpPromptIndex,_tmpPromptId,_tmpSkillId,_tmpTitleDe,_tmpContextDe,_tmpInstructionDe,_tmpTargetObjectiveDe,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceAccessNote,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAdaptiveTaskEvidence(
    taskId: String,
    stage: String,
    cycleNumber: Int,
  ): List<AdaptiveTaskEvidenceEntity> {
    val _sql: String =
        "SELECT * FROM adaptive_task_evidence WHERE taskId = ? AND stage = ? AND cycleNumber = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        _argIndex = 2
        _stmt.bindText(_argIndex, stage)
        _argIndex = 3
        _stmt.bindLong(_argIndex, cycleNumber.toLong())
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfItemId: Int = getColumnIndexOrThrow(_stmt, "itemId")
        val _columnIndexOfIsCorrect: Int = getColumnIndexOrThrow(_stmt, "isCorrect")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfObservedAt: Int = getColumnIndexOrThrow(_stmt, "observedAt")
        val _result: MutableList<AdaptiveTaskEvidenceEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AdaptiveTaskEvidenceEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpItemId: String
          _tmpItemId = _stmt.getText(_columnIndexOfItemId)
          val _tmpIsCorrect: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCorrect).toInt()
          _tmpIsCorrect = _tmp != 0
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpObservedAt: Long
          _tmpObservedAt = _stmt.getLong(_columnIndexOfObservedAt)
          _item =
              AdaptiveTaskEvidenceEntity(_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpItemId,_tmpIsCorrect,_tmpScorePercent,_tmpObservedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRecentLearningObservations(limit: Int):
      List<LearningObservationEntity> {
    val _sql: String = "SELECT * FROM learning_observations ORDER BY createdAt DESC LIMIT ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: MutableList<LearningObservationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LearningObservationEntity
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _item =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeValidLearningObservations(): Flow<List<LearningObservationEntity>> {
    val _sql: String =
        "SELECT * FROM learning_observations WHERE isValid = 1 AND scorePercent IS NOT NULL ORDER BY createdAt DESC LIMIT 200"
    return createFlow(__db, false, arrayOf("learning_observations")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: MutableList<LearningObservationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LearningObservationEntity
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _item =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getValidObservationsForTask(taskType: String):
      List<LearningObservationEntity> {
    val _sql: String =
        "SELECT * FROM learning_observations WHERE taskType = ? AND isValid = 1 ORDER BY createdAt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskType)
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: MutableList<LearningObservationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LearningObservationEntity
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _item =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllObservationsForTask(taskType: String):
      List<LearningObservationEntity> {
    val _sql: String = "SELECT * FROM learning_observations WHERE taskType = ? ORDER BY createdAt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskType)
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: MutableList<LearningObservationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LearningObservationEntity
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _item =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getComparableLearningObservations(taskType: String,
      itemVersion: String): List<LearningObservationEntity> {
    val _sql: String =
        "SELECT * FROM learning_observations WHERE taskType = ? AND itemVersion = ? AND isValid = 1 ORDER BY createdAt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskType)
        _argIndex = 2
        _stmt.bindText(_argIndex, itemVersion)
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: MutableList<LearningObservationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LearningObservationEntity
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _item =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getScoredLearningObservationsSince(startedAt: Long):
      List<LearningObservationEntity> {
    val _sql: String =
        "SELECT * FROM learning_observations WHERE createdAt >= ? AND isValid = 1 AND scorePercent IS NOT NULL ORDER BY createdAt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, startedAt)
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: MutableList<LearningObservationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LearningObservationEntity
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _item =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getScoredLearningObservationsInWindow(fromMs: Long, toMs: Long):
      List<LearningObservationEntity> {
    val _sql: String =
        "SELECT * FROM learning_observations WHERE createdAt BETWEEN ? AND ? AND isValid = 1 AND scorePercent IS NOT NULL ORDER BY createdAt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, fromMs)
        _argIndex = 2
        _stmt.bindLong(_argIndex, toMs)
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: MutableList<LearningObservationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LearningObservationEntity
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _item =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPreviousComparableLearningObservation(
    taskType: String,
    itemVersion: String,
    beforeTime: Long,
  ): LearningObservationEntity? {
    val _sql: String =
        "SELECT * FROM learning_observations WHERE taskType = ? AND itemVersion = ? AND isValid = 1 AND scorePercent IS NOT NULL AND createdAt < ? ORDER BY createdAt DESC LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskType)
        _argIndex = 2
        _stmt.bindText(_argIndex, itemVersion)
        _argIndex = 3
        _stmt.bindLong(_argIndex, beforeTime)
        val _columnIndexOfObservationId: Int = getColumnIndexOrThrow(_stmt, "observationId")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfItemVersion: Int = getColumnIndexOrThrow(_stmt, "itemVersion")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDimensionsJson: Int = getColumnIndexOrThrow(_stmt, "dimensionsJson")
        val _columnIndexOfRawEvidenceJson: Int = getColumnIndexOrThrow(_stmt, "rawEvidenceJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfIsValid: Int = getColumnIndexOrThrow(_stmt, "isValid")
        val _columnIndexOfValidityReason: Int = getColumnIndexOrThrow(_stmt, "validityReason")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfRecordingUri: Int = getColumnIndexOrThrow(_stmt, "recordingUri")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfSkillId: Int = getColumnIndexOrThrow(_stmt, "skillId")
        val _result: LearningObservationEntity?
        if (_stmt.step()) {
          val _tmpObservationId: String
          _tmpObservationId = _stmt.getText(_columnIndexOfObservationId)
          val _tmpSessionId: String?
          if (_stmt.isNull(_columnIndexOfSessionId)) {
            _tmpSessionId = null
          } else {
            _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          }
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpItemVersion: String
          _tmpItemVersion = _stmt.getText(_columnIndexOfItemVersion)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpDimensionsJson: String
          _tmpDimensionsJson = _stmt.getText(_columnIndexOfDimensionsJson)
          val _tmpRawEvidenceJson: String
          _tmpRawEvidenceJson = _stmt.getText(_columnIndexOfRawEvidenceJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpIsValid: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsValid).toInt()
          _tmpIsValid = _tmp != 0
          val _tmpValidityReason: String?
          if (_stmt.isNull(_columnIndexOfValidityReason)) {
            _tmpValidityReason = null
          } else {
            _tmpValidityReason = _stmt.getText(_columnIndexOfValidityReason)
          }
          val _tmpPromptId: String?
          if (_stmt.isNull(_columnIndexOfPromptId)) {
            _tmpPromptId = null
          } else {
            _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          }
          val _tmpRecordingUri: String?
          if (_stmt.isNull(_columnIndexOfRecordingUri)) {
            _tmpRecordingUri = null
          } else {
            _tmpRecordingUri = _stmt.getText(_columnIndexOfRecordingUri)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpSkillId: String?
          if (_stmt.isNull(_columnIndexOfSkillId)) {
            _tmpSkillId = null
          } else {
            _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          }
          _result =
              LearningObservationEntity(_tmpObservationId,_tmpSessionId,_tmpTaskType,_tmpItemVersion,_tmpPillarId,_tmpScorePercent,_tmpDimensionsJson,_tmpRawEvidenceJson,_tmpEvaluatorVersion,_tmpConfidence,_tmpIsValid,_tmpValidityReason,_tmpPromptId,_tmpRecordingUri,_tmpCreatedAt,_tmpSkillId)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeSpeakingRecordings(): Flow<List<SpeakingRecordingEntity>> {
    val _sql: String = "SELECT * FROM speaking_recordings ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("speaking_recordings")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfRecordingId: Int = getColumnIndexOrThrow(_stmt, "recordingId")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfAudioUri: Int = getColumnIndexOrThrow(_stmt, "audioUri")
        val _columnIndexOfTranscript: Int = getColumnIndexOrThrow(_stmt, "transcript")
        val _columnIndexOfAssessmentObservationId: Int = getColumnIndexOrThrow(_stmt,
            "assessmentObservationId")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<SpeakingRecordingEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SpeakingRecordingEntity
          val _tmpRecordingId: String
          _tmpRecordingId = _stmt.getText(_columnIndexOfRecordingId)
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpAudioUri: String?
          if (_stmt.isNull(_columnIndexOfAudioUri)) {
            _tmpAudioUri = null
          } else {
            _tmpAudioUri = _stmt.getText(_columnIndexOfAudioUri)
          }
          val _tmpTranscript: String
          _tmpTranscript = _stmt.getText(_columnIndexOfTranscript)
          val _tmpAssessmentObservationId: String?
          if (_stmt.isNull(_columnIndexOfAssessmentObservationId)) {
            _tmpAssessmentObservationId = null
          } else {
            _tmpAssessmentObservationId = _stmt.getText(_columnIndexOfAssessmentObservationId)
          }
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              SpeakingRecordingEntity(_tmpRecordingId,_tmpPromptId,_tmpTaskType,_tmpAudioUri,_tmpTranscript,_tmpAssessmentObservationId,_tmpEvaluatorVersion,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRecordingsForPrompt(promptId: String):
      List<SpeakingRecordingEntity> {
    val _sql: String = "SELECT * FROM speaking_recordings WHERE promptId = ? ORDER BY createdAt ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, promptId)
        val _columnIndexOfRecordingId: Int = getColumnIndexOrThrow(_stmt, "recordingId")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfAudioUri: Int = getColumnIndexOrThrow(_stmt, "audioUri")
        val _columnIndexOfTranscript: Int = getColumnIndexOrThrow(_stmt, "transcript")
        val _columnIndexOfAssessmentObservationId: Int = getColumnIndexOrThrow(_stmt,
            "assessmentObservationId")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<SpeakingRecordingEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SpeakingRecordingEntity
          val _tmpRecordingId: String
          _tmpRecordingId = _stmt.getText(_columnIndexOfRecordingId)
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpAudioUri: String?
          if (_stmt.isNull(_columnIndexOfAudioUri)) {
            _tmpAudioUri = null
          } else {
            _tmpAudioUri = _stmt.getText(_columnIndexOfAudioUri)
          }
          val _tmpTranscript: String
          _tmpTranscript = _stmt.getText(_columnIndexOfTranscript)
          val _tmpAssessmentObservationId: String?
          if (_stmt.isNull(_columnIndexOfAssessmentObservationId)) {
            _tmpAssessmentObservationId = null
          } else {
            _tmpAssessmentObservationId = _stmt.getText(_columnIndexOfAssessmentObservationId)
          }
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              SpeakingRecordingEntity(_tmpRecordingId,_tmpPromptId,_tmpTaskType,_tmpAudioUri,_tmpTranscript,_tmpAssessmentObservationId,_tmpEvaluatorVersion,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSpeakingRecording(recordingId: String): SpeakingRecordingEntity? {
    val _sql: String = "SELECT * FROM speaking_recordings WHERE recordingId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, recordingId)
        val _columnIndexOfRecordingId: Int = getColumnIndexOrThrow(_stmt, "recordingId")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfTaskType: Int = getColumnIndexOrThrow(_stmt, "taskType")
        val _columnIndexOfAudioUri: Int = getColumnIndexOrThrow(_stmt, "audioUri")
        val _columnIndexOfTranscript: Int = getColumnIndexOrThrow(_stmt, "transcript")
        val _columnIndexOfAssessmentObservationId: Int = getColumnIndexOrThrow(_stmt,
            "assessmentObservationId")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: SpeakingRecordingEntity?
        if (_stmt.step()) {
          val _tmpRecordingId: String
          _tmpRecordingId = _stmt.getText(_columnIndexOfRecordingId)
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpTaskType: String
          _tmpTaskType = _stmt.getText(_columnIndexOfTaskType)
          val _tmpAudioUri: String?
          if (_stmt.isNull(_columnIndexOfAudioUri)) {
            _tmpAudioUri = null
          } else {
            _tmpAudioUri = _stmt.getText(_columnIndexOfAudioUri)
          }
          val _tmpTranscript: String
          _tmpTranscript = _stmt.getText(_columnIndexOfTranscript)
          val _tmpAssessmentObservationId: String?
          if (_stmt.isNull(_columnIndexOfAssessmentObservationId)) {
            _tmpAssessmentObservationId = null
          } else {
            _tmpAssessmentObservationId = _stmt.getText(_columnIndexOfAssessmentObservationId)
          }
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _result =
              SpeakingRecordingEntity(_tmpRecordingId,_tmpPromptId,_tmpTaskType,_tmpAudioUri,_tmpTranscript,_tmpAssessmentObservationId,_tmpEvaluatorVersion,_tmpCreatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeWritingSubmissions(): Flow<List<WritingSubmissionEntity>> {
    val _sql: String = "SELECT * FROM writing_submissions ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("writing_submissions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSubmissionId: Int = getColumnIndexOrThrow(_stmt, "submissionId")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfWritingType: Int = getColumnIndexOrThrow(_stmt, "writingType")
        val _columnIndexOfDraftText: Int = getColumnIndexOrThrow(_stmt, "draftText")
        val _columnIndexOfFeedbackJson: Int = getColumnIndexOrThrow(_stmt, "feedbackJson")
        val _columnIndexOfRewrittenText: Int = getColumnIndexOrThrow(_stmt, "rewrittenText")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfAttemptNumber: Int = getColumnIndexOrThrow(_stmt, "attemptNumber")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<WritingSubmissionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WritingSubmissionEntity
          val _tmpSubmissionId: String
          _tmpSubmissionId = _stmt.getText(_columnIndexOfSubmissionId)
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpWritingType: String
          _tmpWritingType = _stmt.getText(_columnIndexOfWritingType)
          val _tmpDraftText: String
          _tmpDraftText = _stmt.getText(_columnIndexOfDraftText)
          val _tmpFeedbackJson: String
          _tmpFeedbackJson = _stmt.getText(_columnIndexOfFeedbackJson)
          val _tmpRewrittenText: String?
          if (_stmt.isNull(_columnIndexOfRewrittenText)) {
            _tmpRewrittenText = null
          } else {
            _tmpRewrittenText = _stmt.getText(_columnIndexOfRewrittenText)
          }
          val _tmpScorePercent: Int
          _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          val _tmpAttemptNumber: Int
          _tmpAttemptNumber = _stmt.getLong(_columnIndexOfAttemptNumber).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              WritingSubmissionEntity(_tmpSubmissionId,_tmpPromptId,_tmpWritingType,_tmpDraftText,_tmpFeedbackJson,_tmpRewrittenText,_tmpScorePercent,_tmpAttemptNumber,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getWritingSubmissionsForPrompt(promptId: String):
      List<WritingSubmissionEntity> {
    val _sql: String =
        "SELECT * FROM writing_submissions WHERE promptId = ? ORDER BY attemptNumber ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, promptId)
        val _columnIndexOfSubmissionId: Int = getColumnIndexOrThrow(_stmt, "submissionId")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfWritingType: Int = getColumnIndexOrThrow(_stmt, "writingType")
        val _columnIndexOfDraftText: Int = getColumnIndexOrThrow(_stmt, "draftText")
        val _columnIndexOfFeedbackJson: Int = getColumnIndexOrThrow(_stmt, "feedbackJson")
        val _columnIndexOfRewrittenText: Int = getColumnIndexOrThrow(_stmt, "rewrittenText")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfAttemptNumber: Int = getColumnIndexOrThrow(_stmt, "attemptNumber")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<WritingSubmissionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WritingSubmissionEntity
          val _tmpSubmissionId: String
          _tmpSubmissionId = _stmt.getText(_columnIndexOfSubmissionId)
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpWritingType: String
          _tmpWritingType = _stmt.getText(_columnIndexOfWritingType)
          val _tmpDraftText: String
          _tmpDraftText = _stmt.getText(_columnIndexOfDraftText)
          val _tmpFeedbackJson: String
          _tmpFeedbackJson = _stmt.getText(_columnIndexOfFeedbackJson)
          val _tmpRewrittenText: String?
          if (_stmt.isNull(_columnIndexOfRewrittenText)) {
            _tmpRewrittenText = null
          } else {
            _tmpRewrittenText = _stmt.getText(_columnIndexOfRewrittenText)
          }
          val _tmpScorePercent: Int
          _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          val _tmpAttemptNumber: Int
          _tmpAttemptNumber = _stmt.getLong(_columnIndexOfAttemptNumber).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              WritingSubmissionEntity(_tmpSubmissionId,_tmpPromptId,_tmpWritingType,_tmpDraftText,_tmpFeedbackJson,_tmpRewrittenText,_tmpScorePercent,_tmpAttemptNumber,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAssessmentResults(): Flow<List<AssessmentResultEntity>> {
    val _sql: String = "SELECT * FROM assessment_results ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("assessment_results")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfAssessmentId: Int = getColumnIndexOrThrow(_stmt, "assessmentId")
        val _columnIndexOfAssessmentType: Int = getColumnIndexOrThrow(_stmt, "assessmentType")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfStructuredPayload: Int = getColumnIndexOrThrow(_stmt, "structuredPayload")
        val _columnIndexOfModelVersion: Int = getColumnIndexOrThrow(_stmt, "modelVersion")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfRubricVersion: Int = getColumnIndexOrThrow(_stmt, "rubricVersion")
        val _result: MutableList<AssessmentResultEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AssessmentResultEntity
          val _tmpAssessmentId: String
          _tmpAssessmentId = _stmt.getText(_columnIndexOfAssessmentId)
          val _tmpAssessmentType: String
          _tmpAssessmentType = _stmt.getText(_columnIndexOfAssessmentType)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int
          _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          val _tmpDurationMs: Long?
          if (_stmt.isNull(_columnIndexOfDurationMs)) {
            _tmpDurationMs = null
          } else {
            _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          }
          val _tmpStructuredPayload: String
          _tmpStructuredPayload = _stmt.getText(_columnIndexOfStructuredPayload)
          val _tmpModelVersion: String
          _tmpModelVersion = _stmt.getText(_columnIndexOfModelVersion)
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpRubricVersion: String
          _tmpRubricVersion = _stmt.getText(_columnIndexOfRubricVersion)
          _item =
              AssessmentResultEntity(_tmpAssessmentId,_tmpAssessmentType,_tmpPillarId,_tmpScorePercent,_tmpDurationMs,_tmpStructuredPayload,_tmpModelVersion,_tmpProvenance,_tmpCreatedAt,_tmpRubricVersion)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRecentAssessmentResults(limit: Int): List<AssessmentResultEntity> {
    val _sql: String = "SELECT * FROM assessment_results ORDER BY createdAt DESC LIMIT ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfAssessmentId: Int = getColumnIndexOrThrow(_stmt, "assessmentId")
        val _columnIndexOfAssessmentType: Int = getColumnIndexOrThrow(_stmt, "assessmentType")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfScorePercent: Int = getColumnIndexOrThrow(_stmt, "scorePercent")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfStructuredPayload: Int = getColumnIndexOrThrow(_stmt, "structuredPayload")
        val _columnIndexOfModelVersion: Int = getColumnIndexOrThrow(_stmt, "modelVersion")
        val _columnIndexOfProvenance: Int = getColumnIndexOrThrow(_stmt, "provenance")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfRubricVersion: Int = getColumnIndexOrThrow(_stmt, "rubricVersion")
        val _result: MutableList<AssessmentResultEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AssessmentResultEntity
          val _tmpAssessmentId: String
          _tmpAssessmentId = _stmt.getText(_columnIndexOfAssessmentId)
          val _tmpAssessmentType: String
          _tmpAssessmentType = _stmt.getText(_columnIndexOfAssessmentType)
          val _tmpPillarId: String?
          if (_stmt.isNull(_columnIndexOfPillarId)) {
            _tmpPillarId = null
          } else {
            _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          }
          val _tmpScorePercent: Int
          _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          val _tmpDurationMs: Long?
          if (_stmt.isNull(_columnIndexOfDurationMs)) {
            _tmpDurationMs = null
          } else {
            _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          }
          val _tmpStructuredPayload: String
          _tmpStructuredPayload = _stmt.getText(_columnIndexOfStructuredPayload)
          val _tmpModelVersion: String
          _tmpModelVersion = _stmt.getText(_columnIndexOfModelVersion)
          val _tmpProvenance: String
          _tmpProvenance = _stmt.getText(_columnIndexOfProvenance)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpRubricVersion: String
          _tmpRubricVersion = _stmt.getText(_columnIndexOfRubricVersion)
          _item =
              AssessmentResultEntity(_tmpAssessmentId,_tmpAssessmentType,_tmpPillarId,_tmpScorePercent,_tmpDurationMs,_tmpStructuredPayload,_tmpModelVersion,_tmpProvenance,_tmpCreatedAt,_tmpRubricVersion)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAverageAssessmentScore(assessmentType: String): Float? {
    val _sql: String = "SELECT AVG(scorePercent) FROM assessment_results WHERE assessmentType = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, assessmentType)
        val _result: Float?
        if (_stmt.step()) {
          val _tmp: Float?
          if (_stmt.isNull(0)) {
            _tmp = null
          } else {
            _tmp = _stmt.getDouble(0).toFloat()
          }
          _result = _tmp
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeSpeakingBenchmarkRatings(): Flow<List<SpeakingBenchmarkRatingEntity>> {
    val _sql: String = "SELECT * FROM speaking_benchmark_ratings ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("speaking_benchmark_ratings")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfRecordingId: Int = getColumnIndexOrThrow(_stmt, "recordingId")
        val _columnIndexOfTranscript: Int = getColumnIndexOrThrow(_stmt, "transcript")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfHumanRaterId: Int = getColumnIndexOrThrow(_stmt, "humanRaterId")
        val _columnIndexOfFluencyRating: Int = getColumnIndexOrThrow(_stmt, "fluencyRating")
        val _columnIndexOfPronunciationRating: Int = getColumnIndexOrThrow(_stmt,
            "pronunciationRating")
        val _columnIndexOfInteractionRating: Int = getColumnIndexOrThrow(_stmt, "interactionRating")
        val _columnIndexOfNotes: Int = getColumnIndexOrThrow(_stmt, "notes")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<SpeakingBenchmarkRatingEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SpeakingBenchmarkRatingEntity
          val _tmpRecordingId: String
          _tmpRecordingId = _stmt.getText(_columnIndexOfRecordingId)
          val _tmpTranscript: String
          _tmpTranscript = _stmt.getText(_columnIndexOfTranscript)
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpHumanRaterId: String
          _tmpHumanRaterId = _stmt.getText(_columnIndexOfHumanRaterId)
          val _tmpFluencyRating: Int
          _tmpFluencyRating = _stmt.getLong(_columnIndexOfFluencyRating).toInt()
          val _tmpPronunciationRating: Int
          _tmpPronunciationRating = _stmt.getLong(_columnIndexOfPronunciationRating).toInt()
          val _tmpInteractionRating: Int
          _tmpInteractionRating = _stmt.getLong(_columnIndexOfInteractionRating).toInt()
          val _tmpNotes: String
          _tmpNotes = _stmt.getText(_columnIndexOfNotes)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              SpeakingBenchmarkRatingEntity(_tmpRecordingId,_tmpTranscript,_tmpPromptId,_tmpHumanRaterId,_tmpFluencyRating,_tmpPronunciationRating,_tmpInteractionRating,_tmpNotes,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAllPillarMastery(): Flow<List<PillarMasteryEntity>> {
    val _sql: String = "SELECT * FROM pillar_mastery"
    return createFlow(__db, false, arrayOf("pillar_mastery")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfMasteryScore: Int = getColumnIndexOrThrow(_stmt, "masteryScore")
        val _columnIndexOfConfidenceSigma: Int = getColumnIndexOrThrow(_stmt, "confidenceSigma")
        val _columnIndexOfTargetDifficultyTier: Int = getColumnIndexOrThrow(_stmt,
            "targetDifficultyTier")
        val _columnIndexOfAttemptsCount: Int = getColumnIndexOrThrow(_stmt, "attemptsCount")
        val _columnIndexOfCorrectCount: Int = getColumnIndexOrThrow(_stmt, "correctCount")
        val _columnIndexOfRecentStreak: Int = getColumnIndexOrThrow(_stmt, "recentStreak")
        val _columnIndexOfVisualSlidesCompleted: Int = getColumnIndexOrThrow(_stmt,
            "visualSlidesCompleted")
        val _columnIndexOfLastPracticedAt: Int = getColumnIndexOrThrow(_stmt, "lastPracticedAt")
        val _columnIndexOfActivityCompletionCount: Int = getColumnIndexOrThrow(_stmt,
            "activityCompletionCount")
        val _result: MutableList<PillarMasteryEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PillarMasteryEntity
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpMasteryScore: Float
          _tmpMasteryScore = _stmt.getDouble(_columnIndexOfMasteryScore).toFloat()
          val _tmpConfidenceSigma: Float
          _tmpConfidenceSigma = _stmt.getDouble(_columnIndexOfConfidenceSigma).toFloat()
          val _tmpTargetDifficultyTier: Int
          _tmpTargetDifficultyTier = _stmt.getLong(_columnIndexOfTargetDifficultyTier).toInt()
          val _tmpAttemptsCount: Int
          _tmpAttemptsCount = _stmt.getLong(_columnIndexOfAttemptsCount).toInt()
          val _tmpCorrectCount: Int
          _tmpCorrectCount = _stmt.getLong(_columnIndexOfCorrectCount).toInt()
          val _tmpRecentStreak: Int
          _tmpRecentStreak = _stmt.getLong(_columnIndexOfRecentStreak).toInt()
          val _tmpVisualSlidesCompleted: Int
          _tmpVisualSlidesCompleted = _stmt.getLong(_columnIndexOfVisualSlidesCompleted).toInt()
          val _tmpLastPracticedAt: Long
          _tmpLastPracticedAt = _stmt.getLong(_columnIndexOfLastPracticedAt)
          val _tmpActivityCompletionCount: Int
          _tmpActivityCompletionCount = _stmt.getLong(_columnIndexOfActivityCompletionCount).toInt()
          _item =
              PillarMasteryEntity(_tmpPillarId,_tmpMasteryScore,_tmpConfidenceSigma,_tmpTargetDifficultyTier,_tmpAttemptsCount,_tmpCorrectCount,_tmpRecentStreak,_tmpVisualSlidesCompleted,_tmpLastPracticedAt,_tmpActivityCompletionCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllPillarMasteryOnce(): List<PillarMasteryEntity> {
    val _sql: String = "SELECT * FROM pillar_mastery"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfMasteryScore: Int = getColumnIndexOrThrow(_stmt, "masteryScore")
        val _columnIndexOfConfidenceSigma: Int = getColumnIndexOrThrow(_stmt, "confidenceSigma")
        val _columnIndexOfTargetDifficultyTier: Int = getColumnIndexOrThrow(_stmt,
            "targetDifficultyTier")
        val _columnIndexOfAttemptsCount: Int = getColumnIndexOrThrow(_stmt, "attemptsCount")
        val _columnIndexOfCorrectCount: Int = getColumnIndexOrThrow(_stmt, "correctCount")
        val _columnIndexOfRecentStreak: Int = getColumnIndexOrThrow(_stmt, "recentStreak")
        val _columnIndexOfVisualSlidesCompleted: Int = getColumnIndexOrThrow(_stmt,
            "visualSlidesCompleted")
        val _columnIndexOfLastPracticedAt: Int = getColumnIndexOrThrow(_stmt, "lastPracticedAt")
        val _columnIndexOfActivityCompletionCount: Int = getColumnIndexOrThrow(_stmt,
            "activityCompletionCount")
        val _result: MutableList<PillarMasteryEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PillarMasteryEntity
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpMasteryScore: Float
          _tmpMasteryScore = _stmt.getDouble(_columnIndexOfMasteryScore).toFloat()
          val _tmpConfidenceSigma: Float
          _tmpConfidenceSigma = _stmt.getDouble(_columnIndexOfConfidenceSigma).toFloat()
          val _tmpTargetDifficultyTier: Int
          _tmpTargetDifficultyTier = _stmt.getLong(_columnIndexOfTargetDifficultyTier).toInt()
          val _tmpAttemptsCount: Int
          _tmpAttemptsCount = _stmt.getLong(_columnIndexOfAttemptsCount).toInt()
          val _tmpCorrectCount: Int
          _tmpCorrectCount = _stmt.getLong(_columnIndexOfCorrectCount).toInt()
          val _tmpRecentStreak: Int
          _tmpRecentStreak = _stmt.getLong(_columnIndexOfRecentStreak).toInt()
          val _tmpVisualSlidesCompleted: Int
          _tmpVisualSlidesCompleted = _stmt.getLong(_columnIndexOfVisualSlidesCompleted).toInt()
          val _tmpLastPracticedAt: Long
          _tmpLastPracticedAt = _stmt.getLong(_columnIndexOfLastPracticedAt)
          val _tmpActivityCompletionCount: Int
          _tmpActivityCompletionCount = _stmt.getLong(_columnIndexOfActivityCompletionCount).toInt()
          _item =
              PillarMasteryEntity(_tmpPillarId,_tmpMasteryScore,_tmpConfidenceSigma,_tmpTargetDifficultyTier,_tmpAttemptsCount,_tmpCorrectCount,_tmpRecentStreak,_tmpVisualSlidesCompleted,_tmpLastPracticedAt,_tmpActivityCompletionCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeErrorPatterns(): Flow<List<ErrorPatternEntity>> {
    val _sql: String = "SELECT * FROM error_patterns"
    return createFlow(__db, false, arrayOf("error_patterns")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfErrorCount: Int = getColumnIndexOrThrow(_stmt, "errorCount")
        val _columnIndexOfRemediationCount: Int = getColumnIndexOrThrow(_stmt, "remediationCount")
        val _columnIndexOfLastTriggeredAt: Int = getColumnIndexOrThrow(_stmt, "lastTriggeredAt")
        val _result: MutableList<ErrorPatternEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ErrorPatternEntity
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpErrorCount: Int
          _tmpErrorCount = _stmt.getLong(_columnIndexOfErrorCount).toInt()
          val _tmpRemediationCount: Int
          _tmpRemediationCount = _stmt.getLong(_columnIndexOfRemediationCount).toInt()
          val _tmpLastTriggeredAt: Long
          _tmpLastTriggeredAt = _stmt.getLong(_columnIndexOfLastTriggeredAt)
          _item =
              ErrorPatternEntity(_tmpArchetypeId,_tmpErrorCount,_tmpRemediationCount,_tmpLastTriggeredAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getErrorPatternsOnce(): List<ErrorPatternEntity> {
    val _sql: String = "SELECT * FROM error_patterns"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfErrorCount: Int = getColumnIndexOrThrow(_stmt, "errorCount")
        val _columnIndexOfRemediationCount: Int = getColumnIndexOrThrow(_stmt, "remediationCount")
        val _columnIndexOfLastTriggeredAt: Int = getColumnIndexOrThrow(_stmt, "lastTriggeredAt")
        val _result: MutableList<ErrorPatternEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ErrorPatternEntity
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpErrorCount: Int
          _tmpErrorCount = _stmt.getLong(_columnIndexOfErrorCount).toInt()
          val _tmpRemediationCount: Int
          _tmpRemediationCount = _stmt.getLong(_columnIndexOfRemediationCount).toInt()
          val _tmpLastTriggeredAt: Long
          _tmpLastTriggeredAt = _stmt.getLong(_columnIndexOfLastTriggeredAt)
          _item =
              ErrorPatternEntity(_tmpArchetypeId,_tmpErrorCount,_tmpRemediationCount,_tmpLastTriggeredAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeSrsStates(): Flow<List<SrsCardStateEntity>> {
    val _sql: String = "SELECT * FROM srs_card_state"
    return createFlow(__db, false, arrayOf("srs_card_state")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfCardId: Int = getColumnIndexOrThrow(_stmt, "cardId")
        val _columnIndexOfStabilityDays: Int = getColumnIndexOrThrow(_stmt, "stabilityDays")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfRepetitions: Int = getColumnIndexOrThrow(_stmt, "repetitions")
        val _columnIndexOfLapses: Int = getColumnIndexOrThrow(_stmt, "lapses")
        val _columnIndexOfNextReviewAt: Int = getColumnIndexOrThrow(_stmt, "nextReviewAt")
        val _columnIndexOfLastQuality: Int = getColumnIndexOrThrow(_stmt, "lastQuality")
        val _columnIndexOfLastReviewedAt: Int = getColumnIndexOrThrow(_stmt, "lastReviewedAt")
        val _result: MutableList<SrsCardStateEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SrsCardStateEntity
          val _tmpCardId: String
          _tmpCardId = _stmt.getText(_columnIndexOfCardId)
          val _tmpStabilityDays: Float
          _tmpStabilityDays = _stmt.getDouble(_columnIndexOfStabilityDays).toFloat()
          val _tmpDifficulty: Float
          _tmpDifficulty = _stmt.getDouble(_columnIndexOfDifficulty).toFloat()
          val _tmpRepetitions: Int
          _tmpRepetitions = _stmt.getLong(_columnIndexOfRepetitions).toInt()
          val _tmpLapses: Int
          _tmpLapses = _stmt.getLong(_columnIndexOfLapses).toInt()
          val _tmpNextReviewAt: Long
          _tmpNextReviewAt = _stmt.getLong(_columnIndexOfNextReviewAt)
          val _tmpLastQuality: Int
          _tmpLastQuality = _stmt.getLong(_columnIndexOfLastQuality).toInt()
          val _tmpLastReviewedAt: Long
          _tmpLastReviewedAt = _stmt.getLong(_columnIndexOfLastReviewedAt)
          _item =
              SrsCardStateEntity(_tmpCardId,_tmpStabilityDays,_tmpDifficulty,_tmpRepetitions,_tmpLapses,_tmpNextReviewAt,_tmpLastQuality,_tmpLastReviewedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllSrsStatesOnce(): List<SrsCardStateEntity> {
    val _sql: String = "SELECT * FROM srs_card_state"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfCardId: Int = getColumnIndexOrThrow(_stmt, "cardId")
        val _columnIndexOfStabilityDays: Int = getColumnIndexOrThrow(_stmt, "stabilityDays")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfRepetitions: Int = getColumnIndexOrThrow(_stmt, "repetitions")
        val _columnIndexOfLapses: Int = getColumnIndexOrThrow(_stmt, "lapses")
        val _columnIndexOfNextReviewAt: Int = getColumnIndexOrThrow(_stmt, "nextReviewAt")
        val _columnIndexOfLastQuality: Int = getColumnIndexOrThrow(_stmt, "lastQuality")
        val _columnIndexOfLastReviewedAt: Int = getColumnIndexOrThrow(_stmt, "lastReviewedAt")
        val _result: MutableList<SrsCardStateEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SrsCardStateEntity
          val _tmpCardId: String
          _tmpCardId = _stmt.getText(_columnIndexOfCardId)
          val _tmpStabilityDays: Float
          _tmpStabilityDays = _stmt.getDouble(_columnIndexOfStabilityDays).toFloat()
          val _tmpDifficulty: Float
          _tmpDifficulty = _stmt.getDouble(_columnIndexOfDifficulty).toFloat()
          val _tmpRepetitions: Int
          _tmpRepetitions = _stmt.getLong(_columnIndexOfRepetitions).toInt()
          val _tmpLapses: Int
          _tmpLapses = _stmt.getLong(_columnIndexOfLapses).toInt()
          val _tmpNextReviewAt: Long
          _tmpNextReviewAt = _stmt.getLong(_columnIndexOfNextReviewAt)
          val _tmpLastQuality: Int
          _tmpLastQuality = _stmt.getLong(_columnIndexOfLastQuality).toInt()
          val _tmpLastReviewedAt: Long
          _tmpLastReviewedAt = _stmt.getLong(_columnIndexOfLastReviewedAt)
          _item =
              SrsCardStateEntity(_tmpCardId,_tmpStabilityDays,_tmpDifficulty,_tmpRepetitions,_tmpLapses,_tmpNextReviewAt,_tmpLastQuality,_tmpLastReviewedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSrsState(cardId: String): SrsCardStateEntity? {
    val _sql: String = "SELECT * FROM srs_card_state WHERE cardId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, cardId)
        val _columnIndexOfCardId: Int = getColumnIndexOrThrow(_stmt, "cardId")
        val _columnIndexOfStabilityDays: Int = getColumnIndexOrThrow(_stmt, "stabilityDays")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfRepetitions: Int = getColumnIndexOrThrow(_stmt, "repetitions")
        val _columnIndexOfLapses: Int = getColumnIndexOrThrow(_stmt, "lapses")
        val _columnIndexOfNextReviewAt: Int = getColumnIndexOrThrow(_stmt, "nextReviewAt")
        val _columnIndexOfLastQuality: Int = getColumnIndexOrThrow(_stmt, "lastQuality")
        val _columnIndexOfLastReviewedAt: Int = getColumnIndexOrThrow(_stmt, "lastReviewedAt")
        val _result: SrsCardStateEntity?
        if (_stmt.step()) {
          val _tmpCardId: String
          _tmpCardId = _stmt.getText(_columnIndexOfCardId)
          val _tmpStabilityDays: Float
          _tmpStabilityDays = _stmt.getDouble(_columnIndexOfStabilityDays).toFloat()
          val _tmpDifficulty: Float
          _tmpDifficulty = _stmt.getDouble(_columnIndexOfDifficulty).toFloat()
          val _tmpRepetitions: Int
          _tmpRepetitions = _stmt.getLong(_columnIndexOfRepetitions).toInt()
          val _tmpLapses: Int
          _tmpLapses = _stmt.getLong(_columnIndexOfLapses).toInt()
          val _tmpNextReviewAt: Long
          _tmpNextReviewAt = _stmt.getLong(_columnIndexOfNextReviewAt)
          val _tmpLastQuality: Int
          _tmpLastQuality = _stmt.getLong(_columnIndexOfLastQuality).toInt()
          val _tmpLastReviewedAt: Long
          _tmpLastReviewedAt = _stmt.getLong(_columnIndexOfLastReviewedAt)
          _result =
              SrsCardStateEntity(_tmpCardId,_tmpStabilityDays,_tmpDifficulty,_tmpRepetitions,_tmpLapses,_tmpNextReviewAt,_tmpLastQuality,_tmpLastReviewedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getDueSrsCount(now: Long): Int {
    val _sql: String = "SELECT COUNT(*) FROM srs_card_state WHERE nextReviewAt <= ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, now)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDueSrsCount(now: Long): Flow<Int> {
    val _sql: String = "SELECT COUNT(*) FROM srs_card_state WHERE nextReviewAt <= ?"
    return createFlow(__db, false, arrayOf("srs_card_state")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, now)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeRecentLogs(): Flow<List<DiagnosticSessionLogEntity>> {
    val _sql: String = "SELECT * FROM diagnostic_session_logs ORDER BY timestamp DESC LIMIT 60"
    return createFlow(__db, false, arrayOf("diagnostic_session_logs")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTimestamp: Int = getColumnIndexOrThrow(_stmt, "timestamp")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfIsCorrect: Int = getColumnIndexOrThrow(_stmt, "isCorrect")
        val _columnIndexOfResponseTimeMs: Int = getColumnIndexOrThrow(_stmt, "responseTimeMs")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _result: MutableList<DiagnosticSessionLogEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DiagnosticSessionLogEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTimestamp: Long
          _tmpTimestamp = _stmt.getLong(_columnIndexOfTimestamp)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpDifficulty: Int
          _tmpDifficulty = _stmt.getLong(_columnIndexOfDifficulty).toInt()
          val _tmpIsCorrect: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCorrect).toInt()
          _tmpIsCorrect = _tmp != 0
          val _tmpResponseTimeMs: Long
          _tmpResponseTimeMs = _stmt.getLong(_columnIndexOfResponseTimeMs)
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          _item =
              DiagnosticSessionLogEntity(_tmpId,_tmpTimestamp,_tmpPillarId,_tmpDifficulty,_tmpIsCorrect,_tmpResponseTimeMs,_tmpArchetypeId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRecentLogsOnce(): List<DiagnosticSessionLogEntity> {
    val _sql: String = "SELECT * FROM diagnostic_session_logs ORDER BY timestamp DESC LIMIT 60"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTimestamp: Int = getColumnIndexOrThrow(_stmt, "timestamp")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfIsCorrect: Int = getColumnIndexOrThrow(_stmt, "isCorrect")
        val _columnIndexOfResponseTimeMs: Int = getColumnIndexOrThrow(_stmt, "responseTimeMs")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _result: MutableList<DiagnosticSessionLogEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DiagnosticSessionLogEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTimestamp: Long
          _tmpTimestamp = _stmt.getLong(_columnIndexOfTimestamp)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpDifficulty: Int
          _tmpDifficulty = _stmt.getLong(_columnIndexOfDifficulty).toInt()
          val _tmpIsCorrect: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCorrect).toInt()
          _tmpIsCorrect = _tmp != 0
          val _tmpResponseTimeMs: Long
          _tmpResponseTimeMs = _stmt.getLong(_columnIndexOfResponseTimeMs)
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          _item =
              DiagnosticSessionLogEntity(_tmpId,_tmpTimestamp,_tmpPillarId,_tmpDifficulty,_tmpIsCorrect,_tmpResponseTimeMs,_tmpArchetypeId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getSessionLogsSince(startedAt: Long):
      List<DiagnosticSessionLogEntity> {
    val _sql: String =
        "SELECT * FROM diagnostic_session_logs WHERE timestamp >= ? ORDER BY timestamp"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, startedAt)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTimestamp: Int = getColumnIndexOrThrow(_stmt, "timestamp")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfIsCorrect: Int = getColumnIndexOrThrow(_stmt, "isCorrect")
        val _columnIndexOfResponseTimeMs: Int = getColumnIndexOrThrow(_stmt, "responseTimeMs")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _result: MutableList<DiagnosticSessionLogEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DiagnosticSessionLogEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTimestamp: Long
          _tmpTimestamp = _stmt.getLong(_columnIndexOfTimestamp)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpDifficulty: Int
          _tmpDifficulty = _stmt.getLong(_columnIndexOfDifficulty).toInt()
          val _tmpIsCorrect: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCorrect).toInt()
          _tmpIsCorrect = _tmp != 0
          val _tmpResponseTimeMs: Long
          _tmpResponseTimeMs = _stmt.getLong(_columnIndexOfResponseTimeMs)
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          _item =
              DiagnosticSessionLogEntity(_tmpId,_tmpTimestamp,_tmpPillarId,_tmpDifficulty,_tmpIsCorrect,_tmpResponseTimeMs,_tmpArchetypeId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeControllerConfig(): Flow<ControllerConfigEntity?> {
    val _sql: String = "SELECT * FROM controller_config WHERE id = 1"
    return createFlow(__db, false, arrayOf("controller_config")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfStrategyModeId: Int = getColumnIndexOrThrow(_stmt, "strategyModeId")
        val _columnIndexOfDailyGoalMinutes: Int = getColumnIndexOrThrow(_stmt, "dailyGoalMinutes")
        val _columnIndexOfMinutesToday: Int = getColumnIndexOrThrow(_stmt, "minutesToday")
        val _columnIndexOfStreakDays: Int = getColumnIndexOrThrow(_stmt, "streakDays")
        val _columnIndexOfTotalXp: Int = getColumnIndexOrThrow(_stmt, "totalXp")
        val _columnIndexOfLastActiveEpochDay: Int = getColumnIndexOrThrow(_stmt,
            "lastActiveEpochDay")
        val _columnIndexOfDiagnosticCalibrated: Int = getColumnIndexOrThrow(_stmt,
            "diagnosticCalibrated")
        val _columnIndexOfSelectedContextTrackId: Int = getColumnIndexOrThrow(_stmt,
            "selectedContextTrackId")
        val _columnIndexOfRepairRequestSessions: Int = getColumnIndexOrThrow(_stmt,
            "repairRequestSessions")
        val _columnIndexOfRecoverySessions: Int = getColumnIndexOrThrow(_stmt, "recoverySessions")
        val _columnIndexOfRepairStuckSessions: Int = getColumnIndexOrThrow(_stmt,
            "repairStuckSessions")
        val _result: ControllerConfigEntity?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpStrategyModeId: String
          _tmpStrategyModeId = _stmt.getText(_columnIndexOfStrategyModeId)
          val _tmpDailyGoalMinutes: Int
          _tmpDailyGoalMinutes = _stmt.getLong(_columnIndexOfDailyGoalMinutes).toInt()
          val _tmpMinutesToday: Int
          _tmpMinutesToday = _stmt.getLong(_columnIndexOfMinutesToday).toInt()
          val _tmpStreakDays: Int
          _tmpStreakDays = _stmt.getLong(_columnIndexOfStreakDays).toInt()
          val _tmpTotalXp: Int
          _tmpTotalXp = _stmt.getLong(_columnIndexOfTotalXp).toInt()
          val _tmpLastActiveEpochDay: Long
          _tmpLastActiveEpochDay = _stmt.getLong(_columnIndexOfLastActiveEpochDay)
          val _tmpDiagnosticCalibrated: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfDiagnosticCalibrated).toInt()
          _tmpDiagnosticCalibrated = _tmp != 0
          val _tmpSelectedContextTrackId: String
          _tmpSelectedContextTrackId = _stmt.getText(_columnIndexOfSelectedContextTrackId)
          val _tmpRepairRequestSessions: Int
          _tmpRepairRequestSessions = _stmt.getLong(_columnIndexOfRepairRequestSessions).toInt()
          val _tmpRecoverySessions: Int
          _tmpRecoverySessions = _stmt.getLong(_columnIndexOfRecoverySessions).toInt()
          val _tmpRepairStuckSessions: Int
          _tmpRepairStuckSessions = _stmt.getLong(_columnIndexOfRepairStuckSessions).toInt()
          _result =
              ControllerConfigEntity(_tmpId,_tmpStrategyModeId,_tmpDailyGoalMinutes,_tmpMinutesToday,_tmpStreakDays,_tmpTotalXp,_tmpLastActiveEpochDay,_tmpDiagnosticCalibrated,_tmpSelectedContextTrackId,_tmpRepairRequestSessions,_tmpRecoverySessions,_tmpRepairStuckSessions)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getControllerConfigOnce(): ControllerConfigEntity? {
    val _sql: String = "SELECT * FROM controller_config WHERE id = 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfStrategyModeId: Int = getColumnIndexOrThrow(_stmt, "strategyModeId")
        val _columnIndexOfDailyGoalMinutes: Int = getColumnIndexOrThrow(_stmt, "dailyGoalMinutes")
        val _columnIndexOfMinutesToday: Int = getColumnIndexOrThrow(_stmt, "minutesToday")
        val _columnIndexOfStreakDays: Int = getColumnIndexOrThrow(_stmt, "streakDays")
        val _columnIndexOfTotalXp: Int = getColumnIndexOrThrow(_stmt, "totalXp")
        val _columnIndexOfLastActiveEpochDay: Int = getColumnIndexOrThrow(_stmt,
            "lastActiveEpochDay")
        val _columnIndexOfDiagnosticCalibrated: Int = getColumnIndexOrThrow(_stmt,
            "diagnosticCalibrated")
        val _columnIndexOfSelectedContextTrackId: Int = getColumnIndexOrThrow(_stmt,
            "selectedContextTrackId")
        val _columnIndexOfRepairRequestSessions: Int = getColumnIndexOrThrow(_stmt,
            "repairRequestSessions")
        val _columnIndexOfRecoverySessions: Int = getColumnIndexOrThrow(_stmt, "recoverySessions")
        val _columnIndexOfRepairStuckSessions: Int = getColumnIndexOrThrow(_stmt,
            "repairStuckSessions")
        val _result: ControllerConfigEntity?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpStrategyModeId: String
          _tmpStrategyModeId = _stmt.getText(_columnIndexOfStrategyModeId)
          val _tmpDailyGoalMinutes: Int
          _tmpDailyGoalMinutes = _stmt.getLong(_columnIndexOfDailyGoalMinutes).toInt()
          val _tmpMinutesToday: Int
          _tmpMinutesToday = _stmt.getLong(_columnIndexOfMinutesToday).toInt()
          val _tmpStreakDays: Int
          _tmpStreakDays = _stmt.getLong(_columnIndexOfStreakDays).toInt()
          val _tmpTotalXp: Int
          _tmpTotalXp = _stmt.getLong(_columnIndexOfTotalXp).toInt()
          val _tmpLastActiveEpochDay: Long
          _tmpLastActiveEpochDay = _stmt.getLong(_columnIndexOfLastActiveEpochDay)
          val _tmpDiagnosticCalibrated: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfDiagnosticCalibrated).toInt()
          _tmpDiagnosticCalibrated = _tmp != 0
          val _tmpSelectedContextTrackId: String
          _tmpSelectedContextTrackId = _stmt.getText(_columnIndexOfSelectedContextTrackId)
          val _tmpRepairRequestSessions: Int
          _tmpRepairRequestSessions = _stmt.getLong(_columnIndexOfRepairRequestSessions).toInt()
          val _tmpRecoverySessions: Int
          _tmpRecoverySessions = _stmt.getLong(_columnIndexOfRecoverySessions).toInt()
          val _tmpRepairStuckSessions: Int
          _tmpRepairStuckSessions = _stmt.getLong(_columnIndexOfRepairStuckSessions).toInt()
          _result =
              ControllerConfigEntity(_tmpId,_tmpStrategyModeId,_tmpDailyGoalMinutes,_tmpMinutesToday,_tmpStreakDays,_tmpTotalXp,_tmpLastActiveEpochDay,_tmpDiagnosticCalibrated,_tmpSelectedContextTrackId,_tmpRepairRequestSessions,_tmpRecoverySessions,_tmpRepairStuckSessions)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeMistakeLedger(): Flow<List<MistakeLedgerEntity>> {
    val _sql: String =
        "SELECT * FROM mistake_ledger ORDER BY isResolved ASC, occurrences DESC, lastSeenAt DESC"
    return createFlow(__db, false, arrayOf("mistake_ledger")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfMistakeKey: Int = getColumnIndexOrThrow(_stmt, "mistakeKey")
        val _columnIndexOfSourceItemId: Int = getColumnIndexOrThrow(_stmt, "sourceItemId")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfContextSnippet: Int = getColumnIndexOrThrow(_stmt, "contextSnippet")
        val _columnIndexOfWrongChoice: Int = getColumnIndexOrThrow(_stmt, "wrongChoice")
        val _columnIndexOfCorrectForm: Int = getColumnIndexOrThrow(_stmt, "correctForm")
        val _columnIndexOfExplanationDe: Int = getColumnIndexOrThrow(_stmt, "explanationDe")
        val _columnIndexOfOccurrences: Int = getColumnIndexOrThrow(_stmt, "occurrences")
        val _columnIndexOfRemediationPasses: Int = getColumnIndexOrThrow(_stmt, "remediationPasses")
        val _columnIndexOfIsResolved: Int = getColumnIndexOrThrow(_stmt, "isResolved")
        val _columnIndexOfLastSeenAt: Int = getColumnIndexOrThrow(_stmt, "lastSeenAt")
        val _result: MutableList<MistakeLedgerEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: MistakeLedgerEntity
          val _tmpMistakeKey: String
          _tmpMistakeKey = _stmt.getText(_columnIndexOfMistakeKey)
          val _tmpSourceItemId: String
          _tmpSourceItemId = _stmt.getText(_columnIndexOfSourceItemId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpContextSnippet: String
          _tmpContextSnippet = _stmt.getText(_columnIndexOfContextSnippet)
          val _tmpWrongChoice: String
          _tmpWrongChoice = _stmt.getText(_columnIndexOfWrongChoice)
          val _tmpCorrectForm: String
          _tmpCorrectForm = _stmt.getText(_columnIndexOfCorrectForm)
          val _tmpExplanationDe: String
          _tmpExplanationDe = _stmt.getText(_columnIndexOfExplanationDe)
          val _tmpOccurrences: Int
          _tmpOccurrences = _stmt.getLong(_columnIndexOfOccurrences).toInt()
          val _tmpRemediationPasses: Int
          _tmpRemediationPasses = _stmt.getLong(_columnIndexOfRemediationPasses).toInt()
          val _tmpIsResolved: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsResolved).toInt()
          _tmpIsResolved = _tmp != 0
          val _tmpLastSeenAt: Long
          _tmpLastSeenAt = _stmt.getLong(_columnIndexOfLastSeenAt)
          _item =
              MistakeLedgerEntity(_tmpMistakeKey,_tmpSourceItemId,_tmpPillarId,_tmpArchetypeId,_tmpContextSnippet,_tmpWrongChoice,_tmpCorrectForm,_tmpExplanationDe,_tmpOccurrences,_tmpRemediationPasses,_tmpIsResolved,_tmpLastSeenAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getMistakeLedgerOnce(): List<MistakeLedgerEntity> {
    val _sql: String = "SELECT * FROM mistake_ledger"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfMistakeKey: Int = getColumnIndexOrThrow(_stmt, "mistakeKey")
        val _columnIndexOfSourceItemId: Int = getColumnIndexOrThrow(_stmt, "sourceItemId")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfContextSnippet: Int = getColumnIndexOrThrow(_stmt, "contextSnippet")
        val _columnIndexOfWrongChoice: Int = getColumnIndexOrThrow(_stmt, "wrongChoice")
        val _columnIndexOfCorrectForm: Int = getColumnIndexOrThrow(_stmt, "correctForm")
        val _columnIndexOfExplanationDe: Int = getColumnIndexOrThrow(_stmt, "explanationDe")
        val _columnIndexOfOccurrences: Int = getColumnIndexOrThrow(_stmt, "occurrences")
        val _columnIndexOfRemediationPasses: Int = getColumnIndexOrThrow(_stmt, "remediationPasses")
        val _columnIndexOfIsResolved: Int = getColumnIndexOrThrow(_stmt, "isResolved")
        val _columnIndexOfLastSeenAt: Int = getColumnIndexOrThrow(_stmt, "lastSeenAt")
        val _result: MutableList<MistakeLedgerEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: MistakeLedgerEntity
          val _tmpMistakeKey: String
          _tmpMistakeKey = _stmt.getText(_columnIndexOfMistakeKey)
          val _tmpSourceItemId: String
          _tmpSourceItemId = _stmt.getText(_columnIndexOfSourceItemId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpContextSnippet: String
          _tmpContextSnippet = _stmt.getText(_columnIndexOfContextSnippet)
          val _tmpWrongChoice: String
          _tmpWrongChoice = _stmt.getText(_columnIndexOfWrongChoice)
          val _tmpCorrectForm: String
          _tmpCorrectForm = _stmt.getText(_columnIndexOfCorrectForm)
          val _tmpExplanationDe: String
          _tmpExplanationDe = _stmt.getText(_columnIndexOfExplanationDe)
          val _tmpOccurrences: Int
          _tmpOccurrences = _stmt.getLong(_columnIndexOfOccurrences).toInt()
          val _tmpRemediationPasses: Int
          _tmpRemediationPasses = _stmt.getLong(_columnIndexOfRemediationPasses).toInt()
          val _tmpIsResolved: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsResolved).toInt()
          _tmpIsResolved = _tmp != 0
          val _tmpLastSeenAt: Long
          _tmpLastSeenAt = _stmt.getLong(_columnIndexOfLastSeenAt)
          _item =
              MistakeLedgerEntity(_tmpMistakeKey,_tmpSourceItemId,_tmpPillarId,_tmpArchetypeId,_tmpContextSnippet,_tmpWrongChoice,_tmpCorrectForm,_tmpExplanationDe,_tmpOccurrences,_tmpRemediationPasses,_tmpIsResolved,_tmpLastSeenAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getMistakeByKey(key: String): MistakeLedgerEntity? {
    val _sql: String = "SELECT * FROM mistake_ledger WHERE mistakeKey = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, key)
        val _columnIndexOfMistakeKey: Int = getColumnIndexOrThrow(_stmt, "mistakeKey")
        val _columnIndexOfSourceItemId: Int = getColumnIndexOrThrow(_stmt, "sourceItemId")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfContextSnippet: Int = getColumnIndexOrThrow(_stmt, "contextSnippet")
        val _columnIndexOfWrongChoice: Int = getColumnIndexOrThrow(_stmt, "wrongChoice")
        val _columnIndexOfCorrectForm: Int = getColumnIndexOrThrow(_stmt, "correctForm")
        val _columnIndexOfExplanationDe: Int = getColumnIndexOrThrow(_stmt, "explanationDe")
        val _columnIndexOfOccurrences: Int = getColumnIndexOrThrow(_stmt, "occurrences")
        val _columnIndexOfRemediationPasses: Int = getColumnIndexOrThrow(_stmt, "remediationPasses")
        val _columnIndexOfIsResolved: Int = getColumnIndexOrThrow(_stmt, "isResolved")
        val _columnIndexOfLastSeenAt: Int = getColumnIndexOrThrow(_stmt, "lastSeenAt")
        val _result: MistakeLedgerEntity?
        if (_stmt.step()) {
          val _tmpMistakeKey: String
          _tmpMistakeKey = _stmt.getText(_columnIndexOfMistakeKey)
          val _tmpSourceItemId: String
          _tmpSourceItemId = _stmt.getText(_columnIndexOfSourceItemId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpContextSnippet: String
          _tmpContextSnippet = _stmt.getText(_columnIndexOfContextSnippet)
          val _tmpWrongChoice: String
          _tmpWrongChoice = _stmt.getText(_columnIndexOfWrongChoice)
          val _tmpCorrectForm: String
          _tmpCorrectForm = _stmt.getText(_columnIndexOfCorrectForm)
          val _tmpExplanationDe: String
          _tmpExplanationDe = _stmt.getText(_columnIndexOfExplanationDe)
          val _tmpOccurrences: Int
          _tmpOccurrences = _stmt.getLong(_columnIndexOfOccurrences).toInt()
          val _tmpRemediationPasses: Int
          _tmpRemediationPasses = _stmt.getLong(_columnIndexOfRemediationPasses).toInt()
          val _tmpIsResolved: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsResolved).toInt()
          _tmpIsResolved = _tmp != 0
          val _tmpLastSeenAt: Long
          _tmpLastSeenAt = _stmt.getLong(_columnIndexOfLastSeenAt)
          _result =
              MistakeLedgerEntity(_tmpMistakeKey,_tmpSourceItemId,_tmpPillarId,_tmpArchetypeId,_tmpContextSnippet,_tmpWrongChoice,_tmpCorrectForm,_tmpExplanationDe,_tmpOccurrences,_tmpRemediationPasses,_tmpIsResolved,_tmpLastSeenAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observePrunedContent(): Flow<List<PrunedContentEntity>> {
    val _sql: String = "SELECT * FROM pruned_content ORDER BY prunedAt DESC"
    return createFlow(__db, false, arrayOf("pruned_content")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfContentId: Int = getColumnIndexOrThrow(_stmt, "contentId")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfTitleLabel: Int = getColumnIndexOrThrow(_stmt, "titleLabel")
        val _columnIndexOfReason: Int = getColumnIndexOrThrow(_stmt, "reason")
        val _columnIndexOfMinutesSaved: Int = getColumnIndexOrThrow(_stmt, "minutesSaved")
        val _columnIndexOfPrunedAt: Int = getColumnIndexOrThrow(_stmt, "prunedAt")
        val _result: MutableList<PrunedContentEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PrunedContentEntity
          val _tmpContentId: String
          _tmpContentId = _stmt.getText(_columnIndexOfContentId)
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpTitleLabel: String
          _tmpTitleLabel = _stmt.getText(_columnIndexOfTitleLabel)
          val _tmpReason: String
          _tmpReason = _stmt.getText(_columnIndexOfReason)
          val _tmpMinutesSaved: Int
          _tmpMinutesSaved = _stmt.getLong(_columnIndexOfMinutesSaved).toInt()
          val _tmpPrunedAt: Long
          _tmpPrunedAt = _stmt.getLong(_columnIndexOfPrunedAt)
          _item =
              PrunedContentEntity(_tmpContentId,_tmpContentType,_tmpPillarId,_tmpTitleLabel,_tmpReason,_tmpMinutesSaved,_tmpPrunedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getPrunedContentOnce(): List<PrunedContentEntity> {
    val _sql: String = "SELECT * FROM pruned_content"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfContentId: Int = getColumnIndexOrThrow(_stmt, "contentId")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfTitleLabel: Int = getColumnIndexOrThrow(_stmt, "titleLabel")
        val _columnIndexOfReason: Int = getColumnIndexOrThrow(_stmt, "reason")
        val _columnIndexOfMinutesSaved: Int = getColumnIndexOrThrow(_stmt, "minutesSaved")
        val _columnIndexOfPrunedAt: Int = getColumnIndexOrThrow(_stmt, "prunedAt")
        val _result: MutableList<PrunedContentEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: PrunedContentEntity
          val _tmpContentId: String
          _tmpContentId = _stmt.getText(_columnIndexOfContentId)
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpTitleLabel: String
          _tmpTitleLabel = _stmt.getText(_columnIndexOfTitleLabel)
          val _tmpReason: String
          _tmpReason = _stmt.getText(_columnIndexOfReason)
          val _tmpMinutesSaved: Int
          _tmpMinutesSaved = _stmt.getLong(_columnIndexOfMinutesSaved).toInt()
          val _tmpPrunedAt: Long
          _tmpPrunedAt = _stmt.getLong(_columnIndexOfPrunedAt)
          _item =
              PrunedContentEntity(_tmpContentId,_tmpContentType,_tmpPillarId,_tmpTitleLabel,_tmpReason,_tmpMinutesSaved,_tmpPrunedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAiSlides(): Flow<List<AiGeneratedSlideEntity>> {
    val _sql: String = "SELECT * FROM ai_generated_slides ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("ai_generated_slides")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfHeadline: Int = getColumnIndexOrThrow(_stmt, "headline")
        val _columnIndexOfSubheadline: Int = getColumnIndexOrThrow(_stmt, "subheadline")
        val _columnIndexOfDiagramTypeName: Int = getColumnIndexOrThrow(_stmt, "diagramTypeName")
        val _columnIndexOfFormulaBefore: Int = getColumnIndexOrThrow(_stmt, "formulaBefore")
        val _columnIndexOfFormulaAfter: Int = getColumnIndexOrThrow(_stmt, "formulaAfter")
        val _columnIndexOfHighlightRule: Int = getColumnIndexOrThrow(_stmt, "highlightRule")
        val _columnIndexOfKeyInsight: Int = getColumnIndexOrThrow(_stmt, "keyInsight")
        val _columnIndexOfMicroExampleDe: Int = getColumnIndexOrThrow(_stmt, "microExampleDe")
        val _columnIndexOfMicroExampleGloss: Int = getColumnIndexOrThrow(_stmt, "microExampleGloss")
        val _columnIndexOfCommonTrap: Int = getColumnIndexOrThrow(_stmt, "commonTrap")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<AiGeneratedSlideEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AiGeneratedSlideEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpHeadline: String
          _tmpHeadline = _stmt.getText(_columnIndexOfHeadline)
          val _tmpSubheadline: String
          _tmpSubheadline = _stmt.getText(_columnIndexOfSubheadline)
          val _tmpDiagramTypeName: String
          _tmpDiagramTypeName = _stmt.getText(_columnIndexOfDiagramTypeName)
          val _tmpFormulaBefore: String
          _tmpFormulaBefore = _stmt.getText(_columnIndexOfFormulaBefore)
          val _tmpFormulaAfter: String
          _tmpFormulaAfter = _stmt.getText(_columnIndexOfFormulaAfter)
          val _tmpHighlightRule: String
          _tmpHighlightRule = _stmt.getText(_columnIndexOfHighlightRule)
          val _tmpKeyInsight: String
          _tmpKeyInsight = _stmt.getText(_columnIndexOfKeyInsight)
          val _tmpMicroExampleDe: String
          _tmpMicroExampleDe = _stmt.getText(_columnIndexOfMicroExampleDe)
          val _tmpMicroExampleGloss: String
          _tmpMicroExampleGloss = _stmt.getText(_columnIndexOfMicroExampleGloss)
          val _tmpCommonTrap: String
          _tmpCommonTrap = _stmt.getText(_columnIndexOfCommonTrap)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              AiGeneratedSlideEntity(_tmpId,_tmpPillarId,_tmpHeadline,_tmpSubheadline,_tmpDiagramTypeName,_tmpFormulaBefore,_tmpFormulaAfter,_tmpHighlightRule,_tmpKeyInsight,_tmpMicroExampleDe,_tmpMicroExampleGloss,_tmpCommonTrap,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAiSlidesOnce(): List<AiGeneratedSlideEntity> {
    val _sql: String = "SELECT * FROM ai_generated_slides"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfHeadline: Int = getColumnIndexOrThrow(_stmt, "headline")
        val _columnIndexOfSubheadline: Int = getColumnIndexOrThrow(_stmt, "subheadline")
        val _columnIndexOfDiagramTypeName: Int = getColumnIndexOrThrow(_stmt, "diagramTypeName")
        val _columnIndexOfFormulaBefore: Int = getColumnIndexOrThrow(_stmt, "formulaBefore")
        val _columnIndexOfFormulaAfter: Int = getColumnIndexOrThrow(_stmt, "formulaAfter")
        val _columnIndexOfHighlightRule: Int = getColumnIndexOrThrow(_stmt, "highlightRule")
        val _columnIndexOfKeyInsight: Int = getColumnIndexOrThrow(_stmt, "keyInsight")
        val _columnIndexOfMicroExampleDe: Int = getColumnIndexOrThrow(_stmt, "microExampleDe")
        val _columnIndexOfMicroExampleGloss: Int = getColumnIndexOrThrow(_stmt, "microExampleGloss")
        val _columnIndexOfCommonTrap: Int = getColumnIndexOrThrow(_stmt, "commonTrap")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<AiGeneratedSlideEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AiGeneratedSlideEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpHeadline: String
          _tmpHeadline = _stmt.getText(_columnIndexOfHeadline)
          val _tmpSubheadline: String
          _tmpSubheadline = _stmt.getText(_columnIndexOfSubheadline)
          val _tmpDiagramTypeName: String
          _tmpDiagramTypeName = _stmt.getText(_columnIndexOfDiagramTypeName)
          val _tmpFormulaBefore: String
          _tmpFormulaBefore = _stmt.getText(_columnIndexOfFormulaBefore)
          val _tmpFormulaAfter: String
          _tmpFormulaAfter = _stmt.getText(_columnIndexOfFormulaAfter)
          val _tmpHighlightRule: String
          _tmpHighlightRule = _stmt.getText(_columnIndexOfHighlightRule)
          val _tmpKeyInsight: String
          _tmpKeyInsight = _stmt.getText(_columnIndexOfKeyInsight)
          val _tmpMicroExampleDe: String
          _tmpMicroExampleDe = _stmt.getText(_columnIndexOfMicroExampleDe)
          val _tmpMicroExampleGloss: String
          _tmpMicroExampleGloss = _stmt.getText(_columnIndexOfMicroExampleGloss)
          val _tmpCommonTrap: String
          _tmpCommonTrap = _stmt.getText(_columnIndexOfCommonTrap)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              AiGeneratedSlideEntity(_tmpId,_tmpPillarId,_tmpHeadline,_tmpSubheadline,_tmpDiagramTypeName,_tmpFormulaBefore,_tmpFormulaAfter,_tmpHighlightRule,_tmpKeyInsight,_tmpMicroExampleDe,_tmpMicroExampleGloss,_tmpCommonTrap,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAiVocab(): Flow<List<AiGeneratedVocabEntity>> {
    val _sql: String = "SELECT * FROM ai_generated_vocab ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("ai_generated_vocab")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfExpression: Int = getColumnIndexOrThrow(_stmt, "expression")
        val _columnIndexOfGrammarTag: Int = getColumnIndexOrThrow(_stmt, "grammarTag")
        val _columnIndexOfRegister: Int = getColumnIndexOrThrow(_stmt, "register")
        val _columnIndexOfMeaningEn: Int = getColumnIndexOrThrow(_stmt, "meaningEn")
        val _columnIndexOfExampleDe: Int = getColumnIndexOrThrow(_stmt, "exampleDe")
        val _columnIndexOfTrapWarning: Int = getColumnIndexOrThrow(_stmt, "trapWarning")
        val _columnIndexOfVisualHint: Int = getColumnIndexOrThrow(_stmt, "visualHint")
        val _columnIndexOfDiagramTypeName: Int = getColumnIndexOrThrow(_stmt, "diagramTypeName")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<AiGeneratedVocabEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AiGeneratedVocabEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpExpression: String
          _tmpExpression = _stmt.getText(_columnIndexOfExpression)
          val _tmpGrammarTag: String
          _tmpGrammarTag = _stmt.getText(_columnIndexOfGrammarTag)
          val _tmpRegister: String
          _tmpRegister = _stmt.getText(_columnIndexOfRegister)
          val _tmpMeaningEn: String
          _tmpMeaningEn = _stmt.getText(_columnIndexOfMeaningEn)
          val _tmpExampleDe: String
          _tmpExampleDe = _stmt.getText(_columnIndexOfExampleDe)
          val _tmpTrapWarning: String
          _tmpTrapWarning = _stmt.getText(_columnIndexOfTrapWarning)
          val _tmpVisualHint: String
          _tmpVisualHint = _stmt.getText(_columnIndexOfVisualHint)
          val _tmpDiagramTypeName: String
          _tmpDiagramTypeName = _stmt.getText(_columnIndexOfDiagramTypeName)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              AiGeneratedVocabEntity(_tmpId,_tmpPillarId,_tmpExpression,_tmpGrammarTag,_tmpRegister,_tmpMeaningEn,_tmpExampleDe,_tmpTrapWarning,_tmpVisualHint,_tmpDiagramTypeName,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAiVocabOnce(): List<AiGeneratedVocabEntity> {
    val _sql: String = "SELECT * FROM ai_generated_vocab"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfExpression: Int = getColumnIndexOrThrow(_stmt, "expression")
        val _columnIndexOfGrammarTag: Int = getColumnIndexOrThrow(_stmt, "grammarTag")
        val _columnIndexOfRegister: Int = getColumnIndexOrThrow(_stmt, "register")
        val _columnIndexOfMeaningEn: Int = getColumnIndexOrThrow(_stmt, "meaningEn")
        val _columnIndexOfExampleDe: Int = getColumnIndexOrThrow(_stmt, "exampleDe")
        val _columnIndexOfTrapWarning: Int = getColumnIndexOrThrow(_stmt, "trapWarning")
        val _columnIndexOfVisualHint: Int = getColumnIndexOrThrow(_stmt, "visualHint")
        val _columnIndexOfDiagramTypeName: Int = getColumnIndexOrThrow(_stmt, "diagramTypeName")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<AiGeneratedVocabEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AiGeneratedVocabEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpExpression: String
          _tmpExpression = _stmt.getText(_columnIndexOfExpression)
          val _tmpGrammarTag: String
          _tmpGrammarTag = _stmt.getText(_columnIndexOfGrammarTag)
          val _tmpRegister: String
          _tmpRegister = _stmt.getText(_columnIndexOfRegister)
          val _tmpMeaningEn: String
          _tmpMeaningEn = _stmt.getText(_columnIndexOfMeaningEn)
          val _tmpExampleDe: String
          _tmpExampleDe = _stmt.getText(_columnIndexOfExampleDe)
          val _tmpTrapWarning: String
          _tmpTrapWarning = _stmt.getText(_columnIndexOfTrapWarning)
          val _tmpVisualHint: String
          _tmpVisualHint = _stmt.getText(_columnIndexOfVisualHint)
          val _tmpDiagramTypeName: String
          _tmpDiagramTypeName = _stmt.getText(_columnIndexOfDiagramTypeName)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              AiGeneratedVocabEntity(_tmpId,_tmpPillarId,_tmpExpression,_tmpGrammarTag,_tmpRegister,_tmpMeaningEn,_tmpExampleDe,_tmpTrapWarning,_tmpVisualHint,_tmpDiagramTypeName,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAiQuiz(): Flow<List<AiGeneratedQuizEntity>> {
    val _sql: String = "SELECT * FROM ai_generated_quiz ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("ai_generated_quiz")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfPromptDe: Int = getColumnIndexOrThrow(_stmt, "promptDe")
        val _columnIndexOfContextSnippet: Int = getColumnIndexOrThrow(_stmt, "contextSnippet")
        val _columnIndexOfOption0: Int = getColumnIndexOrThrow(_stmt, "option0")
        val _columnIndexOfOption1: Int = getColumnIndexOrThrow(_stmt, "option1")
        val _columnIndexOfOption2: Int = getColumnIndexOrThrow(_stmt, "option2")
        val _columnIndexOfOption3: Int = getColumnIndexOrThrow(_stmt, "option3")
        val _columnIndexOfCorrectIndex: Int = getColumnIndexOrThrow(_stmt, "correctIndex")
        val _columnIndexOfExplanationDe: Int = getColumnIndexOrThrow(_stmt, "explanationDe")
        val _columnIndexOfExplanationEn: Int = getColumnIndexOrThrow(_stmt, "explanationEn")
        val _columnIndexOfTrapNote: Int = getColumnIndexOrThrow(_stmt, "trapNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfRemediationTaskId: Int = getColumnIndexOrThrow(_stmt, "remediationTaskId")
        val _columnIndexOfRemediationStage: Int = getColumnIndexOrThrow(_stmt, "remediationStage")
        val _columnIndexOfRemediationCycle: Int = getColumnIndexOrThrow(_stmt, "remediationCycle")
        val _columnIndexOfAssessedSkillId: Int = getColumnIndexOrThrow(_stmt, "assessedSkillId")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfGeneratedContentKey: Int = getColumnIndexOrThrow(_stmt,
            "generatedContentKey")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _result: MutableList<AiGeneratedQuizEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AiGeneratedQuizEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpDifficulty: Int
          _tmpDifficulty = _stmt.getLong(_columnIndexOfDifficulty).toInt()
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpPromptDe: String
          _tmpPromptDe = _stmt.getText(_columnIndexOfPromptDe)
          val _tmpContextSnippet: String
          _tmpContextSnippet = _stmt.getText(_columnIndexOfContextSnippet)
          val _tmpOption0: String
          _tmpOption0 = _stmt.getText(_columnIndexOfOption0)
          val _tmpOption1: String
          _tmpOption1 = _stmt.getText(_columnIndexOfOption1)
          val _tmpOption2: String
          _tmpOption2 = _stmt.getText(_columnIndexOfOption2)
          val _tmpOption3: String
          _tmpOption3 = _stmt.getText(_columnIndexOfOption3)
          val _tmpCorrectIndex: Int
          _tmpCorrectIndex = _stmt.getLong(_columnIndexOfCorrectIndex).toInt()
          val _tmpExplanationDe: String
          _tmpExplanationDe = _stmt.getText(_columnIndexOfExplanationDe)
          val _tmpExplanationEn: String
          _tmpExplanationEn = _stmt.getText(_columnIndexOfExplanationEn)
          val _tmpTrapNote: String
          _tmpTrapNote = _stmt.getText(_columnIndexOfTrapNote)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpRemediationTaskId: String?
          if (_stmt.isNull(_columnIndexOfRemediationTaskId)) {
            _tmpRemediationTaskId = null
          } else {
            _tmpRemediationTaskId = _stmt.getText(_columnIndexOfRemediationTaskId)
          }
          val _tmpRemediationStage: String?
          if (_stmt.isNull(_columnIndexOfRemediationStage)) {
            _tmpRemediationStage = null
          } else {
            _tmpRemediationStage = _stmt.getText(_columnIndexOfRemediationStage)
          }
          val _tmpRemediationCycle: Int?
          if (_stmt.isNull(_columnIndexOfRemediationCycle)) {
            _tmpRemediationCycle = null
          } else {
            _tmpRemediationCycle = _stmt.getLong(_columnIndexOfRemediationCycle).toInt()
          }
          val _tmpAssessedSkillId: String?
          if (_stmt.isNull(_columnIndexOfAssessedSkillId)) {
            _tmpAssessedSkillId = null
          } else {
            _tmpAssessedSkillId = _stmt.getText(_columnIndexOfAssessedSkillId)
          }
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpGeneratedContentKey: String?
          if (_stmt.isNull(_columnIndexOfGeneratedContentKey)) {
            _tmpGeneratedContentKey = null
          } else {
            _tmpGeneratedContentKey = _stmt.getText(_columnIndexOfGeneratedContentKey)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          _item =
              AiGeneratedQuizEntity(_tmpId,_tmpPillarId,_tmpDifficulty,_tmpArchetypeId,_tmpPromptDe,_tmpContextSnippet,_tmpOption0,_tmpOption1,_tmpOption2,_tmpOption3,_tmpCorrectIndex,_tmpExplanationDe,_tmpExplanationEn,_tmpTrapNote,_tmpCreatedAt,_tmpRemediationTaskId,_tmpRemediationStage,_tmpRemediationCycle,_tmpAssessedSkillId,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpGeneratedContentKey,_tmpSourceResourceAccessNote)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAiQuizOnce(): List<AiGeneratedQuizEntity> {
    val _sql: String = "SELECT * FROM ai_generated_quiz"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfPromptDe: Int = getColumnIndexOrThrow(_stmt, "promptDe")
        val _columnIndexOfContextSnippet: Int = getColumnIndexOrThrow(_stmt, "contextSnippet")
        val _columnIndexOfOption0: Int = getColumnIndexOrThrow(_stmt, "option0")
        val _columnIndexOfOption1: Int = getColumnIndexOrThrow(_stmt, "option1")
        val _columnIndexOfOption2: Int = getColumnIndexOrThrow(_stmt, "option2")
        val _columnIndexOfOption3: Int = getColumnIndexOrThrow(_stmt, "option3")
        val _columnIndexOfCorrectIndex: Int = getColumnIndexOrThrow(_stmt, "correctIndex")
        val _columnIndexOfExplanationDe: Int = getColumnIndexOrThrow(_stmt, "explanationDe")
        val _columnIndexOfExplanationEn: Int = getColumnIndexOrThrow(_stmt, "explanationEn")
        val _columnIndexOfTrapNote: Int = getColumnIndexOrThrow(_stmt, "trapNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfRemediationTaskId: Int = getColumnIndexOrThrow(_stmt, "remediationTaskId")
        val _columnIndexOfRemediationStage: Int = getColumnIndexOrThrow(_stmt, "remediationStage")
        val _columnIndexOfRemediationCycle: Int = getColumnIndexOrThrow(_stmt, "remediationCycle")
        val _columnIndexOfAssessedSkillId: Int = getColumnIndexOrThrow(_stmt, "assessedSkillId")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfGeneratedContentKey: Int = getColumnIndexOrThrow(_stmt,
            "generatedContentKey")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _result: MutableList<AiGeneratedQuizEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AiGeneratedQuizEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpDifficulty: Int
          _tmpDifficulty = _stmt.getLong(_columnIndexOfDifficulty).toInt()
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpPromptDe: String
          _tmpPromptDe = _stmt.getText(_columnIndexOfPromptDe)
          val _tmpContextSnippet: String
          _tmpContextSnippet = _stmt.getText(_columnIndexOfContextSnippet)
          val _tmpOption0: String
          _tmpOption0 = _stmt.getText(_columnIndexOfOption0)
          val _tmpOption1: String
          _tmpOption1 = _stmt.getText(_columnIndexOfOption1)
          val _tmpOption2: String
          _tmpOption2 = _stmt.getText(_columnIndexOfOption2)
          val _tmpOption3: String
          _tmpOption3 = _stmt.getText(_columnIndexOfOption3)
          val _tmpCorrectIndex: Int
          _tmpCorrectIndex = _stmt.getLong(_columnIndexOfCorrectIndex).toInt()
          val _tmpExplanationDe: String
          _tmpExplanationDe = _stmt.getText(_columnIndexOfExplanationDe)
          val _tmpExplanationEn: String
          _tmpExplanationEn = _stmt.getText(_columnIndexOfExplanationEn)
          val _tmpTrapNote: String
          _tmpTrapNote = _stmt.getText(_columnIndexOfTrapNote)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpRemediationTaskId: String?
          if (_stmt.isNull(_columnIndexOfRemediationTaskId)) {
            _tmpRemediationTaskId = null
          } else {
            _tmpRemediationTaskId = _stmt.getText(_columnIndexOfRemediationTaskId)
          }
          val _tmpRemediationStage: String?
          if (_stmt.isNull(_columnIndexOfRemediationStage)) {
            _tmpRemediationStage = null
          } else {
            _tmpRemediationStage = _stmt.getText(_columnIndexOfRemediationStage)
          }
          val _tmpRemediationCycle: Int?
          if (_stmt.isNull(_columnIndexOfRemediationCycle)) {
            _tmpRemediationCycle = null
          } else {
            _tmpRemediationCycle = _stmt.getLong(_columnIndexOfRemediationCycle).toInt()
          }
          val _tmpAssessedSkillId: String?
          if (_stmt.isNull(_columnIndexOfAssessedSkillId)) {
            _tmpAssessedSkillId = null
          } else {
            _tmpAssessedSkillId = _stmt.getText(_columnIndexOfAssessedSkillId)
          }
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpGeneratedContentKey: String?
          if (_stmt.isNull(_columnIndexOfGeneratedContentKey)) {
            _tmpGeneratedContentKey = null
          } else {
            _tmpGeneratedContentKey = _stmt.getText(_columnIndexOfGeneratedContentKey)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          _item =
              AiGeneratedQuizEntity(_tmpId,_tmpPillarId,_tmpDifficulty,_tmpArchetypeId,_tmpPromptDe,_tmpContextSnippet,_tmpOption0,_tmpOption1,_tmpOption2,_tmpOption3,_tmpCorrectIndex,_tmpExplanationDe,_tmpExplanationEn,_tmpTrapNote,_tmpCreatedAt,_tmpRemediationTaskId,_tmpRemediationStage,_tmpRemediationCycle,_tmpAssessedSkillId,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpGeneratedContentKey,_tmpSourceResourceAccessNote)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAiQuizForAdaptiveTaskCycle(
    taskId: String,
    stage: String,
    cycle: Int,
  ): List<AiGeneratedQuizEntity> {
    val _sql: String =
        "SELECT * FROM ai_generated_quiz WHERE remediationTaskId = ? AND remediationStage = ? AND remediationCycle = ? ORDER BY createdAt DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        _argIndex = 2
        _stmt.bindText(_argIndex, stage)
        _argIndex = 3
        _stmt.bindLong(_argIndex, cycle.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfPillarId: Int = getColumnIndexOrThrow(_stmt, "pillarId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfArchetypeId: Int = getColumnIndexOrThrow(_stmt, "archetypeId")
        val _columnIndexOfPromptDe: Int = getColumnIndexOrThrow(_stmt, "promptDe")
        val _columnIndexOfContextSnippet: Int = getColumnIndexOrThrow(_stmt, "contextSnippet")
        val _columnIndexOfOption0: Int = getColumnIndexOrThrow(_stmt, "option0")
        val _columnIndexOfOption1: Int = getColumnIndexOrThrow(_stmt, "option1")
        val _columnIndexOfOption2: Int = getColumnIndexOrThrow(_stmt, "option2")
        val _columnIndexOfOption3: Int = getColumnIndexOrThrow(_stmt, "option3")
        val _columnIndexOfCorrectIndex: Int = getColumnIndexOrThrow(_stmt, "correctIndex")
        val _columnIndexOfExplanationDe: Int = getColumnIndexOrThrow(_stmt, "explanationDe")
        val _columnIndexOfExplanationEn: Int = getColumnIndexOrThrow(_stmt, "explanationEn")
        val _columnIndexOfTrapNote: Int = getColumnIndexOrThrow(_stmt, "trapNote")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfRemediationTaskId: Int = getColumnIndexOrThrow(_stmt, "remediationTaskId")
        val _columnIndexOfRemediationStage: Int = getColumnIndexOrThrow(_stmt, "remediationStage")
        val _columnIndexOfRemediationCycle: Int = getColumnIndexOrThrow(_stmt, "remediationCycle")
        val _columnIndexOfAssessedSkillId: Int = getColumnIndexOrThrow(_stmt, "assessedSkillId")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfGeneratedContentKey: Int = getColumnIndexOrThrow(_stmt,
            "generatedContentKey")
        val _columnIndexOfSourceResourceAccessNote: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceAccessNote")
        val _result: MutableList<AiGeneratedQuizEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AiGeneratedQuizEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpPillarId: String
          _tmpPillarId = _stmt.getText(_columnIndexOfPillarId)
          val _tmpDifficulty: Int
          _tmpDifficulty = _stmt.getLong(_columnIndexOfDifficulty).toInt()
          val _tmpArchetypeId: String
          _tmpArchetypeId = _stmt.getText(_columnIndexOfArchetypeId)
          val _tmpPromptDe: String
          _tmpPromptDe = _stmt.getText(_columnIndexOfPromptDe)
          val _tmpContextSnippet: String
          _tmpContextSnippet = _stmt.getText(_columnIndexOfContextSnippet)
          val _tmpOption0: String
          _tmpOption0 = _stmt.getText(_columnIndexOfOption0)
          val _tmpOption1: String
          _tmpOption1 = _stmt.getText(_columnIndexOfOption1)
          val _tmpOption2: String
          _tmpOption2 = _stmt.getText(_columnIndexOfOption2)
          val _tmpOption3: String
          _tmpOption3 = _stmt.getText(_columnIndexOfOption3)
          val _tmpCorrectIndex: Int
          _tmpCorrectIndex = _stmt.getLong(_columnIndexOfCorrectIndex).toInt()
          val _tmpExplanationDe: String
          _tmpExplanationDe = _stmt.getText(_columnIndexOfExplanationDe)
          val _tmpExplanationEn: String
          _tmpExplanationEn = _stmt.getText(_columnIndexOfExplanationEn)
          val _tmpTrapNote: String
          _tmpTrapNote = _stmt.getText(_columnIndexOfTrapNote)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpRemediationTaskId: String?
          if (_stmt.isNull(_columnIndexOfRemediationTaskId)) {
            _tmpRemediationTaskId = null
          } else {
            _tmpRemediationTaskId = _stmt.getText(_columnIndexOfRemediationTaskId)
          }
          val _tmpRemediationStage: String?
          if (_stmt.isNull(_columnIndexOfRemediationStage)) {
            _tmpRemediationStage = null
          } else {
            _tmpRemediationStage = _stmt.getText(_columnIndexOfRemediationStage)
          }
          val _tmpRemediationCycle: Int?
          if (_stmt.isNull(_columnIndexOfRemediationCycle)) {
            _tmpRemediationCycle = null
          } else {
            _tmpRemediationCycle = _stmt.getLong(_columnIndexOfRemediationCycle).toInt()
          }
          val _tmpAssessedSkillId: String?
          if (_stmt.isNull(_columnIndexOfAssessedSkillId)) {
            _tmpAssessedSkillId = null
          } else {
            _tmpAssessedSkillId = _stmt.getText(_columnIndexOfAssessedSkillId)
          }
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpGeneratedContentKey: String?
          if (_stmt.isNull(_columnIndexOfGeneratedContentKey)) {
            _tmpGeneratedContentKey = null
          } else {
            _tmpGeneratedContentKey = _stmt.getText(_columnIndexOfGeneratedContentKey)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          _item =
              AiGeneratedQuizEntity(_tmpId,_tmpPillarId,_tmpDifficulty,_tmpArchetypeId,_tmpPromptDe,_tmpContextSnippet,_tmpOption0,_tmpOption1,_tmpOption2,_tmpOption3,_tmpCorrectIndex,_tmpExplanationDe,_tmpExplanationEn,_tmpTrapNote,_tmpCreatedAt,_tmpRemediationTaskId,_tmpRemediationStage,_tmpRemediationCycle,_tmpAssessedSkillId,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpGeneratedContentKey,_tmpSourceResourceAccessNote)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getContentGateResults(contentKey: String):
      List<ContentGateResultEntity> {
    val _sql: String =
        "SELECT * FROM content_gate_results WHERE contentKey = ? ORDER BY createdAt, resultId"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, contentKey)
        val _columnIndexOfResultId: Int = getColumnIndexOrThrow(_stmt, "resultId")
        val _columnIndexOfContentKey: Int = getColumnIndexOrThrow(_stmt, "contentKey")
        val _columnIndexOfVersionNumber: Int = getColumnIndexOrThrow(_stmt, "versionNumber")
        val _columnIndexOfQualityStatus: Int = getColumnIndexOrThrow(_stmt, "qualityStatus")
        val _columnIndexOfChecksJson: Int = getColumnIndexOrThrow(_stmt, "checksJson")
        val _columnIndexOfEvaluatorVersion: Int = getColumnIndexOrThrow(_stmt, "evaluatorVersion")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<ContentGateResultEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ContentGateResultEntity
          val _tmpResultId: String
          _tmpResultId = _stmt.getText(_columnIndexOfResultId)
          val _tmpContentKey: String
          _tmpContentKey = _stmt.getText(_columnIndexOfContentKey)
          val _tmpVersionNumber: Int
          _tmpVersionNumber = _stmt.getLong(_columnIndexOfVersionNumber).toInt()
          val _tmpQualityStatus: String
          _tmpQualityStatus = _stmt.getText(_columnIndexOfQualityStatus)
          val _tmpChecksJson: String
          _tmpChecksJson = _stmt.getText(_columnIndexOfChecksJson)
          val _tmpEvaluatorVersion: String
          _tmpEvaluatorVersion = _stmt.getText(_columnIndexOfEvaluatorVersion)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              ContentGateResultEntity(_tmpResultId,_tmpContentKey,_tmpVersionNumber,_tmpQualityStatus,_tmpChecksJson,_tmpEvaluatorVersion,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getControllerDecisionRecords(): List<ControllerDecisionRecordEntity> {
    val _sql: String = "SELECT * FROM controller_decision_records ORDER BY createdAt, decisionId"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfDecisionId: Int = getColumnIndexOrThrow(_stmt, "decisionId")
        val _columnIndexOfDecisionType: Int = getColumnIndexOrThrow(_stmt, "decisionType")
        val _columnIndexOfSelectedAction: Int = getColumnIndexOrThrow(_stmt, "selectedAction")
        val _columnIndexOfRationale: Int = getColumnIndexOrThrow(_stmt, "rationale")
        val _columnIndexOfEvidenceObservationIdsJson: Int = getColumnIndexOrThrow(_stmt,
            "evidenceObservationIdsJson")
        val _columnIndexOfControllerVersion: Int = getColumnIndexOrThrow(_stmt, "controllerVersion")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfMetadataJson: Int = getColumnIndexOrThrow(_stmt, "metadataJson")
        val _result: MutableList<ControllerDecisionRecordEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ControllerDecisionRecordEntity
          val _tmpDecisionId: String
          _tmpDecisionId = _stmt.getText(_columnIndexOfDecisionId)
          val _tmpDecisionType: String
          _tmpDecisionType = _stmt.getText(_columnIndexOfDecisionType)
          val _tmpSelectedAction: String
          _tmpSelectedAction = _stmt.getText(_columnIndexOfSelectedAction)
          val _tmpRationale: String
          _tmpRationale = _stmt.getText(_columnIndexOfRationale)
          val _tmpEvidenceObservationIdsJson: String
          _tmpEvidenceObservationIdsJson = _stmt.getText(_columnIndexOfEvidenceObservationIdsJson)
          val _tmpControllerVersion: String
          _tmpControllerVersion = _stmt.getText(_columnIndexOfControllerVersion)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpMetadataJson: String
          _tmpMetadataJson = _stmt.getText(_columnIndexOfMetadataJson)
          _item =
              ControllerDecisionRecordEntity(_tmpDecisionId,_tmpDecisionType,_tmpSelectedAction,_tmpRationale,_tmpEvidenceObservationIdsJson,_tmpControllerVersion,_tmpCreatedAt,_tmpConfidence,_tmpMetadataJson)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeEvpmPredictions(): Flow<List<ControllerDecisionRecordEntity>> {
    val _sql: String =
        "SELECT * FROM controller_decision_records WHERE decisionType = 'EVPM_PREDICTION' ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("controller_decision_records")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfDecisionId: Int = getColumnIndexOrThrow(_stmt, "decisionId")
        val _columnIndexOfDecisionType: Int = getColumnIndexOrThrow(_stmt, "decisionType")
        val _columnIndexOfSelectedAction: Int = getColumnIndexOrThrow(_stmt, "selectedAction")
        val _columnIndexOfRationale: Int = getColumnIndexOrThrow(_stmt, "rationale")
        val _columnIndexOfEvidenceObservationIdsJson: Int = getColumnIndexOrThrow(_stmt,
            "evidenceObservationIdsJson")
        val _columnIndexOfControllerVersion: Int = getColumnIndexOrThrow(_stmt, "controllerVersion")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfConfidence: Int = getColumnIndexOrThrow(_stmt, "confidence")
        val _columnIndexOfMetadataJson: Int = getColumnIndexOrThrow(_stmt, "metadataJson")
        val _result: MutableList<ControllerDecisionRecordEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ControllerDecisionRecordEntity
          val _tmpDecisionId: String
          _tmpDecisionId = _stmt.getText(_columnIndexOfDecisionId)
          val _tmpDecisionType: String
          _tmpDecisionType = _stmt.getText(_columnIndexOfDecisionType)
          val _tmpSelectedAction: String
          _tmpSelectedAction = _stmt.getText(_columnIndexOfSelectedAction)
          val _tmpRationale: String
          _tmpRationale = _stmt.getText(_columnIndexOfRationale)
          val _tmpEvidenceObservationIdsJson: String
          _tmpEvidenceObservationIdsJson = _stmt.getText(_columnIndexOfEvidenceObservationIdsJson)
          val _tmpControllerVersion: String
          _tmpControllerVersion = _stmt.getText(_columnIndexOfControllerVersion)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpConfidence: Float
          _tmpConfidence = _stmt.getDouble(_columnIndexOfConfidence).toFloat()
          val _tmpMetadataJson: String
          _tmpMetadataJson = _stmt.getText(_columnIndexOfMetadataJson)
          _item =
              ControllerDecisionRecordEntity(_tmpDecisionId,_tmpDecisionType,_tmpSelectedAction,_tmpRationale,_tmpEvidenceObservationIdsJson,_tmpControllerVersion,_tmpCreatedAt,_tmpConfidence,_tmpMetadataJson)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getReadingMissionSteps(taskId: String):
      List<ReadingMissionStepEntity> {
    val _sql: String = "SELECT * FROM reading_mission_steps WHERE taskId = ? ORDER BY stepNumber"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStepNumber: Int = getColumnIndexOrThrow(_stmt, "stepNumber")
        val _columnIndexOfStepId: Int = getColumnIndexOrThrow(_stmt, "stepId")
        val _columnIndexOfInstruction: Int = getColumnIndexOrThrow(_stmt, "instruction")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<ReadingMissionStepEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ReadingMissionStepEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStepNumber: Int
          _tmpStepNumber = _stmt.getLong(_columnIndexOfStepNumber).toInt()
          val _tmpStepId: String
          _tmpStepId = _stmt.getText(_columnIndexOfStepId)
          val _tmpInstruction: String
          _tmpInstruction = _stmt.getText(_columnIndexOfInstruction)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              ReadingMissionStepEntity(_tmpTaskId,_tmpStepNumber,_tmpStepId,_tmpInstruction,_tmpStatus,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getOfflineAssessmentQueue(): List<OfflineAssessmentQueueEntity> {
    val _sql: String = "SELECT * FROM offline_assessment_queue ORDER BY createdAt, queueId"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfQueueId: Int = getColumnIndexOrThrow(_stmt, "queueId")
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfResponse: Int = getColumnIndexOrThrow(_stmt, "response")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfAttemptsCount: Int = getColumnIndexOrThrow(_stmt, "attemptsCount")
        val _result: MutableList<OfflineAssessmentQueueEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: OfflineAssessmentQueueEntity
          val _tmpQueueId: String
          _tmpQueueId = _stmt.getText(_columnIndexOfQueueId)
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpResponse: String
          _tmpResponse = _stmt.getText(_columnIndexOfResponse)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpAttemptsCount: Int
          _tmpAttemptsCount = _stmt.getLong(_columnIndexOfAttemptsCount).toInt()
          _item =
              OfflineAssessmentQueueEntity(_tmpQueueId,_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpPromptId,_tmpResponse,_tmpCreatedAt,_tmpAttemptsCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeOfflineAssessmentQueue(): Flow<List<OfflineAssessmentQueueEntity>> {
    val _sql: String = "SELECT * FROM offline_assessment_queue ORDER BY createdAt, queueId"
    return createFlow(__db, false, arrayOf("offline_assessment_queue")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfQueueId: Int = getColumnIndexOrThrow(_stmt, "queueId")
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfResponse: Int = getColumnIndexOrThrow(_stmt, "response")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfAttemptsCount: Int = getColumnIndexOrThrow(_stmt, "attemptsCount")
        val _result: MutableList<OfflineAssessmentQueueEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: OfflineAssessmentQueueEntity
          val _tmpQueueId: String
          _tmpQueueId = _stmt.getText(_columnIndexOfQueueId)
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpResponse: String
          _tmpResponse = _stmt.getText(_columnIndexOfResponse)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpAttemptsCount: Int
          _tmpAttemptsCount = _stmt.getLong(_columnIndexOfAttemptsCount).toInt()
          _item =
              OfflineAssessmentQueueEntity(_tmpQueueId,_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpPromptId,_tmpResponse,_tmpCreatedAt,_tmpAttemptsCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getOfflineAssessmentQueueItem(queueId: String):
      OfflineAssessmentQueueEntity? {
    val _sql: String = "SELECT * FROM offline_assessment_queue WHERE queueId = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, queueId)
        val _columnIndexOfQueueId: Int = getColumnIndexOrThrow(_stmt, "queueId")
        val _columnIndexOfTaskId: Int = getColumnIndexOrThrow(_stmt, "taskId")
        val _columnIndexOfStage: Int = getColumnIndexOrThrow(_stmt, "stage")
        val _columnIndexOfCycleNumber: Int = getColumnIndexOrThrow(_stmt, "cycleNumber")
        val _columnIndexOfPromptId: Int = getColumnIndexOrThrow(_stmt, "promptId")
        val _columnIndexOfResponse: Int = getColumnIndexOrThrow(_stmt, "response")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfAttemptsCount: Int = getColumnIndexOrThrow(_stmt, "attemptsCount")
        val _result: OfflineAssessmentQueueEntity?
        if (_stmt.step()) {
          val _tmpQueueId: String
          _tmpQueueId = _stmt.getText(_columnIndexOfQueueId)
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpResponse: String
          _tmpResponse = _stmt.getText(_columnIndexOfResponse)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpAttemptsCount: Int
          _tmpAttemptsCount = _stmt.getLong(_columnIndexOfAttemptsCount).toInt()
          _result =
              OfflineAssessmentQueueEntity(_tmpQueueId,_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpPromptId,_tmpResponse,_tmpCreatedAt,_tmpAttemptsCount)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getGeneratedContentVersions(contentKey: String):
      List<GeneratedContentVersionEntity> {
    val _sql: String =
        "SELECT * FROM generated_content_versions WHERE contentKey = ? ORDER BY versionNumber DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, contentKey)
        val _columnIndexOfVersionId: Int = getColumnIndexOrThrow(_stmt, "versionId")
        val _columnIndexOfContentKey: Int = getColumnIndexOrThrow(_stmt, "contentKey")
        val _columnIndexOfVersionNumber: Int = getColumnIndexOrThrow(_stmt, "versionNumber")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfPayloadJson: Int = getColumnIndexOrThrow(_stmt, "payloadJson")
        val _columnIndexOfModelVersion: Int = getColumnIndexOrThrow(_stmt, "modelVersion")
        val _columnIndexOfPromptVersion: Int = getColumnIndexOrThrow(_stmt, "promptVersion")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfQualityStatus: Int = getColumnIndexOrThrow(_stmt, "qualityStatus")
        val _columnIndexOfQualityDetails: Int = getColumnIndexOrThrow(_stmt, "qualityDetails")
        val _columnIndexOfIsActive: Int = getColumnIndexOrThrow(_stmt, "isActive")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<GeneratedContentVersionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GeneratedContentVersionEntity
          val _tmpVersionId: String
          _tmpVersionId = _stmt.getText(_columnIndexOfVersionId)
          val _tmpContentKey: String
          _tmpContentKey = _stmt.getText(_columnIndexOfContentKey)
          val _tmpVersionNumber: Int
          _tmpVersionNumber = _stmt.getLong(_columnIndexOfVersionNumber).toInt()
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpPayloadJson: String
          _tmpPayloadJson = _stmt.getText(_columnIndexOfPayloadJson)
          val _tmpModelVersion: String
          _tmpModelVersion = _stmt.getText(_columnIndexOfModelVersion)
          val _tmpPromptVersion: String
          _tmpPromptVersion = _stmt.getText(_columnIndexOfPromptVersion)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpQualityStatus: String
          _tmpQualityStatus = _stmt.getText(_columnIndexOfQualityStatus)
          val _tmpQualityDetails: String
          _tmpQualityDetails = _stmt.getText(_columnIndexOfQualityDetails)
          val _tmpIsActive: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsActive).toInt()
          _tmpIsActive = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              GeneratedContentVersionEntity(_tmpVersionId,_tmpContentKey,_tmpVersionNumber,_tmpContentType,_tmpPayloadJson,_tmpModelVersion,_tmpPromptVersion,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpQualityStatus,_tmpQualityDetails,_tmpIsActive,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getLatestGeneratedContentVersionNumber(contentKey: String): Int? {
    val _sql: String =
        "SELECT MAX(versionNumber) FROM generated_content_versions WHERE contentKey = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, contentKey)
        val _result: Int?
        if (_stmt.step()) {
          val _tmp: Int?
          if (_stmt.isNull(0)) {
            _tmp = null
          } else {
            _tmp = _stmt.getLong(0).toInt()
          }
          _result = _tmp
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getGeneratedContentVersion(versionId: String):
      GeneratedContentVersionEntity? {
    val _sql: String = "SELECT * FROM generated_content_versions WHERE versionId = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, versionId)
        val _columnIndexOfVersionId: Int = getColumnIndexOrThrow(_stmt, "versionId")
        val _columnIndexOfContentKey: Int = getColumnIndexOrThrow(_stmt, "contentKey")
        val _columnIndexOfVersionNumber: Int = getColumnIndexOrThrow(_stmt, "versionNumber")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfPayloadJson: Int = getColumnIndexOrThrow(_stmt, "payloadJson")
        val _columnIndexOfModelVersion: Int = getColumnIndexOrThrow(_stmt, "modelVersion")
        val _columnIndexOfPromptVersion: Int = getColumnIndexOrThrow(_stmt, "promptVersion")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfQualityStatus: Int = getColumnIndexOrThrow(_stmt, "qualityStatus")
        val _columnIndexOfQualityDetails: Int = getColumnIndexOrThrow(_stmt, "qualityDetails")
        val _columnIndexOfIsActive: Int = getColumnIndexOrThrow(_stmt, "isActive")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: GeneratedContentVersionEntity?
        if (_stmt.step()) {
          val _tmpVersionId: String
          _tmpVersionId = _stmt.getText(_columnIndexOfVersionId)
          val _tmpContentKey: String
          _tmpContentKey = _stmt.getText(_columnIndexOfContentKey)
          val _tmpVersionNumber: Int
          _tmpVersionNumber = _stmt.getLong(_columnIndexOfVersionNumber).toInt()
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpPayloadJson: String
          _tmpPayloadJson = _stmt.getText(_columnIndexOfPayloadJson)
          val _tmpModelVersion: String
          _tmpModelVersion = _stmt.getText(_columnIndexOfModelVersion)
          val _tmpPromptVersion: String
          _tmpPromptVersion = _stmt.getText(_columnIndexOfPromptVersion)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpQualityStatus: String
          _tmpQualityStatus = _stmt.getText(_columnIndexOfQualityStatus)
          val _tmpQualityDetails: String
          _tmpQualityDetails = _stmt.getText(_columnIndexOfQualityDetails)
          val _tmpIsActive: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsActive).toInt()
          _tmpIsActive = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _result =
              GeneratedContentVersionEntity(_tmpVersionId,_tmpContentKey,_tmpVersionNumber,_tmpContentType,_tmpPayloadJson,_tmpModelVersion,_tmpPromptVersion,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpQualityStatus,_tmpQualityDetails,_tmpIsActive,_tmpCreatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getActiveGeneratedContentVersions():
      List<GeneratedContentVersionEntity> {
    val _sql: String =
        "SELECT * FROM generated_content_versions WHERE isActive = 1 AND qualityStatus = 'APPROVED' ORDER BY createdAt DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfVersionId: Int = getColumnIndexOrThrow(_stmt, "versionId")
        val _columnIndexOfContentKey: Int = getColumnIndexOrThrow(_stmt, "contentKey")
        val _columnIndexOfVersionNumber: Int = getColumnIndexOrThrow(_stmt, "versionNumber")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfPayloadJson: Int = getColumnIndexOrThrow(_stmt, "payloadJson")
        val _columnIndexOfModelVersion: Int = getColumnIndexOrThrow(_stmt, "modelVersion")
        val _columnIndexOfPromptVersion: Int = getColumnIndexOrThrow(_stmt, "promptVersion")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfQualityStatus: Int = getColumnIndexOrThrow(_stmt, "qualityStatus")
        val _columnIndexOfQualityDetails: Int = getColumnIndexOrThrow(_stmt, "qualityDetails")
        val _columnIndexOfIsActive: Int = getColumnIndexOrThrow(_stmt, "isActive")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<GeneratedContentVersionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GeneratedContentVersionEntity
          val _tmpVersionId: String
          _tmpVersionId = _stmt.getText(_columnIndexOfVersionId)
          val _tmpContentKey: String
          _tmpContentKey = _stmt.getText(_columnIndexOfContentKey)
          val _tmpVersionNumber: Int
          _tmpVersionNumber = _stmt.getLong(_columnIndexOfVersionNumber).toInt()
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpPayloadJson: String
          _tmpPayloadJson = _stmt.getText(_columnIndexOfPayloadJson)
          val _tmpModelVersion: String
          _tmpModelVersion = _stmt.getText(_columnIndexOfModelVersion)
          val _tmpPromptVersion: String
          _tmpPromptVersion = _stmt.getText(_columnIndexOfPromptVersion)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpQualityStatus: String
          _tmpQualityStatus = _stmt.getText(_columnIndexOfQualityStatus)
          val _tmpQualityDetails: String
          _tmpQualityDetails = _stmt.getText(_columnIndexOfQualityDetails)
          val _tmpIsActive: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsActive).toInt()
          _tmpIsActive = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              GeneratedContentVersionEntity(_tmpVersionId,_tmpContentKey,_tmpVersionNumber,_tmpContentType,_tmpPayloadJson,_tmpModelVersion,_tmpPromptVersion,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpQualityStatus,_tmpQualityDetails,_tmpIsActive,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeGeneratedContentVersions(): Flow<List<GeneratedContentVersionEntity>> {
    val _sql: String = "SELECT * FROM generated_content_versions ORDER BY createdAt DESC"
    return createFlow(__db, false, arrayOf("generated_content_versions")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfVersionId: Int = getColumnIndexOrThrow(_stmt, "versionId")
        val _columnIndexOfContentKey: Int = getColumnIndexOrThrow(_stmt, "contentKey")
        val _columnIndexOfVersionNumber: Int = getColumnIndexOrThrow(_stmt, "versionNumber")
        val _columnIndexOfContentType: Int = getColumnIndexOrThrow(_stmt, "contentType")
        val _columnIndexOfPayloadJson: Int = getColumnIndexOrThrow(_stmt, "payloadJson")
        val _columnIndexOfModelVersion: Int = getColumnIndexOrThrow(_stmt, "modelVersion")
        val _columnIndexOfPromptVersion: Int = getColumnIndexOrThrow(_stmt, "promptVersion")
        val _columnIndexOfSourceResourceTitle: Int = getColumnIndexOrThrow(_stmt,
            "sourceResourceTitle")
        val _columnIndexOfSourceResourceUrl: Int = getColumnIndexOrThrow(_stmt, "sourceResourceUrl")
        val _columnIndexOfQualityStatus: Int = getColumnIndexOrThrow(_stmt, "qualityStatus")
        val _columnIndexOfQualityDetails: Int = getColumnIndexOrThrow(_stmt, "qualityDetails")
        val _columnIndexOfIsActive: Int = getColumnIndexOrThrow(_stmt, "isActive")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<GeneratedContentVersionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GeneratedContentVersionEntity
          val _tmpVersionId: String
          _tmpVersionId = _stmt.getText(_columnIndexOfVersionId)
          val _tmpContentKey: String
          _tmpContentKey = _stmt.getText(_columnIndexOfContentKey)
          val _tmpVersionNumber: Int
          _tmpVersionNumber = _stmt.getLong(_columnIndexOfVersionNumber).toInt()
          val _tmpContentType: String
          _tmpContentType = _stmt.getText(_columnIndexOfContentType)
          val _tmpPayloadJson: String
          _tmpPayloadJson = _stmt.getText(_columnIndexOfPayloadJson)
          val _tmpModelVersion: String
          _tmpModelVersion = _stmt.getText(_columnIndexOfModelVersion)
          val _tmpPromptVersion: String
          _tmpPromptVersion = _stmt.getText(_columnIndexOfPromptVersion)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpQualityStatus: String
          _tmpQualityStatus = _stmt.getText(_columnIndexOfQualityStatus)
          val _tmpQualityDetails: String
          _tmpQualityDetails = _stmt.getText(_columnIndexOfQualityDetails)
          val _tmpIsActive: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsActive).toInt()
          _tmpIsActive = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item =
              GeneratedContentVersionEntity(_tmpVersionId,_tmpContentKey,_tmpVersionNumber,_tmpContentType,_tmpPayloadJson,_tmpModelVersion,_tmpPromptVersion,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpQualityStatus,_tmpQualityDetails,_tmpIsActive,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeRepoUnitProgress(): Flow<List<RepoUnitProgressEntity>> {
    val _sql: String = "SELECT * FROM repo_unit_progress"
    return createFlow(__db, false, arrayOf("repo_unit_progress")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfUnitId: Int = getColumnIndexOrThrow(_stmt, "unitId")
        val _columnIndexOfMasteryScore: Int = getColumnIndexOrThrow(_stmt, "masteryScore")
        val _columnIndexOfVisualDone: Int = getColumnIndexOrThrow(_stmt, "visualDone")
        val _columnIndexOfPuzzleDone: Int = getColumnIndexOrThrow(_stmt, "puzzleDone")
        val _columnIndexOfBookDone: Int = getColumnIndexOrThrow(_stmt, "bookDone")
        val _columnIndexOfSituationDone: Int = getColumnIndexOrThrow(_stmt, "situationDone")
        val _columnIndexOfLastPracticedAt: Int = getColumnIndexOrThrow(_stmt, "lastPracticedAt")
        val _result: MutableList<RepoUnitProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: RepoUnitProgressEntity
          val _tmpUnitId: String
          _tmpUnitId = _stmt.getText(_columnIndexOfUnitId)
          val _tmpMasteryScore: Float
          _tmpMasteryScore = _stmt.getDouble(_columnIndexOfMasteryScore).toFloat()
          val _tmpVisualDone: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfVisualDone).toInt()
          _tmpVisualDone = _tmp != 0
          val _tmpPuzzleDone: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfPuzzleDone).toInt()
          _tmpPuzzleDone = _tmp_1 != 0
          val _tmpBookDone: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfBookDone).toInt()
          _tmpBookDone = _tmp_2 != 0
          val _tmpSituationDone: Boolean
          val _tmp_3: Int
          _tmp_3 = _stmt.getLong(_columnIndexOfSituationDone).toInt()
          _tmpSituationDone = _tmp_3 != 0
          val _tmpLastPracticedAt: Long
          _tmpLastPracticedAt = _stmt.getLong(_columnIndexOfLastPracticedAt)
          _item =
              RepoUnitProgressEntity(_tmpUnitId,_tmpMasteryScore,_tmpVisualDone,_tmpPuzzleDone,_tmpBookDone,_tmpSituationDone,_tmpLastPracticedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRepoUnitProgressOnce(): List<RepoUnitProgressEntity> {
    val _sql: String = "SELECT * FROM repo_unit_progress"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfUnitId: Int = getColumnIndexOrThrow(_stmt, "unitId")
        val _columnIndexOfMasteryScore: Int = getColumnIndexOrThrow(_stmt, "masteryScore")
        val _columnIndexOfVisualDone: Int = getColumnIndexOrThrow(_stmt, "visualDone")
        val _columnIndexOfPuzzleDone: Int = getColumnIndexOrThrow(_stmt, "puzzleDone")
        val _columnIndexOfBookDone: Int = getColumnIndexOrThrow(_stmt, "bookDone")
        val _columnIndexOfSituationDone: Int = getColumnIndexOrThrow(_stmt, "situationDone")
        val _columnIndexOfLastPracticedAt: Int = getColumnIndexOrThrow(_stmt, "lastPracticedAt")
        val _result: MutableList<RepoUnitProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: RepoUnitProgressEntity
          val _tmpUnitId: String
          _tmpUnitId = _stmt.getText(_columnIndexOfUnitId)
          val _tmpMasteryScore: Float
          _tmpMasteryScore = _stmt.getDouble(_columnIndexOfMasteryScore).toFloat()
          val _tmpVisualDone: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfVisualDone).toInt()
          _tmpVisualDone = _tmp != 0
          val _tmpPuzzleDone: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfPuzzleDone).toInt()
          _tmpPuzzleDone = _tmp_1 != 0
          val _tmpBookDone: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfBookDone).toInt()
          _tmpBookDone = _tmp_2 != 0
          val _tmpSituationDone: Boolean
          val _tmp_3: Int
          _tmp_3 = _stmt.getLong(_columnIndexOfSituationDone).toInt()
          _tmpSituationDone = _tmp_3 != 0
          val _tmpLastPracticedAt: Long
          _tmpLastPracticedAt = _stmt.getLong(_columnIndexOfLastPracticedAt)
          _item =
              RepoUnitProgressEntity(_tmpUnitId,_tmpMasteryScore,_tmpVisualDone,_tmpPuzzleDone,_tmpBookDone,_tmpSituationDone,_tmpLastPracticedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getRepoUnitProgressById(unitId: String): RepoUnitProgressEntity? {
    val _sql: String = "SELECT * FROM repo_unit_progress WHERE unitId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, unitId)
        val _columnIndexOfUnitId: Int = getColumnIndexOrThrow(_stmt, "unitId")
        val _columnIndexOfMasteryScore: Int = getColumnIndexOrThrow(_stmt, "masteryScore")
        val _columnIndexOfVisualDone: Int = getColumnIndexOrThrow(_stmt, "visualDone")
        val _columnIndexOfPuzzleDone: Int = getColumnIndexOrThrow(_stmt, "puzzleDone")
        val _columnIndexOfBookDone: Int = getColumnIndexOrThrow(_stmt, "bookDone")
        val _columnIndexOfSituationDone: Int = getColumnIndexOrThrow(_stmt, "situationDone")
        val _columnIndexOfLastPracticedAt: Int = getColumnIndexOrThrow(_stmt, "lastPracticedAt")
        val _result: RepoUnitProgressEntity?
        if (_stmt.step()) {
          val _tmpUnitId: String
          _tmpUnitId = _stmt.getText(_columnIndexOfUnitId)
          val _tmpMasteryScore: Float
          _tmpMasteryScore = _stmt.getDouble(_columnIndexOfMasteryScore).toFloat()
          val _tmpVisualDone: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfVisualDone).toInt()
          _tmpVisualDone = _tmp != 0
          val _tmpPuzzleDone: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfPuzzleDone).toInt()
          _tmpPuzzleDone = _tmp_1 != 0
          val _tmpBookDone: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfBookDone).toInt()
          _tmpBookDone = _tmp_2 != 0
          val _tmpSituationDone: Boolean
          val _tmp_3: Int
          _tmp_3 = _stmt.getLong(_columnIndexOfSituationDone).toInt()
          _tmpSituationDone = _tmp_3 != 0
          val _tmpLastPracticedAt: Long
          _tmpLastPracticedAt = _stmt.getLong(_columnIndexOfLastPracticedAt)
          _result =
              RepoUnitProgressEntity(_tmpUnitId,_tmpMasteryScore,_tmpVisualDone,_tmpPuzzleDone,_tmpBookDone,_tmpSituationDone,_tmpLastPracticedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getStoryArcProgressOnce(): List<StoryArcProgressEntity> {
    val _sql: String = "SELECT * FROM story_arc_progress"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfContextTrack: Int = getColumnIndexOrThrow(_stmt, "contextTrack")
        val _columnIndexOfArcTitleDe: Int = getColumnIndexOrThrow(_stmt, "arcTitleDe")
        val _columnIndexOfRecurringCharacterDe: Int = getColumnIndexOrThrow(_stmt,
            "recurringCharacterDe")
        val _columnIndexOfCompletedScenarioIds: Int = getColumnIndexOrThrow(_stmt,
            "completedScenarioIds")
        val _columnIndexOfLastBeatAt: Int = getColumnIndexOrThrow(_stmt, "lastBeatAt")
        val _result: MutableList<StoryArcProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: StoryArcProgressEntity
          val _tmpContextTrack: String
          _tmpContextTrack = _stmt.getText(_columnIndexOfContextTrack)
          val _tmpArcTitleDe: String
          _tmpArcTitleDe = _stmt.getText(_columnIndexOfArcTitleDe)
          val _tmpRecurringCharacterDe: String
          _tmpRecurringCharacterDe = _stmt.getText(_columnIndexOfRecurringCharacterDe)
          val _tmpCompletedScenarioIds: String
          _tmpCompletedScenarioIds = _stmt.getText(_columnIndexOfCompletedScenarioIds)
          val _tmpLastBeatAt: Long
          _tmpLastBeatAt = _stmt.getLong(_columnIndexOfLastBeatAt)
          _item =
              StoryArcProgressEntity(_tmpContextTrack,_tmpArcTitleDe,_tmpRecurringCharacterDe,_tmpCompletedScenarioIds,_tmpLastBeatAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getDiscussionTurnsOnce(): List<DiscussionTurnEntity> {
    val _sql: String = "SELECT * FROM discussion_turns ORDER BY topicId, turnIndex"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTopicId: Int = getColumnIndexOrThrow(_stmt, "topicId")
        val _columnIndexOfTurnIndex: Int = getColumnIndexOrThrow(_stmt, "turnIndex")
        val _columnIndexOfPerspectiveId: Int = getColumnIndexOrThrow(_stmt, "perspectiveId")
        val _columnIndexOfReplyText: Int = getColumnIndexOrThrow(_stmt, "replyText")
        val _columnIndexOfRecordedAt: Int = getColumnIndexOrThrow(_stmt, "recordedAt")
        val _result: MutableList<DiscussionTurnEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DiscussionTurnEntity
          val _tmpTopicId: String
          _tmpTopicId = _stmt.getText(_columnIndexOfTopicId)
          val _tmpTurnIndex: Int
          _tmpTurnIndex = _stmt.getLong(_columnIndexOfTurnIndex).toInt()
          val _tmpPerspectiveId: String?
          if (_stmt.isNull(_columnIndexOfPerspectiveId)) {
            _tmpPerspectiveId = null
          } else {
            _tmpPerspectiveId = _stmt.getText(_columnIndexOfPerspectiveId)
          }
          val _tmpReplyText: String
          _tmpReplyText = _stmt.getText(_columnIndexOfReplyText)
          val _tmpRecordedAt: Long
          _tmpRecordedAt = _stmt.getLong(_columnIndexOfRecordedAt)
          _item =
              DiscussionTurnEntity(_tmpTopicId,_tmpTurnIndex,_tmpPerspectiveId,_tmpReplyText,_tmpRecordedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAdaptiveTaskPrompts(taskId: String) {
    val _sql: String = "DELETE FROM adaptive_task_prompts WHERE taskId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAllAdaptiveTaskPrompts() {
    val _sql: String = "DELETE FROM adaptive_task_prompts"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setAdaptiveTaskStatus(
    taskId: String,
    status: String,
    updatedAt: Long,
  ) {
    val _sql: String =
        "UPDATE adaptive_learning_tasks SET status = ?, updatedAt = ? WHERE taskId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, status)
        _argIndex = 2
        _stmt.bindLong(_argIndex, updatedAt)
        _argIndex = 3
        _stmt.bindText(_argIndex, taskId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAdaptiveTaskEvidence(taskId: String) {
    val _sql: String = "DELETE FROM adaptive_task_evidence WHERE taskId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAllAdaptiveTaskEvidence() {
    val _sql: String = "DELETE FROM adaptive_task_evidence"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAdaptiveLearningTasks() {
    val _sql: String = "DELETE FROM adaptive_learning_tasks"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteLearningObservation(observationId: String) {
    val _sql: String = "DELETE FROM learning_observations WHERE observationId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, observationId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteSpeakingRecording(recordingId: String) {
    val _sql: String = "DELETE FROM speaking_recordings WHERE recordingId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, recordingId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearWritingSubmissions() {
    val _sql: String = "DELETE FROM writing_submissions"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun restorePrunedContent(contentId: String) {
    val _sql: String = "DELETE FROM pruned_content WHERE contentId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, contentId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAiQuizForContentKey(contentKey: String) {
    val _sql: String = "DELETE FROM ai_generated_quiz WHERE generatedContentKey = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, contentKey)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun incrementOfflineAssessmentAttempt(queueId: String) {
    val _sql: String =
        "UPDATE offline_assessment_queue SET attemptsCount = attemptsCount + 1 WHERE queueId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, queueId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteOfflineAssessmentQueueItem(queueId: String) {
    val _sql: String = "DELETE FROM offline_assessment_queue WHERE queueId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, queueId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deactivateGeneratedContentVersions(contentKey: String) {
    val _sql: String = "UPDATE generated_content_versions SET isActive = 0 WHERE contentKey = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, contentKey)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun activateGeneratedContentVersion(versionId: String) {
    val _sql: String = "UPDATE generated_content_versions SET isActive = 1 WHERE versionId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, versionId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun rejectGeneratedContentVersion(versionId: String, reason: String) {
    val _sql: String =
        "UPDATE generated_content_versions SET qualityStatus = 'REJECTED', qualityDetails = ?, isActive = 0 WHERE versionId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, reason)
        _argIndex = 2
        _stmt.bindText(_argIndex, versionId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAdaptiveTaskPrompt(
    taskId: String,
    stage: String,
    cycle: Int,
    promptIndex: Int,
  ) {
    val _sql: String =
        "DELETE FROM adaptive_task_prompts WHERE taskId = ? AND stage = ? AND cycleNumber = ? AND promptIndex = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, taskId)
        _argIndex = 2
        _stmt.bindText(_argIndex, stage)
        _argIndex = 3
        _stmt.bindLong(_argIndex, cycle.toLong())
        _argIndex = 4
        _stmt.bindLong(_argIndex, promptIndex.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearRepoUnitProgress() {
    val _sql: String = "DELETE FROM repo_unit_progress"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearSessionLogs() {
    val _sql: String = "DELETE FROM diagnostic_session_logs"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearSrsStates() {
    val _sql: String = "DELETE FROM srs_card_state"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearMistakes() {
    val _sql: String = "DELETE FROM mistake_ledger"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearPrunedContent() {
    val _sql: String = "DELETE FROM pruned_content"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAiSlides() {
    val _sql: String = "DELETE FROM ai_generated_slides"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAiVocab() {
    val _sql: String = "DELETE FROM ai_generated_vocab"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAiQuiz() {
    val _sql: String = "DELETE FROM ai_generated_quiz"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearPillarMastery() {
    val _sql: String = "DELETE FROM pillar_mastery"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearErrorPatterns() {
    val _sql: String = "DELETE FROM error_patterns"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearControllerConfig() {
    val _sql: String = "DELETE FROM controller_config"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearDailyActivity() {
    val _sql: String = "DELETE FROM daily_activity"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearLearningObservations() {
    val _sql: String = "DELETE FROM learning_observations"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAssessmentResults() {
    val _sql: String = "DELETE FROM assessment_results"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearSpeakingBenchmarkRatings() {
    val _sql: String = "DELETE FROM speaking_benchmark_ratings"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearSpeakingRecordings() {
    val _sql: String = "DELETE FROM speaking_recordings"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearGeneratedContentVersions() {
    val _sql: String = "DELETE FROM generated_content_versions"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearMasteryEvents() {
    val _sql: String = "DELETE FROM mastery_events"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearContentGateResults() {
    val _sql: String = "DELETE FROM content_gate_results"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearControllerDecisionRecords() {
    val _sql: String = "DELETE FROM controller_decision_records"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearReadingMissionSteps() {
    val _sql: String = "DELETE FROM reading_mission_steps"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearOfflineAssessmentQueue() {
    val _sql: String = "DELETE FROM offline_assessment_queue"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearSavedWordSenses() {
    val _sql: String = "DELETE FROM saved_word_senses"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAuthenticLessonStages() {
    val _sql: String = "DELETE FROM authentic_lesson_stages"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAuthenticLessons() {
    val _sql: String = "DELETE FROM authentic_lessons"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearContentAssets() {
    val _sql: String = "DELETE FROM content_assets"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearContentAssetUsages() {
    val _sql: String = "DELETE FROM content_asset_usages"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearCachedArticleBodies() {
    val _sql: String = "DELETE FROM cached_article_bodies"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearStoryArcProgress() {
    val _sql: String = "DELETE FROM story_arc_progress"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearDiscussionTurns(topicId: String) {
    val _sql: String = "DELETE FROM discussion_turns WHERE topicId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, topicId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearAllDiscussionTurns() {
    val _sql: String = "DELETE FROM discussion_turns"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  private
      fun __fetchRelationshipadaptiveTaskEvidenceAscomExampleDataLocalAdaptiveTaskEvidenceEntity(_connection: SQLiteConnection,
      _map: ArrayMap<String, MutableList<AdaptiveTaskEvidenceEntity>>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, true) { _tmpMap ->
        __fetchRelationshipadaptiveTaskEvidenceAscomExampleDataLocalAdaptiveTaskEvidenceEntity(_connection,
            _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `taskId`,`stage`,`cycleNumber`,`itemId`,`isCorrect`,`scorePercent`,`observedAt` FROM `adaptive_task_evidence` WHERE `taskId` IN (")
    val _inputSize: Int = __mapKeySet.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    val _stmt: SQLiteStatement = _connection.prepare(_sql)
    var _argIndex: Int = 1
    for (_item: String in __mapKeySet) {
      _stmt.bindText(_argIndex, _item)
      _argIndex++
    }
    try {
      val _itemKeyIndex: Int = getColumnIndex(_stmt, "taskId")
      if (_itemKeyIndex == -1) {
        return
      }
      val _columnIndexOfTaskId: Int = 0
      val _columnIndexOfStage: Int = 1
      val _columnIndexOfCycleNumber: Int = 2
      val _columnIndexOfItemId: Int = 3
      val _columnIndexOfIsCorrect: Int = 4
      val _columnIndexOfScorePercent: Int = 5
      val _columnIndexOfObservedAt: Int = 6
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        val _tmpRelation: MutableList<AdaptiveTaskEvidenceEntity>? = _map.get(_tmpKey)
        if (_tmpRelation != null) {
          val _item_1: AdaptiveTaskEvidenceEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpItemId: String
          _tmpItemId = _stmt.getText(_columnIndexOfItemId)
          val _tmpIsCorrect: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCorrect).toInt()
          _tmpIsCorrect = _tmp != 0
          val _tmpScorePercent: Int?
          if (_stmt.isNull(_columnIndexOfScorePercent)) {
            _tmpScorePercent = null
          } else {
            _tmpScorePercent = _stmt.getLong(_columnIndexOfScorePercent).toInt()
          }
          val _tmpObservedAt: Long
          _tmpObservedAt = _stmt.getLong(_columnIndexOfObservedAt)
          _item_1 =
              AdaptiveTaskEvidenceEntity(_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpItemId,_tmpIsCorrect,_tmpScorePercent,_tmpObservedAt)
          _tmpRelation.add(_item_1)
        }
      }
    } finally {
      _stmt.close()
    }
  }

  private
      fun __fetchRelationshipadaptiveTaskPromptsAscomExampleDataLocalAdaptiveTaskPromptEntity(_connection: SQLiteConnection,
      _map: ArrayMap<String, MutableList<AdaptiveTaskPromptEntity>>) {
    val __mapKeySet: Set<String> = _map.keys
    if (__mapKeySet.isEmpty()) {
      return
    }
    if (_map.size > 999) {
      recursiveFetchArrayMap(_map, true) { _tmpMap ->
        __fetchRelationshipadaptiveTaskPromptsAscomExampleDataLocalAdaptiveTaskPromptEntity(_connection,
            _tmpMap)
      }
      return
    }
    val _stringBuilder: StringBuilder = StringBuilder()
    _stringBuilder.append("SELECT `taskId`,`stage`,`cycleNumber`,`promptIndex`,`promptId`,`skillId`,`titleDe`,`contextDe`,`instructionDe`,`targetObjectiveDe`,`sourceResourceTitle`,`sourceResourceUrl`,`sourceResourceAccessNote`,`createdAt` FROM `adaptive_task_prompts` WHERE `taskId` IN (")
    val _inputSize: Int = __mapKeySet.size
    appendPlaceholders(_stringBuilder, _inputSize)
    _stringBuilder.append(")")
    val _sql: String = _stringBuilder.toString()
    val _stmt: SQLiteStatement = _connection.prepare(_sql)
    var _argIndex: Int = 1
    for (_item: String in __mapKeySet) {
      _stmt.bindText(_argIndex, _item)
      _argIndex++
    }
    try {
      val _itemKeyIndex: Int = getColumnIndex(_stmt, "taskId")
      if (_itemKeyIndex == -1) {
        return
      }
      val _columnIndexOfTaskId: Int = 0
      val _columnIndexOfStage: Int = 1
      val _columnIndexOfCycleNumber: Int = 2
      val _columnIndexOfPromptIndex: Int = 3
      val _columnIndexOfPromptId: Int = 4
      val _columnIndexOfSkillId: Int = 5
      val _columnIndexOfTitleDe: Int = 6
      val _columnIndexOfContextDe: Int = 7
      val _columnIndexOfInstructionDe: Int = 8
      val _columnIndexOfTargetObjectiveDe: Int = 9
      val _columnIndexOfSourceResourceTitle: Int = 10
      val _columnIndexOfSourceResourceUrl: Int = 11
      val _columnIndexOfSourceResourceAccessNote: Int = 12
      val _columnIndexOfCreatedAt: Int = 13
      while (_stmt.step()) {
        val _tmpKey: String
        _tmpKey = _stmt.getText(_itemKeyIndex)
        val _tmpRelation: MutableList<AdaptiveTaskPromptEntity>? = _map.get(_tmpKey)
        if (_tmpRelation != null) {
          val _item_1: AdaptiveTaskPromptEntity
          val _tmpTaskId: String
          _tmpTaskId = _stmt.getText(_columnIndexOfTaskId)
          val _tmpStage: String
          _tmpStage = _stmt.getText(_columnIndexOfStage)
          val _tmpCycleNumber: Int
          _tmpCycleNumber = _stmt.getLong(_columnIndexOfCycleNumber).toInt()
          val _tmpPromptIndex: Int
          _tmpPromptIndex = _stmt.getLong(_columnIndexOfPromptIndex).toInt()
          val _tmpPromptId: String
          _tmpPromptId = _stmt.getText(_columnIndexOfPromptId)
          val _tmpSkillId: String
          _tmpSkillId = _stmt.getText(_columnIndexOfSkillId)
          val _tmpTitleDe: String
          _tmpTitleDe = _stmt.getText(_columnIndexOfTitleDe)
          val _tmpContextDe: String
          _tmpContextDe = _stmt.getText(_columnIndexOfContextDe)
          val _tmpInstructionDe: String
          _tmpInstructionDe = _stmt.getText(_columnIndexOfInstructionDe)
          val _tmpTargetObjectiveDe: String
          _tmpTargetObjectiveDe = _stmt.getText(_columnIndexOfTargetObjectiveDe)
          val _tmpSourceResourceTitle: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceTitle)) {
            _tmpSourceResourceTitle = null
          } else {
            _tmpSourceResourceTitle = _stmt.getText(_columnIndexOfSourceResourceTitle)
          }
          val _tmpSourceResourceUrl: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceUrl)) {
            _tmpSourceResourceUrl = null
          } else {
            _tmpSourceResourceUrl = _stmt.getText(_columnIndexOfSourceResourceUrl)
          }
          val _tmpSourceResourceAccessNote: String?
          if (_stmt.isNull(_columnIndexOfSourceResourceAccessNote)) {
            _tmpSourceResourceAccessNote = null
          } else {
            _tmpSourceResourceAccessNote = _stmt.getText(_columnIndexOfSourceResourceAccessNote)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item_1 =
              AdaptiveTaskPromptEntity(_tmpTaskId,_tmpStage,_tmpCycleNumber,_tmpPromptIndex,_tmpPromptId,_tmpSkillId,_tmpTitleDe,_tmpContextDe,_tmpInstructionDe,_tmpTargetObjectiveDe,_tmpSourceResourceTitle,_tmpSourceResourceUrl,_tmpSourceResourceAccessNote,_tmpCreatedAt)
          _tmpRelation.add(_item_1)
        }
      }
    } finally {
      _stmt.close()
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
