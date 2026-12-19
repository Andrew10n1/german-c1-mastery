package com.example

import com.example.domain.engine.FsrsPersonalizer.Review
import com.example.domain.engine.LeechAction
import com.example.domain.engine.LeechPolicy
import com.example.domain.engine.LeechStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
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

    @Test fun exactRetryAndLaterStaleActionsCannotAdvanceTheStreakTwice() {
        val dir = kotlin.io.path.createTempDirectory("leech-exact").toFile()
        try {
            File(dir, "leeches.tsv").writeText("word\t1000\t6\t0\n")
            val first = LeechStore(dir).suspended().single()
            val remember = LeechStore.Attempt("one", first, LeechAction.REMEMBERED, 1100)
            assertNull(LeechStore(dir).reconcile(remember))
            val saved = LeechStore(dir).apply(remember)
            assertEquals(1, saved.streakAfter)
            assertEquals(saved, LeechStore(dir).reconcile(remember))
            assertEquals(saved, LeechStore(dir).apply(remember))
            assertFalse(LeechStore(dir).apply(remember.copy(action = LeechAction.MISSED)).applied)
            assertFalse(LeechStore(dir).apply(remember.copy(timeMs = 1101)).applied)
            assertFalse(LeechStore(dir).apply(remember.copy(id = "wrong-snapshot")).applied)
            assertEquals(1, LeechStore(dir).suspended().single().streak)
            val miss = remember.copy(id = "two", expected = saved.cards.single(), action = LeechAction.MISSED)
            val afterMiss = LeechStore(dir).apply(miss)
            assertEquals(0, afterMiss.streakAfter)
            assertFalse("A prior zero-streak snapshot is stale even though the count matches", LeechStore(dir).apply(remember).applied)
        } finally { dir.deleteRecursively() }
    }

    @Test fun releaseKeepsAnExactReceiptAndIgnoresUnrelatedFsrsStreams() {
        val dir = kotlin.io.path.createTempDirectory("leech-scope").toFile()
        try {
            val store = LeechStore(dir)
            val grades = listOf(3, 1, 1, 1, 1, 1, 1)
            val reviews = log("word", grades) + log("gram_dativ", grades) + log("pron_chunk", grades)
            val word = store.refresh(reviews, 9000).single()
            assertEquals("word", word.cardId)
            val release = LeechStore.Attempt("release", word, LeechAction.RETURN, 10000)
            val receipt = store.apply(release)
            assertTrue(receipt.applied && receipt.returned)
            assertEquals(receipt, LeechStore(dir).reconcile(release))
            assertEquals(receipt, LeechStore(dir).apply(release))
            assertTrue(LeechStore(dir).refresh(reviews, 10001).isEmpty())
            assertFalse(LeechStore(dir).apply(release.copy(id = "stale")).applied)
        } finally { dir.deleteRecursively() }
    }

    @Test fun malformedStorageIsNotAnEmptyQueueOrOverwrittenByAnAction() {
        val dir = kotlin.io.path.createTempDirectory("leech-corrupt").toFile()
        try {
            val cards = File(dir, "leeches.tsv")
            cards.writeText("word\t1000\t6\t1\nnot a valid row\n")
            val current = cards.readText()
            val store = LeechStore(dir)
            assertTrue(runCatching { store.suspended() }.isFailure)
            assertEquals(setOf("word"), store.suspendedIds())
            assertTrue(runCatching { store.release("word") }.isFailure)
            assertEquals(current, cards.readText())
        } finally { dir.deleteRecursively() }
    }
}
