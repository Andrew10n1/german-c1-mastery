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
        state: ModeState = ModeState()
    ) = StrategyModePolicy.next(previous, mistakes, acc, answers, mastery, state)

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
        val d = next(repair, 0, 0.85f)
        assertEquals("One good session is never enough to leave repair", repair, d.mode)
        assertEquals(1, d.state.recoverySessions)
    }

    @Test fun sustainedRecoveryExitsRepair() {
        val s1 = next(repair, 0, 0.85f)
        val s2 = next(repair, 0, 0.85f, state = s1.state)
        val s3 = next(repair, 0, 0.85f, state = s2.state)
        assertEquals(repair, s2.mode)
        assertEquals("Recovery must be sustained, not a single good session", pareto, s3.mode)
        assertEquals(ModeState(), s3.state)
    }

    @Test fun relapseDuringRecoveryResetsTheCounter() {
        val s1 = next(repair, 0, 0.85f)
        // Relapse: mistakes spike again while recovering.
        val s2 = next(repair, 4, 0.55f, state = s1.state)
        assertEquals(repair, s2.mode)
        assertEquals("Recovery counter must restart after a relapse", 0, s2.state.recoverySessions)
        val s3 = next(repair, 0, 0.85f, state = s2.state)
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
}
