package com.example

import com.example.data.curriculum.LesetexteLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric: the loader logs skipped texts through android.util.Log, which a plain JVM test cannot call.
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class LesetexteLoaderTest {
    private fun text(id: String, url: String = "https://de.wikisource.org/wiki/X", paragraphs: String = "[\"Ein Absatz mit mehreren Wörtern.\"]") =
        """{"id":"$id","title":"T","author":"A","year":1900,"genre":"Essay","register":"r","wordCount":5,
        "source":{"publisher":"P","url":"$url","license":"public domain","attribution":"x","retrievedAt":"2026-12-07"},
        "paragraphs":$paragraphs}"""

    private fun doc(vararg t: String) =
        JSONObject("""{"format":"lesetexte-v1","labels":{"textDe":"Echt"},"texts":[${t.joinToString(",")}]}""")

    @Test fun parsesAValidText() {
        val lib = LesetexteLoader.parse(doc(text("a")))
        assertEquals(1, lib.texts.size)
        assertEquals("Essay", lib.texts[0].genre)
        assertEquals(listOf("Essay"), lib.genres)
    }

    @Test fun skipsBadTextsAndKeepsTheRest() {
        val lib = LesetexteLoader.parse(doc(text("a", url = "http://insecure"), text("b", paragraphs = "[]"), text("c")))
        assertEquals(listOf("c"), lib.texts.map { it.id })
    }

    @Test fun duplicateIdKeepsTheFirst() {
        val lib = LesetexteLoader.parse(doc(text("a"), text("a", paragraphs = "[\"Anderer Absatz hier.\"]")))
        assertEquals(1, lib.texts.size)
        assertTrue(lib.texts[0].paragraphs[0].startsWith("Ein Absatz"))
    }

    @Test fun emptyDocumentIsAnEmptyLibrary() {
        assertTrue(LesetexteLoader.parse(JSONObject("{}")).texts.isEmpty())
    }

    @Test fun minutesFollowWordCount() {
        val lib = LesetexteLoader.parse(doc(text("a")))
        assertEquals(1, lib.texts[0].minutes)
    }
}
