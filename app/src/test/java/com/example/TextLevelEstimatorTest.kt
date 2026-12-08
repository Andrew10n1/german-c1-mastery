package com.example

import com.example.domain.engine.TextLevelEstimator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextLevelEstimatorTest {
    private val common = listOf("ich", "du", "er", "sie", "wir", "ist", "hat", "geht", "kommt", "heute", "gut", "haus", "mann", "frau", "kind", "und", "der", "die", "das", "nach")
    private val ranks: Map<String, Int> = common.mapIndexed { i, w -> w to i + 1 }.toMap()

    private val easy = (1..12).joinToString(" ") { "Ich gehe heute nach Haus. Er hat ein Kind und die Frau ist gut." }
    private val hard = (1..6).joinToString(" ") {
        "Die Bundesregierung verabschiedete gestern Abend ungeachtet erheblicher verfassungsrechtlicher Bedenken sämtlicher Oppositionsfraktionen " +
            "ein weitreichendes Gesetzespaket zur Neuordnung der Energieversorgungssicherheit, dessen Finanzierungsmechanismen umstritten bleiben."
    }

    @Test fun shortTextGivesNoGuess() {
        assertNull(TextLevelEstimator.estimate("Das ist kurz.", ranks))
    }

    @Test fun easyTextIsB2AndHardTextIsHigher() {
        val e = TextLevelEstimator.estimate(easy, ranks)!!
        val h = TextLevelEstimator.estimate(hard, ranks)!!
        assertEquals(TextLevelEstimator.Band.B2, e.band)
        assertTrue("hard text scores higher", h.score > e.score + 0.3)
        assertTrue("hard text is at least C1.2", h.band.ordinal >= TextLevelEstimator.Band.C1_2.ordinal)
    }

    @Test fun measuresAreReported() {
        val h = TextLevelEstimator.estimate(hard, ranks)!!
        assertNotNull(h)
        assertTrue(h.rareShare > 0.5)
        assertTrue(h.meanSentenceWords > 15.0)
        assertTrue(h.longWordShare > 0.1)
    }
}
