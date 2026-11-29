package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.json.JSONObject
import java.io.File

/** Original KI-labelled language tasks, available offline without an API key.
 *
 * D5 (29 Nov 2026): one bad entry used to fail the whole bank (a `require`
 * throws out of the per-item map), and a missing file threw outright. Bad
 * entries are now skipped (logged) and a missing/unreadable file serves an
 * empty list; a duplicate id keeps the first entry instead of failing the
 * whole file.
 */
object PrecisionTaskLoader {
    private const val TAG = "PrecisionTaskLoader"

    fun load(context: Context? = null): List<C1QuizItem> {
        val name = "c1_precision_tasks.json"
        val raw = (if (context != null) {
            // Assets can legitimately be absent (e.g. instrumented-test splits);
            // fall through to the project-path fallback instead of crashing.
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
            .onFailure { Log.w(TAG, "Precision task bank unreadable, serving empty list: ${it.message}", it) }
            .getOrDefault(emptyList())
    }

    internal fun parse(root: JSONObject): List<C1QuizItem> {
        val items = root.optJSONArray("items") ?: return emptyList()
        val notice = root.optString("noticeDe")
        val seenIds = mutableSetOf<String>()
        return (0 until items.length()).mapNotNull { i ->
            val item = items.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                require(item.getString("taskType") in setOf("LUECKENTEXT", "WORTBILDUNG", "PRAEPOSITIONEN"))
                require(item.getString("provenance") == "KI-generiert")
                val options = item.getJSONArray("options").let { a -> (0 until a.length()).map(a::getString) }
                val answer = item.getInt("correctIndex")
                require(options.size == 4 && options.distinct().size == 4 && answer in options.indices)
                val id = item.getString("id")
                require(seenIds.add(id)) { "Duplicate precision task id $id; keeping the first." }
                C1QuizItem(
                    id = id, pillar = C1Pillar.valueOf(item.getString("pillar")),
                    difficulty = item.getInt("difficulty"), archetype = ErrorArchetype.valueOf(item.getString("archetype")),
                    promptDe = item.getString("promptDe"), contextSnippet = item.getString("contextSnippet"),
                    options = options, correctIndex = answer,
                    visualDiagram = if (item.getString("taskType") == "LUECKENTEXT") VisualDiagramType.SENTENCE_BRACKET_ARCH
                        else VisualDiagramType.COLLOCATION_NETWORK,
                    explanationDe = item.getString("explanationDe"), explanationEn = item.getString("explanationEn"),
                    trapNote = item.getString("trapNote"), isAiGenerated = true,
                    sourceResourceTitle = "KI-generierte C1-Sprachübung",
                    sourceResourceAccessNote = notice
                )
            }.onFailure {
                Log.w(TAG, "Skipping precision task ${item.optString("id", "?")}: ${it.message}")
            }.getOrNull()
        }
    }
}
