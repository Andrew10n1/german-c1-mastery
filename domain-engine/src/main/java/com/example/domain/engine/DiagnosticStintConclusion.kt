package com.example.domain.engine

import com.example.domain.model.C1Pillar
import com.example.domain.model.ControllerStrategyMode
import com.example.domain.model.PostSessionAdaptationSummary
import kotlin.math.roundToInt

suspend fun DiagnosticController.concludeDailyStintAndAdaptImpl(
        completedSectorsCount: Int,
        nextStintOffset: Int,
        sessionStartedAtMs: Long,
        plannedDurationMinutes: Int,
        coachFeedbackRequests: List<CoachFeedbackRequest> = emptyList(),
        lastSessionPillars: Set<C1Pillar> = emptySet(),
        assessmentWindowStartMs: Long = sessionStartedAtMs
    ): PostSessionAdaptationSummary {
        require(sessionStartedAtMs > 0L) { "Session start time must be valid." }
        require(plannedDurationMinutes in 5..60) { "Session duration must be between 5 and 60 minutes." }
        val now = System.currentTimeMillis()
        // Earlier observations from this restored session still count; offline time does not become practice time.
        val assessmentStart = assessmentWindowStartMs.takeIf { it in 1L..sessionStartedAtMs } ?: sessionStartedAtMs
        val stintLogs = dao.getSessionLogsSince(assessmentStart)
        val scoredObservations = dao.getScoredLearningObservationsSince(assessmentStart)
            .filter { it.isValid && it.scorePercent != null }
        val elapsedMinutes = ((now - sessionStartedAtMs).coerceAtLeast(0L) / 60_000f).roundToInt()
        // Advancing past every beat can end the player without any completed
        // task or recorded assessment. A navigation-only wrap-up must not award
        // activity, advance strategy counters, calibrate practice time, or
        // replace the last coach debrief. Existing observations are left intact.
        if (completedSectorsCount == 0 && stintLogs.isEmpty() && scoredObservations.isEmpty()) {
            val strategyId = dao.getControllerConfigOnce()?.strategyModeId
            val strategy = ControllerStrategyMode.entries.firstOrNull { it.id == strategyId }
                ?: ControllerStrategyMode.PARETO_80_20
            return PostSessionAdaptationSummary(
                completedSectorsCount = 0,
                sessionAccuracyPercent = null,
                medianLatencySeconds = null,
                strategyModeAfter = strategy,
                strategyChanged = false,
                adjustedPillarsSummary = emptyList(),
                prunedLowRoiCount = 0,
                primaryAdaptationReasonDe = "",
                nextStintPreviewTitles = emptyList(),
                aiOptimizationTriggered = false,
                plannedDurationMinutes = plannedDurationMinutes,
                elapsedDurationMinutes = elapsedMinutes,
            )
        }
        ensureInitialized()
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
                    beforeTime = assessmentStart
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
        // §7.9 duration calibration (record-only): persist the observed elapsed
        // time against the planned estimate so a later pass can calibrate the
        // planner. No estimate is changed here; the record lives in the
        // controller-decision ledger next to the other conclude-time decisions.
        recordSessionDurationCalibration(elapsedMinutes, plannedDurationMinutes, now)
        val pillarEntities = dao.getAllPillarMasteryOnce().associateBy { it.pillarId }
        val adjustmentNotes = buildAdjustmentNotes(sessionAcc, stintLogs, comparableChange, retentionObservations, transferObservations)

        // Lane B (2 Dec 2026, Instinct): per-answer estimates (1-4 min each) and the old
        // fixed 2 min made "Tag x'/y'" ignore real time. Credit the measured session time
        // minus what the estimates already added; never less than the old fixed 2.
        val minutesAlreadyCredited = minutesCreditedSinceConclude
        minutesCreditedSinceConclude = 0
        val (prevMode, nextMode, unresolvedCount) = evaluateAndApplyStrategyMode(
            pillarEntities,
            minutesGain = (elapsedMinutes - minutesAlreadyCredited).coerceAtLeast(2)
        )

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

        val rationaleDe = buildAdaptationRationaleDe(completedSectorsCount, sessionAcc, medianSec, scoredObservations, prevMode, nextMode, focusPillar, unresolvedCount, nextControlState, profile = personalisationProfileProvider())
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
        val debrief = buildSessionCoachDebrief(scoredObservations, retentionObservations, assessmentStart, focusPillar, plannedDurationMinutes, nextControlState, elapsedMinutes)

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
