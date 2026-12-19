package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowRoundStateTest {
    @Test fun retryReplacesOneSlotAndSkipDoesNotBecomeAScore() {
        val deck = listOf("one", "two", "three")
        val start = ShadowRoundState(deck)
        val first = start.record("one", 50).record("one", 90)
        assertEquals(listOf(90), first.coverage)
        assertEquals(first, first.record("two", 100))
        assertEquals(first, first.advance("two"))
        val last = first.advance("one").advance("two").record("three", 0)
        assertFalse(last.finished)
        assertEquals(listOf(90, 0), last.coverage)
        assertEquals(1, last.skipped)
        val completed = last.advance("three")
        assertTrue(completed.finished)
        assertEquals(completed, ShadowRoundState.restore(completed.save(), deck))
    }

    @Test fun changedDeckOrImpossibleSavedProgressNeverReusesAnotherCuesEvidence() {
        val deck = listOf("one", "two", "three")
        val start = ShadowRoundState(deck)
        assertEquals(start, ShadowRoundState.restore("one,two,three|2|one:75", deck))
        assertEquals(start, ShadowRoundState.restore("one,two,three|0|one:101", deck))
        assertEquals(start, ShadowRoundState.restore("one,two,three|0|one:-1", deck))
        val played = start.record("one", 75).advance("one")
        assertEquals(ShadowRoundState(listOf("new", "two", "three")), ShadowRoundState.restore(played.save(), listOf("new", "two", "three")))
    }
}
