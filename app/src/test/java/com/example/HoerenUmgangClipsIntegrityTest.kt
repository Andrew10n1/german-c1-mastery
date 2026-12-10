package com.example

import com.example.audio.HoerenUmgangClipsLoader
import com.example.audio.PodcastCatalogueLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Real-clip Hören bank (10 Dec 2026): every clip points at an ear-checked rss_stream catalogue entry,
 * carries both machine labels (ASR transcript, machine-generated exercises), and its exercises are
 * answerable. The bank replaces the retired self-written TTS clips.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class HoerenUmgangClipsIntegrityTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map { File(it) }.first { it.isDirectory }

    private val catalogue by lazy {
        PodcastCatalogueLoader.parse(JSONObject(File(assets, PodcastCatalogueLoader.FILE).readText()))
    }
    private val bank by lazy {
        HoerenUmgangClipsLoader.parse(
            JSONObject(File(assets, HoerenUmgangClipsLoader.FILE).readText()),
            catalogue.entries.map { it.id }.toSet()
        )
    }

    @Test fun everyClipParsesAndNothingIsSkipped() {
        assertTrue("skipped: ${bank.skipped}", bank.skipped.isEmpty())
        assertTrue(bank.clips.isNotEmpty())
    }

    @Test fun everyClipResolvesToAnRssStreamCatalogueEntry() {
        bank.clips.forEach { c ->
            val e = catalogue.entry(c.catalogueEntryId)
            assertTrue("${c.id} points at ${c.catalogueEntryId}", e != null)
            assertEquals("${c.id} audio differs from the catalogue", e!!.audioUrl, c.audioUrl)
            assertTrue("${c.id} window outside the episode", c.endSec <= (e.durationSec ?: 0))
        }
    }

    @Test fun labelsArePresentAndHonest() {
        val raw = File(assets, HoerenUmgangClipsLoader.FILE).readText()
        assertTrue(raw.contains("Spracherkennung"))
        assertTrue(raw.contains("nicht von Menschen"))
        bank.clips.forEach { c ->
            assertTrue(c.transcriptStatusDe.contains("Spracherkennung"))
            assertTrue(c.exerciseLabelDe.contains("nicht von Menschen"))
            assertTrue("${c.id} licence recorded", c.licenseName.isNotBlank() && c.attributionDe.isNotBlank())
        }
    }

    @Test fun exercisesAreWellFormedAndAnswerableFromTheTranscript() {
        bank.clips.forEach { c ->
            assertTrue("${c.id} transcript", c.transcriptDe.length >= 100)
            c.mc.forEach { q ->
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in 0..3)
                assertTrue(q.explanationDe.length > 10)
            }
            c.register.forEach { q ->
                assertTrue(q.questionDe.isNotBlank() && q.answerDe.isNotBlank() && q.explanationDe.isNotBlank())
            }
            c.vocab.forEach { v ->
                assertTrue("${v.id} context quote not in transcript", c.transcriptDe.contains(v.contextQuote))
            }
        }
    }

    @Test fun noEmdashesAnywhere() {
        val raw = File(assets, HoerenUmgangClipsLoader.FILE).readText()
        assertFalse(raw.contains("—"))
    }
}
