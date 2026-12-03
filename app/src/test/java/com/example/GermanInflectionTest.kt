package com.example

import com.example.domain.wordsightings.GermanInflection
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane H audit fix (Wort-Sichtungen inflected forms), 3 Dec 2026 (Instinct).
 */
class GermanInflectionTest {

    @Test
    fun `regular verb generates conjugated forms`() {
        val forms = GermanInflection.formsFor("hören")
        assertTrue("hört" in forms)
        assertTrue("hörst" in forms)
        assertTrue("hörte" in forms)
        assertTrue("gehört" in forms)
    }

    @Test
    fun `separable verb generates bare stem forms and attached participle`() {
        val forms = GermanInflection.formsFor("aufhören")
        // Main clause: "Er hört jetzt auf."
        assertTrue("hört" in forms)
        // Subordinate clause: "…, weil er aufhört."
        assertTrue("aufhört" in forms)
        // Participle: "Sie hat aufgehört."
        assertTrue("aufgehört" in forms)
    }

    @Test
    fun `noun generates plurals including umlaut plural`() {
        assertTrue("Häuser" in GermanInflection.formsFor("Haus"))
        assertTrue("Bäume" in GermanInflection.formsFor("Baum"))
        assertTrue("Mieten" in GermanInflection.formsFor("Miete"))
        assertTrue("Kinder" in GermanInflection.formsFor("Kind"))
    }

    @Test
    fun `diphthong umlauts the first vowel not the u`() {
        val forms = GermanInflection.formsFor("Haus")
        assertTrue("Häuser" in forms)
        assertFalse(forms.any { it.contains("aüs", ignoreCase = true) })
    }

    @Test
    fun `adjective generates declension endings`() {
        val forms = GermanInflection.formsFor("nachhaltig")
        assertTrue("nachhaltige" in forms)
        assertTrue("nachhaltigen" in forms)
    }

    @Test
    fun `word ending in n is not treated as adjective`() {
        val forms = GermanInflection.formsFor("tun")
        assertFalse("tuner" in forms.map { it.lowercase() })
    }

    @Test
    fun `short words are returned unchanged`() {
        assertTrue(GermanInflection.formsFor("Ehe").contains("Ehe"))
    }
}
