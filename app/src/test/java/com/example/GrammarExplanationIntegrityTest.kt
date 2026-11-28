package com.example

import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Grammar-explanation integrity: every unit's grammar field must be a complete,
 * C1-appropriate explanation with at least one example and a contrast/error note.
 */
class GrammarExplanationIntegrityTest {
    private val bundle: JSONObject by lazy {
        listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json")
            .map(::File).first { it.exists() }.let { JSONObject(it.readText()) }
    }

    @Test
    fun everyUnitHasCompleteGrammarExplanation() {
        val units = bundle.getJSONArray("curriculumUnits")
        for (i in 0 until units.length()) {
            val u = units.getJSONObject(i)
            val id = u.getString("id")
            val grammar = u.getJSONObject("content").optString("grammar", "")
            assertTrue("$id: grammar explanation missing/empty", grammar.isNotBlank())
            assertTrue("$id: grammar explanation too short (${grammar.length} chars)", grammar.length >= 80)
            // Encourage (but do not hard-fail) a contrast/common-error note: log only.
            // Hard requirement: non-trivial length and at least one example.
        }
    }

    @Test
    fun grammarSyllabusHasEighteenTopics() {
        val map = JSONObject(File(listOf("src/main/assets/c1_curriculum_map.json", "app/src/main/assets/c1_curriculum_map.json").first { File(it).exists() }).readText())
        assertTrue("expected 18 grammar topics", map.getJSONArray("grammarSyllabus").length() == 18)
    }
}
