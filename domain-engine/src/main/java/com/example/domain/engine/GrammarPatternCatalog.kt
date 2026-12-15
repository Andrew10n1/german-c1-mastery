package com.example.domain.engine

import com.example.domain.errorjournal.MistakeCategory

/**
 * One grammar pattern the learner can review as a spaced-repetition card (8 Dec 2026, Claude Code).
 *
 * [answerWords] are the closed-class words that mark the pattern in an answer (lower case); [topicTags] are the
 * `topic` tags used by the bundled real-text cloze files. A pattern is only listed when real text exists for it,
 * so every pattern can be practised without invented German.
 */
data class GrammarPattern(
    val id: String,
    val nameDe: String,
    val hintDe: String,
    val answerWords: Set<String> = emptySet(),
    val topicTags: Set<String> = emptySet(),
    /** Journal categories whose entries can point at this pattern (see [GrammarPatternCatalog.forMistake]). */
    val mistakeCategories: Set<MistakeCategory> = emptySet(),
    val hintIsModelDraft: Boolean = false,
) {
    /** Card id in the shared FSRS observation stream; the prefix keeps it apart from vocabulary and `pron_` ids. */
    val cardId: String get() = GrammarPatternCatalog.CARD_PREFIX + id
}

/**
 * Closed list of reviewable grammar patterns, with plain German names. Pure: no I/O, no state.
 *
 * Passiv (Vorgangspassiv, with Modalverb) and Präposition + Dativ were added on 9 Dec 2026, once rule-selected real
 * sentences existed (UD German-GSD + Tatoeba, see scripts/build_grammar_cloze_ud.py and
 * docs/instinct/2026-12-09-grammar-sources.md). Zustandspassiv and Wechselpräpositionen stay out: no safe rule.
 * Marker words are only listed when they identify the pattern on their own (dative-only articles, finite werden forms
 * that cannot be Konjunktiv); the ambiguous ones (der, werden) are reached through the cloze `topic` tag.
 */
object GrammarPatternCatalog {
    const val CARD_PREFIX = "gram_"

    private val WORD = Regex("[\\p{L}ÄÖÜäöüß]+")
    private val lexical = setOf(MistakeCategory.GRAMMAR, MistakeCategory.WORD_CHOICE, MistakeCategory.CASE_ENDING)

