package com.example

import com.example.domain.engine.RetellDelivery
import com.example.domain.engine.RetellDelivery.LengthCheck
import com.example.domain.engine.RetellDelivery.Take
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetellDeliveryTest {
    @Test fun sentenceCountNeedsPunctuation() {
        assertNull(RetellDelivery.sentenceCount("es ging um eine entscheidung der regierung"))
        assertEquals(3, RetellDelivery.sentenceCount("Erstens ging es um Geld. Dann kam Streit! Am Ende blieb alles offen"))
        assertEquals(1, RetellDelivery.sentenceCount("Ein Satz..."))
    }

    @Test fun lengthCheckAgainstFourToSix() {
        assertEquals(LengthCheck.UNKNOWN, RetellDelivery.lengthCheck(null))
        assertEquals(LengthCheck.BELOW, RetellDelivery.lengthCheck(3))
        assertEquals(LengthCheck.IN_RANGE, RetellDelivery.lengthCheck(4))
        assertEquals(LengthCheck.IN_RANGE, RetellDelivery.lengthCheck(6))
        assertEquals(LengthCheck.ABOVE, RetellDelivery.lengthCheck(7))
    }

    @Test fun tempoUsesOnlyMeasuredTakes() {
        val words20 = List(20) { "wort" }.joinToString(" ")
        val r = RetellDelivery.analyze(
            listOf(
                Take(words20, 10f, listOf("äh")),
                Take(words20, null, emptyList()),
                Take(words20, 10f, listOf("ähm"))
            )
        )
        assertEquals(60, r.words)
        assertEquals(120, r.wordsPerMinute) // 40 words in 20 s
        assertEquals(listOf("äh", "ähm"), r.fillers)
    }

    @Test fun tooLittleMeasuredSpeechGivesNoTempo() {
        val r = RetellDelivery.analyze(listOf(Take("Das war kurz.", 2f, emptyList()), Take("Ohne Zeit.", null, emptyList())))
        assertNull(r.wordsPerMinute)
        assertEquals(5, r.words)
    }

    @Test fun emptyIsSafe() {
        val r = RetellDelivery.analyze(emptyList())
        assertEquals(0, r.words)
        assertNull(r.sentences)
        assertNull(r.wordsPerMinute)
    }
}
