package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comeback mode (owner-approved 4 Dec 2026, Instinct): day-3/day-7 nudges,
 * 2-week catch-up, placement re-check only after ~4 weeks, 4-week relearning
 * queue old-before-new and capped, recall floor 0.7 + no new cards for 3 days
 * after short breaks, relearn pass after long ones (21-day switch is a config
 * parameter, model-interpolated).
 */
class ComebackPolicyTest {

    private val today = 1000L

    private fun activeDays(vararg days: Long) = days.toList()

    @Test
    fun `new user with no activity is never a comeback`() {
        val state = ComebackPolicy.analyze(emptyList(), today)
        assertEquals(ComebackPolicy.ReturnStage.NONE, state.stage)
        assertTrue(state.newCardsAllowed)
        assertFalse(state.placementRecheckSuggested)
    }

    @Test
    fun `active yesterday and today means no break`() {
        val state = ComebackPolicy.analyze(activeDays(today - 4, today - 1, today), today)
        assertEquals(ComebackPolicy.ReturnStage.NONE, state.stage)
        assertEquals(0, state.absenceDays)
        assertTrue(state.newCardsAllowed)
    }

    @Test
    fun `two day gap is a normal rest not a break`() {
        // Active today, inactive the 2 days before, active before that.
        val days = (990L..997L).toList() + listOf(today)
        val state = ComebackPolicy.analyze(days, today)
        assertEquals(ComebackPolicy.ReturnStage.NONE, state.stage)
        assertTrue(state.newCardsAllowed)
    }

    @Test
    fun `absence of five days is a day-3 tier comeback`() {
        val state = ComebackPolicy.analyze(activeDays(today - 5), today)
        assertEquals(5, state.absenceDays)
        assertEquals(ComebackPolicy.ReturnStage.COMEBACK, state.stage)
        assertEquals(ComebackPolicy.ReminderTier.DAY_3, state.reminderTier)
        assertFalse(state.placementRecheckSuggested)
    }

    @Test
    fun `absence of nine days is a day-7 tier comeback`() {
        val state = ComebackPolicy.analyze(activeDays(today - 9), today)
        assertEquals(ComebackPolicy.ReminderTier.DAY_7, state.reminderTier)
        assertEquals(ComebackPolicy.ReturnStage.COMEBACK, state.stage)
    }

    @Test
    fun `absence beyond the relearn switch is a relearn`() {
        val state = ComebackPolicy.analyze(activeDays(today - 25), today)
        assertEquals(ComebackPolicy.ReturnStage.RELEARN, state.stage)
        // 25 days is under the 28-day placement re-check line.
        assertFalse(state.placementRecheckSuggested)
    }

    @Test
    fun `break beyond four weeks suggests a placement re-check`() {
        val state = ComebackPolicy.analyze(activeDays(today - 35), today)
        assertEquals(ComebackPolicy.ReturnStage.RELEARN, state.stage)
        assertTrue(state.placementRecheckSuggested)
    }

    @Test
    fun `relearn switch is a config parameter`() {
        val config = ComebackPolicy.Config(relearnSwitchDays = 14)
        val state = ComebackPolicy.analyze(activeDays(today - 16), today, config)
        assertEquals(ComebackPolicy.ReturnStage.RELEARN, state.stage)
    }

    @Test
    fun `first days back after a short break block new cards`() {
        // 10-day break, back today.
        val days = activeDays(today - 11) + listOf(today)
        val state = ComebackPolicy.analyze(days, today)
        assertEquals(ComebackPolicy.ReturnStage.COMEBACK, state.stage)
        assertEquals(0, state.daysSinceReturn)
        assertFalse(state.newCardsAllowed)
    }

    @Test
    fun `new cards resume after three days back`() {
        // 10-day break ending 3 days ago, active every day since.
        val days = activeDays(today - 14) + listOf(today - 3, today - 2, today - 1, today)
        val state = ComebackPolicy.analyze(days, today)
        assertEquals(ComebackPolicy.ReturnStage.COMEBACK, state.stage)
        assertEquals(3, state.daysSinceReturn)
        assertTrue(state.newCardsAllowed)
    }

    @Test
    fun `relearn pass blocks new cards for the relearning window`() {
        // 30-day break, back today.
        val days = activeDays(today - 31) + listOf(today)
        val state = ComebackPolicy.analyze(days, today)
        assertEquals(ComebackPolicy.ReturnStage.RELEARN, state.stage)
        assertFalse(state.newCardsAllowed)
        assertTrue(state.placementRecheckSuggested)
    }

    @Test
    fun `catch-up plan spreads the backlog over two weeks under the daily cap`() {
        val plan = ComebackPolicy.catchUpPlan(backlogCount = 140, dailyCap = 20)
        assertEquals(14, plan.days)
        assertEquals(10, plan.perDay)
        assertEquals(140, plan.covered)
        assertEquals(0, plan.deferred)
    }

    @Test
    fun `catch-up plan defers what the cap cannot cover`() {
        val plan = ComebackPolicy.catchUpPlan(backlogCount = 500, dailyCap = 20)
        assertEquals(20, plan.perDay)
        assertEquals(280, plan.covered)
        assertEquals(220, plan.deferred)
    }

