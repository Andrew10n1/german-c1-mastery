package com.example

import com.example.data.curriculum.ExamMockLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parser tests for the Modelltest loader (4 Dec 2026, Instinct). The JSON below is a hand-written
 * inline fixture, not exam content: the machine-written mock assets stay uncommitted per the owner
 * directive, and human free-licence replacements will carry licence + sourceUrl attribution.
 * Robolectric runner because the loader logs through android.util.Log on its skip paths.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ExamMockLoaderTest {

    private fun root(vararg mocks: String) = JSONObject("""{"mocks":[${mocks.joinToString(",")}]}""")

    @Test
    fun validMockParsesEverySkill() {
        val mocks = ExamMockLoader.parse(root(MOCK_JSON), JSONObject(ANSWERS_JSON))
        assertEquals(1, mocks.size)
        val m = mocks[0]
        assertEquals("Modelltest 1", m.titleDe)
        assertEquals(4, m.lesen.size)
        assertEquals(5, m.hoeren.size)
        assertEquals(2, m.schreiben.size)
        assertEquals(2, m.sprechen.size)
        assertEquals(4, m.lesenItemCount)
        assertEquals(5, m.hoerenItemCount)
    }

    @Test
    fun hoerenMaxPlaysFollowsEinmalZweimal() {
        val m = ExamMockLoader.parse(root(MOCK_JSON), null)[0]
        val byTeil = m.hoeren.groupBy({ it.teil }, { it.maxPlays })
        assertEquals(listOf(2), byTeil[1])
        assertEquals(listOf(1), byTeil[2])
        assertEquals(listOf(1, 1), byTeil[3])
        assertEquals(listOf(2), byTeil[4])
        assertTrue(m.lesen.all { it.maxPlays == null })
    }

    @Test
    fun hoerenTeil3SplitsPerAbschnitt() {
        val m = ExamMockLoader.parse(root(MOCK_JSON), null)[0]
        val t3 = m.hoeren.filter { it.teil == 3 }
        assertEquals(listOf("goethe_c1_mock_01_h3_1", "goethe_c1_mock_01_h3_2"), t3.map { it.id })
        assertEquals(listOf("Teil 3: Abschnitt 1", "Teil 3: Abschnitt 2"), t3.map { it.titleDe })
        assertTrue(t3.all { it.questions.size == 1 })
    }

    @Test
    fun licenceAndSourceUrlReachTheTasks() {
        val m = ExamMockLoader.parse(root(MOCK_JSON), null)[0]
        assertEquals("CC BY-SA 4.0", m.lesen[0].licence)
        assertEquals("https://example.org/t1", m.lesen[0].sourceUrl)
        assertEquals("CC BY 4.0", m.schreiben[0].licence)
        assertEquals("https://example.org/s1", m.schreiben[0].sourceUrl)
        assertNull(m.lesen[1].licence)
        assertNull(m.sprechen[0].licence)
        assertNull(m.sprechen[0].sourceUrl)
    }

    @Test
    fun modelAnswersAttachWhenPresent() {
        val m = ExamMockLoader.parse(root(MOCK_JSON), JSONObject(ANSWERS_JSON))[0]
        assertEquals("Muster Eins", m.schreiben[0].modelDe)
        assertEquals("Muster Zwei", m.schreiben[1].modelDe)
        assertEquals("Skizze", m.sprechen[0].modelDe)
        assertEquals("Beispiel", m.sprechen[1].modelDe)
    }

    @Test
    fun missingAnswersFileLeavesModelsNull() {
        val m = ExamMockLoader.parse(root(MOCK_JSON), null)[0]
        assertTrue(m.schreiben.all { it.modelDe == null })
        assertTrue(m.sprechen.all { it.modelDe == null })
    }

    @Test
    fun badMockIsSkippedAndOthersSurvive() {
        val bad = """{"mockId":"goethe_c1_mock_99"}"""
        assertTrue(ExamMockLoader.parse(root(bad), null).isEmpty())
        val mixed = ExamMockLoader.parse(root(bad, MOCK_JSON), null)
        assertEquals(listOf("goethe_c1_mock_01"), mixed.map { it.id })
    }

    @Test
    fun duplicateMockIdKeepsFirst() {
        assertEquals(1, ExamMockLoader.parse(root(MOCK_JSON, MOCK_JSON), null).size)
    }

    private companion object {
        const val MOCK_JSON = """
{
  "mockId": "goethe_c1_mock_01",
  "lesen": {
    "teil1": {
      "titel": "Teil 1", "aufgabeDe": "Lesen Sie den Text.", "text": "Platzhaltertext.",
      "licence": "CC BY-SA 4.0", "sourceUrl": "https://example.org/t1",
      "items": [{"nr": 1, "options": ["a", "b", "c"], "correctIndex": 1}]
    },
    "teil2": {
      "titel": "Teil 2", "aufgabeDe": "Lesen Sie den Text.", "text": "Platzhaltertext.",
      "items": [{"nr": 1, "frage": "Frage?", "options": ["a", "b", "c"], "correctIndex": 0}]
    },
    "teil3": {
      "titel": "Teil 3", "aufgabeDe": "Ergänzen Sie.", "text": "Lücke [1].",
      "saetze": {"A": "Satz A", "B": "Satz B", "C": "Satz C"},
      "items": [{"nr": 1, "correct": "A"}]
    },
    "teil4": {
      "titel": "Teil 4", "aufgabeDe": "Ordnen Sie zu.",
      "beitraege": {
        "A": {"autor": "Anna", "text": "Text A"},
        "B": {"autor": "Ben", "text": "Text B"}
      },
      "items": [{"nr": 1, "aussage": "Aussage.", "correct": "B"}]
    }
  },
  "hoeren": {
    "teil1": {
      "aufgabeDe": "Hören Sie.", "hoerenDe": "Sie hören den Text zweimal.", "transkript": "T.",
      "buecher": {"A": "Buch A", "B": "Buch B"},
      "items": [{"nr": 1, "aussage": "Aussage.", "correct": "A"}]
    },
    "teil2": {
      "aufgabeDe": "Hören Sie.", "hoerenDe": "Sie hören den Text einmal.", "transkript": "T.",
      "items": [{"nr": 1, "frage": "Frage?", "options": ["a", "b", "c"], "correctIndex": 2}]
    },
    "teil3": {
      "aufgabeDe": "Hören Sie.", "hoerenDe": "Sie hören jeden Abschnitt einmal.",
      "abschnitte": [{"nr": 1, "transkript": "T1."}, {"nr": 2, "transkript": "T2."}],
      "items": [
        {"nr": 1, "frage": "F1?", "options": ["a", "b", "c"], "correctIndex": 0},
        {"nr": 2, "frage": "F2?", "options": ["a", "b", "c"], "correctIndex": 1}
      ]
    },
    "teil4": {
      "aufgabeDe": "Hören Sie.", "hoerenDe": "Sie hören den Vortrag zweimal.", "transkript": "T.",
      "items": [{"nr": 1, "frage": "Frage?", "options": ["a", "b", "c"], "correctIndex": 0}]
    }
  },
  "schreiben": {
    "teil1": {
      "typ": "E-Mail", "zeitMin": 30, "woerter": 150,
      "aufgabeDe": "Schreiben Sie eine E-Mail.", "bewertungDe": "Kriterien.",
      "licence": "CC BY 4.0", "sourceUrl": "https://example.org/s1"
    },
    "teil2": {
      "typ": "Erörterung", "zeitMin": 50, "woerter": 250,
      "aufgabeDe": "Schreiben Sie eine Erörterung.", "bewertungDe": "Kriterien."
    }
  },
  "sprechen": {
    "teil1": {
      "typ": "Vortrag", "minuten": 5, "vorbereitungMin": 15, "hinweisDe": "Hinweis.",
      "themen": [{"nr": 1, "titel": "Thema", "einleitung": "Einleitung.", "punkte": ["P1", "P2"]}]
    },
    "teil2": {
      "typ": "Diskussion", "minuten": 10, "hinweisDe": "Hinweis.",
      "aufgabeDe": "Diskutieren Sie.", "positionA": "Pro.", "positionB": "Contra."
    }
  }
}
"""

        const val ANSWERS_JSON = """
{
  "modelAnswers": {
    "goethe_c1_mock_01": {
      "schreiben": {"teil1": {"modell": "Muster Eins"}, "teil2": {"modell": "Muster Zwei"}},
      "sprechen": {"teil1_vortragSkizze": "Skizze", "teil2_diskussionBeispiel": "Beispiel"}
    }
  }
}
"""
    }
}
