package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray

/**
 * Continuous Hören passages (4 Dec 2026, Instinct). Lane S: consecutive sentences cut from the
 * volunteer-read Spoken Wikipedia articles, text CC BY-SA 4.0, audio CC BY-SA 3.0 (Commons). Text
 * unchanged. Questions come later from lane G; this loader carries passage, audio path and credit.
 * One bad item is skipped (logged), a missing file is an empty list, a duplicate id keeps the first.
 */
data class HoerenPassage(
    val id: String,
    val article: String,
    val transcriptDe: String,
    /** Path under assets/hoeren_passages/. */
    val audioFile: String,
    val durationSec: Double,
    val wordCount: Int,
    val sourceUrl: String,
    val audioSourceUrl: String,
    val textLicence: String,
    val audioLicence: String,
    val processingNote: String,
    val audioChecked: String
) {
    val attributionDe: String
        get() = "Wikipedia-Artikel \u201E$article\u201C ($textLicence), gesprochen von Freiwilligen, Aufnahme $audioLicence. Text: $sourceUrl, Audio: $audioSourceUrl. Aus der Aufnahme automatisch geschnitten, Text unverändert."
}

object HoerenPassageLoader {
    private const val TAG = "HoerenPassageLoader"
    const val FILE = "c1_hoeren_passages_wikipedia.json"
    const val AUDIO_DIR = "hoeren_passages"

    fun load(context: Context?): List<HoerenPassage> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return emptyList()
        return runCatching { parse(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun parse(arr: JSONArray): List<HoerenPassage> {
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val id = o.getString("id")
                val text = o.getString("transcriptDe").trim()
                require(text.isNotEmpty()) { "empty transcript" }
                val src = o.getString("source")
                require(src.startsWith("https://")) { "source must be https" }
                val audioSrc = o.getString("audioSource")
                require(audioSrc.startsWith("https://")) { "audioSource must be https" }
                val tl = o.getString("textLicense")
                val al = o.getString("audioLicense")
                require(tl.isNotBlank() && al.isNotBlank()) { "licence missing" }
                if (!seen.add(id)) return@runCatching null
                HoerenPassage(
                    id, o.getString("article"), text, o.getString("audioFile"), o.optDouble("durationSec", 0.0),
                    o.optInt("wordCount", text.split(Regex("\\s+")).size), src, audioSrc, tl, al,
                    o.optString("processing"), o.optString("audioChecked")
                )
            }.onFailure { Log.w(TAG, "Skipping passage ${o.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }
}
