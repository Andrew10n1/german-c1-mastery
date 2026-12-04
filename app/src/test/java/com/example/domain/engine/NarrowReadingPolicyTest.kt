package com.example.domain.engine

import com.example.domain.model.C1ReadingPassage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Narrow reading (owner-approved, 4 Dec 2026, Instinct): next-in-series selection. */
class NarrowReadingPolicyTest {

    private fun part(n: Int, series: String? = "s1") = C1ReadingPassage(
        id = "rp_$n", domain = "D", textType = "ESSAY", cefrLevel = "C1",
        wordCount = 100, source = "s", title = "Teil $n", text = "t",
        comprehensionTasks = emptyList(),
        seriesId = series, seriesTitle = "Serie", seriesOrder = n
    )

    private val series = listOf(part(1), part(2), part(3))

    @Test
    fun `after part 1 the next pick is part 2`() {
        assertEquals("rp_2", NarrowReadingPolicy.nextInSeries(series, setOf("rp_1"))?.id)
    }

    @Test
    fun `no series started means no continuation`() {
        assertNull(NarrowReadingPolicy.nextInSeries(series, emptySet()))
    }

    @Test
    fun `completed series yields nothing`() {
        assertNull(NarrowReadingPolicy.nextInSeries(series, setOf("rp_1", "rp_2", "rp_3")))
    }

    @Test
    fun `a gap does not skip ahead`() {
        // Part 2 read without part 1: no continuation (part 1 is unread but has no completed predecessor... part 1 IS unread and order 1 has no predecessor).
        assertNull(NarrowReadingPolicy.nextInSeries(series, setOf("rp_2")))
    }

    @Test
    fun `non-series passages are ignored`() {
        val plain = part(9, series = null)
        assertNull(NarrowReadingPolicy.nextInSeries(listOf(plain), setOf("rp_9")))
    }

    @Test
    fun `two started series pick the lower order`() {
        val other = listOf(
            C1ReadingPassage("x_1", "D", "ESSAY", "C1", 100, "s", "X1", "t", emptyList(), "s2", "Andere", 1),
            C1ReadingPassage("x_2", "D", "ESSAY", "C1", 100, "s", "X2", "t", emptyList(), "s2", "Andere", 2)
        )
        val pick = NarrowReadingPolicy.nextInSeries(series + other, setOf("rp_1", "rp_2", "x_1"))
        assertEquals("x_2", pick?.id)
    }
}
