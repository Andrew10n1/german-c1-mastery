package com.example

import com.example.domain.model.ControllerStrategyMode
import com.example.domain.engine.StrategyModePolicy
import com.example.domain.engine.StrategyModePolicy.ModeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for repair-mode stability. The original bug: a single evaluation over the
 * threshold flipped the whole plan into or out of Intensive Repair, so a struggling learner
 * saw the mode oscillate session by session. The contract now requires persistence in both
 * directions (StrategyModePolicy.ENTER_REPAIR_SESSIONS / LEAVE_REPAIR_SESSIONS).
 */
class StrategyModePolicyTest {
    private val pareto = ControllerStrategyMode.PARETO_80_20
    private val repair = ControllerStrategyMode.INTENSIVE_REPAIR
    private val sprint = ControllerStrategyMode.EXAM_SPRINT

    private fun next(
        previous: ControllerStrategyMode,
        mistakes: Int,
        acc: Float?,
        answers: Int = 30,
        mastery: Float = 60f,
        state: ModeState = ModeState(),
        sigma: Float? = null
    ) = StrategyModePolicy.next(previous, mistakes, acc, answers, mastery, state, sigma)

    @Test fun oneBadSessionWithFewAnswersDoesNotSwitchMode() {
        val d = next(pareto, 2, 0.4f, answers = 6)
        assertEquals(pareto, d.mode)
        assertEquals(0, d.state.repairRequestSessions)
    }

    @Test fun oneBadEvaluationDoesNotEnterRepair() {
        // The old bug reproduced: one evaluation at 55% with 4 open mistakes flipped the plan.
        val d = next(pareto, 4, 0.55f)
        assertEquals("A single bad evaluation must not switch the plan", pareto, d.mode)
        assertEquals("...but it must be remembered as the first request", 1, d.state.repairRequestSessions)
    }

    @Test fun sustainedDifficultyEntersRepair() {
        val first = next(pareto, 4, 0.55f)
        val second = next(pareto, 4, 0.55f, state = first.state)
        assertEquals("Difficulty persisting across evaluations enters repair", repair, second.mode)
        assertEquals(ModeState(), second.state)
    }

    @Test fun healthyLearnerWithOccasionalMistakesNeverEntersRepair() {
        var state = ModeState()
        var mode = pareto
        // 10 sessions: 1-2 mistakes each, healthy accuracy. Never two repair-requests in a row.
        val mistakes = listOf(2, 1, 0, 2, 1, 2, 0, 1, 2, 1)
        for (m in mistakes) {
            val d = next(mode, m, 0.78f, state = state)
            mode = d.mode
            state = d.state
            assertEquals("Normal review handles individual mistakes", pareto, mode)
        }
    }

    @Test fun singleGoodSessionDoesNotExitRepair() {
        // One recovery point (a non-empty ledger cleared at strong accuracy) is never
        // enough to leave repair. An EMPTY ledger earns 2 points per clean evaluation —
        // see emptyLedgerRecoversInTwoCleanEvaluations.
        val d = next(repair, 1, 0.85f)
        assertEquals("One good session is never enough to leave repair", repair, d.mode)
        assertEquals(1, d.state.recoverySessions)
    }

    @Test fun emptyLedgerRecoversInTwoCleanEvaluations() {
        // Quicker recovery when the mistake list is fully empty: each clean evaluation
        // earns EMPTY_LEDGER_RECOVERY_STEP (2) points, so LEAVE_REPAIR_SESSIONS (3) is
        // reached on the second one.
        val s1 = next(repair, 0, 0.85f)
        assertEquals(repair, s1.mode)
        val s2 = next(repair, 0, 0.85f, state = s1.state)
        assertEquals(pareto, s2.mode)
    }

    @Test fun sustainedRecoveryExitsRepair() {
        // A stale ledger (still 1 open mistake) earns 1 point per evaluation, so recovery
        // takes the full LEAVE_REPAIR_SESSIONS evaluations.
        val s1 = next(repair, 1, 0.85f)
        val s2 = next(repair, 1, 0.85f, state = s1.state)
        val s3 = next(repair, 1, 0.85f, state = s2.state)
        assertEquals(repair, s2.mode)
        assertEquals("Recovery must be sustained, not a single good session", pareto, s3.mode)
        assertEquals(ModeState(), s3.state)
    }

    @Test fun relapseDuringRecoveryResetsTheCounter() {
        val s1 = next(repair, 1, 0.85f)
        // Relapse: mistakes spike again while recovering.
        val s2 = next(repair, 4, 0.55f, state = s1.state)
        assertEquals(repair, s2.mode)
        assertEquals("Recovery counter must restart after a relapse", 0, s2.state.recoverySessions)
        val s3 = next(repair, 1, 0.85f, state = s2.state)
        assertEquals(repair, s3.mode)
        assertEquals(1, s3.state.recoverySessions)
    }

    @Test fun midBandAccuracyKeepsRepairRequested() {
        // 0.65 is above the enter threshold but below the leave threshold: still repair.
        val d = next(repair, 1, 0.65f)
        assertEquals(repair, d.mode)
        assertEquals(0, d.state.recoverySessions)
    }

