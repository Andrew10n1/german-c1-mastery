package com.example.domain.engine

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskEvidenceEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.WritingSubmissionEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.data.local.MasteryEventEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.model.AdaptiveInterventionType
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import org.json.JSONObject
import kotlin.math.roundToInt

suspend fun DiagnosticController.persistLearningObservation(
        observation: LearningObservationEntity,
        pillar: C1Pillar?,
        masteryUpdate: PillarMasteryEntity? = null
    ) {
        val assisted = if (observation.isValid && observation.scorePercent != null) {
            JSONObject(observation.dimensionsJson).optBoolean("assisted", false)
        } else {
            runCatching {
                JSONObject(observation.dimensionsJson).optBoolean("assisted", false)
            }.getOrDefault(false)
        }
        val eventType = LearningEvidenceRules.classify(
            observation.taskType,
            observation.isValid,
            observation.scorePercent,
            assisted
        )
        // MASTER-SPEC §24 (29 Nov 2026): SRS self-ratings never establish
        // production/naturalness/retention. The 0/45/75/95 score is the learner's own
        // rating, not measured evidence — the observation is recorded as evidence for
        // scheduling, but it must not move pillar mastery. VocabularyMasteryPolicy
        // already excludes the same evaluator version from the item-level ladder.
        val isSrsSelfRating =
            observation.evaluatorVersion == LearningEvidenceRules.SRS_SELF_RATING_EVALUATOR_VERSION
        if (!LearningEvidenceRules.contributesToMastery(eventType) || pillar == null || isSrsSelfRating) {
            dao.persistEvidenceEvent(
                observation,
                MasteryEventEntity(
                    eventId = "evidence:${observation.observationId}",
                    eventType = eventType.id,
                    observationId = observation.observationId,
                    skillId = observation.skillId,
                    pillarId = observation.pillarId,
                    scorePercent = observation.scorePercent,
                    assisted = assisted,
                    masteryBefore = null,
                    masteryAfter = null,
                    sigmaBefore = null,
                    sigmaAfter = null,
                    occurredAt = observation.createdAt
                )
            )
            return
        }

        require(observation.isValid && observation.scorePercent != null && observation.scorePercent in 0..100)
        require(observation.confidence in 0f..1f)
        val now = System.currentTimeMillis()
        val existing = dao.getAllPillarMasteryOnce().firstOrNull { it.pillarId == pillar.id } ?: return
        val update = masteryUpdate ?: run {
            val score = requireNotNull(observation.scorePercent)
            val (mastery, sigma) = PsychometricMathEngine.updateFromScoredEvidence(
                priorMastery = existing.masteryScore,
                priorSigma = existing.confidenceSigma,
                scorePercent = score,
                evidenceReliability = observation.confidence.coerceAtLeast(0.1f)
            )
            val targetTier = PsychometricMathEngine.selectDifficultyTier(
                mastery, sigma, existing.targetDifficultyTier
            )
            val sessionStreak = if (score >= 70) existing.recentStreak + 1 else 0
            val correctEvidence = score >= 70
            existing.copy(
                masteryScore = mastery,
                confidenceSigma = sigma,
                // Same challenge gate as the quiz path: a scored evidence session promotes the
                // tier only after CHALLENGE_CHECK_STREAK consecutive strong sessions, at most
                // one tier, and never demotes on strong evidence.
                targetDifficultyTier = PsychometricMathEngine.gateTierMovement(
                    currentTier = existing.targetDifficultyTier,
                    targetTier = targetTier,
                    recentStreak = sessionStreak,
                    correctEvidence = correctEvidence
                ),
                attemptsCount = existing.attemptsCount + 1,
                correctCount = existing.correctCount + if (correctEvidence) 1 else 0,
                recentStreak = sessionStreak,
                lastPracticedAt = now
            )
        }
        require(update.pillarId == pillar.id && update.attemptsCount == existing.attemptsCount + 1) {
            "Scored evidence must update the matching pillar exactly once."
        }
        dao.persistMasteryUpdate(
            observation,
            MasteryEventEntity(
                eventId = "evidence:${observation.observationId}",
                eventType = eventType.id,
                observationId = observation.observationId,
                skillId = observation.skillId,
                pillarId = observation.pillarId,
                scorePercent = observation.scorePercent,
                assisted = false,
                masteryBefore = existing.masteryScore,
                masteryAfter = update.masteryScore,
                sigmaBefore = existing.confidenceSigma,
                sigmaAfter = update.confidenceSigma,
                occurredAt = now
            ),
            update
        )
    }

