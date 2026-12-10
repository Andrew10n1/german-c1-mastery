package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.json.JSONObject

/**
 * Grammar bank (4 Dec 2026, Instinct): topics with multiple-choice items from c1_grammar_bank*.json.
 * Every item is served as a C1QuizItem (4 options, one correct), so the planner, quiz and
 * placement code need no new renderer. One bad item is skipped (logged); a missing file is empty;
 * a duplicate id keeps the first entry.
 *
 * Topic fields: id, titleDe, pillar, level, explanationDe, examplesDe, items[]; optional
 * `archetype` (ErrorArchetype name) overrides the pillar default.
 */
object GrammarBankLoader {
    private const val TAG = "GrammarBankLoader"

    /** Asset files read in order; later batches are added here. */
    val ASSET_NAMES = listOf("c1_grammar_bank.json")

    /**
     * [humanReviewedIds]: item ids the learner approved in the human-review queue (10 Dec 2026). Those items are served with
     * human-reviewed provenance (`isAiGenerated = false`, the "von dir geprüft" source title); all others keep "KI-generiert".
     */
    fun load(context: Context?, humanReviewedIds: Set<String> = emptySet()): List<C1QuizItem> {
        if (context == null) return emptyList()
        val seen = mutableSetOf<String>()
        return ASSET_NAMES.flatMap { name ->
            val raw = runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }.getOrNull()
                ?: return@flatMap emptyList()
            runCatching { parse(JSONObject(raw), humanReviewedIds) }
                .onFailure { Log.w(TAG, "$name unreadable, skipped: ${it.message}") }
                .getOrDefault(emptyList())
        }.filter { seen.add(it.id) }
    }

    fun defaultArchetype(pillar: C1Pillar): ErrorArchetype = when (pillar) {
        C1Pillar.SATZGEFUEGE -> ErrorArchetype.WORD_ORDER_KLAMMER
        C1Pillar.KONJUNKTIV -> ErrorArchetype.MOOD_MODALITY
        C1Pillar.NOMEN_VERB -> ErrorArchetype.CASE_GOVERNMENT
        C1Pillar.ADJEKTIV_NOMEN -> ErrorArchetype.PARTICIPLE_AGREEMENT
        else -> ErrorArchetype.REGISTER_COLLOCATION
    }

    fun parse(root: JSONObject, humanReviewedIds: Set<String> = emptySet()): List<C1QuizItem> {
        val topics = root.optJSONArray("topics") ?: return emptyList()
        val notice = root.optString("noticeDe")
        val out = mutableListOf<C1QuizItem>()
        for (t in 0 until topics.length()) {
            val topic = topics.optJSONObject(t) ?: continue
            val items = topic.optJSONArray("items") ?: continue
            val pillar = runCatching { C1Pillar.valueOf(topic.getString("pillar")) }.getOrNull() ?: continue
            val archetype = runCatching { ErrorArchetype.valueOf(topic.getString("archetype")) }
                .getOrDefault(defaultArchetype(pillar))
            val title = topic.optString("titleDe")
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                runCatching {
                    val options = item.getJSONArray("options").let { a -> (0 until a.length()).map(a::getString) }
                    val answer = item.getInt("correctIndex")
                    require(options.size == 4 && options.distinct().size == 4 && answer in options.indices)
                    require(item.getString("promptDe").isNotBlank() && item.getString("explanationDe").isNotBlank())
                    out += C1QuizItem(
                        id = item.getString("id"), pillar = pillar,
                        difficulty = item.getInt("difficulty").coerceIn(1, 5), archetype = archetype,
                        promptDe = item.getString("promptDe"), contextSnippet = title,
                        options = options, correctIndex = answer,
                        visualDiagram = if (pillar == C1Pillar.SATZGEFUEGE) VisualDiagramType.SENTENCE_BRACKET_ARCH
                            else VisualDiagramType.COLLOCATION_NETWORK,
                        explanationDe = item.getString("explanationDe"), explanationEn = "", trapNote = "",
                        isAiGenerated = item.getString("id") !in humanReviewedIds,
                        sourceResourceTitle = if (item.getString("id") in humanReviewedIds) {
                            com.example.domain.engine.HumanReviewQueue.APPROVED_SOURCE_TITLE_DE
                        } else {
                            "KI-generierte C1-Grammatikübung"
                        },
                        sourceResourceAccessNote = notice
                    )
                }.onFailure { Log.w(TAG, "Skipping grammar item ${item.optString("id", "?")}: ${it.message}") }
            }
        }
        return out
    }
}
