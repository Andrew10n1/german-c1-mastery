package com.example.domain.engine

import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain

/**
 * Explicit mapping between the two taxonomies used by the engine.
 *
 * Pillar ids are lowercase German terms ("rhetorik"), skill ids are uppercase
 * English labels ("SPEAKING"). Looking one up with the other's id silently
 * returned null, which dropped skill-gap evidence from the planner boundary.
 * All cross-taxonomy lookups must go through this object.
 */
object C1Taxonomy {

    fun skillFor(pillar: C1Pillar): C1SkillDomain = when (pillar) {
        C1Pillar.NOMINALISIERUNG,
        C1Pillar.SATZGEFUEGE,
        C1Pillar.KONJUNKTIV -> C1SkillDomain.GRAMMAR
        // D7 (29 Nov 2026): the two collocation patterns are vocabulary, like NOMEN_VERB.
        C1Pillar.NOMEN_VERB,
        C1Pillar.ADJEKTIV_NOMEN,
        C1Pillar.VERB_ADVERB -> C1SkillDomain.VOCABULARY
        C1Pillar.MODALPARTIKELN -> C1SkillDomain.PRAGMATICS
        C1Pillar.RHETORIK -> C1SkillDomain.SPEAKING
    }

    fun pillarsFor(skill: C1SkillDomain): Set<C1Pillar> =
        C1Pillar.entries.filter { skillFor(it) == skill }.toSet()
}
