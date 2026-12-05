package com.example

import com.example.data.curriculum.GoetheMockLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Goethe-Struktur Modelltest loader (4 Dec 2026, Instinct): the real asset files and the scoring helper. */
class GoetheMockLoaderTest {
    private val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private fun text(name: String) = File(dir, name).readText()

    @Test fun mock01HasAllSevenParts() {
        val m = GoetheMockLoader.parse(text(GoetheMockLoader.LESEN_FILE), text(GoetheMockLoader.SCHREIBEN_SPRECHEN_FILE))!!
        assertEquals(10, m.lesen1!!.items.size)
        assertEquals(6, m.lesen2!!.items.size)
        assertEquals(5, m.lesen3!!.items.size)
        assertEquals(2, m.schreiben1!!.topics.size)
        assertEquals(10, m.schreiben2!!.items.size)
        assertEquals(2, m.sprechen1!!.prompts.size)
        assertNotNull(m.sprechen2)
    }

    @Test fun mocks02And03HaveAllPartsWithSourceAttribution() {
        listOf(GoetheMockLoader.LESEN_FILE_2 to GoetheMockLoader.SCHREIBEN_SPRECHEN_FILE_2, GoetheMockLoader.LESEN_FILE_3 to GoetheMockLoader.SCHREIBEN_SPRECHEN_FILE_3).forEach { (f, g) ->
            val m = GoetheMockLoader.parse(text(f), text(g))!!
            assertNotNull(f, m.lesen1); assertNotNull(f, m.lesen2); assertNotNull(f, m.lesen3)
            assertNotNull(f, m.schreiben1); assertNotNull(f, m.schreiben2); assertNotNull(f, m.sprechen1); assertNotNull(f, m.sprechen2)
            assertEquals(10, m.schreiben2!!.items.size)
            assertTrue(f, m.lesen1!!.source.url.startsWith("https://de.wikipedia.org/"))
            assertTrue(f, m.lesen3!!.source.licence.contains("CC BY-SA"))
            assertTrue(f, m.lesen3!!.authorship.contains("nicht von Menschen"))
        }
    }

    @Test fun mocks04To06HaveLesenSchreibenSprechen() {
        GoetheMockLoader.LESEN_FILES_456.indices.forEach { i ->
            val f = GoetheMockLoader.LESEN_FILES_456[i]
            val m = GoetheMockLoader.parse(text(f), text(GoetheMockLoader.SCHREIBEN_SPRECHEN_FILES_456[i]))!!
            assertEquals(f, 10, m.lesen1!!.items.size)
            assertTrue(f, m.lesen2!!.items.size in 6..10)
            assertEquals(f, 5, m.lesen3!!.items.size)
            assertNotNull(f, m.schreiben1); assertEquals(f, 10, m.schreiben2!!.items.size)
            assertNotNull(f, m.sprechen1); assertNotNull(f, m.sprechen2)
            assertTrue(f, m.lesen1!!.source.url.startsWith("https://de.wikipedia.org/"))
        }
    }

    @Test fun mockIdsAreUnique() {
        val ids = (listOf(GoetheMockLoader.LESEN_FILE, GoetheMockLoader.LESEN_FILE_2, GoetheMockLoader.LESEN_FILE_3) + GoetheMockLoader.LESEN_FILES_456)
            .map { GoetheMockLoader.parse(text(it), null)!!.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun scoringCountsSpellingButIgnoresSpacing() {
        assertTrue(GoetheMockLoader.isCorrect("  Ruth   Glass ", listOf("Ruth Glass")))
        assertFalse(GoetheMockLoader.isCorrect("ruth glass", listOf("Ruth Glass")))
        assertFalse(GoetheMockLoader.isCorrect("", listOf("")))
        assertTrue(GoetheMockLoader.isCorrect("wende", listOf("wende", "richte")))
    }

    @Test fun missingFilesGiveNull() {
        assertNull(GoetheMockLoader.parse(null, null))
    }

    @Test fun hoerenFilesLoadWithAudioAndCredit() {
        (GoetheMockLoader.HOEREN_FILES + GoetheMockLoader.HOEREN_FILES_456).forEach { f ->
            val m = GoetheMockLoader.parse(null, null, text(f))!!
            assertEquals(f, 10, m.hoerenNotes!!.items.size)
            assertEquals(f, 15, m.hoerenMc!!.items.size)
            assertEquals(f, 2, m.hoerenMc!!.passages.size)
            val ps = listOf(m.hoerenNotes!!.passage) + m.hoerenMc!!.passages
            ps.forEach { p ->
                assertTrue(p.id, File(dir, "hoeren_passages/${p.audioFile}").isFile)
                assertTrue(p.id, p.attributionDe.contains("CC BY-SA"))
                assertTrue(p.id, p.audioCheckDe.isNotBlank())
            }
            m.hoerenMc!!.items.forEach { i -> assertTrue(f, m.hoerenMc!!.passages.any { it.id == i.passageId }) }
        }
    }

    @Test fun everyHoerenMockAdaptsToTheExamHoerenPaper() {
        (GoetheMockLoader.HOEREN_FILES + GoetheMockLoader.HOEREN_FILES_456).forEach { f ->
            val m = GoetheMockLoader.parse(null, null, text(f))!!
            val p = GoetheMockLoader.toExamHoerenPaper(m)!!
            assertEquals(f, 10, p.notes.size)
            assertEquals(f, 15, p.mcItems.size)
            assertNotNull(f, p.notesPassage)
            assertEquals(f, 2, p.mcPassages.size)
            p.mcItems.forEach { i ->
                assertTrue(f, i.correctIndex in i.options.indices)
                assertTrue(f, p.mcPassages.any { it.id == i.passageId })
            }
            assertEquals(f, 25, p.mcItems.map { it.id }.toSet().size + p.notes.size)
        }
    }
}
