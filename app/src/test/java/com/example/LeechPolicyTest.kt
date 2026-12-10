package com.example

import com.example.domain.engine.FsrsPersonalizer.Review
import com.example.domain.engine.LeechPolicy
import com.example.domain.engine.LeechStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 10 Dec 2026 (20/10 item 4): chronically lapsed cards are suspended and routed to remediation instead of being rescheduled forever. */
class LeechPolicyTest {
    private fun log(card: String, grades: List<Int>, start: Long = 1_000L) =
        grades.mapIndexed { i, g -> Review(card, start + i * 1_000L, g) }

    @Test fun firstReviewGradedAgainIsNotALapse() {
        val s = LeechPolicy.stats(log("a", listOf(1, 3, 3))).single()
        assertEquals(0, s.lapses)
        assertEquals(3, s.reviews)
    }

    @Test fun sixLapsesMakeALeechAndHealthyCardsDoNot() {
        val leech = LeechPolicy.stats(log("a", listOf(3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3, 1))).single()
        assertEquals(6, leech.lapses)
        assertTrue(LeechPolicy.isLeech(leech))
        val fine = LeechPolicy.stats(log("b", listOf(3, 1, 3, 3, 3, 3, 3, 1, 3, 3, 3, 3, 3))).single()
        assertFalse(LeechPolicy.isLeech(fine))
    }

    @Test fun earlyFlagNeedsHalfOfReviewsToBeLapses() {
        assertTrue(LeechPolicy.isLeech(LeechPolicy.CardStats("a", reviews = 8, lapses = 4)))
        assertFalse(LeechPolicy.isLeech(LeechPolicy.CardStats("a", reviews = 12, lapses = 4)))
    }

    @Test fun storeSuspendsThenReleasesAfterAStreakAndRestartsTheCount() {
        val dir = File.createTempFile("leech", "").apply { delete(); mkdirs() }
        val store = LeechStore(dir)
        val reviews = log("a", listOf(3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3, 1)) + log("ok", listOf(3, 3, 3, 3), 50_000L)
        val fresh = store.refresh(reviews, nowMs = 100_000L)
        assertEquals(listOf("a"), fresh.map { it.cardId })
        assertEquals(setOf("a"), store.suspendedIds())
        assertTrue("a second scan does not suspend it again", store.refresh(reviews, 100_001L).isEmpty())

        assertFalse(store.recordRemediation("a", true))
        assertFalse(store.recordRemediation("a", true))
        assertFalse("a miss resets the streak", store.recordRemediation("a", false))
        assertFalse(store.recordRemediation("a", true))
        assertFalse(store.recordRemediation("a", true))
        assertTrue(store.recordRemediation("a", true, nowMs = 200_000L))
        assertTrue(store.suspendedIds().isEmpty())

        // After release only NEW lapses count: the old six no longer re-suspend the card at once.
        assertTrue(store.refresh(reviews, 200_001L).isEmpty())
        val relapse = reviews + log("a", listOf(1, 1, 1, 1, 1, 1), 300_000L)
        assertEquals(listOf("a"), store.refresh(relapse, 400_000L).map { it.cardId })
    }

    @Test fun learnerCanReleaseAtOnce() {
        val dir = File.createTempFile("leech", "").apply { delete(); mkdirs() }
        val store = LeechStore(dir)
        store.refresh(log("a", listOf(3, 1, 3, 1, 3, 1, 3, 1, 3, 1, 3, 1)), 10L)
        assertTrue(store.release("a", 20L))
        assertFalse(store.release("a", 21L))
        assertTrue(store.suspendedIds().isEmpty())
    }
}
