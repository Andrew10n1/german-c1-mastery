package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Hören practice pool (4 Dec 2026, Instinct; revised 7 Dec 2026). Multiple-choice practice questions
 * over real Spoken Wikipedia passages. Every question is model-drafted ("modellgeschätzt") and not
 * checked by humans; the owner approved using them on 7 Dec 2026 on the condition that the label stays.
 * The audio check is a speech-recognition match, not a listen by a person. Both labels travel with
 * the data ([itemsLabelDe], [audioLabelDe]) and are shown. Transcripts are joined from
 * [HoerenPassageLoader] by passage id. One bad passage or item is skipped (logged); a missing file
 * is an empty list. These are practice questions, not Goethe/telc exam format.
 *
 * [modelDrafted] defaults to true: an item without the flag is treated as drafted and labelled.
 * [type] is one of hauptaussage, detail, haltung, schluss, wortschatz, jnn (see [HoerenQuestionType]).
 */
data class HoerenPracticeItem(
    val n: Int,
    val questionDe: String,
    val options: Map<String, String>,
    val answer: String,
    val evidence: String,
    val id: String = "",
    val type: String = HoerenQuestionType.DETAIL,
    val modelDrafted: Boolean = true,
    val revision: String = ""
)

/** Question types and their learner-facing labels. */
object HoerenQuestionType {
    const val HAUPTAUSSAGE = "hauptaussage"
    const val DETAIL = "detail"
    const val HALTUNG = "haltung"
    const val SCHLUSS = "schluss"
    const val WORTSCHATZ = "wortschatz"
    const val JNN = "jnn"
    val ALL = listOf(HAUPTAUSSAGE, DETAIL, HALTUNG, SCHLUSS, WORTSCHATZ, JNN)

    /** Short German label shown above a question. Unknown types fall back to "Detail". */
    fun labelDe(type: String): String = when (type) {
        HAUPTAUSSAGE -> "Hauptaussage"
        HALTUNG -> "Haltung und Absicht"
        SCHLUSS -> "Schlussfolgerung"
        WORTSCHATZ -> "Wortschatz im Kontext"
        JNN -> "Ja, nein oder nicht im Text"
        else -> "Detail"
    }
}

/** The model-drafted label shown on every drafted question. */
const val HOEREN_MODEL_DRAFTED_CHIP_DE = "modellgeschätzt"

data class HoerenPracticeSet(
    val passageId: String,
    val article: String,
    val sourceUrl: String,
    val audioSourceUrl: String,
    /** Path under assets/hoeren_passages/. */
    val audioFile: String,
    val textLicence: String,
    val audioLicence: String,
    val items: List<HoerenPracticeItem>,
    val itemsLabelDe: String,
    val audioLabelDe: String
) {
    val attributionDe: String
        get() = "Wikipedia-Artikel \u201E$article\u201C ($textLicence), gesprochen von Freiwilligen, Aufnahme $audioLicence. Text: $sourceUrl, Audio: $audioSourceUrl."

    /** Number of questions answered correctly; [picks] maps [HoerenPracticeItem.n] to the chosen letter. Unanswered counts as wrong. */
    fun rightCount(picks: Map<Int, String>): Int = items.count { picks[it.n] == it.answer }
}

object HoerenPracticeLoader {
    private const val TAG = "HoerenPracticeLoader"
    const val FILE = "c1_hoeren_practice_pool.json"

    fun load(context: Context?): List<HoerenPracticeSet> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return emptyList()
        return runCatching { parse(JSONObject(raw)) }.getOrDefault(emptyList())
    }

    fun parse(root: JSONObject): List<HoerenPracticeSet> {
        val labels = root.optJSONObject("labels")
        val itemsLabel = labels?.optString("items").orEmpty().ifBlank { "Fragen und Optionen modellgeschätzt (KI-entworfen), nicht von Menschen geprüft" }
        val audioLabel = labels?.optString("audio").orEmpty().ifBlank { "Audio per Spracherkennung geprüft, nicht von Menschen angehört" }
        val arr = root.optJSONArray("passages") ?: return emptyList()
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val id = o.getString("passage_id")
                val src = o.getString("source")
                val audioSrc = o.getString("audio_source")
                require(src.startsWith("https://") && audioSrc.startsWith("https://")) { "urls must be https" }
                val tl = o.getString("text_licence")
                val al = o.getString("audio_licence")
                require(tl.isNotBlank() && al.isNotBlank()) { "licence missing" }
                val arrItems = o.getJSONArray("items")
                val items = (0 until arrItems.length()).mapNotNull { j ->
                    runCatching {
                        val it = arrItems.getJSONObject(j)
                        val opts = it.getJSONObject("options")
                        val options = opts.keys().asSequence().sorted().associateWith { k -> opts.getString(k) }
                        val answer = it.getString("answer")
                        require(answer in options) { "answer not in options" }
                        require(options.size >= 2 && options.values.toSet().size == options.size) { "options must be distinct" }
                        HoerenPracticeItem(
                            it.getInt("n"), it.getString("question"), options, answer, it.optString("evidence"),
                            id = it.optString("id"), type = it.optString("type", HoerenQuestionType.DETAIL).ifBlank { HoerenQuestionType.DETAIL },
                            modelDrafted = it.optBoolean("modelDrafted", true), revision = it.optString("revision")
                        )
                    }.onFailure { e -> Log.w(TAG, "Skipping item $j of $id: ${e.message}") }.getOrNull()
                }
                require(items.isNotEmpty()) { "no items" }
                if (!seen.add(id)) return@runCatching null
                HoerenPracticeSet(id, o.getString("article"), src, audioSrc, o.getString("audio_file_in_lane_S_bundle"), tl, al, items, itemsLabel, audioLabel)
            }.onFailure { Log.w(TAG, "Skipping passage ${o.optString("passage_id", "?")}: ${it.message}") }.getOrNull()
        }
    }
}
