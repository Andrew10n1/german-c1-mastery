package com.example

import com.example.data.curriculum.SchreibenTaskLoader
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Schreiben task loader (4 Dec 2026, Instinct): inline fixtures plus the real 45-task asset. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SchreibenTaskLoaderTest {
    private fun item(id: String, points: String = """["a","b","c"]""") =
        """{"id":"$id","format":"LESERBRIEF","topicDe":"T","situationDe":"S","taskDe":"Schreiben Sie.","leitpunkteDe":$points,"minWords":150,"targetWords":"150-190","register":"formell",""" +
            """"criteria":[{"key":"k","labelDe":"K","maxPoints":5,"descriptorDe":"D"}],"label":"written by Instinct, not human-reviewed"}"""

    @Test fun validItemParses() {
        val r = SchreibenTaskLoader.parse(JSONArray("[${item("a")}]"))
        assertEquals(1, r.size)
        assertEquals("Leserbrief", r[0].formatDe)
        assertEquals("Brief, freie Übung", SchreibenTaskLoader.parse(JSONArray("[${item("c").replace("LESERBRIEF", "UEBUNG_BRIEF_FREI")}]"))[0].formatDe)
    }

    @Test fun modelAnswerMapsWhenPresentAndIsNullOtherwise() {
        val with = item("m").replace("\"label\"", "\"modelAnswer\":\"Sehr geehrte Damen und Herren, ...\",\"label\"")
        val blank = item("b").replace("\"label\"", "\"modelAnswer\":\"  \",\"label\"")
        val nul = item("n").replace("\"label\"", "\"modelAnswer\":null,\"label\"")
        val r = SchreibenTaskLoader.parse(JSONArray("[$with,$blank,$nul,${item("x")}]"))
        assertEquals("Sehr geehrte Damen und Herren, ...", r[0].modelAnswer)
        assertEquals(listOf(null, null, null), r.drop(1).map { it.modelAnswer })
        assertTrue(SchreibenTaskLoader.MODEL_LABEL_DE.contains("nicht von Menschen geprüft"))
    }

    @Test fun duplicateKeepsFirstAndEmptyPointsSkipped() {
        val r = SchreibenTaskLoader.parse(JSONArray("[${item("a")},${item("a")},${item("b", "[]")}]"))
        assertEquals(listOf("a"), r.map { it.id })
    }

    @Test fun realAssetHas45TasksWithFivePointsAndFourCriteria() {
        val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
        val r = SchreibenTaskLoader.parse(JSONArray(File(dir, SchreibenTaskLoader.FILE).readText()))
        assertEquals(45, r.size)
        r.forEach {
            assertEquals(it.id, 5, it.leitpunkteDe.size)
            assertTrue(it.id, it.minWords >= 200)
            assertTrue(it.id, it.inputDe != "null")
            assertEquals(it.id, 4, it.criteria.size)
        }
    }

    @Test fun realSourceAssetCarriesSourcedModelTextsAndTheTaskLabel() {
        val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
        val r = SchreibenTaskLoader.parse(JSONArray(File(dir, SchreibenTaskLoader.REAL_FILE).readText()))
        assertTrue(r.size >= 8)
        assertEquals(setOf("Erörterung", "Zusammenfassung"), r.map { it.formatDe }.toSet())
        r.forEach {
            assertTrue(it.id, it.modelReal)
            assertTrue(it.id, it.modelSourceDe!!.contains("CC BY-SA"))
            assertTrue(it.id, it.modelSourceUrl!!.startsWith("https://de.wikipedia.org/w/index.php?oldid="))
            assertEquals(it.id, SchreibenTaskLoader.REAL_LABEL_DE, it.labelDe)
            assertTrue(it.id, (it.modelAnswer ?: "").length > 300)
            // Wiki markup never reaches the learner.
            listOf("[[", "]]", "{{", "}}", "<ref", "px|", "Datei:").forEach { m -> assertTrue("${it.id} $m", !(it.modelAnswer!! + (it.sourceTextDe ?: "")).contains(m)) }
            if (it.format == "ZUSAMMENFASSUNG") assertTrue(it.id, (it.sourceTextDe ?: "").length > 1_500)
        }
    }

    @Test fun modelRealWithoutSourceIsNotTreatedAsReal() {
        val fake = item("f").replace("\"label\"", "\"modelAnswer\":\"Text\",\"modelReal\":true,\"label\"")
        val t = SchreibenTaskLoader.parse(JSONArray("[$fake]")).single()
        assertEquals(false, t.modelReal)
        assertEquals(SchreibenTaskLoader.LABEL_DE, t.labelDe)
    }
}
