package com.example

import com.example.domain.model.C1VocabCard
import com.example.domain.vocabulary.FlashcardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashcardDerbAndParticleTest {
    @Test
    fun shortParticle_getsNoCloze_andNeverBlanksInsideAnotherWord() {
        // "eh" also occurs inside "geht"/"sehr"; a substring blank would cut those words.
        assertNull(FlashcardEngine.makeCloze("eh", "Ich gehe eh gleich zum Supermarkt."))
        assertNull(FlashcardEngine.makeCloze("na", "Na, wie war dein erster Arbeitstag?"))
        assertNull(FlashcardEngine.makeCloze("nur", "Lass dich nur nicht beeinflussen."))
    }

    @Test
    fun fourLetterParticle_stillGetsCloze() {
        val c = FlashcardEngine.makeCloze("eben", "Es regnet eben in Hamburg ziemlich oft.")
        assertNotNull(c)
        assertEquals("eben", c!!.second)
    }

    @Test
    fun derbRegister_marksCardDerb_andPlainColloquialDoesNot() {
        assertTrue(FlashcardEngine.isDerb("umgangssprachlich / derb"))
        assertFalse(FlashcardEngine.isDerb("umgangssprachlich / Alltag"))
        assertFalse(FlashcardEngine.isDerb("neutral / Alltag"))
    }

    @Test
    fun derbCard_staysInColloquialSlice_butIsFlaggedDerb() {
        val card = C1VocabCard(
            id = "t1", pillar = com.example.domain.model.C1Pillar.NOMEN_VERB,
            expression = "Schiss haben", grammarTag = "Redewendung",
            register = "umgangssprachlich / derb", meaningEn = "to be scared",
            exampleDe = "Vor dem Test hatte er richtig Schiss.", trapWarning = "", visualHint = "",
            diagramType = com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
        )
        val f = FlashcardEngine.buildCard(card)
        assertTrue(f.derb)
        assertEquals(FlashcardEngine.SLICE_COLLOQUIAL, f.slice)
    }

    @Test
    fun phrase_doesNotMatchInsideLongerWord_fallsBackToKeyWord() {
        val c = FlashcardEngine.makeCloze("der Teilnehmer", "Jeder Teilnehmer erhält ein Zertifikat.")
        assertNotNull(c)
        assertEquals("Teilnehmer", c!!.second)
        assertTrue(c.first.startsWith("Jeder "))
    }
}
