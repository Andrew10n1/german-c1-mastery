package com.example

import com.example.domain.engine.RetellCoverage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RetellCoverageTest {
    private val ranks = mapOf("haben" to 30, "werden" to 20, "gestern" to 900, "regierung" to 1200, "entscheidung" to 1500, "flüchtlinge" to 4000)
    private val original = "Die Regierung hat gestern eine Entscheidung getroffen. Die Regierung will den Flüchtlingen helfen. Viele haben die Entscheidung begrüßt."

    @Test fun keyWordsSkipCommonAndShortWordsAndPutRepeatsFirst() {
        val keys = RetellCoverage.keyWords(original, ranks)
        assertTrue("haben is common", "haben" !in keys.map { it.lowercase() })
        assertTrue("Die is short", keys.none { it.length < 5 })
        assertEquals(setOf("Regierung", "Entscheidung"), keys.take(2).toSet())
    }

    @Test fun inflectedFormsCountAsUsed() {
        val r = RetellCoverage.score(original, "Es ging um Entscheidungen der Regierung.", ranks)
        assertTrue("Regierung" in r.used)
        assertTrue("Entscheidung" in r.used)
        assertTrue(r.missed.isNotEmpty())
        assertEquals(6, r.retellWords)
        assertTrue(r.percent in 1..99)
    }

    @Test fun emptyRetellingUsesNothing() {
        val r = RetellCoverage.score(original, "", ranks)
        assertEquals(0, r.used.size)
        assertEquals(0, r.percent)
    }
}

class RetellCoverageStemTest {
    @Test fun shortWordsNeverMatch() {
        org.junit.Assert.assertFalse(RetellCoverage.sameStem("Dienstag", "die"))
        assertTrue(RetellCoverage.sameStem("Entscheidung", "entscheidungen"))
    }
}
