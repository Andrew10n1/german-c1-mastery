package com.example

import com.example.domain.engine.RetellDelivery
import com.example.domain.engine.WordAlignment
import com.example.domain.engine.WordAlignment.Status
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordAlignmentTest {
    private val target = "Die Regierung hat gestern eine Entscheidung getroffen."

    @Test fun perfectRepeatIsAllHit() {
        val r = WordAlignment.alignOrdered(target, "die regierung hat gestern eine entscheidung getroffen")
        assertTrue(r.entries.all { it.status == Status.HIT })
        assertEquals(100, r.percentHeard)
        assertTrue(r.extraWords.isEmpty())
    }

    @Test fun missedWordsAreNamedWithOriginalCase() {
        val r = WordAlignment.alignOrdered(target, "die regierung hat eine getroffen")
        assertEquals(listOf("gestern", "Entscheidung"), r.missed)
        assertEquals(71, r.percentHeard)
    }

    @Test fun differentEndingIsFormDiffersNotMissed() {
        val r = WordAlignment.alignOrdered(target, "die regierung hat gestern eine entscheidungen getroffen")
        assertEquals(emptyList<String>(), r.missed)
        assertEquals(1, r.formDiffers.size)
        assertEquals("Entscheidung", r.formDiffers[0].target)
        assertEquals("entscheidungen", r.formDiffers[0].heard)
    }

    @Test fun shortFunctionWordsDoNotStemMatch() {
        val r = WordAlignment.alignOrdered("die Dienst", "dienst")
        assertEquals(listOf("die"), r.missed)
    }

    @Test fun insertionsAndRestartsAreExtraWordsNotErrors() {
        val r = WordAlignment.alignOrdered("Ich gehe heute nach Hause", "ich ich gehe äh heute nach hause")
        assertTrue(r.missed.isEmpty())
        assertEquals(listOf("ich", "äh"), r.extraWords)
    }

    @Test fun wordOrderIsRespectedAndDeterministic() {
        val a = WordAlignment.alignOrdered("heute gehe ich nach Hause", "nach hause heute gehe ich")
        val b = WordAlignment.alignOrdered("heute gehe ich nach Hause", "nach hause heute gehe ich")
        assertEquals(a, b)
        assertTrue(a.missed.isNotEmpty())
    }

    @Test fun lowConfidenceMakesAnExactHitUnclear() {
        val r = WordAlignment.alignOrdered("Guten Morgen", "guten morgen", spokenConfidence = listOf(0.9f, 0.2f))
        assertEquals(listOf(Status.HIT, Status.UNCLEAR), r.entries.map { it.status })
        assertEquals(listOf("Morgen"), r.unclear)
    }

    @Test fun acousticFlagMakesAnExactHitUnclearButNeverRescuesAMiss() {
        val r = WordAlignment.alignOrdered("Guten Morgen Welt", "guten morgen", unclearTargets = setOf("morgen", "welt"))
        assertEquals(listOf(Status.HIT, Status.UNCLEAR, Status.MISSED), r.entries.map { it.status })
    }

    @Test fun emptySpeechMissesEverything() {
        val r = WordAlignment.alignOrdered(target, "")
        assertEquals(7, r.missed.size)
        assertEquals(0, r.percentHeard)
    }

    @Test fun unorderedCoverFindsKeysAnywhereAndByStem() {
        val r = WordAlignment.coverUnordered(listOf("Entscheidung", "Regierung", "Flüchtlinge"), "Es ging um Regierung und Entscheidungen")
        assertEquals(listOf(Status.FORM_DIFFERS, Status.HIT, Status.MISSED), r.entries.map { it.status })
        assertEquals(listOf("Flüchtlinge"), r.missed)
    }

    @Test fun nextStepNamesTheMissedWordsAndIsSingle() {
        val s = WordAlignment.nextStepShadowing(WordAlignment.alignOrdered(target, "die regierung hat eine getroffen"))
        assertTrue(s, "„gestern“" in s && "„Entscheidung“" in s)
        assertTrue("one step, one line", '\n' !in s)
    }

    @Test fun nextStepPriority() {
        assertTrue("nichts erkannt" in WordAlignment.nextStepShadowing(WordAlignment.alignOrdered(target, "")) || "nichts" in WordAlignment.nextStepShadowing(WordAlignment.alignOrdered(target, "")))
        assertTrue("Endung" in WordAlignment.nextStepShadowing(WordAlignment.alignOrdered(target, "die regierung hat gestern eine entscheidungen getroffen")))
        assertTrue("deutlicher" in WordAlignment.nextStepShadowing(WordAlignment.alignOrdered("Guten Morgen", "guten morgen", unclearTargets = setOf("morgen"))))
        assertTrue("nächsthöheren" in WordAlignment.nextStepShadowing(WordAlignment.alignOrdered("Guten Morgen", "guten morgen")))
    }

    @Test fun retellNextStep() {
        val missed = WordAlignment.coverUnordered(listOf("Regierung", "Flüchtlinge"), "die regierung")
        assertTrue("„Flüchtlinge“" in WordAlignment.nextStepRetell(missed))
        val all = WordAlignment.coverUnordered(listOf("Regierung"), "die regierung")
        assertTrue("vier bis sechs" in WordAlignment.nextStepRetell(all, RetellDelivery.LengthCheck.BELOW))
        assertTrue("höchstens sechs" in WordAlignment.nextStepRetell(all, RetellDelivery.LengthCheck.ABOVE))
        assertTrue("Tempo" in WordAlignment.nextStepRetell(all, RetellDelivery.LengthCheck.IN_RANGE))
    }
}
