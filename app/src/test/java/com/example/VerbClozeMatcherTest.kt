package com.example

import com.example.domain.vocabulary.FlashcardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cloze matching for separable and strong verbs (4 Dec 2026, Instinct). */
class VerbClozeMatcherTest {
    private fun answer(expr: String, sentence: String) = FlashcardEngine.makeCloze(expr, sentence)?.second

    @Test fun separableFiniteBlanksOnlyTheFiniteVerb() {
        val c = FlashcardEngine.makeCloze("anfangen", "Der Film fängt um acht Uhr an.")
        assertNotNull(c)
        assertEquals("fängt", c!!.second)
        assertTrue(c.first.endsWith("Uhr an."))
        assertTrue(!c.first.contains("fängt"))
    }
    @Test fun separablePreterite() = assertEquals("fing", answer("anfangen", "Ich fing früh an."))
    @Test fun separableParticipleAndZuInfinitive() {
        assertEquals("angefangen", answer("anfangen", "Er hat gestern angefangen."))
        assertEquals("anzufangen", answer("anfangen", "Es ist schwer, damit anzufangen."))
    }
    @Test fun separableSubordinateClauseKeepsPrefixAttached() = assertEquals("anfängt", answer("anfangen", "Ich weiß nicht, wann er anfängt."))
    @Test fun finiteWithoutPrefixLaterIsNotMatchedAsSeparable() {
        // "kommt" alone must not be taken for ankommen; the old key-word fallback decides (it blanks a word, never "kommt" via this matcher).
        val c = FlashcardEngine.makeCloze("ankommen", "Er kommt aus Berlin.")
        assertTrue(c == null || c.second != "kommt")
    }
    @Test fun strongVerbAblaut() {
        assertEquals("gingen", answer("gehen", "Wir gingen nach Hause."))
        assertEquals("gegangen", answer("gehen", "Sie ist früh gegangen."))
    }
    @Test fun inseparableStrongVerb() {
        assertEquals("verstand", answer("verstehen", "Sie verstand ihn nicht."))
        assertEquals("verstanden", answer("verstehen", "Ich habe es nie verstanden."))
    }
    @Test fun imperativeAndErForm() {
        assertEquals("Komm", answer("mitkommen", "Komm bitte mit."))
        assertEquals("aufgibt", answer("aufgeben", "Wer nie aufgibt, gewinnt."))
    }
    @Test fun weakSeparable() {
        assertEquals("stellt", answer("einstellen", "Die Firma stellt neue Leute ein."))
        assertEquals("eingestellt", answer("einstellen", "Sie hat ihn eingestellt."))
    }
    @Test fun konjunktivII() = assertEquals("käme", answer("kommen", "Wenn er käme, wäre es schön."))
    @Test fun nounsAndMultiWordExpressionsKeepOldBehaviour() {
        assertEquals("Die Ankunft", answer("die Ankunft", "Die Ankunft war um acht."))
        // exact phrase still wins over the verb matcher
        assertEquals("in Betracht ziehen", answer("in Betracht ziehen", "Wir müssen das in Betracht ziehen."))
    }
    @Test fun shortParticlesStillGetNoCloze() {
        assertEquals(null, FlashcardEngine.makeCloze("mal", "Komm mal her."))
    }
}
