package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.curriculum.GrammarClozeLoader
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
}
