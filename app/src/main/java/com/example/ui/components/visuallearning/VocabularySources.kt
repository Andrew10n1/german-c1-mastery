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

// ---------------------------------------------------------------------------
// Partnerwahl (collocation partner choice)
// ---------------------------------------------------------------------------

/**
 * Partnerwahl (29 Nov 2026, innovation run): the learner completes the
 * dictionary-form frame of the collocation on stage by choosing its
 * natural partner from four real bank words, then sees the full attested
 * sentence as evidence. The choice is retrieval, not recognition of a
 * displayed answer: the partner is blanked, the distractors are real
 * partners of other collocations, and nothing is scored — the only SRS
 * input stays the `VisualMemoryCard` rating buttons.
 *
 * D7 (29 Nov 2026, owner decision): `C1Pillar` now has ADJEKTIV_NOMEN +
 * VERB_ADVERB, so `YearExpansionLoader.parseVocabCards` maps the bank's
 * labels through instead of falling back to NOMEN_VERB — the 750 cards now
 * arrive with their true pillars (376 / 218 / 156). The form rules below are
 * unchanged: they still extract the partner by FORM, not by pillar, so
 * Partnerwahl behaviour is unchanged; only the "labels are lost" premise of
 * the CORRECTION paragraph below is superseded.
 *
 * CORRECTION to the recon (verified live 29 Nov 2026): the partner is
 * extracted by FORM, not by the bank's `pillar`. `YearExpansionLoader
 * .parseVocabCards` maps any bank pillar with no `C1Pillar` entry to
 * `C1Pillar.NOMEN_VERB` (YearExpansionLoader.kt:429-430), so all 750
 * bank cards arrive with pillar NOMEN_VERB — the bank's ADJEKTIV_NOMEN
 * (218) and VERB_ADVERB (156) labels are lost before any card reaches
 * this file, and a pillar rule cannot distinguish them. The form rules
 * below reproduce the recon's NOMEN_VERB count exactly (336) and cover
 * 602/750 entries (verified by simulation against the live bank JSON,
 * blob deb0a683): the 64 ADJEKTIV_NOMEN + 78 VERB_ADVERB entries that
 * decompose as verb-final collocations ("eine Besichtigung vereinbaren",
 * "in Einklang bringen") get a VERB_FINAL task, and 124 entries get an
 * ADJECTIVE_INITIAL task. The 148 with no task get none — no invented
 * task, no invented partner.
 *
 * Rules (all pure, all on the card's own fields):
 * - Tokens are the case-preserving German-letter split of `expression`.
 *   A task needs at least one capitalised token (the noun anchor).
 * - VERB_FINAL: the last token is a lowercase infinitive (-en / -eln /
 *   -ern — three endings, not one: "vermitteln" ends in -eln, "äußern"
 *   in -ern, neither ends in -en) → the partner is the last token, the
 *   frame is the expression minus that token. Tried first: the two
 *   entries matching both forms ("großen Anklang finden", "kritisch
 *   Stellung nehmen") take the verb, the head of the collocation.
 * - ADJECTIVE_INITIAL: otherwise, the first token is lowercase and not
 *   a function word (article / preposition / pronoun — see
 *   [PARTNER_FUNCTION_WORDS]) → the partner is the first token, the
 *   frame is the expression minus that token. This excludes
 *   article-first entries ("eine gründliche Untersuchung" — "eine" is
 *   not a partner) and preposition-first entries ("unter Druck stehen"
 *   takes the VERB_FINAL task instead).
 * - Frames are cut from the original expression by substring surgery
 *   (`substringBeforeLast` / `substringAfter` + trim), so hyphenation
 *   and spacing stay verbatim ("Vor- und Nachteile abwägen" keeps its
 *   hyphen); a token-join would silently rewrite the bank text.
 * - Distractors are partner tokens of the same form from `allCards`
 *   only (real bank words — never invented), excluding (a) the correct
 *   partner and (b) every partner attested with any head noun
 *   (capitalised token) of this card's expression, matched across the
 *   whole pool in either form, compared case-insensitively
 *   ("Kritik" is attested with üben, einstecken, spalten, stehen — none
 *   of them may appear as a distractor for "Kritik üben", or the task
 *   would mark correct German wrong). Fewer than 3 valid distractors
 *   → no task (0 of the 602 eligible entries hit this).
 * - The 4 options are seeded by `card.id.hashCode()`: the same card
 *   always shows the same order (stable for the learner, stable for
 *   tests), different cards differ.
 * - `exampleDe` / `meaningEn` / `register` are verbatim from the card;
 *   `trapWarning` is null when blank (shown only when the bank wrote
 *   one); `sourceLabel` names the bank entry id.
 * - `exampleDe` is shown whole as attested evidence, never blanked
 *   inside: the examples inflect and split the collocation (only
 *   142/750 contain the expression verbatim), so blanking inside the
 *   example would present a false frame.
 */
data class CollocationPartnerTask(
    val cardId: String,
    val frameBefore: String,
    val frameAfter: String,
    val correctPartner: String,
    val options: List<String>,
    val exampleDe: String,
    val meaningEn: String,
    val register: String,
    val trapWarning: String?,
    val sourceLabel: String
)

