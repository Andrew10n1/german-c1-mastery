package com.example

import com.example.domain.vocabulary.FlashcardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ExampleRotationTest {
    @Test fun `first meeting shows the card's own example`() {
        assertEquals("A", FlashcardEngine.exampleForMeeting("A", listOf("B", "C"), 0))
    }

    @Test fun `consecutive meetings rotate and wrap`() {
        val seq = (0..5).map { FlashcardEngine.exampleForMeeting("A", listOf("B", "C"), it) }
        assertEquals(listOf("A", "B", "C", "A", "B", "C"), seq)
        (0..4).forEach { assertNotEquals(seq[it], seq[it + 1]) }
    }

    @Test fun `no extras keeps the single example`() {
        assertEquals("A", FlashcardEngine.exampleForMeeting("A", emptyList(), 7))
    }

    @Test fun `blank and duplicate extras are dropped`() {
        val seq = (0..3).map { FlashcardEngine.exampleForMeeting("A", listOf(" ", "A", "B", "B"), it) }
        assertEquals(listOf("A", "B", "A", "B"), seq)
    }

    @Test fun `negative meeting counts as the first`() {
        assertEquals("A", FlashcardEngine.exampleForMeeting("A", listOf("B"), -3))
    }

    @Test fun `blank base with no extras falls back to the base`() {
        assertEquals("", FlashcardEngine.exampleForMeeting("", emptyList(), 2))
    }

    @Test fun `missing variants counts down to zero at the target`() {
        assertEquals(7, FlashcardEngine.missingExampleVariants("A", emptyList()))
        assertEquals(5, FlashcardEngine.missingExampleVariants("A", listOf("B", "C")))
        assertEquals(0, FlashcardEngine.missingExampleVariants("A", (1..12).map { "x$it" }))
    }
}
