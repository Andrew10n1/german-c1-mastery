package com.example.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Coverage-targeted input (owner-approved teaching fix, 4 Dec 2026, Instinct):
 * in-band candidate closest to the band centre wins; nothing in band -> null
 * (honest fallback to the interest pick happens in the caller).
 */
class CoverageBandSelectorTest {

    private val known = setOf("haus", "gehen", "arbeit", "heute", "machen", "sagen", "kommen", "sehen")

    /** 8 known tokens out of `total` => deterministic coverage. */
    private fun textWith(total: Int, knownCount: Int): String {
        val knownPart = known.toList().let { k -> (0 until knownCount).joinToString(" ") { k[it % k.size] } }
        val unknownPart = (0 until (total - knownCount)).joinToString(" ") { "zxq$it" }
        return "$knownPart $unknownPart".trim()
    }

    @Test
    fun `in-band candidate beats out-of-band interest pick`() {
        val texts = listOf(
            textWith(100, 90),  // 0.90, below band, interest pick (index 0)
            textWith(100, 96),  // 0.96, in band
            textWith(100, 70)   // 0.70, below band
        )
        val pick = CoverageBandSelector.pickInBand(texts, { it }, known, 0.95, 0.98, preferredIndex = 0)
        assertEquals(1, pick?.index)
        assertEquals(0.96, pick!!.coverage, 0.001)
    }

    @Test
    fun `closest to band centre wins among in-band candidates`() {
        val texts = listOf(
            textWith(100, 98),  // edge
            textWith(100, 96),  // centre 0.965 -> closest
            textWith(100, 95)   // edge
        )
        val pick = CoverageBandSelector.pickInBand(texts, { it }, known, 0.95, 0.98, preferredIndex = 2)
        assertEquals(1, pick?.index)
    }

    @Test
    fun `nothing in band returns null so caller falls back`() {
        val texts = listOf(textWith(100, 90), textWith(100, 99), textWith(100, 40))
        assertNull(CoverageBandSelector.pickInBand(texts, { it }, known, 0.95, 0.98))
    }

    @Test
    fun `too easy above band max is excluded`() {
        val texts = listOf(textWith(100, 99), textWith(100, 100))
        assertNull(CoverageBandSelector.pickInBand(texts, { it }, known, 0.95, 0.98))
    }

    @Test
    fun `band boundaries are inclusive`() {
        val texts = listOf(textWith(100, 95), textWith(100, 98))
        val pick = CoverageBandSelector.pickInBand(texts, { it }, known, 0.95, 0.98)
        assertTrue(pick != null)
        assertTrue(pick!!.index == 0 || pick.index == 1)
    }

    @Test
    fun `empty known set or empty candidates returns null`() {
        assertNull(CoverageBandSelector.pickInBand(listOf("haus"), { it }, emptySet(), 0.95, 0.98))
        assertNull(CoverageBandSelector.pickInBand(emptyList<String>(), { it }, known, 0.95, 0.98))
    }

    @Test
    fun `reading band constants match the approved targets`() {
        assertEquals(0.95, CoverageBandSelector.READING_MIN, 0.0001)
        assertEquals(0.98, CoverageBandSelector.READING_MAX, 0.0001)
        assertTrue(CoverageBandSelector.LISTENING_MIN < 0.95)
        assertTrue(CoverageBandSelector.LISTENING_MAX > 0.95)
    }
}
