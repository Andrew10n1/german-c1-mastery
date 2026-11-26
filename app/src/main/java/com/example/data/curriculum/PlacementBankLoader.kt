package com.example.data.curriculum

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.example.domain.model.C1Pillar
import com.example.domain.engine.PlacementEngine

/**
 * Loads the pre-course placement bank (c1_placement_bank.json). Hand-authored items,
 * each tagged with exactly one C1 pillar and a difficulty tier (1..4), served to the
 * placement screen and scored by [PlacementEngine].
 */
object PlacementBankLoader {

    @Volatile
    private var cached: List<PlacementEngine.PlacementItem>? = null

    fun load(context: Context? = null): List<PlacementEngine.PlacementItem> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val root = JSONObject(readAssetFile(context, "c1_placement_bank.json"))
            val items = parse(root.optJSONArray("placementItems"))
            cached = items
            return items
        }
    }

    private fun parse(arr: JSONArray?): List<PlacementEngine.PlacementItem> =
        (0 until (arr?.length() ?: 0)).map { i ->
            val p = arr!!.getJSONObject(i)
            PlacementEngine.PlacementItem(
                id = p.getString("id"),
                pillar = C1Pillar.valueOf(p.getString("pillar")),
                difficultyTier = p.getInt("difficultyTier"),
                promptDe = p.getString("promptDe"),
                options = p.getJSONArray("options").let { opts ->
                    (0 until opts.length()).map { opts.getString(it) }
                },
                correctIndex = p.getInt("correctIndex"),
                explanationDe = p.getString("explanationDe")
            )
        }.sortedBy { it.difficultyTier }

    private fun readAssetFile(context: Context?, name: String): String {
        val ctx = context ?: throw IllegalStateException("PlacementBankLoader needs a Context")
        return ctx.assets.open(name).bufferedReader().use { it.readText() }
    }
}
