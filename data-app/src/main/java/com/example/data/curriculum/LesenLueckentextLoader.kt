package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File

/**
 * Lesen Teil 1 (Lückentext-MC) training bank (3 Dec 2026, Instinct, lane K, gap G4).
 *
 * One gapped sentence per curated reading passage item, four options, machine-reviewed.
 * The bank simulates the official Goethe C1 Lesen-Teil-1 format; it is not original
 * exam material (see noticeDe in the asset).
 *
 * Loading mirrors PrecisionTaskLoader: one bad entry never fails the whole bank,
 * a missing or unreadable file serves an empty list, a duplicate id keeps the first.
 */
data class LueckentextItem(
    val id: String,
    val passageId: String,
    val domain: String,
    val testedFeature: String,
    val sentence: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationDe: String
)

/**
 * Exam-mock form of a Lückentext item: the gapped sentence is the prompt, the four
 * options are the choices. The tested feature goes into the trap note.
 */
fun LueckentextItem.toQuizItem(): com.example.domain.model.C1QuizItem =
    com.example.domain.model.C1QuizItem(
        id = "lesen-teil1-$id",
        pillar = com.example.domain.model.C1Pillar.NOMINALISIERUNG,
        difficulty = 3,
        archetype = com.example.domain.model.ErrorArchetype.CASE_GOVERNMENT,
        promptDe = sentence,
        contextSnippet = "",
        options = options,
        correctIndex = correctIndex,
        visualDiagram = com.example.domain.model.VisualDiagramType.NOMINAL_TRANSFORM_FLOW,
        explanationDe = explanationDe,
        explanationEn = "",
        trapNote = testedFeature
    )

object LesenLueckentextLoader {
    private const val TAG = "LesenLueckentextLoader"
    const val GAP_MARKER = "___"

    fun load(context: Context? = null): List<LueckentextItem> {
        val name = "c1_lesen_lueckentext_bank.json"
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
            .onFailure { Log.w(TAG, "Lückentext bank unreadable, serving empty list: ${it.message}", it) }
            .getOrDefault(emptyList())
    }

    fun parse(root: JSONObject): List<LueckentextItem> {
        val items = root.optJSONArray("items") ?: return emptyList()
        val seenIds = mutableSetOf<String>()
        return (0 until items.length()).mapNotNull { i ->
            runCatching {
                val e = items.getJSONObject(i)
                val id = e.getString("id")
                if (!seenIds.add(id)) return@mapNotNull null
                val optionsJson = e.getJSONArray("options")
                val options = (0 until optionsJson.length()).map { optionsJson.getString(it) }
                require(options.size == 4) { "item $id needs exactly 4 options" }
                val correctIndex = e.getInt("correctIndex")
                require(correctIndex in options.indices) { "item $id correctIndex out of range" }
                val sentence = e.getString("sentence")
                require(sentence.contains(GAP_MARKER)) { "item $id has no gap marker" }
                LueckentextItem(
                    id = id,
                    passageId = e.getString("passageId"),
                    domain = e.getString("domain"),
                    testedFeature = e.getString("testedFeature"),
                    sentence = sentence,
                    options = options,
                    correctIndex = correctIndex,
                    explanationDe = e.getString("explanationDe")
                )
            }.getOrNull()
        }
    }
}
