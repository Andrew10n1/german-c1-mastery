package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMasteryEvent(event: MasteryEventEntity)

    @Query("SELECT * FROM mastery_events ORDER BY occurredAt, eventId")
    suspend fun getMasteryEvents(): List<MasteryEventEntity>

    @Query("SELECT COUNT(*) FROM mastery_events WHERE eventType = :eventType")
    suspend fun countMasteryEvents(eventType: String): Int

    @Transaction
    suspend fun persistEvidenceEvent(
        observation: LearningObservationEntity,
        event: MasteryEventEntity
    ) {
        upsertLearningObservation(observation)
        insertMasteryEvent(event)
    }

    @Transaction
    suspend fun persistMasteryUpdate(
        observation: LearningObservationEntity,
        event: MasteryEventEntity,
        pillar: PillarMasteryEntity
    ) {
        upsertLearningObservation(observation)
        insertMasteryEvent(event)
        upsertPillarMastery(pillar)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(activity: DailyActivityEntity)

    @Query("SELECT * FROM daily_activity ORDER BY epochDay")
    fun observeDailyActivity(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getDailyActivity(epochDay: Long): DailyActivityEntity?

    @Transaction
    suspend fun recordDailyActivity(epochDay: Long, timestamp: Long) {
        val existing = getDailyActivity(epochDay)
        upsertDailyActivity(
            if (existing == null) {
                DailyActivityEntity(epochDay, activityCount = 1, lastActivityAt = timestamp)
            } else {
                existing.copy(
                    activityCount = existing.activityCount + 1,
                    lastActivityAt = timestamp
                )
            }
        )
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdaptiveLearningTask(task: AdaptiveLearningTaskEntity)

    @Query("SELECT * FROM adaptive_learning_tasks ORDER BY dueAt ASC")
    fun observeAdaptiveLearningTasks(): Flow<List<AdaptiveLearningTaskEntity>>

    @Query("SELECT * FROM adaptive_learning_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getAdaptiveLearningTask(taskId: String): AdaptiveLearningTaskEntity?

    @androidx.room.Transaction
    @Query("SELECT * FROM adaptive_learning_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun adaptiveTaskWithChildren(taskId: String): AdaptiveTaskWithChildren?

    @Query("SELECT * FROM adaptive_learning_tasks WHERE skillId = :skillId AND status = 'PENDING' ORDER BY createdAt DESC LIMIT 1")
    suspend fun getPendingAdaptiveTaskForSkill(skillId: String): AdaptiveLearningTaskEntity?

    @Query("SELECT * FROM adaptive_learning_tasks WHERE status = 'PENDING' AND dueAt <= :now ORDER BY dueAt ASC")
    suspend fun getDueAdaptiveLearningTasks(now: Long): List<AdaptiveLearningTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdaptiveTaskPrompts(prompts: List<AdaptiveTaskPromptEntity>)

    @Query("SELECT * FROM adaptive_task_prompts")
    fun observeAdaptiveTaskPrompts(): Flow<List<AdaptiveTaskPromptEntity>>

    @Query(
        "SELECT * FROM adaptive_task_prompts WHERE taskId = :taskId AND stage = :stage " +
            "AND cycleNumber = :cycleNumber ORDER BY promptIndex"
    )
    suspend fun getAdaptiveTaskPrompts(
        taskId: String,
        stage: String,
        cycleNumber: Int
    ): List<AdaptiveTaskPromptEntity>

    @Query("SELECT * FROM adaptive_task_prompts ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentAdaptiveTaskPrompts(limit: Int): List<AdaptiveTaskPromptEntity>

    @Query("DELETE FROM adaptive_task_prompts WHERE taskId = :taskId")
    suspend fun clearAdaptiveTaskPrompts(taskId: String)

    @Query("DELETE FROM adaptive_task_prompts")
    suspend fun clearAllAdaptiveTaskPrompts()

    @Query("UPDATE adaptive_learning_tasks SET status = :status, updatedAt = :updatedAt WHERE taskId = :taskId")
    suspend fun setAdaptiveTaskStatus(taskId: String, status: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdaptiveTaskEvidence(evidence: AdaptiveTaskEvidenceEntity)

    @Query("SELECT * FROM adaptive_task_evidence WHERE taskId = :taskId AND stage = :stage AND cycleNumber = :cycleNumber")
    suspend fun getAdaptiveTaskEvidence(
        taskId: String,
        stage: String,
        cycleNumber: Int
    ): List<AdaptiveTaskEvidenceEntity>

    @Query("DELETE FROM adaptive_task_evidence WHERE taskId = :taskId")
    suspend fun clearAdaptiveTaskEvidence(taskId: String)

    @Query("DELETE FROM adaptive_task_evidence")
    suspend fun clearAllAdaptiveTaskEvidence()

    @Query("DELETE FROM adaptive_learning_tasks")
    suspend fun clearAdaptiveLearningTasks()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLearningObservation(entity: LearningObservationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLearningObservationOnce(entity: LearningObservationEntity): Long

    /** Receipt and per-item task evidence must survive cold restart together. */
    @Transaction
    suspend fun commitReviewedRepairFirstChoice(observation: LearningObservationEntity, evidence: AdaptiveTaskEvidenceEntity) {
        if (insertLearningObservationOnce(observation) != -1L) upsertAdaptiveTaskEvidence(evidence)
    }

    @Query("SELECT * FROM learning_observations WHERE observationId = :id LIMIT 1")
    suspend fun getLearningObservationById(id: String): LearningObservationEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM learning_observations WHERE observationId = :observationId)")
    suspend fun hasLearningObservation(observationId: String): Boolean

    @Query("SELECT * FROM learning_observations ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentLearningObservations(limit: Int): List<LearningObservationEntity>

    @Query("SELECT * FROM learning_observations WHERE isValid = 1 AND scorePercent IS NOT NULL ORDER BY createdAt DESC LIMIT 200")
    fun observeValidLearningObservations(): Flow<List<LearningObservationEntity>>

    @Query("DELETE FROM learning_observations WHERE observationId = :observationId")
    suspend fun deleteLearningObservation(observationId: String)

    @Query("SELECT * FROM learning_observations WHERE taskType = :taskType AND isValid = 1 ORDER BY createdAt")
    suspend fun getValidObservationsForTask(taskType: String): List<LearningObservationEntity>

    /** All observations of one task type regardless of validity (e.g. non-scored section checkpoints). Query-only change, no schema change. */
    @Query("SELECT * FROM learning_observations WHERE taskType = :taskType ORDER BY createdAt")
    suspend fun getAllObservationsForTask(taskType: String): List<LearningObservationEntity>

    @Query("SELECT * FROM learning_observations WHERE taskType = :taskType AND itemVersion = :itemVersion AND isValid = 1 ORDER BY createdAt")
    suspend fun getComparableLearningObservations(taskType: String, itemVersion: String): List<LearningObservationEntity>

    @Query("SELECT * FROM learning_observations WHERE createdAt >= :startedAt AND isValid = 1 AND scorePercent IS NOT NULL ORDER BY createdAt")
    suspend fun getScoredLearningObservationsSince(startedAt: Long): List<LearningObservationEntity>

    /** Progression report (§23.4): windowed, confidence-usable scored evidence. */
    @Query("SELECT * FROM learning_observations WHERE createdAt BETWEEN :fromMs AND :toMs AND isValid = 1 AND scorePercent IS NOT NULL ORDER BY createdAt")
    suspend fun getScoredLearningObservationsInWindow(fromMs: Long, toMs: Long): List<LearningObservationEntity>

    @Query("SELECT * FROM learning_observations WHERE taskType = :taskType AND itemVersion = :itemVersion AND isValid = 1 AND scorePercent IS NOT NULL AND createdAt < :beforeTime ORDER BY createdAt DESC LIMIT 1")
    suspend fun getPreviousComparableLearningObservation(
        taskType: String,
        itemVersion: String,
        beforeTime: Long
    ): LearningObservationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpeakingRecording(entity: SpeakingRecordingEntity)

    @Query("SELECT * FROM speaking_recordings ORDER BY createdAt DESC")
    fun observeSpeakingRecordings(): Flow<List<SpeakingRecordingEntity>>

    @Query("SELECT * FROM speaking_recordings WHERE promptId = :promptId ORDER BY createdAt ASC")
    suspend fun getRecordingsForPrompt(promptId: String): List<SpeakingRecordingEntity>

    @Query("SELECT * FROM speaking_recordings WHERE recordingId = :recordingId")
    suspend fun getSpeakingRecording(recordingId: String): SpeakingRecordingEntity?

    @Query("DELETE FROM speaking_recordings WHERE recordingId = :recordingId")
    suspend fun deleteSpeakingRecording(recordingId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWritingSubmission(entity: WritingSubmissionEntity)

    @Query("SELECT * FROM writing_submissions ORDER BY createdAt DESC")
    fun observeWritingSubmissions(): Flow<List<WritingSubmissionEntity>>

    @Query("SELECT * FROM writing_submissions WHERE promptId = :promptId ORDER BY attemptNumber ASC")
    suspend fun getWritingSubmissionsForPrompt(promptId: String): List<WritingSubmissionEntity>

    @Query("DELETE FROM writing_submissions")
    suspend fun clearWritingSubmissions()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssessmentResult(entity: AssessmentResultEntity)

    @Query("SELECT * FROM assessment_results ORDER BY createdAt DESC")
    fun observeAssessmentResults(): Flow<List<AssessmentResultEntity>>

    @Query("SELECT * FROM assessment_results ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentAssessmentResults(limit: Int): List<AssessmentResultEntity>

    @Query("SELECT AVG(scorePercent) FROM assessment_results WHERE assessmentType = :assessmentType")
    suspend fun getAverageAssessmentScore(assessmentType: String): Float?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpeakingBenchmarkRating(entity: SpeakingBenchmarkRatingEntity)

    @Query("SELECT * FROM speaking_benchmark_ratings ORDER BY createdAt DESC")
    fun observeSpeakingBenchmarkRatings(): Flow<List<SpeakingBenchmarkRatingEntity>>

    @Query("SELECT * FROM pillar_mastery")
    fun observeAllPillarMastery(): Flow<List<PillarMasteryEntity>>

    @Query("SELECT * FROM pillar_mastery")
    suspend fun getAllPillarMasteryOnce(): List<PillarMasteryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPillarMastery(entity: PillarMasteryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllPillarMastery(entities: List<PillarMasteryEntity>)

    @Query("SELECT * FROM error_patterns")
    fun observeErrorPatterns(): Flow<List<ErrorPatternEntity>>

    @Query("SELECT * FROM error_patterns")
    suspend fun getErrorPatternsOnce(): List<ErrorPatternEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertErrorPattern(entity: ErrorPatternEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllErrorPatterns(entities: List<ErrorPatternEntity>)

    @Query("SELECT * FROM srs_card_state")
    fun observeSrsStates(): Flow<List<SrsCardStateEntity>>

    @Query("SELECT * FROM srs_card_state")
    suspend fun getAllSrsStatesOnce(): List<SrsCardStateEntity>

    @Query("SELECT * FROM srs_card_state WHERE cardId = :cardId")
    suspend fun getSrsState(cardId: String): SrsCardStateEntity?

    @Query("SELECT COUNT(*) FROM srs_card_state WHERE nextReviewAt <= :now")
    suspend fun getDueSrsCount(now: Long): Int

    @Query("SELECT COUNT(*) FROM srs_card_state WHERE nextReviewAt <= :now")
    fun observeDueSrsCount(now: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSrsState(entity: SrsCardStateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewSrsStates(entities: List<SrsCardStateEntity>): List<Long>

    @Query("SELECT * FROM diagnostic_session_logs ORDER BY timestamp DESC LIMIT 60")
    fun observeRecentLogs(): Flow<List<DiagnosticSessionLogEntity>>

    @Query("SELECT * FROM diagnostic_session_logs ORDER BY timestamp DESC LIMIT 60")
    suspend fun getRecentLogsOnce(): List<DiagnosticSessionLogEntity>

    @Query("SELECT * FROM diagnostic_session_logs WHERE timestamp >= :startedAt ORDER BY timestamp")
    suspend fun getSessionLogsSince(startedAt: Long): List<DiagnosticSessionLogEntity>

    @Insert
    suspend fun insertSessionLog(log: DiagnosticSessionLogEntity)

    @Query("SELECT * FROM controller_config WHERE id = 1")
    fun observeControllerConfig(): Flow<ControllerConfigEntity?>

    @Query("SELECT * FROM controller_config WHERE id = 1")
    suspend fun getControllerConfigOnce(): ControllerConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertControllerConfig(config: ControllerConfigEntity)

    // Mistake Repair Ledger
    @Query("SELECT * FROM mistake_ledger ORDER BY isResolved ASC, occurrences DESC, lastSeenAt DESC")
    fun observeMistakeLedger(): Flow<List<MistakeLedgerEntity>>

    @Query("SELECT * FROM mistake_ledger")
    suspend fun getMistakeLedgerOnce(): List<MistakeLedgerEntity>

    @Query("SELECT * FROM mistake_ledger WHERE mistakeKey = :key")
    suspend fun getMistakeByKey(key: String): MistakeLedgerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistake(entity: MistakeLedgerEntity)

    // Pruned Low-ROI Content
    @Query("SELECT * FROM pruned_content ORDER BY prunedAt DESC")
    fun observePrunedContent(): Flow<List<PrunedContentEntity>>

    @Query("SELECT * FROM pruned_content")
    suspend fun getPrunedContentOnce(): List<PrunedContentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrunedContent(entity: PrunedContentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllPrunedContent(entities: List<PrunedContentEntity>)

    @Query("DELETE FROM pruned_content WHERE contentId = :contentId")
    suspend fun restorePrunedContent(contentId: String)

    // Dynamic AI-Generated Curriculum
    @Query("SELECT * FROM ai_generated_slides ORDER BY createdAt DESC")
    fun observeAiSlides(): Flow<List<AiGeneratedSlideEntity>>

    @Query("SELECT * FROM ai_generated_slides")
    suspend fun getAiSlidesOnce(): List<AiGeneratedSlideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiSlide(entity: AiGeneratedSlideEntity)

    @Query("SELECT * FROM ai_generated_vocab ORDER BY createdAt DESC")
    fun observeAiVocab(): Flow<List<AiGeneratedVocabEntity>>

    @Query("SELECT * FROM ai_generated_vocab")
    suspend fun getAiVocabOnce(): List<AiGeneratedVocabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiVocab(entity: AiGeneratedVocabEntity)

    @Query("SELECT * FROM ai_generated_quiz ORDER BY createdAt DESC")
    fun observeAiQuiz(): Flow<List<AiGeneratedQuizEntity>>

    @Query("SELECT * FROM ai_generated_quiz")
    suspend fun getAiQuizOnce(): List<AiGeneratedQuizEntity>

    @Query(
        "SELECT * FROM ai_generated_quiz WHERE remediationTaskId = :taskId " +
            "AND remediationStage = :stage AND remediationCycle = :cycle ORDER BY createdAt DESC"
    )
    suspend fun getAiQuizForAdaptiveTaskCycle(
        taskId: String,
        stage: String,
        cycle: Int
    ): List<AiGeneratedQuizEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllAiQuiz(entities: List<AiGeneratedQuizEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiQuiz(entity: AiGeneratedQuizEntity)

    @Query("DELETE FROM ai_generated_quiz WHERE generatedContentKey = :contentKey")
    suspend fun deleteAiQuizForContentKey(contentKey: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGeneratedContentVersion(version: GeneratedContentVersionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertContentGateResult(result: ContentGateResultEntity)

    @Query("SELECT * FROM content_gate_results WHERE contentKey = :contentKey ORDER BY createdAt, resultId")
    suspend fun getContentGateResults(contentKey: String): List<ContentGateResultEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertControllerDecisionRecord(record: ControllerDecisionRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertControllerDecisionRecords(records: List<ControllerDecisionRecordEntity>)

    @Query("SELECT * FROM controller_decision_records WHERE decisionId = :id LIMIT 1")
    suspend fun getControllerDecisionById(id: String): ControllerDecisionRecordEntity?

    /** An adaptive stage and the explanation for its change land together or not at all. */
    @Transaction
    suspend fun commitAdaptiveTaskTransition(
        expected: AdaptiveLearningTaskEntity,
        next: AdaptiveLearningTaskEntity,
        decision: ControllerDecisionRecordEntity
    ): Boolean {
        require(expected.taskId == next.taskId)
        if (getAdaptiveLearningTask(expected.taskId) != expected) return false
        upsertAdaptiveLearningTask(next)
        insertControllerDecisionRecord(decision)
        return true
    }

    /** A completion receipt and its mastery writes are one transaction, including after process death. */
    @Transaction
    suspend fun commitPlacementCompletion(
        receipt: ControllerDecisionRecordEntity,
        measured: List<PillarMasteryEntity>,
        establishCalibration: Boolean
    ): ControllerDecisionRecordEntity {
        getControllerDecisionById(receipt.decisionId)?.let { return it }
        measured.forEach { upsertPillarMastery(it) }
        if (establishCalibration) {
            getControllerConfigOnce()?.takeUnless { it.diagnosticCalibrated }?.let {
                upsertControllerConfig(it.copy(diagnosticCalibrated = true))
            }
        }
        insertControllerDecisionRecord(receipt)
        return receipt
    }

    @Query("SELECT * FROM controller_decision_records ORDER BY createdAt, decisionId")
    suspend fun getControllerDecisionRecords(): List<ControllerDecisionRecordEntity>

    @Query("SELECT * FROM controller_decision_records WHERE decisionType = 'EVPM_PREDICTION' ORDER BY createdAt DESC")
    fun observeEvpmPredictions(): kotlinx.coroutines.flow.Flow<List<ControllerDecisionRecordEntity>>

    /** Bug sweep 12 Dec 2026: EVPM predictions older than [cutoffMs] no longer feed calibration and are pruned. */
    @Query("DELETE FROM controller_decision_records WHERE decisionType = 'EVPM_PREDICTION' AND createdAt < :cutoffMs")
    suspend fun deleteEvpmPredictionsBefore(cutoffMs: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReadingMissionSteps(steps: List<ReadingMissionStepEntity>)

    @Query("SELECT * FROM reading_mission_steps WHERE taskId = :taskId ORDER BY stepNumber")
    suspend fun getReadingMissionSteps(taskId: String): List<ReadingMissionStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfflineAssessmentQueueItem(item: OfflineAssessmentQueueEntity)

    @Query("SELECT * FROM offline_assessment_queue ORDER BY createdAt, queueId")
    suspend fun getOfflineAssessmentQueue(): List<OfflineAssessmentQueueEntity>

    @Query("SELECT * FROM offline_assessment_queue ORDER BY createdAt, queueId")
    fun observeOfflineAssessmentQueue(): Flow<List<OfflineAssessmentQueueEntity>>

    @Query("SELECT * FROM offline_assessment_queue WHERE queueId = :queueId LIMIT 1")
    suspend fun getOfflineAssessmentQueueItem(queueId: String): OfflineAssessmentQueueEntity?

    @Query("UPDATE offline_assessment_queue SET attemptsCount = attemptsCount + 1 WHERE queueId = :queueId")
    suspend fun incrementOfflineAssessmentAttempt(queueId: String)

    @Query("DELETE FROM offline_assessment_queue WHERE queueId = :queueId")
    suspend fun deleteOfflineAssessmentQueueItem(queueId: String)

    @Transaction
    suspend fun saveGeneratedQuizVersion(
        contentKey: String,
        quiz: AiGeneratedQuizEntity,
        version: GeneratedContentVersionEntity,
        gateResult: ContentGateResultEntity? = null
    ) {
        deactivateGeneratedContentVersions(contentKey)
        deleteAiQuizForContentKey(contentKey)
        insertAiQuiz(quiz)
        insertGeneratedContentVersion(version)
        gateResult?.let { insertContentGateResult(it) }
    }

    @Transaction
    suspend fun saveGeneratedProductionPromptVersion(
        contentKey: String,
        prompt: AdaptiveTaskPromptEntity,
        version: GeneratedContentVersionEntity
    ) {
        deactivateGeneratedContentVersions(contentKey)
        upsertAdaptiveTaskPrompts(listOf(prompt))
        insertGeneratedContentVersion(version)
    }

    @Transaction
    suspend fun restoreGeneratedQuizVersion(
        contentKey: String,
        version: GeneratedContentVersionEntity,
        quiz: AiGeneratedQuizEntity
    ) {
        deactivateGeneratedContentVersions(contentKey)
        deleteAiQuizForContentKey(contentKey)
        insertAiQuiz(quiz)
        activateGeneratedContentVersion(version.versionId)
    }

    @Transaction
    suspend fun restoreGeneratedProductionPromptVersion(
        contentKey: String,
        version: GeneratedContentVersionEntity,
        prompt: AdaptiveTaskPromptEntity
    ) {
        deactivateGeneratedContentVersions(contentKey)
        upsertAdaptiveTaskPrompts(listOf(prompt))
        activateGeneratedContentVersion(version.versionId)
    }

    @Transaction
    suspend fun rejectAndRestoreGeneratedQuizVersion(
        rejectedVersionId: String,
        reason: String,
        contentKey: String,
        fallbackVersion: GeneratedContentVersionEntity?,
        fallbackQuiz: AiGeneratedQuizEntity?
    ) {
        rejectGeneratedContentVersion(rejectedVersionId, reason)
        deactivateGeneratedContentVersions(contentKey)
        // D13 (29 Nov 2026): the live quiz used to be deleted whenever the
        // fallback was incomplete, leaving the contentKey with no quiz and
        // no active version. A partial fallback is real at the only call
        // site (DiagnosticController passes previous?.payloadJson
        // ?.toAiGeneratedQuizEntity(), which can be null while previous is
        // non-null), so it is treated as no fallback: the rejection is still
        // recorded, but the live content is kept instead of deleted.
        if (fallbackVersion != null && fallbackQuiz != null) {
            deleteAiQuizForContentKey(contentKey)
            insertAiQuiz(fallbackQuiz)
            activateGeneratedContentVersion(fallbackVersion.versionId)
        }
    }

    @Transaction
    suspend fun rejectAndRestoreGeneratedProductionPromptVersion(
        rejectedVersionId: String,
        reason: String,
        contentKey: String,
        taskId: String,
        stage: String,
        cycle: Int,
        promptIndex: Int,
        fallbackVersion: GeneratedContentVersionEntity?,
        fallbackPrompt: AdaptiveTaskPromptEntity?
    ) {
        rejectGeneratedContentVersion(rejectedVersionId, reason)
        deactivateGeneratedContentVersions(contentKey)
        // D13 (29 Nov 2026): same as the quiz variant — a partial fallback
        // must not delete the live prompt; see above.
        if (fallbackVersion != null && fallbackPrompt != null) {
            deleteAdaptiveTaskPrompt(taskId, stage, cycle, promptIndex)
            upsertAdaptiveTaskPrompts(listOf(fallbackPrompt))
            activateGeneratedContentVersion(fallbackVersion.versionId)
        }
    }

    @Query("SELECT * FROM generated_content_versions WHERE contentKey = :contentKey ORDER BY versionNumber DESC")
    suspend fun getGeneratedContentVersions(contentKey: String): List<GeneratedContentVersionEntity>

    @Query("SELECT MAX(versionNumber) FROM generated_content_versions WHERE contentKey = :contentKey")
    suspend fun getLatestGeneratedContentVersionNumber(contentKey: String): Int?

    @Query("UPDATE generated_content_versions SET isActive = 0 WHERE contentKey = :contentKey")
    suspend fun deactivateGeneratedContentVersions(contentKey: String)

    @Query("UPDATE generated_content_versions SET isActive = 1 WHERE versionId = :versionId")
    suspend fun activateGeneratedContentVersion(versionId: String)

    @Query("SELECT * FROM generated_content_versions WHERE versionId = :versionId LIMIT 1")
    suspend fun getGeneratedContentVersion(versionId: String): GeneratedContentVersionEntity?

    @Query("UPDATE generated_content_versions SET qualityStatus = 'REJECTED', qualityDetails = :reason, isActive = 0 WHERE versionId = :versionId")
    suspend fun rejectGeneratedContentVersion(versionId: String, reason: String)

    @Query("SELECT * FROM generated_content_versions WHERE isActive = 1 AND qualityStatus = 'APPROVED' ORDER BY createdAt DESC")
    suspend fun getActiveGeneratedContentVersions(): List<GeneratedContentVersionEntity>

    @Query("SELECT * FROM generated_content_versions ORDER BY createdAt DESC")
    fun observeGeneratedContentVersions(): Flow<List<GeneratedContentVersionEntity>>

    @Query("DELETE FROM adaptive_task_prompts WHERE taskId = :taskId AND stage = :stage AND cycleNumber = :cycle AND promptIndex = :promptIndex")
    suspend fun deleteAdaptiveTaskPrompt(taskId: String, stage: String, cycle: Int, promptIndex: Int)

    @Query("SELECT * FROM repo_unit_progress")
    fun observeRepoUnitProgress(): Flow<List<RepoUnitProgressEntity>>

    @Query("SELECT * FROM repo_unit_progress")
    suspend fun getRepoUnitProgressOnce(): List<RepoUnitProgressEntity>

    @Query("SELECT * FROM repo_unit_progress WHERE unitId = :unitId")
    suspend fun getRepoUnitProgressById(unitId: String): RepoUnitProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepoUnitProgress(entity: RepoUnitProgressEntity)

    @Query("DELETE FROM repo_unit_progress")
    suspend fun clearRepoUnitProgress()

    @Query("DELETE FROM diagnostic_session_logs")
    suspend fun clearSessionLogs()

    @Query("DELETE FROM srs_card_state")
    suspend fun clearSrsStates()

    @Query("DELETE FROM mistake_ledger")
    suspend fun clearMistakes()

    @Query("DELETE FROM pruned_content")
    suspend fun clearPrunedContent()

    @Query("DELETE FROM ai_generated_slides")
    suspend fun clearAiSlides()

    @Query("DELETE FROM ai_generated_vocab")
    suspend fun clearAiVocab()

    @Query("DELETE FROM ai_generated_quiz")
    suspend fun clearAiQuiz()

    @Query("DELETE FROM pillar_mastery")
    suspend fun clearPillarMastery()

    @Query("DELETE FROM error_patterns")
    suspend fun clearErrorPatterns()

    @Query("DELETE FROM controller_config")
    suspend fun clearControllerConfig()

    @Query("DELETE FROM daily_activity")
    suspend fun clearDailyActivity()

    @Query("DELETE FROM learning_observations")
    suspend fun clearLearningObservations()

    @Query("DELETE FROM assessment_results")
    suspend fun clearAssessmentResults()

    @Query("DELETE FROM speaking_benchmark_ratings")
    suspend fun clearSpeakingBenchmarkRatings()

    @Query("DELETE FROM speaking_recordings")
    suspend fun clearSpeakingRecordings()

    @Query("DELETE FROM generated_content_versions")
    suspend fun clearGeneratedContentVersions()

    @Query("DELETE FROM mastery_events")
    suspend fun clearMasteryEvents()

    @Query("DELETE FROM content_gate_results")
    suspend fun clearContentGateResults()

    @Query("DELETE FROM controller_decision_records")
    suspend fun clearControllerDecisionRecords()

    @Query("DELETE FROM reading_mission_steps")
    suspend fun clearReadingMissionSteps()

    @Query("DELETE FROM offline_assessment_queue")
    suspend fun clearOfflineAssessmentQueue()

    @Query("DELETE FROM saved_word_senses")
    suspend fun clearSavedWordSenses()

    // C-D3 (29 Nov 2026): "delete all learner data" left these tables behind —
    // authentic lessons + stages, content assets + usage history, and cached
    // article bodies all survived the wipe and reappeared. (The DataStore /
    // content-drops half of C-D3 is the ViewModel flow, fixed by Lane E.)
    @Query("DELETE FROM authentic_lesson_stages")
    suspend fun clearAuthenticLessonStages()

    @Query("DELETE FROM authentic_lessons")
    suspend fun clearAuthenticLessons()

    @Query("DELETE FROM content_assets")
    suspend fun clearContentAssets()

    @Query("DELETE FROM content_asset_usages")
    suspend fun clearContentAssetUsages()

    @Query("DELETE FROM cached_article_bodies")
    suspend fun clearCachedArticleBodies()

    // 29 Nov 2026 (PARTIAL-hunter, L810): `story_arc_progress` was the one
    // learner-data table absent from the delete-all wipe (flagged, not added,
    // by the C-D3 DAO lane). Story arcs are learner progress, so they belong
    // in the wipe like every other progress table.
    @Query("DELETE FROM story_arc_progress")
    suspend fun clearStoryArcProgress()

    @Transaction
    suspend fun deleteAllLearnerData() {
        clearPillarMastery()
        clearErrorPatterns()
        clearControllerConfig()
        clearDailyActivity()
        clearSessionLogs()
        clearSrsStates()
        clearMistakes()
        clearPrunedContent()
        clearAiSlides()
        clearAiVocab()
        clearAiQuiz()
        clearRepoUnitProgress()
        clearAssessmentResults()
        clearSpeakingBenchmarkRatings()
        clearSpeakingRecordings()
        clearGeneratedContentVersions()
        clearAllAdaptiveTaskPrompts()
        clearAllAdaptiveTaskEvidence()
        clearAdaptiveLearningTasks()
        clearLearningObservations()
        clearMasteryEvents()
        clearContentGateResults()
        clearControllerDecisionRecords()
        clearReadingMissionSteps()
        clearOfflineAssessmentQueue()
        clearWritingSubmissions()
        clearSavedWordSenses()
        clearAuthenticLessonStages()
        clearAuthenticLessons()
        clearContentAssets()
        clearContentAssetUsages()
        clearCachedArticleBodies()
        clearStoryArcProgress()
        clearAllDiscussionTurns()
    }

    @Query("SELECT * FROM story_arc_progress")
    suspend fun getStoryArcProgressOnce(): List<StoryArcProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoryArcProgress(progress: StoryArcProgressEntity)

    // Durable discussion progression (completion run; MASTER-SPEC §19):
    // one row per learner turn in `discussion_turns`. Turns are read back
    // whole and re-folded into DiscussionProgress (see
    // DiscussionProgressPersistence) — completion is re-derived from the
    // turns, never stored.
    @Query("SELECT * FROM discussion_turns ORDER BY topicId, turnIndex")
    suspend fun getDiscussionTurnsOnce(): List<DiscussionTurnEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscussionTurn(turn: DiscussionTurnEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiscussionTurns(turns: List<DiscussionTurnEntity>)

    @Query("DELETE FROM discussion_turns WHERE topicId = :topicId")
    suspend fun clearDiscussionTurns(topicId: String)

    @Query("DELETE FROM discussion_turns")
    suspend fun clearAllDiscussionTurns()

    /** Replaces all stored turns of one topic atomically (clear + re-insert). */
    @Transaction
    suspend fun replaceDiscussionTurnsForTopic(topicId: String, turns: List<DiscussionTurnEntity>) {
        clearDiscussionTurns(topicId)
        if (turns.isNotEmpty()) upsertDiscussionTurns(turns)
    }
}