suspend fun DiagnosticController.recordAdaptiveTaskResponse(
        taskId: String,
        stage: String,
        cycle: Int,
        itemId: String,
        scorePercent: Int,
        isLastInBurst: Boolean,
        now: Long
    ) {
        require(scorePercent in 0..100)
        val task = dao.getAdaptiveLearningTask(taskId) ?: return
        if (task.status != ADAPTIVE_TASK_PENDING || task.stage != stage || task.cycleNumber != cycle) return

        dao.upsertAdaptiveTaskEvidence(
            AdaptiveTaskEvidenceEntity(
                taskId = taskId,
                stage = stage,
                cycleNumber = cycle,
                itemId = itemId,
                isCorrect = scorePercent >= task.minimumScorePercent,
                scorePercent = scorePercent,
                observedAt = now
            )
        )
        if (!isLastInBurst) return

        val evidence = dao.getAdaptiveTaskEvidence(taskId, stage, cycle)
        if (evidence.size < 3) return
        val scoredResults = evidence.map { it.scorePercent ?: if (it.isCorrect) 100 else 0 }
        val correctCount = evidence.count { it.isCorrect }
        val score = scoredResults.average().roundToInt()
        val nextIntervention = AdaptiveInterventionType.entries
            .firstOrNull { it.name == task.interventionType }
            ?.next()
            ?: AdaptiveInterventionType.CONTRASTIVE_REPAIR
        val failedAttempts = task.attemptedCount + 1
        val switchIntervention = stage == ADAPTIVE_STAGE_TRANSFER ||
            stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER ||
            failedAttempts >= task.maxAttempts.coerceAtLeast(1)
        val nextTask = when {
            stage == ADAPTIVE_STAGE_REMEDIATE && score >= task.minimumScorePercent -> task.copy(
                stage = ADAPTIVE_STAGE_TRANSFER,
                interventionType = AdaptiveInterventionType.DELAYED_TRANSFER.name,
                cycleNumber = cycle + 1,
                attemptedCount = 0,
                correctCount = 0,
                dueAt = now + task.transferDelayHours * 60L * 60L * 1000L,
                updatedAt = now
            )
            stage == ADAPTIVE_STAGE_TRANSFER && score >= task.minimumScorePercent -> task.copy(
                // Spaced retrieval across days and weeks (doc 1 §9 P1): a passed
                // 24h transfer earns a second, week-delayed transfer probe before
                // the task completes, so retention is measured at both horizons.
                stage = ADAPTIVE_STAGE_WEEKLY_TRANSFER,
                cycleNumber = cycle + 1,
                attemptedCount = 0,
                correctCount = 0,
                dueAt = now + WEEKLY_TRANSFER_DELAY_HOURS * 60L * 60L * 1000L,
                updatedAt = now
            )
            stage == ADAPTIVE_STAGE_WEEKLY_TRANSFER && score >= task.minimumScorePercent -> task.copy(
                attemptedCount = evidence.size,
                correctCount = correctCount,
                status = ADAPTIVE_TASK_COMPLETED,
                updatedAt = now
            )
            else -> task.copy(
                stage = ADAPTIVE_STAGE_REMEDIATE,
                interventionType = if (switchIntervention) nextIntervention.name else task.interventionType,
                cycleNumber = cycle + 1,
                attemptedCount = if (switchIntervention) 0 else failedAttempts,
                correctCount = 0,
                dueAt = now,
                updatedAt = now
            )
        }
        dao.upsertAdaptiveLearningTask(nextTask)
        recordControllerDecision(
            decisionType = "ADAPTIVE_OUTCOME",
            selectedAction = "${nextTask.stage}:${nextTask.interventionType}:${nextTask.status}",
            rationale = "Stage $stage scored $score% against ${task.minimumScorePercent}% after ${evidence.size} evidence items.",
            observationIds = dao.getRecentLearningObservations(200)
                .filter { it.isValid && it.rawEvidenceJson.contains(task.taskId) }
                .map { it.observationId },
            createdAt = now
        )
    }

