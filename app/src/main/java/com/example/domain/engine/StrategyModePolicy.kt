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
 *  - It is left only after LEAVE_REPAIR_SESSIONS recovery points — one good session is
 *    never enough. A recovered evaluation with a completely empty mistake list counts as
 *    [EMPTY_LEDGER_RECOVERY_STEP] points, so a learner who has genuinely cleared the ledger
 *    recovers in two clean evaluations instead of three.
 * Individual mistakes stay in normal review in every mode; only persistent difficulty
 * switches the whole plan.
 *
 * Repair entry is a two-signal decision: low accuracy requests repair on its own, but the
 * open-mistake list can only request repair when the same rolling window does not show
 * strong accuracy ([ACCURACY_REPAIR_VETO]). High-accuracy learners (83-95% observed in the
 * multi-profile simulation) keep their mistakes in normal review instead of being pushed
 * into whole-plan repair.
 *
 * A learner who stays in repair without a recovered evaluation for STUCK_REASSESS_SESSIONS
 * consecutive evaluations sets [ModeDiagnostics.requiresReassessment]: the plan keeps repair
 * (the learner is still struggling) but flags that difficulty and support must be reassessed
 * (easier material, more scaffolding) instead of trapping them in the same repair loop.
 */
object StrategyModePolicy {
    const val MIN_WINDOW = 15
    const val ENTER_REPAIR_SESSIONS = 2
    const val LEAVE_REPAIR_SESSIONS = 3

    // Intensive repair
    private const val ENTER_REPAIR_ACC = 0.60f
    private const val LEAVE_REPAIR_ACC = 0.70f
    private const val ENTER_REPAIR_MISTAKES = 3

    /**
     * Rolling accuracy at or above which the open-mistake list alone can no longer request
     * repair. Tuned on the multi-profile simulation, not picked arbitrarily: the offending
     * profiles observed 83-95% accuracy over 30-answer windows (sd ~6.7%), so the veto
     * sits one window-sd below the 83% band edge (0.83 - 0.067 ~ 0.75). At the earlier
     * 0.80 draft the same profiles still entered repair on window noise; at 0.75 a 83%
     * learner requests repair only on two consecutive anomalous windows, which the
     * ENTER_REPAIR_SESSIONS persistence gate then filters out.
     */
    const val ACCURACY_REPAIR_VETO = 0.75f

    /** Recovery points earned by one clean evaluation with an empty mistake ledger. */
    const val EMPTY_LEDGER_RECOVERY_STEP = 2

    /** Consecutive unrecovered evaluations in repair before reassessment is flagged. */
    const val STUCK_REASSESS_SESSIONS = 8

    /**
     * Overall mastery estimate at or above which the open-mistake list alone can no longer
     * request repair even on a noisy window: whole-plan repair is for learners the model
     * believes are struggling, not for a high-mastery learner whose 30-answer window dipped
     * once. Accuracy-led entry (a genuinely low window) is unaffected.
     */
    const val MASTERY_REPAIR_CEILING = 72f

    // Exam sprint
    private const val ENTER_SPRINT_AVG = 74f
    private const val ENTER_SPRINT_ACC = 0.82f
    private const val LEAVE_SPRINT_AVG = 70f
    private const val LEAVE_SPRINT_ACC = 0.76f

    /** Counters carried between evaluations; persisted in the controller config. */
    data class ModeState(
        val repairRequestSessions: Int = 0,
        val recoverySessions: Int = 0,
        val repairStuckSessions: Int = 0
    )

    /**
     * What the evaluation saw. Recorded by the controller at every evaluation (one per
     * completed session) so threshold changes — mastery, EXAM_SPRINT — can be made against
     * evidence instead of intuition.
     */
    data class ModeDiagnostics(
        val masteryEstimate: Float,
        val observedAccuracy: Float?,
        val windowAnswers: Int,
        val unresolvedMistakes: Int,
        val requestsRepair: Boolean,
        val requestsSprint: Boolean,
        val requiresReassessment: Boolean
    )

    data class ModeDecision(
        val mode: ControllerStrategyMode,
        val state: ModeState,
        val diagnostics: ModeDiagnostics
    )

