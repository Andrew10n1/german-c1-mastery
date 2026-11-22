package com.example

import com.example.domain.vocabulary.VocabularyFrequencyRanker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabularyFrequencyRankerTest {

    private val ranker = VocabularyFrequencyRanker(
        mapOf(
            "ich" to 1,
            "das" to 3,
            "gehen" to 120,
            "debatte" to 4200,
            "zur" to 40,
            "stehen" to 300,
            "ausführlich" to 9500
        )
    )

    @Test
    fun `known word returns its rank`() {
        assertEquals(120, ranker.rankOf("gehen"))
    }

    @Test
    fun `rank lookup is case-insensitive for nouns`() {
        assertEquals(4200, ranker.rankOf("Debatte"))
    }

    @Test
    fun `unknown word sorts after every ranked word`() {
        assertEquals(Int.MAX_VALUE, ranker.rankOf("Fingerspitzengefühl"))
    }

    @Test
    fun `expression inherits its rarest known token`() {
        // "zur Debatte stehen": zur=40, stehen=300, debatte=4200 -> 4200
        assertEquals(4200, ranker.rankOfExpression("zur Debatte stehen"))
    }

    @Test
    fun `expression with no known tokens sorts last`() {
        assertEquals(Int.MAX_VALUE, ranker.rankOfExpression("Fingerspitzengefühl pur"))
    }

    @Test
    fun `ordering puts frequent expressions first with stable id ties`() {
        data class Card(val id: String, val expr: String)
        val cards = listOf(
            Card("c-rare", "ausführlich erläutern"),
            Card("c-common", "ich gehen"),
            Card("c-unknown", "Fingerspitzengefühl"),
            Card("c-mid", "zur Debatte stehen")
        )
        val ordered = ranker.orderByFrequency(cards, { it.expr }, { it.id })
        assertEquals(listOf("c-common", "c-mid", "c-rare", "c-unknown"), ordered.map { it.id })
    }

    @Test
    fun `asset json parses into a working ranker`() {
        val json = """{"meta":{"license":"CC-BY-SA-4.0"},"ranks":{"ich":1,"gehen":120}}"""
        val fromAsset = VocabularyFrequencyRanker.fromAssetJson(json)
        assertEquals(1, fromAsset.rankOf("ich"))
        assertEquals(120, fromAsset.rankOf("Gehen"))
    }

    @Test
    fun `introduction boost orders new cards by frequency and never exceeds its cap`() {
        val common = ranker.introductionBoost("ich gehen")
        val rare = ranker.introductionBoost("ausführlich erläutern")
        val unknown = ranker.introductionBoost("Fingerspitzengefühl")
        assertTrue(common > rare)
        assertTrue(common <= 8f)
        assertEquals(0f, unknown)
        // A new card (base urgency 38f) with the maximum boost must stay
        // below the urgency of any due card (>= 48f): frequency orders new
        // introduction, it never displaces retrievability scheduling.
        assertTrue(38f + common < 48f)
    }

    @Test
    fun `hyphenated compounds stay one token`() {
        val r = VocabularyFrequencyRanker(mapOf("kennenlernen" to 800, "kennen" to 200))
        assertEquals(800, r.rankOfExpression("kennenlernen"))
        assertTrue(r.rankOfExpression("sich kennenlernen") == 800)
    }
}
