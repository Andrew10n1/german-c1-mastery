package com.example.ui.components.visuallearning

import com.example.domain.model.C1VocabCard
import java.util.Locale

/**
 * Curated content sources for the vocabulary visual-learning components
 * (worker B, completion run; MASTER-SPEC §14, §21, §47.16–§47.17).
 *
 * Everything in this file is derived from repo content only — nothing is
 * invented, no collocation, synonym or morpheme is fabricated:
 *
 * - Collocations: `app/src/main/assets/c1_collocations_bank.json`
 *   (SHA eff6fc50 @ d84940df, verified live: 750 entries, pillars
 *   NOMEN_VERB 376 / ADJEKTIV_NOMEN 218 / VERB_ADVERB 156, 10 registers,
 *   every entry with `expression` / `meaningEn` / `exampleDe`).
 *   The bank reaches this file as [C1VocabCard]s via
 *   `YearExpansionLoader.load().extraVocabCards` (`parseVocabCards` maps
 *   the bank's `collocations` array 1:1; card `id` is the bank id, e.g.
 *   `col_bild_001`). No new asset loading, no second copy of the data.
 * - Word formation: [VETTED_MORPHEME_SPLITS] — 154 splits generated from
 *   the same bank and vetted by hand (24 candidates rejected; see the
 *   table header for the record). A word absent from the table gets no
 *   chips: the honest empty state, never an invented split.
 * - Semantic relations: WORD_FAMILY comes from the vetted table (words
 *   sharing one root morpheme); REGISTER comes from the bank's own
 *   `register` tags on the headword's collocations. SYNONYM and ANTONYM
 *   have no source in the repo (no synonym/antonym field on any vocab
 *   model — `C1VocabCard` carries 11 fields, none of them a synonym), so
 *   those groups stay empty and [SemanticMap] renders only the groups
 *   that exist. That is the honest state, not a gap to fake.
 *
 * Dated note (28 Nov 2026, completion run re-check at HEAD d5b6f78b): the
 *   no-source finding above was re-verified by a fresh repo-wide search
 *   before staging, and it still holds — no SYNONYM/ANTONYM source exists
 *   in the repo, so nothing was wired and nothing was fabricated:
 *   - `C1VocabCard` (`domain/model/C1Models.kt`) carries exactly 11 fields
 *     (id, pillar, expression, grammarTag, register, meaningEn, exampleDe,
 *     trapWarning, visualHint, diagramType, isAiGenerated) — none of them
 *     a synonym or antonym.
 *   - `YearExpansionLoader.parseVocabCards` reads only those fields from
 *     the collocation bank (`c1_collocations_bank.json`, 750 entries) and
 *     from the chunks `vocabCards`; no synonym/antonym key is read from
 *     either file.
 *   - Repo-wide searches for `synonym` / `Synonym` / `antonym` / `Antonym` /
 *     `Gegenteil` find no synonym/antonym data: only the `SemanticRelation`
 *     enum labels, the tests asserting the groups stay empty
 *     (`VocabularySourcesTest`), and isolated single-pair evaluation
 *     fixtures — `erheblich` → `deutlich` / `großartig`
 *     (`docs/qa/ai-evaluation-golden-seed.json`,
 *     `docs/qa/ai-evaluation-cases.json`) and `ansteigend` → `rückläufig`
 *     (`ai-evaluation-cases.json`). Those are individual test pairs, not a
 *     bank, and must not be presented as synonym/antonym coverage.
 *   - `DiscourseMarkers` (47 entries) is a discourse-marker catalogue, not
 *     a synonym source; its `im Gegenteil` entry is a CONTRAST marker, not
 *     an antonym pair. `MASTER-SPEC.md` lists synonyms only as a desired
 *     requirement, not as data.
 *   What would unblock SYNONYM/ANTONYM: a curated, reviewed synonym/antonym
 *   table owned by the repo (same pattern as the vetted morpheme table),
 *   with a per-entry source; until such a table exists the groups stay
 *   empty by design.
 *
 * All functions are pure (no Context, no I/O) so they are unit-testable
 * against the real bank entries copied verbatim into the tests.
 */

