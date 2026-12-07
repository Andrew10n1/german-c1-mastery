package com.example.ui.screens

import com.example.audio.GermanPhonemeCategory
import com.example.audio.PhonemeStatus
import com.example.audio.PhonemeWordFeedback
import com.example.domain.engine.ShadowingCoverageScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Per-word marks, rings, haptics and the level meter of Nachsprechen (7 Dec 2026): pure logic. */
class ShadowingResultLogicTest {
    private val sentence = "Der Brief kam am Montag, kurz vor dem Mittag."

    private fun fb(word: String, status: PhonemeStatus) = PhonemeWordFeedback(
        word = word, targetPhonemeSpan = "ch", ipaSymbol = "ç", category = GermanPhonemeCategory.entries.first(),
        status = status, tipDe = "Tipp", scorePercent = 40
    )

    @Test fun aPerfectRepeatMarksEveryWordHeardAndKeepsPunctuation() {
        val words = ShadowingResultLogic.markWords(sentence, "der brief kam am montag kurz vor dem mittag")
        assertEquals(sentence.split(" "), words.map { it.text })
        assertTrue(words.all { it.mark == WordMark.HEARD })
    }

    @Test fun missedWordsAreMarkedInPlace() {
        val words = ShadowingResultLogic.markWords(sentence, "der brief am montag kurz vor dem")
        val missed = words.filter { it.mark == WordMark.MISSED }.map { it.text }
        assertEquals(listOf("kam", "Mittag."), missed)
    }

    @Test fun heardCountEqualsTheCoverageScorerMatchCount() {
        val spoken = "der brief ähm kam montag kurz dem mittag mittag"
        val words = ShadowingResultLogic.markWords(sentence, spoken)
        val report = ShadowingCoverageScorer.score(sentence, spoken)
        assertEquals(report.matchedTokenCount, ShadowingResultLogic.heardCount(words))
        assertEquals(report.referenceTokenCount, ShadowingResultLogic.scoredWordCount(words))
    }

    @Test fun silenceMarksEverythingMissed() {
        val words = ShadowingResultLogic.markWords(sentence, "")
        assertTrue(words.all { it.mark == WordMark.MISSED })
    }

    @Test fun caseAndPunctuationDoNotMatter() {
        val words = ShadowingResultLogic.markWords("Hallo, Welt!", "HALLO welt")
        assertTrue(words.all { it.mark == WordMark.HEARD })
    }

    @Test fun lonePunctuationIsNeutralAndNotScored() {
        val words = ShadowingResultLogic.markWords("Er kam - spät.", "er kam spät")
        assertEquals(WordMark.NEUTRAL, words[2].mark)
        assertEquals(3, ShadowingResultLogic.scoredWordCount(words))
        assertEquals(3, ShadowingResultLogic.heardCount(words))
    }

    @Test fun repeatedWordsAreMatchedInOrder() {
        val words = ShadowingResultLogic.markWords("ja ja nein", "ja nein")
        assertEquals(1, words.count { it.mark == WordMark.MISSED })
        assertEquals(WordMark.HEARD, words.last().mark)
    }

    @Test fun acousticStatusIsAttachedOnlyWhenAssessed() {
        val words = ShadowingResultLogic.markWords(
            sentence, "der brief kam am montag kurz vor dem mittag",
            listOf(fb("Brief", PhonemeStatus.FOCUS), fb("Mittag", PhonemeStatus.UNASSESSED), fb("Montag,", PhonemeStatus.CLEAR))
        )
        assertEquals(PhonemeStatus.FOCUS, words.first { it.text == "Brief" }.acoustic)
        assertEquals(PhonemeStatus.CLEAR, words.first { it.text == "Montag," }.acoustic)
        assertEquals(null, words.first { it.text == "Mittag." }.acoustic)
        assertEquals(null, words.first { it.text == "Der" }.acoustic)
    }

    @Test fun hasAcousticOnlyForFocusOrBorderline() {
        val clear = ShadowingResultLogic.markWords("Brief", "brief", listOf(fb("Brief", PhonemeStatus.CLEAR)))
        assertFalse(ShadowingResultLogic.hasAcoustic(clear))
        val focus = ShadowingResultLogic.markWords("Brief", "brief", listOf(fb("Brief", PhonemeStatus.BORDERLINE)))
        assertTrue(ShadowingResultLogic.hasAcoustic(focus))
    }

    @Test fun spokenSummaryNamesMissedWordsWithoutPunctuation() {
        val words = ShadowingResultLogic.markWords(sentence, "der brief am montag kurz vor dem")
        assertEquals("7 von 9 Wörtern erkannt. Nicht erkannt: kam, Mittag.", ShadowingResultLogic.markedSummaryDe(words))
    }

    @Test fun spokenSummaryHasNoMissedPartForAPerfectRepeat() {
        val words = ShadowingResultLogic.markWords("Gut", "gut")
        assertEquals("1 von 1 Wort erkannt.", ShadowingResultLogic.markedSummaryDe(words))
    }

    @Test fun ringFractionAndDescription() {
        assertEquals(0.83f, ShadowingResultLogic.ringFraction(83), 0.0001f)
        assertEquals(1f, ShadowingResultLogic.ringFraction(140), 0f)
        assertEquals(0f, ShadowingResultLogic.ringFraction(-5), 0f)
        assertEquals("Textabdeckung 83 Prozent", ShadowingResultLogic.ringDescriptionDe("Textabdeckung", 83))
    }

    @Test fun goldIsOnlyForMastery() {
        assertFalse(ShadowingResultLogic.isMastery(89))
        assertTrue(ShadowingResultLogic.isMastery(90))
    }

    @Test fun weakAttemptsGetATickNotAReject() {
        assertEquals(ResultHaptic.CONFIRM, ShadowingResultLogic.hapticFor(75))
        assertEquals(ResultHaptic.TICK, ShadowingResultLogic.hapticFor(74))
        assertEquals(ResultHaptic.TICK, ShadowingResultLogic.hapticFor(0))
    }

    @Test fun micLabelsFollowTheState() {
        assertEquals("Mikrofon bereit", ShadowingResultLogic.micLevelLabelDe(0.9f, listening = false))
        assertEquals("Kaum ein Signal, sprich lauter", ShadowingResultLogic.micLevelLabelDe(0.1f, listening = true))
        assertEquals("Pegel gut", ShadowingResultLogic.micLevelLabelDe(0.5f, listening = true))
        assertEquals("Sehr laut", ShadowingResultLogic.micLevelLabelDe(0.95f, listening = true))
    }

    @Test fun meterBarsStayInRangeAndGrowWithTheLevel() {
        val quiet = ShadowingResultLogic.meterBars(0.1f, true)
        val loud = ShadowingResultLogic.meterBars(0.9f, true)
        val idle = ShadowingResultLogic.meterBars(0.9f, false)
        assertEquals(18, quiet.size)
        assertTrue((quiet + loud + idle).all { it in 0.08f..1f })
        assertTrue(quiet.indices.all { loud[it] >= quiet[it] })
        assertTrue(idle.all { it == 0.08f })
    }
}
