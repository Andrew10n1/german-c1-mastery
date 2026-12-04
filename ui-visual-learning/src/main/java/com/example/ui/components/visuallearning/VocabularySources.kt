package com.example.ui.components.visuallearning

import com.example.domain.model.C1VocabCard
import java.util.Locale
import kotlin.random.Random
import org.json.JSONObject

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
 *   come from `app/src/main/assets/c1_synonym_antonym_bank.json`
 *   (SHA 106d9497 @ a7ac5317, verified live 29 Nov 2026: 30 entries —
 *   13 SYNONYM / 17 ANTONYM; entry keys id / headword / relation /
 *   partner / register / exampleDe / source; top-level `reviewStatus`
 *   `ai-curated-editorial-review-pending`). [parseSynonymAntonymBank]
 *   reads the bank's `entries` array 1:1 (same `org.json` pattern as
 *   `YearExpansionLoader.parseVocabCards`) and [synonymAntonymFor]
 *   feeds the groups into [semanticMapFor]. Every surfaced node names
 *   its bank entry id and carries the "KI-kuratiert, Prüfung
 *   ausstehend" label: the bank is AI-curated and NOT human-reviewed,
 *   and must never be presented as reviewed. The bank's `register` is
 *   the single value "Bildungssprache C1" on all 30 entries and it
 *   carries no nuance field, so it cannot drive a formal-vs-informal
 *   contrast or nuance text. The bank data itself is never edited here.
 *
 * Dated note (29 Nov 2026, lane B resume at HEAD a7ac5317): the
 *   "no source" finding recorded below is SUPERSEDED. The bank
 *   `c1_synonym_antonym_bank.json` (SHA 106d9497, 30 entries, schema
 *   recorded above) now exists in the repo and is wired in by
 *   [parseSynonymAntonymBank] / [synonymAntonymFor]. What the bank does
 *   NOT carry: no nuance field, and a single uniform `register`
 *   ("Bildungssprache C1") on every entry — so a formal-vs-informal
 *   register contrast and nuance notes remain blocked on data and are
 *   not fabricated here. The pre-bank record follows, kept for the
 *   audit trail:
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
fun expressionTokens(expression: String): List<String> =
    expression.split(Regex("[^A-Za-zÄÖÜäöüß]+"))
        .map { it.lowercase(GERMAN) }
        .filter { it.isNotBlank() }

/** Normalised comparison form of a headword / expression. */
fun normaliseHeadword(raw: String): String =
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
fun sameRoot(a: String, b: String): Boolean =
    a == b || a == b + "en" || b == a + "en" || a == b + "e" || b == a + "e"

/**
 * Words in the vetted table sharing the headword's root morpheme, as
 * (word, root) pairs. Empty when the headword has no vetted split — a word
 * without an attested split has no family to show.
 */
