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
 * with no attested split gets no chips). Synonym/antonym fixtures are
 * VERBATIM entries from app/src/main/assets/c1_synonym_antonym_bank.json
 * (SHA 106d9497 @ a7ac5317) — syn_001 / syn_013 / syn_029 / syn_030 with
 * their real ids, relations, partners, examples and sources.
 * 29 Nov 2026, visual maps: centre-word fallback (`centreWordFor`),
 * token formation lookup (`firstSplittableToken`) and token
 * synonym/antonym lookup (`synonymAntonymForTokens` + the `expression`
 * parameter of `semanticMapFor`) — verbatim bank entries
 * (c1_collocations_bank.json, blob deb0a683 @ 24bbfc0b).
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
    // NOTE (29 Nov 2026; D7 29 Nov 2026 — ADJEKTIV_NOMEN / VERB_ADVERB are now
    // C1Pillar entries, owner decision): col_ges_095 uses C1Pillar.ADJEKTIV_NOMEN
    // as written — its ADJECTIVE_NOUN pattern IS asserted. The other cards that
    // the bank tags ADJEKTIV_NOMEN / VERB_ADVERB still use NOMEN_VERB here (the
    // pre-D7 substitution) — no test asserts their pillar; reassigning them to
    // their true pillars is a follow-up, not part of this fix.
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

    /**
     * Verbatim synonym/antonym bank entries (syn_001 / syn_013 / syn_029 /
     * syn_030 from c1_synonym_antonym_bank.json, SHA 106d9497) plus two
     * malformed entries that the parser must skip: one with a blank
     * partner, one with an unknown relation. The malformed ids are
     * synthetic (syn_998 / syn_999) and never asserted as parsed pairs.
     */
    private val synonymBankJson = """
        {
          "entryCount": 30,
          "reviewStatus": "ai-curated-editorial-review-pending",
          "entries": [
            {"id":"syn_001","headword":"erheblich","relation":"SYNONYM","partner":"deutlich","register":"Bildungssprache C1","exampleDe":"Der Unterschied ist erheblich beziehungsweise deutlich sichtbar.","source":"repo golden-seed pair; standard usage"},
            {"id":"syn_013","headword":"erheblich","relation":"ANTONYM","partner":"unerheblich","register":"Bildungssprache C1","exampleDe":"Der Unterschied ist erheblich, nicht unerheblich.","source":"morphological antonym; standard usage"},
            {"id":"syn_029","headword":"ansteigend","relation":"ANTONYM","partner":"rückläufig","register":"Bildungssprache C1","exampleDe":"Die Fallzahlen sind ansteigend, nicht rückläufig.","source":"repo ai-evaluation-cases pair; standard usage"},
            {"id":"syn_030","headword":"deutlich","relation":"SYNONYM","partner":"markant","register":"Bildungssprache C1","exampleDe":"Der Unterschied ist deutlich beziehungsweise markant.","source":"standard German C1 usage"},
            {"id":"syn_998","headword":"erheblich","relation":"SYNONYM","partner":"","register":"Bildungssprache C1","exampleDe":"","source":"malformed fixture: blank partner"},
            {"id":"syn_999","headword":"erheblich","relation":"HYPERNYM","partner":"bedeutend","register":"Bildungssprache C1","exampleDe":"","source":"malformed fixture: unknown relation"}
          ]
        }
    """.trimIndent()

    @Test
    fun `synonym antonym bank parses verbatim entries and skips malformed ones`() {
        val pairs = parseSynonymAntonymBank(synonymBankJson)
        assertEquals(4, pairs.size)
        val syn001 = pairs.first { it.id == "syn_001" }
        assertEquals("erheblich", syn001.headword)
        assertEquals(SemanticRelation.SYNONYM, syn001.relation)
        assertEquals("deutlich", syn001.partner)
        assertEquals("Bildungssprache C1", syn001.register)
        assertEquals(
            "Der Unterschied ist erheblich beziehungsweise deutlich sichtbar.",
            syn001.exampleDe
        )
        assertEquals("repo golden-seed pair; standard usage", syn001.source)
        val syn013 = pairs.first { it.id == "syn_013" }
        assertEquals(SemanticRelation.ANTONYM, syn013.relation)
        assertEquals("unerheblich", syn013.partner)
        assertEquals("Der Unterschied ist erheblich, nicht unerheblich.", syn013.exampleDe)
        val syn029 = pairs.first { it.id == "syn_029" }
        assertEquals("ansteigend", syn029.headword)
        assertEquals(SemanticRelation.ANTONYM, syn029.relation)
        assertEquals("rückläufig", syn029.partner)
        assertEquals("Die Fallzahlen sind ansteigend, nicht rückläufig.", syn029.exampleDe)
        val syn030 = pairs.first { it.id == "syn_030" }
        assertEquals("deutlich", syn030.headword)
        assertEquals(SemanticRelation.SYNONYM, syn030.relation)
        assertEquals("markant", syn030.partner)
        assertEquals("Der Unterschied ist deutlich beziehungsweise markant.", syn030.exampleDe)
    }

    @Test
    fun `synonym antonym bank parser returns empty for malformed json`() {
        assertTrue(parseSynonymAntonymBank("{not json").isEmpty())
        assertTrue(parseSynonymAntonymBank("").isEmpty())
        assertTrue(parseSynonymAntonymBank("{}").isEmpty())
    }

    @Test
    fun `semantic map shows synonym and antonym from the bank with id and review label`() {
        val pairs = parseSynonymAntonymBank(synonymBankJson)
        val map = semanticMapFor("erheblich", bankCards, pairs)
        val synonyms = map.nodes.filter { it.relation == SemanticRelation.SYNONYM }
        assertEquals(listOf("deutlich"), synonyms.map { it.word })
        val antonyms = map.nodes.filter { it.relation == SemanticRelation.ANTONYM }
        assertEquals(listOf("unerheblich"), antonyms.map { it.word })
        val synNode = synonyms.first()
        assertTrue(synNode.note?.contains("Synonymbank: syn_001") == true)
        assertTrue(synNode.note?.contains("KI-kuratiert, Prüfung ausstehend") == true)
        assertTrue(
            synNode.note?.contains("Der Unterschied ist erheblich beziehungsweise deutlich sichtbar.") == true
        )
        val antNode = antonyms.first()
        assertTrue(antNode.note?.contains("Synonymbank: syn_013") == true)
        assertTrue(antNode.note?.contains("KI-kuratiert, Prüfung ausstehend") == true)
    }

    @Test
    fun `synonym antonym lookup is symmetric via partner matches`() {
        val pairs = parseSynonymAntonymBank(synonymBankJson)
        val map = semanticMapFor("deutlich", bankCards, pairs)
        val synonyms = map.nodes.filter { it.relation == SemanticRelation.SYNONYM }
        // "deutlich" is the partner of syn_001 (erheblich → deutlich) and the
        // headword of syn_030 (deutlich → markant): both directions surface.
        assertEquals(listOf("erheblich", "markant"), synonyms.map { it.word })
        assertTrue(synonyms.first { it.word == "erheblich" }.note?.contains("Synonymbank: syn_001") == true)
        assertTrue(synonyms.first { it.word == "markant" }.note?.contains("Synonymbank: syn_030") == true)
        val rising = semanticMapFor("ansteigend", bankCards, pairs)
        val antonyms = rising.nodes.filter { it.relation == SemanticRelation.ANTONYM }
        assertEquals(listOf("rückläufig"), antonyms.map { it.word })
        assertTrue(antonyms.first().note?.contains("Synonymbank: syn_029") == true)
    }

    @Test
    fun `semantic map stays empty of synonyms when the bank holds none for the word`() {
        val pairs = parseSynonymAntonymBank(synonymBankJson)
        val map = semanticMapFor("anfrage", bankCards, pairs)
        assertTrue(
            "no pairs supplied for this headword → groups stay empty",
            map.nodes.none {
                it.relation == SemanticRelation.SYNONYM || it.relation == SemanticRelation.ANTONYM
            }
        )
    }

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
            "no pairs supplied → groups stay empty",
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

    // 29 Nov 2026, visual maps: the centre-word fallback, the token
    // formation lookup and the token synonym/antonym lookup. Fixtures
    // are verbatim bank entries (c1_collocations_bank.json, blob
    // deb0a683 @ 24bbfc0b; c1_synonym_antonym_bank.json, blob 106d9497).

    @Test
    fun `centreWordFor falls back to the longest token for headword-less expressions`() {
        // Verbatim bank entries with no capitalised token (verb/adverb
        // collocations): the map centres on the longest token instead of
        // rendering nothing.
        assertEquals("jemandem", centreWordFor("sich mit jemandem einigen"))
        assertEquals("verzichten", centreWordFor("auf etwas verzichten"))
        // A headword still wins over a longer lowercase token.
        assertEquals("Studium", centreWordFor("ein Studium aufnehmen"))
        assertEquals("Belege", centreWordFor("Belege anführen"))
        assertEquals("Untersuchung", centreWordFor("eine Untersuchung durchführen"))
        assertEquals("", centreWordFor(""))
    }

    @Test
    fun `firstSplittableToken finds the verb split of a verb-final collocation`() {
        // Verbatim bank entries: the split follows the words the card
        // contains, not only its headword.
        assertEquals("aufnehmen", firstSplittableToken("ein Studium aufnehmen"))
        assertEquals("anführen", firstSplittableToken("Belege anführen"))
        assertEquals("Untersuchung", firstSplittableToken("eine Untersuchung durchführen"))
        assertNull(firstSplittableToken("eine Entscheidung treffen"))
        assertNull(firstSplittableToken("Quatschwort"))
        val aufnehmen = wordFormationFor("aufnehmen")
        assertEquals(
            listOf("auf" to MorphemeKind.PREFIX, "nehmen" to MorphemeKind.ROOT),
            aufnehmen.morphemes.map { it.text to it.kind }
        )
        assertTrue(decompositionIsComplete(aufnehmen))
        val anfuehren = wordFormationFor("anführen")
        assertEquals(
            listOf("an" to MorphemeKind.PREFIX, "führen" to MorphemeKind.ROOT),
            anfuehren.morphemes.map { it.text to it.kind }
        )
        assertTrue(decompositionIsComplete(anfuehren))
    }

    @Test
    fun `synonym antonym lookup matches per token of the expression`() {
        // The bank's words are adjectives, verbs and connectors, while a
        // collocation's headword is almost always a noun — a headword-only
        // lookup can never fire. The token lookup matches the words the
        // card actually contains.
        val pairs = parseSynonymAntonymBank(synonymBankJson)
        val nodes = synonymAntonymForTokens("Kosten deutlich senken", pairs)
        assertEquals(listOf("erheblich", "markant"), nodes.map { it.word })
        assertTrue(nodes.all { it.relation == SemanticRelation.SYNONYM })
        assertTrue(nodes.first { it.word == "erheblich" }.note?.contains("Synonymbank: syn_001") == true)
        assertTrue(nodes.first { it.word == "markant" }.note?.contains("Synonymbank: syn_030") == true)
        // A single-word expression behaves exactly like the headword lookup.
        assertEquals(
            synonymAntonymFor("deutlich", pairs).map { it.word },
            synonymAntonymForTokens("deutlich", pairs).map { it.word }
        )
        assertTrue(synonymAntonymForTokens("eine Untersuchung durchführen", pairs).isEmpty())
    }

    @Test
    fun `semantic map with expression renders token synonyms for a noun headword`() {
        // "Kosten deutlich senken" (col_arb_100, verbatim) centres on the
        // noun "Kosten" — which no bank pair mentions — but the expression
        // token "deutlich" carries two synonym relations.
        val pairs = parseSynonymAntonymBank(synonymBankJson)
        val kosten = card(
            "col_arb_100", C1Pillar.NOMEN_VERB, "Kosten deutlich senken",
            "to reduce costs significantly",
            "Durch Automatisierung ließen sich die Stückkosten deutlich senken.",
            "Goethe C1 / Arbeit & Wirtschaft"
        )
        val withoutExpression = semanticMapFor("Kosten", listOf(kosten), pairs)
        assertTrue(
            "headword-only lookup can never fire: no bank pair mentions a noun headword",
            withoutExpression.nodes.none {
                it.relation == SemanticRelation.SYNONYM || it.relation == SemanticRelation.ANTONYM
            }
        )
        val withExpression = semanticMapFor(
            "Kosten", listOf(kosten), pairs, expression = "Kosten deutlich senken"
        )
        val synonyms = withExpression.nodes.filter { it.relation == SemanticRelation.SYNONYM }
        assertEquals(listOf("erheblich", "markant"), synonyms.map { it.word })
        // The REGISTER group still self-attests on the centre word.
        assertEquals(
            listOf("Arbeit & Wirtschaft"),
            withExpression.nodes.filter { it.relation == SemanticRelation.REGISTER }.map { it.word }
        )
    }
}

