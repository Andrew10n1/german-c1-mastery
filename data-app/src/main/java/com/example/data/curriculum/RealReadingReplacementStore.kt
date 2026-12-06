package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.domain.model.ReadingComprehensionTask
import org.json.JSONArray
import org.json.JSONObject

/**
 * Per-unit hide-AI switch for reading texts (Track A2, 6 Dec 2026; owner directive:
 * no AI-written content once a human-authored replacement exists).
 *
 * A unit's AI reading is replaced exactly when a REAL human-authored text WITH
 * comprehension items exists in c1_real_readings_pilot.json (later the full
 * track-A2 item files). Text-only entries do NOT flip a unit: a real text without
 * exam-style questions is not a replacement yet (owner's quality bar). Loaders fail
 * closed: a missing/broken file flips nothing.
 */
class RealReadingReplacementStore(private val context: Context?) {

    data class Replacement(
        val title: String,
        val text: String,
        val provenance: String,
        val questions: List<ReadingComprehensionTask>
    )

    private val replacements: Map<String, Replacement> by lazy { load() }

    /** The human-authored replacement for [unitId], or null when the AI text stays. */
    fun replacementFor(unitId: String): Replacement? = replacements[unitId]

    private fun load(): Map<String, Replacement> = runCatching {
        val root = JSONObject(readAsset("c1_real_readings_pilot.json"))
        val arr = root.optJSONArray("units") ?: return emptyMap()
        val out = mutableMapOf<String, Replacement>()
        for (i in 0 until arr.length()) {
            val u = arr.optJSONObject(i) ?: continue
            val p = u.optJSONObject("passage") ?: continue
            val tasks = parseTasks(p.optJSONArray("comprehensionTasks"))
            if (tasks.isEmpty()) continue // no QA'd items -> no flip
            val prov = u.optJSONObject("textProvenance")
            val provenance = buildString {
                append(p.optString("source").ifBlank { prov?.optString("publisher") ?: "echter Quelltext" })
                prov?.optString("license")?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                prov?.optString("retrievedAt")?.takeIf { it.isNotBlank() }?.let { append(" · abgerufen $it") }
            }
            val unitId = u.optString("unitId")
            if (unitId.isNotBlank() && p.getString("text").isNotBlank()) {
                out[unitId] = Replacement(
                    title = p.optString("title"),
                    text = p.getString("text"),
                    provenance = provenance,
                    questions = tasks
                )
            }
        }
        out
    }.getOrElse {
        Log.w(TAG, "real reading replacements unavailable, flipping nothing: ${it.message}")
        emptyMap()
    }

    private fun parseTasks(arr: JSONArray?): List<ReadingComprehensionTask> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { ti ->
            val task = arr.optJSONObject(ti) ?: return@mapNotNull null
            val optionsArr = task.optJSONArray("options") ?: return@mapNotNull null
            val options = (0 until optionsArr.length()).map { optionsArr.optString(it) }
            val correctIndex = task.optInt("correctIndex", -1)
            if (options.isEmpty() || options.distinct().size != options.size || correctIndex !in options.indices) {
                Log.w(TAG, "skipping real-reading task with invalid options/correctIndex")
                return@mapNotNull null
            }
            ReadingComprehensionTask(
                type = task.optString("type"),
                question = task.optString("question"),
                options = options,
                correctIndex = correctIndex,
                explanation = task.optString("explanation")
            )
        }
    }

    private fun readAsset(fileName: String): String {
        if (context != null) return context.assets.open(fileName).bufferedReader().use { it.readText() }
        // Unit-test fallback: read from the module-relative assets dir (JVM tests).
        val candidates = listOf(
            "app/src/main/assets/$fileName",
            "../app/src/main/assets/$fileName"
        )
        for (path in candidates) {
            val f = java.io.File(path)
            if (f.exists()) return f.readText()
        }
        throw java.io.FileNotFoundException(fileName)
    }

    private companion object { const val TAG = "RealReadingStore" }
}
