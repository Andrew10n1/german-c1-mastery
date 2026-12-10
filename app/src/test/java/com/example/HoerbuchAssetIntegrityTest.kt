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

/** Integrity of the shipped Hörbuch asset (9 Dec 2026): provenance, monotonic timing, files, no orphans, size. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HoerbuchAssetIntegrityTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }
    private val raw by lazy { JSONObject(File(assets, HoerbuchLoader.FILE).readText()) }

    @Test fun everyWorkHasProvenanceAndReaderCredit() {
        val works = raw.getJSONArray("works")
        assertTrue("at least 12 works", works.length() >= 12)
        for (i in 0 until works.length()) {
            val w = works.getJSONObject(i)
            val id = w.getString("id")
            assertTrue(id, w.getString("librivoxUrl").startsWith("https://librivox.org/"))
            assertTrue(id, w.getString("textSource").startsWith("https://www.gutenberg.org/ebooks/"))
            assertTrue(id, w.getString("archiveId").isNotBlank())
            val secs = w.getJSONArray("sections")
            assertTrue(id, secs.length() > 0)
            for (j in 0 until secs.length()) {
                val s = secs.getJSONObject(j)
                assertTrue(id, s.getString("sourceUrl").startsWith("https://"))
                assertTrue("$id reader", s.getString("reader").isNotBlank())
            }
        }
    }

    @Test fun timingMonotonicFilesExistNoOrphansAndSizeBudget() {
        val l = HoerbuchLoader.parse(raw)
        assertEquals("loader must accept every clip in the file", raw.getJSONArray("clips").length(), l.clips.size)
        val dir = File(assets, HoerbuchLoader.DIR)
        l.clips.forEach { c ->
            val f = File(dir, c.audioFile)
            assertTrue(c.id, f.isFile && f.length() > 20_000)
            var prevEnd = 0L
            c.sentences.forEach { s ->
                assertTrue(c.id, s.endMs > s.startMs)
                assertTrue("${c.id} overlap", s.startMs >= prevEnd - 500)
                prevEnd = s.endMs
            }
        }
        val referenced = l.clips.map { File(it.audioFile).name }.toSet()
        val onDisk = File(dir, "clips").list().orEmpty().toSet()
        assertEquals("orphan mp3 files", emptySet<String>(), onDisk - referenced)
        assertTrue("clips dir over 30 MiB", File(dir, "clips").listFiles().orEmpty().sumOf { it.length() } <= 30L * 1024 * 1024)
    }
}
