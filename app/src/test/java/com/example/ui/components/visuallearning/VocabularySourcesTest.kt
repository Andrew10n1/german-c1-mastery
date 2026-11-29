package com.example.ui.components.visuallearning

import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for VocabularySources.kt (worker B, completion run).
 *
 * Fixtures are VERBATIM bank entries from
 * app/src/main/assets/c1_collocations_bank.json (SHA eff6fc50 @ d84940df)
 * — copied with their real ids, expressions, glosses, examples and
 * registers — so the tests certify the providers against real repo data,
 * not synthetic German. The morpheme assertions certify the vetted table
 * (154 splits); the "Entscheidung" test certifies the honesty rule (a word
 * with no attested split gets no chips).
 */
class VocabularySourcesTest {

    private fun card(
        id: String,
        pillar: C1Pillar,
        expression: String,
        meaningEn: String,
        exampleDe: String,
        register: String,
        trapWarning: String = ""
    ) = C1VocabCard(
        id = id, pillar = pillar, expression = expression,
        grammarTag = "", register = register, meaningEn = meaningEn,
        exampleDe = exampleDe, trapWarning = trapWarning,
        visualHint = "", diagramType = VisualDiagramType.COLLOCATION_NETWORK
    )

    /** Real bank entries (verbatim, with ids) used by every test below. */
    // NOTE (29 Nov 2026): the bank's own pillars ADJEKTIV_NOMEN / VERB_ADVERB have no
    // C1Pillar entry, so those cards use NOMEN_VERB here - no test asserts their pillar.
    // col_ges_095 keeps the missing ADJEKTIV_NOMEN reference: its ADJECTIVE_NOUN pattern
    // IS asserted, so it cannot be substituted without weakening the test; it needs a
    // C1Pillar entry (production) or an assertion change.
    private val bankCards = listOf(
        card(
            "col_bild_001", C1Pillar.NOMEN_VERB, "eine Untersuchung durchführen",
            "to conduct an investigation/study",
            "Das Institut führte eine Untersuchung zur Lesekompetenz durch.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_ges_095", C1Pillar.ADJEKTIV_NOMEN, "eine gründliche Untersuchung",
            "a thorough examination",
            "Nach einer gründlichen Untersuchung war der Verdacht ausgeräumt.",
            "Goethe C1 / Gesundheit & Medizin"
        ),
        card(
            "col_arb_005", C1Pillar.NOMEN_VERB, "eine Entscheidung treffen",
            "to make a decision",
            "Der Vorstand traf eine einstimmige Entscheidung.",
            "Goethe C1 / Arbeit & Wirtschaft",
            "Entscheidung treffen; ‚eine Wahl treffen', aber ‚einen Entschluss fassen'."
        ),
        card(
            "col_med_069", C1Pillar.NOMEN_VERB, "eine Anfrage stellen",
            "to submit a request",
            "Über das Kontaktformular lassen sich Anfragen stellen.",
            "Goethe C1 / Medien & Technik"
        ),
        card(
            "col_bild_045", C1Pillar.NOMEN_VERB, "starke Nachfrage",
            "strong demand",
            "Kurse für Wirtschaftsdeutsch verzeichnen starke Nachfrage.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_bild_091", C1Pillar.NOMEN_VERB, "eine repräsentative Umfrage",
            "a representative survey",
            "Die Aussage stützt sich auf eine repräsentative Umfrage unter 2.000 Studierenden.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_med_042", C1Pillar.NOMEN_VERB, "Nachfrage bestehen",
            "to exist as demand",
            "Nach tragbaren Geräten besteht große Nachfrage.",
            "Goethe C1 / Medien & Technik"
        ),
        card(
            "col_bild_016", C1Pillar.NOMEN_VERB, "einen Beitrag leisten",
            "to make a contribution",
            "Die Weiterbildung leistet einen wichtigen Beitrag zur Chancengleichheit.",
            "Goethe C1 / Bildung & Wissenschaft",
            "Beitrag leisten, nicht ‚geben'."
        )
    )

    @Test
    fun `collocation web returns attested collocations with example gloss and source`() {
        val nodes = collocationWebFor("untersuchung", bankCards)
        assertEquals(2, nodes.size)
        val verbNoun = nodes.first { it.expression == "eine Untersuchung durchführen" }
        assertEquals(CollocationPattern.VERB_NOUN, verbNoun.pattern)
        assertEquals(
            "Das Institut führte eine Untersuchung zur Lesekompetenz durch.",
            verbNoun.exampleDe
        )
        assertEquals("to conduct an investigation/study", verbNoun.meaningEn)
        assertEquals("Kollokationsbank: col_bild_001", verbNoun.sourceLabel)
        val adjectiveNoun = nodes.first { it.expression == "eine gründliche Untersuchung" }
        assertEquals(CollocationPattern.ADJECTIVE_NOUN, adjectiveNoun.pattern)
        assertEquals("Kollokationsbank: col_ges_095", adjectiveNoun.sourceLabel)
    }

