package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.audio.GermanPhonemeCategory
import com.example.domain.engine.PronunciationDrillEngine.CatalogDrill
import org.json.JSONObject

/** Loads `c1_pronunciation_drills.json` (4 Dec 2026, Instinct): drills[{word, ipa, targetSpan, category (enum NAME), tipDe}].
 *  Unknown categories, blank fields and duplicate words are skipped; a missing file gives an empty list. */
object PronunciationDrillBankLoader {
    private const val TAG = "PronDrillBank"
    const val ASSET_NAME = "c1_pronunciation_drills.json"

    fun load(context: Context?): List<CatalogDrill> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() } }.getOrNull() ?: return emptyList()
        return runCatching { parse(JSONObject(raw)) }.onFailure { Log.w(TAG, "unreadable: ${it.message}") }.getOrDefault(emptyList())
    }

    fun parse(root: JSONObject): List<CatalogDrill> {
        val arr = root.optJSONArray("drills") ?: return emptyList()
        val seen = mutableSetOf<String>()
        val out = mutableListOf<CatalogDrill>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val word = o.optString("word").trim()
            val ipa = o.optString("ipa").trim()
            val span = o.optString("targetSpan").trim()
            val tip = o.optString("tipDe").trim()
            val cat = GermanPhonemeCategory.entries.firstOrNull { it.name == o.optString("category") }
            if (word.isEmpty() || ipa.isEmpty() || span.isEmpty() || tip.isEmpty() || cat == null || !seen.add(word)) continue
            out += CatalogDrill(word, ipa, span, cat, tip)
        }
        return out
    }
}
