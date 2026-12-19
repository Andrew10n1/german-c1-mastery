package com.example

import com.example.domain.engine.HumanReviewQueue
import com.example.domain.engine.HumanReviewStore
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewDecision
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewLine
import com.example.domain.engine.ReviewVerdict
import java.io.File
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 10 Dec 2026 (20/10 item 8): a few model-drafted items a day, one swipe each, approved ones flip provenance. */
class HumanReviewQueueTest {
    private fun item(id: String, bank: ReviewBank) = ReviewItem(id, bank, id, listOf(ReviewLine("Aufgabe", "x")))
    private val items = (1..8).map { item("gr_$it", ReviewBank.GRAMMAR) } + (1..8).map { item("sp_$it", ReviewBank.SPEAKING) }
    private val day = 86_400_000L * 20_000

    @Test fun todayInterleavesBanksAndStopsAtTheQuota() {
        val t = HumanReviewQueue.today(items, emptyMap(), day)
        assertEquals(HumanReviewQueue.DEFAULT_DAILY_QUOTA, t.size)
        assertEquals(listOf("gr_1", "sp_1", "gr_2", "sp_2", "gr_3"), t.map { it.id })
    }

    @Test fun decidedItemsLeaveTheQueueAndCountAgainstTodaysQuota() {
        val dir = File.createTempFile("review", "").apply { delete(); mkdirs() }
        val store = HumanReviewStore(dir)
        store.decide("gr_1", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, day + 10)
        store.decide("sp_1", ReviewBank.SPEAKING, ReviewVerdict.NEEDS_FIX, day + 20)
        val d = store.decisions()
        val t = HumanReviewQueue.today(items, d, day)
        assertEquals(3, t.size)
        assertFalse(t.any { it.id == "gr_1" || it.id == "sp_1" })
        // next day: the quota is fresh, decided items stay out
        val tomorrow = HumanReviewQueue.today(items, d, day + 86_400_000L)
        assertEquals(5, tomorrow.size)
        assertFalse(tomorrow.any { it.id == "gr_1" || it.id == "sp_1" })
        // used up today
        store.decide("gr_2", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, day + 30)
        store.decide("gr_3", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, day + 40)
        store.decide("gr_4", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, day + 50)
        assertTrue(HumanReviewQueue.today(items, store.decisions(), day).isEmpty())
    }

    @Test fun approvedIdsAreTheProvenanceFlipAndUndoTakesItBack() {
        val dir = File.createTempFile("review", "").apply { delete(); mkdirs() }
        val store = HumanReviewStore(dir)
        store.decide("gr_1", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, 1L)
        store.decide("gr_2", ReviewBank.GRAMMAR, ReviewVerdict.NEEDS_FIX, 2L)
        store.decide("sp_1", ReviewBank.SPEAKING, ReviewVerdict.APPROVED, 3L)
        assertEquals(setOf("gr_1"), store.approvedIds(ReviewBank.GRAMMAR))
        assertEquals(setOf("gr_1", "sp_1"), store.approvedIds())
        assertEquals(setOf("gr_2"), store.needsFixIds())
        assertEquals(HumanReviewStore(dir).decisions(), store.decisions()) // persisted
        assertTrue(store.undo("gr_1"))
        assertFalse(store.undo("gr_1"))
        assertTrue(store.approvedIds(ReviewBank.GRAMMAR).isEmpty())
        store.decide("gr_2", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, 9L) // a later verdict replaces the flag
        assertEquals(setOf("gr_2"), store.approvedIds(ReviewBank.GRAMMAR))
        assertTrue(store.needsFixIds().isEmpty())
    }

    @Test fun progressCountsPerBank() {
        val dir = File.createTempFile("review", "").apply { delete(); mkdirs() }
        val store = HumanReviewStore(dir)
        store.decide("gr_1", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, 1L)
        store.decide("gr_2", ReviewBank.GRAMMAR, ReviewVerdict.NEEDS_FIX, 2L)
        val g = HumanReviewQueue.progress(items, store.decisions(), ReviewBank.GRAMMAR)
        assertEquals(8, g.total); assertEquals(1, g.approved); assertEquals(1, g.needsFix); assertEquals(6, g.pending)
        assertEquals(16, HumanReviewQueue.progress(items, store.decisions()).total)
    }

    @Test fun eachAcknowledgementKeepsTheNextBankInStableOrder() {
        val d = ReviewDecision("gr_1", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, day + 1)
        assertEquals(listOf("sp_1", "gr_2", "sp_2", "gr_3"), HumanReviewQueue.today(items, mapOf(d.id to d), day).map { it.id })
    }

    @Test fun retryIsIdempotentAndAnOldUndoCannotRemoveANewerDecision() {
        val dir = kotlin.io.path.createTempDirectory("review-idempotent").toFile()
        try {
            val store = HumanReviewStore(dir)
            val original = ReviewDecision("gr_1", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, day + 1)
            val other = original.copy(verdict = ReviewVerdict.NEEDS_FIX, timeMs = day + 3)
            assertTrue(store.decideIfPending(original).applied)
            assertTrue(store.decideIfPending(original).applied)
            assertFalse(store.decideIfPending(other).applied)
            assertEquals(mapOf(original.id to original), store.decisions())
            assertTrue(store.undoIfUnchanged(original).applied)
            assertTrue(store.undoIfUnchanged(original).applied)
            assertTrue(store.decideIfPending(other).applied)
            assertFalse(store.undoIfUnchanged(original).applied)
            assertEquals(mapOf(other.id to other), HumanReviewStore(dir).decisions())
        } finally { dir.deleteRecursively() }
    }

    @Test fun malformedFileNeverBecomesAnEmptyQueueOrGetsOverwritten() {
        val dir = kotlin.io.path.createTempDirectory("review-invalid").toFile()
        try {
            val broken = dir.resolve("human_review_decisions.tsv").apply { writeText("partial record") }
            val store = HumanReviewStore(dir)
            assertTrue(runCatching { store.decisions() }.isFailure)
            assertTrue(runCatching {
                store.decideIfPending(ReviewDecision("gr_1", ReviewBank.GRAMMAR, ReviewVerdict.APPROVED, day))
            }.isFailure)
            assertEquals("partial record", broken.readText())
        } finally { dir.deleteRecursively() }
    }

    @Test fun localMidnightDoesNotBorrowTheMiddayDstOffset() {
        val noon = Instant.parse("2026-03-29T12:00:00Z").toEpochMilli()
        val midnight = HumanReviewQueue.dayStartMs(noon, ZoneId.of("Europe/Berlin"))
        assertEquals(Instant.parse("2026-03-28T23:00:00Z").toEpochMilli(), midnight)
    }

    @Test fun dayStartIsLocalMidnight() {
        val berlinWinter = 3_600_000
        val now = 1_796_652_300_000L // an arbitrary instant
        val start = HumanReviewQueue.dayStartMs(now, berlinWinter)
        assertTrue(start <= now && now - start < 86_400_000L)
        assertEquals(0L, Math.floorMod(start + berlinWinter, 86_400_000L))
    }
}