    @Test
    fun `collocation web matches a whole collocation and is case-insensitive`() {
        val nodes = collocationWebFor("Eine Entscheidung Treffen", bankCards)
        assertEquals(listOf("eine Entscheidung treffen"), nodes.map { it.expression })
    }

    @Test
    fun `collocation web is empty for a headword the bank does not hold`() {
        assertTrue(collocationWebFor("Quatschwort", bankCards).isEmpty())
        assertTrue(collocationWebFor("", bankCards).isEmpty())
    }

    @Test
    fun `semantic map shows word family from the vetted table and registers from the bank`() {
        val map = semanticMapFor("anfrage", bankCards)
        assertEquals("anfrage", map.headword)
        assertNull("the gloss belongs to a collocation, not to the token", map.headwordMeaning)
        val family = map.nodes.filter { it.relation == SemanticRelation.WORD_FAMILY }
        assertEquals(listOf("Befragung", "Nachfrage", "Umfrage"), family.map { it.word })
        assertTrue(
            "family note names the attesting expression",
            family.first { it.word == "Nachfrage" }.note?.contains("Nachfrage bestehen") == true
        )
        val registers = map.nodes.filter { it.relation == SemanticRelation.REGISTER }
        assertEquals(listOf("Medien & Technik"), registers.map { it.word })
        assertTrue(
            registers.first().note?.contains("eine Anfrage stellen") == true &&
                registers.first().note?.contains("Goethe C1 / Medien & Technik") == true
        )
        assertTrue(
            "no synonym/antonym group: the repo has no source for either",
            map.nodes.none {
                it.relation == SemanticRelation.SYNONYM || it.relation == SemanticRelation.ANTONYM
            }
        )
    }

    @Test
    fun `semantic map shows two registers when collocations span two domains`() {
        val map = semanticMapFor("untersuchung", bankCards)
        assertEquals(
            listOf("Bildung & Wissenschaft", "Gesundheit & Medizin"),
            map.nodes.filter { it.relation == SemanticRelation.REGISTER }.map { it.word }
        )
        assertTrue(map.nodes.none { it.relation == SemanticRelation.WORD_FAMILY })
    }

    @Test
    fun `semantic map is empty for a headword with no bank data`() {
        assertTrue(semanticMapFor("Quatschwort", bankCards).nodes.isEmpty())
    }

    @Test
    fun `word formation reassembles the word exactly and shares real words`() {
        val data = wordFormationFor("Untersuchung")
        assertEquals("Untersuchung", data.word)
        assertEquals(
            listOf("Untersuch" to MorphemeKind.ROOT, "ung" to MorphemeKind.SUFFIX),
            data.morphemes.map { it.text to it.kind }
        )
        assertTrue("vetted split must pass the component's own guard", decompositionIsComplete(data))
        assertTrue("no morpheme gloss exists in the repo", data.morphemes.all { it.meaningDe == null })
        val ung = data.morphemes.first { it.kind == MorphemeKind.SUFFIX }
        assertEquals("shared words are capped for the chip row", 8, ung.sharedWords.size)
        assertTrue("shared -ung words come from the vetted table", "Abmachung" in ung.sharedWords)
        assertTrue("a word never lists itself as sharing its morpheme", "Untersuchung" !in ung.sharedWords)
    }

    @Test
    fun `word formation capitalises only the first morpheme for nouns`() {
        val lower = wordFormationFor("untersuchung")
        assertEquals(listOf("untersuch", "ung"), lower.morphemes.map { it.text })
        assertTrue(decompositionIsComplete(lower))
        val anfrage = wordFormationFor("Anfrage")
        assertEquals(
            listOf("An" to MorphemeKind.PREFIX, "frage" to MorphemeKind.ROOT),
            anfrage.morphemes.map { it.text to it.kind }
        )
        assertTrue(decompositionIsComplete(anfrage))
        val root = anfrage.morphemes.first { it.kind == MorphemeKind.ROOT }
        assertEquals(listOf("Befragung", "Nachfrage", "Umfrage"), root.sharedWords)
    }

    @Test
    fun `word formation is honestly empty for a word with no attested split`() {
        // "Entscheidung" is a real bank headword ("eine Entscheidung
        // treffen", col_arb_005) whose root "scheid" is not attested as a
        // standalone word in the bank — so it gets no chips, not a guess.
        val data = wordFormationFor("Entscheidung")
        assertTrue(data.morphemes.isEmpty())
        assertTrue(wordFormationFor("Quatschwort").morphemes.isEmpty())
    }

    @Test
    fun `same root unifies stem and infinitive forms only`() {
        assertTrue(sameRoot("stell", "stellen"))
        assertTrue(sameRoot("frag", "frage"))
        assertTrue(sameRoot("bauen", "bauen"))
        assertTrue(!sameRoot("ab", "an"))
        assertTrue(!sameRoot("frag", "fragt"))
    }
}

