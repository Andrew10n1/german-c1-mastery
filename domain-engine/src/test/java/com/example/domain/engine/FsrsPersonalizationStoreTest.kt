package com.example.domain.engine

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsPersonalizationStoreTest {
    private fun tmp() = File.createTempFile("fsrs", "dir").let { it.delete(); it.mkdirs(); it }

    @Test fun logRoundTripsAndDefaultsWhenEmpty() {
        val s = FsrsPersonalizationStore(tmp())
        assertEquals(FsrsWeights.DEFAULT, s.currentWeights())
        assertTrue(s.loadReviews().isEmpty())
        s.appendReview("a\tb", 5L, 3)
        s.appendReview("c", 9L, 1)
        val r = s.loadReviews()
        assertEquals(2, r.size)
        assertEquals("a b", r[0].cardId)
        assertEquals(1, r[1].grade)
    }

    @Test fun appendAfterATornLastLineKeepsTheNewReview() {
        // Bug sweep 12 Dec 2026 (BA-19): a kill mid-append leaves a line without its newline.
        val dir = tmp()
        val s = FsrsPersonalizationStore(dir)
        s.appendReview("a", 5L, 3)
        File(dir, "fsrs_review_log.tsv").appendText("b\t7")
        s.appendReview("c", 9L, 2)
        val r = s.loadReviews()
        assertEquals(listOf("a", "c"), r.map { it.cardId })
        assertEquals(2, r[1].grade)
    }

    @Test fun saveAndRollbackKeepsPrevious() {
        val s = FsrsPersonalizationStore(tmp())
        val w1 = FsrsWeights.DEFAULT.copy(growth = 1.2f)
        val w2 = FsrsWeights.DEFAULT.copy(growth = 1.4f)
        assertFalse(s.rollback())
        s.saveAccepted(w1)
        s.saveAccepted(w2)
        assertEquals(1.4f, s.currentWeights().growth, 1e-6f)
        assertEquals(1.2f, s.previousWeights()!!.growth, 1e-6f)
        assertTrue(s.rollback())
        assertEquals(1.2f, s.currentWeights().growth, 1e-6f)
        assertNull(s.previousWeights())
    }

    @Test fun runPersonalizationUnderThresholdChangesNothing() {
        val s = FsrsPersonalizationStore(tmp())
        repeat(20) { s.appendReview("c${it % 5}", it * 86_400_000L, 3) }
        val r = s.runPersonalization()
        assertFalse(r.accepted)
        assertEquals(FsrsWeights.DEFAULT, s.currentWeights())
    }

    @Test fun corruptWeightsFallBackToDefaults() {
        val d = tmp()
        File(d, "fsrs_weights_current.txt").writeText("not,numbers")
        assertEquals(FsrsWeights.DEFAULT, FsrsPersonalizationStore(d).currentWeights())
    }

    @Test fun preFsrs45WeightFilesAreIgnored() {
        // 12 Dec 2026: an unprefixed file holds weights of the old transition; they must not be read as FSRS-4.5.
        val d = tmp()
        File(d, "fsrs_weights_current.txt").writeText("0.4,0.8,2.4,5.8,1.2,0.35,0.6,1.5")
        assertEquals(FsrsWeights.DEFAULT, FsrsPersonalizationStore(d).currentWeights())
    }
}
