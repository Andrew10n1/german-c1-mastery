package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.PublishedTranscriptCue
import com.example.domain.alltag.AlltagDrillPlanner
import com.example.domain.alltag.AlltagExample
import com.example.domain.alltag.AlltagExpression
import com.example.domain.alltag.AlltagListening
import com.example.domain.alltag.AlltagMatcher
import com.example.domain.alltag.AlltagPackParser
import com.example.domain.alltag.AlltagProgress
import com.example.domain.alltag.AlltagSense
import com.example.domain.alltag.SpokenNaturalness
import com.example.domain.engine.RealProbeRotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Alltagsdeutsch (12 Dec 2026): the packs asset, phrase matching, the rule-based naturalness check, the drill planner. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AlltagPacksTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun expr(id: String, text: String, plain: List<String> = emptyList(), kind: String = "redewendung", ex: String = "Beispiel mit $text.") =
        AlltagExpression(
            id, text, kind, "Redewendung", "ugs.", listOf("arbeit"), listOf("arbeit_kollegen"), emptyList(),
            "https://de.wiktionary.org/wiki/x", listOf(AlltagSense("Bedeutung", plain, listOf(AlltagExample(ex))))
        )

    @Test fun assetCoversAllThreePacksWithSourcedExamples() {
        val lib = AlltagPackParser.parse(context.assets.open(AlltagPackParser.ASSET).bufferedReader().use { it.readText() })
        assertEquals(listOf("arbeit", "fussball", "alltag"), lib.packs.map { it.id })
        assertTrue(lib.expressions.size >= 500)
        assertEquals(lib.expressions.size, lib.expressions.map { it.id }.toSet().size)
        lib.packs.forEach { p -> assertTrue("pack ${p.id} has entries", lib.inPack(p.id).size >= 100) }
        assertTrue("Swabian entries", lib.expressions.count { it.isSwabian } >= 40)
        assertTrue("football words", lib.expressions.count { it.kind == "fussballwort" } >= 30)
        lib.expressions.forEach { e ->
            assertTrue(e.sourceUrl.startsWith("https://de.wiktionary.org/wiki/"))
            assertTrue("${e.id} example", e.senses.all { s -> s.examples.isNotEmpty() && s.meaning.isNotBlank() })
            assertTrue("${e.id} situations", e.situations.isNotEmpty())
        }
        assertTrue(lib.expressions.count(AlltagDrillPlanner::drillable) >= 400)
    }

    @Test fun clozeBankIsLoadedAndJoinsTheEverydayShare() {
        assertTrue("cloze_alltag-" in RealProbeRotation.EVERYDAY_PREFIXES)
        assertTrue("c1_cloze_alltag_015_wiktionary.json" in com.example.data.curriculum.GrammarClozeLoader.FILES)
        val arr = org.json.JSONArray(context.assets.open("c1_cloze_alltag_015_wiktionary.json").bufferedReader().use { it.readText() })
        assertTrue(arr.length() >= 200)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            assertTrue(o.getString("id").startsWith("alltag-"))
            assertTrue(o.getString("sentence_gap").contains("____"))
            val opts = (0 until o.getJSONArray("options").length()).map { o.getJSONArray("options").getString(it) }
            assertEquals(4, opts.toSet().size)
            assertTrue(o.getString("answer") in opts)
            assertTrue(o.getString("processing").contains("no text written"))
        }
    }

    @Test fun matcherFindsInflectedIdiomsAndIgnoresStrangers() {
        val st = AlltagMatcher.stems("Ich steh grad voll auf dem Schlauch, sorry.")
        assertTrue(AlltagMatcher.occursIn("auf dem Schlauch stehen", st))
        assertTrue(AlltagMatcher.occursIn("Schwein haben", AlltagMatcher.stems("Da hast du aber Schwein gehabt!")))
        assertFalse(AlltagMatcher.occursIn("Schwein haben", AlltagMatcher.stems("Wir haben heute Zeit.")))
        assertTrue(AlltagMatcher.occursIn("schuften", AlltagMatcher.stems("Wir schuften seit sechs Uhr.")))
    }

    @Test fun basicSentenceGetsNativeAlternativesFromPlainSynonyms() {
        val lib = listOf(
            expr("a", "fix und fertig", plain = listOf("erschöpft", "müde")),
            expr("b", "Schiss haben", plain = listOf("Angst")),
            expr("c", "hundemüde", plain = listOf("müde"), kind = "wort")
        )
        val alts = AlltagMatcher.alternativesFor("Ich bin nach der Schicht sehr müde.", lib)
        assertEquals(setOf("a", "c"), alts.map { it.second.id }.toSet())
        assertEquals("müde", alts.first().first)
    }

    @Test fun naturalnessRewardsParticlesPhrasesAndFlagsWrittenConnectors() {
        val target = expr("a", "auf dem Schlauch stehen")
        val stiff = SpokenNaturalness.check("Ich verstehe das jedoch nicht, zudem bin ich müde.", listOf(target), target)
        val natural = SpokenNaturalness.check("Sorry, ich steh halt grad total auf dem Schlauch, gell?", listOf(target), target)
        assertEquals(false, stiff.usedTarget)
        assertTrue("jedoch" in stiff.stiffForms)
        assertTrue(stiff.hints.any { it.contains("auf dem Schlauch stehen") })
        assertEquals(true, natural.usedTarget)
        assertTrue("halt" in natural.particles)
        assertTrue(natural.score > stiff.score + 30)
        assertEquals("Klingt natürlich", natural.verdictDe)
    }

    @Test fun masteredOnlyAfterUseOnThreeDifferentDays() {
        var p = AlltagProgress()
        p = AlltagDrillPlanner.recordUsed(p, 100)
        p = AlltagDrillPlanner.recordUsed(p, 100)
        assertEquals(1, p.usedDays)
        p = AlltagDrillPlanner.recordUsed(p, 101)
        assertFalse(p.mastered)
        p = AlltagDrillPlanner.recordUsed(p, 105)
        assertTrue(p.mastered)
        assertEquals(p, AlltagProgress.decode(p.encode()))
        assertFalse(AlltagDrillPlanner.isDue(p, 110))
        assertTrue(AlltagDrillPlanner.isDue(p, 140))
    }

    @Test fun deckPutsUnseenFirstAndSkipsNotDue() {
        val items = (1..6).map { expr("e$it", "Wendung $it", plain = listOf("plain")) }
        val prog = mapOf("e1" to AlltagProgress(1, 1, 100, 100), "e2" to AlltagProgress(1, 0, 100, -1))
        val deck = AlltagDrillPlanner.deck(items, { prog[it] ?: AlltagProgress() }, today = 100)
        assertFalse("e1 used today is not due again today", deck.any { it.id == "e1" })
        assertEquals("e2", deck.last().id) // seen today, unused: due again (interval 0), after the unseen ones
    }

    @Test fun listeningKeepsTheCuesWithEverydaySpeech() {
        val pack = listOf(expr("a", "Gas geben"))
        val cues = listOf(
            PublishedTranscriptCue("Die Sitzung beginnt um neun Uhr im Saal.", 0, 3000),
            PublishedTranscriptCue("Jetzt müssen wir halt richtig Gas geben, ne?", 3000, 5000),
            PublishedTranscriptCue("Hab ich dir doch gesagt.", 5000, 6500)
        )
        val tagged = AlltagListening.tag(cues, pack)
        assertEquals(2, tagged.size)
        assertEquals(listOf("Gas geben"), tagged.first().expressions)
        assertEquals(cues, AlltagListening.dictationCues(cues, pack)) // fewer than 4 tagged: the whole informal transcript
        assertEquals(listOf("podcannstatt", "hotel_matze"),
            AlltagListening.feedOrder("fussball", listOf("lnp" to "gemischt", "hotel_matze" to "umgangssprachlich", "podcannstatt" to "umgangssprachlich")))
    }
}
