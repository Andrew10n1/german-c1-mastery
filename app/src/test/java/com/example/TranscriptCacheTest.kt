package com.example

import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.audio.TranscriptCache
import com.example.audio.TranscriptPartial
import com.example.audio.TranscriptProgressStore
import com.example.audio.feedsExercises
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Plain JVM tests (org.json comes from the test classpath): no Android runtime needed. */
class TranscriptCacheTest {
    private lateinit var dir: File
    private var now = 1_000_000L

    @Before fun setUp() { dir = Files.createTempDirectory("tcache").toFile() }
    @After fun tearDown() { dir.deleteRecursively() }

    private fun cues(text: String = "Guten Tag") = listOf(PublishedTranscriptCue(text, 0, 1000), PublishedTranscriptCue("Wie geht es", 1000, 2500))
    private fun cache(max: Long = 1_000_000L, engine: String = "e1") =
        TranscriptCache(dir, engine, maxTotalBytes = max, maxEntryBytes = 500_000L, clock = { now++ })

    @Test fun roundTripsCuesAndIsInstantOnSecondRead() {
        val c = cache()
        assertNull(c.get("https://x/a.mp3"))
        assertTrue(c.put("https://x/a.mp3", cues()))
        assertEquals(cues(), c.get("https://x/a.mp3"))
        assertEquals(cues(), cache().get("https://x/a.mp3")) // new instance = durable on disk
    }

    @Test fun keyedByAudioUrlAndEngineVersion() {
        val c = cache()
        c.put("https://x/a.mp3", cues())
        assertNull(c.get("https://x/b.mp3"))
        assertNull(cache(engine = "e2").get("https://x/a.mp3"))
        assertNotEquals(c.key("https://x/a.mp3"), cache(engine = "e2").key("https://x/a.mp3"))
    }

    @Test fun matchesLegacyKeyFormatSoExistingCachesStayValid() {
        assertEquals(TranscriptCache.keyFor("e1", "u"), cache().key("u"))
        assertEquals(64, cache().key("u").length)
    }

    @Test fun corruptOrInvalidEntriesReadAsMissing() {
        val c = cache()
        File(dir, "${c.key("u")}.json").writeText("not json")
        assertNull(c.get("u"))
        File(dir, "${c.key("v")}.json").writeText("""{"engine":"e1","audioUrl":"v","cues":[{"text":" ","startMs":0,"endMs":5}]}""")
        assertNull(c.get("v"))
        assertFalse(c.put("w", emptyList()))
    }

    @Test fun writeIsAtomicNoTempLeftBehind() {
        val c = cache()
        c.put("u", cues())
        assertTrue(dir.listFiles()!!.none { it.extension == "tmp" })
        assertEquals(1, c.entryCount())
    }

    @Test fun rejectsEntryLargerThanPerEntryBound() {
        val big = listOf(PublishedTranscriptCue("x".repeat(600_000), 0, 1000))
        assertFalse(cache().put("u", big))
        assertEquals(0, cache().entryCount())
    }

    @Test fun evictsLeastRecentlyUsedWhenOverTotalBound() {
        val one = cache().also { it.put("probe", cues("A".repeat(1000))) }.totalBytes()
        dir.listFiles()!!.forEach { it.delete() }
        val c = cache(max = one * 3 + one / 2) // room for three entries
        c.put("a", cues("A".repeat(1000)))
        c.put("b", cues("B".repeat(1000)))
        c.put("c", cues("C".repeat(1000)))
        assertEquals(3, c.entryCount())
        c.get("a") // touch: b is now the oldest
        c.put("d", cues("D".repeat(1000)))
        assertEquals(3, c.entryCount())
        assertNull(c.get("b", touch = false))
        assertTrue(c.contains("a")); assertTrue(c.contains("c")); assertTrue(c.contains("d"))
        assertTrue(c.totalBytes() <= one * 3 + one / 2)
    }

    @Test fun newestEntryIsNeverEvictedByItself() {
        val c = cache(max = 10) // smaller than any entry
        assertTrue(c.put("a", cues()))
        assertEquals(1, c.entryCount())
        assertTrue(c.contains("a"))
    }

    @Test fun progressStoreRoundTripsAndIsPerEngine() {
        val store = TranscriptProgressStore(dir, "e1")
        assertNull(store.load("u"))
        assertTrue(store.save("u", TranscriptPartial(1_920_000L, 0.4f, cues())))
        val back = store.load("u")!!
        assertEquals(1_920_000L, back.doneSamples)
        assertEquals(0.4f, back.fraction, 0.0001f)
        assertEquals(cues(), back.cues)
        assertNull(TranscriptProgressStore(dir, "e2").load("u"))
        assertNull(store.load("other"))
        store.clear("u")
        assertNull(store.load("u"))
    }

    @Test fun progressStoreKeepsOnlyOneEpisodesLeftovers() {
        val store = TranscriptProgressStore(dir, "e1")
        store.save("a", TranscriptPartial(1, 0.1f, cues()))
        store.save("b", TranscriptPartial(1, 0.1f, cues()))
        store.clearAllExcept("b")
        assertNull(store.load("a"))
        assertTrue(store.load("b") != null)
    }

    @Test fun partialFilesDoNotCountAgainstTranscriptCacheOrGetEvicted() {
        val c = cache(max = 1_000_000L)
        TranscriptProgressStore(dir, "e1").save("a", TranscriptPartial(1, 0.1f, cues()))
        assertEquals(0, c.entryCount())
        assertEquals(0L, c.totalBytes())
    }

    @Test fun machineTranscriptsNeverFeedExercises() {
        val c = cues()
        assertFalse(PublishedTranscript("u", c, "AI_GENERATED", "KI-generiertes Transkript").feedsExercises())
        assertTrue(PublishedTranscript("u", c).feedsExercises())
    }
}
