package com.example.ui.components.visuallearning

import com.example.domain.model.C1Pillar
import com.example.domain.model.C1VocabCard
import com.example.domain.model.VisualDiagramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for Partnerwahl (`collocationPartnerTaskFor` /
 * `collocationPartnerOf`, 29 Nov 2026, innovation run).
 *
 * Fixtures are VERBATIM bank entries from
 * app/src/main/assets/c1_collocations_bank.json (SHA deb0a683) — copied
 * with their real ids, expressions, glosses, examples, registers and
 * trap warnings — so the tests certify the partner extraction against
 * real repo data, not synthetic German.
 *
 * NOTE on pillars: every fixture is built with `C1Pillar.NOMEN_VERB`,
 * whatever the bank's own pillar says — that is what the runtime
 * produces. `YearExpansionLoader.parseVocabCards` maps any bank pillar
 * with no `C1Pillar` entry to NOMEN_VERB, so the ADJEKTIV_NOMEN
 * (col_bild_026, col_bild_045, ...) and VERB_ADVERB (col_bild_046, ...)
 * entries below arrive as NOMEN_VERB cards in production. The tests
 * prove the partner is extracted by FORM, not by pillar: col_bild_026
 * still yields the adjective-initial task, col_bild_046 the verb-final
 * one. (There is deliberately no `C1Pillar.ADJEKTIV_NOMEN` reference
 * here — that entry does not exist, and using it is the known 1
 * remaining unit-suite compile error in `VocabularySourcesTest`.)
 *
 * NOT run here: no JDK/SDK in this workspace. CI is the arbiter.
 */
class CollocationPartnerTaskTest {

    private fun card(
        id: String,
        expression: String,
        meaningEn: String,
        exampleDe: String,
        register: String,
        trapWarning: String = ""
    ) = C1VocabCard(
        id = id, pillar = C1Pillar.NOMEN_VERB, expression = expression,
        grammarTag = "", register = register, meaningEn = meaningEn,
        exampleDe = exampleDe, trapWarning = trapWarning,
        visualHint = "", diagramType = VisualDiagramType.COLLOCATION_NETWORK
    )

