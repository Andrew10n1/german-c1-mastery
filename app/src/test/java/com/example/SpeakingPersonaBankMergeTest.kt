package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SpeakingPersonaBankMergeTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private fun ids(asset: String, key: String): List<String> {
        val arr = JSONObject(context.assets.open(asset).bufferedReader().use { it.readText() }).getJSONArray(key)
        return (0 until arr.length()).map { arr.getJSONObject(it).getString("id") }
    }

    @Test
    fun speakingScenarios_mergedBatch_hasUniqueIds() {
        val ids = ids("c1_year_speaking_scenarios.json", "speakingScenarios")
        assertEquals(33, ids.size)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun personas_mergedBatch_hasUniqueIds() {
        val ids = ids("c1_field_personas.json", "personas")
        assertEquals(44, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.none { it.isBlank() })
    }

    @Test
    fun speakingPrompts_mergedBatch_hasUniqueIdsAndPhoneticWords() {
        val arr = JSONObject(context.assets.open("c1_speaking_prompts.json").bufferedReader().use { it.readText() })
            .getJSONArray("speakingPrompts")
        val ids = (0 until arr.length()).map { arr.getJSONObject(it).getString("id") }
        assertTrue(ids.size >= 62)
        assertEquals(ids.size, ids.toSet().size)
        (0 until arr.length()).map { arr.getJSONObject(it) }.forEach {
            assertTrue(it.getString("id"), it.getJSONArray("phoneticFocusWords").length() > 0)
        }
    }

    @Test
    fun writingPrompts_mergedBatch_hasUniqueIds() {
        val ids = ids("c1_year_writing_prompts.json", "writingPrompts")
        assertEquals(73, ids.size)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun speakingPromptCategoryCodes_areAscii() {
        val arr = JSONObject(context.assets.open("c1_speaking_prompts.json").bufferedReader().use { it.readText() })
            .getJSONArray("speakingPrompts")
        (0 until arr.length()).map { arr.getJSONObject(it).getString("category") }
            .filter { it == it.uppercase() && it.contains("_") }
            .forEach { assertTrue(it, it.all { c -> c.code < 128 }) }
    }
}
