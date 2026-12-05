package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray

/**
 * Bundestag speaking prompts (4 Dec 2026, Instinct). Lane S prototype: excerpts from official
 * Plenarprotokolle (official works, not protected, section 5 UrhG), text unchanged, interjections
 * removed by script. Each item keeps speaker, party, protocol, date and URLs, plus a political
 * note: the excerpts are party-political speeches, shown as authentic language, not as neutral
 * information. One bad item is skipped (logged), a missing file is an empty list, a duplicate id
 * keeps the first.
 */
data class BundestagPrompt(
    val id: String,
    val promptTextDe: String,
    val instructionDe: String,
    val speaker: String,
    val party: String,
    val protocolTitle: String,
    val sessionDate: String,
    val url: String,
    val licence: String,
    val attributionDe: String,
    val politicalNote: String
)

object BundestagPromptLoader {
    private const val TAG = "BundestagPromptLoader"
    const val FILE = "c1_sprechen_bundestag_proto.json"

    fun load(context: Context?): List<BundestagPrompt> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return emptyList()
        return runCatching { parse(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun parse(arr: JSONArray): List<BundestagPrompt> {
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val id = o.getString("id")
                val text = o.getString("promptTextDe").trim()
                require(text.isNotEmpty()) { "empty prompt" }
                val s = o.getJSONObject("source")
                val url = s.getString("url")
                require(url.startsWith("https://")) { "url must be https" }
                val attribution = s.getString("attribution")
                require(attribution.isNotBlank()) { "attribution missing" }
                val note = o.getString("politicalNote")
                require(note.isNotBlank()) { "political note missing" }
                if (!seen.add(id)) return@runCatching null
                BundestagPrompt(
                    id = id,
                    promptTextDe = text,
                    instructionDe = o.getString("instructionDe"),
                    speaker = s.getString("speaker"),
                    party = s.getString("party"),
                    protocolTitle = s.getString("title"),
                    sessionDate = s.getString("sessionDate"),
                    url = url,
                    licence = s.getString("license"),
                    attributionDe = attribution,
                    politicalNote = note
                )
            }.onFailure { Log.w(TAG, "Skipping prompt ${o.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }
}
