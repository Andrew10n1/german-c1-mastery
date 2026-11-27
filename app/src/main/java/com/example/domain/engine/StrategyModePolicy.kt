package com.example.domain.engine

import com.example.domain.model.ControllerStrategyMode

/**
 * Strategy-mode transitions with hysteresis AND session-persistence gates. The old-old rule
 * looked at one session and switched whenever two mistakes were open or one session fell
 * below 62%. The first hysteresis pass moved to a rolling window, but a single evaluation
 * over that window could still flip the mode in either direction — a struggling learner saw
 * the whole plan oscillate between Pareto and Intensive Repair.
 *
 * This policy additionally requires the trigger to persist across consecutive evaluations
 * (one per completed session) before the plan changes:
 *  - Intensive repair is entered only after ENTER_REPAIR_SESSIONS consecutive evaluations
 *    that request repair.
 *  - It is left only after LEAVE_REPAIR_SESSIONS consecutive recovered evaluations — one
 *    good session is never enough.
 * Individual mistakes stay in normal review in every mode; only persistent difficulty
 * switches the whole plan.
 */
object StrategyModePolicy {
    const val MIN_WINDOW = 15
    const val ENTER_REPAIR_SESSIONS = 2
    const val LEAVE_REPAIR_SESSIONS = 3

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

    /** Counters carried between evaluations; persisted in the controller config. */
    data class ModeState(
        val repairRequestSessions: Int = 0,
        val recoverySessions: Int = 0
    )

    data class ModeDecision(
        val mode: ControllerStrategyMode,
        val state: ModeState
    )

    fun next(
        previous: ControllerStrategyMode,
        unresolvedMistakes: Int,
        rollingAccuracy: Float?,
        rollingAnswers: Int,
        overallMastery: Float,
        state: ModeState = ModeState()
    ): ModeDecision {
        val acc = rollingAccuracy.takeIf { rollingAnswers >= MIN_WINDOW }
        val requestsRepair = shouldRepair(unresolvedMistakes, acc)
        val requestsSprint = !requestsRepair && overallMastery >= ENTER_SPRINT_AVG &&
            unresolvedMistakes == 0 && acc != null && acc >= ENTER_SPRINT_ACC
        val target = when (previous) {
            ControllerStrategyMode.EXAM_SPRINT -> when {
                requestsRepair -> ControllerStrategyMode.INTENSIVE_REPAIR
                overallMastery >= LEAVE_SPRINT_AVG && unresolvedMistakes == 0 &&
                    acc != null && acc >= LEAVE_SPRINT_ACC -> ControllerStrategyMode.EXAM_SPRINT
                else -> ControllerStrategyMode.PARETO_80_20
            }
            else -> when {
                requestsRepair -> ControllerStrategyMode.INTENSIVE_REPAIR
                requestsSprint -> ControllerStrategyMode.EXAM_SPRINT
                else -> ControllerStrategyMode.PARETO_80_20
            }
        }

        return when (previous) {
            ControllerStrategyMode.INTENSIVE_REPAIR -> {
                when {
                    shouldRepair(unresolvedMistakes, acc) ->
                        // Relapse: the recovery clock restarts.
                        ModeDecision(previous, state.copy(recoverySessions = 0))
                    // Mid-band (0.60-0.70) holds: neither a relapse nor recovery.
                    else -> {
                        val recoveredNow = unresolvedMistakes <= LEAVE_REPAIR_MISTAKES &&
                            acc != null && acc >= LEAVE_REPAIR_ACC
                        if (!recoveredNow) {
                            ModeDecision(previous, state)
                        } else {
                            // Recovery must be sustained: only the LEAVE_REPAIR_SESSIONS-th
                            // consecutive recovered evaluation releases the plan from repair.
                            val recovered = state.recoverySessions + 1
                            if (recovered >= LEAVE_REPAIR_SESSIONS) {
                                ModeDecision(ControllerStrategyMode.PARETO_80_20, ModeState())
                            } else {
                                ModeDecision(previous, state.copy(recoverySessions = recovered))
                            }
                        }
                    }
                }
            }
            else -> {
                when {
                    target == previous -> ModeDecision(previous, ModeState())
                    target == ControllerStrategyMode.INTENSIVE_REPAIR -> {
                        // Difficulty must persist before the whole plan becomes repair.
                        val requested = state.repairRequestSessions + 1
                        if (requested >= ENTER_REPAIR_SESSIONS) {
                            ModeDecision(ControllerStrategyMode.INTENSIVE_REPAIR, ModeState())
                        } else {
                            ModeDecision(previous, state.copy(repairRequestSessions = requested, recoverySessions = 0))
                        }
                    }
                    // Exam sprint promotes on sustained rolling-window strength (>= MIN_WINDOW
                    // answers at >= ENTER_SPRINT_ACC), never on one lucky answer.
                    else -> ModeDecision(target, ModeState())
                }
            }
        }
    }

    private fun shouldRepair(unresolved: Int, acc: Float?): Boolean =
        unresolved >= ENTER_REPAIR_MISTAKES || (acc != null && acc < ENTER_REPAIR_ACC)
}