suspend fun DiagnosticController.persistAdaptiveTaskProductionPromptsImpl(
        task: AdaptiveLearningTaskEntity,
        prompts: List<AdaptiveProductionPrompt>
    ) {
        ensureInitialized()
        require(prompts.size == 3 && prompts.map { it.promptId }.distinct().size == 3) {
            "Adaptive production task requires exactly three distinct prompts."
        }
        val latest = dao.getAdaptiveLearningTask(task.taskId)
            ?: error("Adaptive task no longer exists.")
        require(
            latest.status == ADAPTIVE_TASK_PENDING &&
                latest.stage == task.stage &&
                latest.cycleNumber == task.cycleNumber
        ) { "Adaptive task changed while production prompts were being generated." }
        require(latest.dueAt <= System.currentTimeMillis()) {
            "Adaptive task is not due yet."
        }
        val priorTransferStage = when (task.stage) {
            ADAPTIVE_STAGE_TRANSFER -> ADAPTIVE_STAGE_REMEDIATE
            ADAPTIVE_STAGE_WEEKLY_TRANSFER -> ADAPTIVE_STAGE_TRANSFER
            else -> null
        }
        if (priorTransferStage != null) {
            val priorRemediationPrompts = dao.getAdaptiveTaskPrompts(
                task.taskId,
                priorTransferStage,
                task.cycleNumber - 1
            )
            require(priorRemediationPrompts.size == 3) {
                "Delayed transfer requires the completed remediation prompts."
            }
            val finalPrompt = prompts.singleOrNull { it.promptIndex == 2 }
                ?: error("Delayed transfer requires a final prompt.")
            val finalContext = normalizePromptText(finalPrompt.contextDe)
            val finalInstruction = normalizePromptText(finalPrompt.instructionDe)
            require(priorRemediationPrompts.none {
                normalizePromptText(it.contextDe) == finalContext ||
                    normalizePromptText(it.instructionDe) == finalInstruction
            }) {
                "The delayed-transfer prompt must use a new context and instruction."
            }
        }
        val savedPrompts = prompts.map { prompt ->
                require(prompt.skill.id == task.skillId && prompt.promptIndex in 0..2)
                AdaptiveTaskPromptEntity(
                    taskId = task.taskId,
                    stage = task.stage,
                    cycleNumber = task.cycleNumber,
                    promptIndex = prompt.promptIndex,
                    promptId = prompt.promptId,
                    skillId = prompt.skill.id,
                    titleDe = prompt.titleDe,
                    contextDe = prompt.contextDe,
                    instructionDe = prompt.instructionDe,
                    targetObjectiveDe = prompt.targetObjectiveDe,
                    sourceResourceTitle = prompt.sourceResourceTitle,
                    sourceResourceUrl = prompt.sourceResourceUrl,
                    sourceResourceAccessNote = prompt.sourceResourceAccessNote,
                    createdAt = System.currentTimeMillis()
                )
            }
        dao.upsertAdaptiveTaskPrompts(savedPrompts)
        savedPrompts.forEachIndexed { index, savedPrompt ->
            val contentKey =
                "adaptive-production:${task.taskId}:${task.stage}:${task.cycleNumber}:${savedPrompt.promptIndex}"
            val versionNumber = (dao.getLatestGeneratedContentVersionNumber(contentKey) ?: 0) + 1
            dao.saveGeneratedProductionPromptVersion(
                contentKey = contentKey,
                prompt = savedPrompt,
                version = GeneratedContentVersionEntity(
                    versionId = "$contentKey:v$versionNumber",
                    contentKey = contentKey,
                    versionNumber = versionNumber,
                    contentType = "ADAPTIVE_PRODUCTION_PROMPT",
                    payloadJson = savedPrompt.toVersionPayload(),
                    modelVersion = geminiService.modelVersion,
                    promptVersion = "adaptive-production-v2",
                    sourceResourceTitle = savedPrompt.sourceResourceTitle,
                    sourceResourceUrl = savedPrompt.sourceResourceUrl,
                    qualityStatus = "APPROVED",
                    qualityDetails = """{"structuralValidation":true,"independentReview":true}""",
                    isActive = true,
                    createdAt = savedPrompt.createdAt + index
                )
            )
        }
        dao.upsertAdaptiveLearningTask(latest.copy(updatedAt = System.currentTimeMillis()))
    }