fun familyRelativesOf(headword: String): List<Pair<String, String>> {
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
 * The word a visual for [expression] is centred on.
 *
 * The longest capitalised token of the expression when it has one (the
 * noun the collocation is about — "Untersuchung" in "eine Untersuchung
 * durchführen"), else the longest token of the expression. The fallback
 * keeps the 86 headword-less bank entries (verb/adverb collocations
 * such as "ein Studium aufnehmen") centred on a real word from the card
 * — "aufnehmen" — instead of rendering nothing. The centre is always a
 * token of the expression itself, so the REGISTER group still
 * self-attests (the card matches its own centre). For 2 of the 86 the
 * longest token is a pronoun/adverb ("jemandem" in "sich mit jemandem
 * einigen", "voneinander" in "erheblich voneinander abweichen") — an
 * odd centre, but a real word from the card, and the formation lookup
 * below still picks the content word. A stopword list was deliberately
 * not added: it would be an invented heuristic for 0.3% of the bank.
 */
fun centreWordFor(expression: String): String {
    val tokens = expression
        .split(Regex("[^A-Za-zÄÖÜäöüß]+"))
        .filter { it.isNotEmpty() }
    return tokens.filter { it.first().isUpperCase() }.maxByOrNull { it.length }
        ?: tokens.maxByOrNull { it.length }
        ?: ""
}

/**
 * The longest token of [expression] that has a complete vetted morpheme
 * split, or null when no token does.
 *
 * The formation lookup must follow the words the card actually
 * contains, not only its headword: a verb-final collocation such as
 * "ein Studium aufnehmen" splits on its verb ("aufnehmen" → auf +
 * nehmen), and "Belege anführen" splits on "anführen" (an + führen).
 * Longest first, so a headword with a split still wins over a shorter
 * verb ("Untersuchung" in "eine Untersuchung durchführen"); a token
 * with no split ("treffen" in "eine Entscheidung treffen") simply
 * yields nothing and the honest empty state renders.
 */
fun firstSplittableToken(expression: String): String? {
    val tokens = expression
        .split(Regex("[^A-Za-zÄÖÜäöüß]+"))
        .filter { it.isNotEmpty() }
        .distinct()
        .sortedByDescending { it.length }
    return tokens.firstOrNull { decompositionIsComplete(wordFormationFor(it)) }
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
 * - SYNONYM / ANTONYM: from [synonymAntonymPairs] (the synonym/antonym
 *   bank, parsed by [parseSynonymAntonymBank]); each node names its bank
 *   entry id and is labelled KI-kuratiert / Prüfung ausstehend (see
 *   header). With no pairs supplied the groups stay empty by design.
 *   Matched per token of [expression] when it is supplied (see
 *   [synonymAntonymForTokens]) — the bank's words are adjectives, verbs
 *   and connectors, while the headword is almost always a noun, so a
 *   headword-only lookup can never fire (0 of 57 bank words overlap
 *   any headword); the token lookup is what makes the groups render.
 *
 * The headword gloss is the `meaningEn` of the bank card whose expression
 * IS the headword; a headword that is only a token inside collocations
 * gets no gloss (the gloss belongs to the collocation, not the word).
 */
fun semanticMapFor(
    headword: String,
    cards: List<C1VocabCard>,
    synonymAntonymPairs: List<SynonymAntonymPair> = emptyList(),
    expression: String? = null
): SemanticMapData {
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
    nodes += synonymAntonymForTokens(expression ?: display, synonymAntonymPairs)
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
// Synonym / antonym bank (c1_synonym_antonym_bank.json)
// ---------------------------------------------------------------------------

/**
 * One entry of the synonym/antonym bank. The bank is AI-curated and NOT
 * human-reviewed (`reviewStatus ai-curated-editorial-review-pending` on
 * the bank itself); [source] is the entry's own source note and the
 * surfaced node always names [id] plus the review-pending label, so the
 * provenance is visible wherever the pair is shown. The bank carries no
 * nuance field and a single uniform `register` ("Bildungssprache C1"),
 * so neither field can drive a register contrast or nuance text.
 */
data class SynonymAntonymPair(
    val id: String,
    val headword: String,
    val relation: SemanticRelation,
    val partner: String,
    val register: String,
    val exampleDe: String,
    val source: String
)

/**
 * Pure parser for the synonym/antonym bank JSON (same `org.json` pattern
 * as `YearExpansionLoader.parseVocabCards`: `optJSONArray` /
 * `optString`, no exceptions to the caller). Reads the top-level
 * `entries` array 1:1; an entry is kept only when it has a non-blank
 * id, headword and partner and a `relation` of SYNONYM or ANTONYM
 * (anything else is skipped, never guessed). Malformed JSON or a
 * missing `entries` array yields an empty list — the honest empty
 * state, never a fabricated pair. No Context, no I/O: the caller owns
 * reading the asset file and passes its text here.
 */
fun parseSynonymAntonymBank(jsonText: String): List<SynonymAntonymPair> {
    if (jsonText.isBlank()) return emptyList()
    return try {
        val entries = JSONObject(jsonText).optJSONArray("entries") ?: return emptyList()
        (0 until entries.length()).mapNotNull { i ->
            val entry = entries.optJSONObject(i) ?: return@mapNotNull null
            val id = entry.optString("id").trim()
            val headword = entry.optString("headword").trim()
            val partner = entry.optString("partner").trim()
            if (id.isEmpty() || headword.isEmpty() || partner.isEmpty()) return@mapNotNull null
            val relation = when (entry.optString("relation").trim().uppercase()) {
                "SYNONYM" -> SemanticRelation.SYNONYM
                "ANTONYM" -> SemanticRelation.ANTONYM
                else -> return@mapNotNull null
            }
            SynonymAntonymPair(
                id = id,
                headword = headword,
                relation = relation,
                partner = partner,
                register = entry.optString("register").trim(),
                exampleDe = entry.optString("exampleDe").trim(),
                source = entry.optString("source").trim()
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

/**
 * Synonym/antonym nodes for a headword, from the parsed bank pairs.
 * Matches on the normalised headword (case-insensitive, exact word —
 * never a substring guess). Synonymy and antonymy are symmetric, so a
 * headword that is the *partner* of an entry yields the entry's
 * headword as its related word (e.g. "deutlich" is the partner of
 * syn_001 `erheblich` → `deutlich` and the headword of syn_030
 * `deutlich` → `markant`, so it gets both). Every node carries the
 * bank's authored `exampleDe` when present, the bank entry id
 * ("Synonymbank: syn_001") and the review-pending label
 * ("KI-kuratiert, Prüfung ausstehend") — the AI-curated provenance is
 * part of the node, not a comment elsewhere. Sorted by partner word
 * for stable rendering; empty when the bank holds nothing for the
 * word.
 */
fun synonymAntonymFor(headword: String, pairs: List<SynonymAntonymPair>): List<SemanticMapNode> {
    val wanted = normaliseHeadword(headword)
    if (wanted.isBlank()) return emptyList()
    return pairs.flatMap { pair ->
        when {
            normaliseHeadword(pair.headword) == wanted -> listOf(pair to pair.partner)
            normaliseHeadword(pair.partner) == wanted -> listOf(pair to pair.headword)
            else -> emptyList()
        }
    }
        .distinctBy { (pair, word) -> pair.id to normaliseHeadword(word) }
        .sortedBy { it.second }
        .map { (pair, word) ->
            val note = listOfNotNull(
                pair.exampleDe.ifBlank { null }?.let { "Belegt in: „$it“" },
                "Synonymbank: ${pair.id}",
                "KI-kuratiert, Prüfung ausstehend"
            ).joinToString(" · ")
            SemanticMapNode(word = word, relation = pair.relation, note = note)
        }
}

/**
 * Synonym/antonym nodes for every word of [expression], from the parsed
 * bank pairs — the token-level lookup [semanticMapFor] uses when it is
 * given the card's full expression.
 *
 * The bank's 57 words are adjectives, verbs and connectors
 * ("deutlich", "erheblich", "abweichen", "diskutieren"), while a
 * collocation's headword is almost always a noun, so a headword-only
 * lookup matches nothing (0 of 57 bank words overlap any headword).
 * Matching per token makes the groups fire on the words the card
 * actually contains: "Kosten deutlich senken" yields "erheblich"
 * (SYNONYM, syn_001) and "markant" (SYNONYM, syn_030) via its token
 * "deutlich"; "Umsätze steigern" yields "mindern" (ANTONYM) via
 * "steigern". Each token's lookup is [synonymAntonymFor] (symmetric,
 * exact-word, never a substring guess); nodes are deduplicated by
 * relation + word and sorted by word for stable rendering. A
 * single-word expression behaves exactly like [synonymAntonymFor], so
 * callers without an expression keep the old result.
 */
fun synonymAntonymForTokens(
    expression: String,
    pairs: List<SynonymAntonymPair>
): List<SemanticMapNode> {
    val words = expression
        .split(Regex("[^A-Za-zÄÖÜäöüß]+"))
        .filter { it.isNotEmpty() }
        .distinctBy { normaliseHeadword(it) }
    return words.flatMap { synonymAntonymFor(it, pairs) }
        .distinctBy { it.relation to normaliseHeadword(it.word) }
        .sortedBy { it.word }
}

// ---------------------------------------------------------------------------
// Word formation
// ---------------------------------------------------------------------------

/** Words sharing one morpheme, from the vetted table only (self excluded). */
fun sharedWordsFor(kind: MorphemeKind, text: String, self: String): List<String> {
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
