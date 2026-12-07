package com.example.domain.engine

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 7 Dec 2026, Instinct (M3 follow-up): the learner-visible status model and the store facts behind it. */
class FsrsPersonalizationStatusTest {
    private fun tmp() = File.createTempFile("fsrs", "dir").let { it.delete(); it.mkdirs(); it }
    private val fitted = FsrsWeights.DEFAULT.copy(growth = 1.4f)
    private fun record(stage: FsrsPersonalizer.Stage, accepted: Boolean = true, at: Long = 1_000L) =
        FsrsFitRecord(stage, accepted, at, 0.52, 0.49)

    @Test fun freshInstallIsDefaultsWithNoRun() {
        val s = FsrsPersonalizationStore(tmp()).status()
        assertEquals(0, s.reviewCount)
        assertEquals(FsrsPersonalizer.Stage.NONE, s.availableStage)
        assertEquals(FsrsPersonalizer.STAGE1_MIN, s.reviewsToNextStage)
        assertFalse(s.personalised)
        assertEquals(FsrsPersonalizer.Stage.NONE, s.activeStage)
        assertNull(s.activeFit)
        assertNull(s.lastRun)
        assertFalse(s.canReset)
        assertFalse(s.paused)
    }

    @Test fun reviewsToNextStageCountsDownPerStage() {
        fun toNext(n: Int) = FsrsPersonalizationStatus.build(n, FsrsWeights.DEFAULT, null, null, false).reviewsToNextStage
        assertEquals(1, toNext(99))
        assertEquals(100, toNext(100))
        assertEquals(1, toNext(199))
        assertEquals(200, toNext(200))
        assertEquals(1, toNext(399))
        assertNull(toNext(400))
        assertNull(toNext(4000))
    }

    @Test fun personalisedWeightsReportTheStageTheyWereFittedAt() {
        val s = FsrsPersonalizationStatus.build(250, fitted, record(FsrsPersonalizer.Stage.MEDIUM), null, false)
        assertTrue(s.personalised)
        assertEquals(FsrsPersonalizer.Stage.MEDIUM, s.activeStage)
        assertTrue(s.canReset)
        assertEquals(0.52, s.activeFit!!.heldOutLossBefore!!, 1e-9)
    }

    @Test fun personalisedWeightsWithoutRecordHaveUnknownStageNotAGuess() {
        val s = FsrsPersonalizationStatus.build(250, fitted, null, null, false)
        assertTrue(s.personalised)
        assertNull(s.activeStage)
    }

    @Test fun defaultsIgnoreAStaleActiveFitRecord() {
        val s = FsrsPersonalizationStatus.build(250, FsrsWeights.DEFAULT, record(FsrsPersonalizer.Stage.FULL), null, false)
        assertFalse(s.personalised)
        assertEquals(FsrsPersonalizer.Stage.NONE, s.activeStage)
        assertNull(s.activeFit)
    }

    @Test fun fitRecordRoundTripsAndRejectsGarbage() {
        val r = FsrsFitRecord(FsrsPersonalizer.Stage.LIGHT, false, 123L, null, 0.4)
        assertEquals(r, FsrsFitRecord.decode(r.encode()))
        assertNull(FsrsFitRecord.decode("garbage"))
        assertNull(FsrsFitRecord.decode("FULL,maybe,1,0.1,0.2"))
        assertNull(FsrsFitRecord.decode("HUGE,true,1,0.1,0.2"))
        assertNull(FsrsFitRecord.decode("FULL,true,notatime,0.1,0.2"))
    }

    @Test fun nanLossesAreStoredAsAbsent() {
        val result = FsrsPersonalizer.personalize(emptyList(), FsrsWeights.DEFAULT)
        val r = FsrsFitRecord.from(result, 5L)
        assertNull(r.heldOutLossBefore)
        assertNull(r.heldOutLossAfter)
        assertEquals(r, FsrsFitRecord.decode(r.encode()))
    }

