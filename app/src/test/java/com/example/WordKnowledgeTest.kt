package com.example

import com.example.domain.vocabulary.GermanWordTapTargets
import com.example.domain.vocabulary.KnownWordEntry
import com.example.domain.vocabulary.WordKnowledge
import com.example.domain.vocabulary.WordStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordKnowledgeTest {
    private val ranks = mapOf("der" to 1, "die" to 2, "und" to 3, "ist" to 4, "haus" to 300, "gehen" to 400, "gestern" to 900, "regierung" to 1400, "entscheidung" to 1600, "häuser" to 3000)

    private fun k(vararg e: KnownWordEntry) = WordKnowledge(e.toList(), ranks)
    private val stable = KnownWordEntry("Verantwortung", "Verantwortung", stabilityDays = 30f, repetitions = 4)
    private val fresh = KnownWordEntry("Bedeutung", "Bedeutung", stabilityDays = 2f, repetitions = 1)

    @Test fun frequentWordsAreAssumedKnownByRankCutoff() {
        val kn = k()
        assertEquals(WordStatus.ASSUMED_KNOWN, kn.statusOf("Regierung")) // 1400 <= 1500, capitalised noun lowercased
        assertEquals(WordStatus.UNKNOWN, kn.statusOf("Entscheidung")) // 1600 > 1500
        assertEquals(WordStatus.UNKNOWN, kn.statusOf("Zeitgeist")) // not in list
    }

    @Test fun savedWordIsLearnedOnlyWhenCardIsStable() {
        val kn = k(stable, fresh, KnownWordEntry("Neuland", "Neuland"))
        assertEquals(WordStatus.LEARNED, kn.statusOf("Verantwortung"))
        assertEquals(WordStatus.LEARNING, kn.statusOf("Bedeutung")) // stability 2 d
        assertEquals(WordStatus.LEARNING, kn.statusOf("neuland")) // never scheduled
    }

    @Test fun stableButSingleRepetitionIsStillLearning() {
        val kn = k(KnownWordEntry("Wert", "Wert", stabilityDays = 40f, repetitions = 1))
        assertEquals(WordStatus.LEARNING, kn.statusOf("Wert"))
    }

    @Test fun savedLemmaMatchesRegularInflections() {
        val kn = k(KnownWordEntry("Verantwortung", "Verantwortung", 30f, 4))
        assertEquals(WordStatus.LEARNED, kn.statusOf("Verantwortungen"))
        val verb = k(KnownWordEntry("beschließen", "beschließen", 30f, 4), KnownWordEntry("beantragen", "beantragen", 30f, 4))
        assertEquals(WordStatus.LEARNED, verb.statusOf("beantragt"))
        assertEquals(WordStatus.LEARNED, verb.statusOf("beantragte"))
    }

    @Test fun irregularFormsAreNotGuessed() {
        val kn = k(KnownWordEntry("beschließen", "beschließen", 30f, 4))
        assertEquals(WordStatus.UNKNOWN, kn.statusOf("beschloss")) // documented limit
    }

    @Test fun directEntryBeatsGeneratedInflectionOfAnotherWord() {
        // "Wertes" would be an inflection of "Wert" (learned) but the learner saved it directly as still learning.
        val kn = k(KnownWordEntry("Wert", "Wert", 30f, 4), KnownWordEntry("Wertes", "Wertes", 1f, 0))
        assertEquals(WordStatus.LEARNING, kn.statusOf("Wertes"))
    }

    @Test fun umlautsAndEszettSurviveCaseFolding() {
        val kn = k(KnownWordEntry("Größe", "Größe", 30f, 3), KnownWordEntry("Übung", "Übung", 30f, 3))
        assertEquals(WordStatus.LEARNED, kn.statusOf("GRÖßE"))
        assertEquals(WordStatus.LEARNED, kn.statusOf("übung"))
        assertEquals(WordStatus.LEARNED, kn.statusOf("Übung"))
    }

    @Test fun hyphenatedCompoundIsKnownWhenAllPartsAre() {
        val kn = k(stable)
        assertEquals(WordStatus.ASSUMED_KNOWN, kn.statusOf("Haus-Gehen"))
        assertEquals(WordStatus.UNKNOWN, kn.statusOf("Haus-Zeitgeist"))
        assertEquals(WordStatus.LEARNING, k(fresh).statusOf("Haus-Bedeutung")) // one part still learning
    }

    @Test fun hyphenatedTokenIsOneWordWithSpansMatchingTapTargets() {
        val text = "Die E-Mail ist da – Haus-Gehen, aber auch l'été."
        val mine = WordKnowledge.tokenize(text).map { Triple(it.first, it.second, it.third) }
        val tap = GermanWordTapTargets.inText(text).filter { t -> t.word.count { it.isLetter() } >= 2 }.map { Triple(it.word, it.start, it.endExclusive) }
        assertEquals(tap, mine)
        assertTrue(mine.any { it.first == "E-Mail" })
    }

    @Test fun digitsPunctuationAndSingleLettersAreNotWords() {
        val a = k().analyze(listOf("Er kam 2024 um 5 Uhr – a b c! 100%"))
        assertEquals(listOf("Er", "kam", "um", "Uhr"), a.paragraphs[0].map { it.word })
    }

    @Test fun percentCountsRunningWordsAndRoundsAndIgnoresLearning() {
        // tokens: die(assumed) Haus(assumed) und(assumed) Verantwortung(learned) Bedeutung(learning) Zeitgeist(unknown)
        val a = k(stable, fresh).analyze(listOf("Die Haus und Verantwortung Bedeutung Zeitgeist"))
        assertEquals(6, a.total)
        assertEquals(1, a.learned); assertEquals(1, a.learning); assertEquals(3, a.assumedKnown); assertEquals(1, a.unknown)
        assertEquals(67, a.percentKnown) // (1+3)/6 = 66.67 -> 67
    }

    @Test fun repeatsCountAsRunningWordsButOnceAsUniqueUnknown() {
        val a = k().analyze(listOf("Zeitgeist Zeitgeist zeitgeist und"))
        assertEquals(4, a.total); assertEquals(3, a.unknown); assertEquals(1, a.uniqueUnknown)
        assertEquals(25, a.percentKnown)
    }

    @Test fun emptyTextHasNoPercentAndNoRanges() {
        assertNull(k().analyze(listOf("", "  123 …")).percentKnown)
        assertNull(k().analyze(emptyList()).percentKnown)
    }

    @Test fun unknownRangesAreUtf16OffsetsPerParagraph() {
        val a = k().analyze(listOf("Die Zeitgeist-Frage", "Haus Ärger"))
        assertEquals(listOf(4 to 19), a.unknownRanges(0)) // "Zeitgeist-Frage" is one hyphenated token
        assertEquals(listOf(5 to 10), a.unknownRanges(1))
        assertEquals(emptyList<Pair<Int, Int>>(), a.unknownRanges(7))
    }

    @Test fun capitalisedSentenceStartMatchesLowercaseFrequency() {
        assertEquals(WordStatus.ASSUMED_KNOWN, k().statusOf("Gestern"))
    }

    @Test fun rareInflectionOfCommonWordIsAKnownLimit() {
        assertEquals(WordStatus.UNKNOWN, k().statusOf("Häuser")) // rank 3000 in this list; no lemma lookup for frequency
    }

    @Test fun repeatedAnalysisIsCachedAndIdentical() {
        val kn = k(stable)
        val p = listOf("Die Verantwortung ist groß")
        assertTrue(kn.analyze(p) === kn.analyze(p))
    }

    @Test fun cutoffIsConfigurable() {
        val strict = WordKnowledge(emptyList(), ranks, assumedKnownRank = 100)
        assertEquals(WordStatus.UNKNOWN, strict.statusOf("haus"))
        assertEquals(WordStatus.ASSUMED_KNOWN, strict.statusOf("die"))
    }
}