    @Test fun aSecondBadEvaluationAfterARecoveryRequestStillCountsTowardRepair() {
        // Window edge: exactly MIN_WINDOW answers count as evidence.
        val d = next(pareto, 0, 0.55f, answers = StrategyModePolicy.MIN_WINDOW)
        assertEquals(pareto, d.mode)
        assertEquals(1, d.state.repairRequestSessions)
    }

    @Test fun sprintNeedsSustainedStrengthAndLeavesGently() {
        assertEquals(sprint, next(pareto, 0, 0.85f, mastery = 76f).mode)
        assertEquals(pareto, next(pareto, 0, 0.85f, answers = 10, mastery = 76f).mode)
        assertEquals(sprint, next(sprint, 0, 0.78f, mastery = 71f).mode)
        assertEquals(pareto, next(sprint, 0, 0.70f, mastery = 71f).mode)
    }

    @Test fun highAccuracyVetoesMistakeListRepair() {
        // The recalibration: 83-95% accuracy learners with 3-5 open mistakes must stay in
        // normal review — the open list is handled by review, not whole-plan repair.
        for (acc in listOf(0.83f, 0.90f, 0.95f)) {
            for (m in 3..5) {
                val d = next(pareto, m, acc)
                assertEquals("acc=$acc mistakes=$m must stay in normal review", pareto, d.mode)
                assertEquals(0, d.state.repairRequestSessions)
            }
        }
    }

    @Test fun midAccuracyWithMistakesStillRequestsRepair() {
        val d = next(pareto, 4, 0.70f)
        assertEquals(pareto, d.mode)
        assertEquals("mid-band accuracy cannot veto the mistake list", 1, d.state.repairRequestSessions)
    }

    @Test fun lowAccuracyRequestsRepairEvenWithEmptyMistakeList() {
        val d = next(pareto, 0, 0.45f)
        assertEquals(1, d.state.repairRequestSessions)
        val second = next(pareto, 0, 0.45f, state = d.state)
        assertEquals("persistent low accuracy is repair, mistakes or not", repair, second.mode)
    }

    @Test fun stuckLearnerIsFlaggedForReassessmentNotTrappedSilently() {
        // A learner in repair who keeps failing: the EIGHTH unrecovered evaluation
        // itself must set the flag, not the ninth one. The flag is diagnostic only;
        // the plan still holds repair for a genuinely struggling learner.
        var state = next(pareto, 4, 0.55f).state
        state = next(pareto, 4, 0.55f, state = state).state
        var evaluationsInRepair = 1
        var d = next(repair, 4, 0.55f, state = state)
        while (!d.diagnostics.requiresReassessment) {
            assertEquals(repair, d.mode)
            d = next(repair, 4, 0.55f, state = d.state)
            evaluationsInRepair++
            assertTrue(
                "flag must appear by evaluation ${StrategyModePolicy.STUCK_REASSESS_SESSIONS}",
                evaluationsInRepair <= StrategyModePolicy.STUCK_REASSESS_SESSIONS
            )
        }
        assertEquals(
            "the evaluation reaching the stuck threshold must be flagged",
            StrategyModePolicy.STUCK_REASSESS_SESSIONS,
            evaluationsInRepair
        )
        assertEquals(StrategyModePolicy.STUCK_REASSESS_SESSIONS, d.state.repairStuckSessions)

        // A recovery signal clears the flag on that same evaluation, not one later.
        val recovering = next(repair, 0, 0.85f, state = d.state)
        assertEquals(false, recovering.diagnostics.requiresReassessment)
        assertEquals(0, recovering.state.repairStuckSessions)
    }

    @Test fun uncertainMasteryDoesNotSilentlyRelapseWhileRepair() {
        // mastery=70 with sigma=8 gives the optimistic bound 74 >= the repair ceiling (72),
        // so the recorded repair request is false. Relapse must use that same bound:
        // a stale mistake list alone must count as recovery when accuracy is strong.
        val d = next(repair, 4, 0.70f, mastery = 70f, sigma = 8f)
        assertEquals(false, d.diagnostics.requestsRepair)
        assertEquals("no relapse under an optimistic-but-uncertain estimate", repair, d.mode)
        assertEquals(1, d.state.recoverySessions)
        assertEquals(0, d.state.repairStuckSessions)
    }

    @Test fun diagnosticsRecordTheDecisionInputs() {
        val d = next(pareto, 3, 0.72f, answers = 25, mastery = 64f)
        assertEquals(64f, d.diagnostics.masteryEstimate, 0.001f)
        assertEquals(0.72f, d.diagnostics.observedAccuracy!!, 0.001f)
        assertEquals(25, d.diagnostics.windowAnswers)
        assertEquals(3, d.diagnostics.unresolvedMistakes)
        assertEquals(true, d.diagnostics.requestsRepair)
        assertEquals(false, d.diagnostics.requestsSprint)
        assertEquals(false, d.diagnostics.requiresReassessment)
    }
}