    @Test fun passUnderThresholdIsRecordedAsLastRunButChangesNoWeights() {
        val s = FsrsPersonalizationStore(tmp())
        repeat(20) { s.appendReview("c${it % 5}", it * 86_400_000L, 3) }
        s.runPersonalization(nowMs = 42L)
        val st = s.status()
        assertEquals(20, st.reviewCount)
        assertEquals(42L, st.lastRun!!.atMs)
        assertEquals(FsrsPersonalizer.Stage.NONE, st.lastRun!!.stage)
        assertFalse(st.lastRun!!.accepted)
        assertFalse(st.personalised)
        assertNull(st.activeFit)
    }

    @Test fun acceptedFitIsRememberedWithItsRecordAndRollbackRestoresThePreviousOne() {
        val s = FsrsPersonalizationStore(tmp())
        val r1 = record(FsrsPersonalizer.Stage.LIGHT, at = 1L)
        val r2 = record(FsrsPersonalizer.Stage.FULL, at = 2L)
        s.saveAccepted(fitted, r1)
        assertEquals(FsrsPersonalizer.Stage.LIGHT, s.status().activeStage)
        s.saveAccepted(fitted.copy(growth = 1.5f), r2)
        assertEquals(FsrsPersonalizer.Stage.FULL, s.status().activeStage)
        assertTrue(s.rollback())
        val st = s.status()
        assertEquals(FsrsPersonalizer.Stage.LIGHT, st.activeStage)
        assertEquals(1L, st.activeFit!!.atMs)
        assertEquals(1.4f, s.currentWeights().growth, 1e-6f)
    }

    @Test fun resetToDefaultsKeepsTheLogPausesFittingAndIsUndoableByRollback() {
        val s = FsrsPersonalizationStore(tmp())
        repeat(30) { s.appendReview("c$it", it * 1000L, 3) }
        s.saveAccepted(fitted, record(FsrsPersonalizer.Stage.MEDIUM))
        assertTrue(s.status().canReset)

        assertTrue(s.resetToDefaults())

        val st = s.status()
        assertEquals(FsrsWeights.DEFAULT, s.currentWeights())
        assertFalse(st.personalised)
        assertFalse(st.canReset)
        assertTrue(st.paused)
        assertEquals("review log must survive a reset", 30, st.reviewCount)
        assertEquals(30, s.loadReviews().size)
        // Nothing to reset the second time.
        assertFalse(s.resetToDefaults())
        // A paused pass fits nothing and records nothing.
        val before = s.status().lastRun
        val paused = s.runPersonalization(nowMs = 9L)
        assertFalse(paused.accepted)
        assertEquals(before, s.status().lastRun)
        assertEquals(FsrsWeights.DEFAULT, s.currentWeights())
        // The existing rollback restores the fitted weights and their fit record.
        assertTrue(s.rollback())
        assertEquals(1.4f, s.currentWeights().growth, 1e-6f)
        assertEquals(FsrsPersonalizer.Stage.MEDIUM, s.status().activeStage)
    }

    @Test fun allowingFittingAgainClearsThePause() {
        val s = FsrsPersonalizationStore(tmp())
        s.saveAccepted(fitted, record(FsrsPersonalizer.Stage.LIGHT))
        s.resetToDefaults()
        assertTrue(s.isPaused())
        s.setPaused(false)
        assertFalse(s.isPaused())
        assertFalse(s.status().paused)
        s.runPersonalization(nowMs = 7L)
        assertNotNull(s.status().lastRun)
    }

    @Test fun corruptFitRecordIsTreatedAsAbsent() {
        val d = tmp()
        File(d, "fsrs_fit_last.txt").writeText("###")
        File(d, "fsrs_fit_active.txt").writeText("###")
        val s = FsrsPersonalizationStore(d).status()
        assertNull(s.lastRun)
        assertNull(s.activeFit)
    }
}