    fun next(
        previous: ControllerStrategyMode,
        unresolvedMistakes: Int,
        rollingAccuracy: Float?,
        rollingAnswers: Int,
        overallMastery: Float,
        state: ModeState = ModeState(),
        masterySigma: Float? = null
    ): ModeDecision {
        val acc = rollingAccuracy.takeIf { rollingAnswers >= MIN_WINDOW }
        // D11 uncertainty-aware gates: when the mastery posterior's standard error is known,
        // repair acts on the upper confidence bound (a noisy estimate must look struggling
        // even optimistically) and sprint entry on the lower bound (must look ready even
        // pessimistically). With sigma unknown this is exactly the old point-estimate rule.
        val masteryForRepair = overallMastery + 0.5f * (masterySigma ?: 0f)
        val masteryForSprint = overallMastery - 0.5f * (masterySigma ?: 0f)
        val requestsRepair = shouldRepair(unresolvedMistakes, acc, masteryForRepair)
        val requestsSprint = !requestsRepair && masteryForSprint >= ENTER_SPRINT_AVG &&
            unresolvedMistakes == 0 && acc != null && acc >= ENTER_SPRINT_ACC
        val target = when (previous) {
            ControllerStrategyMode.EXAM_SPRINT -> when {
                requestsRepair -> ControllerStrategyMode.INTENSIVE_REPAIR
                masteryForSprint >= LEAVE_SPRINT_AVG && unresolvedMistakes == 0 &&
                    acc != null && acc >= LEAVE_SPRINT_ACC -> ControllerStrategyMode.EXAM_SPRINT
                else -> ControllerStrategyMode.PARETO_80_20
            }
            else -> when {
                requestsRepair -> ControllerStrategyMode.INTENSIVE_REPAIR
                requestsSprint -> ControllerStrategyMode.EXAM_SPRINT
                else -> ControllerStrategyMode.PARETO_80_20
            }
        }

        // requiresReassessment is derived from the RETURNED counter below, so the
        // evaluation that reaches STUCK_REASSESS_SESSIONS is flagged in that same
        // evaluation (and the flag clears on the evaluation that recovers).
        val diagnostics = ModeDiagnostics(
            masteryEstimate = overallMastery,
            observedAccuracy = acc,
            windowAnswers = rollingAnswers,
            unresolvedMistakes = unresolvedMistakes,
            requestsRepair = requestsRepair,
            requestsSprint = requestsSprint,
            requiresReassessment = false
        )

        val decision = when (previous) {
            ControllerStrategyMode.INTENSIVE_REPAIR -> {
                // Relapse must use the same uncertainty-aware repair signal as entry:
                // otherwise a noisy mastery estimate could make the logged rationale
                // say "no repair requested" while the mode silently stays in repair.
                val relapse = shouldRepair(unresolvedMistakes, acc, masteryForRepair)
                if (relapse) {
                    // Relapse: the recovery clock restarts and the stuck clock keeps
                    // counting — this evaluation still gave no sign of recovery.
                    ModeDecision(
                        previous,
                        state.copy(recoverySessions = 0, repairStuckSessions = state.repairStuckSessions + 1),
                        diagnostics
                    )
                } else {
                    // Recovery must be sustained: LEAVE_REPAIR_SESSIONS recovery
                    // points release the plan from repair. An empty mistake ledger
                    // earns its points faster (EMPTY_LEDGER_RECOVERY_STEP); strong
                    // accuracy earns a point even while the ledger is still catching
                    // up, so a learner who is demonstrably accurate again is not
                    // trapped by a stale mistake list.
                    val step = when {
                        unresolvedMistakes == 0 -> EMPTY_LEDGER_RECOVERY_STEP
                        acc != null && acc >= LEAVE_REPAIR_ACC -> 1
                        else -> 0
                    }
                    val recovered = state.recoverySessions + step
                    if (recovered >= LEAVE_REPAIR_SESSIONS) {
                        ModeDecision(ControllerStrategyMode.PARETO_80_20, ModeState(), diagnostics)
                    } else if (step == 0) {
                        // Neither a relapse nor a recovery signal: hold repair and
                        // keep the stuck clock running.
                        ModeDecision(
                            previous,
                            state.copy(repairStuckSessions = state.repairStuckSessions + 1),
                            diagnostics
                        )
                    } else {
                        ModeDecision(
                            previous,
                            state.copy(recoverySessions = recovered, repairStuckSessions = 0),
                            diagnostics
                        )
                    }
                }
            }
            else -> {
                when {
                    target == previous -> ModeDecision(previous, ModeState(), diagnostics)
                    target == ControllerStrategyMode.INTENSIVE_REPAIR -> {
                        // Difficulty must persist before the whole plan becomes repair.
                        val requested = state.repairRequestSessions + 1
                        if (requested >= ENTER_REPAIR_SESSIONS) {
                            ModeDecision(ControllerStrategyMode.INTENSIVE_REPAIR, ModeState(), diagnostics)
                        } else {
                            ModeDecision(
                                previous,
                                state.copy(repairRequestSessions = requested, recoverySessions = 0),
                                diagnostics
                            )
                        }
                    }
                    // Exam sprint promotes on sustained rolling-window strength (>= MIN_WINDOW
                    // answers at >= ENTER_SPRINT_ACC), never on one lucky answer.
                    else -> ModeDecision(target, ModeState(), diagnostics)
                }
            }
        }
        return decision.copy(
            diagnostics = decision.diagnostics.copy(
                requiresReassessment = decision.state.repairStuckSessions >= STUCK_REASSESS_SESSIONS
            )
        )
    }

    private fun shouldRepair(unresolved: Int, acc: Float?, overallMastery: Float): Boolean {
        // Low accuracy requests repair on its own — mistakes or not.
        if (acc != null && acc < ENTER_REPAIR_ACC) return true
        // Strong accuracy in the same window vetoes repair via the mistake list: the ledger
        // is stale or already handled by normal review, not a whole-plan emergency.
        if (acc != null && acc >= ACCURACY_REPAIR_VETO) return false
        // Noisy-window guard: the mistake list can only pull the whole plan into repair
        // when the mastery estimate also says the learner is struggling.
        if (overallMastery >= MASTERY_REPAIR_CEILING) return false
        return unresolved >= ENTER_REPAIR_MISTAKES
    }
}
