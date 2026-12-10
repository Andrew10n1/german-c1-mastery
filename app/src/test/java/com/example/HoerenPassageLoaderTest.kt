package com.example

import com.example.data.curriculum.HoerenPassageLoader
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Hören passage loader (4 Dec 2026, Instinct): inline fixtures plus the real asset and audio files. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HoerenPassageLoaderTest {
    private fun item(id: String, src: String = "https://de.wikipedia.org/wiki/X") =
        """{"id":"$id","article":"X","transcriptDe":"Ein Satz.","durationSec":10.5,"wordCount":2,"source":"$src",""" +
            """"audioSource":"https://commons.wikimedia.org/wiki/File:x.ogg","textLicense":"CC BY-SA 4.0","audioLicense":"CC BY-SA 3.0","audioFile":"pas/$id.mp3"}"""

    @Test fun validItemParsesWithCredit() {
        val r = HoerenPassageLoader.parse(JSONArray("[${item("a")}]"))
        assertEquals(1, r.size)
        assertTrue(r[0].attributionDe.contains("CC BY-SA 4.0"))
    }

    @Test fun duplicateKeepsFirstAndBadSourceSkipped() {
        val r = HoerenPassageLoader.parse(JSONArray("[${item("a")},${item("a")},${item("b", "http://x")}]"))
        assertEquals(listOf("a"), r.map { it.id })
    }

    // 7 Dec 2026: 31 original passages + 8 short clips from existing transcripts (Hören-üben extension).
    @Test fun realAssetHas39PassagesWithAudio() {
        val dir = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
        val r = HoerenPassageLoader.parse(JSONArray(File(dir, HoerenPassageLoader.FILE).readText()))
        assertEquals(39, r.size)
        r.forEach { assertTrue(it.id, File(dir, "${HoerenPassageLoader.AUDIO_DIR}/${it.audioFile}").isFile) }
    }
}
