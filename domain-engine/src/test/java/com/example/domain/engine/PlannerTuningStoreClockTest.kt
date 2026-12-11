package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Audit 2026-12-11 finding 6: a backwards clock change must not freeze the plan log. */
class PlannerTuningStoreClockTest {
    private fun tmp() = File.createTempFile("planner", "dir").let { it.delete(); it.mkdirs(); it }
    private val features = mapOf(C1SkillDomain.READING to SkillFeatures(0.1f, 0f, 0f, 0f))
    private val day = 86_400_000L

    @Test fun throttleStillBlocksWithinSixHours() {
        val s = PlannerTuningStore(tmp())
        assertTrue(s.appendPlanThrottled(10 * day, features))
        assertFalse(s.appendPlanThrottled(10 * day + 3_600_000L, features))
    }

    @Test fun planAfterClockMovedBackwardsIsStillLogged() {
        val s = PlannerTuningStore(tmp())
        assertTrue(s.appendPlanThrottled(20 * day, features))
        // The clock was corrected one day back: this is a new planning decision, not a duplicate of the future entry.
        assertTrue(s.appendPlanThrottled(19 * day, features))
        assertEquals(2, s.loadPlans().size)
    }
}
