package com.example.domain.engine

import com.example.domain.model.AdaptiveProductionAssessment

/**
 * Writing feedback and revision loop (doc 1 §9 P1): a draft is assessed, the
 * learner revises against the feedback, and the revision is re-assessed with
 * the previous round's scores and next step as context, so improvement is
 * measured per dimension instead of every round starting blind.
 *
 * Pure domain logic: evaluation itself happens in GeminiC1Service, this loop
 * only tracks rounds, computes deltas and decides the verdict. Verdicts are
 * honest: a round cap without reaching the target is reported as
 * MAX_ROUNDS_REACHED, never converted into a pass, and a revision only counts
 * as TARGET_REACHED when the evaluator confirms the previous feedback was
 * actually addressed.
 */
data class WritingRevisionRound(
    val roundNumber: Int,
    val draft: String,
    val assessment: AdaptiveProductionAssessment,
    /** Null on round 1: there is no previous feedback to address yet. */
    val addressedPreviousFeedback: Boolean?,
    /** Per-dimension score change vs the previous round. Empty on round 1. */
    val dimensionDeltas: Map<String, Int>,
    /** Overall score change vs the previous round. Null on round 1. */
    val overallDelta: Int?,
)

enum class WritingRevisionOutcome {
    /** Target band reached and (on revisions) the previous feedback addressed. */
    TARGET_REACHED,

    /** More revision needed; focusDimensions say where. */
    REVISE_AGAIN,

    /** Round cap hit without reaching the target. Honest non-pass. */
    MAX_ROUNDS_REACHED,
}

data class WritingRevisionStep(
    val round: WritingRevisionRound,
    val outcome: WritingRevisionOutcome,
    /** Dimensions still below the floor or regressed, weakest first. */
    val focusDimensions: List<String>,
)

/** Result of one revision-aware evaluation round. */
data class WritingRevisionAssessment(
    val assessment: AdaptiveProductionAssessment,
    /** Whether the evaluator judged the previous round's next step addressed. */
    val addressedPreviousFeedback: Boolean,
)

class WritingRevisionLoop(
    val maxRounds: Int = 3,
    val targetScorePercent: Int = 80,
    val dimensionFloorPercent: Int = 70,
) {
    init {
        require(maxRounds >= 2) { "A revision loop needs at least two rounds." }
        require(dimensionFloorPercent <= targetScorePercent) { "Dimension floor above target." }
    }

    /** Round 1: the first draft, no deltas, no previous-feedback check. */
    fun firstRound(
        draft: String,
        assessment: AdaptiveProductionAssessment,
    ): WritingRevisionStep {
        val round = WritingRevisionRound(
            roundNumber = 1,
            draft = draft,
            assessment = assessment,
            addressedPreviousFeedback = null,
            dimensionDeltas = emptyMap(),
            overallDelta = null,
        )
        val outcome = if (meetsTarget(assessment, addressedPreviousFeedback = true)) {
            WritingRevisionOutcome.TARGET_REACHED
        } else {
            WritingRevisionOutcome.REVISE_AGAIN
        }
        return WritingRevisionStep(round, outcome, focusDimensions(assessment))
    }

    /**
     * Round N: the revised draft, re-assessed with the previous round as
     * context. Deltas are measured against the immediately previous round.
     */
    fun revisionRound(
        previous: WritingRevisionRound,
        revisedDraft: String,
        evaluation: WritingRevisionAssessment,
    ): WritingRevisionStep {
        require(previous.roundNumber < maxRounds) { "All $maxRounds rounds are already used." }
        val deltas = dimensionDeltas(previous.assessment, evaluation.assessment)
        val round = WritingRevisionRound(
            roundNumber = previous.roundNumber + 1,
            draft = revisedDraft,
            assessment = evaluation.assessment,
            addressedPreviousFeedback = evaluation.addressedPreviousFeedback,
            dimensionDeltas = deltas,
            overallDelta = evaluation.assessment.scorePercent - previous.assessment.scorePercent,
        )
        val outcome = when {
            meetsTarget(evaluation.assessment, evaluation.addressedPreviousFeedback) ->
                WritingRevisionOutcome.TARGET_REACHED
            round.roundNumber >= maxRounds -> WritingRevisionOutcome.MAX_ROUNDS_REACHED
            else -> WritingRevisionOutcome.REVISE_AGAIN
        }
        return WritingRevisionStep(round, outcome, focusDimensions(evaluation.assessment, deltas))
    }

    /**
     * True when a resubmission carries no real change (whitespace and case
     * ignored). Callers should refuse the evaluation call instead of spending
     * it on an unchanged text.
     */
    fun isUnchanged(previousDraft: String, revisedDraft: String): Boolean =
        normalize(previousDraft) == normalize(revisedDraft)

    /** Score change per dimension; a dimension missing from either side is skipped. */
    fun dimensionDeltas(
        previous: AdaptiveProductionAssessment,
        current: AdaptiveProductionAssessment,
    ): Map<String, Int> = current.dimensionScores.mapNotNull { (dimension, score) ->
        previous.dimensionScores[dimension]?.let { dimension to score - it }
    }.toMap()

    /**
     * Dimensions below the floor plus dimensions that regressed this round,
     * weakest first. Empty when everything is at or above the floor.
     */
    fun focusDimensions(
        assessment: AdaptiveProductionAssessment,
        deltas: Map<String, Int> = emptyMap(),
    ): List<String> = (assessment.dimensionScores.keys)
        .filter { dimension ->
            (assessment.dimensionScores[dimension] ?: 0) < dimensionFloorPercent ||
                (deltas[dimension] ?: 0) < 0
        }
        .sortedBy { assessment.dimensionScores[it] ?: 0 }

    private fun meetsTarget(
        assessment: AdaptiveProductionAssessment,
        addressedPreviousFeedback: Boolean,
    ): Boolean =
        assessment.scorePercent >= targetScorePercent &&
            assessment.dimensionScores.values.all { it >= dimensionFloorPercent } &&
            addressedPreviousFeedback

    private fun normalize(text: String): String =
        text.trim().replace(Regex("\\s+"), " ").lowercase()

    companion object {
        /** Default round cap for the writing revision loop. The UI reads this
         *  to show an honest cap state instead of letting the domain's
         *  require() reject a further round as a generic error. */
        const val DEFAULT_MAX_ROUNDS = 3

        /** Loop targets follow the learner's difficulty profile (doc 1 §9 P2). */
        fun forProfile(profile: C1DifficultyProfile, maxRounds: Int = DEFAULT_MAX_ROUNDS): WritingRevisionLoop =
            WritingRevisionLoop(
                maxRounds = maxRounds,
                targetScorePercent = profile.sessionTargetPercent,
                dimensionFloorPercent = profile.dimensionFloorPercent
            )
    }
}
