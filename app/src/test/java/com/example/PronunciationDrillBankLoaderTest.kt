package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.PronunciationDrillBankLoader
import com.example.domain.engine.PronunciationDrillEngine
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PronunciationDrillBankLoaderTest {
    @Test
    fun shippedAsset_loadsAllDrillsWithKnownCategories() {
        val drills = PronunciationDrillBankLoader.load(ApplicationProvider.getApplicationContext())
        assertEquals(122, drills.size)
        assertEquals(drills.size, drills.map { it.word }.toSet().size)
    }

    @Test
    fun parse_skipsUnknownCategoryBlankAndDuplicates() {
        val j = JSONObject("""{"drills":[
          {"word":"a","ipa":"[a]","targetSpan":"a","category":"UMLAUT_ROUNDING","tipDe":"t"},
          {"word":"a","ipa":"[a]","targetSpan":"a","category":"UMLAUT_ROUNDING","tipDe":"t"},
          {"word":"b","ipa":"[b]","targetSpan":"b","category":"NOT_A_CATEGORY","tipDe":"t"},
          {"word":"c","ipa":"","targetSpan":"c","category":"ICH_ACH_CH","tipDe":"t"}]}""")
        assertEquals(listOf("a"), PronunciationDrillBankLoader.parse(j).map { it.word })
    }

    @Test
    fun engineMerge_extraDoesNotChangeDefaultAndSkipsCatalogWords() {
        val base = PronunciationDrillEngine.catalogDrills(1L)
        val extra = PronunciationDrillBankLoader.parse(JSONObject("""{"drills":[
          {"word":"über","ipa":"[yː]","targetSpan":"ü","category":"UMLAUT_ROUNDING","tipDe":"dup"},
          {"word":"Schülerx","ipa":"[yː]","targetSpan":"ü","category":"UMLAUT_ROUNDING","tipDe":"neu"}]}"""))
        val withExtra = PronunciationDrillEngine.catalogDrills(1L, extra)
        assertEquals(base.size + 1, withExtra.size)
        assertTrue(withExtra.first { it.word == "über" }.tipDe != "dup")
    }

    @Test
    fun seedQueue_isCappedAtTwelveAndCoversEveryCategory() {
        val extra = PronunciationDrillBankLoader.load(ApplicationProvider.getApplicationContext())
        val q = PronunciationDrillEngine.seedQueue(1L, extra)
        assertEquals(12, q.size)
        assertEquals(q.size, q.map { it.word }.toSet().size)
        assertEquals(com.example.audio.GermanPhonemeCategory.entries.size, q.map { it.category }.toSet().size)
    }
}
