package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PillarMasteryEntity::class,
        ErrorPatternEntity::class,
        SrsCardStateEntity::class,
        DiagnosticSessionLogEntity::class,
        ControllerConfigEntity::class,
        MistakeLedgerEntity::class,
        PrunedContentEntity::class,
        AiGeneratedSlideEntity::class,
        AiGeneratedVocabEntity::class,
        AiGeneratedQuizEntity::class,
        RepoUnitProgressEntity::class,
        AssessmentResultEntity::class,
        SpeakingBenchmarkRatingEntity::class,
        AdaptiveLearningTaskEntity::class,
        AdaptiveTaskEvidenceEntity::class,
        AdaptiveTaskPromptEntity::class,
        LearningObservationEntity::class,
        SpeakingRecordingEntity::class,
        GeneratedContentVersionEntity::class,
        DailyActivityEntity::class,
        MasteryEventEntity::class,
        ContentGateResultEntity::class,
        ControllerDecisionRecordEntity::class,
        ReadingMissionStepEntity::class,
        OfflineAssessmentQueueEntity::class,
        WritingSubmissionEntity::class,
        AuthenticLessonEntity::class,
        AuthenticLessonStageEntity::class,
        SavedWordSenseEntity::class,
        CachedArticleBodyEntity::class,
        StoryArcProgressEntity::class,
        ContentAssetEntity::class,
        ContentAssetUsageEntity::class,
        DiscussionTurnEntity::class
    ],
    version = 25,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun diagnosticDao(): DiagnosticDao
    abstract fun authenticLessonDao(): AuthenticLessonDao
    abstract fun savedVocabularyDao(): SavedVocabularyDao
    abstract fun cachedArticleDao(): CachedArticleDao
    abstract fun contentAssetDao(): ContentAssetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE pillar_mastery ADD COLUMN activityCompletionCount INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS assessment_results (
                        assessmentId TEXT NOT NULL PRIMARY KEY,
                        assessmentType TEXT NOT NULL,
                        pillarId TEXT,
                        scorePercent INTEGER NOT NULL,
                        durationMs INTEGER,
                        structuredPayload TEXT NOT NULL,
                        modelVersion TEXT NOT NULL,
                        provenance TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS speaking_benchmark_ratings (
                        recordingId TEXT NOT NULL PRIMARY KEY,
                        transcript TEXT NOT NULL,
                        promptId TEXT NOT NULL,
                        humanRaterId TEXT NOT NULL,
                        fluencyRating INTEGER NOT NULL,
                        pronunciationRating INTEGER NOT NULL,
                        interactionRating INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS learning_observations (
                        observationId TEXT NOT NULL PRIMARY KEY,
                        sessionId TEXT,
                        taskType TEXT NOT NULL,
                        itemVersion TEXT NOT NULL,
                        pillarId TEXT,
                        scorePercent INTEGER,
                        dimensionsJson TEXT NOT NULL,
                        rawEvidenceJson TEXT NOT NULL,
                        evaluatorVersion TEXT NOT NULL,
                        confidence REAL NOT NULL,
                        isValid INTEGER NOT NULL,
                        validityReason TEXT,
                        promptId TEXT,
                        recordingUri TEXT,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS speaking_recordings (
                        recordingId TEXT NOT NULL PRIMARY KEY,
                        promptId TEXT NOT NULL,
                        taskType TEXT NOT NULL,
                        audioUri TEXT,
                        transcript TEXT NOT NULL,
                        assessmentObservationId TEXT,
                        evaluatorVersion TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE learning_observations ADD COLUMN skillId TEXT")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN remediationTaskId TEXT")
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN remediationStage TEXT")
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN remediationCycle INTEGER")
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN assessedSkillId TEXT")
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN sourceResourceTitle TEXT")
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN sourceResourceUrl TEXT")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS adaptive_learning_tasks (
                        taskId TEXT NOT NULL PRIMARY KEY,
                        planId TEXT NOT NULL,
                        skillId TEXT NOT NULL,
                        targetPillarId TEXT NOT NULL,
                        evidenceCount INTEGER NOT NULL,
                        evidenceSummaryDe TEXT NOT NULL,
                        objectiveDe TEXT NOT NULL,
                        scaffoldingLevel INTEGER NOT NULL,
                        taskConstraintDe TEXT NOT NULL,
                        successCriteriaDe TEXT NOT NULL,
                        minimumScorePercent INTEGER NOT NULL,
                        maxAttempts INTEGER NOT NULL,
                        retryRuleDe TEXT NOT NULL,
                        delayedTransferTaskDe TEXT NOT NULL,
                        transferDelayHours INTEGER NOT NULL,
                        interventionType TEXT NOT NULL,
                        stage TEXT NOT NULL,
                        cycleNumber INTEGER NOT NULL,
                        attemptedCount INTEGER NOT NULL,
                        correctCount INTEGER NOT NULL,
                        dueAt INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        sourceResourceTitle TEXT,
                        sourceResourceUrl TEXT,
                        sourceResourceSummary TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_adaptive_learning_tasks_status_dueAt ON adaptive_learning_tasks(status, dueAt)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_adaptive_learning_tasks_skillId_status ON adaptive_learning_tasks(skillId, status)"
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS adaptive_task_evidence (
                        taskId TEXT NOT NULL,
                        stage TEXT NOT NULL,
                        cycleNumber INTEGER NOT NULL,
                        itemId TEXT NOT NULL,
                        isCorrect INTEGER NOT NULL,
                        observedAt INTEGER NOT NULL,
                        PRIMARY KEY(taskId, stage, cycleNumber, itemId)
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_adaptive_task_evidence_taskId_stage_cycleNumber ON adaptive_task_evidence(taskId, stage, cycleNumber)"
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE adaptive_task_evidence ADD COLUMN scorePercent INTEGER")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS adaptive_task_prompts (
                        taskId TEXT NOT NULL,
                        stage TEXT NOT NULL,
                        cycleNumber INTEGER NOT NULL,
                        promptIndex INTEGER NOT NULL,
                        promptId TEXT NOT NULL,
                        skillId TEXT NOT NULL,
                        titleDe TEXT NOT NULL,
                        contextDe TEXT NOT NULL,
                        instructionDe TEXT NOT NULL,
                        targetObjectiveDe TEXT NOT NULL,
                        sourceResourceTitle TEXT,
                        sourceResourceUrl TEXT,
                        createdAt INTEGER NOT NULL,
                        PRIMARY KEY(taskId, stage, cycleNumber, promptIndex)
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_adaptive_task_prompts_taskId_stage_cycleNumber ON adaptive_task_prompts(taskId, stage, cycleNumber)"
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN generatedContentKey TEXT")
                db.execSQL("ALTER TABLE ai_generated_quiz ADD COLUMN sourceResourceAccessNote TEXT")
                db.execSQL("ALTER TABLE adaptive_learning_tasks ADD COLUMN sourceResourceAccessNote TEXT")
                db.execSQL("ALTER TABLE adaptive_task_prompts ADD COLUMN sourceResourceAccessNote TEXT")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS generated_content_versions (
                        versionId TEXT NOT NULL PRIMARY KEY,
                        contentKey TEXT NOT NULL,
                        versionNumber INTEGER NOT NULL,
                        contentType TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        modelVersion TEXT NOT NULL,
                        promptVersion TEXT NOT NULL,
                        sourceResourceTitle TEXT,
                        sourceResourceUrl TEXT,
                        qualityStatus TEXT NOT NULL,
                        qualityDetails TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_generated_content_versions_contentKey_versionNumber ON generated_content_versions(contentKey, versionNumber)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_generated_content_versions_contentKey_createdAt ON generated_content_versions(contentKey, createdAt)"
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS daily_activity (
                        epochDay INTEGER NOT NULL PRIMARY KEY,
                        activityCount INTEGER NOT NULL,
                        lastActivityAt INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE srs_card_state ADD COLUMN lastReviewedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS mastery_events (
                        eventId TEXT NOT NULL PRIMARY KEY,
                        eventType TEXT NOT NULL,
                        observationId TEXT,
                        skillId TEXT,
                        pillarId TEXT,
                        scorePercent INTEGER,
                        assisted INTEGER NOT NULL,
                        masteryBefore REAL,
                        masteryAfter REAL,
                        sigmaBefore REAL,
                        sigmaAfter REAL,
                        occurredAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mastery_events_occurredAt ON mastery_events(occurredAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mastery_events_eventType_occurredAt ON mastery_events(eventType, occurredAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mastery_events_observationId ON mastery_events(observationId)")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS content_gate_results (
                        resultId TEXT NOT NULL PRIMARY KEY,
                        contentKey TEXT NOT NULL,
                        versionNumber INTEGER NOT NULL,
                        qualityStatus TEXT NOT NULL,
                        checksJson TEXT NOT NULL,
                        evaluatorVersion TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_content_gate_results_contentKey_createdAt ON content_gate_results(contentKey, createdAt)"
                )
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS controller_decision_records (
                        decisionId TEXT NOT NULL PRIMARY KEY,
                        decisionType TEXT NOT NULL,
                        selectedAction TEXT NOT NULL,
                        rationale TEXT NOT NULL,
                        evidenceObservationIdsJson TEXT NOT NULL,
                        controllerVersion TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_controller_decision_records_decisionType_createdAt ON controller_decision_records(decisionType, createdAt)"
                )
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE assessment_results ADD COLUMN rubricVersion TEXT NOT NULL DEFAULT 'legacy-unversioned'"
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS reading_mission_steps (
                        taskId TEXT NOT NULL,
                        stepNumber INTEGER NOT NULL,
                        stepId TEXT NOT NULL,
                        instruction TEXT NOT NULL,
                        status TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        PRIMARY KEY(taskId, stepNumber)
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_reading_mission_steps_taskId_stepNumber ON reading_mission_steps(taskId, stepNumber)"
                )
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS offline_assessment_queue (
                        queueId TEXT NOT NULL PRIMARY KEY,
                        taskId TEXT NOT NULL,
                        stage TEXT NOT NULL,
                        cycleNumber INTEGER NOT NULL,
                        promptId TEXT NOT NULL,
                        response TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        attemptsCount INTEGER NOT NULL
                    )""".trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_offline_assessment_queue_createdAt ON offline_assessment_queue(createdAt)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_offline_assessment_queue_taskId_stage_cycleNumber ON offline_assessment_queue(taskId, stage, cycleNumber)"
                )
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS writing_submissions (
                        submissionId TEXT NOT NULL PRIMARY KEY,
                        promptId TEXT NOT NULL,
                        writingType TEXT NOT NULL,
                        draftText TEXT NOT NULL,
                        feedbackJson TEXT NOT NULL,
                        rewrittenText TEXT,
                        scorePercent INTEGER NOT NULL,
                        attemptNumber INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS authentic_lessons (
                    lessonId TEXT NOT NULL PRIMARY KEY,
                    resourceId TEXT NOT NULL,
                    epochDay INTEGER NOT NULL,
                    learnerFingerprint TEXT NOT NULL,
                    sourceTitle TEXT NOT NULL,
                    sourceUrl TEXT NOT NULL,
                    provenance TEXT NOT NULL,
                    generationState TEXT NOT NULL,
                    generationError TEXT,
                    validatedPayloadJson TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )""".trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_authentic_lessons_epochDay ON authentic_lessons(epochDay)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS authentic_lesson_stages (
                    stageId TEXT NOT NULL PRIMARY KEY,
                    lessonId TEXT NOT NULL,
                    ordinal INTEGER NOT NULL,
                    skillId TEXT NOT NULL,
                    estimatedMinutes INTEGER NOT NULL,
                    status TEXT NOT NULL,
                    payloadJson TEXT NOT NULL,
                    evidenceObservationId TEXT,
                    completedAt INTEGER
                )""".trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_authentic_lesson_stages_lessonId_ordinal ON authentic_lesson_stages(lessonId, ordinal)")
            }
        }

        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS saved_word_senses (
                    id TEXT NOT NULL PRIMARY KEY, senseKey TEXT NOT NULL, word TEXT NOT NULL,
                    lemma TEXT NOT NULL, meaningDe TEXT NOT NULL, translation TEXT NOT NULL,
                    targetLanguage TEXT NOT NULL, registerDe TEXT NOT NULL, exampleDe TEXT NOT NULL,
                    contextSentence TEXT NOT NULL, sourceTitle TEXT NOT NULL, sourceUrl TEXT,
                    provenance TEXT NOT NULL, createdAt INTEGER NOT NULL
                )""".trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_saved_word_senses_senseKey ON saved_word_senses(senseKey)")
            }
        }

        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS cached_article_bodies (
                    url TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, sourceName TEXT NOT NULL,
                    body TEXT NOT NULL, noticeDe TEXT NOT NULL, imageUrl TEXT,
                    fetchedAt INTEGER NOT NULL
                )""".trimIndent())
            }
        }

        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS content_assets (
                    sourceUrl TEXT NOT NULL PRIMARY KEY,
                    assetId TEXT NOT NULL,
                    kind TEXT NOT NULL,
                    title TEXT NOT NULL,
                    sourceName TEXT NOT NULL,
                    stage TEXT NOT NULL,
                    extractionJson TEXT NOT NULL,
                    objectivesJson TEXT NOT NULL,
                    tasksJson TEXT NOT NULL,
                    validationJson TEXT NOT NULL,
                    qualityScore INTEGER NOT NULL,
                    qualityState TEXT NOT NULL,
                    usageCount INTEGER NOT NULL,
                    lastUsedAt INTEGER NOT NULL,
                    discoveredAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )""".trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_content_assets_stage ON content_assets(stage)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_content_assets_lastUsedAt ON content_assets(lastUsedAt)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS content_asset_usages (
                    usageId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    assetId TEXT NOT NULL,
                    epochDay INTEGER NOT NULL,
                    sessionKind TEXT NOT NULL,
                    usedAt INTEGER NOT NULL
                )""".trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_content_asset_usages_assetId ON content_asset_usages(assetId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_content_asset_usages_epochDay ON content_asset_usages(epochDay)")
            }
        }

        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS story_arc_progress (
                    contextTrack TEXT NOT NULL PRIMARY KEY,
                    arcTitleDe TEXT NOT NULL,
                    recurringCharacterDe TEXT NOT NULL,
                    completedScenarioIds TEXT NOT NULL,
                    lastBeatAt INTEGER NOT NULL
                )""".trimIndent())
            }
        }

        private val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE controller_config ADD COLUMN repairRequestSessions INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE controller_config ADD COLUMN recoverySessions INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE controller_config ADD COLUMN repairStuckSessions INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Orphan stages (lesson row gone) are unreadable — every DAO
                // read is by lessonId — and would fail the new FK on copy, so
                // purge them first. Valid rows are copied verbatim.
                db.execSQL("DELETE FROM authentic_lesson_stages WHERE lessonId NOT IN (SELECT lessonId FROM authentic_lessons)")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `authentic_lesson_stages_new` (`stageId` TEXT NOT NULL, `lessonId` TEXT NOT NULL, `ordinal` INTEGER NOT NULL, `skillId` TEXT NOT NULL, `estimatedMinutes` INTEGER NOT NULL, `status` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `evidenceObservationId` TEXT, `completedAt` INTEGER, PRIMARY KEY(`stageId`), FOREIGN KEY(`lessonId`) REFERENCES `authentic_lessons`(`lessonId`) ON UPDATE NO ACTION ON DELETE CASCADE)""".trimIndent()
                )
                db.execSQL("INSERT INTO `authentic_lesson_stages_new` (`stageId`, `lessonId`, `ordinal`, `skillId`, `estimatedMinutes`, `status`, `payloadJson`, `evidenceObservationId`, `completedAt`) SELECT `stageId`, `lessonId`, `ordinal`, `skillId`, `estimatedMinutes`, `status`, `payloadJson`, `evidenceObservationId`, `completedAt` FROM `authentic_lesson_stages`")
                db.execSQL("DROP TABLE IF EXISTS `authentic_lesson_stages`")
                db.execSQL("ALTER TABLE `authentic_lesson_stages_new` RENAME TO `authentic_lesson_stages`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_authentic_lesson_stages_lessonId_ordinal` ON `authentic_lesson_stages` (`lessonId`, `ordinal`)")
            }
        }

        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Durable discussion progression (completion run; MASTER-SPEC
                // §19): one row per learner turn, keyed by (topicId,
                // turnIndex). The CREATE TABLE text matches Room's own
                // expected schema for DiscussionTurnEntity exactly (column
                // order, types, nullability, composite primary key, index),
                // so runMigrationsAndValidate agrees once the generated
                // 25.json schema export exists. No existing table is
                // touched, so no learner data can be lost here.
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `discussion_turns` (`topicId` TEXT NOT NULL, `turnIndex` INTEGER NOT NULL, `perspectiveId` TEXT, `replyText` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL, PRIMARY KEY(`topicId`, `turnIndex`))""".trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_discussion_turns_topicId` ON `discussion_turns` (`topicId`)")
            }
        }

        internal val migrations: List<Migration> = listOf(
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19,
            MIGRATION_19_20,
            MIGRATION_20_21,
            MIGRATION_21_22,
            MIGRATION_22_23,
            MIGRATION_23_24,
            MIGRATION_24_25
        )

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "german_c1_diagnostic.db"
                )
                    .addMigrations(*migrations.toTypedArray())
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
