package com.example

import com.example.data.curriculum.BundestagPromptLoader
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Bundestag speaking prompt loader (4 Dec 2026, Instinct): inline fixtures plus the real asset. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class BundestagPromptLoaderTest {
    private fun item(id: String, url: String = "https://www.bundestag.de/x.xml") =
        """{"id":"$id","promptTextDe":"Das ist eine Rede.","instructionDe":"Nimm Stellung.","politicalNote":"Parteipolitisch.",""" +
            """"source":{"title":"Plenarprotokoll 21/1","speaker":"A B","party":"X","sessionDate":"2026-01-01","url":"$url",""" +
            """"license":"Amtliches Werk","attribution":"A B (X), Deutscher Bundestag"}}"""

    @Test fun validItemParses() {
        val r = BundestagPromptLoader.parse(JSONArray("[${item("a")}]"))
        assertEquals(1, r.size)
        assertEquals("X", r[0].party)
    }

    @Test fun duplicateKeepsFirstAndBadUrlSkipped() {
        val r = BundestagPromptLoader.parse(JSONArray("[${item("a")},${item("a")},${item("b", "http://x")}]"))
        assertEquals(listOf("a"), r.map { it.id })
    }

    @Test fun realAssetHas20ItemsWithCreditAndNote() {
        val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
        val r = BundestagPromptLoader.parse(JSONArray(File(dir, BundestagPromptLoader.FILE).readText()))
        assertEquals(20, r.size)
        r.forEach {
            assertTrue(it.id, it.attributionDe.contains("Deutscher Bundestag"))
            assertTrue(it.id, it.politicalNote.isNotBlank())
        }
    }
}
