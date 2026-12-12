package com.example

import com.example.domain.engine.RealProbeRotation
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 12 Dec 2026 engine audit, finding 3: real cloze rotates into the daily pool and leads repair. */
class RealProbeRotationTest {
    private fun q(id: String, pillar: C1Pillar, ai: Boolean = false, url: String? = null) = C1QuizItem(
        id = id, pillar = pillar, difficulty = 3, archetype = ErrorArchetype.REGISTER_COLLOCATION,
        promptDe = id, contextSnippet = "", options = listOf("a", "b"), correctIndex = 0,
        visualDiagram = VisualDiagramType.COLLOCATION_NETWORK, explanationDe = "", explanationEn = "", trapNote = "",
        isAiGenerated = ai, sourceResourceUrl = url
    )

    private val pool = C1Pillar.entries.flatMap { p -> (0 until 100).map { q("cloze_${p.name}_$it", p, url = "https://x") } }

    @Test
    fun dailySliceIsPillarBalancedAndBounded() {
        val day = RealProbeRotation.forDay(pool, 20_000L, perPillar = 10)
        assertEquals(C1Pillar.entries.size * 10, day.size)
        day.groupBy { it.pillar }.values.forEach { assertEquals(10, it.size) }
        assertEquals(day.size, day.map { it.id }.toSet().size)
    }

    @Test
    fun sliceIsStableWithinADayAndRotatesAcrossDays() {
        val a = RealProbeRotation.forDay(pool, 20_000L).map { it.id }
        assertEquals(a, RealProbeRotation.forDay(pool.shuffled(), 20_000L).map { it.id })
        assertNotEquals(a, RealProbeRotation.forDay(pool, 20_001L).map { it.id })
    }

    @Test
    fun smallPillarsAreKeptWhole() {
        val small = listOf(q("cloze_k1", C1Pillar.KONJUNKTIV, url = "https://x"))
        assertEquals(1, RealProbeRotation.forDay(small, 1L).size)
        assertTrue(RealProbeRotation.forDay(emptyList(), 1L).isEmpty())
    }

    @Test
    fun repairPrefersRealThenLearnerTargetedThenOther() {
        val real = q("real", C1Pillar.NOMEN_VERB, url = "https://de.wikipedia.org/w/index.php?oldid=1")
        val ai = q("ai", C1Pillar.NOMEN_VERB, ai = true, url = "https://example.org")
        val static = q("static", C1Pillar.NOMEN_VERB)
        assertEquals(listOf("real", "ai", "static"), listOf(static, ai, real).sortedBy { RealProbeRotation.repairRank(it) }.map { it.id })
    }

    /** 12 Dec 2026: colloquial and Swabian banks get a fixed daily share, stable per day. */
    @Test
    fun everydayShareTakesEachBankAndRotates() {
        val items = (0 until 50).map { q("cloze_ugs-$it", C1Pillar.MODALPARTIKELN, url = "https://x") } +
            (0 until 50).map { q("cloze_schwaeb-$it", C1Pillar.MODALPARTIKELN, url = "https://x") } +
            (0 until 50).map { q("cloze_other-$it", C1Pillar.MODALPARTIKELN, url = "https://x") }
        val day = RealProbeRotation.everyday(items, 20_000L)
        assertEquals(12, day.count { it.id.startsWith("cloze_ugs-") })
        assertEquals(12, day.count { it.id.startsWith("cloze_schwaeb-") })
        assertEquals(0, day.count { it.id.startsWith("cloze_other-") })
        assertEquals(day.map { it.id }, RealProbeRotation.everyday(items.shuffled(), 20_000L).map { it.id })
        assertNotEquals(day.map { it.id }, RealProbeRotation.everyday(items, 20_001L).map { it.id })
    }
}