/** Enroll in the shared review queue without creating recall, mastery or an FSRS review. */
suspend fun DiagnosticController.enrollVocabularyCards(cardIds: Set<String>, delayDays: Int, now: Long = System.currentTimeMillis()): Int {
    require(delayDays in 0..2)
    if (cardIds.isEmpty()) return 0
    val entries = cardIds.map { id ->
        SrsCardStateEntity(id, 0f, 0f, 0, 0, now + delayDays * 86_400_000L, 0)
    }
    // A racing real review or prior enrollment already owns this schedule.
    return dao.insertNewSrsStates(entries).count { it != -1L }
}

suspend fun DiagnosticController.recordSrsReviewImpl(card: C1VocabCard, quality: Int) {
    writeSrsReview(card, quality)
}

/** The flashcard control retries one specific review, not a fresh rating on every tap. */
suspend fun DiagnosticController.recordConfirmedFlashcardReview(database: AppDatabase, card: C1VocabCard, quality: Int, attemptId: String): Long {
    require(attemptId.isNotBlank())
    val observationId = "flashcard_review_${card.id}_$attemptId"
    val (written, isNew) = database.withTransaction {
        if (dao.hasLearningObservation(observationId)) {
            checkNotNull(dao.getSrsState(card.id)) to false
        } else {
            writeSrsReview(card, quality, observationId, notifyObserver = false) to true
        }
    }
    if (isNew) notifySrsObserver(card.id, written.lastReviewedAt, written.lastQuality)
    return written.nextReviewAt
}

private fun DiagnosticController.notifySrsObserver(id: String, now: Long, quality: Int) {
    try { srsSchedulingConfigProvider().reviewObserver?.invoke(id, now, quality) } catch (_: Exception) {}
}

