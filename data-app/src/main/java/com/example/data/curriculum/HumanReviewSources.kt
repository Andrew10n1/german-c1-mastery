package com.example.data.curriculum

import android.content.Context
import com.example.domain.engine.HumanReviewStore
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewLine
import org.json.JSONObject
import java.io.File

/**
 * Model-drafted items for the human-review queue (10 Dec 2026, Instinct): the grammar bank (every item is KI-generated, pending
 * human review) and the speaking-prompt banks. Read-only over the bundled assets; decisions live in [HumanReviewStore], never in
 * the asset files, so a review survives app updates and the assets stay merge-friendly.
 */
object HumanReviewSources {
    private val SPEAKING_ASSETS = listOf("c1_speaking_prompts.json", "c1_field_speaking_prompts.json")

    fun storeDir(context: Context): File = File(context.applicationContext.filesDir, "human_review")
    fun store(context: Context): HumanReviewStore = HumanReviewStore(storeDir(context))

    fun approvedGrammarIds(context: Context?): Set<String> =
        if (context == null) emptySet() else runCatching { store(context).approvedIds(ReviewBank.GRAMMAR) }.getOrDefault(emptySet())

    /** Items still drafted by the model. Items the learner already decided are filtered by the queue, not here. */
    fun load(context: Context): List<ReviewItem> {
        val items = grammar(context) + speaking(context)
        require(items.map { it.id }.distinct().size == items.size) { "Duplicate review item ID" }
        return items
    }

    private fun grammar(context: Context): List<ReviewItem> =
        GrammarBankLoader.ASSET_NAMES.flatMap { name ->
            val raw = context.assets.open(name).bufferedReader().use { it.readText() }
            val bank = JSONObject(raw)
            bank.getJSONArray("topics")
            GrammarBankLoader.parse(bank)
        }.distinctBy { it.id }.map { q ->
            ReviewItem(
                id = q.id, bank = ReviewBank.GRAMMAR, titleDe = q.contextSnippet,
                lines = listOf(
                    ReviewLine("Aufgabe", q.promptDe),
                    ReviewLine("Lösungsvorschlag", q.options.getOrElse(q.correctIndex) { "" }, emphasis = true),
                    ReviewLine("Weitere Optionen", q.options.filterIndexed { i, _ -> i != q.correctIndex }.joinToString(" · ")),
                    ReviewLine("Erklärung", q.explanationDe)
                )
            )
        }

    private fun speaking(context: Context): List<ReviewItem> {
        val seen = HashSet<String>()
        val out = ArrayList<ReviewItem>()
        for (name in SPEAKING_ASSETS) {
            val root = JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
            val arr = root.getJSONArray("speakingPrompts")
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val target = o.optString("targetSentence")
                if (id.isBlank() || target.isBlank() || !seen.add(id)) continue
                val lines = ArrayList<ReviewLine>()
                lines += ReviewLine("Zielsatz", target, emphasis = true)
                o.optString("targetSentenceInformell").takeIf { it.isNotBlank() }?.let { lines += ReviewLine("Informell", it) }
                o.optString("contextBrief").takeIf { it.isNotBlank() }?.let { lines += ReviewLine("Situation", it) }
                val focus = o.optJSONArray("phoneticFocusWords")
                if (focus != null && focus.length() > 0) {
                    val words = (0 until focus.length()).mapNotNull { k ->
                        focus.optJSONObject(k)?.let { f -> "${f.optString("word")} /${f.optString("ipa")}/" }
                    }
                    if (words.isNotEmpty()) lines += ReviewLine("Aussprache", words.joinToString(" · "))
                }
                out += ReviewItem(id, ReviewBank.SPEAKING, o.optString("title").ifBlank { id }, lines)
            }
        }
        return out
    }
}