private val GERMAN = Locale.GERMANY

/** Split an expression into lowercase word tokens (German letters only). */
internal fun expressionTokens(expression: String): List<String> =
    expression.split(Regex("[^A-Za-zÄÖÜäöüß]+"))
        .map { it.lowercase(GERMAN) }
        .filter { it.isNotBlank() }

/** Normalised comparison form of a headword / expression. */
internal fun normaliseHeadword(raw: String): String =
    raw.trim().lowercase(GERMAN).replace(Regex("\\s+"), " ")

/**
 * Collocations attested for one headword: bank cards whose expression
 * contains the headword as a token (case-insensitive), or whose expression
 * IS the headword (a learner looking up a whole collocation). Sorted by
 * expression for stable rendering. Empty when the bank holds nothing for
 * the word — the caller renders the honest empty state.
 */
fun collocationCardsFor(headword: String, cards: List<C1VocabCard>): List<C1VocabCard> {
    val wanted = normaliseHeadword(headword)
    if (wanted.isBlank()) return emptyList()
    return cards.filter { card ->
        val expression = normaliseHeadword(card.expression)
        expression == wanted || wanted in expressionTokens(card.expression)
    }.sortedBy { it.expression }
}

/**
 * Collocation-web nodes for a headword, from the bank cards. The pattern
 * comes only from the bank's own `pillar` ([CollocationPattern.fromPillar]);
 * the example and gloss are the bank's authored `exampleDe` / `meaningEn`;
 * the source label is the bank entry id (`Kollokationsbank: col_bild_001`),
 * so every node traces to its entry. Untyped registry entries (missions)
 * are NOT mixed in here — use [CollocationEntry.toWebNode] for those.
 */
fun collocationWebFor(headword: String, cards: List<C1VocabCard>): List<CollocationWebNode> =
    collocationCardsFor(headword, cards).map { card ->
        CollocationWebNode(
            expression = card.expression,
            pattern = CollocationPattern.fromPillar(card.pillar.name),
            exampleDe = card.exampleDe.ifBlank { null },
            meaningEn = card.meaningEn.ifBlank { null },
            patternLabel = null,
            sourceLabel = "Kollokationsbank: ${card.id}"
        )
    }

/**
 * Two words share a lexical root when their root morphemes are equal, or
 * one is the other plus a bare infinitive / stem-vowel ending (`stell` vs
 * `stellen`, `klär` vs `klären`, `frag` vs `frage`). The rule only ever
 * unifies stems that the vetted table already recorded; it never invents
 * a relation between unrelated words.
 */
internal fun sameRoot(a: String, b: String): Boolean =
    a == b || a == b + "en" || b == a + "en" || a == b + "e" || b == a + "e"

/**
 * Words in the vetted table sharing the headword's root morpheme, as
 * (word, root) pairs. Empty when the headword has no vetted split — a word
 * without an attested split has no family to show.
 */
internal fun familyRelativesOf(headword: String): List<Pair<String, String>> {
    val wanted = normaliseHeadword(headword)
    val own = VETTED_MORPHEME_SPLITS[wanted] ?: return emptyList()
    val ownRoot = own.firstOrNull { it.second == MorphemeKind.ROOT }?.first ?: return emptyList()
    return VETTED_MORPHEME_SPLITS.entries
        .filter { (word, parts) ->
            word != wanted && parts.any { (text, kind) ->
                kind == MorphemeKind.ROOT && sameRoot(text, ownRoot)
            }
        }
        .map { (word, parts) ->
            val root = parts.first { it.second == MorphemeKind.ROOT }.first
            word to root
        }
        .sortedBy { it.first }
}

