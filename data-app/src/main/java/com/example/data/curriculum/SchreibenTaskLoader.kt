package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Schreiben task bank (4 Dec 2026, Instinct). Lane S: 40 tasks (v2, 4 Dec 2026: Forumsbeitrag, Leserbrief,
 * freie Brief-Übung), 5 Leitpunkte, 200+ words, four self-check criteria each, optional start sentence. Written by Instinct, not checked by humans
 * ([labelDe] says so, shown on screen). Model answers are optional (modelAnswer, null until filled), no automatic grading. One bad item is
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
    val labelDe: String,
    /** Optional start sentence (v2 files), written by Instinct, not a quote. */
    val inputDe: String? = null,
    /** Optional Musterantwort (written by Instinct, not human-reviewed); null or blank in the file means none. */
    val modelAnswer: String? = null,
    /** 12 Dec 2026, real-source tasks: the text to summarise (Zusammenfassung), verbatim from the source. */
    val sourceTextDe: String? = null,
    /** True when [modelAnswer] is a real text by human authors (with [modelSourceDe]), not a model-made Musterantwort. */
    val modelReal: Boolean = false,
    val modelSourceDe: String? = null,
    val modelSourceUrl: String? = null,
    /** What the real model text is and is not (e.g. "Echter Sachtext, kein Schulaufsatz"). */
    val modelNoteDe: String? = null,
) {
    val formatDe: String
        get() = when (format) {
            "FORUMSBEITRAG" -> "Forumsbeitrag"
            "LESERBRIEF" -> "Leserbrief"
            "FORMELLER_BRIEF" -> "Formeller Brief"
            "EROERTERUNG" -> "Erörterung"
            "ZUSAMMENFASSUNG" -> "Zusammenfassung"
            "UEBUNG_BRIEF_FREI" -> "Brief, freie Übung"
            else -> format
        }
}

object SchreibenTaskLoader {
    private const val TAG = "SchreibenTaskLoader"
    const val FILE = "c1_schreiben_tasks_instinct.json"
    const val MODEL_LABEL_DE = "Musterantwort, KI-entworfen (modellgeschätzt), nicht von Menschen geprüft."
    const val LABEL_DE = "KI-entworfen (modellgeschätzt), nicht von Menschen geprüft."
    const val REDEMITTEL_FILE = "c1_schreiben_redemittel.json"
    /** 12 Dec 2026: Erörterung and Zusammenfassung with real source and model texts (scripts/build_schreiben_real_tasks.py). */
    const val REAL_FILE = "c1_schreiben_tasks_real.json"
    const val REAL_LABEL_DE = "Aufgabe von Claude formuliert (KI). Ausgangstext und Vorbild sind echte Texte mit Quelle."
    const val REAL_MODEL_LABEL_DE = "Echter Text von Menschen geschrieben, kein KI-Text."

    fun load(context: Context?): List<SchreibenTask> {
        if (context == null) return emptyList()
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull()
        val instinct = raw?.let { runCatching { parse(JSONArray(it)) }.getOrDefault(emptyList()) } ?: emptyList()
        val realRaw = runCatching { context.assets.open(REAL_FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$REAL_FILE unreadable: ${it.message}") }.getOrNull()
        val real = realRaw?.let { runCatching { parse(JSONArray(it)) }.getOrDefault(emptyList()) } ?: emptyList()
        val ids = instinct.map { it.id }.toSet()
        return instinct + real.filter { it.id !in ids }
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
                fun opt(key: String): String? = if (o.isNull(key)) null else o.optString(key).ifBlank { null }
                // A real model text must name its source; without one it is treated like any other Musterantwort.
                val real = o.optBoolean("modelReal", false) && opt("modelSourceDe") != null
                SchreibenTask(
                    id, o.getString("format"), o.getString("topicDe"), o.getString("situationDe"), o.getString("taskDe"),
                    points, o.optInt("minWords", 150), o.optString("targetWords"), o.optString("register"), criteria,
                    if (real) REAL_LABEL_DE else LABEL_DE,
                    opt("inputDe"),
                    opt("modelAnswer"),
                    sourceTextDe = opt("sourceTextDe"),
                    modelReal = real,
                    modelSourceDe = if (real) opt("modelSourceDe") else null,
                    modelSourceUrl = if (real) opt("modelSourceUrl") else null,
                    modelNoteDe = if (real) opt("modelNoteDe") else null,
                )
            }.onFailure { Log.w(TAG, "Skipping task ${o.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    /** Schreiben Redemittel bank: format (FORUMSBEITRAG, LESERBRIEF, FORMELLER_BRIEF) -> phase -> phrases. */
    fun parseRedemittel(json: String?): Map<String, Map<String, List<String>>> {
        val rm = json?.let { runCatching { JSONObject(it).optJSONObject("redemittel") }.getOrNull() } ?: return emptyMap()
        return rm.keys().asSequence().associateWith { fmt ->
            val phases = rm.optJSONObject(fmt)
            phases?.keys()?.asSequence()?.associateWith { ph ->
                val arr = phases.optJSONArray(ph)
                if (arr == null) emptyList() else (0 until arr.length()).map { arr.getString(it) }
            } ?: emptyMap()
        }
    }

    fun loadRedemittel(context: Context?): Map<String, Map<String, List<String>>> {
        if (context == null) return emptyMap()
        val text = runCatching { context.assets.open(REDEMITTEL_FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$REDEMITTEL_FILE unreadable: ${it.message}") }.getOrNull()
        return parseRedemittel(text)
    }
}
