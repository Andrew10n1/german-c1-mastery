package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray

/**
 * Schreiben task bank (4 Dec 2026, Instinct). Lane S: 40 tasks (Forumsbeitrag, Leserbrief, formeller
 * Brief), 3 Leitpunkte, four self-check criteria each. Written by Instinct, not checked by humans
 * ([labelDe] says so, shown on screen). No model answers, no automatic grading. One bad item is
 * skipped (logged), a missing file is an empty list, a duplicate id keeps the first.
 */
data class SchreibenCriterion(val key: String, val labelDe: String, val maxPoints: Int, val descriptorDe: String)

data class SchreibenTask(
    val id: String,
    val format: String,
    val topicDe: String,
    val situationDe: String,
    val taskDe: String,
    val leitpunkteDe: List<String>,
    val minWords: Int,
    val targetWords: String,
    val register: String,
    val criteria: List<SchreibenCriterion>,
    val labelDe: String
) {
    val formatDe: String
        get() = when (format) {
            "FORUMSBEITRAG" -> "Forumsbeitrag"
            "LESERBRIEF" -> "Leserbrief"
            "FORMELLER_BRIEF" -> "Formeller Brief"
            else -> format
        }
}

object SchreibenTaskLoader {
    private const val TAG = "SchreibenTaskLoader"
    const val FILE = "c1_schreiben_tasks_instinct.json"
    const val LABEL_DE = "Von Instinct geschrieben, nicht von Menschen geprüft."

    fun load(context: Context?): List<SchreibenTask> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return emptyList()
        return runCatching { parse(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun parse(arr: JSONArray): List<SchreibenTask> {
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val id = o.getString("id")
                val lp = o.getJSONArray("leitpunkteDe")
                val points = (0 until lp.length()).map { lp.getString(it) }
                require(points.isNotEmpty()) { "no Leitpunkte" }
                val cr = o.getJSONArray("criteria")
                val criteria = (0 until cr.length()).map { cr.getJSONObject(it) }.map {
                    SchreibenCriterion(it.getString("key"), it.getString("labelDe"), it.getInt("maxPoints"), it.getString("descriptorDe"))
                }
                require(criteria.isNotEmpty()) { "no criteria" }
                val label = o.getString("label")
                require(label.isNotBlank()) { "label missing" }
                if (!seen.add(id)) return@runCatching null
                SchreibenTask(
                    id, o.getString("format"), o.getString("topicDe"), o.getString("situationDe"), o.getString("taskDe"),
                    points, o.optInt("minWords", 150), o.optString("targetWords"), o.optString("register"), criteria, LABEL_DE
                )
            }.onFailure { Log.w(TAG, "Skipping task ${o.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }
}
