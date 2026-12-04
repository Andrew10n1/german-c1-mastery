package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Goethe-Struktur Modelltest loader (4 Dec 2026, Instinct; UNCOMPILED until CI). Lane G mock 01 in
 * the real Goethe C1 layout: Lesen 3 Aufgaben (Lückentext 10, Zuordnung, MC-Lückentext 5), Schreiben
 * 2 Aufgaben, Sprechen 2 Teile. Hören has no file yet. Source texts are human Wikipedia excerpts
 * (CC BY-SA 4.0) and keep [GoetheSource] attribution; items, distractors, topics and letters are
 * written by Instinct and labelled "nicht von Menschen geprüft" ([authorship]). The old 4-part
 * ExamMockLoader stays as it is. A missing or broken file gives null for that part (logged).
 */
data class GoetheSource(
    val title: String,
    val url: String,
    val licence: String,
    val author: String,
    val processing: String
) {
    val attributionDe: String get() = "$title, $author, $licence, $url ($processing)"
}

data class GoetheGap(val n: Int, val gapDe: String, val answer: String)
data class GoetheMatchItem(val n: Int, val themeDe: String, val answers: Set<String>)
data class GoetheMcItem(val n: Int, val sentenceDe: String, val options: Map<String, String>, val answer: String)
data class GoetheLetterGap(val n: Int, val answers: List<String>)
data class GoetheWritingTopic(
    val id: Int, val titleDe: String, val contextDe: String, val taskDe: String, val points: List<String>
)
data class GoetheSpeakingPrompt(val candidate: Int, val stimulusDe: String, val points: List<String>)

data class GoetheLesen1(
    val instructionDe: String, val minutes: Int, val source: GoetheSource, val textDe: String,
    val items: List<GoetheGap>, val authorship: String
)
data class GoetheLesen2(
    val instructionDe: String, val minutes: Int, val source: GoetheSource, val texts: Map<String, String>,
    val items: List<GoetheMatchItem>, val noteDe: String, val authorship: String
)
data class GoetheLesen3(
    val instructionDe: String, val minutes: Int, val source: GoetheSource, val textDe: String,
    val items: List<GoetheMcItem>, val authorship: String
)
data class GoetheSchreiben1(
    val minutes: Int, val minWords: Int, val instructionDe: String, val topics: List<GoetheWritingTopic>,
    val checklist: List<String>, val checklistNoteDe: String, val authorship: String
)
data class GoetheSchreiben2(
    val minutes: Int, val instructionDe: String, val letter1De: String, val letter2De: String,
    val exampleAnswer: String, val items: List<GoetheLetterGap>, val scoringNoteDe: String, val authorship: String
)
data class GoetheSprechen1(
    val prepMinutes: Int, val formatDe: String, val prompts: List<GoetheSpeakingPrompt>, val authorship: String
)
data class GoetheSprechen2(
    val formatDe: String, val situationDe: String, val instructionDe: String, val options: List<String>,
    val contentPoints: List<String>, val authorship: String
)

data class GoetheMock(
    val id: String,
    val structureNoteDe: String,
    val lesen1: GoetheLesen1?,
    val lesen2: GoetheLesen2?,
    val lesen3: GoetheLesen3?,
    val schreiben1: GoetheSchreiben1?,
    val schreiben2: GoetheSchreiben2?,
    val sprechen1: GoetheSprechen1?,
    val sprechen2: GoetheSprechen2?
)

object GoetheMockLoader {
    private const val TAG = "GoetheMockLoader"
    const val LESEN_FILE = "c1_goethe_lesen_mock_01.json"
    const val LESEN_FILE_2 = "c1_goethe_lesen_mock_02.json"
    const val LESEN_FILE_3 = "c1_goethe_lesen_mock_03.json"
    const val SCHREIBEN_SPRECHEN_FILE = "c1_goethe_schreiben_sprechen_mock_01.json"
    const val SCHREIBEN_SPRECHEN_FILE_2 = "c1_goethe_schreiben_sprechen_mock_02.json"
    const val SCHREIBEN_SPRECHEN_FILE_3 = "c1_goethe_schreiben_sprechen_mock_03.json"

    /** Normal form for gap answers: trimmed, single spaces. Spelling and case count. */
    fun normalise(s: String): String = s.trim().replace(Regex("\\s+"), " ")

    fun isCorrect(answer: String, accepted: List<String>): Boolean =
        normalise(answer).isNotEmpty() && accepted.any { normalise(it) == normalise(answer) }

    /** Mocks 01 to 03 each have Lesen, Schreiben and Sprechen. No Hören questions yet. */
    fun load(context: Context?): List<GoetheMock> {
        if (context == null) return emptyList()
        fun read(name: String) = runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$name unreadable: ${it.message}") }.getOrNull()
        return listOfNotNull(
            parse(read(LESEN_FILE), read(SCHREIBEN_SPRECHEN_FILE)),
            parse(read(LESEN_FILE_2), read(SCHREIBEN_SPRECHEN_FILE_2)),
            parse(read(LESEN_FILE_3), read(SCHREIBEN_SPRECHEN_FILE_3))
        )
    }

