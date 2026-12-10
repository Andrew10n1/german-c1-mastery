package com.example

import com.example.data.curriculum.SpokenClipLoader
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Spoken Wikipedia trial loader (4 Dec 2026, Instinct): inline fixtures plus the real asset. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SpokenClipLoaderTest {
    private fun item(id: String, extra: String = "") =
        """{"id":"$id","article":"Test","text":"Das ist ein Satz.","start":1.0,"end":3.5,""" +
            """"source":"https://de.wikipedia.org/wiki/Test","audioSource":"https://commons.wikimedia.org/wiki/File:x.ogg",""" +
            """"textLicense":"CC BY-SA 4.0","audioLicense":"CC BY-SA 3.0","processing":"cut","audioFile":"clips/$id.mp3"$extra}"""

    @Test fun validItemParses() {
        val r = SpokenClipLoader.parse(JSONArray("[${item("a")}]"))
        assertEquals(1, r.size)
        assertEquals(2.5, r[0].durationSec, 0.001)
        assertTrue(r[0].attributionDe.contains("CC BY-SA 4.0"))
    }

    @Test fun duplicateIdKeepsFirstAndBadItemIsSkipped() {
        val bad = item("b").replace("https://de.wikipedia.org/wiki/Test", "http://x")
        val r = SpokenClipLoader.parse(JSONArray("[${item("a")},${item("a")},$bad]"))
        assertEquals(listOf("a"), r.map { it.id })
    }

    @Test fun realAssetHas54ClipsWithAudioFiles() {
        val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
        val raw = File(dir, SpokenClipLoader.FILE).readText()
        val r = SpokenClipLoader.parse(JSONArray(raw))
        assertEquals(54, r.size)
        r.forEach {
            assertTrue(it.id, File(dir, "${SpokenClipLoader.AUDIO_DIR}/${it.audioFile}").isFile)
            assertTrue(it.id, it.textLicence.contains("CC BY-SA"))
        }
    }
}
