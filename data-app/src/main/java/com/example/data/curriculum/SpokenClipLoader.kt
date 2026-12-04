package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray

/**
 * Spoken Wikipedia trial clips (4 Dec 2026, Instinct). Lane S trial: sentences cut from the
 * volunteer-read spoken Wikipedia articles, text CC BY-SA 4.0, audio CC BY-SA 3.0 (per Commons file
 * page, not re-checked per file). Nothing is written by us. Each clip keeps article, source URLs,
 * licences and the processing note. One bad item is skipped (logged), a missing file is an empty
 * list, a duplicate id keeps the first.
 */
data class SpokenClip(
    val id: String,
    val article: String,
    val textDe: String,
    /** Path under assets/spoken_clips/. */
    val audioFile: String,
    val durationSec: Double,
    val sourceUrl: String,
    val audioSourceUrl: String,
    val textLicence: String,
    val audioLicence: String,
    val processingNote: String,
    val audioChecked: String
) {
    /** Credit line shown with the result. */
    val attributionDe: String
        get() = "Wikipedia-Artikel \u201E$article\u201C ($textLicence), gesprochen von Freiwilligen, Aufnahme $audioLicence. Text: $sourceUrl, Audio: $audioSourceUrl. Satz automatisch aus der Aufnahme geschnitten."
}

object SpokenClipLoader {
    private const val TAG = "SpokenClipLoader"
    const val FILE = "c1_hoeren_spoken_wikipedia_trial.json"
    const val AUDIO_DIR = "spoken_clips"

    fun load(context: Context?): List<SpokenClip> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return emptyList()
        return runCatching { parse(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun parse(arr: JSONArray): List<SpokenClip> {
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val id = o.getString("id")
                val text = o.getString("text").trim()
                require(text.split(Regex("\\s+")).size >= 3) { "text too short" }
                val src = o.getString("source")
                require(src.startsWith("https://")) { "source must be https" }
                val audioSrc = o.getString("audioSource")
                require(audioSrc.startsWith("https://")) { "audioSource must be https" }
                val textLic = o.getString("textLicense")
                val audioLic = o.getString("audioLicense")
                require(textLic.isNotBlank() && audioLic.isNotBlank()) { "licence missing" }
                if (!seen.add(id)) return@runCatching null
                SpokenClip(
                    id = id,
                    article = o.getString("article"),
                    textDe = text,
                    audioFile = o.getString("audioFile"),
                    durationSec = (o.optDouble("end", 0.0) - o.optDouble("start", 0.0)).coerceAtLeast(0.0),
                    sourceUrl = src,
                    audioSourceUrl = audioSrc,
                    textLicence = textLic,
                    audioLicence = audioLic,
                    processingNote = o.optString("processing"),
                    audioChecked = o.optString("audioChecked")
                )
            }.onFailure { Log.w(TAG, "Skipping clip ${o.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }
}