    fun parse(lesenJson: String?, schreibenSprechenJson: String?): GoetheMock? {
        val lesen = lesenJson?.let { runCatching { JSONObject(it) }.getOrNull() }
        val ss = schreibenSprechenJson?.let { runCatching { JSONObject(it) }.getOrNull() }
        if (lesen == null && ss == null) return null
        fun part(root: JSONObject?, name: String): JSONObject? {
            val arr = root?.optJSONArray("tasks") ?: return null
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.firstOrNull { it.optString("task") == name }
        }
        fun <T> safe(name: String, block: () -> T?): T? =
            runCatching(block).onFailure { Log.w(TAG, "Skipping $name: ${it.message}") }.getOrNull()
        return GoetheMock(
            id = lesen?.optString("id").orEmpty().ifBlank { ss?.optString("id").orEmpty() },
            structureNoteDe = lesen?.optString("structure_note").orEmpty(),
            lesen1 = safe("Lesen 1") { part(lesen, "Lesen Aufgabe 1")?.let(::lesen1) },
            lesen2 = safe("Lesen 2") { part(lesen, "Lesen Aufgabe 2")?.let(::lesen2) },
            lesen3 = safe("Lesen 3") { part(lesen, "Lesen Aufgabe 3")?.let(::lesen3) },
            schreiben1 = safe("Schreiben 1") { part(ss, "Schreiben Aufgabe 1")?.let(::schreiben1) },
            schreiben2 = safe("Schreiben 2") { part(ss, "Schreiben Aufgabe 2")?.let(::schreiben2) },
            sprechen1 = safe("Sprechen 1") { part(ss, "Sprechen Aufgabe 1")?.let(::sprechen1) },
            sprechen2 = safe("Sprechen 2") { part(ss, "Sprechen Aufgabe 2")?.let(::sprechen2) }
        )
    }

    private fun strings(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.getString(it) }

    private fun source(o: JSONObject): GoetheSource {
        val s = o.getJSONObject("source_text")
        val url = s.getString("source_url")
        require(url.startsWith("https://")) { "source_url must be https" }
        val licence = s.getString("licence")
        require(licence.isNotBlank()) { "licence missing" }
        return GoetheSource(s.getString("title"), url, licence, s.getString("author"), s.optString("processing"))
    }

    private fun lesen1(o: JSONObject): GoetheLesen1 {
        val items = o.getJSONArray("items")
        return GoetheLesen1(
            o.getString("instruction"), o.optInt("time_min"), source(o), o.getString("text"),
            (0 until items.length()).map { items.getJSONObject(it) }
                .map { GoetheGap(it.getInt("n"), it.getString("gap"), it.getString("answer")) },
            o.optString("authorship")
        )
    }

    private fun lesen2(o: JSONObject): GoetheLesen2 {
        val texts = o.getJSONObject("texts")
        val items = o.getJSONArray("items")
        return GoetheLesen2(
            o.getString("instruction"), o.optInt("time_min"), source(o),
            texts.keys().asSequence().sorted().associateWith { texts.getString(it) },
            (0 until items.length()).map { items.getJSONObject(it) }
                .map { GoetheMatchItem(it.getInt("n"), it.getString("theme"), strings(it.getJSONArray("answer")).toSet()) },
            o.optString("note"), o.optString("authorship")
        )
    }

    private fun lesen3(o: JSONObject): GoetheLesen3 {
        val items = o.getJSONArray("items")
        return GoetheLesen3(
            o.getString("instruction"), o.optInt("time_min"), source(o), o.getString("text"),
            (0 until items.length()).map { items.getJSONObject(it) }.map {
                val opts = it.getJSONObject("options")
                GoetheMcItem(
                    it.getInt("n"), it.getString("sentence"),
                    opts.keys().asSequence().sorted().associateWith { k -> opts.getString(k) },
                    it.getString("answer")
                )
            },
            o.optString("authorship")
        )
    }

    private fun schreiben1(o: JSONObject): GoetheSchreiben1 {
        val topics = o.getJSONArray("topics")
        return GoetheSchreiben1(
            o.optInt("time_min"), o.optInt("min_words", 200), o.getString("instruction"),
            (0 until topics.length()).map { topics.getJSONObject(it) }.map {
                GoetheWritingTopic(it.getInt("id"), it.getString("title"), it.getString("context"), it.getString("task"), strings(it.getJSONArray("leitpunkte")))
            },
            strings(o.optJSONArray("checklist_for_self_assessment")), o.optString("checklist_note"), o.optString("authorship")
        )
    }

    private fun schreiben2(o: JSONObject): GoetheSchreiben2 {
        val items = o.getJSONArray("items")
        return GoetheSchreiben2(
            o.optInt("time_min"), o.getString("instruction"), o.getString("letter_1"), o.getString("letter_2"),
            o.optJSONObject("example")?.optString("answer").orEmpty(),
            (0 until items.length()).map { items.getJSONObject(it) }.map { GoetheLetterGap(it.getInt("n"), strings(it.getJSONArray("answer"))) },
            o.optString("scoring_note"), o.optString("authorship")
        )
    }

    private fun sprechen1(o: JSONObject): GoetheSprechen1 {
        val prompts = o.getJSONArray("prompts")
        return GoetheSprechen1(
            o.optInt("prep_min"), o.optString("format"),
            (0 until prompts.length()).map { prompts.getJSONObject(it) }
                .map { GoetheSpeakingPrompt(it.getInt("candidate"), it.getString("stimulus"), strings(it.getJSONArray("points"))) },
            o.optString("authorship")
        )
    }

    private fun sprechen2(o: JSONObject) = GoetheSprechen2(
        o.optString("format"), o.getString("situation"), o.getString("instruction"),
        strings(o.getJSONArray("options")), strings(o.getJSONArray("content_points")), o.optString("authorship")
    )
}
