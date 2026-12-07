package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Lesetexte (7 Dec 2026): real, non-Wikipedia reading texts. Whole paragraphs of public-domain
 * essays, glosses, speeches and scientific prose from Wikisource and Project Gutenberg, written by
 * the authors themselves. Nothing here is written by us. One bad text is skipped (logged), a
 * missing file is an empty library, a duplicate id keeps the first, non-https sources are rejected.
 */
data class LeseSource(val publisher: String, val url: String, val license: String, val attribution: String, val retrievedAt: String)

data class LeseText(
    val id: String,
    val title: String,
    val author: String,
    val year: Int,
    val genre: String,
    val register: String,
    val note: String,
    val source: LeseSource,
    val wordCount: Int,
    val paragraphs: List<String>
) {
    val minutes: Int get() = ((wordCount / 180.0) + 0.5).toInt().coerceAtLeast(1)
}

data class LeseLabels(val textDe: String, val excerptDe: String, val noteDe: String)

data class LesetexteLibrary(val texts: List<LeseText>, val labels: LeseLabels) {
    val genres: List<String> get() = texts.map { it.genre }.distinct()

    companion object {
        val EMPTY = LesetexteLibrary(emptyList(), LeseLabels("", "", ""))
    }
}

object LesetexteLoader {
    private const val TAG = "LesetexteLoader"
    const val FILE = "lesen/lesetexte.json"

    fun load(context: Context?): LesetexteLibrary {
        if (context == null) return LesetexteLibrary.EMPTY
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return LesetexteLibrary.EMPTY
        return runCatching { parse(JSONObject(raw)) }
            .onFailure { Log.w(TAG, "$FILE unparseable: ${it.message}") }.getOrDefault(LesetexteLibrary.EMPTY)
    }

    fun parse(root: JSONObject): LesetexteLibrary {
        val lab = root.optJSONObject("labels")
        val labels = LeseLabels(
            textDe = lab?.optString("textDe").orEmpty().ifBlank { "Echter Originaltext (gemeinfrei)" },
            excerptDe = lab?.optString("excerptDe").orEmpty(),
            noteDe = lab?.optString("noteDe").orEmpty()
        )
        val arr = root.optJSONArray("texts")
        val seen = mutableSetOf<String>()
        val texts = buildList {
            if (arr != null) for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                runCatching {
                    val id = o.getString("id")
                    val s = o.getJSONObject("source")
                    val url = s.getString("url")
                    require(url.startsWith("https://")) { "source url must be https" }
                    val pArr = o.getJSONArray("paragraphs")
                    val paragraphs = (0 until pArr.length()).map { pArr.getString(it).trim() }.filter { it.isNotEmpty() }
                    require(paragraphs.isNotEmpty()) { "no paragraphs" }
                    val source = LeseSource(
                        s.getString("publisher"), url, s.getString("license"),
                        s.getString("attribution"), s.optString("retrievedAt")
                    )
                    if (seen.add(id)) {
                        add(
                            LeseText(
                                id, o.getString("title"), o.getString("author"), o.optInt("year", 0),
                                o.optString("genre"), o.optString("register"), o.optString("note"), source,
                                o.optInt("wordCount", paragraphs.sumOf { p -> p.split(Regex("\\s+")).size }), paragraphs
                            )
                        )
                    }
                    Unit
                }.onFailure { Log.w(TAG, "Skipping text ${o.optString("id", "?")}: ${it.message}") }
            }
        }
        return LesetexteLibrary(texts, labels)
    }
}
