package com.example.domain.engine

import android.content.Context
import android.util.Log
import com.example.ai.GeminiC1Service
import com.example.data.local.AppDatabase
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AiGeneratedQuizEntity
import com.example.data.local.AiGeneratedSlideEntity
import com.example.data.local.AiGeneratedVocabEntity
import com.example.data.local.AdaptiveLearningTaskEntity
import com.example.data.local.AdaptiveTaskEvidenceEntity
import com.example.data.local.AdaptiveTaskPromptEntity
import com.example.data.local.AssessmentResultEntity
import com.example.data.local.SpeakingBenchmarkRatingEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.WritingSubmissionEntity
import com.example.data.local.ControllerConfigEntity
import com.example.data.local.ContentGateResultEntity
import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.StoryArcProgressEntity
import com.example.data.local.DiagnosticDao
import com.example.data.local.DiagnosticSessionLogEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.MasteryEventEntity
import com.example.data.local.MistakeLedgerEntity
import com.example.data.local.PillarMasteryEntity
import com.example.data.local.PrunedContentEntity
import com.example.data.local.ReadingMissionStepEntity
import com.example.data.local.OfflineAssessmentQueueEntity
import com.example.data.local.RepoUnitProgressEntity
import com.example.data.local.SavedVocabularyDao
import com.example.data.local.SavedWordReviewItem
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.ContentGate
import com.example.domain.model.AiMutationReport
import com.example.domain.model.AdaptiveRemediationPlan
import com.example.domain.model.AdaptiveInterventionType
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.C1VocabCard
import com.example.domain.model.CognitiveLoadLevel
import com.example.domain.model.ContextTrack
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.PersonalizationErrorCategory11
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PostSessionAdaptationSummary
import com.example.domain.model.SituationAiFeedback
import com.example.domain.model.SpontaneousCoachingEvaluation
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.domain.model.LearnerProfileDefaults
import com.example.data.resource.GermanLearningResource
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import java.util.UUID

