package com.example

import com.example.domain.engine.ReadingCardEvidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingCardEvidenceTest {
    @Test fun finishingWithoutAnsweringEverythingGivesNoScore() {
        assertNull(ReadingCardEvidence.scorePercent(emptyMap(), 4))
        assertNull(ReadingCardEvidence.scorePercent(mapOf(0 to true, 1 to true), 4))
        assertNull(ReadingCardEvidence.scorePercent(emptyMap(), 0))
    }

    @Test fun completeCardScoresFirstChoices() {
        assertEquals(75, ReadingCardEvidence.scorePercent(mapOf(0 to true, 1 to true, 2 to false, 3 to true), 4))
        assertEquals(0, ReadingCardEvidence.scorePercent(mapOf(0 to false), 1))
    }

    @Test fun reliabilityGrowsWithQuestionCountAndIsBounded() {
        assert(ReadingCardEvidence.reliability(2) < ReadingCardEvidence.reliability(5))
        assertEquals(0.7f, ReadingCardEvidence.reliability(50), 0f)
    }
}
