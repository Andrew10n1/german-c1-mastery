package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import com.example.domain.model.C1Pillar
import com.example.domain.engine.PlacementEngine

/**
 * Loads the pre-course placement bank (c1_placement_bank.json). Hand-authored items,
 * each tagged with exactly one C1 pillar and a difficulty tier (1..4), served to the
 * placement screen and scored by [PlacementEngine].
 *
 * D5 (29 Nov 2026): a malformed bank used to throw and take the placement
 * screen down with it. A bad file now falls back to an empty bank and a bad
 * entry is skipped (logged); the good entries still load.
 */
object PlacementBankLoader {

    private const val TAG = "PlacementBankLoader"

    @Volatile
    private var cached: List<PlacementEngine.PlacementItem>? = null

    fun load(context: Context? = null): List<PlacementEngine.PlacementItem> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val parsed = runCatching {
                val root = JSONObject(readAssetFile(context, "c1_placement_bank.json"))
                parse(root.optJSONArray("placementItems"))
            }.onFailure {
                Log.w(TAG, "Placement bank unreadable, serving empty bank: ${it.message}", it)
            }
            val items = parsed.getOrDefault(emptyList())
            // Cache only a successful parse (even if empty): a failed load
            // retries on the next call instead of poisoning the cache.
            if (parsed.isSuccess) cached = items
            return items
        }
    }

    private fun parse(arr: JSONArray?): List<PlacementEngine.PlacementItem> =
        (0 until (arr?.length() ?: 0)).mapNotNull { i ->
            val p = arr!!.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val options = p.getJSONArray("options").let { opts ->
                    (0 until opts.length()).map { opts.getString(it) }
                }
                val correctIndex = p.getInt("correctIndex")
                // D15 (29 Nov 2026): an unchecked correctIndex either crashes
                // scoring (out of range) or grades a wrong option correct;
                // duplicate options make the answer ambiguous. Skip the item.
                require(options.isNotEmpty()) { "Placement item ${p.optString("id")} has no options." }
                require(options.distinct().size == options.size) { "Placement item ${p.optString("id")} has duplicate options." }
                require(correctIndex in options.indices) { "Placement item ${p.optString("id")} correctIndex $correctIndex out of range." }
                PlacementEngine.PlacementItem(
                    id = p.getString("id"),
                    pillar = C1Pillar.valueOf(p.getString("pillar")),
                    difficultyTier = p.getInt("difficultyTier").coerceIn(1, 4),
                    promptDe = p.getString("promptDe"),
                    options = options,
                    correctIndex = correctIndex,
                    explanationDe = p.getString("explanationDe")
                )
            }.onFailure {
                Log.w(TAG, "Skipping placement item ${p.optString("id", "?")}: ${it.message}")
            }.getOrNull()
        }.sortedBy { it.difficultyTier }

    private fun readAssetFile(context: Context?, name: String): String {
        val ctx = context ?: throw IllegalStateException("PlacementBankLoader needs a Context")
        return ctx.assets.open(name).bufferedReader().use { it.readText() }
    }
}
