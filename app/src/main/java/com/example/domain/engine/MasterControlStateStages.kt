package com.example.domain.engine

import com.example.data.local.ControllerDecisionRecordEntity
import com.example.data.local.DailyActivityEntity
import com.example.data.local.ErrorPatternEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.PillarMasteryEntity
import com.example.domain.model.ErrorArchetype
import kotlin.math.max

/** Cohesive stages cut out of buildMasterControlState (explicit in/outputs, behavior-preserving). */

internal fun computeEvpmCalibration(
    pillars: List<PillarMasteryEntity>,
    evpmPredictions: List<ControllerDecisionRecordEntity>,
    learningObservations: List<LearningObservationEntity>,
    now: Long
): EvpmCalibrationEngine.Calibration {
    // EVPM feedback loop: calibrate the optimizer's own predictions against realized,
    // valid scored observations before selection (bounded multipliers, shrink to 1).
    // V2: recency-weighted (14-day half-life), per-learner expected-score anchor, and a
    // multiplier is only applied when its confidence interval excludes 1.0 or the paired
    // sample is comfortably large.
    val meanMastery = pillars.map { it.masteryScore }.average().takeUnless { it.isNaN() } ?: 60.0
    val evpmCalibrationV2 = EvpmCalibrationV2.calibrate(
        predictions = EvpmCalibrationEngine.parsePredictions(evpmPredictions),
        outcomes = learningObservations.filter { it.isValid && it.scorePercent != null }.map {
            EvpmCalibrationEngine.ScoredOutcome(
                taskType = it.taskType,
                scorePercent = it.scorePercent!!,
                createdAt = it.createdAt
            )
        },
        learnerAnchor = meanMastery.toFloat(),
        nowMs = now
    )
    return EvpmCalibrationEngine.Calibration(
        multipliersByBeatType = evpmCalibrationV2.multipliersByBeatType,
        pairedSampleCount = evpmCalibrationV2.pairedSampleCount
    )
}

internal fun computeRecentStudyDays(dailyActivity: List<DailyActivityEntity>, todayEpochDay: Long): List<Boolean> {
    val activeEpochDays = dailyActivity.asSequence()
        .filter { it.activityCount > 0 }
        .map { it.epochDay }
        .toSet()
    return (6 downTo 0).map { daysAgo ->
        todayEpochDay - daysAgo in activeEpochDays
    }
}

internal fun buildErrorSnapshots(
    errorPatterns: List<ErrorPatternEntity>,
    now: Long
): Pair<List<ErrorArchetypeSnapshot>, ErrorArchetype?> {
    val errorMap = errorPatterns.associateBy { it.archetypeId }
    val errorSnapshots = ErrorArchetype.entries.map { arch ->
        val entity = errorMap[arch.id]
        val errs = entity?.errorCount ?: 0
        val rems = entity?.remediationCount ?: 0
        val recencyBoost = if (entity != null && entity.lastTriggeredAt > 0L) {
            val hoursAgo = ((now - entity.lastTriggeredAt).coerceAtLeast(0L) / 3_600_000f)
            if (hoursAgo < 24f) 1.8f else 0f
        } else 0f
        val severity = max(0f, errs * 1.65f - rems * 0.65f + recencyBoost)
        ErrorArchetypeSnapshot(arch, errs, rems, severity)
    }.sortedByDescending { it.severityScore }
    val dominantError = errorSnapshots.firstOrNull { it.errorCount > 0 }?.archetype
    return errorSnapshots to dominantError
}

/** Durable discussion progression (MASTER-SPEC §19): failed read keeps previous behaviour. */
internal suspend fun DiagnosticController.loadCompletedDiscussionTopicIds(): Set<String> = runCatching {
    dao.getDiscussionTurnsOnce().completedDiscussionTopicIds()
}.getOrDefault(emptySet())
