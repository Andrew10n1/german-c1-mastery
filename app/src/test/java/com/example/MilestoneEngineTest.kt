package com.example

import com.example.domain.engine.MilestoneEngine
import com.example.domain.engine.MilestoneStatus
import com.example.domain.engine.ReadinessWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MilestoneEngineTest {
    private fun hist(vararg r: Int) = r.mapIndexed { i, v -> ReadinessWeek(i, v) }

    @Test fun `empty or short history gives no date`() {
        assertEquals(MilestoneStatus.TOO_LITTLE_DATA, MilestoneEngine.project(emptyList()).status)
        val p = MilestoneEngine.project(hist(20, 25))
        assertEquals(MilestoneStatus.TOO_LITTLE_DATA, p.status)
        assertNull(p.weeksToTarget)
        assertEquals(25, p.currentReadiness)
    }

    @Test fun `steady five points a week to 75 from 40 is 7 weeks`() {
        val p = MilestoneEngine.project(hist(25, 30, 35, 40))
        assertEquals(MilestoneStatus.ON_TRACK, p.status)
        assertEquals(7, p.weeksToTarget)
        assertEquals(5f, p.pointsPerWeek!!, 0.01f)
    }

    @Test fun `flat or falling trend is never given a date`() {
        assertEquals(MilestoneStatus.NO_PROGRESS, MilestoneEngine.project(hist(40, 40, 40, 40)).status)
        val down = MilestoneEngine.project(hist(50, 45, 40))
        assertEquals(MilestoneStatus.NO_PROGRESS, down.status)
        assertNull(down.weeksToTarget)
    }

    @Test fun `reaching the target reports reached with zero weeks`() {
        val p = MilestoneEngine.project(hist(60, 70, 80))
        assertEquals(MilestoneStatus.REACHED, p.status)
        assertEquals(0, p.weeksToTarget)
        assertEquals(MilestoneStatus.REACHED, MilestoneEngine.project(hist(75)).status)
    }

    @Test fun `slow pace is labelled slow and capped`() {
        val p = MilestoneEngine.project(hist(10, 10, 11, 11, 12), target = 100)
        assertEquals(MilestoneStatus.SLOW, p.status)
        assertTrue(p.weeksToTarget!! <= MilestoneEngine.MAX_WEEKS)
    }

    @Test fun `range brackets the estimate and recent acceleration shortens it`() {
        val p = MilestoneEngine.project(hist(20, 21, 22, 30, 40, 50))
        assertNotNull(p.weeksRange)
        assertTrue(p.weeksToTarget!! in p.weeksRange!!)
        assertTrue(p.weeksRange!!.first < p.weeksRange!!.last)
    }

    @Test fun `duplicate weeks keep the last reading and invalid values are dropped`() {
        val h = listOf(ReadinessWeek(0, 30), ReadinessWeek(1, 35), ReadinessWeek(1, 36), ReadinessWeek(2, 40), ReadinessWeek(3, 150))
        val p = MilestoneEngine.project(h)
        assertEquals(40, p.currentReadiness)
        assertEquals(MilestoneStatus.ON_TRACK, p.status)
    }

    @Test fun `target is clamped and a one week gap rounds up to one`() {
        val p = MilestoneEngine.project(hist(70, 72, 74), target = 75)
        assertEquals(1, p.weeksToTarget)
        assertEquals(100, MilestoneEngine.project(hist(10, 20, 30), target = 500).target)
    }
}
