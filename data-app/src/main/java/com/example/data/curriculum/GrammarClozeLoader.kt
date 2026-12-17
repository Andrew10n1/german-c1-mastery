package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Human-sourced grammar cloze loader (4 Dec 2026, Instinct). Lane G batches: Tatoeba
 * (c1_cloze_tatoeba_*, CC BY 2.0 FR), Wikinews (c1_cloze_wikinews_*, CC BY 2.5, older articles
 * public domain) and Wikipedia (c1_cloze_wikipedia_*, CC BY-SA 4.0), UD German-GSD + Tatoeba (c1_cloze_gram_*, built by scripts/build_grammar_cloze_ud.py). Every item keeps its per-item attribution (source, source_url, author, licence,
 * licence_url; Wikinews adds source_title). The prompt is constant:
 * "Welches Wort stand im Originalsatz?".
 *
 * Loading mirrors ExamTaskBankLoader: one bad item never fails the batch (skipped, logged), a
 * missing file is an empty list, a duplicate item id keeps the first.
 */
data class GrammarClozeItem(
    val id: String,
    val pillar: C1Pillar,
    val promptDe: String,
    /** The sentence with the answer replaced by a ____ gap. */
    val sentenceGap: String,
    val answer: String,
    val options: List<String>,
    val source: String,
    /** Wikinews only: the article the sentence comes from. */
    val sourceTitle: String?,
    val sourceUrl: String,
    val author: String,
    val licence: String,
    val licenceUrl: String?,
    /** Lane note on how the cloze was produced, e.g. "deterministic regex cloze". */
    val processing: String?,
    /** Wikipedia batches tag the grammar topic (e.g. `funktionsverbgefuege`); Tatoeba and Wikinews do not. */
    val topic: String? = null
)

object GrammarClozeLoader {
    private const val TAG = "GrammarClozeLoader"
    const val PROMPT_DE = "Welches Wort stand im Originalsatz?"
    val FILES = listOf(
        "c1_cloze_tatoeba_002.json", "c1_cloze_wikinews_003.json",
        "c1_cloze_wikipedia_004_nomen_verb.json", "c1_cloze_wikipedia_005_nominalisierung.json",
        "c1_cloze_wikipedia_006_adjektiv_nomen.json",
        "c1_cloze_wikipedia_007_nomen_verb.json", "c1_cloze_wikipedia_008_nominalisierung.json",
        "c1_cloze_wikipedia_009_adjektiv_nomen.json",
        // 9 Dec 2026: rule-selected real sentences (UD German-GSD CC BY-SA 4.0, Tatoeba CC BY 2.0 FR) for Passiv / Präposition + Dativ
        "c1_cloze_gram_010_passiv_vorgang.json", "c1_cloze_gram_011_passiv_modal.json",
        "c1_cloze_gram_012_praep_dativ.json",
        // 12 Dec 2026: the same rule-selected UD German-GSD sentences for Verb + Adverb and Rhetorik (Subjunktionen)
        "c1_cloze_gram_013_verb_adverb.json", "c1_cloze_gram_014_rhetorik_konnektor.json",
        // 15 Dec 2026: adjective endings and noun capitalisation, one span masked in official German statutes
        "c1_cloze_gram_015_adjektivendung.json", "c1_cloze_gram_016_grossschreibung.json",
        // 9 Dec 2026: colloquial German (Wiktionary CC BY-SA 4.0, Tatoeba CC BY 2.0 FR); built by scripts/build_colloquial_batches.py
        "c1_cloze_umgangssprache_010_wiktionary.json", "c1_cloze_umgangssprache_011_tatoeba.json",
        // 12 Dec 2026: Schwäbisch verstehen (Wiktionary dialect tables, CC BY-SA 4.0); scripts/build_schwaebisch_bank.py
        "c1_schwaebisch_010_wiktionary.json",
        // 12 Dec 2026: Alltagsdeutsch packs (work, football, Stuttgart; Wiktionary CC BY-SA 4.0); scripts/build_alltag_packs.py
        "c1_cloze_alltag_015_wiktionary.json"
    )

    /** Topic of the Swabian items: they pair a dialect word with its standard word, so the feedback says that. */
    const val TOPIC_SCHWAEBISCH = "schwaebisch_wort"

