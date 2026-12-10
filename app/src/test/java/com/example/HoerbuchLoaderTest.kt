package com.example

import com.example.data.curriculum.HoerbuchLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Hörbuch loader (7 Dec 2026): inline fixtures for the rules, plus the real built asset when present. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HoerbuchLoaderTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }

    private fun clip(id: String, workId: String = "w1", start2: Double = 4.0, file: String = "clips/$id.mp3") =
        """{"id":"$id","workId":"$workId","sectionTitle":"Kapitel","reader":"Jemand","durationSec":9.5,"audioFile":"$file",
           "matchCoverage":0.93,"words":20,"avgSentenceWords":10.0,"rareShare":0.4,
           "sentences":[{"text":"Erster Satz.","start":0.0,"end":3.5,"par":0},{"text":"Zweiter Satz.","start":$start2,"end":8.0,"par":0}]}"""

    private fun lib(vararg clips: String) = HoerbuchLoader.parse(
        JSONObject(
            """{"works":[{"id":"w1","title":"T","author":"A","year":1911,"register":"Prosa","librivoxUrl":"https://librivox.org/x/","textSource":"https://www.gutenberg.org/ebooks/1","note":""}],
               "clips":[${clips.joinToString(",")}]}"""
        )
    )

    @Test fun validClipParsesWithHintsAndAttribution() {
        val l = lib(clip("c1"))
        assertEquals(1, l.clips.size)
        val c = l.clips[0]
        assertEquals(listOf("seltene Wörter"), c.hintsDe)
        assertEquals("Erster Satz. Zweiter Satz.", c.transcript)
        assertTrue(l.attributionDe(c).contains("LibriVox"))
        assertTrue(l.attributionDe(c).contains("Projekt Gutenberg"))
        assertEquals(4000L, c.sentences[1].startMs)
    }

    @Test fun badClipsAreSkippedAndDuplicateKeepsFirst() {
        val l = lib(
            clip("ok"), clip("ok"), clip("unknown", workId = "nope"),
            clip("disorder", start2 = -1.0), clip("traversal", file = "../x.mp3"), clip("notmp3", file = "clips/a.ogg")
        )
        assertEquals(listOf("ok"), l.clips.map { it.id })
    }

    @Test fun httpSourceIsRejected() {
        val l = HoerbuchLoader.parse(
            JSONObject("""{"works":[{"id":"w1","title":"T","author":"A","librivoxUrl":"http://x","textSource":"https://y"}],"clips":[${clip("c1")}]}""")
        )
        assertTrue(l.works.isEmpty())
        assertTrue(l.clips.isEmpty())
    }

    @Test fun activeSentenceFollowsPosition() {
        val s = lib(clip("c1")).clips[0].sentences
        assertEquals(-1, HoerbuchLoader.activeSentenceIndex(s, -5))
        assertEquals(0, HoerbuchLoader.activeSentenceIndex(s, 0))
        assertEquals(0, HoerbuchLoader.activeSentenceIndex(s, 3900))
        assertEquals(1, HoerbuchLoader.activeSentenceIndex(s, 4000))
        assertEquals(1, HoerbuchLoader.activeSentenceIndex(s, 99999))
    }

    @Test fun realBuiltAssetIsConsistentWhenPresent() {
        val f = File(assets, HoerbuchLoader.FILE)
        if (!f.isFile) return // asset arrives with the clip build; the rule below then pins it
        val l = HoerbuchLoader.parse(JSONObject(f.readText()))
        assertTrue("built asset has clips", l.clips.isNotEmpty())
        l.clips.forEach { c ->
            assertTrue(c.id, File(assets, "${HoerbuchLoader.DIR}/${c.audioFile}").isFile)
            assertTrue(c.id, c.durationSec in 30.0..100.0)
            assertTrue(c.id, c.matchCoverage >= 0.7)
            assertTrue(c.id, c.sentences.last().endMs <= (c.durationSec * 1000).toLong() + 1500)
        }
        assertTrue(l.works.all { w -> l.clipsOf(w.id).isNotEmpty() })
    }
}
