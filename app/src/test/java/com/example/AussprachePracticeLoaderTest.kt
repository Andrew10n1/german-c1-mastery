package com.example

import com.example.data.curriculum.AussprachePracticeLoader
import java.io.File
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Parser and asset integrity for the pronunciation practice data (5 Dec 2026, Instinct). */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AussprachePracticeLoaderTest {

    private fun item(id: String, extra: String = "") =
        """{"id":"$id","wordDe":"Wort","ipaTarget":"[vɔʁt]","focus":"r","audioFile":"mp3/x.mp3",""" +
            """"durationSec":0.8,"audioChecked":"per Spracherkennung geprüft, nicht von Menschen angehört",""" +
            """"audioAuthor":"A","audioLicense":"CC BY-SA 4.0","audioSource":"https://example.org/a",""" +
            """"ipaSource":"https://example.org/i"$extra}"""

    private fun arr(vararg items: String) = JSONArray("[${items.joinToString(",")}]")

    @Test
    fun validItemKeepsCreditAndAssetPath() {
        val items = AussprachePracticeLoader.parse(arr(item("a1")), "aussprache/", false)
        assertEquals(1, items.size)
        assertEquals("aussprache/mp3/x.mp3", items[0].assetPath)
        assertEquals("CC BY-SA 4.0", items[0].audioLicense)
        assertTrue(items[0].audioChecked.contains("nicht von Menschen"))
    }

    @Test
    fun badAndDuplicateItemsAreSkipped() {
        val bad = """{"id":"b","wordDe":"","ipaTarget":"[x]","audioFile":"mp3/y.mp3"}"""
        val items = AussprachePracticeLoader.parse(arr(item("a1"), bad, item("a1")), "aussprache/", false)
        assertEquals(1, items.size)
    }

    private fun assetsDir(): File =
        listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }

    @Test
    fun bundledFilesParseAndEveryAudioFileExists() {
        val dir = assetsDir()
        val cases = listOf(
            Triple("c1_aussprache_wiktionary_proto.json", "aussprache/", 21),
            Triple("c1_aussprache_wortschnitte_proto.json", "aussprache_wm/", 100),
            Triple("c1_aussprache_wortschnitte2_proto.json", "aussprache_wm/", 80)
        )
        for ((name, sub, expected) in cases) {
            val items = AussprachePracticeLoader.parse(JSONArray(File(dir, name).readText()), sub, sub == "aussprache_wm/")
            assertEquals(name, expected, items.size)
            items.forEach { assertTrue("missing ${it.assetPath}", File(dir, it.assetPath).isFile) }
        }
    }

    @Test
    fun secondCutFileCoversFourNewFocusesWithTwentyItemsEach() {
        val items = AussprachePracticeLoader.parse(JSONArray(File(assetsDir(), "c1_aussprache_wortschnitte2_proto.json").readText()), "aussprache_wm/", true)
        val counts = items.groupingBy { it.focus }.eachCount()
        assertEquals(mapOf("ei_ie" to 20, "ss_s" to 20, "auslautverhaertung" to 20, "r" to 20), counts)
        items.forEach {
            assertTrue(it.id, it.audioChecked.contains("nicht von Menschen"))
            assertTrue(it.id, it.audioLicense.startsWith("CC BY-SA"))
        }
    }
}