    /** Verbatim bank entries used by every test below. */
    private val bankCards = listOf(
        card(
            "col_bild_001", "eine Untersuchung durchführen",
            "to conduct an investigation/study",
            "Das Institut führte eine Untersuchung zur Lesekompetenz durch.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_bild_002", "Kritik üben",
            "to voice criticism",
            "Die Opposition übte scharfe Kritik an der Bildungsreform.",
            "Goethe C1 / Bildung & Wissenschaft",
            "Nicht ‚Kritik machen‘ – immer üben."
        ),
        card(
            "col_ges2_014", "Kritik an etwas üben",
            "to criticize something",
            "Die Opposition übte scharfe Kritik am Entwurf.",
            "Goethe C1 / Gesellschaft & Politik"
        ),
        card(
            "col_kul_039", "in der Kritik stehen",
            "to be under criticism",
            "Der Sender steht wegen der Sendung in der Kritik.",
            "Goethe C1 / Kultur & Medien"
        ),
        card(
            "col_bild_083", "Kritik üben",
            "to voice criticism",
            "Der Rezensent übte scharfe Kritik an der Methodik der Untersuchung.",
            "Goethe C1 / Bildung & Wissenschaft",
            "nicht: Kritik machen"
        ),
        card(
            "col_arb_096", "Kritik einstecken",
            "to take criticism",
            "Der Vorstand musste nach dem Rückruf viel Kritik einstecken.",
            "Goethe C1 / Arbeit & Wirtschaft"
        ),
        card(
            "col_kul_051", "Kritik spalten",
            "to divide critics",
            "Der Film spaltete die Kritik: Lob für die Kamera, Hohn für das Drehbuch.",
            "Goethe C1 / Kultur & Medien"
        ),
        card(
            "col_bild_046", "in Einklang bringen",
            "to reconcile, bring into accord",
            "Die Universität brachte Forschung und Lehre in Einklang.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_umz_036", "Vor- und Nachteile abwägen",
            "to weigh pros and cons",
            "Beim Hauskauf mussten Vor- und Nachteile abgewogen werden.",
            "Goethe C1 / Alltag & Umzug"
        ),
        card(
            "col_arb_005", "eine Entscheidung treffen",
            "to make a decision",
            "Der Vorstand traf eine einstimmige Entscheidung.",
            "Goethe C1 / Arbeit & Wirtschaft",
            "Entscheidung treffen; ‚eine Wahl treffen‘, aber ‚einen Entschluss fassen‘."
        ),
        card(
            "col_med_069", "eine Anfrage stellen",
            "to submit a request",
            "Über das Kontaktformular lassen sich Anfragen stellen.",
            "Goethe C1 / Medien & Technik"
        ),
        card(
            "col_bild_016", "einen Beitrag leisten",
            "to make a contribution",
            "Die Weiterbildung leistet einen wichtigen Beitrag zur Chancengleichheit.",
            "Goethe C1 / Bildung & Wissenschaft",
            "Beitrag leisten, nicht ‚geben‘."
        ),
        card(
            "col_bild_026", "gediegenes Wissen",
            "solid, thorough knowledge",
            "Der Lehrgang vermittelt gediegenes Wissen statt bloßen Faktenpaukens.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_ges2_090", "erhebliche Kritik",
            "considerable criticism",
            "Der Gesetzentwurf stieß auf erhebliche Kritik.",
            "Goethe C1 / Gesellschaft & Politik"
        ),
        card(
            "col_bild_045", "starke Nachfrage",
            "strong demand",
            "Kurse für Wirtschaftsdeutsch verzeichnen starke Nachfrage.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_bild_042", "ausgeprägtes Bewusstsein",
            "strong awareness",
            "Die Absolventen zeigen ein ausgeprägtes Bewusstsein für Fehlquellen.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_arb_039", "attraktive Konditionen",
            "attractive terms",
            "Das Angebot bietet attraktive Konditionen für Wiedereinsteiger.",
            "Goethe C1 / Arbeit & Wirtschaft"
        ),
        card(
            "col_rec_060", "amtliche Bekanntmachung",
            "official announcement",
            "Die Änderung wurde durch amtliche Bekanntmachung wirksam.",
            "Goethe C1 / Recht & Verwaltung"
        ),
        // No-task fixtures (null expectations below).
        card(
            "col_ges_095", "eine gründliche Untersuchung",
            "a thorough examination",
            "Nach einer gründlichen Untersuchung war der Verdacht ausgeräumt.",
            "Goethe C1 / Gesundheit & Medizin"
        ),
        card(
            "col_bild_091", "eine repräsentative Umfrage",
            "a representative survey",
            "Die Aussage stützt sich auf eine repräsentative Umfrage unter 2.000 Studierenden.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_umz_023", "sich mit jemandem einigen",
            "to reach an agreement with someone",
            "Die Nachbarn einigten sich auf ruhige Stunden nach 22 Uhr.",
            "Goethe C1 / Alltag & Umzug"
        ),
        card(
            "col_umz_025", "eine Erleichterung sein",
            "to be a relief",
            "Der Umzugstransport durch die Firma war eine große Erleichterung.",
            "Goethe C1 / Alltag & Umzug"
        ),
        card(
            "col_bild_048", "von Dauer sein",
            "to be lasting",
            "Nur verankerte Lesestrategien sind von Dauer.",
            "Goethe C1 / Bildung & Wissenschaft"
        ),
        card(
            "col_arb_062", "Kritik üben an",
            "to criticize",
            "Die Belegschaft übte Kritik an der neuen Schichtregel.",
            "Goethe C1 / Arbeit & Wirtschaft"
        )
    )

    private fun byId(id: String) = bankCards.first { it.id == id }

    @Test
    fun verbFinal_col_bild_001_frameAndEvidenceVerbatim() {
        val task = collocationPartnerTaskFor(byId("col_bild_001"), bankCards)
        assertTrue(task != null)
        task!!
        assertEquals("eine Untersuchung", task.frameBefore)
        assertEquals("", task.frameAfter)
        assertEquals("durchführen", task.correctPartner)
        assertEquals(4, task.options.size)
        assertTrue(task.options.contains("durchführen"))
        assertEquals(4, task.options.distinct().size)
        assertEquals(
            "Das Institut führte eine Untersuchung zur Lesekompetenz durch.",
            task.exampleDe
        )
        assertEquals("to conduct an investigation/study", task.meaningEn)
        assertEquals("Goethe C1 / Bildung & Wissenschaft", task.register)
        assertNull(task.trapWarning)
        assertEquals("Kollokationsbank: col_bild_001", task.sourceLabel)
    }

    @Test
    fun verbFinal_col_bild_002_trapWarningAndAmbiguityExclusion() {
        val task = collocationPartnerTaskFor(byId("col_bild_002"), bankCards)
        assertTrue(task != null)
        task!!
        assertEquals("Kritik", task.frameBefore)
        assertEquals("üben", task.correctPartner)
        assertEquals("Nicht ‚Kritik machen‘ – immer üben.", task.trapWarning)
        assertEquals(4, task.options.size)
        // Ambiguity rule: "Kritik" is attested with üben, einstecken,
        // spalten and stehen — none of the others may be a distractor,
        // or the task would mark correct German wrong.
        assertTrue(task.options.contains("üben"))
        assertTrue(!task.options.contains("einstecken"))
        assertTrue(!task.options.contains("spalten"))
        assertTrue(!task.options.contains("stehen"))
    }

