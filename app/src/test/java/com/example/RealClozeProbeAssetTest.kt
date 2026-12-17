package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.curriculum.GrammarRoundBuilder
import com.example.domain.engine.GrammarPatternCatalog
import com.example.domain.engine.RealProbeRotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * 12 Dec 2026 engine audit, finding 3: every bundled real cloze becomes a valid, credited daily probe, and
 * stays out of the global quiz pool (exam assembly, pruning and the Üben hub keep their old pool).
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class RealClozeProbeAssetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun everyClozeMapsToACreditedRealProbe() {
        val cloze = GrammarClozeLoader.load(context)
        assertTrue("expected the bundled cloze banks, got ${cloze.size}", cloze.size > 3_000)
        val probes = cloze.map(GrammarClozeLoader::toQuizItem)
        probes.forEachIndexed { i, p ->
            val c = cloze[i]
            assertEquals(c.answer, p.options[p.correctIndex])
            assertTrue(p.promptDe.contains("____"))
            assertFalse(p.isAiGenerated)
            assertTrue(p.sourceResourceUrl!!.startsWith("https://"))
            val prefix = if (c.topic == GrammarClozeLoader.TOPIC_SCHWAEBISCH) "Mundart-Eintrag: " else "Echter Satz: "
            assertTrue(p.sourceResourceTitle!!.startsWith(prefix))
            assertTrue(p.explanationDe.contains(c.licence))
        }
    }

    @Test
    fun clozeProbesCarryTheirGrammarPatternSoDuePatternsReachTheDailyProbe() {
        val probes = GrammarClozeLoader.load(context).map(GrammarClozeLoader::toQuizItem)
        val tagged = probes.mapNotNull { it.grammarPatternId }
        assertTrue("expected pattern-tagged probes, got ${tagged.size}", tagged.size > 500)
        tagged.toSet().forEach { assertTrue(it, com.example.domain.engine.GrammarPatternCatalog.byId(it) != null) }
    }

    @Test
    fun realProbesStayOutOfTheGlobalPool() {
        val repo = C1CurriculumRepository(context)
        val globalIds = repo.getAllQuizItems().map { it.id }.toSet()
        val real = repo.getRealClozeProbes()
        assertTrue(real.isNotEmpty())
        assertTrue(real.none { it.id in globalIds })
        assertEquals(real.size, real.map { it.id }.toSet().size)
    }
    @Test
    fun quarantinedWikipediaFragmentsAreAbsentFromBothPracticeInputs() {
        val quarantined = setOf(
            "wp-270851703-874", "wp-272495212-911", "wp-271693556-1023", "wp-215413546-1968",
            "wp-242727567-2", "wp-272404380-39", "wp-271758101-82", "wp-272288831-115",
            "wp-263640234-215", "wp-272065318-223", "wp-266527794-286", "wp-271208071-344",
            "wp-267801761-434", "wp-270283925-509", "wp-257324701-1058", "wp-253056514-1081",
            "wp-266874827-1165", "wp-272337315-1261", "wp-264440663-1323", "wp-266109271-1385",
            "wp-271842975-1415", "wp-272087837-1463", "wp-271863632-87", "wp-260717502-235",
            "wp-268352272-554", "wp-263688750-637", "wp-272372135-655", "wp-269382038-667",
            "wp-267805517-687", "wp-272454929-704", "wp-271774187-779", "wp-259461241-788",
            "wp-269268454-800", "wp-265682777-1106", "wp-260917217-1163", "wp-215595618-1214",
            "wp-271109842-1412", "wp-269406519-1469", "wp-270104948-1513", "wp-271775749-1541",
            "wp-269737339-1584", "wp-267758556-1606", "wp-270790984-1718", "wp-268075916-1750",
            "wp-272580111-1809", "wp-272164984-1827"
        )
        val retainedNeighbors = setOf(
            "wp-269700419-875", "wp-270220097-1969", "wp-271391291-3", "wp-268323782-1059",
            "wp-271442759-95", "wp-270553453-1124"
        )
        val loaded = GrammarClozeLoader.load(context)
        val inputProbes = C1CurriculumRepository(context).getRealClozeProbes()
        val quarantinedProbeIds = quarantined.map { "cloze_$it" }.toSet()
        assertTrue(quarantined.intersect(loaded.map { it.id }.toSet()).isEmpty())
        assertTrue(quarantinedProbeIds.intersect(inputProbes.map { it.id }.toSet()).isEmpty())

        // Remove ordinary sampling caps so the regression covers every selectable row,
        // not just the few items a particular day or practice round happened to draw.
        val seed = 20_000L
        val daily = (RealProbeRotation.forDay(inputProbes, seed, perPillar = inputProbes.size) +
            RealProbeRotation.everyday(inputProbes, seed, perBank = inputProbes.size)).associateBy { it.id }
        val rounds = GrammarRoundBuilder.availablePatterns(loaded, min = 1).flatMap { id ->
            GrammarRoundBuilder.build(loaded, requireNotNull(GrammarPatternCatalog.byId(id)), count = loaded.size, seed = seed)
        }.associateBy { it.id }
        assertTrue(quarantined.intersect(rounds.keys).isEmpty())
        assertTrue(quarantinedProbeIds.intersect(daily.keys).isEmpty())
        retainedNeighbors.forEach { id ->
            val round = rounds.getValue(id)
            val probe = daily.getValue("cloze_$id")
            assertEquals(round.sourceUrl, probe.sourceResourceUrl)
            assertEquals(round.answer, probe.options[probe.correctIndex])
            assertTrue(probe.explanationDe.contains(round.licence))
        }
    }

}
