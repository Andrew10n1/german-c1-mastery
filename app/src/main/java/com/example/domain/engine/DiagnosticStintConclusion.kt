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

internal suspend fun DiagnosticController.concludeDailyStintAndAdaptImpl(
        completedSectorsCount: Int,
        nextStintOffset: Int,
        sessionStartedAtMs: Long,
        plannedDurationMinutes: Int,
        coachFeedbackRequests: List<CoachFeedbackRequest> = emptyList(),
        lastSessionPillars: Set<C1Pillar> = emptySet()
    ): PostSessionAdaptationSummary {
        ensureInitialized()
        require(sessionStartedAtMs > 0L) { "Session start time must be valid." }
        require(plannedDurationMinutes in 5..60) { "Session duration must be between 5 and 60 minutes." }
        val now = System.currentTimeMillis()
        val stintLogs = dao.getSessionLogsSince(sessionStartedAtMs)
        val sessionAcc = stintLogs.takeIf { it.isNotEmpty() }?.let {
            ((it.count { log -> log.isCorrect }.toFloat() / it.size) * 100f).roundToInt()
        }

        val sortedRt = stintLogs.map { it.responseTimeMs }.filter { it > 0L }.sorted()
        val medianSec = sortedRt.takeIf { it.isNotEmpty() }?.let {
            val middle = if (it.size % 2 == 1) {
                it[it.size / 2].toFloat()
            } else {
                (it[it.size / 2 - 1] + it[it.size / 2]) / 2f
            }
            ((middle / 100f).roundToInt() / 10f).coerceIn(0.1f, 120.0f)
        }
        val scoredObservations = dao.getScoredLearningObservationsSince(sessionStartedAtMs)
            .filter { it.isValid && it.scorePercent != null }
        val sessionAverageScore = scoredObservations
            .mapNotNull { it.scorePercent }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.roundToInt()
        val comparablePairs = mutableListOf<Pair<Int, Int>>()
        scoredObservations
            .groupBy { it.taskType to it.itemVersion }
            .forEach { (key, sessionItems) ->
                val previous = dao.getPreviousComparableLearningObservation(
                    taskType = key.first,
                    itemVersion = key.second,
                    beforeTime = sessionStartedAtMs
                )?.scorePercent ?: return@forEach
                val current = sessionItems.mapNotNull { it.scorePercent }.average().roundToInt()
                comparablePairs += previous to current
            }
        val previousComparableScore = comparablePairs
            .takeIf { it.isNotEmpty() }
            ?.map { it.first }
            ?.average()
            ?.roundToInt()
        val comparableChange = comparablePairs
            .takeIf { it.isNotEmpty() }
            ?.let { pairs ->
                pairs.map { it.second }.average().roundToInt() -
                    pairs.map { it.first }.average().roundToInt()
            }
        val retentionObservations = scoredObservations.filter { it.taskType == "SRS_RECALL" }
        val retentionAccuracy = retentionObservations
            .takeIf { it.isNotEmpty() }
            ?.let { group -> group.mapNotNull { it.scorePercent }.average().roundToInt() }
        val transferObservations = scoredObservations.filter {
            it.taskType == "SITUATION_SPEAKING" || it.taskType == "SPONTANEOUS_SPEAKING"
        }
        val transferAverage = transferObservations
            .takeIf { it.isNotEmpty() }
            ?.let { group -> group.mapNotNull { it.scorePercent }.average().roundToInt() }
        val elapsedMinutes = ((now - sessionStartedAtMs).coerceAtLeast(0L) / 60_000f)
            .roundToInt()
        val pillarEntities = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val adjustmentNotes = buildAdjustmentNotes(sessionAcc, stintLogs, comparableChange, retentionObservations, transferObservations)

        val (prevMode, nextMode, unresolvedCount) = evaluateAndApplyStrategyMode(pillarEntities)

        val prunedDelta = runParetoPruneSweep()

        val nextControlState = buildMasterControlState(
            pillars = dao.getAllPillarMasteryOnce(),
            errorPatterns = dao.getErrorPatternsOnce(),
            srsStates = dao.getAllSrsStatesOnce(),
            recentLogs = dao.getRecentLogsOnce(),
            configEntity = dao.getControllerConfigOnce(),
            mistakes = dao.getMistakeLedgerOnce(),
            prunedItems = dao.getPrunedContentOnce(),
            aiSlides = dao.getAiSlidesOnce(),
            aiVocab = dao.getAiVocabOnce(),
            aiQuiz = dao.getAiQuizOnce(),
            unitProgress = dao.getRepoUnitProgressOnce(),
            savedWords = savedVocabularyDao?.getAllOnce().orEmpty(),
            stintOffset = nextStintOffset,
            evpmPredictions = dao.getControllerDecisionRecords().filter { it.decisionType == EvpmCalibrationEngine.DECISION_TYPE }
        )

        val focusSnap = nextControlState.pillarSnapshots.firstOrNull()
        val strongestSnap = nextControlState.pillarSnapshots.maxByOrNull { it.mastery }
        val focusPillar = focusSnap?.pillar?.shortLabel ?: "Nominalisierung"
        val weakestLabel = focusSnap?.let { "${it.pillar.shortLabel} (${it.mastery.roundToInt()}% · L${it.targetDifficultyTier})" } ?: focusPillar
        val strongestLabel = strongestSnap?.let { "${it.pillar.shortLabel} (${it.mastery.roundToInt()}%)" } ?: "Konjunktiv II"

        val automaticityVerdictDe = medianSec?.let { median ->
            "Median der gemessenen Quiz-Antwortzeit: ${median}s (${stintLogs.size} Antworten)."
        } ?: "Keine bewerteten Quizantworten in dieser Sitzung; keine Antwortzeitaussage."

        val decisionHeadlineDe = buildString {
            append("${nextMode.title} · Fokus auf $focusPillar")
            if (unresolvedCount > 0) {
                append(" ($unresolvedCount Repair)")
            }
        }

        val rationaleDe = buildAdaptationRationaleDe(completedSectorsCount, sessionAcc, medianSec, scoredObservations, prevMode, nextMode, focusPillar, unresolvedCount, nextControlState)
recordControllerDecision(
            decisionType = "NEXT_STINT",
            selectedAction = buildString {
                append(nextMode.id)
                nextControlState.dailySessionQueue.firstOrNull()?.let { append(":${it.id}") }
                nextControlState.remediationPlan?.let { append(":${it.skill.id}") }
            },
            rationale = rationaleDe,
            observationIds = scoredObservations.map { it.observationId },
            createdAt = now
        )

        // --- AI Coach Debrief (owner spec 24 Nov, §7.15-7.20) ---
        val debrief = buildSessionCoachDebrief(scoredObservations, retentionObservations, sessionStartedAtMs, focusPillar, plannedDurationMinutes, nextControlState)

        return PostSessionAdaptationSummary(
            coachDebrief = debrief,
            coachAdjustmentSummaryDe = CoachFeedbackPolicy
                .adjustments(coachFeedbackRequests, System.currentTimeMillis())
                .summaryDe(plannedDurationMinutes),
            completedSectorsCount = completedSectorsCount,
            sessionAccuracyPercent = sessionAcc,
            medianLatencySeconds = medianSec,
            strategyModeAfter = nextMode,
            strategyChanged = nextMode != prevMode,
            adjustedPillarsSummary = adjustmentNotes.ifEmpty { listOf("$focusPillar (Optimal-Tier gehalten)") },
            prunedLowRoiCount = prunedDelta,
            primaryAdaptationReasonDe = rationaleDe,
            nextStintPreviewTitles = nextControlState.dailySessionQueue.take(4).map { "${it.beatType.shortSectorLabel}: ${it.title}" },
            aiOptimizationTriggered = false,
            plannedDurationMinutes = plannedDurationMinutes,
            elapsedDurationMinutes = elapsedMinutes,
            scoredAssessmentCount = scoredObservations.size,
            averageScorePercent = sessionAverageScore,
            previousComparableScorePercent = previousComparableScore,
            comparableScoreChangePoints = comparableChange,
            retentionReviewCount = retentionObservations.size,
            retentionAccuracyPercent = retentionAccuracy,
            transferAssessmentCount = transferObservations.size,
            transferAverageScorePercent = transferAverage,
            c1TrajectoryPercent = nextControlState.overallC1Index.roundToInt(),
            functionalC1AfterPercent = nextControlState.functionalC1ReadinessPercent,
            examReadinessAfterPercent = nextControlState.examReadinessPercent,
            cefrLevelAfter = nextControlState.cefrLevel,
            weakestPillarLabel = weakestLabel,
            strongestPillarLabel = strongestLabel,
            unresolvedMistakesCount = unresolvedCount,
            automaticityVerdictDe = automaticityVerdictDe,
            controllerDecisionHeadlineDe = decisionHeadlineDe
        )
    }