    val all: List<GrammarPattern> = listOf(
        GrammarPattern(
            id = "konjunktiv2",
            nameDe = "Konjunktiv II",
            hintDe = "würde, hätte, wäre, könnte: Irreales, Wünsche und höfliche Bitten.",
            answerWords = setOf(
                "würde", "würden", "würdest", "würdet", "hätte", "hätten", "hättest", "wäre", "wären", "wärst",
                "könnte", "könnten", "müsste", "müssten", "wüsste", "wüssten", "gäbe", "käme", "kämen", "dürfte",
                "bräuchte", "ginge", "täte", "ließe"
            ),
            mistakeCategories = lexical
        ),
        GrammarPattern(
            id = "konnektor_konzessiv",
            nameDe = "Konnektor „obwohl“ + Nebensatz",
            hintDe = "obwohl, obgleich, obschon: Einräumung; das Verb steht am Ende des Nebensatzes.",
            answerWords = setOf("obwohl", "obgleich", "obschon", "wenngleich", "wiewohl"),
            mistakeCategories = lexical
        ),
        // 12 Dec 2026: kausal connectors, reached by real UD sentences (c1_cloze_gram_014). "da" is not a marker word
        // (adverb too); it maps here only through the cloze topic, see [forClozeItem].
        GrammarPattern(
            id = "konnektor_kausal",
            nameDe = "Grund: weil, da, zumal",
            hintDe = "weil, da, zumal: nennen den Grund; das Verb steht am Ende des Nebensatzes.",
            answerWords = setOf("weil", "zumal"),
            mistakeCategories = lexical
        ),
        GrammarPattern(
            id = "konnektor_temporal",
            nameDe = "Zeitkonnektoren (bevor, nachdem, während)",
            hintDe = "bevor, nachdem, während, sobald: Reihenfolge der Zeiten und Verb am Ende.",
            answerWords = setOf("bevor", "nachdem", "während", "sobald", "solange", "seitdem", "ehe", "sooft"),
            mistakeCategories = lexical
        ),
        GrammarPattern(
            id = "konnektor_final_modal",
            nameDe = "damit, indem, sodass",
            hintDe = "damit (Zweck), indem (Art und Weise), sodass (Folge): jeweils mit Verb am Ende.",
            answerWords = setOf("damit", "indem", "sodass"),
            mistakeCategories = lexical
        ),
        GrammarPattern(
            id = "konnektor_konditional",
            nameDe = "Bedingung: falls, sofern",
            hintDe = "falls, sofern, soweit: Bedingungssätze mit Verb am Ende.",
            answerWords = setOf("falls", "sofern", "soweit"),
            mistakeCategories = lexical
        ),
        GrammarPattern(
            id = "praep_genitiv",
            nameDe = "Präposition + Genitiv",
            hintDe = "aufgrund, infolge, trotz, mittels, hinsichtlich: schriftsprachliche Präpositionen mit Genitiv.",
            answerWords = setOf(
                "aufgrund", "infolge", "trotz", "mittels", "hinsichtlich", "anlässlich", "angesichts", "seitens",
                "zwecks", "abseits", "wegen", "bezüglich", "mithilfe", "anhand", "innerhalb", "außerhalb"
            ),
            topicTags = setOf("nominalstil_genitivpraeposition"),
            mistakeCategories = lexical
        ),
        GrammarPattern(
            id = "funktionsverbgefuege",
            nameDe = "Funktionsverbgefüge",
            hintDe = "zum Ausdruck bringen, in Betracht ziehen, Stellung nehmen: feste Verbindung aus Nomen und Verb.",
            topicTags = setOf("funktionsverbgefuege")
        ),
        GrammarPattern(
            id = "partizipialattribut",
            nameDe = "Partizip als Attribut",
            hintDe = "der folgende Absatz, die führenden Firmen: Partizip I und II vor dem Nomen mit Adjektivendung.",
            topicTags = setOf("partizipialattribut")
        ),
        GrammarPattern(
            id = "passiv",
            nameDe = "Passiv mit werden",
            hintDe = "wird, wurde, werden, wurden + Partizip II: die Handlung steht im Vordergrund, nicht, wer sie ausführt.",
            answerWords = setOf("wird", "wurde", "wurden"),
            topicTags = setOf("passiv_vorgang")
        ),
        GrammarPattern(
            id = "passiv_modal",
            nameDe = "Passiv mit Modalverb",
            hintDe = "kann gemacht werden, muss geprüft werden: Modalverb + Partizip II + werden am Satzende.",
            topicTags = setOf("passiv_modal")
        ),
        GrammarPattern(
            id = "praep_dativ",
            nameDe = "Präposition + Dativ",
            hintDe = "mit, nach, bei, seit, von, zu, aus verlangen immer den Dativ: mit dem, von der, zu den, bei einem.",
            answerWords = setOf("dem", "einem"),
            topicTags = setOf("praep_dativ")
        ),
        // 12 Dec 2026: adverbially used adjectives from real UD sentences (c1_cloze_gram_013).
        GrammarPattern(
            id = "adverbial_endungslos",
            nameDe = "Adjektiv als Adverb",
            hintDe = "Beim Verb bleibt das Adjektiv ohne Endung: Sie spricht deutlich, er arbeitet schnell.",
            topicTags = setOf("adverbial_endungslos")
        ),
        // The examples are official statutory sentences, not generated prose. Label the model-drafted rule text separately.
        GrammarPattern(
            id = "adjektivendung",
            nameDe = "Adjektivendungen",
            hintDe = "Ein Adjektiv vor einem Nomen wird meist gebeugt. Welche Endung passt, hängt von Kasus, Genus, Numerus und der Form des Artikels ab.",
            topicTags = setOf("adjektivendung"),
            hintIsModelDraft = true,
        ),
        GrammarPattern(
            id = "grossschreibung",
            nameDe = "Nomen großschreiben",
            hintDe = "Nomen schreibt man groß. Das gilt auch für Wörter, die im Satz als Nomen gebraucht werden, etwa Überholen in „beim Überholen“ und Halten in „das Halten“.",
            topicTags = setOf("grossschreibung"),
            hintIsModelDraft = true,
        ),
        // 9 Dec 2026: colloquial patterns, real sentences from Wiktionary/Tatoeba. Names and hints are drafts: EDITORIAL REVIEW.
        GrammarPattern(
            id = "umgangssprache_kontraktion",
            nameDe = "Umgangssprache: verschliffene Formen",
            hintDe = "gehts, wenns, aufm, vorm, biste: gesprochene Kurzformen; im formellen Text schreibt man die volle Form.",
            topicTags = setOf("umgangssprache_kontraktion")
        ),
        GrammarPattern(
            id = "umgangssprache_partikel",
            nameDe = "Umgangssprache: Modalpartikeln",
            hintDe = "halt, eben, ja, doch, mal, schon: kleine Wörter, die im Gespräch Haltung und Ton färben.",
            topicTags = setOf("umgangssprache_partikel")
        ),
        GrammarPattern(
            id = "umgangssprache_wort",
            nameDe = "Umgangssprache: Wörter",
            hintDe = "Wörter, die das Wörterbuch als umgangssprachlich oder salopp markiert; im formellen Text meist unpassend.",
            topicTags = setOf("umgangssprache_wort")
        )
    )

