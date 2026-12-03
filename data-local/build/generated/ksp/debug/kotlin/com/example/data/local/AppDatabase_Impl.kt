package com.example.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AppDatabase_Impl : AppDatabase() {
  private val _diagnosticDao: Lazy<DiagnosticDao> = lazy {
    DiagnosticDao_Impl(this)
  }

  private val _authenticLessonDao: Lazy<AuthenticLessonDao> = lazy {
    AuthenticLessonDao_Impl(this)
  }

  private val _savedVocabularyDao: Lazy<SavedVocabularyDao> = lazy {
    SavedVocabularyDao_Impl(this)
  }

  private val _cachedArticleDao: Lazy<CachedArticleDao> = lazy {
    CachedArticleDao_Impl(this)
  }

  private val _contentAssetDao: Lazy<ContentAssetDao> = lazy {
    ContentAssetDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(26,
        "130b6d11536ec18836cc14b5f4d4147c", "4572e191b6dce85c4062d068bc25539b") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `pillar_mastery` (`pillarId` TEXT NOT NULL, `masteryScore` REAL NOT NULL, `confidenceSigma` REAL NOT NULL, `targetDifficultyTier` INTEGER NOT NULL, `attemptsCount` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `recentStreak` INTEGER NOT NULL, `visualSlidesCompleted` INTEGER NOT NULL, `lastPracticedAt` INTEGER NOT NULL, `activityCompletionCount` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`pillarId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `error_patterns` (`archetypeId` TEXT NOT NULL, `errorCount` INTEGER NOT NULL, `remediationCount` INTEGER NOT NULL, `lastTriggeredAt` INTEGER NOT NULL, PRIMARY KEY(`archetypeId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `srs_card_state` (`cardId` TEXT NOT NULL, `stabilityDays` REAL NOT NULL, `difficulty` REAL NOT NULL, `repetitions` INTEGER NOT NULL, `lapses` INTEGER NOT NULL, `nextReviewAt` INTEGER NOT NULL, `lastQuality` INTEGER NOT NULL, `lastReviewedAt` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`cardId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_srs_card_state_nextReviewAt` ON `srs_card_state` (`nextReviewAt`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `diagnostic_session_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `pillarId` TEXT NOT NULL, `difficulty` INTEGER NOT NULL, `isCorrect` INTEGER NOT NULL, `responseTimeMs` INTEGER NOT NULL, `archetypeId` TEXT NOT NULL)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_diagnostic_session_logs_timestamp` ON `diagnostic_session_logs` (`timestamp`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `controller_config` (`id` INTEGER NOT NULL, `strategyModeId` TEXT NOT NULL, `dailyGoalMinutes` INTEGER NOT NULL, `minutesToday` INTEGER NOT NULL, `streakDays` INTEGER NOT NULL, `totalXp` INTEGER NOT NULL, `lastActiveEpochDay` INTEGER NOT NULL, `diagnosticCalibrated` INTEGER NOT NULL, `selectedContextTrackId` TEXT NOT NULL, `repairRequestSessions` INTEGER NOT NULL, `recoverySessions` INTEGER NOT NULL, `repairStuckSessions` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `mistake_ledger` (`mistakeKey` TEXT NOT NULL, `sourceItemId` TEXT NOT NULL, `pillarId` TEXT NOT NULL, `archetypeId` TEXT NOT NULL, `contextSnippet` TEXT NOT NULL, `wrongChoice` TEXT NOT NULL, `correctForm` TEXT NOT NULL, `explanationDe` TEXT NOT NULL, `occurrences` INTEGER NOT NULL, `remediationPasses` INTEGER NOT NULL, `isResolved` INTEGER NOT NULL, `lastSeenAt` INTEGER NOT NULL, PRIMARY KEY(`mistakeKey`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `pruned_content` (`contentId` TEXT NOT NULL, `contentType` TEXT NOT NULL, `pillarId` TEXT NOT NULL, `titleLabel` TEXT NOT NULL, `reason` TEXT NOT NULL, `minutesSaved` INTEGER NOT NULL, `prunedAt` INTEGER NOT NULL, PRIMARY KEY(`contentId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `ai_generated_slides` (`id` TEXT NOT NULL, `pillarId` TEXT NOT NULL, `headline` TEXT NOT NULL, `subheadline` TEXT NOT NULL, `diagramTypeName` TEXT NOT NULL, `formulaBefore` TEXT NOT NULL, `formulaAfter` TEXT NOT NULL, `highlightRule` TEXT NOT NULL, `keyInsight` TEXT NOT NULL, `microExampleDe` TEXT NOT NULL, `microExampleGloss` TEXT NOT NULL, `commonTrap` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `ai_generated_vocab` (`id` TEXT NOT NULL, `pillarId` TEXT NOT NULL, `expression` TEXT NOT NULL, `grammarTag` TEXT NOT NULL, `register` TEXT NOT NULL, `meaningEn` TEXT NOT NULL, `exampleDe` TEXT NOT NULL, `trapWarning` TEXT NOT NULL, `visualHint` TEXT NOT NULL, `diagramTypeName` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `ai_generated_quiz` (`id` TEXT NOT NULL, `pillarId` TEXT NOT NULL, `difficulty` INTEGER NOT NULL, `archetypeId` TEXT NOT NULL, `promptDe` TEXT NOT NULL, `contextSnippet` TEXT NOT NULL, `option0` TEXT NOT NULL, `option1` TEXT NOT NULL, `option2` TEXT NOT NULL, `option3` TEXT NOT NULL, `correctIndex` INTEGER NOT NULL, `explanationDe` TEXT NOT NULL, `explanationEn` TEXT NOT NULL, `trapNote` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `remediationTaskId` TEXT, `remediationStage` TEXT, `remediationCycle` INTEGER, `assessedSkillId` TEXT, `sourceResourceTitle` TEXT, `sourceResourceUrl` TEXT, `generatedContentKey` TEXT, `sourceResourceAccessNote` TEXT, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `repo_unit_progress` (`unitId` TEXT NOT NULL, `masteryScore` REAL NOT NULL, `visualDone` INTEGER NOT NULL, `puzzleDone` INTEGER NOT NULL, `bookDone` INTEGER NOT NULL, `situationDone` INTEGER NOT NULL, `lastPracticedAt` INTEGER NOT NULL, PRIMARY KEY(`unitId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `assessment_results` (`assessmentId` TEXT NOT NULL, `assessmentType` TEXT NOT NULL, `pillarId` TEXT, `scorePercent` INTEGER NOT NULL, `durationMs` INTEGER, `structuredPayload` TEXT NOT NULL, `modelVersion` TEXT NOT NULL, `provenance` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `rubricVersion` TEXT NOT NULL, PRIMARY KEY(`assessmentId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_assessment_results_assessmentType` ON `assessment_results` (`assessmentType`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `speaking_benchmark_ratings` (`recordingId` TEXT NOT NULL, `transcript` TEXT NOT NULL, `promptId` TEXT NOT NULL, `humanRaterId` TEXT NOT NULL, `fluencyRating` INTEGER NOT NULL, `pronunciationRating` INTEGER NOT NULL, `interactionRating` INTEGER NOT NULL, `notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`recordingId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `adaptive_learning_tasks` (`taskId` TEXT NOT NULL, `planId` TEXT NOT NULL, `skillId` TEXT NOT NULL, `targetPillarId` TEXT NOT NULL, `evidenceCount` INTEGER NOT NULL, `evidenceSummaryDe` TEXT NOT NULL, `objectiveDe` TEXT NOT NULL, `scaffoldingLevel` INTEGER NOT NULL, `taskConstraintDe` TEXT NOT NULL, `successCriteriaDe` TEXT NOT NULL, `minimumScorePercent` INTEGER NOT NULL, `maxAttempts` INTEGER NOT NULL, `retryRuleDe` TEXT NOT NULL, `delayedTransferTaskDe` TEXT NOT NULL, `transferDelayHours` INTEGER NOT NULL, `interventionType` TEXT NOT NULL, `stage` TEXT NOT NULL, `cycleNumber` INTEGER NOT NULL, `attemptedCount` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `dueAt` INTEGER NOT NULL, `status` TEXT NOT NULL, `sourceResourceTitle` TEXT, `sourceResourceUrl` TEXT, `sourceResourceSummary` TEXT, `sourceResourceAccessNote` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_adaptive_learning_tasks_status_dueAt` ON `adaptive_learning_tasks` (`status`, `dueAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_adaptive_learning_tasks_skillId_status` ON `adaptive_learning_tasks` (`skillId`, `status`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `adaptive_task_evidence` (`taskId` TEXT NOT NULL, `stage` TEXT NOT NULL, `cycleNumber` INTEGER NOT NULL, `itemId` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, `scorePercent` INTEGER, `observedAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`, `stage`, `cycleNumber`, `itemId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_adaptive_task_evidence_taskId_stage_cycleNumber` ON `adaptive_task_evidence` (`taskId`, `stage`, `cycleNumber`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `adaptive_task_prompts` (`taskId` TEXT NOT NULL, `stage` TEXT NOT NULL, `cycleNumber` INTEGER NOT NULL, `promptIndex` INTEGER NOT NULL, `promptId` TEXT NOT NULL, `skillId` TEXT NOT NULL, `titleDe` TEXT NOT NULL, `contextDe` TEXT NOT NULL, `instructionDe` TEXT NOT NULL, `targetObjectiveDe` TEXT NOT NULL, `sourceResourceTitle` TEXT, `sourceResourceUrl` TEXT, `sourceResourceAccessNote` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`, `stage`, `cycleNumber`, `promptIndex`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_adaptive_task_prompts_taskId_stage_cycleNumber` ON `adaptive_task_prompts` (`taskId`, `stage`, `cycleNumber`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `learning_observations` (`observationId` TEXT NOT NULL, `sessionId` TEXT, `taskType` TEXT NOT NULL, `itemVersion` TEXT NOT NULL, `pillarId` TEXT, `scorePercent` INTEGER, `dimensionsJson` TEXT NOT NULL, `rawEvidenceJson` TEXT NOT NULL, `evaluatorVersion` TEXT NOT NULL, `confidence` REAL NOT NULL, `isValid` INTEGER NOT NULL, `validityReason` TEXT, `promptId` TEXT, `recordingUri` TEXT, `createdAt` INTEGER NOT NULL, `skillId` TEXT, PRIMARY KEY(`observationId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_observations_taskType_itemVersion_createdAt` ON `learning_observations` (`taskType`, `itemVersion`, `createdAt`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `speaking_recordings` (`recordingId` TEXT NOT NULL, `promptId` TEXT NOT NULL, `taskType` TEXT NOT NULL, `audioUri` TEXT, `transcript` TEXT NOT NULL, `assessmentObservationId` TEXT, `evaluatorVersion` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`recordingId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_speaking_recordings_promptId` ON `speaking_recordings` (`promptId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `generated_content_versions` (`versionId` TEXT NOT NULL, `contentKey` TEXT NOT NULL, `versionNumber` INTEGER NOT NULL, `contentType` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `modelVersion` TEXT NOT NULL, `promptVersion` TEXT NOT NULL, `sourceResourceTitle` TEXT, `sourceResourceUrl` TEXT, `qualityStatus` TEXT NOT NULL, `qualityDetails` TEXT NOT NULL, `isActive` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`versionId`))")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_generated_content_versions_contentKey_versionNumber` ON `generated_content_versions` (`contentKey`, `versionNumber`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_generated_content_versions_contentKey_createdAt` ON `generated_content_versions` (`contentKey`, `createdAt`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `daily_activity` (`epochDay` INTEGER NOT NULL, `activityCount` INTEGER NOT NULL, `lastActivityAt` INTEGER NOT NULL, PRIMARY KEY(`epochDay`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `mastery_events` (`eventId` TEXT NOT NULL, `eventType` TEXT NOT NULL, `observationId` TEXT, `skillId` TEXT, `pillarId` TEXT, `scorePercent` INTEGER, `assisted` INTEGER NOT NULL, `masteryBefore` REAL, `masteryAfter` REAL, `sigmaBefore` REAL, `sigmaAfter` REAL, `occurredAt` INTEGER NOT NULL, PRIMARY KEY(`eventId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_mastery_events_occurredAt` ON `mastery_events` (`occurredAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_mastery_events_eventType_occurredAt` ON `mastery_events` (`eventType`, `occurredAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_mastery_events_observationId` ON `mastery_events` (`observationId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `content_gate_results` (`resultId` TEXT NOT NULL, `contentKey` TEXT NOT NULL, `versionNumber` INTEGER NOT NULL, `qualityStatus` TEXT NOT NULL, `checksJson` TEXT NOT NULL, `evaluatorVersion` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`resultId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_content_gate_results_contentKey_createdAt` ON `content_gate_results` (`contentKey`, `createdAt`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `controller_decision_records` (`decisionId` TEXT NOT NULL, `decisionType` TEXT NOT NULL, `selectedAction` TEXT NOT NULL, `rationale` TEXT NOT NULL, `evidenceObservationIdsJson` TEXT NOT NULL, `controllerVersion` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `confidence` REAL NOT NULL, `metadataJson` TEXT NOT NULL, PRIMARY KEY(`decisionId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_controller_decision_records_decisionType_createdAt` ON `controller_decision_records` (`decisionType`, `createdAt`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `reading_mission_steps` (`taskId` TEXT NOT NULL, `stepNumber` INTEGER NOT NULL, `stepId` TEXT NOT NULL, `instruction` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`taskId`, `stepNumber`))")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_reading_mission_steps_taskId_stepNumber` ON `reading_mission_steps` (`taskId`, `stepNumber`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `offline_assessment_queue` (`queueId` TEXT NOT NULL, `taskId` TEXT NOT NULL, `stage` TEXT NOT NULL, `cycleNumber` INTEGER NOT NULL, `promptId` TEXT NOT NULL, `response` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `attemptsCount` INTEGER NOT NULL, PRIMARY KEY(`queueId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_offline_assessment_queue_createdAt` ON `offline_assessment_queue` (`createdAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_offline_assessment_queue_taskId_stage_cycleNumber` ON `offline_assessment_queue` (`taskId`, `stage`, `cycleNumber`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `writing_submissions` (`submissionId` TEXT NOT NULL, `promptId` TEXT NOT NULL, `writingType` TEXT NOT NULL, `draftText` TEXT NOT NULL, `feedbackJson` TEXT NOT NULL, `rewrittenText` TEXT, `scorePercent` INTEGER NOT NULL, `attemptNumber` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`submissionId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_writing_submissions_promptId` ON `writing_submissions` (`promptId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `authentic_lessons` (`lessonId` TEXT NOT NULL, `resourceId` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `learnerFingerprint` TEXT NOT NULL, `sourceTitle` TEXT NOT NULL, `sourceUrl` TEXT NOT NULL, `provenance` TEXT NOT NULL, `generationState` TEXT NOT NULL, `generationError` TEXT, `validatedPayloadJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_authentic_lessons_epochDay` ON `authentic_lessons` (`epochDay`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `authentic_lesson_stages` (`stageId` TEXT NOT NULL, `lessonId` TEXT NOT NULL, `ordinal` INTEGER NOT NULL, `skillId` TEXT NOT NULL, `estimatedMinutes` INTEGER NOT NULL, `status` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `evidenceObservationId` TEXT, `completedAt` INTEGER, PRIMARY KEY(`stageId`), FOREIGN KEY(`lessonId`) REFERENCES `authentic_lessons`(`lessonId`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_authentic_lesson_stages_lessonId_ordinal` ON `authentic_lesson_stages` (`lessonId`, `ordinal`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `saved_word_senses` (`id` TEXT NOT NULL, `senseKey` TEXT NOT NULL, `word` TEXT NOT NULL, `lemma` TEXT NOT NULL, `meaningDe` TEXT NOT NULL, `translation` TEXT NOT NULL, `targetLanguage` TEXT NOT NULL, `registerDe` TEXT NOT NULL, `exampleDe` TEXT NOT NULL, `contextSentence` TEXT NOT NULL, `sourceTitle` TEXT NOT NULL, `sourceUrl` TEXT, `provenance` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_word_senses_senseKey` ON `saved_word_senses` (`senseKey`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `cached_article_bodies` (`url` TEXT NOT NULL, `title` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `body` TEXT NOT NULL, `noticeDe` TEXT NOT NULL, `imageUrl` TEXT, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`url`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `story_arc_progress` (`contextTrack` TEXT NOT NULL, `arcTitleDe` TEXT NOT NULL, `recurringCharacterDe` TEXT NOT NULL, `completedScenarioIds` TEXT NOT NULL, `lastBeatAt` INTEGER NOT NULL, PRIMARY KEY(`contextTrack`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `content_assets` (`sourceUrl` TEXT NOT NULL, `assetId` TEXT NOT NULL, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `stage` TEXT NOT NULL, `extractionJson` TEXT NOT NULL, `objectivesJson` TEXT NOT NULL, `tasksJson` TEXT NOT NULL, `validationJson` TEXT NOT NULL, `qualityScore` INTEGER NOT NULL, `qualityState` TEXT NOT NULL, `usageCount` INTEGER NOT NULL, `lastUsedAt` INTEGER NOT NULL, `discoveredAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`sourceUrl`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_content_assets_stage` ON `content_assets` (`stage`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_content_assets_lastUsedAt` ON `content_assets` (`lastUsedAt`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `content_asset_usages` (`usageId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `assetId` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `sessionKind` TEXT NOT NULL, `usedAt` INTEGER NOT NULL)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_content_asset_usages_assetId` ON `content_asset_usages` (`assetId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_content_asset_usages_epochDay` ON `content_asset_usages` (`epochDay`)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_content_asset_usages_assetId_epochDay` ON `content_asset_usages` (`assetId`, `epochDay`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `discussion_turns` (`topicId` TEXT NOT NULL, `turnIndex` INTEGER NOT NULL, `perspectiveId` TEXT, `replyText` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL, PRIMARY KEY(`topicId`, `turnIndex`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_discussion_turns_topicId` ON `discussion_turns` (`topicId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '130b6d11536ec18836cc14b5f4d4147c')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `pillar_mastery`")
        connection.execSQL("DROP TABLE IF EXISTS `error_patterns`")
        connection.execSQL("DROP TABLE IF EXISTS `srs_card_state`")
        connection.execSQL("DROP TABLE IF EXISTS `diagnostic_session_logs`")
        connection.execSQL("DROP TABLE IF EXISTS `controller_config`")
        connection.execSQL("DROP TABLE IF EXISTS `mistake_ledger`")
        connection.execSQL("DROP TABLE IF EXISTS `pruned_content`")
        connection.execSQL("DROP TABLE IF EXISTS `ai_generated_slides`")
        connection.execSQL("DROP TABLE IF EXISTS `ai_generated_vocab`")
        connection.execSQL("DROP TABLE IF EXISTS `ai_generated_quiz`")
        connection.execSQL("DROP TABLE IF EXISTS `repo_unit_progress`")
        connection.execSQL("DROP TABLE IF EXISTS `assessment_results`")
        connection.execSQL("DROP TABLE IF EXISTS `speaking_benchmark_ratings`")
        connection.execSQL("DROP TABLE IF EXISTS `adaptive_learning_tasks`")
        connection.execSQL("DROP TABLE IF EXISTS `adaptive_task_evidence`")
        connection.execSQL("DROP TABLE IF EXISTS `adaptive_task_prompts`")
        connection.execSQL("DROP TABLE IF EXISTS `learning_observations`")
        connection.execSQL("DROP TABLE IF EXISTS `speaking_recordings`")
        connection.execSQL("DROP TABLE IF EXISTS `generated_content_versions`")
        connection.execSQL("DROP TABLE IF EXISTS `daily_activity`")
        connection.execSQL("DROP TABLE IF EXISTS `mastery_events`")
        connection.execSQL("DROP TABLE IF EXISTS `content_gate_results`")
        connection.execSQL("DROP TABLE IF EXISTS `controller_decision_records`")
        connection.execSQL("DROP TABLE IF EXISTS `reading_mission_steps`")
        connection.execSQL("DROP TABLE IF EXISTS `offline_assessment_queue`")
        connection.execSQL("DROP TABLE IF EXISTS `writing_submissions`")
        connection.execSQL("DROP TABLE IF EXISTS `authentic_lessons`")
        connection.execSQL("DROP TABLE IF EXISTS `authentic_lesson_stages`")
        connection.execSQL("DROP TABLE IF EXISTS `saved_word_senses`")
        connection.execSQL("DROP TABLE IF EXISTS `cached_article_bodies`")
        connection.execSQL("DROP TABLE IF EXISTS `story_arc_progress`")
        connection.execSQL("DROP TABLE IF EXISTS `content_assets`")
        connection.execSQL("DROP TABLE IF EXISTS `content_asset_usages`")
        connection.execSQL("DROP TABLE IF EXISTS `discussion_turns`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection):
          RoomOpenDelegate.ValidationResult {
        val _columnsPillarMastery: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPillarMastery.put("pillarId", TableInfo.Column("pillarId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("masteryScore", TableInfo.Column("masteryScore", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("confidenceSigma", TableInfo.Column("confidenceSigma", "REAL",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("targetDifficultyTier", TableInfo.Column("targetDifficultyTier",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("attemptsCount", TableInfo.Column("attemptsCount", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("correctCount", TableInfo.Column("correctCount", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("recentStreak", TableInfo.Column("recentStreak", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("visualSlidesCompleted", TableInfo.Column("visualSlidesCompleted",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("lastPracticedAt", TableInfo.Column("lastPracticedAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPillarMastery.put("activityCompletionCount",
            TableInfo.Column("activityCompletionCount", "INTEGER", true, 0, "0",
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPillarMastery: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPillarMastery: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoPillarMastery: TableInfo = TableInfo("pillar_mastery", _columnsPillarMastery,
            _foreignKeysPillarMastery, _indicesPillarMastery)
        val _existingPillarMastery: TableInfo = read(connection, "pillar_mastery")
        if (!_infoPillarMastery.equals(_existingPillarMastery)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |pillar_mastery(com.example.data.local.PillarMasteryEntity).
              | Expected:
              |""".trimMargin() + _infoPillarMastery + """
              |
              | Found:
              |""".trimMargin() + _existingPillarMastery)
        }
        val _columnsErrorPatterns: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsErrorPatterns.put("archetypeId", TableInfo.Column("archetypeId", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsErrorPatterns.put("errorCount", TableInfo.Column("errorCount", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsErrorPatterns.put("remediationCount", TableInfo.Column("remediationCount",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsErrorPatterns.put("lastTriggeredAt", TableInfo.Column("lastTriggeredAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysErrorPatterns: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesErrorPatterns: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoErrorPatterns: TableInfo = TableInfo("error_patterns", _columnsErrorPatterns,
            _foreignKeysErrorPatterns, _indicesErrorPatterns)
        val _existingErrorPatterns: TableInfo = read(connection, "error_patterns")
        if (!_infoErrorPatterns.equals(_existingErrorPatterns)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |error_patterns(com.example.data.local.ErrorPatternEntity).
              | Expected:
              |""".trimMargin() + _infoErrorPatterns + """
              |
              | Found:
              |""".trimMargin() + _existingErrorPatterns)
        }
        val _columnsSrsCardState: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSrsCardState.put("cardId", TableInfo.Column("cardId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSrsCardState.put("stabilityDays", TableInfo.Column("stabilityDays", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSrsCardState.put("difficulty", TableInfo.Column("difficulty", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSrsCardState.put("repetitions", TableInfo.Column("repetitions", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSrsCardState.put("lapses", TableInfo.Column("lapses", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSrsCardState.put("nextReviewAt", TableInfo.Column("nextReviewAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSrsCardState.put("lastQuality", TableInfo.Column("lastQuality", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSrsCardState.put("lastReviewedAt", TableInfo.Column("lastReviewedAt", "INTEGER",
            true, 0, "0", TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSrsCardState: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSrsCardState: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesSrsCardState.add(TableInfo.Index("index_srs_card_state_nextReviewAt", false,
            listOf("nextReviewAt"), listOf("ASC")))
        val _infoSrsCardState: TableInfo = TableInfo("srs_card_state", _columnsSrsCardState,
            _foreignKeysSrsCardState, _indicesSrsCardState)
        val _existingSrsCardState: TableInfo = read(connection, "srs_card_state")
        if (!_infoSrsCardState.equals(_existingSrsCardState)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |srs_card_state(com.example.data.local.SrsCardStateEntity).
              | Expected:
              |""".trimMargin() + _infoSrsCardState + """
              |
              | Found:
              |""".trimMargin() + _existingSrsCardState)
        }
        val _columnsDiagnosticSessionLogs: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDiagnosticSessionLogs.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDiagnosticSessionLogs.put("timestamp", TableInfo.Column("timestamp", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiagnosticSessionLogs.put("pillarId", TableInfo.Column("pillarId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiagnosticSessionLogs.put("difficulty", TableInfo.Column("difficulty", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiagnosticSessionLogs.put("isCorrect", TableInfo.Column("isCorrect", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiagnosticSessionLogs.put("responseTimeMs", TableInfo.Column("responseTimeMs",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiagnosticSessionLogs.put("archetypeId", TableInfo.Column("archetypeId", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDiagnosticSessionLogs: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDiagnosticSessionLogs: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesDiagnosticSessionLogs.add(TableInfo.Index("index_diagnostic_session_logs_timestamp",
            false, listOf("timestamp"), listOf("ASC")))
        val _infoDiagnosticSessionLogs: TableInfo = TableInfo("diagnostic_session_logs",
            _columnsDiagnosticSessionLogs, _foreignKeysDiagnosticSessionLogs,
            _indicesDiagnosticSessionLogs)
        val _existingDiagnosticSessionLogs: TableInfo = read(connection, "diagnostic_session_logs")
        if (!_infoDiagnosticSessionLogs.equals(_existingDiagnosticSessionLogs)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |diagnostic_session_logs(com.example.data.local.DiagnosticSessionLogEntity).
              | Expected:
              |""".trimMargin() + _infoDiagnosticSessionLogs + """
              |
              | Found:
              |""".trimMargin() + _existingDiagnosticSessionLogs)
        }
        val _columnsControllerConfig: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsControllerConfig.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("strategyModeId", TableInfo.Column("strategyModeId", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("dailyGoalMinutes", TableInfo.Column("dailyGoalMinutes",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("minutesToday", TableInfo.Column("minutesToday", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("streakDays", TableInfo.Column("streakDays", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("totalXp", TableInfo.Column("totalXp", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("lastActiveEpochDay", TableInfo.Column("lastActiveEpochDay",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("diagnosticCalibrated",
            TableInfo.Column("diagnosticCalibrated", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("selectedContextTrackId",
            TableInfo.Column("selectedContextTrackId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("repairRequestSessions",
            TableInfo.Column("repairRequestSessions", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("recoverySessions", TableInfo.Column("recoverySessions",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerConfig.put("repairStuckSessions", TableInfo.Column("repairStuckSessions",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysControllerConfig: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesControllerConfig: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoControllerConfig: TableInfo = TableInfo("controller_config",
            _columnsControllerConfig, _foreignKeysControllerConfig, _indicesControllerConfig)
        val _existingControllerConfig: TableInfo = read(connection, "controller_config")
        if (!_infoControllerConfig.equals(_existingControllerConfig)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |controller_config(com.example.data.local.ControllerConfigEntity).
              | Expected:
              |""".trimMargin() + _infoControllerConfig + """
              |
              | Found:
              |""".trimMargin() + _existingControllerConfig)
        }
        val _columnsMistakeLedger: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsMistakeLedger.put("mistakeKey", TableInfo.Column("mistakeKey", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("sourceItemId", TableInfo.Column("sourceItemId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("pillarId", TableInfo.Column("pillarId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("archetypeId", TableInfo.Column("archetypeId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("contextSnippet", TableInfo.Column("contextSnippet", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("wrongChoice", TableInfo.Column("wrongChoice", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("correctForm", TableInfo.Column("correctForm", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("explanationDe", TableInfo.Column("explanationDe", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("occurrences", TableInfo.Column("occurrences", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("remediationPasses", TableInfo.Column("remediationPasses",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("isResolved", TableInfo.Column("isResolved", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMistakeLedger.put("lastSeenAt", TableInfo.Column("lastSeenAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysMistakeLedger: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesMistakeLedger: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoMistakeLedger: TableInfo = TableInfo("mistake_ledger", _columnsMistakeLedger,
            _foreignKeysMistakeLedger, _indicesMistakeLedger)
        val _existingMistakeLedger: TableInfo = read(connection, "mistake_ledger")
        if (!_infoMistakeLedger.equals(_existingMistakeLedger)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |mistake_ledger(com.example.data.local.MistakeLedgerEntity).
              | Expected:
              |""".trimMargin() + _infoMistakeLedger + """
              |
              | Found:
              |""".trimMargin() + _existingMistakeLedger)
        }
        val _columnsPrunedContent: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPrunedContent.put("contentId", TableInfo.Column("contentId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPrunedContent.put("contentType", TableInfo.Column("contentType", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPrunedContent.put("pillarId", TableInfo.Column("pillarId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPrunedContent.put("titleLabel", TableInfo.Column("titleLabel", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPrunedContent.put("reason", TableInfo.Column("reason", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsPrunedContent.put("minutesSaved", TableInfo.Column("minutesSaved", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPrunedContent.put("prunedAt", TableInfo.Column("prunedAt", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPrunedContent: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPrunedContent: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoPrunedContent: TableInfo = TableInfo("pruned_content", _columnsPrunedContent,
            _foreignKeysPrunedContent, _indicesPrunedContent)
        val _existingPrunedContent: TableInfo = read(connection, "pruned_content")
        if (!_infoPrunedContent.equals(_existingPrunedContent)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |pruned_content(com.example.data.local.PrunedContentEntity).
              | Expected:
              |""".trimMargin() + _infoPrunedContent + """
              |
              | Found:
              |""".trimMargin() + _existingPrunedContent)
        }
        val _columnsAiGeneratedSlides: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAiGeneratedSlides.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("pillarId", TableInfo.Column("pillarId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("headline", TableInfo.Column("headline", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("subheadline", TableInfo.Column("subheadline", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("diagramTypeName", TableInfo.Column("diagramTypeName", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("formulaBefore", TableInfo.Column("formulaBefore", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("formulaAfter", TableInfo.Column("formulaAfter", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("highlightRule", TableInfo.Column("highlightRule", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("keyInsight", TableInfo.Column("keyInsight", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("microExampleDe", TableInfo.Column("microExampleDe", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("microExampleGloss", TableInfo.Column("microExampleGloss",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("commonTrap", TableInfo.Column("commonTrap", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedSlides.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAiGeneratedSlides: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAiGeneratedSlides: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAiGeneratedSlides: TableInfo = TableInfo("ai_generated_slides",
            _columnsAiGeneratedSlides, _foreignKeysAiGeneratedSlides, _indicesAiGeneratedSlides)
        val _existingAiGeneratedSlides: TableInfo = read(connection, "ai_generated_slides")
        if (!_infoAiGeneratedSlides.equals(_existingAiGeneratedSlides)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |ai_generated_slides(com.example.data.local.AiGeneratedSlideEntity).
              | Expected:
              |""".trimMargin() + _infoAiGeneratedSlides + """
              |
              | Found:
              |""".trimMargin() + _existingAiGeneratedSlides)
        }
        val _columnsAiGeneratedVocab: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAiGeneratedVocab.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("pillarId", TableInfo.Column("pillarId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("expression", TableInfo.Column("expression", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("grammarTag", TableInfo.Column("grammarTag", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("register", TableInfo.Column("register", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("meaningEn", TableInfo.Column("meaningEn", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("exampleDe", TableInfo.Column("exampleDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("trapWarning", TableInfo.Column("trapWarning", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("visualHint", TableInfo.Column("visualHint", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("diagramTypeName", TableInfo.Column("diagramTypeName", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedVocab.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAiGeneratedVocab: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAiGeneratedVocab: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAiGeneratedVocab: TableInfo = TableInfo("ai_generated_vocab",
            _columnsAiGeneratedVocab, _foreignKeysAiGeneratedVocab, _indicesAiGeneratedVocab)
        val _existingAiGeneratedVocab: TableInfo = read(connection, "ai_generated_vocab")
        if (!_infoAiGeneratedVocab.equals(_existingAiGeneratedVocab)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |ai_generated_vocab(com.example.data.local.AiGeneratedVocabEntity).
              | Expected:
              |""".trimMargin() + _infoAiGeneratedVocab + """
              |
              | Found:
              |""".trimMargin() + _existingAiGeneratedVocab)
        }
        val _columnsAiGeneratedQuiz: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAiGeneratedQuiz.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("pillarId", TableInfo.Column("pillarId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("difficulty", TableInfo.Column("difficulty", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("archetypeId", TableInfo.Column("archetypeId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("promptDe", TableInfo.Column("promptDe", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("contextSnippet", TableInfo.Column("contextSnippet", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("option0", TableInfo.Column("option0", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("option1", TableInfo.Column("option1", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("option2", TableInfo.Column("option2", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("option3", TableInfo.Column("option3", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("correctIndex", TableInfo.Column("correctIndex", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("explanationDe", TableInfo.Column("explanationDe", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("explanationEn", TableInfo.Column("explanationEn", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("trapNote", TableInfo.Column("trapNote", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("remediationTaskId", TableInfo.Column("remediationTaskId",
            "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("remediationStage", TableInfo.Column("remediationStage", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("remediationCycle", TableInfo.Column("remediationCycle",
            "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("assessedSkillId", TableInfo.Column("assessedSkillId", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("sourceResourceTitle", TableInfo.Column("sourceResourceTitle",
            "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("sourceResourceUrl", TableInfo.Column("sourceResourceUrl",
            "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("generatedContentKey", TableInfo.Column("generatedContentKey",
            "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAiGeneratedQuiz.put("sourceResourceAccessNote",
            TableInfo.Column("sourceResourceAccessNote", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAiGeneratedQuiz: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAiGeneratedQuiz: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAiGeneratedQuiz: TableInfo = TableInfo("ai_generated_quiz",
            _columnsAiGeneratedQuiz, _foreignKeysAiGeneratedQuiz, _indicesAiGeneratedQuiz)
        val _existingAiGeneratedQuiz: TableInfo = read(connection, "ai_generated_quiz")
        if (!_infoAiGeneratedQuiz.equals(_existingAiGeneratedQuiz)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |ai_generated_quiz(com.example.data.local.AiGeneratedQuizEntity).
              | Expected:
              |""".trimMargin() + _infoAiGeneratedQuiz + """
              |
              | Found:
              |""".trimMargin() + _existingAiGeneratedQuiz)
        }
        val _columnsRepoUnitProgress: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsRepoUnitProgress.put("unitId", TableInfo.Column("unitId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsRepoUnitProgress.put("masteryScore", TableInfo.Column("masteryScore", "REAL", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsRepoUnitProgress.put("visualDone", TableInfo.Column("visualDone", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsRepoUnitProgress.put("puzzleDone", TableInfo.Column("puzzleDone", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsRepoUnitProgress.put("bookDone", TableInfo.Column("bookDone", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsRepoUnitProgress.put("situationDone", TableInfo.Column("situationDone", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsRepoUnitProgress.put("lastPracticedAt", TableInfo.Column("lastPracticedAt",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysRepoUnitProgress: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesRepoUnitProgress: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoRepoUnitProgress: TableInfo = TableInfo("repo_unit_progress",
            _columnsRepoUnitProgress, _foreignKeysRepoUnitProgress, _indicesRepoUnitProgress)
        val _existingRepoUnitProgress: TableInfo = read(connection, "repo_unit_progress")
        if (!_infoRepoUnitProgress.equals(_existingRepoUnitProgress)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |repo_unit_progress(com.example.data.local.RepoUnitProgressEntity).
              | Expected:
              |""".trimMargin() + _infoRepoUnitProgress + """
              |
              | Found:
              |""".trimMargin() + _existingRepoUnitProgress)
        }
        val _columnsAssessmentResults: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAssessmentResults.put("assessmentId", TableInfo.Column("assessmentId", "TEXT", true,
            1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("assessmentType", TableInfo.Column("assessmentType", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("pillarId", TableInfo.Column("pillarId", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("scorePercent", TableInfo.Column("scorePercent", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("durationMs", TableInfo.Column("durationMs", "INTEGER", false,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("structuredPayload", TableInfo.Column("structuredPayload",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("modelVersion", TableInfo.Column("modelVersion", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("provenance", TableInfo.Column("provenance", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAssessmentResults.put("rubricVersion", TableInfo.Column("rubricVersion", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAssessmentResults: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAssessmentResults: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesAssessmentResults.add(TableInfo.Index("index_assessment_results_assessmentType",
            false, listOf("assessmentType"), listOf("ASC")))
        val _infoAssessmentResults: TableInfo = TableInfo("assessment_results",
            _columnsAssessmentResults, _foreignKeysAssessmentResults, _indicesAssessmentResults)
        val _existingAssessmentResults: TableInfo = read(connection, "assessment_results")
        if (!_infoAssessmentResults.equals(_existingAssessmentResults)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |assessment_results(com.example.data.local.AssessmentResultEntity).
              | Expected:
              |""".trimMargin() + _infoAssessmentResults + """
              |
              | Found:
              |""".trimMargin() + _existingAssessmentResults)
        }
        val _columnsSpeakingBenchmarkRatings: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSpeakingBenchmarkRatings.put("recordingId", TableInfo.Column("recordingId", "TEXT",
            true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("transcript", TableInfo.Column("transcript", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("promptId", TableInfo.Column("promptId", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("humanRaterId", TableInfo.Column("humanRaterId",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("fluencyRating", TableInfo.Column("fluencyRating",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("pronunciationRating",
            TableInfo.Column("pronunciationRating", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("interactionRating",
            TableInfo.Column("interactionRating", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("notes", TableInfo.Column("notes", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingBenchmarkRatings.put("createdAt", TableInfo.Column("createdAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSpeakingBenchmarkRatings: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSpeakingBenchmarkRatings: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSpeakingBenchmarkRatings: TableInfo = TableInfo("speaking_benchmark_ratings",
            _columnsSpeakingBenchmarkRatings, _foreignKeysSpeakingBenchmarkRatings,
            _indicesSpeakingBenchmarkRatings)
        val _existingSpeakingBenchmarkRatings: TableInfo = read(connection,
            "speaking_benchmark_ratings")
        if (!_infoSpeakingBenchmarkRatings.equals(_existingSpeakingBenchmarkRatings)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |speaking_benchmark_ratings(com.example.data.local.SpeakingBenchmarkRatingEntity).
              | Expected:
              |""".trimMargin() + _infoSpeakingBenchmarkRatings + """
              |
              | Found:
              |""".trimMargin() + _existingSpeakingBenchmarkRatings)
        }
        val _columnsAdaptiveLearningTasks: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAdaptiveLearningTasks.put("taskId", TableInfo.Column("taskId", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("planId", TableInfo.Column("planId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("skillId", TableInfo.Column("skillId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("targetPillarId", TableInfo.Column("targetPillarId",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("evidenceCount", TableInfo.Column("evidenceCount",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("evidenceSummaryDe", TableInfo.Column("evidenceSummaryDe",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("objectiveDe", TableInfo.Column("objectiveDe", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("scaffoldingLevel", TableInfo.Column("scaffoldingLevel",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("taskConstraintDe", TableInfo.Column("taskConstraintDe",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("successCriteriaDe", TableInfo.Column("successCriteriaDe",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("minimumScorePercent",
            TableInfo.Column("minimumScorePercent", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("maxAttempts", TableInfo.Column("maxAttempts", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("retryRuleDe", TableInfo.Column("retryRuleDe", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("delayedTransferTaskDe",
            TableInfo.Column("delayedTransferTaskDe", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("transferDelayHours",
            TableInfo.Column("transferDelayHours", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("interventionType", TableInfo.Column("interventionType",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("stage", TableInfo.Column("stage", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("cycleNumber", TableInfo.Column("cycleNumber", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("attemptedCount", TableInfo.Column("attemptedCount",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("correctCount", TableInfo.Column("correctCount",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("dueAt", TableInfo.Column("dueAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("status", TableInfo.Column("status", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("sourceResourceTitle",
            TableInfo.Column("sourceResourceTitle", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("sourceResourceUrl", TableInfo.Column("sourceResourceUrl",
            "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("sourceResourceSummary",
            TableInfo.Column("sourceResourceSummary", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("sourceResourceAccessNote",
            TableInfo.Column("sourceResourceAccessNote", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("createdAt", TableInfo.Column("createdAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveLearningTasks.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAdaptiveLearningTasks: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAdaptiveLearningTasks: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesAdaptiveLearningTasks.add(TableInfo.Index("index_adaptive_learning_tasks_status_dueAt",
            false, listOf("status", "dueAt"), listOf("ASC", "ASC")))
        _indicesAdaptiveLearningTasks.add(TableInfo.Index("index_adaptive_learning_tasks_skillId_status",
            false, listOf("skillId", "status"), listOf("ASC", "ASC")))
        val _infoAdaptiveLearningTasks: TableInfo = TableInfo("adaptive_learning_tasks",
            _columnsAdaptiveLearningTasks, _foreignKeysAdaptiveLearningTasks,
            _indicesAdaptiveLearningTasks)
        val _existingAdaptiveLearningTasks: TableInfo = read(connection, "adaptive_learning_tasks")
        if (!_infoAdaptiveLearningTasks.equals(_existingAdaptiveLearningTasks)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |adaptive_learning_tasks(com.example.data.local.AdaptiveLearningTaskEntity).
              | Expected:
              |""".trimMargin() + _infoAdaptiveLearningTasks + """
              |
              | Found:
              |""".trimMargin() + _existingAdaptiveLearningTasks)
        }
        val _columnsAdaptiveTaskEvidence: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAdaptiveTaskEvidence.put("taskId", TableInfo.Column("taskId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskEvidence.put("stage", TableInfo.Column("stage", "TEXT", true, 2, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskEvidence.put("cycleNumber", TableInfo.Column("cycleNumber", "INTEGER",
            true, 3, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskEvidence.put("itemId", TableInfo.Column("itemId", "TEXT", true, 4, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskEvidence.put("isCorrect", TableInfo.Column("isCorrect", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskEvidence.put("scorePercent", TableInfo.Column("scorePercent", "INTEGER",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskEvidence.put("observedAt", TableInfo.Column("observedAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAdaptiveTaskEvidence: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAdaptiveTaskEvidence: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesAdaptiveTaskEvidence.add(TableInfo.Index("index_adaptive_task_evidence_taskId_stage_cycleNumber",
            false, listOf("taskId", "stage", "cycleNumber"), listOf("ASC", "ASC", "ASC")))
        val _infoAdaptiveTaskEvidence: TableInfo = TableInfo("adaptive_task_evidence",
            _columnsAdaptiveTaskEvidence, _foreignKeysAdaptiveTaskEvidence,
            _indicesAdaptiveTaskEvidence)
        val _existingAdaptiveTaskEvidence: TableInfo = read(connection, "adaptive_task_evidence")
        if (!_infoAdaptiveTaskEvidence.equals(_existingAdaptiveTaskEvidence)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |adaptive_task_evidence(com.example.data.local.AdaptiveTaskEvidenceEntity).
              | Expected:
              |""".trimMargin() + _infoAdaptiveTaskEvidence + """
              |
              | Found:
              |""".trimMargin() + _existingAdaptiveTaskEvidence)
        }
        val _columnsAdaptiveTaskPrompts: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAdaptiveTaskPrompts.put("taskId", TableInfo.Column("taskId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("stage", TableInfo.Column("stage", "TEXT", true, 2, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("cycleNumber", TableInfo.Column("cycleNumber", "INTEGER",
            true, 3, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("promptIndex", TableInfo.Column("promptIndex", "INTEGER",
            true, 4, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("promptId", TableInfo.Column("promptId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("skillId", TableInfo.Column("skillId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("titleDe", TableInfo.Column("titleDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("contextDe", TableInfo.Column("contextDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("instructionDe", TableInfo.Column("instructionDe", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("targetObjectiveDe", TableInfo.Column("targetObjectiveDe",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("sourceResourceTitle",
            TableInfo.Column("sourceResourceTitle", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("sourceResourceUrl", TableInfo.Column("sourceResourceUrl",
            "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("sourceResourceAccessNote",
            TableInfo.Column("sourceResourceAccessNote", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdaptiveTaskPrompts.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAdaptiveTaskPrompts: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAdaptiveTaskPrompts: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesAdaptiveTaskPrompts.add(TableInfo.Index("index_adaptive_task_prompts_taskId_stage_cycleNumber",
            false, listOf("taskId", "stage", "cycleNumber"), listOf("ASC", "ASC", "ASC")))
        val _infoAdaptiveTaskPrompts: TableInfo = TableInfo("adaptive_task_prompts",
            _columnsAdaptiveTaskPrompts, _foreignKeysAdaptiveTaskPrompts,
            _indicesAdaptiveTaskPrompts)
        val _existingAdaptiveTaskPrompts: TableInfo = read(connection, "adaptive_task_prompts")
        if (!_infoAdaptiveTaskPrompts.equals(_existingAdaptiveTaskPrompts)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |adaptive_task_prompts(com.example.data.local.AdaptiveTaskPromptEntity).
              | Expected:
              |""".trimMargin() + _infoAdaptiveTaskPrompts + """
              |
              | Found:
              |""".trimMargin() + _existingAdaptiveTaskPrompts)
        }
        val _columnsLearningObservations: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsLearningObservations.put("observationId", TableInfo.Column("observationId", "TEXT",
            true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("sessionId", TableInfo.Column("sessionId", "TEXT", false,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("taskType", TableInfo.Column("taskType", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("itemVersion", TableInfo.Column("itemVersion", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("pillarId", TableInfo.Column("pillarId", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("scorePercent", TableInfo.Column("scorePercent", "INTEGER",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("dimensionsJson", TableInfo.Column("dimensionsJson",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("rawEvidenceJson", TableInfo.Column("rawEvidenceJson",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("evaluatorVersion", TableInfo.Column("evaluatorVersion",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("confidence", TableInfo.Column("confidence", "REAL", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("isValid", TableInfo.Column("isValid", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("validityReason", TableInfo.Column("validityReason",
            "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("promptId", TableInfo.Column("promptId", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("recordingUri", TableInfo.Column("recordingUri", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLearningObservations.put("skillId", TableInfo.Column("skillId", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysLearningObservations: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesLearningObservations: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesLearningObservations.add(TableInfo.Index("index_learning_observations_taskType_itemVersion_createdAt",
            false, listOf("taskType", "itemVersion", "createdAt"), listOf("ASC", "ASC", "ASC")))
        val _infoLearningObservations: TableInfo = TableInfo("learning_observations",
            _columnsLearningObservations, _foreignKeysLearningObservations,
            _indicesLearningObservations)
        val _existingLearningObservations: TableInfo = read(connection, "learning_observations")
        if (!_infoLearningObservations.equals(_existingLearningObservations)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |learning_observations(com.example.data.local.LearningObservationEntity).
              | Expected:
              |""".trimMargin() + _infoLearningObservations + """
              |
              | Found:
              |""".trimMargin() + _existingLearningObservations)
        }
        val _columnsSpeakingRecordings: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSpeakingRecordings.put("recordingId", TableInfo.Column("recordingId", "TEXT", true,
            1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingRecordings.put("promptId", TableInfo.Column("promptId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingRecordings.put("taskType", TableInfo.Column("taskType", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingRecordings.put("audioUri", TableInfo.Column("audioUri", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingRecordings.put("transcript", TableInfo.Column("transcript", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingRecordings.put("assessmentObservationId",
            TableInfo.Column("assessmentObservationId", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingRecordings.put("evaluatorVersion", TableInfo.Column("evaluatorVersion",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSpeakingRecordings.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSpeakingRecordings: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSpeakingRecordings: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesSpeakingRecordings.add(TableInfo.Index("index_speaking_recordings_promptId", false,
            listOf("promptId"), listOf("ASC")))
        val _infoSpeakingRecordings: TableInfo = TableInfo("speaking_recordings",
            _columnsSpeakingRecordings, _foreignKeysSpeakingRecordings, _indicesSpeakingRecordings)
        val _existingSpeakingRecordings: TableInfo = read(connection, "speaking_recordings")
        if (!_infoSpeakingRecordings.equals(_existingSpeakingRecordings)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |speaking_recordings(com.example.data.local.SpeakingRecordingEntity).
              | Expected:
              |""".trimMargin() + _infoSpeakingRecordings + """
              |
              | Found:
              |""".trimMargin() + _existingSpeakingRecordings)
        }
        val _columnsGeneratedContentVersions: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsGeneratedContentVersions.put("versionId", TableInfo.Column("versionId", "TEXT",
            true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("contentKey", TableInfo.Column("contentKey", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("versionNumber", TableInfo.Column("versionNumber",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("contentType", TableInfo.Column("contentType", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("payloadJson", TableInfo.Column("payloadJson", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("modelVersion", TableInfo.Column("modelVersion",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("promptVersion", TableInfo.Column("promptVersion",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("sourceResourceTitle",
            TableInfo.Column("sourceResourceTitle", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("sourceResourceUrl",
            TableInfo.Column("sourceResourceUrl", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("qualityStatus", TableInfo.Column("qualityStatus",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("qualityDetails", TableInfo.Column("qualityDetails",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("isActive", TableInfo.Column("isActive", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGeneratedContentVersions.put("createdAt", TableInfo.Column("createdAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysGeneratedContentVersions: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesGeneratedContentVersions: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesGeneratedContentVersions.add(TableInfo.Index("index_generated_content_versions_contentKey_versionNumber",
            true, listOf("contentKey", "versionNumber"), listOf("ASC", "ASC")))
        _indicesGeneratedContentVersions.add(TableInfo.Index("index_generated_content_versions_contentKey_createdAt",
            false, listOf("contentKey", "createdAt"), listOf("ASC", "ASC")))
        val _infoGeneratedContentVersions: TableInfo = TableInfo("generated_content_versions",
            _columnsGeneratedContentVersions, _foreignKeysGeneratedContentVersions,
            _indicesGeneratedContentVersions)
        val _existingGeneratedContentVersions: TableInfo = read(connection,
            "generated_content_versions")
        if (!_infoGeneratedContentVersions.equals(_existingGeneratedContentVersions)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |generated_content_versions(com.example.data.local.GeneratedContentVersionEntity).
              | Expected:
              |""".trimMargin() + _infoGeneratedContentVersions + """
              |
              | Found:
              |""".trimMargin() + _existingGeneratedContentVersions)
        }
        val _columnsDailyActivity: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDailyActivity.put("epochDay", TableInfo.Column("epochDay", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyActivity.put("activityCount", TableInfo.Column("activityCount", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyActivity.put("lastActivityAt", TableInfo.Column("lastActivityAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDailyActivity: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDailyActivity: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoDailyActivity: TableInfo = TableInfo("daily_activity", _columnsDailyActivity,
            _foreignKeysDailyActivity, _indicesDailyActivity)
        val _existingDailyActivity: TableInfo = read(connection, "daily_activity")
        if (!_infoDailyActivity.equals(_existingDailyActivity)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |daily_activity(com.example.data.local.DailyActivityEntity).
              | Expected:
              |""".trimMargin() + _infoDailyActivity + """
              |
              | Found:
              |""".trimMargin() + _existingDailyActivity)
        }
        val _columnsMasteryEvents: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsMasteryEvents.put("eventId", TableInfo.Column("eventId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("eventType", TableInfo.Column("eventType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("observationId", TableInfo.Column("observationId", "TEXT", false,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("skillId", TableInfo.Column("skillId", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("pillarId", TableInfo.Column("pillarId", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("scorePercent", TableInfo.Column("scorePercent", "INTEGER", false,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("assisted", TableInfo.Column("assisted", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("masteryBefore", TableInfo.Column("masteryBefore", "REAL", false,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("masteryAfter", TableInfo.Column("masteryAfter", "REAL", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("sigmaBefore", TableInfo.Column("sigmaBefore", "REAL", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("sigmaAfter", TableInfo.Column("sigmaAfter", "REAL", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMasteryEvents.put("occurredAt", TableInfo.Column("occurredAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysMasteryEvents: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesMasteryEvents: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesMasteryEvents.add(TableInfo.Index("index_mastery_events_occurredAt", false,
            listOf("occurredAt"), listOf("ASC")))
        _indicesMasteryEvents.add(TableInfo.Index("index_mastery_events_eventType_occurredAt",
            false, listOf("eventType", "occurredAt"), listOf("ASC", "ASC")))
        _indicesMasteryEvents.add(TableInfo.Index("index_mastery_events_observationId", false,
            listOf("observationId"), listOf("ASC")))
        val _infoMasteryEvents: TableInfo = TableInfo("mastery_events", _columnsMasteryEvents,
            _foreignKeysMasteryEvents, _indicesMasteryEvents)
        val _existingMasteryEvents: TableInfo = read(connection, "mastery_events")
        if (!_infoMasteryEvents.equals(_existingMasteryEvents)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |mastery_events(com.example.data.local.MasteryEventEntity).
              | Expected:
              |""".trimMargin() + _infoMasteryEvents + """
              |
              | Found:
              |""".trimMargin() + _existingMasteryEvents)
        }
        val _columnsContentGateResults: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsContentGateResults.put("resultId", TableInfo.Column("resultId", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentGateResults.put("contentKey", TableInfo.Column("contentKey", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentGateResults.put("versionNumber", TableInfo.Column("versionNumber", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentGateResults.put("qualityStatus", TableInfo.Column("qualityStatus", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentGateResults.put("checksJson", TableInfo.Column("checksJson", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentGateResults.put("evaluatorVersion", TableInfo.Column("evaluatorVersion",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentGateResults.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysContentGateResults: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesContentGateResults: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesContentGateResults.add(TableInfo.Index("index_content_gate_results_contentKey_createdAt",
            false, listOf("contentKey", "createdAt"), listOf("ASC", "ASC")))
        val _infoContentGateResults: TableInfo = TableInfo("content_gate_results",
            _columnsContentGateResults, _foreignKeysContentGateResults, _indicesContentGateResults)
        val _existingContentGateResults: TableInfo = read(connection, "content_gate_results")
        if (!_infoContentGateResults.equals(_existingContentGateResults)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |content_gate_results(com.example.data.local.ContentGateResultEntity).
              | Expected:
              |""".trimMargin() + _infoContentGateResults + """
              |
              | Found:
              |""".trimMargin() + _existingContentGateResults)
        }
        val _columnsControllerDecisionRecords: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsControllerDecisionRecords.put("decisionId", TableInfo.Column("decisionId", "TEXT",
            true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("decisionType", TableInfo.Column("decisionType",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("selectedAction", TableInfo.Column("selectedAction",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("rationale", TableInfo.Column("rationale", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("evidenceObservationIdsJson",
            TableInfo.Column("evidenceObservationIdsJson", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("controllerVersion",
            TableInfo.Column("controllerVersion", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("createdAt", TableInfo.Column("createdAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("confidence", TableInfo.Column("confidence", "REAL",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsControllerDecisionRecords.put("metadataJson", TableInfo.Column("metadataJson",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysControllerDecisionRecords: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesControllerDecisionRecords: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesControllerDecisionRecords.add(TableInfo.Index("index_controller_decision_records_decisionType_createdAt",
            false, listOf("decisionType", "createdAt"), listOf("ASC", "ASC")))
        val _infoControllerDecisionRecords: TableInfo = TableInfo("controller_decision_records",
            _columnsControllerDecisionRecords, _foreignKeysControllerDecisionRecords,
            _indicesControllerDecisionRecords)
        val _existingControllerDecisionRecords: TableInfo = read(connection,
            "controller_decision_records")
        if (!_infoControllerDecisionRecords.equals(_existingControllerDecisionRecords)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |controller_decision_records(com.example.data.local.ControllerDecisionRecordEntity).
              | Expected:
              |""".trimMargin() + _infoControllerDecisionRecords + """
              |
              | Found:
              |""".trimMargin() + _existingControllerDecisionRecords)
        }
        val _columnsReadingMissionSteps: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsReadingMissionSteps.put("taskId", TableInfo.Column("taskId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingMissionSteps.put("stepNumber", TableInfo.Column("stepNumber", "INTEGER",
            true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingMissionSteps.put("stepId", TableInfo.Column("stepId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingMissionSteps.put("instruction", TableInfo.Column("instruction", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingMissionSteps.put("status", TableInfo.Column("status", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsReadingMissionSteps.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysReadingMissionSteps: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesReadingMissionSteps: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesReadingMissionSteps.add(TableInfo.Index("index_reading_mission_steps_taskId_stepNumber",
            true, listOf("taskId", "stepNumber"), listOf("ASC", "ASC")))
        val _infoReadingMissionSteps: TableInfo = TableInfo("reading_mission_steps",
            _columnsReadingMissionSteps, _foreignKeysReadingMissionSteps,
            _indicesReadingMissionSteps)
        val _existingReadingMissionSteps: TableInfo = read(connection, "reading_mission_steps")
        if (!_infoReadingMissionSteps.equals(_existingReadingMissionSteps)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |reading_mission_steps(com.example.data.local.ReadingMissionStepEntity).
              | Expected:
              |""".trimMargin() + _infoReadingMissionSteps + """
              |
              | Found:
              |""".trimMargin() + _existingReadingMissionSteps)
        }
        val _columnsOfflineAssessmentQueue: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsOfflineAssessmentQueue.put("queueId", TableInfo.Column("queueId", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineAssessmentQueue.put("taskId", TableInfo.Column("taskId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineAssessmentQueue.put("stage", TableInfo.Column("stage", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineAssessmentQueue.put("cycleNumber", TableInfo.Column("cycleNumber", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineAssessmentQueue.put("promptId", TableInfo.Column("promptId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineAssessmentQueue.put("response", TableInfo.Column("response", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineAssessmentQueue.put("createdAt", TableInfo.Column("createdAt", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsOfflineAssessmentQueue.put("attemptsCount", TableInfo.Column("attemptsCount",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysOfflineAssessmentQueue: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesOfflineAssessmentQueue: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesOfflineAssessmentQueue.add(TableInfo.Index("index_offline_assessment_queue_createdAt",
            false, listOf("createdAt"), listOf("ASC")))
        _indicesOfflineAssessmentQueue.add(TableInfo.Index("index_offline_assessment_queue_taskId_stage_cycleNumber",
            false, listOf("taskId", "stage", "cycleNumber"), listOf("ASC", "ASC", "ASC")))
        val _infoOfflineAssessmentQueue: TableInfo = TableInfo("offline_assessment_queue",
            _columnsOfflineAssessmentQueue, _foreignKeysOfflineAssessmentQueue,
            _indicesOfflineAssessmentQueue)
        val _existingOfflineAssessmentQueue: TableInfo = read(connection,
            "offline_assessment_queue")
        if (!_infoOfflineAssessmentQueue.equals(_existingOfflineAssessmentQueue)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |offline_assessment_queue(com.example.data.local.OfflineAssessmentQueueEntity).
              | Expected:
              |""".trimMargin() + _infoOfflineAssessmentQueue + """
              |
              | Found:
              |""".trimMargin() + _existingOfflineAssessmentQueue)
        }
        val _columnsWritingSubmissions: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsWritingSubmissions.put("submissionId", TableInfo.Column("submissionId", "TEXT",
            true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("promptId", TableInfo.Column("promptId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("writingType", TableInfo.Column("writingType", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("draftText", TableInfo.Column("draftText", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("feedbackJson", TableInfo.Column("feedbackJson", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("rewrittenText", TableInfo.Column("rewrittenText", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("scorePercent", TableInfo.Column("scorePercent", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("attemptNumber", TableInfo.Column("attemptNumber", "INTEGER",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWritingSubmissions.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysWritingSubmissions: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesWritingSubmissions: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesWritingSubmissions.add(TableInfo.Index("index_writing_submissions_promptId", false,
            listOf("promptId"), listOf("ASC")))
        val _infoWritingSubmissions: TableInfo = TableInfo("writing_submissions",
            _columnsWritingSubmissions, _foreignKeysWritingSubmissions, _indicesWritingSubmissions)
        val _existingWritingSubmissions: TableInfo = read(connection, "writing_submissions")
        if (!_infoWritingSubmissions.equals(_existingWritingSubmissions)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |writing_submissions(com.example.data.local.WritingSubmissionEntity).
              | Expected:
              |""".trimMargin() + _infoWritingSubmissions + """
              |
              | Found:
              |""".trimMargin() + _existingWritingSubmissions)
        }
        val _columnsAuthenticLessons: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAuthenticLessons.put("lessonId", TableInfo.Column("lessonId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("resourceId", TableInfo.Column("resourceId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("epochDay", TableInfo.Column("epochDay", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("learnerFingerprint", TableInfo.Column("learnerFingerprint",
            "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("sourceTitle", TableInfo.Column("sourceTitle", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("sourceUrl", TableInfo.Column("sourceUrl", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("provenance", TableInfo.Column("provenance", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("generationState", TableInfo.Column("generationState", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("generationError", TableInfo.Column("generationError", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("validatedPayloadJson",
            TableInfo.Column("validatedPayloadJson", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessons.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAuthenticLessons: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAuthenticLessons: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesAuthenticLessons.add(TableInfo.Index("index_authentic_lessons_epochDay", true,
            listOf("epochDay"), listOf("ASC")))
        val _infoAuthenticLessons: TableInfo = TableInfo("authentic_lessons",
            _columnsAuthenticLessons, _foreignKeysAuthenticLessons, _indicesAuthenticLessons)
        val _existingAuthenticLessons: TableInfo = read(connection, "authentic_lessons")
        if (!_infoAuthenticLessons.equals(_existingAuthenticLessons)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |authentic_lessons(com.example.data.local.AuthenticLessonEntity).
              | Expected:
              |""".trimMargin() + _infoAuthenticLessons + """
              |
              | Found:
              |""".trimMargin() + _existingAuthenticLessons)
        }
        val _columnsAuthenticLessonStages: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAuthenticLessonStages.put("stageId", TableInfo.Column("stageId", "TEXT", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("lessonId", TableInfo.Column("lessonId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("ordinal", TableInfo.Column("ordinal", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("skillId", TableInfo.Column("skillId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("estimatedMinutes", TableInfo.Column("estimatedMinutes",
            "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("status", TableInfo.Column("status", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("payloadJson", TableInfo.Column("payloadJson", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("evidenceObservationId",
            TableInfo.Column("evidenceObservationId", "TEXT", false, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAuthenticLessonStages.put("completedAt", TableInfo.Column("completedAt", "INTEGER",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAuthenticLessonStages: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysAuthenticLessonStages.add(TableInfo.ForeignKey("authentic_lessons", "CASCADE",
            "NO ACTION", listOf("lessonId"), listOf("lessonId")))
        val _indicesAuthenticLessonStages: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesAuthenticLessonStages.add(TableInfo.Index("index_authentic_lesson_stages_lessonId_ordinal",
            true, listOf("lessonId", "ordinal"), listOf("ASC", "ASC")))
        val _infoAuthenticLessonStages: TableInfo = TableInfo("authentic_lesson_stages",
            _columnsAuthenticLessonStages, _foreignKeysAuthenticLessonStages,
            _indicesAuthenticLessonStages)
        val _existingAuthenticLessonStages: TableInfo = read(connection, "authentic_lesson_stages")
        if (!_infoAuthenticLessonStages.equals(_existingAuthenticLessonStages)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |authentic_lesson_stages(com.example.data.local.AuthenticLessonStageEntity).
              | Expected:
              |""".trimMargin() + _infoAuthenticLessonStages + """
              |
              | Found:
              |""".trimMargin() + _existingAuthenticLessonStages)
        }
        val _columnsSavedWordSenses: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSavedWordSenses.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("senseKey", TableInfo.Column("senseKey", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("word", TableInfo.Column("word", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("lemma", TableInfo.Column("lemma", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("meaningDe", TableInfo.Column("meaningDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("translation", TableInfo.Column("translation", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("targetLanguage", TableInfo.Column("targetLanguage", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("registerDe", TableInfo.Column("registerDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("exampleDe", TableInfo.Column("exampleDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("contextSentence", TableInfo.Column("contextSentence", "TEXT",
            true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("sourceTitle", TableInfo.Column("sourceTitle", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("sourceUrl", TableInfo.Column("sourceUrl", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("provenance", TableInfo.Column("provenance", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedWordSenses.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSavedWordSenses: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSavedWordSenses: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesSavedWordSenses.add(TableInfo.Index("index_saved_word_senses_senseKey", true,
            listOf("senseKey"), listOf("ASC")))
        val _infoSavedWordSenses: TableInfo = TableInfo("saved_word_senses",
            _columnsSavedWordSenses, _foreignKeysSavedWordSenses, _indicesSavedWordSenses)
        val _existingSavedWordSenses: TableInfo = read(connection, "saved_word_senses")
        if (!_infoSavedWordSenses.equals(_existingSavedWordSenses)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |saved_word_senses(com.example.data.local.SavedWordSenseEntity).
              | Expected:
              |""".trimMargin() + _infoSavedWordSenses + """
              |
              | Found:
              |""".trimMargin() + _existingSavedWordSenses)
        }
        val _columnsCachedArticleBodies: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCachedArticleBodies.put("url", TableInfo.Column("url", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedArticleBodies.put("title", TableInfo.Column("title", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedArticleBodies.put("sourceName", TableInfo.Column("sourceName", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedArticleBodies.put("body", TableInfo.Column("body", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedArticleBodies.put("noticeDe", TableInfo.Column("noticeDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedArticleBodies.put("imageUrl", TableInfo.Column("imageUrl", "TEXT", false, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCachedArticleBodies.put("fetchedAt", TableInfo.Column("fetchedAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCachedArticleBodies: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCachedArticleBodies: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoCachedArticleBodies: TableInfo = TableInfo("cached_article_bodies",
            _columnsCachedArticleBodies, _foreignKeysCachedArticleBodies,
            _indicesCachedArticleBodies)
        val _existingCachedArticleBodies: TableInfo = read(connection, "cached_article_bodies")
        if (!_infoCachedArticleBodies.equals(_existingCachedArticleBodies)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |cached_article_bodies(com.example.data.local.CachedArticleBodyEntity).
              | Expected:
              |""".trimMargin() + _infoCachedArticleBodies + """
              |
              | Found:
              |""".trimMargin() + _existingCachedArticleBodies)
        }
        val _columnsStoryArcProgress: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsStoryArcProgress.put("contextTrack", TableInfo.Column("contextTrack", "TEXT", true,
            1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsStoryArcProgress.put("arcTitleDe", TableInfo.Column("arcTitleDe", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsStoryArcProgress.put("recurringCharacterDe",
            TableInfo.Column("recurringCharacterDe", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsStoryArcProgress.put("completedScenarioIds",
            TableInfo.Column("completedScenarioIds", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsStoryArcProgress.put("lastBeatAt", TableInfo.Column("lastBeatAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysStoryArcProgress: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesStoryArcProgress: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoStoryArcProgress: TableInfo = TableInfo("story_arc_progress",
            _columnsStoryArcProgress, _foreignKeysStoryArcProgress, _indicesStoryArcProgress)
        val _existingStoryArcProgress: TableInfo = read(connection, "story_arc_progress")
        if (!_infoStoryArcProgress.equals(_existingStoryArcProgress)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |story_arc_progress(com.example.data.local.StoryArcProgressEntity).
              | Expected:
              |""".trimMargin() + _infoStoryArcProgress + """
              |
              | Found:
              |""".trimMargin() + _existingStoryArcProgress)
        }
        val _columnsContentAssets: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsContentAssets.put("sourceUrl", TableInfo.Column("sourceUrl", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("assetId", TableInfo.Column("assetId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("kind", TableInfo.Column("kind", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("title", TableInfo.Column("title", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("sourceName", TableInfo.Column("sourceName", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("stage", TableInfo.Column("stage", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("extractionJson", TableInfo.Column("extractionJson", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("objectivesJson", TableInfo.Column("objectivesJson", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("tasksJson", TableInfo.Column("tasksJson", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("validationJson", TableInfo.Column("validationJson", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("qualityScore", TableInfo.Column("qualityScore", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("qualityState", TableInfo.Column("qualityState", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("usageCount", TableInfo.Column("usageCount", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("lastUsedAt", TableInfo.Column("lastUsedAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("discoveredAt", TableInfo.Column("discoveredAt", "INTEGER", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssets.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysContentAssets: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesContentAssets: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesContentAssets.add(TableInfo.Index("index_content_assets_stage", false,
            listOf("stage"), listOf("ASC")))
        _indicesContentAssets.add(TableInfo.Index("index_content_assets_lastUsedAt", false,
            listOf("lastUsedAt"), listOf("ASC")))
        val _infoContentAssets: TableInfo = TableInfo("content_assets", _columnsContentAssets,
            _foreignKeysContentAssets, _indicesContentAssets)
        val _existingContentAssets: TableInfo = read(connection, "content_assets")
        if (!_infoContentAssets.equals(_existingContentAssets)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |content_assets(com.example.data.local.ContentAssetEntity).
              | Expected:
              |""".trimMargin() + _infoContentAssets + """
              |
              | Found:
              |""".trimMargin() + _existingContentAssets)
        }
        val _columnsContentAssetUsages: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsContentAssetUsages.put("usageId", TableInfo.Column("usageId", "INTEGER", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssetUsages.put("assetId", TableInfo.Column("assetId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssetUsages.put("epochDay", TableInfo.Column("epochDay", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssetUsages.put("sessionKind", TableInfo.Column("sessionKind", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsContentAssetUsages.put("usedAt", TableInfo.Column("usedAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysContentAssetUsages: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesContentAssetUsages: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesContentAssetUsages.add(TableInfo.Index("index_content_asset_usages_assetId", false,
            listOf("assetId"), listOf("ASC")))
        _indicesContentAssetUsages.add(TableInfo.Index("index_content_asset_usages_epochDay", false,
            listOf("epochDay"), listOf("ASC")))
        _indicesContentAssetUsages.add(TableInfo.Index("index_content_asset_usages_assetId_epochDay",
            true, listOf("assetId", "epochDay"), listOf("ASC", "ASC")))
        val _infoContentAssetUsages: TableInfo = TableInfo("content_asset_usages",
            _columnsContentAssetUsages, _foreignKeysContentAssetUsages, _indicesContentAssetUsages)
        val _existingContentAssetUsages: TableInfo = read(connection, "content_asset_usages")
        if (!_infoContentAssetUsages.equals(_existingContentAssetUsages)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |content_asset_usages(com.example.data.local.ContentAssetUsageEntity).
              | Expected:
              |""".trimMargin() + _infoContentAssetUsages + """
              |
              | Found:
              |""".trimMargin() + _existingContentAssetUsages)
        }
        val _columnsDiscussionTurns: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDiscussionTurns.put("topicId", TableInfo.Column("topicId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsDiscussionTurns.put("turnIndex", TableInfo.Column("turnIndex", "INTEGER", true, 2,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiscussionTurns.put("perspectiveId", TableInfo.Column("perspectiveId", "TEXT",
            false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiscussionTurns.put("replyText", TableInfo.Column("replyText", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDiscussionTurns.put("recordedAt", TableInfo.Column("recordedAt", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDiscussionTurns: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDiscussionTurns: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesDiscussionTurns.add(TableInfo.Index("index_discussion_turns_topicId", false,
            listOf("topicId"), listOf("ASC")))
        val _infoDiscussionTurns: TableInfo = TableInfo("discussion_turns", _columnsDiscussionTurns,
            _foreignKeysDiscussionTurns, _indicesDiscussionTurns)
        val _existingDiscussionTurns: TableInfo = read(connection, "discussion_turns")
        if (!_infoDiscussionTurns.equals(_existingDiscussionTurns)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |discussion_turns(com.example.data.local.DiscussionTurnEntity).
              | Expected:
              |""".trimMargin() + _infoDiscussionTurns + """
              |
              | Found:
              |""".trimMargin() + _existingDiscussionTurns)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "pillar_mastery",
        "error_patterns", "srs_card_state", "diagnostic_session_logs", "controller_config",
        "mistake_ledger", "pruned_content", "ai_generated_slides", "ai_generated_vocab",
        "ai_generated_quiz", "repo_unit_progress", "assessment_results",
        "speaking_benchmark_ratings", "adaptive_learning_tasks", "adaptive_task_evidence",
        "adaptive_task_prompts", "learning_observations", "speaking_recordings",
        "generated_content_versions", "daily_activity", "mastery_events", "content_gate_results",
        "controller_decision_records", "reading_mission_steps", "offline_assessment_queue",
        "writing_submissions", "authentic_lessons", "authentic_lesson_stages", "saved_word_senses",
        "cached_article_bodies", "story_arc_progress", "content_assets", "content_asset_usages",
        "discussion_turns")
  }

  public override fun clearAllTables() {
    super.performClear(true, "pillar_mastery", "error_patterns", "srs_card_state",
        "diagnostic_session_logs", "controller_config", "mistake_ledger", "pruned_content",
        "ai_generated_slides", "ai_generated_vocab", "ai_generated_quiz", "repo_unit_progress",
        "assessment_results", "speaking_benchmark_ratings", "adaptive_learning_tasks",
        "adaptive_task_evidence", "adaptive_task_prompts", "learning_observations",
        "speaking_recordings", "generated_content_versions", "daily_activity", "mastery_events",
        "content_gate_results", "controller_decision_records", "reading_mission_steps",
        "offline_assessment_queue", "writing_submissions", "authentic_lessons",
        "authentic_lesson_stages", "saved_word_senses", "cached_article_bodies",
        "story_arc_progress", "content_assets", "content_asset_usages", "discussion_turns")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(DiagnosticDao::class, DiagnosticDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(AuthenticLessonDao::class,
        AuthenticLessonDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SavedVocabularyDao::class,
        SavedVocabularyDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CachedArticleDao::class, CachedArticleDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ContentAssetDao::class, ContentAssetDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override
      fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun diagnosticDao(): DiagnosticDao = _diagnosticDao.value

  public override fun authenticLessonDao(): AuthenticLessonDao = _authenticLessonDao.value

  public override fun savedVocabularyDao(): SavedVocabularyDao = _savedVocabularyDao.value

  public override fun cachedArticleDao(): CachedArticleDao = _cachedArticleDao.value

  public override fun contentAssetDao(): ContentAssetDao = _contentAssetDao.value
}
