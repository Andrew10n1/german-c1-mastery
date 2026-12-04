package com.example

import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.FsrsReviewHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FsrsReviewHistoryTest {
    private fun obs(type: String, card: String?, raw: String, at: Long) = LearningObservationEntity(
        "o$at", null, type, card ?: "x", null, null, "{}", raw, "v", 0f, false, null, card, null, at, "VOCABULARY"
    )

    @Test
    fun `keeps only saved-word reviews with a valid grade, sorted by time`() {
        val rows = listOf(
            obs("PERSONAL_VOCAB_SELF_REVIEW", "c1", """{"selfRating":3}""", 20),
            obs("PERSONAL_VOCAB_SELF_REVIEW", "c1", """{"selfRating":1}""", 10),
            obs("PERSONAL_VOCAB_SELF_REVIEW", "c2", """{"selfRating":9}""", 11),
            obs("PERSONAL_VOCAB_SELF_REVIEW", null, """{"selfRating":2}""", 12),
            obs("PERSONAL_VOCAB_SELF_REVIEW", "c3", "not json", 13),
            obs("OTHER_TASK", "c4", """{"selfRating":4}""", 14)
        )
        val ev = FsrsReviewHistory.fromObservations(rows)
        assertEquals(listOf(10L, 20L), ev.map { it.epochMs })
        assertEquals(listOf(1, 3), ev.map { it.grade })
    }

    @Test
    fun `small history keeps default parameters`() {
        val rows = (1..50).map { obs("PERSONAL_VOCAB_SELF_REVIEW", "c${it % 5}", """{"selfRating":3}""", it * 86_400_000L) }
        assertFalse(FsrsReviewHistory.fit(rows).accepted)
    }
}
