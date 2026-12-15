package com.example

import com.example.audio.HoerenUmgangClipsLoader
import com.example.audio.PodcastCatalogueLoader
import com.example.data.curriculum.ExamTaskBankLoader
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Asset, source and retired-bank guards. German editorial checks are tracked separately. */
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
            val e = requireNotNull(catalogue.entry(c.catalogueEntryId)) { "${c.id} points at ${c.catalogueEntryId}" }
            assertEquals("${c.id} audio differs from the catalogue", e.audioUrl, c.audioUrl)
            assertTrue("${c.id} matches its exact stream/licence/window", c.matches(e))
            assertFalse(c.matches(e.copy(audioUrl = "https://example.org/different.mp3")))
            assertFalse(c.matches(e.copy(durationSec = c.endSec - 1)))
        }
    }

    @Test fun labelsArePresentAndHonest() {
        val raw = File(assets, HoerenUmgangClipsLoader.FILE).readText()
        assertFalse(raw.contains("transcriptDe"))
        assertTrue(raw.contains("nicht von Menschen geprüft"))
        bank.clips.forEach { c ->
            assertTrue(c.exerciseLabelDe.contains("nicht von Menschen geprüft"))
            assertTrue("${c.id} licence recorded", c.licenseName.isNotBlank() && c.attributionDe.isNotBlank())
        }
    }

    @Test fun eachClipHasThreeTypesOfExercisesAndBalancedKeys() {
        val answers = mutableSetOf<Int>()
        assertTrue(bank.clips.size >= 6)
        bank.clips.forEach { c ->
            assertTrue("${c.id} learning focus", c.focusDe.isNotBlank())
            assertTrue(c.mc.size >= 2 && c.register.size >= 2 && c.vocab.size >= 2)
            c.mc.forEach { q ->
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in 0..3)
                answers += q.correctIndex
                assertTrue(q.explanationDe.length > 10)
            }
            c.vocab.forEach { v -> assertTrue("${v.id} context", v.contextDe.isNotBlank()) }
        }
        assertEquals(setOf(0, 1, 2, 3), answers)
    }

    @Test fun retiredScriptedTtsBankCannotLoad() {
        assertFalse(File(assets, "c1_hoeren_clips_bank.json").exists())
        assertTrue(ExamTaskBankLoader.loadHoeren().isEmpty())
    }

    @Test fun noEmdashesAnywhere() {
        val raw = File(assets, HoerenUmgangClipsLoader.FILE).readText()
        assertFalse(raw.contains("—"))
    }
}
