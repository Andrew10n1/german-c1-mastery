package com.example.domain.engine

import com.example.domain.model.ControllerStrategyMode

/**
 * Extracted seam from [DiagnosticController] (god-class reduction, step 1):
 * the strategy-mode evaluation decision — policy call, change-point input and
 * the rationale text written into STRATEGY_MODE_EVALUATION records — as pure
 * logic over already-loaded data. No DAO access; fully unit-testable.
 */
object StrategyModeEvaluator {

    data class ControllerSnapshot(
        val strategyModeId: String?,
        val repairRequestSessions: Int,
        val recoverySessions: Int,
        val repairStuckSessions: Int
    )

    data class Inputs(
        val previousMode: ControllerStrategyMode,
        val config: ControllerSnapshot,
        val recentAnswerCorrectness: List<Boolean>,
        val unresolvedMistakes: Int,
        val overallMastery: Float,
        val masterySigma: Float
    )

    data class Outcome(
        val nextMode: ControllerStrategyMode,
        val rationale: String,
        val newState: ControllerSnapshot,
        val changePointDrop: Boolean
    )

    fun evaluate(inputs: Inputs): Outcome {
        val rollingAcc = inputs.recentAnswerCorrectness.takeIf { it.isNotEmpty() }
            ?.let { l -> l.count { it }.toFloat() / l.size }
        val changePoint = ChangePointDetector.evaluate(inputs.recentAnswerCorrectness)
        val modeDecision = StrategyModePolicy.next(
            previous = inputs.previousMode,
            unresolvedMistakes = inputs.unresolvedMistakes,
            rollingAccuracy = rollingAcc,
            rollingAnswers = inputs.recentAnswerCorrectness.size,
            overallMastery = inputs.overallMastery,
            masterySigma = inputs.masterySigma,
            state = StrategyModePolicy.ModeState(
                repairRequestSessions = inputs.config.repairRequestSessions,
                recoverySessions = inputs.config.recoverySessions,
                repairStuckSessions = inputs.config.repairStuckSessions
            )
        )
        val rationale = "mastery=${modeDecision.diagnostics.masteryEstimate} " +
            "masterySigma=${inputs.masterySigma} " +
            "accuracy=${modeDecision.diagnostics.observedAccuracy} " +
            "windowAnswers=${modeDecision.diagnostics.windowAnswers} " +
            "unresolvedMistakes=${modeDecision.diagnostics.unresolvedMistakes} " +
            "requestsRepair=${modeDecision.diagnostics.requestsRepair} " +
            "requestsSprint=${modeDecision.diagnostics.requestsSprint} " +
            "requiresReassessment=${modeDecision.diagnostics.requiresReassessment} " +
            "changePointDrop=${changePoint.dropDetected} " +
            "changePointCumulative=${changePoint.state.cumulative}"
        return Outcome(
            nextMode = modeDecision.mode,
            rationale = rationale,
            newState = inputs.config.copy(
                strategyModeId = modeDecision.mode.id,
                repairRequestSessions = modeDecision.state.repairRequestSessions,
                recoverySessions = modeDecision.state.recoverySessions,
                repairStuckSessions = modeDecision.state.repairStuckSessions
            ),
            changePointDrop = changePoint.dropDetected
        )
    }
}
