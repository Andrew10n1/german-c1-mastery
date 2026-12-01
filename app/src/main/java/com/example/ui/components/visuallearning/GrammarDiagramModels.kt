package com.example.ui.components.visuallearning

import com.example.domain.model.GrammarRole

// ---------------------------------------------------------------------------
// Data model — plain data, no Compose, no lesson content.
//
// Split out of GrammarDiagrams.kt on 1 Dec 2026: that file had grown to 2,390
// lines and one file is one serial compile unit. Same package, so every call
// site is unchanged.
// ---------------------------------------------------------------------------

/** The 16 grammar topics of MASTER-SPEC §18.1. */
enum class GrammarTopic(val id: String, val labelDe: String) {
    WORD_ORDER("word-order", "Wortstellung"),
    NEBENSAETZE("nebensaetze", "Nebensätze"),
    RELATIVSAETZE("relativsaetze", "Relativsätze"),
    KONJUNKTIV_I("konjunktiv-i", "Konjunktiv I"),
    KONJUNKTIV_II("konjunktiv-ii", "Konjunktiv II"),
    PASSIV("passiv", "Passiv"),
    NOMINALISIERUNG("nominalisierung", "Nominalisierung"),
    PARTIZIPIALKONSTRUKTIONEN("partizipialkonstruktionen", "Partizipialkonstruktionen"),
    PRAEPOSITIONEN("praepositionen", "Präpositionen"),
    VERBEN_MIT_PRAEPOSITIONEN("verben-mit-praepositionen", "Verben mit Präpositionen"),
    ADJEKTIVDEKLINATION("adjektivdeklination", "Adjektivdeklination"),
    KONNEKTOREN("konnektoren", "Konnektoren"),
    TEMPORALE_STRUKTUREN("temporale-strukturen", "Temporale Strukturen"),
    KAUSALE_STRUKTUREN("kausale-strukturen", "Kausale Strukturen"),
    MODAL_EXPRESSIONS("modal-expressions", "Modale Ausdrücke"),
    IDIOMATIC_CONSTRUCTIONS("idiomatic-constructions", "Idiomatische Konstruktionen")
}

/** Where the finite verb sits — the single most teachable fact of German word order. */
enum class VerbPosition(val labelDe: String, val explanationDe: String) {
    V2(
        "Verb · Position 2",
        "Das finite Verb steht an zweiter Stelle (V2). Das Vorfeld davor kann fast alles sein."
    ),
    VERB_FINAL(
        "Verb · Endstellung",
        "Das finite Verb steht am Satzende — das Zeichen eines Nebensatzes."
    ),
    VERB_FIRST(
        "Verb · Position 1",
        "Das finite Verb steht an erster Stelle — Frage oder Imperativ."
    )
}

enum class ClauseKind(val labelDe: String) {
    MAIN("Hauptsatz"),
    SUBORDINATE("Nebensatz"),
    RELATIVE("Relativsatz")
}

enum class Voice(val labelDe: String) {
    ACTIVE("Aktiv"),
    PASSIVE("Passiv")
}

enum class Mood(val labelDe: String) {
    INDICATIVE("Indikativ"),
    KONJUNKTIV_I("Konjunktiv I"),
    KONJUNKTIV_II("Konjunktiv II")
}

/**
 * One word (or multi-word chunk, e.g. "hat … gelesen" is two chunks) with
 * its grammatical role. [isFiniteVerb] marks the finite verb so the
 * verb-position marker can point at it; [note] is an optional per-word
 * teaching note, e.g. "Relativpronomen" or "trennbares Präfix".
 */
data class DiagramWord(
    val text: String,
    val role: GrammarRole,
    val isFiniteVerb: Boolean = false,
    val note: String? = null
)

/** One clause: a labelled, bracketed block of [DiagramWord]s. */
data class DiagramClause(
    val kind: ClauseKind,
    val words: List<DiagramWord>,
    val verbPosition: VerbPosition,
    /** Free-form teaching note for this clause, e.g. "Relativpronomen „die“ leitet ein". */
    val note: String? = null
)

/** A whole sentence as an ordered list of clauses (usually one or two). */
data class AnnotatedSentence(
    val clauses: List<DiagramClause>,
    val title: String? = null
) {
    companion object {
        fun singleClause(
            words: List<DiagramWord>,
            verbPosition: VerbPosition,
            kind: ClauseKind = ClauseKind.MAIN,
            note: String? = null,
            title: String? = null
        ) = AnnotatedSentence(
            clauses = listOf(DiagramClause(kind, words, verbPosition, note)),
            title = title
        )
    }

    /** Flat word list, in reading order — used by [TransformationCompare]. */
    val flatWords: List<DiagramWord> get() = clauses.flatMap { it.words }
}

/**
 * Clause-structure model: the sentence plus the voice/mood markers that
 * describe it. [voice] and [mood] are always shown as labelled chips, so
 * a passive or Konjunktiv sentence is recognisable without colour.
 */
data class ClauseStructureModel(
    val sentence: AnnotatedSentence,
    val voice: Voice = Voice.ACTIVE,
    val mood: Mood = Mood.INDICATIVE,
    val explanation: String? = null
)

/**
 * A before/after transformation pair. [changedBeforeTexts] /
 * [changedAfterTexts] name the word texts that change (matched by exact
 * text, so the caller — not this library — decides what counts as
 * "changed"). Changed words are highlighted with colour AND a "Geändert"
 * badge AND a border; unchanged words are rendered dimmed-neutral.
 */
data class TransformationPair(
    val label: String,
    val rule: String,
    val before: AnnotatedSentence,
    val after: AnnotatedSentence,
    val changedBeforeTexts: Set<String> = emptySet(),
    val changedAfterTexts: Set<String> = emptySet()
) {
    /** Human-readable "was sich ändert" summary, e.g. "wird → würde". */
    val changeSummary: String
        get() {
            val beforePart = changedBeforeTexts.joinToString(" + ")
            val afterPart = changedAfterTexts.joinToString(" + ")
            return if (beforePart.isEmpty() && afterPart.isEmpty()) "" else "$beforePart → $afterPart"
        }
}