    private val byId = all.associateBy { it.id }
    private val byWord: Map<String, GrammarPattern> = buildMap {
        for (p in all) for (w in p.answerWords) putIfAbsent(w, p)
    }

    fun byId(id: String): GrammarPattern? = byId[id]

    /** The pattern a card id from [GrammarPattern.cardId] belongs to, or null for any other card. */
    fun byCardId(cardId: String): GrammarPattern? =
        if (cardId.startsWith(CARD_PREFIX)) byId[cardId.removePrefix(CARD_PREFIX)] else null

    /** Pattern of a bundled cloze item: its topic tag wins, otherwise the answer word. Null = not a catalogued pattern. */
    fun forClozeItem(topic: String?, answer: String): GrammarPattern? {
        val t = topic?.trim()?.lowercase().orEmpty()
        if (t.isNotEmpty()) all.firstOrNull { t in it.topicTags }?.let { return it }
        if (t == "konnektor_subjunktion" && answer.trim().lowercase() == "da") return byId["konnektor_kausal"]
        return byWord[answer.trim().lowercase()]
    }

    /**
     * Pattern of a rule-made article exercise: multiple-choice kinds (GAP, CONNECTOR, PREPOSITION) by their answer word
     * (closed-class words only); WORD_ORDER exercises answer with a whole sentence and map to nothing.
     */
    fun forArticleExercise(exercise: ArticleExercise): GrammarPattern? =
        if (exercise.kind == ArticleExerciseKind.WORD_ORDER) null else byWord[exercise.answer.trim().lowercase()]

    /**
     * Pattern a Fehler-Journal entry points at: its category must be a lexical-grammar one
     * (GRAMMAR, WORD_CHOICE, CASE_ENDING) and a word of the correct form must be a marker word of the pattern.
     * WORD_ORDER, SPELLING, REGISTER, PRONUNCIATION and GENDER_ARTICLE map to nothing on purpose: no catalogued
     * pattern is about them.
     */
    fun forMistake(category: MistakeCategory, wrongForm: String, correctForm: String): GrammarPattern? {
        if (category !in lexical) return null
        for (m in WORD.findAll(correctForm)) {
            byWord[m.value.lowercase()]?.takeIf { category in it.mistakeCategories }?.let { return it }
        }
        return null
    }
}
