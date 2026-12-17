package com.example.ui.screens

import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Wording helpers of the adaptive placement result: honest band sentence, pillar labels, provenance line. */
class PlacementScreenLogicTest {
    private fun summary(p: Float, neighbour: PlacementCat.Band?, real: Int = 10, drafted: Int = 12) = PlacementCat.Summary(
        theta = 0f, standardError = 0.4f, band = PlacementCat.Band.B2_2, bandProbability = p, neighbourBand = neighbour,
        bandProbabilities = listOf(0f, 0.2f, p, 0.1f, 0f), answered = real + drafted,
        realItems = real, modelDraftedItems = drafted, stopReason = PlacementCat.StopReason.PRECISION
    )

    @Test fun bandSentenceNamesTheNeighbourWhenTheBandIsUnsure() {
        val unsure = placementBandSentence(summary(0.48f, PlacementCat.Band.C1_1))
        assertTrue(unsure, unsure.contains("B2.2") && unsure.contains("C1.1") && unsure.contains("48 %"))
        val sure = placementBandSentence(summary(0.81f, null))
        assertTrue(sure, sure.contains("B2.2") && sure.contains("81 %") && !sure.contains("zwischen"))
    }

    @Test fun pillarLabelIsHonestAboutThinEvidenceAndTheBankCeiling() {
        fun pillar(answered: Int, limited: Boolean, band: PlacementCat.Band?) = PlacementEngine.PlacedPillar(
            pillar = C1Pillar.RHETORIK, masteryScore = 61f, confidenceSigma = 9f, targetDifficultyTier = 3,
            band = band, answered = answered, limitedByBank = limited
        )
        assertEquals("B2.2", placementPillarLabel(pillar(3, false, PlacementCat.Band.B2_2)))
        assertEquals("mind. C1.1", placementPillarLabel(pillar(3, true, PlacementCat.Band.C1_1)))
        assertEquals("vorläufig", placementPillarLabel(pillar(1, false, PlacementCat.Band.B2_2)))
        assertEquals("61 / 100", placementPillarLabel(pillar(2, false, null)))
        assertEquals("nicht gemessen", placementPillarLabel(pillar(0, false, PlacementCat.Band.B2_2)))
    }

    @Test fun provenanceLineSeparatesRealFromModelDraftedItems() {
        assertTrue(placementProvenanceLine(summary(0.6f, null, 10, 12)).contains("modellgeschätzt"))
        assertFalse(placementProvenanceLine(summary(0.6f, null, 8, 0)).contains("modellgeschätzt"))
        assertTrue(placementProvenanceLine(summary(0.6f, null, 0, 9)).startsWith("Alle 9"))
    }
}
