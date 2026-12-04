package com.example

import com.example.audio.GermanPhonemeAnalyzer
import com.example.audio.GermanPhonemeCategory
import com.example.domain.engine.PronunciationDrillEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Four new phoneme categories, 4 Dec 2026 (Instinct): enum, analyzer rules and the drill bank agree. */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35])
class PhonemeEnumExtensionTest {
    private fun categoryOf(word: String) =
        GermanPhonemeAnalyzer.analyzeTranscriptAndAudio(word).wordBreakdown.firstOrNull { it.word.equals(word, true) }?.category

    @Test fun enumHasNineUniqueIds() {
        assertEquals(9, GermanPhonemeCategory.entries.size)
        assertEquals(9, GermanPhonemeCategory.entries.map { it.id }.toSet().size)
        assertTrue(GermanPhonemeCategory.entries.all { it.labelDe.isNotBlank() && it.articulationTipDe.isNotBlank() })
    }

    @Test fun analyzerClassifiesNewCategories() {
        assertEquals(GermanPhonemeCategory.AUSLAUTVERHAERTUNG, categoryOf("Hund"))
        assertEquals(GermanPhonemeCategory.Z_TS, categoryOf("Zeit"))
        assertEquals(GermanPhonemeCategory.W_V, categoryOf("Wein"))
        assertEquals(GermanPhonemeCategory.VOWEL_LENGTH, categoryOf("Boot"))
    }

    @Test fun existingClassificationsUnchanged() {
        assertEquals(GermanPhonemeCategory.ICH_ACH_CH, categoryOf("ich"))
        assertEquals(GermanPhonemeCategory.UMLAUT_ROUNDING, categoryOf("über"))
        assertEquals(GermanPhonemeCategory.INITIAL_SP_ST_CLUSTERS, categoryOf("Sport"))
    }

    @Test fun reportScoresEveryCategory() {
        val r = GermanPhonemeAnalyzer.analyzeTranscriptAndAudio("Zeit Wein")
        assertEquals(GermanPhonemeCategory.entries.toSet(), r.categoryScores.map { it.category }.toSet())
    }

    @Test fun seedQueueNowCoversAllNineCategories() {
        val extra = com.example.data.curriculum.PronunciationDrillBankLoader.load(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        assertEquals(9, extra.map { it.category }.toSet().size)
        assertEquals(9, PronunciationDrillEngine.seedQueue(1L, extra).map { it.category }.toSet().size)
    }
}
