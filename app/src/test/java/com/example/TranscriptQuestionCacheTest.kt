package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TranscriptQuestionCacheTest {
    @get:Rule val tmp = TemporaryFolder()

    private val qs = listOf(
        TranscriptQuestion("Worum geht es?", listOf("A", "B", "C"), 1, "ein wörtliches Zitat aus dem Text"),
        TranscriptQuestion("Wer spricht?", listOf("X", "Y", "Z"), 2, "noch ein wörtliches Zitat aus dem Text"),
    )

    @Test fun savedQuestionsComeBackUnchanged() {
        val cache = TranscriptQuestionCache(File(tmp.root, "q"))
        assertNull(cache.load("Transkript eins"))
        cache.save("Transkript eins", qs)
        assertEquals(qs, TranscriptQuestionCache(File(tmp.root, "q")).load("Transkript eins"))
    }

    @Test fun anotherTranscriptIsAMiss() {
        val cache = TranscriptQuestionCache(File(tmp.root, "q"))
        cache.save("Transkript eins", qs)
        assertNull(cache.load("Transkript zwei"))
    }

    @Test fun tooFewQuestionsAreNotSaved() {
        val cache = TranscriptQuestionCache(File(tmp.root, "q"))
        cache.save("t", qs.take(1))
        assertNull(cache.load("t"))
    }

    @Test fun aDamagedFileIsAMissNotACrash() {
        val dir = File(tmp.root, "q").also { it.mkdirs() }
        val cache = TranscriptQuestionCache(dir)
        cache.save("t", qs)
        dir.listFiles()!!.first().writeText("{ not json")
        assertNull(cache.load("t"))
    }
}