private suspend fun DiagnosticController.writeSrsReview(card: C1VocabCard, quality: Int, receiptKey: String? = null,
    notifyObserver: Boolean = true): SrsCardStateEntity {
        ensureInitialized()
        val now = System.currentTimeMillis()
        val rating = quality.coerceIn(1, 4)
        val prev = dao.getSrsState(card.id)?.takeUnless { it.repetitions == 0 && it.lastQuality == 0 && it.lastReviewedAt == 0L }
        val delayedRecall = LearningEvidenceRules.isDelayedRecall(prev?.lastReviewedAt, now)
        // 3 Dec 2026, Instinct — owner decision: FSRS decides review timing with the
        // learner's target retention; the legacy law stays as the cohort fallback.
        // Both return the same schedule shape, so the stored row needs no migration.
        val srsConfig = srsSchedulingConfigProvider()
        val schedule = if (srsConfig.useFsrs) {
            VocabularySrsRollout.nextState(prev, rating, now, srsConfig.targetRetention, srsConfig.weights)
        } else {
            PsychometricMathEngine.computeCustomSrsNextState(prev, rating, now)
        }

        // Saved personal vocabulary shares the SRS schedule but must not wear the
        // placeholder pillar's taxonomy (acceptance fix): pillar-carrying writes use
        // neutral attribution, vocabulary skill evidence stays real.
        val savedWordCard = SavedWordSessionInjection.isSavedWordCardId(card.id)
        val attributionPillar = if (savedWordCard) null else card.pillar
        val attributionPillarId =
            if (savedWordCard) SavedWordSessionInjection.PERSONAL_VOCABULARY_PILLAR_ID else card.pillar.id

        val review = SrsCardStateEntity(
                cardId = card.id,
                stabilityDays = schedule.stabilityDays,
                difficulty = schedule.difficulty,
                repetitions = (prev?.repetitions ?: 0) + 1,
                lapses = schedule.lapses,
                nextReviewAt = now + (schedule.optimalIntervalDays * 86_400_000f).toLong(),
                lastQuality = rating,
                lastReviewedAt = now
            )
        dao.upsertSrsState(review)
        // An acknowledged flashcard review appends to the auxiliary fitting log only after DB commit.
        if (notifyObserver) {
            try { srsConfig.reviewObserver?.invoke(card.id, now, rating) } catch (_: Exception) {}
        }

        // Cross-modality coupling: if a C1 collocation lapses (q == 1), log it for active structural repair!
        val vocabMistakeKey = "vocab_${card.id}"
        if (rating == 1) {            val existingMistake = dao.getMistakeByKey(vocabMistakeKey)
            dao.upsertMistake(
                MistakeLedgerEntity(
                    mistakeKey = vocabMistakeKey,
                    sourceItemId = card.id,
                    pillarId = attributionPillarId,
                    archetypeId = ErrorArchetype.REGISTER_COLLOCATION.id,
                    contextSnippet = "SRS lapse (${card.grammarTag})",
                    wrongChoice = card.meaningEn,
                    correctForm = card.expression,
                    explanationDe = card.trapWarning,
                    occurrences = (existingMistake?.occurrences ?: 0) + 1,
                    remediationPasses = 0,
                    isResolved = false,
                    lastSeenAt = now
                )
            )
        } else if (rating >= 3) {
            // Same rule as quiz mistakes: a recurring lapse (2+ occurrences) needs two good recalls.
            dao.getMistakeByKey(vocabMistakeKey)?.takeIf { !it.isResolved }?.let { m ->
                val passes = m.remediationPasses + 1
                val required = if (m.occurrences >= 2) 2 else 1
                dao.upsertMistake(m.copy(remediationPasses = passes, isResolved = passes >= required, lastSeenAt = now))
            }
        }

        // Instinct 2026-11-23: self-rated recall never retires an expression.
        // Production/naturalness/retention need independent, context-specific evidence.

        val score = when (rating) { 1 -> 0; 2 -> 45; 3 -> 75; else -> 95 }
        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = null,
            automaticityIndex = if (rating == 4) 0.9f else if (rating == 3) 0.7f else 0.4f,
            confidenceRating = when (rating) { 1 -> 0.3f; 2 -> 0.5f; 3 -> 0.7f; else -> 0.9f }
        )
        recordLearningObservation(
            observationId = receiptKey ?: "srs_${card.id}_$now",
            sessionId = null,
            taskType = if (delayedRecall) "DELAYED_RECALL" else "SRS_RECALL",
            itemVersion = card.id,
            pillar = attributionPillar,
            scorePercent = score,
            dimensionsJson = JSONObject(
                buildMap {
                    put("recallQuality", rating)
                    put("delayedRecall", delayedRecall)
                    put("assisted", false)
                    if (savedWordCard) put("personalVocabulary", true)
                }
            ).toString(),
            rawEvidenceJson = nonBinaryEvidence,
            evaluatorVersion = LearningEvidenceRules.SRS_SELF_RATING_EVALUATOR_VERSION,
            confidence = 0.65f,
            isValid = true,
            skillDomain = if (delayedRecall) C1SkillDomain.RETENTION else C1SkillDomain.VOCABULARY
        )

        dao.getControllerConfigOnce()?.let { config ->
            dao.upsertControllerConfig(updateDailyActivity(config, rating * 4, 1, config.diagnosticCalibrated))
        }
        return review
    }

