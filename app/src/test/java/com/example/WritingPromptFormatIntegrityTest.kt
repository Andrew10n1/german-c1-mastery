package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.YearExpansionLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 1 Dec 2026 (Instinct): every bundled writing prompt must carry an explicit,
 * correct text-format classification (writingType). The loader's
 * inferWritingType is a fallback for future entries, not a substitute for
 * curated data - a wrong format shows the learner a wrong format badge and
 * distorts every format-based stat.
 *
 * Reads the actual bundled asset through the real loader, end to end.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class WritingPromptFormatIntegrityTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun assetPrompts(): List<Pair<String, String>> {
        val root = JSONObject(context.assets.open("c1_year_writing_prompts.json").bufferedReader().use { it.readText() })
        val arr = root.getJSONArray("writingPrompts")
        return (0 until arr.length()).map { i ->
            val w = arr.getJSONObject(i)
            w.getString("id") to w.optString("writingType")
        }
    }

    @Test
    fun `every bundled writing prompt declares an explicit writing type`() {
        val missing = assetPrompts().filter { it.second.isBlank() }.map { it.first }
        assertTrue("prompts without explicit writingType: $missing", missing.isEmpty())
    }

    @Test
    fun `writing formats span the Goethe C1 text-format spread`() {
        val declared = assetPrompts().map { it.second }.toSet()
        val required = setOf(
            "FORMAL_LETTER",        // Leserbrief
            "FORMAL_EMAIL",
            "FORMELLE_BESCHWERDE",
            "KOMMENTAR",
            "ARGUMENTATIVER_GASTBEITRAG",
            "STELLUNGNAHME",
            "POSITIONSPAPIER",
            "GRAFIKBESCHREIBUNG",
            "FORUMSBEITRAG",
            "EROERTERUNG"
        )
        val missing = required - declared
        assertTrue("format spread incomplete, missing: $missing (declared: $declared)", missing.isEmpty())
    }

    @Test
    fun `loader keeps the curated writing type and never falls back to the essay default`() {
        val loaded = YearExpansionLoader.load(context).writingPrompts.associateBy { it.id }
        assertTrue("expected >= 50 writing prompts, got ${loaded.size}", loaded.size >= 50)
        // Spot checks on prompts whose format lives only in promptDe text:
        assertEquals("FORMAL_EMAIL", loaded.getValue("w_schreiben_t2_04").writingType)
        assertEquals("POSITIONSPAPIER", loaded.getValue("w_schreiben_t1_07").writingType)
        assertEquals("FORMAL_LETTER", loaded.getValue("w_schreiben_t1_01").writingType)
        assertEquals("FORMELLE_BESCHWERDE", loaded.getValue("w_schreiben_t2_01").writingType)
        val essayDefault = loaded.filter { it.value.writingType == "ARGUMENTATIVE_ESSAY" }.map { it.key }
        assertTrue(
            "no prompt may collapse to the ARGUMENTATIVE_ESSAY fallback: $essayDefault",
            essayDefault.isEmpty()
        )
    }
}
