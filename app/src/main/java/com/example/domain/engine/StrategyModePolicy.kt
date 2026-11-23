package com.example.domain.engine

import com.example.domain.model.ControllerStrategyMode

/**
 * Strategy-mode transitions with hysteresis. The old rule looked at one session and switched
 * the whole plan whenever two mistakes were open or one session fell below 62%. This policy
 * uses a rolling window of recent answers (not one session) and different thresholds for
 * entering and leaving a mode, so the plan changes only on sustained evidence.
 */
object StrategyModePolicy {
    const val MIN_WINDOW = 15

    // Intensive repair
    private const val ENTER_REPAIR_ACC = 0.60f
    private const val LEAVE_REPAIR_ACC = 0.70f
    private const val ENTER_REPAIR_MISTAKES = 3
    private const val LEAVE_REPAIR_MISTAKES = 1

    // Exam sprint
    private const val ENTER_SPRINT_AVG = 74f
    private const val ENTER_SPRINT_ACC = 0.82f
    private const val LEAVE_SPRINT_AVG = 70f
    private const val LEAVE_SPRINT_ACC = 0.76f

    fun next(
        previous: ControllerStrategyMode,
        unresolvedMistakes: Int,
        rollingAccuracy: Float?,
        rollingAnswers: Int,
        overallMastery: Float
    ): ControllerStrategyMode {
        val acc = rollingAccuracy.takeIf { rollingAnswers >= MIN_WINDOW }
        return when (previous) {
            ControllerStrategyMode.INTENSIVE_REPAIR -> {
                val recovered = unresolvedMistakes <= LEAVE_REPAIR_MISTAKES && (acc == null || acc >= LEAVE_REPAIR_ACC)
                if (recovered) ControllerStrategyMode.PARETO_80_20 else ControllerStrategyMode.INTENSIVE_REPAIR
            }
            ControllerStrategyMode.EXAM_SPRINT -> {
                val holds = overallMastery >= LEAVE_SPRINT_AVG && unresolvedMistakes == 0 &&
                    acc != null && acc >= LEAVE_SPRINT_ACC
                when {
                    shouldRepair(unresolvedMistakes, acc) -> ControllerStrategyMode.INTENSIVE_REPAIR
                    holds -> ControllerStrategyMode.EXAM_SPRINT
                    else -> ControllerStrategyMode.PARETO_80_20
                }
            }
            else -> when {
                shouldRepair(unresolvedMistakes, acc) -> ControllerStrategyMode.INTENSIVE_REPAIR
                overallMastery >= ENTER_SPRINT_AVG && unresolvedMistakes == 0 &&
                    acc != null && acc >= ENTER_SPRINT_ACC -> ControllerStrategyMode.EXAM_SPRINT
                else -> ControllerStrategyMode.PARETO_80_20
            }
        }
    }

    private fun shouldRepair(unresolved: Int, acc: Float?): Boolean =
        unresolved >= ENTER_REPAIR_MISTAKES || (acc != null && acc < ENTER_REPAIR_ACC)
}
