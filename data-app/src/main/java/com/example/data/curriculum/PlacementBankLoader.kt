package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import com.example.domain.model.C1Pillar
import com.example.domain.engine.PlacementEngine

/**
 * Loads the pre-course placement bank (c1_placement_bank.json, v2, 8 Dec 2026). Each item is
 * tagged with exactly one C1 pillar and a difficulty tier (1..4) and may carry per-item logit
 * overrides (`b`, `a`, `c`), a provenance flag (`modelDrafted`) and a source line. The bank feeds
 * the adaptive [com.example.domain.engine.PlacementCat]; scripts/build_placement_cat_bank.py
 * builds it from items already in the repo.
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
                parse(root.optJSONArray("placementItems")) + loadSkillItems(context)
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

    /**
     * Lesen, Hören, Schreiben and Sprechen items for the scored placement (10/15 Dec 2026). Each file is optional and
     * independent: a missing or malformed one only drops that skill, the grammar bank still loads (the CAT then simply
     * measures fewer skills, and the result says which were not measured).
     */
    private fun loadSkillItems(context: Context?): List<PlacementEngine.PlacementItem> =
        listOf(
            "c1_placement_lesen_proto.json" to PlacementSkillBanks::parseLesen,
            "c1_placement_hoeren_proto.json" to PlacementSkillBanks::parseHoeren,
            "c1_placement_schreiben_proto.json" to PlacementSkillBanks::parseSchreiben,
            "c1_placement_sprechen_proto.json" to PlacementSkillBanks::parseSprechen
        ).flatMap { (file, parser) ->
            runCatching { parser(JSONObject(readAssetFile(context, file)), ::warn) }
                .onFailure { Log.w(TAG, "Placement skill bank $file unreadable, skill not measured: ${it.message}", it) }
                .getOrDefault(emptyList())
        }

    private fun warn(message: String) { Log.w(TAG, message) }

    /** Deterministic per-item shuffle that carries the correct answer to its new position. */
    fun shuffleOptions(itemId: String, options: List<String>, correctIndex: Int): Pair<List<String>, Int> {
        val order = options.indices.toMutableList()
        order.shuffle(java.util.Random(itemId.hashCode().toLong()))
        return order.map { options[it] } to order.indexOf(correctIndex)
    }

    /** Parses the `placementItems` array (public for unit tests; no Context needed). */
    fun parse(arr: JSONArray?): List<PlacementEngine.PlacementItem> =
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
                val id = p.getString("id")
                // The adaptive state serialises "id:index" pairs joined by "," and ";".
                require(id.none { it == ';' || it == ',' || it == ':' || it.isWhitespace() }) { "Placement item id '$id' has a reserved character." }
                // 7 Dec 2026: the shipped key was option A for 16 of 19 items, so "always A" scored
                // as well as guessing. Order is shuffled per item, deterministically (same order every run).
                val (shuffled, shuffledCorrect) = shuffleOptions(id, options, correctIndex)
                PlacementEngine.PlacementItem(
                    id = id,
                    pillar = C1Pillar.valueOf(p.getString("pillar")),
                    difficultyTier = p.getInt("difficultyTier").coerceIn(1, 4),
                    promptDe = p.getString("promptDe"),
                    options = shuffled,
                    correctIndex = shuffledCorrect,
                    explanationDe = p.getString("explanationDe"),
                    instructionDe = p.optString("instructionDe").takeIf { it.isNotBlank() },
                    // Absent means model-drafted: an item without provenance is never shown as human-made.
                    modelDrafted = p.optBoolean("modelDrafted", true),
                    sourceLabel = p.optString("sourceLabel").takeIf { it.isNotBlank() },
                    sourceUrl = p.optString("sourceUrl").takeIf { it.isNotBlank() },
                    betaOverride = if (p.has("b")) p.getDouble("b").toFloat() else null,
                    discriminationOverride = if (p.has("a")) p.getDouble("a").toFloat() else null,
                    guessingOverride = if (p.has("c")) p.getDouble("c").toFloat() else null,
                    // Source-word recall does not measure grammar. The one ambiguous authored row
                    // is also excluded; retain both categories by ID only to reconcile old drafts.
                    excludeFromAssessment = p.optString("origin") == "cloze" || id == "plc-gen-d09"
                )
            }.onFailure {
                Log.w(TAG, "Skipping placement item ${p.optString("id", "?")}: ${it.message}")
            }.getOrNull()
        }.distinctBy { it.id }.sortedBy { it.difficultyTier }

    private fun readAssetFile(context: Context?, name: String): String {
        val ctx = context ?: throw IllegalStateException("PlacementBankLoader needs a Context")
        return ctx.assets.open(name).bufferedReader().use { it.readText() }
    }
}
