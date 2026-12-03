package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File

/**
 * Hören exam-format training bank (3 Dec 2026, Instinct, lane K, gap G3).
 *
 * Zuordnung (statement -> term) and stimmt/stimmt-nicht statements per listening
 * episode, simulating the official Goethe C1 Hören task formats. Not original exam
 * material (see noticeDe in the asset).
 *
 * Loading mirrors PrecisionTaskLoader: one bad entry never fails the whole bank,
 * a missing or unreadable file serves an empty list, a duplicate unitId keeps the first.
 */
data class HoerenStatement(val text: String, val isTrue: Boolean)

data class HoerenZuordnungItem(val term: String, val statement: String)

data class HoerenPruefungsEpisode(
    val unitId: String,
    val title: String,
    val audioUrl: String,
    val sourceLabel: String,
    val zuordnungInstructionDe: String,
    val zuordnung: List<HoerenZuordnungItem>,
    val statements: List<HoerenStatement>
)

object HoerenPruefungsformatLoader {
    private const val TAG = "HoerenPruefLoader"

    fun load(context: Context? = null): List<HoerenPruefungsEpisode> {
        val name = "c1_hoeren_pruefungsformat_bank.json"
        val raw = (if (context != null) {
            runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }.getOrNull()
        } else null) ?: run {
            val candidates = listOf(
                File("app/src/main/assets/$name"),
                File("src/main/assets/$name"),
                File("/app/applet/app/src/main/assets/$name")
            )
            candidates.firstOrNull { it.isFile }?.readText()
        }
        if (raw == null) {
            Log.w(TAG, "$name not found in assets or project path; serving empty list.")
            return emptyList()
        }
        return runCatching { parse(JSONObject(raw)) }
            .onFailure { Log.w(TAG, "Hören bank unreadable, serving empty list: ${it.message}", it) }
            .getOrDefault(emptyList())
    }

    fun parse(root: JSONObject): List<HoerenPruefungsEpisode> {
        val episodes = root.optJSONArray("episodes") ?: return emptyList()
        val seenIds = mutableSetOf<String>()
        return (0 until episodes.length()).mapNotNull { i ->
            runCatching {
                val e = episodes.getJSONObject(i)
                val unitId = e.getString("unitId")
                if (!seenIds.add(unitId)) return@mapNotNull null
                val zu = e.getJSONObject("zuordnung")
                val zuItems = zu.getJSONArray("items")
                val zuordnung = (0 until zuItems.length()).map { j ->
                    val item = zuItems.getJSONObject(j)
                    HoerenZuordnungItem(item.getString("term"), item.getString("statement"))
                }
                require(zuordnung.size >= 3) { "episode $unitId needs at least 3 Zuordnung items" }
                val st = e.getJSONArray("statements")
                val statements = (0 until st.length()).map { j ->
                    val s = st.getJSONObject(j)
                    HoerenStatement(s.getString("text"), s.getBoolean("isTrue"))
                }
                require(statements.count { it.isTrue } >= 1 && statements.count { !it.isTrue } >= 1) {
                    "episode $unitId needs both stimmt and stimmt-nicht statements"
                }
                HoerenPruefungsEpisode(
                    unitId = unitId,
                    title = e.getString("title"),
                    audioUrl = e.optString("audioUrl"),
                    sourceLabel = e.optString("sourceLabel"),
                    zuordnungInstructionDe = zu.getString("instructionDe"),
                    zuordnung = zuordnung,
                    statements = statements
                )
            }.getOrNull()
        }
    }
}
