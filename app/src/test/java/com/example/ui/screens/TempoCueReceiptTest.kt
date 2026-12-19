package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TempoCueReceiptTest {
    @Test fun contiguousDecoderSamplesOverTheWholeCueCanUnlock() {
        val receipt = TempoCueReceipt(5_000, 8_000)
        assertFalse(receipt.sample(4_940, true))
        (5_180L..7_880L step 180).forEach { assertFalse(receipt.sample(it, true)) }
        assertTrue(receipt.sample(8_040, true))
    }

    @Test fun wrongStartSeekAndNonPlayingFinishCannotUnlock() {
        val wrongStart = TempoCueReceipt(5_000, 8_000)
        assertFalse(wrongStart.sample(4_100, true))
        assertFalse(wrongStart.sample(8_040, true))
        val jump = TempoCueReceipt(5_000, 8_000)
        (5_000L..5_480L step 120).forEach { assertFalse(jump.sample(it, true)) }
        assertFalse(jump.sample(8_040, true))
        val ended = TempoCueReceipt(5_000, 8_000)
        (5_000L..7_880L step 120).forEach { assertFalse(ended.sample(it, true)) }
        assertFalse(ended.sample(8_040, false))
    }
}
