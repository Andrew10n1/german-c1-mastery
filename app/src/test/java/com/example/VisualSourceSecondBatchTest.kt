package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticleRepository
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class VisualSourceSecondBatchTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val ids = setOf("uba-infografiken", "bundesbank-infografiken", "dlr-magazin", "dhm-lemo", "scinexx-wissen")
    private fun batch() = GermanLearningResourceDiscovery.curatedForExplore(context).filter { it.id in ids }

    @Test fun fiveDistinctNativeProviderCardsHaveRightsAndCompanionRoutes() {
        val all = GermanLearningResourceDiscovery.curatedForExplore(context)
        val cards = batch()
        assertEquals(ids, cards.map { it.id }.toSet())
        assertEquals(all.size, all.map { it.id }.distinct().size)
        cards.forEach {
            assertTrue(it.preferOriginal)
            assertTrue("NATIVE_GERMAN" in it.sourceTags)
            assertTrue(it.licenceUrl!!.startsWith("https://"))
            assertTrue(it.companionUrl!!.startsWith("https://"))
            assertTrue(it.accessNoteDe.length > 120)
            assertTrue(it.sessionUseDe!!.length > 100)
        }
    }
    @Test fun visualRangeIncludesPhotosAnimationTechnicalIllustrationAndWriting() {
        val cards = batch()
        assertTrue("PHOTO_DOCUMENTS" in cards.single { it.id == "dhm-lemo" }.sourceTags)
        assertTrue(cards.single { it.id == "bundesbank-infografiken" }.summaryDe.contains("Animationsfilme"))
        assertTrue("WORKPLACE_TECHNICAL" in cards.single { it.id == "dlr-magazin" }.sourceTags)
        assertTrue("ILLUSTRATED_READING" in cards.single { it.id == "scinexx-wissen" }.sourceTags)
    }
    @Test fun rightsAreScopedAndLimitationsRemainVisibleInModel() {
        val cards = batch()
        assertTrue(cards.single { it.id == "uba-infografiken" }.accessNoteDe.contains("keine pauschale Lizenz"))
        assertTrue(cards.single { it.id == "bundesbank-infografiken" }.accessNoteDe.contains("Bild-/Videorechte"))
        assertTrue(cards.single { it.id == "dlr-magazin" }.accessNoteDe.contains("nicht das ganze Magazin"))
        assertTrue(cards.single { it.id == "dhm-lemo" }.accessNoteDe.contains("genehmigungspflichtig"))
        assertTrue(cards.single { it.id == "scinexx-wissen" }.accessNoteDe.contains("Keine offene Gesamt-Lizenz"))
    }
    @Test fun newCardsSurviveLiveFeedCrowdingWithoutTextOnlyExtraction() = runBlocking {
        val cards = GermanLearningResourceDiscovery.curatedForExplore(context)
        val sample = cards.first()
        val live = (1..60).map { sample.copy(id = "b2-live-$it", url = "https://example.org/b2-$it") }
        assertTrue(GermanLearningResourceDiscovery.selectExploreCatalog(live, cards).map { it.id }.containsAll(ids))
        val illustrated = cards.single { it.id == "dlr-magazin" }
        val load = NativeArticleRepository.load(illustrated)
        assertTrue(load.isFailure)
        assertTrue(load.exceptionOrNull()!!.message!!.contains("Grafiken"))
    }
    @Test fun deutschPerfektKeepsReadingAndListeningSeparateAndHonestlyGraded() {
        // 30 Nov 2026: the separate "deutsch-perfekt-hoeren" card was folded into the
        // reading card, which keeps the Hören page as its companion route.
        val all = GermanLearningResourceDiscovery.curatedForExplore(context)
        val reading = all.single { it.id == "deutsch-perfekt-lesen" }
        assertTrue(all.none { it.id == "deutsch-perfekt-hoeren" })
        assertEquals(GermanResourceFormat.VISUAL_MAGAZINE, reading.format)
        assertTrue(reading.preferOriginal)
        assertTrue("LEARNER_ADAPTED" in reading.sourceTags)
        assertFalse("NATIVE_GERMAN" in reading.sourceTags)
        assertTrue(reading.accessNoteDe.contains("kostenpflichtig"))
        assertTrue(reading.accessNoteDe.contains("Anmeldung"))
        assertTrue(reading.licenceUrl!!.contains("impressum"))
        assertTrue(reading.companionUrl!!.startsWith("https://www.deutsch-perfekt.com/"))
        assertTrue(reading.companionUrl!!.contains("hoeren"))
        val sample = all.first()
        val live = (1..60).map { sample.copy(id = "dp-live-$it", url = "https://example.org/dp-$it") }
        val shown = GermanLearningResourceDiscovery.selectExploreCatalog(live, all).map { it.id }
        assertTrue(shown.contains(reading.id))
    }

}
