package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Diktat bank loader (4 Dec 2026, Instinct). Lane S prototype: real Tatoeba sentences with the
 * contributors' recordings (text CC BY 2.0 FR, audio CC BY 4.0), 20 items. The learner hears the mp3
 * and types the sentence; scoring is word-level against [referenceTextDe] (DictationScorer).
 * Each item keeps its credit line ([attributionDe]) and URLs. One bad item is skipped (logged), a
 * missing file is an empty list, a duplicate id keeps the first.
 */
data class DiktatItem(
    val id: String,
    /** Asset path under assets/dictation_audio/. */
    val audioFile: String,
    val audioDurationSec: Double,
    val referenceTextDe: String,
    val wordCount: Int,
    val sentenceUrl: String,
    val textLicence: String,
    val audioLicence: String,
    val textAuthor: String?,
    val speaker: String?,
    val attributionDe: String
)

object DiktatBankLoader {
    private const val TAG = "DiktatBankLoader"
    const val FILE = "c1_hoeren_diktat_tatoeba_proto.json"
    const val AUDIO_DIR = "dictation_audio"

    fun load(context: Context?): List<DiktatItem> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return emptyList()
        return runCatching { parse(JSONObject(raw)) }.getOrDefault(emptyList())
    }

    fun parse(root: JSONObject): List<DiktatItem> {
        val arr = root.optJSONArray("tasks") ?: return emptyList()
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val id = o.getString("id")
                require(o.getString("format") == "DIKTAT") { "wrong format" }
                val ref = o.getString("referenceTextDe").trim()
                require(ref.isNotEmpty()) { "empty reference" }
                val src = o.getJSONObject("source")
                val url = src.getString("sentenceUrl")
                require(url.startsWith("https://")) { "sentenceUrl must be https" }
                val attribution = src.getString("attribution")
                require(attribution.isNotBlank()) { "attribution missing" }
                if (!seen.add(id)) return@runCatching null
                DiktatItem(
                    id = id,
                    audioFile = o.getString("audioFile"),
                    audioDurationSec = o.optDouble("audioDurationSec", 0.0),
                    referenceTextDe = ref,
                    wordCount = o.optInt("wordCount", ref.split(Regex("\\s+")).size),
                    sentenceUrl = url,
                    textLicence = src.getString("textLicense"),
                    audioLicence = src.getString("audioLicense"),
                    textAuthor = src.optString("textAuthor").ifBlank { null },
                    speaker = src.optString("speaker").ifBlank { null },
                    attributionDe = attribution
                )
            }.onFailure { Log.w(TAG, "Skipping diktat ${o.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }
}
