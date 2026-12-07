package com.example.ui.screens

import com.example.domain.engine.FsrsFitRecord
import com.example.domain.engine.FsrsPersonalizationStatus
import com.example.domain.engine.FsrsPersonalizer
import com.example.domain.engine.FsrsWeights
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 7 Dec 2026 (M3): the German status sentences state only what the status model knows. */
class FsrsStatusTextTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val fitted = FsrsWeights.DEFAULT.copy(growth = 1.4f)
    // 2026-12-07 14:05:00 UTC
    private val at = 1_796_652_300_000L

    private fun status(
        count: Int,
        weights: FsrsWeights = FsrsWeights.DEFAULT,
        active: FsrsFitRecord? = null,
        last: FsrsFitRecord? = null,
        paused: Boolean = false
    ) = FsrsPersonalizationStatus.build(count, weights, active, last, paused)

    @Test fun freshInstallSaysDefaultsAndNoRun() {
        val l = FsrsStatusText.format(status(0), utc)
        assertEquals("Standardwerte aktiv", l.headline)
        assertEquals("0 Wiederholungen im Protokoll. Noch 100 bis Stufe 1 (ab 100 Wiederholungen).", l.reviews)
        assertEquals("Aktive Werte: Standardwerte", l.activeWeights)
        assertTrue(l.lastRun.startsWith("Noch kein Lauf."))
        assertNull(l.heldOut)
    }

    @Test fun singularReviewAndNextStageWording() {
        assertEquals(
            "1 Wiederholung im Protokoll. Noch 99 bis Stufe 1 (ab 100 Wiederholungen).",
            FsrsStatusText.format(status(1), utc).reviews
        )
        assertEquals(
            "250 Wiederholungen im Protokoll. Noch 150 bis Stufe 3 (ab 400 Wiederholungen).",
            FsrsStatusText.format(status(250), utc).reviews
        )
        assertEquals(
            "420 Wiederholungen im Protokoll. Höchste Stufe erreicht.",
            FsrsStatusText.format(status(420), utc).reviews
        )
    }

    @Test fun acceptedFitShowsStageTimeAndHeldOutResult() {
        val rec = FsrsFitRecord(FsrsPersonalizer.Stage.MEDIUM, true, at, 0.3445, 0.3301)
        val l = FsrsStatusText.format(status(250, fitted, rec, rec), utc)
        assertEquals("Persönliche Werte aktiv", l.headline)
        assertEquals("Aktive Werte stammen aus: Stufe 2 (ab 200 Wiederholungen)", l.activeWeights)
        assertEquals("Letzter Lauf: 07.12.2026 14:05, neue Werte übernommen", l.lastRun)
        assertEquals(
            "Prüfung an zurückgehaltenen Wiederholungen (niedriger ist besser): bisherige Werte 0,3445, neue Werte 0,3301",
            l.heldOut
        )
    }

    @Test fun rejectedPassSaysNothingChangedAndKeepsDefaults() {
        val rec = FsrsFitRecord(FsrsPersonalizer.Stage.LIGHT, false, at, 0.3445, 0.3442)
        val l = FsrsStatusText.format(status(120, FsrsWeights.DEFAULT, null, rec), utc)
        assertEquals("Standardwerte aktiv", l.headline)
        assertEquals("Letzter Lauf: 07.12.2026 14:05, keine Verbesserung, Werte unverändert", l.lastRun)
    }

    @Test fun tooFewReviewsPassHasNoHeldOutLine() {
        val rec = FsrsFitRecord(FsrsPersonalizer.Stage.NONE, false, at, null, null)
        val l = FsrsStatusText.format(status(40, last = rec), utc)
        assertEquals("Letzter Lauf: 07.12.2026 14:05, zu wenige Wiederholungen, nichts geändert", l.lastRun)
        assertNull(l.heldOut)
    }

    @Test fun personalisedWithoutRecordDoesNotInventAStage() {
        val l = FsrsStatusText.format(status(250, fitted), utc)
        assertEquals("Aktive Werte: angepasst (Stufe nicht gespeichert)", l.activeWeights)
    }

    @Test fun pausedDefaultsAreLabelledAsPaused() {
        assertEquals("Standardwerte aktiv, Anpassung pausiert", FsrsStatusText.format(status(250, paused = true), utc).headline)
    }
}
