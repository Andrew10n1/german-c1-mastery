package com.example

import com.example.domain.model.ControllerStrategyMode
import com.example.domain.engine.StrategyModePolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class StrategyModePolicyTest {
    private val pareto = ControllerStrategyMode.PARETO_80_20
    private val repair = ControllerStrategyMode.INTENSIVE_REPAIR
    private val sprint = ControllerStrategyMode.EXAM_SPRINT

    @Test fun oneBadSessionWithFewAnswersDoesNotSwitchMode() {
        assertEquals(pareto, StrategyModePolicy.next(pareto, 2, 0.4f, 6, 60f))
    }

    @Test fun sustainedLowAccuracyEntersRepair() {
        assertEquals(repair, StrategyModePolicy.next(pareto, 0, 0.55f, 30, 60f))
    }

    @Test fun repairHasHysteresis() {
        // 0.65 is above the enter threshold but below the leave threshold: stay in repair.
        assertEquals(repair, StrategyModePolicy.next(repair, 1, 0.65f, 30, 60f))
        assertEquals(pareto, StrategyModePolicy.next(repair, 1, 0.74f, 30, 60f))
        assertEquals(repair, StrategyModePolicy.next(repair, 2, 0.80f, 30, 60f))
    }

    @Test fun sprintNeedsSustainedStrengthAndLeavesGently() {
        assertEquals(sprint, StrategyModePolicy.next(pareto, 0, 0.85f, 30, 76f))
        assertEquals(pareto, StrategyModePolicy.next(pareto, 0, 0.85f, 10, 76f))
        assertEquals(sprint, StrategyModePolicy.next(sprint, 0, 0.78f, 30, 71f))
        assertEquals(pareto, StrategyModePolicy.next(sprint, 0, 0.70f, 30, 71f))
    }
}
