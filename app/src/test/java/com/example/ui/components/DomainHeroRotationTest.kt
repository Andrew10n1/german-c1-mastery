package com.example.ui.components

import com.example.domain.model.C1Pillar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Worker F (28 Nov 2026): hero rotation. The same eight credited photos used to
 * render identically in every context that shared a domain; [variedDomainHero] and
 * [variedPillarHero] now pick deterministically from all eight by context key, so
 * different units/topics show different photos while the same key always shows
 * the same photo. The credit still travels with the hero, so attribution stays
 * correct for whichever photo is picked.
 *
 * The exact-hero expectations below are computed from `String.hashCode()`, which
 * the JDK specifies, so they are stable across devices and runs.
 */
class DomainHeroRotationTest {

    @Test
    fun `rotation pool is exactly the eight declared heroes`() {
        assertEquals(8, DOMAIN_HERO_LIST.size)
        assertEquals(DOMAIN_HEROES.values.toList(), DOMAIN_HERO_LIST)
    }

    @Test
    fun `same context key always picks the same hero`() {
        val first = variedDomainHero("ACADEMIC_RESEARCH", "s0-diagnose")
        val second = variedDomainHero("ACADEMIC_RESEARCH", "s0-diagnose")
        assertEquals(first, second)
    }

    @Test
    fun `known keys rotate to the expected heroes`() {
        assertEquals(
            DOMAIN_HEROES["SCIENCE_TECHNOLOGY"],
            variedDomainHero("ACADEMIC_RESEARCH", "s0-diagnose")
        )
        assertEquals(
            DOMAIN_HEROES["LEGAL_ADMINISTRATIVE"],
            variedDomainHero("ACADEMIC_RESEARCH", "s1-explain")
        )
        assertEquals(
            DOMAIN_HEROES["BUSINESS_CORPORATE"],
            variedPillarHero(C1Pillar.NOMINALISIERUNG, "Nominalisierung im Griff")
        )
    }

    @Test
    fun `different context keys vary the hero`() {
        val keys = listOf(
            "s0-diagnose", "s1-explain", "tagesschau-1", "handelsblatt-1",
            "feuilleton-1", "wissen-1", "psy-1", "klima-1"
        )
        val heroes = keys.map { variedDomainHero("ACADEMIC_RESEARCH", it) }.toSet()
        assertTrue("expected at least 4 distinct heroes, got ${heroes.size}", heroes.size >= 4)
    }

    @Test
    fun `rotated hero is always one of the eight, even without a domain`() {
        val hero = variedDomainHero(null, "some-topic")
        assertTrue(hero in DOMAIN_HERO_LIST)
    }

    @Test
    fun `blank context key keeps the exact domain hero`() {
        assertEquals(domainHero("POLITICS_SOCIETY"), variedDomainHero("POLITICS_SOCIETY", ""))
        assertEquals(domainHero("POLITICS_SOCIETY"), variedDomainHero("POLITICS_SOCIETY", "   "))
        assertNull(variedDomainHero(null, ""))
    }

    @Test
    fun `blank context key keeps the exact pillar hero`() {
        assertEquals(pillarHero(C1Pillar.NOMINALISIERUNG), variedPillarHero(C1Pillar.NOMINALISIERUNG, ""))
        assertEquals(DOMAIN_HEROES["ACADEMIC_RESEARCH"], pillarHero(C1Pillar.NOMINALISIERUNG))
    }

    @Test
    fun `variedHero returns null for a blank key and a pooled hero otherwise`() {
        assertNull(variedHero(""))
        assertNull(variedHero("   "))
        assertTrue(variedHero("unit_s0_profile") in DOMAIN_HERO_LIST)
    }

    @Test
    fun `domain lookup itself is unchanged`() {
        assertEquals(
            DOMAIN_HEROES["ENVIRONMENT_URBAN"],
            domainHero("ENVIRONMENT_URBAN")
        )
        assertNotEquals(
            domainHero("ACADEMIC_RESEARCH"),
            variedDomainHero("ACADEMIC_RESEARCH", "s0-diagnose")
        )
    }
}
