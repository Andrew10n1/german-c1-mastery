package com.example.domain.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseDependencySemanticsTest {

    @Test
    fun `optimizer refine can proceed after any one comprehension phase`() {
        val dependencies = JourneyComposer.OPTIMIZER_DEPENDENCIES
        assertTrue(
            JourneyComposer.dependenciesSatisfied(
                phase = SessionPhase.REFINE,
                coveredPhases = setOf(SessionPhase.LISTEN),
                dependencies = dependencies
            )
        )
        assertTrue(
            JourneyComposer.dependenciesSatisfied(
                phase = SessionPhase.REFINE,
                coveredPhases = setOf(SessionPhase.INPUT),
                dependencies = dependencies
            )
        )
        assertTrue(
            JourneyComposer.dependenciesSatisfied(
                phase = SessionPhase.REFINE,
                coveredPhases = setOf(SessionPhase.DISCOVER),
                dependencies = dependencies
            )
        )
    }

    @Test
    fun `optimizer refine is not backfilled without comprehension context`() {
        assertFalse(
            JourneyComposer.dependenciesSatisfied(
                phase = SessionPhase.REFINE,
                coveredPhases = emptySet(),
                dependencies = JourneyComposer.OPTIMIZER_DEPENDENCIES
            )
        )
    }

    @Test
    fun `self contained optimizer phases have no dependency`() {
        assertTrue(
            JourneyComposer.dependenciesSatisfied(
                phase = SessionPhase.PRODUCE,
                coveredPhases = emptySet(),
                dependencies = JourneyComposer.OPTIMIZER_DEPENDENCIES
            )
        )
        assertTrue(
            JourneyComposer.dependenciesSatisfied(
                phase = SessionPhase.RETAIN,
                coveredPhases = emptySet(),
                dependencies = JourneyComposer.OPTIMIZER_DEPENDENCIES
            )
        )
    }
}