    /**
     * The cloze as a daily-session quiz probe (12 Dec 2026 engine audit, finding 3). The real sentence is the
     * focal text, the source credit travels in [C1QuizItem.sourceResourceTitle]/[C1QuizItem.sourceResourceUrl],
     * and the feedback states only what the original sentence says: no text is written for it.
     */
    fun toQuizItem(item: GrammarClozeItem): C1QuizItem {
        val credit = listOfNotNull(item.sourceTitle, item.source).distinct().joinToString(" · ")
        return C1QuizItem(
            id = "cloze_${item.id}",
            pillar = item.pillar,
            difficulty = if (item.pillar == C1Pillar.MODALPARTIKELN) 2 else 3,
            archetype = archetypeFor(item),
            promptDe = item.sentenceGap,
            contextSnippet = item.promptDe,
            options = item.options,
            correctIndex = item.options.indexOf(item.answer),
            visualDiagram = if (item.pillar == C1Pillar.SATZGEFUEGE) VisualDiagramType.SENTENCE_BRACKET_ARCH
                else VisualDiagramType.COLLOCATION_NETWORK,
            explanationDe = if (item.topic == TOPIC_SCHWAEBISCH) {
                "${item.sentenceGap.substringBefore(" (schwäbisch)")} heißt auf Hochdeutsch „${item.answer}“. Quelle: $credit · ${item.author} (${item.licence})."
            } else "Im Originalsatz steht „${item.answer}“. Quelle: $credit · ${item.author} (${item.licence}).",
            explanationEn = if (item.topic == TOPIC_SCHWAEBISCH) "Standard German: “${item.answer}”."
                else "The original sentence uses “${item.answer}”.",
            trapNote = "",
            isAiGenerated = false,
            sourceResourceTitle = (if (item.topic == TOPIC_SCHWAEBISCH) "Mundart-Eintrag: " else "Echter Satz: ") + "$credit · ${item.author}",
            sourceResourceUrl = item.sourceUrl,
            sourceResourceAccessNote = item.licence,
            grammarPatternId = com.example.domain.engine.GrammarPatternCatalog.forClozeItem(item.topic, item.answer)?.id,
            originalWordingOnly = true
        )
    }

    /** Error archetype the cloze trains, from its grammar topic or pillar. */
    fun archetypeFor(item: GrammarClozeItem): ErrorArchetype {
        val topic = item.topic.orEmpty()
        return when {
            topic.startsWith("passiv") || topic == "partizipialattribut" -> ErrorArchetype.PARTICIPLE_AGREEMENT
            topic == "praep_dativ" || topic == "nominalstil_genitivpraeposition" -> ErrorArchetype.CASE_GOVERNMENT
            // 12 Dec 2026: the adverb gap is an ending decision (no ending beside a verb).
            topic == "adverbial_endungslos" || topic == "adjektivendung" -> ErrorArchetype.PARTICIPLE_AGREEMENT
            item.pillar == C1Pillar.KONJUNKTIV -> ErrorArchetype.MOOD_MODALITY
            item.pillar == C1Pillar.SATZGEFUEGE -> ErrorArchetype.WORD_ORDER_KLAMMER
            item.pillar == C1Pillar.NOMINALISIERUNG -> ErrorArchetype.CASE_GOVERNMENT
            else -> ErrorArchetype.REGISTER_COLLOCATION
        }
    }

    fun load(context: Context?): List<GrammarClozeItem> {
        if (context == null) return emptyList()
        return FILES.flatMap { name ->
            runCatching { parse(JSONArray(context.assets.open(name).bufferedReader().use { it.readText() })) }
                .onFailure { Log.w(TAG, "$name unreadable: ${it.message}") }
                .getOrDefault(emptyList())
        }
    }

    fun parse(arr: JSONArray): List<GrammarClozeItem> {
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching { parseItem(o, seen) }
                .onFailure { Log.w(TAG, "Skipping cloze ${o.optString("id", "?")}: ${it.message}") }
                .getOrNull()
        }
    }

    private fun parseItem(o: JSONObject, seen: MutableSet<String>): GrammarClozeItem? {
        val id = o.getString("id")
        val pillar = C1Pillar.entries.find { it.name.equals(o.getString("pillar"), ignoreCase = true) }
            ?: error("unknown pillar ${o.getString("pillar")}")
        val answer = o.getString("answer")
        val options = o.getJSONArray("options").let { a -> (0 until a.length()).map { a.getString(it) } }
        require(answer in options) { "answer not in options" }
        require(options.toSet().size == options.size) { "duplicate options" }
        require(o.getString("sentence_gap").contains("____")) { "gap marker missing" }
        require(o.getString("source_url").startsWith("https://")) { "source_url must be https" }
        require(o.getString("licence").isNotBlank()) { "licence missing" }
        require(o.getString("author").isNotBlank()) { "author missing" }
        if (!seen.add(id)) return null
        return GrammarClozeItem(
            id = id,
            pillar = pillar,
            promptDe = o.optString("prompt").ifBlank { PROMPT_DE },
            sentenceGap = o.getString("sentence_gap"),
            answer = answer,
            options = options,
            source = o.getString("source"),
            sourceTitle = o.optString("source_title").ifBlank { null },
            sourceUrl = o.getString("source_url"),
            author = o.getString("author"),
            licence = o.getString("licence"),
            licenceUrl = o.optString("licence_url").ifBlank { null },
            processing = o.optString("processing").ifBlank { null },
            topic = o.optString("topic").ifBlank { null }
        )
    }
}
