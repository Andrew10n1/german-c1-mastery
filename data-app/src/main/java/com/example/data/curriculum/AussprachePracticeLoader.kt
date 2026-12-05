package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pronunciation practice items (5 Dec 2026, Instinct). Two data files, both script-derived from
 * Wiktionary IPA and Wikimedia Commons recordings, never written by Instinct:
 * - c1_aussprache_wiktionary_proto.json: single words with their own recording (assets/aussprache/)
 * - c1_aussprache_wortschnitte_proto.json: words cut from Spoken Wikipedia readings (assets/aussprache_wm/)
 * - c1_aussprache_wortschnitte2_proto.json: 80 more cut words (ei/ie, ß/s, Auslautverhärtung, r), same assets folder
 * The audio was checked by speech recognition only, no human has listened to it. The loader keeps
 * the per-item credit (author, licence, source) so the screen can show it.
 *
 * One bad item never fails the batch (skipped, logged), a missing file is an empty list, a
 * duplicate id keeps the first.
 */
data class AussprachePracticeItem(
    val id: String,
    val wordDe: String,
    val ipa: String,
    val focus: String,
    /** Path under the app assets, e.g. aussprache/mp3/De-Österreich.mp3. */
    val assetPath: String,
    val durationSec: Float,
    val audioChecked: String,
    val audioAuthor: String,
    val audioLicense: String,
    val audioSource: String,
    val ipaSource: String,
    /** True for words cut from a longer reading: may carry sentence intonation. */
    val isCut: Boolean
)

object AussprachePracticeLoader {
    private const val TAG = "AussprachePracticeLoader"
    private val FILES = listOf(
        "c1_aussprache_wiktionary_proto.json" to "aussprache/",
        "c1_aussprache_wortschnitte_proto.json" to "aussprache_wm/",
        "c1_aussprache_wortschnitte2_proto.json" to "aussprache_wm/"
    )

    fun load(context: Context?): List<AussprachePracticeItem> {
        if (context == null) return emptyList()
        val all = FILES.flatMap { (name, dir) ->
            runCatching {
                parse(JSONArray(context.assets.open(name).bufferedReader().use { it.readText() }), dir, dir == "aussprache_wm/")
            }.onFailure { Log.w(TAG, "$name unreadable: ${it.message}") }.getOrDefault(emptyList())
        }
        return all
    }

    fun parse(arr: JSONArray, assetDir: String, isCut: Boolean): List<AussprachePracticeItem> {
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val item = parseOne(o, assetDir, isCut)
            if (item == null) {
                Log.w(TAG, "item $i skipped")
                null
            } else if (!seen.add(item.id)) null else item
        }
    }

    private fun parseOne(o: JSONObject, assetDir: String, isCut: Boolean): AussprachePracticeItem? {
        val id = o.optString("id").trim()
        val word = o.optString("wordDe").trim()
        val ipa = o.optString("ipaTarget").trim()
        val file = o.optString("audioFile").trim()
        if (id.isEmpty() || word.isEmpty() || ipa.isEmpty() || file.isEmpty()) return null
        return AussprachePracticeItem(
            id = id,
            wordDe = word,
            ipa = ipa,
            focus = o.optString("focus").trim().ifEmpty { "sonstige" },
            assetPath = assetDir + file,
            durationSec = o.optDouble("durationSec", 0.0).toFloat(),
            audioChecked = o.optString("audioChecked").trim(),
            audioAuthor = o.optString("audioAuthor").trim(),
            audioLicense = o.optString("audioLicense").trim(),
            audioSource = o.optString("audioSource").trim(),
            ipaSource = o.optString("ipaSource").trim(),
            isCut = isCut
        )
    }
}
