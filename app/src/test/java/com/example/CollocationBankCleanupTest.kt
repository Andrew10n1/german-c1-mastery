package com.example

import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Guards for the cleaned collocation bank (4 Dec 2026, Instinct): no duplicates, review label kept, leading articles lowercase. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CollocationBankCleanupTest {
    private val root: JSONObject by lazy {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        JSONObject(ctx.assets.open("c1_collocations_bank.json").bufferedReader().use { it.readText() })
    }
    private val expressions: List<String> by lazy {
        val a = root.getJSONArray("collocations")
        (0 until a.length()).map { a.getJSONObject(it).getString("expression") }
    }

    @Test fun `bank keeps the pending human review label`() {
        assertEquals("pending human review", root.getString("review"))
        assertTrue(root.getString("provenance").contains("machine-written"))
    }

    @Test fun `no two entries share the same expression ignoring case and article`() {
        val art = Regex("^(der|die|das|den|dem|des|ein|eine|einen|einem|einer|eines)\\s+")
        val keys = expressions.map { art.replace(it.lowercase().trim(), "") }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun `leading articles and prepositions are lowercase`() {
        val bad = expressions.filter { it.substringBefore(' ') in setOf("Der", "Die", "Das", "Den", "Dem", "Ein", "Eine", "Einen", "Einem", "Einer", "Sich", "Etwas") }
        assertTrue("capitalised lead words: $bad", bad.isEmpty())
    }

    @Test fun `no bare pronoun plus verb entries remain`() {
        val weak = Regex("^(etwas|sich|jdn\\.?|jmdn\\.?|jemanden|jemandem)\\s+\\w+( (von|an|auf|über|um|für|mit|zu))?$")
        assertTrue(expressions.filter { weak.matches(it) }.isEmpty())
    }
}
