package com.example

import com.example.data.curriculum.C1VisualModulesData
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** §18.1: all sixteen C1 grammar topics must have a teachable representation. */
class GrammarTopicCoverageTest {
    private val corpus: String by lazy {
        val map = JSONObject(File(listOf("src/main/assets/c1_curriculum_map.json", "app/src/main/assets/c1_curriculum_map.json").first { File(it).exists() }).readText())
        val bundle = JSONObject(File(listOf("src/main/assets/c1_repo_bundle.json", "app/src/main/assets/c1_repo_bundle.json").first { File(it).exists() }).readText())
        buildString {
            append(map.getJSONArray("grammarSyllabus").toString())
            val units = bundle.getJSONArray("curriculumUnits")
            for (i in 0 until units.length()) append(units.getJSONObject(i).getJSONObject("content").optString("grammar"))
            C1VisualModulesData.modules.forEach { append(it.title) }
        }.lowercase()
    }

    @Test
    fun allSixteenSpecGrammarTopicsAreRepresented() {
        val topics = mapOf(
            "Word order" to listOf("wortstellung", "satzklammer", "vorfeld", "verbendstellung", "preposed"),
            "Nebensätze" to listOf("nebensatz", "nebensätze", "preposed", "reported", "indirekte"),
            "Relativsätze" to listOf("relativsatz", "relativsätze", "wer", "was-relativ"),
            "Konjunktiv I" to listOf("konjunktiv i", "konjunktiv1"),
            "Konjunktiv II" to listOf("konjunktiv ii", "konjunktiv2", "irrealis", "würde"),
            "Passiv" to listOf("passiv", "passiversatz"),
            "Nominalisierung" to listOf("nominal", "nominalisierung"),
            "Partizipialkonstruktionen" to listOf("partizip", "partizipial"),
            "Präpositionen" to listOf("präposition", "praeposition"),
            "Verben mit Präpositionen" to listOf("verben mit präpositionen", "verb mit präposition"),
            "Adjektivdeklination" to listOf("adjektivdeklination", "adjektivdeklin"),
            "Konnektoren" to listOf("konnektor", "konzession", "obwohl", "trotz"),
            "Temporale Strukturen" to listOf("temporal", "zeit"),
            "Kausale Strukturen" to listOf("kausal", "deshalb", "folglich", "weil"),
            "Modal expressions" to listOf("modal", "konjunktiv", "möglichkeit"),
            "Idiomatic constructions" to listOf("idiomatisch", "kollokation", "nomen-verb", "redewendung")
        )
        val missing = topics.filter { (_, keywords) -> keywords.none { corpus.contains(it) } }.keys.toList()
        assertTrue("Unrepresented grammar topics: $missing", missing.isEmpty())
    }
}
