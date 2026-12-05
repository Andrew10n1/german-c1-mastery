package com.example

import com.example.domain.engine.VocabularySrsRollout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 5 Dec 2026, Instinct, lane G (audit batch 2).
 *
 * Pins [VocabularySrsRollout.contentAddressedCardId], the stable,
 * collision-resistant id scheme for content-addressed SRS cards
 * (pronunciation lines). Replaces `"pron_${line.hashCode()}"`: String.hashCode
 * is stable but not injective, so two different lines could share one SRS
 * card and corrupt each other's schedule.
 *
 * Pure JVM, no Robolectric; CI is the compile/test proof.
 */
class ContentAddressedCardIdTest {

    @Test
    fun sameContentSameId() {
        val a = VocabularySrsRollout.contentAddressedCardId("pron_", "Der Dativ ist dem Genitiv sein Tod.")
        val b = VocabularySrsRollout.contentAddressedCardId("pron_", "Der Dativ ist dem Genitiv sein Tod.")
        assertEquals(a, b)
    }

    @Test
    fun differentContentDifferentId() {
        val a = VocabularySrsRollout.contentAddressedCardId("pron_", "Der Dativ ist dem Genitiv sein Tod.")
        val b = VocabularySrsRollout.contentAddressedCardId("pron_", "Der Dativ ist dem Genitiv seinen Tod.")
        assertNotEquals(a, b)
    }

    @Test
    fun idCarriesPrefixAndFixedLengthHash() {
        val id = VocabularySrsRollout.contentAddressedCardId("pron_", "Zeile")
        assertTrue(id.startsWith("pron_"))
        // 24 hex chars of SHA-256 after the prefix.
        assertEquals("pron_".length + 24, id.length)
        assertTrue(id.removePrefix("pron_").all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun prefixSeparatesCardFamilies() {
        val a = VocabularySrsRollout.contentAddressedCardId("pron_", "gleiche Zeile")
        val b = VocabularySrsRollout.contentAddressedCardId("vocab_", "gleiche Zeile")
        assertNotEquals(a, b)
    }
}
