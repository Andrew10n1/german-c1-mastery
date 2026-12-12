package com.example

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.engine.MistakePatternInsights
import org.junit.Assert.assertEquals
import org.junit.Test

/** 12 Dec 2026: mistake-insights data, which error patterns keep coming back. */
class MistakePatternInsightsTest {
    private val day = 86_400_000L
    private val now = 100 * day

    private fun m(key: String, archetype: String, daysAgo: Int, occurrences: Int = 1, resolved: Boolean = false) =
        MistakeLedgerEntity(
            mistakeKey = key, sourceItemId = key, pillarId = "p", archetypeId = archetype,
            contextSnippet = "", wrongChoice = "w_$key", correctForm = "r_$key", explanationDe = "",
            occurrences = occurrences, remediationPasses = 0, isResolved = resolved, lastSeenAt = now - daysAgo * day
        )

    @Test
    fun recurringOwnProductionErrorsLead() {
        val rows = MistakePatternInsights.rows(
            listOf(
                m("quiz_1", "CASE_GOVERNMENT", 1),
                m("quiz_2", "CASE_GOVERNMENT", 2),
                m("quiz_3", "CASE_GOVERNMENT", 20, resolved = true),
                m("writing_1", "WORD_ORDER_KLAMMER", 3, occurrences = 3),
                m("pf_1", "WORD_ORDER_KLAMMER", 20)
            ), now
        )
        val first = rows.first()
        assertEquals("WORD_ORDER_KLAMMER", first.archetypeId)
        assertEquals("Wortstellung & Satzklammer", first.labelDe)
        assertEquals(1, first.recurring)
        assertEquals(2, first.openInOwnProduction)
        assertEquals(4, first.totalOccurrences)
        assertEquals("w_writing_1", first.latest?.wrong)

        val cases = rows.single { it.archetypeId == "CASE_GOVERNMENT" }
        assertEquals(2, cases.open)
        assertEquals(1, cases.mastered)
        assertEquals(0, cases.openInOwnProduction)
        assertEquals(MistakePatternInsights.Trend.RISING, cases.trend)
    }
}