    @Test
    fun verbFinal_col_bild_046_verbAdverbEntryDecomposesByForm() {
        // Bank pillar VERB_ADVERB, but the runtime card is NOMEN_VERB and
        // the form is verb-final — the task exists by form, not by pillar.
        val task = collocationPartnerTaskFor(byId("col_bild_046"), bankCards)
        assertTrue(task != null)
        task!!
        assertEquals("in Einklang", task.frameBefore)
        assertEquals("", task.frameAfter)
        assertEquals("bringen", task.correctPartner)
    }

    @Test
    fun verbFinal_col_umz_036_hyphenPreservedInFrame() {
        // Substring surgery keeps the bank's hyphen; a token-join would
        // silently rewrite "Vor- und Nachteile" as "Vor und Nachteile".
        val task = collocationPartnerTaskFor(byId("col_umz_036"), bankCards)
        assertTrue(task != null)
        task!!
        assertEquals("Vor- und Nachteile", task.frameBefore)
        assertEquals("abwägen", task.correctPartner)
    }

    @Test
    fun adjectiveInitial_col_bild_026_frameAndOptions() {
        // Bank pillar ADJEKTIV_NOMEN, runtime pillar NOMEN_VERB — the
        // adjective-initial task exists by form alone.
        val task = collocationPartnerTaskFor(byId("col_bild_026"), bankCards)
        assertTrue(task != null)
        task!!
        assertEquals("", task.frameBefore)
        assertEquals("Wissen", task.frameAfter)
        assertEquals("gediegenes", task.correctPartner)
        assertEquals(4, task.options.size)
        assertTrue(task.options.contains("gediegenes"))
        // Same-form distractors only: every option is an adjective
        // partner from the fixture pool, never a verb.
        val adjectivePartners = setOf(
            "gediegenes", "erhebliche", "starke",
            "ausgeprägtes", "attraktive", "amtliche"
        )
        assertTrue(task.options.all { it in adjectivePartners })
    }

    @Test
    fun verbFinal_distractorsAreSameFormVerbs() {
        val task = collocationPartnerTaskFor(byId("col_bild_001"), bankCards)
        assertTrue(task != null)
        task!!
        val verbPartners = setOf(
            "durchführen", "üben", "stehen", "einstecken", "spalten",
            "bringen", "abwägen", "treffen", "stellen", "leisten"
        )
        assertTrue(task.options.all { it in verbPartners })
    }

    @Test
    fun null_articleFirstEntriesGetNoTask() {
        // "eine" is a grammatical word, not a partner — choosing it
        // would test grammar, and "die gründliche Untersuchung" would
        // be arguably correct too.
        assertNull(collocationPartnerTaskFor(byId("col_ges_095"), bankCards))
        assertNull(collocationPartnerTaskFor(byId("col_bild_091"), bankCards))
    }

    @Test
    fun null_noNounAnchorGetsNoTask() {
        // "sich mit jemandem einigen" has no capitalised token at all.
        assertNull(collocationPartnerTaskFor(byId("col_umz_023"), bankCards))
    }

    @Test
    fun null_copulaIsNotAnInfinitivePartner() {
        // "sein" ends in -in, not -en/-eln/-ern; "von" is a function word.
        assertNull(collocationPartnerTaskFor(byId("col_umz_025"), bankCards))
        assertNull(collocationPartnerTaskFor(byId("col_bild_048"), bankCards))
    }

    @Test
    fun null_trailingPrepositionBreaksTheFrame() {
        // "Kritik üben an": the final token is a preposition, the first
        // is capitalised — neither form applies, so no task.
        assertNull(collocationPartnerTaskFor(byId("col_arb_062"), bankCards))
    }

    @Test
    fun null_fewerThanThreeDistractors() {
        // The <3 rule: with only the card itself as the pool, no task.
        assertNull(collocationPartnerTaskFor(byId("col_bild_001"), listOf(byId("col_bild_001"))))
        assertNull(
            collocationPartnerTaskFor(
                byId("col_bild_001"),
                listOf(byId("col_bild_001"), byId("col_bild_002"))
            )
        )
    }

    @Test
    fun seededOrder_sameCardSameOptions() {
        val first = collocationPartnerTaskFor(byId("col_bild_001"), bankCards)
        val second = collocationPartnerTaskFor(byId("col_bild_001"), bankCards)
        assertTrue(first != null && second != null)
        assertEquals(first!!.options, second!!.options)
    }
}