suspend fun DiagnosticController.saveWritingSubmissionImpl(
        promptId: String,
        writingType: String,
        draftText: String,
        rewrittenText: String?,
        result: WritingDiagnosticResult
    ) {
        ensureInitialized()
        val existing = dao.getWritingSubmissionsForPrompt(promptId)
        val previousRuleTags = existing.flatMap { submission ->
            runCatching {
                val json = JSONObject(submission.feedbackJson)
                val array = json.optJSONArray("transformations") ?: org.json.JSONArray()
                (0 until array.length()).mapNotNull { index ->
                    array.optJSONObject(index)?.optString("ruleTag")?.takeIf { it.isNotBlank() }
                }
            }.getOrDefault(emptyList())
        }
        val previousArchetypes = existing.flatMap { submission ->
            runCatching {
                val json = JSONObject(submission.feedbackJson)
                val array = json.optJSONArray("archetypes") ?: org.json.JSONArray()
                (0 until array.length()).map { array.getString(it) }
            }.getOrDefault(emptyList())
        }
        val currentRuleTags = result.transformations
            .filter {
                it.category == com.example.domain.model.WritingFeedbackCategory.ERROR ||
                    it.category == com.example.domain.model.WritingFeedbackCategory.IMPROVEMENT
            }
            .map { it.ruleTag }
        val currentArchetypes = result.detectedArchetypes.map { it.id }
        val attemptNumber = existing.size + 1
        val recurring = WritingAttemptLoop.summarize(
            attemptNumber = attemptNumber,
            rewrittenText = rewrittenText,
            previousRuleTags = previousRuleTags,
            previousArchetypes = previousArchetypes,
            currentRuleTags = currentRuleTags,
            currentArchetypes = currentArchetypes
        )
        val feedbackJson = JSONObject().apply {
            put("scorePercent", result.c1Score)
            put("estimatedLevel", result.estimatedLevel)
            put("feedback", result.diagnosticFeedback)
            put("dimensionScores", JSONObject(result.dimensionScores))
            put("archetypes", org.json.JSONArray(result.detectedArchetypes.map { it.id }))
            put("recurringRuleTags", org.json.JSONArray(recurring.recurringRuleTags))
            put("recurringArchetypes", org.json.JSONArray(recurring.recurringArchetypes))
            put("attemptNumber", recurring.attemptNumber)
            put("rewriteSaved", recurring.rewriteSaved)
            put("transformations", org.json.JSONArray(result.transformations.map {
                JSONObject().apply {
                    put("ruleTag", it.ruleTag)
                    put("originalPhrase", it.originalPhrase)
                    put("upgradedPhrase", it.upgradedPhrase)
                    put("category", it.category.name)
                }
            }))
        }.toString()
        val now = System.currentTimeMillis()
        dao.upsertWritingSubmission(
            WritingSubmissionEntity(
                submissionId = "writing_${promptId}_$now",
                promptId = promptId,
                writingType = writingType,
                draftText = draftText,
                feedbackJson = feedbackJson,
                rewrittenText = rewrittenText,
                scorePercent = result.c1Score,
                attemptNumber = attemptNumber,
                createdAt = now
            )
        )
    }