internal suspend fun DiagnosticController.recordQuizAnswerImpl(
        item: C1QuizItem,
        selectedIndex: Int = item.correctIndex,
        isCorrect: Boolean,
        responseTimeMs: Long,
        markCalibrated: Boolean = false,
        isLastInBurst: Boolean = false,
        isAssisted: Boolean = false
    ): Boolean {
        ensureInitialized()
        require(item.options.indices.contains(selectedIndex)) { "Selected option index is invalid." }
        require(isCorrect == (selectedIndex == item.correctIndex)) {
            "Quiz correctness must match the selected and answer-key indices."
        }
        val now = System.currentTimeMillis()
        if (isAssisted) {
            recordAssistedQuizAnswer(item, selectedIndex, isCorrect, now)
            return false
        }
        val skill = C1SkillDomain.fromId(item.assessedSkillId)
            ?: AdaptiveRemediationPlanner.skillFor("QUIZ", item.pillar.id)
        val taskType = if (skill == C1SkillDomain.READING) "READING_COMPREHENSION" else "QUIZ"
        val assessmentVersion = quizTemplateVersion(item, skill)
        val isNewTemplate = dao.getComparableLearningObservations(taskType, assessmentVersion).isEmpty()
        val currentPillars = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val existing = currentPillars[item.pillar.id] ?: PillarMasteryEntity(
            item.pillar.id, 52f, 22f, 2, 0, 0, 0, 0, now
        )

        val (projectedMastery, projectedSigma) = PsychometricMathEngine.projectTemporalPrior(
            existing.masteryScore,
            existing.confidenceSigma,
            existing.lastPracticedAt,
            now
        )

        val posterior = PsychometricMathEngine.computeBayesian3PlUpdate(
            priorMastery = projectedMastery,
            priorSigma = projectedSigma,
            currentTier = existing.targetDifficultyTier,
            // Challenge check is inclusive: the third consecutive correct answer is the
            // one that may promote. Mirrors the scored-evidence path below (sessionStreak).
            recentStreak = if (isCorrect) existing.recentStreak + 1 else 0,
            itemDifficulty = item.difficulty,
            isAiSurgical = item.isAiGenerated,
            isCorrect = isCorrect,
            responseTimeMs = responseTimeMs,
            guessingFloorC = PrecisionGateways.guessingFloorFor(item.pillar.name, item.isAiGenerated),
            archetypeId = item.archetype.id,
            personalRtBaseline = personalRtBaseline
        )

        val newStreak = if (isCorrect) existing.recentStreak + 1 else 0

        val updatedPillar = existing.copy(
            masteryScore = posterior.updatedMastery,
            confidenceSigma = posterior.updatedSigma,
            targetDifficultyTier = posterior.updatedTier,
            attemptsCount = existing.attemptsCount + 1,
            correctCount = existing.correctCount + if (isCorrect) 1 else 0,
            recentStreak = newStreak,
            lastPracticedAt = now
        )

        // Precision Mistake Ledger & Automaticity-Gated Auto-Pruning
        updateMistakeLedgerForQuiz(item, selectedIndex, isCorrect, isNewTemplate, posterior, existing, now)

        val errorMap = dao.getErrorPatternsOnce().associateBy { it.archetypeId }
        val errEntity = errorMap[item.archetype.id] ?: ErrorPatternEntity(item.archetype.id, 0, 0, 0L)
        dao.upsertErrorPattern(
            if (isCorrect) errEntity.copy(remediationCount = errEntity.remediationCount + 1)
            else errEntity.copy(errorCount = errEntity.errorCount + 1, lastTriggeredAt = now)
        )

        dao.insertSessionLog(
            DiagnosticSessionLogEntity(
                timestamp = now,
                pillarId = item.pillar.id,
                difficulty = item.difficulty,
                isCorrect = isCorrect,
                responseTimeMs = responseTimeMs,
                archetypeId = item.archetype.id
            )
        )
        val nonBinaryEvidence = LearningEvidenceRules.buildRawEvidence(
            responseTimeMs = responseTimeMs,
            // No learner-reported confidence or measured automaticity exists for a quiz tap:
            // the response-time class goes into extraFields instead of invented numbers.
            extraFields = mapOf(
                "automaticityClass" to posterior.automaticity.name,
                "itemId" to item.id,
                "archetypeId" to item.archetype.id,
                "selectedIndex" to selectedIndex,
                "isCorrect" to isCorrect
            ) +
                (item.remediationTaskId?.let { mapOf("remediationTaskId" to it) } ?: emptyMap())
        )
        answersSinceCalibration++
        if (answersSinceCalibration >= IRT_RECALIBRATE_EVERY) recalibrateIrt()
        persistLearningObservation(
            LearningObservationEntity(
                observationId = "quiz_${item.id}_$now",
                sessionId = null,
                taskType = taskType,
                itemVersion = assessmentVersion,
                pillarId = item.pillar.id,
                scorePercent = if (isCorrect) 100 else 0,
                dimensionsJson = JSONObject(mapOf(
                    "correct" to isCorrect,
                    "automaticity" to posterior.automaticity.name,
                    "repeatedTemplate" to !isNewTemplate
                )).toString(),
                rawEvidenceJson = nonBinaryEvidence,
                evaluatorVersion = "psychometric-3pl-rt-v2",
                confidence = QUIZ_EVIDENCE_RELIABILITY,
                isValid = true,
                validityReason = null,
                promptId = null,
                recordingUri = null,
                createdAt = now,
                skillId = skill?.id
            ),
            pillar = item.pillar.takeIf { isNewTemplate },
            masteryUpdate = updatedPillar.takeIf { isNewTemplate }
        )
        recordQuizTransferEvidence(item, isCorrect, responseTimeMs, isLastInBurst, assessmentVersion, posterior, now)

        dao.getControllerConfigOnce()?.let { config ->
            val xpGain = if (isCorrect) 15 + item.difficulty * 5 else 5
            dao.upsertControllerConfig(
                updateDailyActivity(config, xpGain, 1, config.diagnosticCalibrated || markCalibrated)
            )
        }

        // Check if unresolved mistakes in this pillar warrant autonomous AI content synthesis
        val pillarUnresolved = dao.getMistakeLedgerOnce().count { !it.isResolved && it.pillarId == item.pillar.id }
        val existingAiForPillar = dao.getAiQuizOnce().count { it.pillarId == item.pillar.id }
        return !isCorrect && pillarUnresolved >= 2 && existingAiForPillar < 6
    }