/** The two decomposable forms of a collocation (see [collocationPartnerOf]). */
internal enum class PartnerForm { VERB_FINAL, ADJECTIVE_INITIAL }

/**
 * Function words that can never be a collocation partner: articles,
 * prepositions, pronouns and the commonest conjunctions/adverbs. A
 * lowercase first token from this list ("eine", "unter", "sich") is a
 * grammatical word, not a lexical partner — choosing it would test
 * grammar, not collocation knowledge, and several options could be
 * arguably correct. The list is a filter, not content: it adds no
 * German to any surface.
 */
private val PARTNER_FUNCTION_WORDS = setOf(
    "der", "die", "das", "den", "dem", "des",
    "ein", "eine", "einen", "einem", "einer", "eines",
    "im", "in", "an", "am", "auf", "aus", "bei", "mit", "nach", "von",
    "vor", "zu", "zum", "zur", "für", "über", "unter", "durch",
    "gegen", "ohne", "um", "ab", "seit", "bis", "neben", "zwischen",
    "hinter", "entlang", "trotz", "wegen", "statt", "während",
    "er", "sie", "es", "wir", "ihr", "man", "sich",
    "etwas", "nichts", "alles", "jeder", "jede", "jedes",
    "kein", "keine", "keinen",
    "ich", "du", "mich", "dich", "uns", "euch",
    "mein", "dein", "sein", "unser", "euer",
    "als", "wie", "ob", "wenn", "dass", "und", "oder", "aber", "denn",
    "doch", "nur", "schon", "auch", "noch", "sehr", "ganz"
)

/** Case-preserving word tokens of an expression (German letters only). */
internal fun expressionWords(expression: String): List<String> =
    expression.split(Regex("[^A-Za-zÄÖÜäöüß]+")).filter { it.isNotBlank() }

/** A lowercase infinitive: -en, -eln or -ern (three endings — see KDoc above). */
private fun isInfinitive(token: String): Boolean =
    token.endsWith("en") || token.endsWith("eln") || token.endsWith("ern")

/**
 * The partner of one card, by form — or null when the expression does
 * not decompose cleanly (no noun anchor, no infinitive-final verb, no
 * adjective-initial partner). VERB_FINAL is tried first (see KDoc above).
 */
internal fun collocationPartnerOf(card: C1VocabCard): Pair<String, PartnerForm>? {
    val tokens = expressionWords(card.expression)
    if (tokens.isEmpty()) return null
    if (tokens.none { it.first().isUpperCase() }) return null
    val last = tokens.last()
    if (last.first().isLowerCase() && isInfinitive(last)) {
        return last to PartnerForm.VERB_FINAL
    }
    val first = tokens.first()
    if (first.first().isLowerCase() && first.lowercase(GERMAN) !in PARTNER_FUNCTION_WORDS) {
        return first to PartnerForm.ADJECTIVE_INITIAL
    }
    return null
}

/**
 * The Partnerwahl task for one card, or null when it does not decompose
 * cleanly or fewer than 3 valid distractors exist. Pure: no Context, no
 * I/O — `allCards` is the merged bank the caller already holds.
 * Distractors are same-form partner tokens from `allCards` only (see
 * KDoc above for the ambiguity exclusion); the option order is seeded
 * by the card id, so the same card always shows the same order.
 */
fun collocationPartnerTaskFor(card: C1VocabCard, allCards: List<C1VocabCard>): CollocationPartnerTask? {
    val (partner, form) = collocationPartnerOf(card) ?: return null
    val (frameBefore, frameAfter) = when (form) {
        PartnerForm.VERB_FINAL ->
            card.expression.substringBeforeLast(partner).trim() to ""
        PartnerForm.ADJECTIVE_INITIAL ->
            "" to card.expression.substringAfter(partner).trim()
    }
    // Same-form partner tokens only: a verb among adjectives (or the
    // reverse) would be solvable by part of speech, not by collocation
    // knowledge — the choice must test which partner belongs, not which
    // word class fits the blank.
    val pool = allCards.mapNotNull { other ->
        collocationPartnerOf(other)?.takeIf { it.second == form }?.first
    }
    val headNouns = expressionWords(card.expression)
        .filter { it.first().isUpperCase() }
        .map { it.lowercase(GERMAN) }
        .toSet()
    val excluded = allCards
        .filter { other ->
            expressionWords(other.expression).any {
                it.first().isUpperCase() && it.lowercase(GERMAN) in headNouns
            }
        }
        .mapNotNull { collocationPartnerOf(it)?.first }
        .map { it.lowercase(GERMAN) }
        .toSet() + partner.lowercase(GERMAN)
    val available = pool
        .distinctBy { it.lowercase(GERMAN) }
        .filter { it.lowercase(GERMAN) !in excluded }
        .sorted()
    if (available.size < 3) return null
    val random = Random(card.id.hashCode())
    val distractors = available.shuffled(random).take(3)
    val options = (distractors + partner).shuffled(random)
    return CollocationPartnerTask(
        cardId = card.id,
        frameBefore = frameBefore,
        frameAfter = frameAfter,
        correctPartner = partner,
        options = options,
        exampleDe = card.exampleDe,
        meaningEn = card.meaningEn,
        register = card.register,
        trapWarning = card.trapWarning.ifBlank { null },
        sourceLabel = "Kollokationsbank: ${card.id}"
    )
}