/**
 * Semantic map for a headword, from the bank cards + the vetted table:
 * - WORD_FAMILY: vetted-table words sharing the headword's root; the note
 *   names the bank expression the relative is attested in.
 * - REGISTER: the distinct register domains of the headword's own
 *   collocations (`Goethe C1 / Bildung & Wissenschaft` → node
 *   `Bildung & Wissenschaft`); the note names one attested expression
 *   and the full register tag. A headword whose collocations all share
 *   one register yields one node; a headword with none yields none.
 * - SYNONYM / ANTONYM: no repo source — never populated (see header).
 *
 * The headword gloss is the `meaningEn` of the bank card whose expression
 * IS the headword; a headword that is only a token inside collocations
 * gets no gloss (the gloss belongs to the collocation, not the word).
 */
fun semanticMapFor(headword: String, cards: List<C1VocabCard>): SemanticMapData {
    val display = headword.trim()
    if (display.isBlank()) return SemanticMapData(headword = headword)
    val collocations = collocationCardsFor(display, cards)
    val nodes = mutableListOf<SemanticMapNode>()

    for ((relative, _) in familyRelativesOf(display)) {
        val attesting = collocationCardsFor(relative, cards).firstOrNull()
            ?: cards.firstOrNull { normaliseHeadword(it.expression) == relative }
        val note = attesting?.let { "Belegt in: „${it.expression}“" }
        nodes += SemanticMapNode(
            word = VETTED_WORD_DISPLAY[relative] ?: relative,
            relation = SemanticRelation.WORD_FAMILY,
            note = note
        )
    }
    val byRegister = collocations.groupBy { it.register }
    for ((register, group) in byRegister.entries.sortedBy { it.key }) {
        if (register.isBlank()) continue
        val domain = register.substringAfter(" / ", register).trim()
        val example = group.first()
        nodes += SemanticMapNode(
            word = domain,
            relation = SemanticRelation.REGISTER,
            note = "Belegt in: „${example.expression}“ · $register"
        )
    }
    val gloss = cards.firstOrNull {
        normaliseHeadword(it.expression) == normaliseHeadword(display)
    }?.meaningEn?.ifBlank { null }
    return SemanticMapData(headword = display, headwordMeaning = gloss, nodes = nodes)
}

// ---------------------------------------------------------------------------
// Word formation
// ---------------------------------------------------------------------------

/** Words sharing one morpheme, from the vetted table only (self excluded). */
internal fun sharedWordsFor(kind: MorphemeKind, text: String, self: String): List<String> {
    val wanted = text.lowercase(GERMAN)
    return VETTED_MORPHEME_SPLITS.entries
        .filter { (word, parts) ->
            word != self && parts.any { (partText, partKind) ->
                partKind == kind && when (kind) {
                    MorphemeKind.ROOT -> sameRoot(partText, wanted)
                    else -> partText == wanted
                }
            }
        }
        .map { (word, _) -> VETTED_WORD_DISPLAY[word] ?: word }
        .sorted()
        .take(8)
}

/**
 * Word formation for one word, from the vetted table only. The morpheme
 * texts reassemble the caller's word exactly: when the word starts with a
 * capital (German noun), the first morpheme is capitalised the same way,
 * so [decompositionIsComplete] stays exact and the UI never shows the
 * "unvollständig" warning for a vetted split. `meaningDe` is always null:
 * the repo carries no morpheme glosses, and the component says so
 * honestly instead of showing an invented meaning.
 *
 * A word absent from the table returns an empty morpheme list — the
 * component's honest empty state ("Keine Wortbildung hinterlegt.").
 */
fun wordFormationFor(word: String): WordFormationData {
    val display = word.trim()
    if (display.isBlank()) return WordFormationData(word = word)
    val key = normaliseHeadword(display)
    val parts = VETTED_MORPHEME_SPLITS[key] ?: return WordFormationData(word = display)
    val capitalised = display.first().isUpperCase()
    val morphemes = parts.mapIndexed { index, (text, kind) ->
        val shown = if (index == 0 && capitalised) {
            text.replaceFirstChar { it.uppercaseChar() }
        } else {
            text
        }
        Morpheme(
            text = shown,
            kind = kind,
            meaningDe = null,
            sharedWords = sharedWordsFor(kind, text, key)
        )
    }
    return WordFormationData(word = display, morphemes = morphemes)
}
