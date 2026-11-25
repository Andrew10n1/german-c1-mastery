package com.example.data.curriculum

import android.content.Context
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.VisualDiagramType
import org.json.JSONObject
import java.io.File

/** Original KI-labelled language tasks, available offline without an API key. */
object PrecisionTaskLoader {
    fun load(context: Context? = null): List<C1QuizItem> {
        val name = "c1_precision_tasks.json"
        val raw = if (context != null) {
            // Assets can legitimately be absent (e.g. instrumented-test splits);
            // fall through to the project-path fallback instead of crashing.
            runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }.getOrNull()
                ?: run {
                    // Same process usually CAN resolve via application context.
                    runCatching {
                        Class.forName("android.app.AppGlobals").getMethod("getInitialApplication")
                            .invoke(null) as? android.content.Context
                    }.getOrNull()?.let { app ->
                        runCatching { app.assets.open(name).bufferedReader().use { it.readText() } }.getOrNull()
                    }
                }
        } else null
            ?: run {
                val candidates = listOf(
                    File("app/src/main/assets/$name"),
                    File("src/main/assets/$name"),
                    File("/app/applet/app/src/main/assets/$name")
                )
                candidates.firstOrNull { it.isFile }?.readText()
                    ?: error("$name not found in assets or project path")
            }
        return parse(JSONObject(raw))
    }

    internal fun parse(root: JSONObject): List<C1QuizItem> {
        val items = root.getJSONArray("items")
        val result = (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            require(item.getString("taskType") in setOf("LUECKENTEXT", "WORTBILDUNG", "PRAEPOSITIONEN"))
            require(item.getString("provenance") == "KI-generiert")
            val options = item.getJSONArray("options").let { a -> (0 until a.length()).map(a::getString) }
            val answer = item.getInt("correctIndex")
            require(options.size == 4 && options.distinct().size == 4 && answer in options.indices)
            C1QuizItem(
                id = item.getString("id"), pillar = C1Pillar.valueOf(item.getString("pillar")),
                difficulty = item.getInt("difficulty"), archetype = ErrorArchetype.valueOf(item.getString("archetype")),
                promptDe = item.getString("promptDe"), contextSnippet = item.getString("contextSnippet"),
                options = options, correctIndex = answer,
                visualDiagram = if (item.getString("taskType") == "LUECKENTEXT") VisualDiagramType.SENTENCE_BRACKET_ARCH
                    else VisualDiagramType.COLLOCATION_NETWORK,
                explanationDe = item.getString("explanationDe"), explanationEn = item.getString("explanationEn"),
                trapNote = item.getString("trapNote"), isAiGenerated = true,
                sourceResourceTitle = "KI-generierte C1-Sprachübung",
                sourceResourceAccessNote = root.getString("noticeDe")
            )
        }
        require(result.map { it.id }.distinct().size == result.size)
        return result
    }
}