    @Test
    fun `relearning queue is old before new and capped`() {
        // Items aged 1..10 days; daily cap 2; 4-week window fits everything.
        val items = (1L..10L).toList()
        val plan = ComebackPolicy.relearningQueue(items, ageDaysOf = { it }, dailyCap = 2)
        assertEquals(5, plan.days.size)
        assertEquals(listOf(10L, 9L), plan.days.first())
        assertEquals(listOf(2L, 1L), plan.days.last())
        assertEquals(0, plan.deferredCount)
    }

    @Test
    fun `relearning queue never builds a backlog wall`() {
        val items = (1L..200L).toList()
        val plan = ComebackPolicy.relearningQueue(items, ageDaysOf = { it }, dailyCap = 3)
        assertEquals(28, plan.days.size)
        assertEquals(200 - 28 * 3, plan.deferredCount)
    }

    @Test
    fun `comeback ordering serves nearly-lost above the floor first`() {
        val items = listOf("secure" to 0.95f, "nearlyLost" to 0.72f, "lost" to 0.40f, "mid" to 0.85f)
        val ordered = ComebackPolicy.orderForComeback(items, retrievabilityOf = { it.second })
        // Ascending recall above the 0.7 floor; the below-floor card goes last.
        assertEquals(listOf("nearlyLost", "mid", "secure", "lost"), ordered.map { it.first })
    }

    @Test
    fun `comeback ordering respects a custom floor`() {
        val config = ComebackPolicy.Config(recallFloor = 0.80f)
        val items = listOf("a" to 0.95f, "b" to 0.72f, "c" to 0.85f)
        val ordered = ComebackPolicy.orderForComeback(items, retrievabilityOf = { it.second }, config = config)
        // b is below the 0.8 floor and defers to the end.
        assertEquals(listOf("c", "a", "b"), ordered.map { it.first })
    }


    @Test
    fun `nudges fire only on day 3 and day 7`() {
        assertEquals(ComebackPolicy.ReminderTier.NORMAL, ComebackPolicy.nudgeTierOnDay(2))
        assertEquals(ComebackPolicy.ReminderTier.DAY_3, ComebackPolicy.nudgeTierOnDay(3))
        assertEquals(ComebackPolicy.ReminderTier.NORMAL, ComebackPolicy.nudgeTierOnDay(5))
        assertEquals(ComebackPolicy.ReminderTier.DAY_7, ComebackPolicy.nudgeTierOnDay(7))
        assertEquals(ComebackPolicy.ReminderTier.NORMAL, ComebackPolicy.nudgeTierOnDay(8))
    }

    @Test
    fun `nudge copy is calm du-form without guilt words`() {
        assertEquals(null, ComebackPolicy.nudgeCopy(ComebackPolicy.ReminderTier.NORMAL))
        val banned = listOf("streak", "verpasst", "versäumt", "schade", "leider", "Serie", "Sie ", "Ihr ")
        for (tier in listOf(ComebackPolicy.ReminderTier.DAY_3, ComebackPolicy.ReminderTier.DAY_7)) {
            val (title, body) = ComebackPolicy.nudgeCopy(tier)!!
            val text = "$title $body"
            banned.forEach { assertFalse("$tier contains $it", text.contains(it, ignoreCase = true)) }
            assertTrue(text.contains("du") || text.contains("dein", ignoreCase = true))
        }
    }

    @Test
    fun `catch-up is offered after a break and for two weeks back only`() {
        assertTrue(ComebackPolicy.catchUpOffered(ComebackPolicy.analyze(activeDays(today - 6), today)))
        val back = ComebackPolicy.analyze(activeDays(today - 20) + listOf(today - 2, today - 1, today), today)
        assertTrue(ComebackPolicy.catchUpOffered(back))
        val late = ComebackPolicy.analyze(activeDays(today - 40) + (today - 20..today).toList(), today)
        assertFalse(ComebackPolicy.catchUpOffered(late))
        assertFalse(ComebackPolicy.catchUpOffered(ComebackPolicy.analyze(activeDays(today - 1, today), today)))
    }

    @Test
    fun `catch-up session size follows the plan with a floor of five`() {
        assertEquals(0, ComebackPolicy.catchUpSessionSize(0))
        assertEquals(3, ComebackPolicy.catchUpSessionSize(3))
        assertEquals(5, ComebackPolicy.catchUpSessionSize(30))
        assertEquals(10, ComebackPolicy.catchUpSessionSize(140))
        assertEquals(20, ComebackPolicy.catchUpSessionSize(900))
    }

    @Test
    fun `a fresh install with a couple of days of history is not a comeback`() {
        val state = ComebackPolicy.analyze(activeDays(today - 1, today), today)
        assertEquals(ComebackPolicy.ReturnStage.NONE, state.stage)
        assertTrue(state.newCardsAllowed)
        val first = ComebackPolicy.analyze(activeDays(today), today)
        assertEquals(ComebackPolicy.ReturnStage.NONE, first.stage)
        assertTrue(first.newCardsAllowed)
    }
}
