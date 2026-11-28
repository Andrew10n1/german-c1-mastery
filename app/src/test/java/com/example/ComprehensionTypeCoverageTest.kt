package com.example

import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** §13.3: eleven comprehension question types must appear in the corpus. */
class ComprehensionTypeCoverageTest {
    private val corpus: String by lazy {
        val files = listOf(
            "c1_reading_passages.json", "c1_reading_passages_long.json",
            "c1_reading_passages_expansion.json", "c1_repo_bundle.json"
        )
        buildString {
            for (f in files) {
                val path = listOf("src/main/assets/$f", "app/src/main/assets/$f").first { File(it).exists() }
                val root = JSONObject(File(path).readText())
                append(root.toString().lowercase())
            }
        }
    }

    @Test
    fun allElevenSpecComprehensionTypesAreRepresented() {
        val types = mapOf(
            "Main idea" to listOf("global_understanding", "hauptaussage", "main idea"),
            "Specific detail" to listOf("detail_comprehension", "detail_understanding", "detail"),
            "Argument" to listOf("argument", "argumentation", "these"),
            "Inference" to listOf("inference", "infer", "schlu"),
            "Intention" to listOf("intention", "absicht"),
            "Tone" to listOf("author_tone", "ton", "tone"),
            "Implicit meaning" to listOf("implicit_meaning", "implizit"),
            "Vocabulary" to listOf("vocabulary_in_context", "wortschatz_kontext", "vokabel"),
            "Critical analysis" to listOf("critical", "kritik", "cross_text_synthesis"),
            "Summary" to listOf("summary", "zusammenfassung"),
            "Opinion" to listOf("opinion", "meinung", "haltung")
        )
        val missing = types.filter { (_, keywords) -> keywords.none { corpus.contains(it) } }.keys.toList()
        assertTrue("Unrepresented comprehension types: $missing", missing.isEmpty())
    }
}
