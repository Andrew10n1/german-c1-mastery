package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File
import kotlin.random.Random

/**
 * Lesen (Teile 2 to 4) exam-task bank (4 Dec 2026, Instinct).
 *
 * The Hören side of this loader is RETIRED (10 Dec 2026, owner directive): the self-written,
 * fictional TTS transcripts of c1_hoeren_clips_bank.json were removed because listening practice
 * must come from real audio. [loadHoeren] stays as a compatibility shim and serves an empty list
 * until the real-clip Hören bank lands; the file is gone.
 *
 * A Lesen task carries a reading passage (passageDe). Formats: MC, RICHTIG_FALSCH, SATZERGAENZUNG,
 * ZUORDNUNG. Simulation of the Goethe C1 formats, not original exam material.
 *
 * Loading mirrors LesenLueckentextLoader: one bad task never fails the bank, a missing
 * file serves an empty list, a duplicate task id keeps the first.
 */
enum class ExamTaskSkill { LESEN, HOEREN }
enum class ExamTaskFormat { MC, RICHTIG_FALSCH, SATZERGAENZUNG, ZUORDNUNG }

data class ExamQuestion(
    val id: String,
    val stemDe: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationDe: String
)

data class ExamTask(
    val id: String,
    val skill: ExamTaskSkill,
    val teil: Int,
    val format: ExamTaskFormat,
    val domain: String,
    val titleDe: String,
    val instructionDe: String,
    /** Lesen: the passage. For SATZERGAENZUNG it carries the gap markers [1], [2], ... */
    val passageDe: String?,
    /** Hören: the text the app speaks (self-written, fictional). */
    val transcriptDe: String?,
    val questions: List<ExamQuestion>,
    /** Hören in Prüfungsmodus: how often the text may be played (null = unlimited). Modelltest only. */
    val maxPlays: Int? = null,
    /** Attribution for human free-licence sources (4 Dec 2026, owner directive); null while texts are unreplaced. */
    val licence: String? = null,
    /** Attribution: where the human source text lives. */
    val sourceUrl: String? = null,
    /** Ready-made credit line of the human source (e.g. Wikipedia revision, authors, licence), shown with the task. */
    val attributionDe: String? = null
)

object ExamTaskBankLoader {
    private const val TAG = "ExamTaskBankLoader"
    const val LESEN_FILE = "c1_lesen_teile_bank.json"
    /** RETIRED 10 Dec 2026: the file no longer ships; [loadHoeren] serves an empty list. */
    const val HOEREN_FILE = "c1_hoeren_clips_bank.json"
    /** Human-sourced Lesen prototype sets (Wikipedia, CC BY-SA 4.0), loaded after the main bank. */
    val LESEN_EXTRA_FILES = listOf("c1_lesen_satzergaenzung_wikipedia_proto.json", "c1_lesen_zuordnung_wikipedia_proto.json", "c1_lesen_mc_wikipedia_proto.json")

    /** Options (MC) and pools (Satzergänzung, Zuordnung) are shuffled on load when [random] is given; richtig/falsch keeps its order. */
    fun loadLesen(context: Context? = null, random: Random? = Random.Default): List<ExamTask> =
        (listOf(LESEN_FILE) + LESEN_EXTRA_FILES).flatMap { load(it, ExamTaskSkill.LESEN, context, random) }
            .distinctBy { it.id }
    /** Empty since the self-written TTS bank was retired (10 Dec 2026); kept so callers compile. */
    fun loadHoeren(context: Context? = null, random: Random? = Random.Default): List<ExamTask> =
        load(HOEREN_FILE, ExamTaskSkill.HOEREN, context, random)

    private fun load(name: String, skill: ExamTaskSkill, context: Context?, random: Random?): List<ExamTask> {
        val raw = (if (context != null) {
            runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }.getOrNull()
        } else null) ?: listOf(
            File("app/src/main/assets/$name"),
            File("src/main/assets/$name")
        ).firstOrNull { it.isFile }?.readText()
        if (raw == null) {
            Log.w(TAG, "$name not found; serving empty list.")
            return emptyList()
        }
        return runCatching { parse(JSONObject(raw), skill, random) }
            .onFailure { Log.w(TAG, "$name unreadable, serving empty list: ${it.message}", it) }
            .getOrDefault(emptyList())
    }

    fun parse(root: JSONObject, skill: ExamTaskSkill, random: Random? = null): List<ExamTask> {
        val tasks = root.optJSONArray("tasks") ?: return emptyList()
        val seen = mutableSetOf<String>()
        return (0 until tasks.length()).mapNotNull { i ->
            runCatching { parseTask(tasks.getJSONObject(i), skill, seen, random) }.getOrNull()
        }
    }

    private fun parseTask(e: JSONObject, skill: ExamTaskSkill, seen: MutableSet<String>, random: Random?): ExamTask? {
        val id = e.getString("id")
        require(e.getString("skill") == skill.name) { "task $id has the wrong skill" }
        val format = ExamTaskFormat.valueOf(e.getString("format"))
        val passage = e.optString("passageDe").ifBlank { null }
        val transcript = e.optString("transcriptDe").ifBlank { null }
        when (skill) {
            ExamTaskSkill.LESEN -> require(passage != null) { "task $id needs passageDe" }
            ExamTaskSkill.HOEREN -> require(transcript != null) { "task $id needs transcriptDe" }
        }
        val pool = e.optJSONArray("pool")?.let { a -> (0 until a.length()).map { a.getString(it) } }
        val qs = e.getJSONArray("questions")
        require(qs.length() > 0) { "task $id has no questions" }
        val questions = (0 until qs.length()).map { j ->
            val q = qs.getJSONObject(j)
            val qid = q.getString("id")
            val own = q.optJSONArray("options")?.let { a -> (0 until a.length()).map { a.getString(it) } }
            val options = own ?: pool ?: error("question $qid has no options and the task has no pool")
            val correct = q.getInt("correctIndex")
            require(correct in options.indices) { "question $qid correctIndex out of range" }
            require(options.toSet().size == options.size) { "question $qid has duplicate options" }
            when (format) {
                ExamTaskFormat.MC -> require(options.size in 3..4) { "MC question $qid needs 3 or 4 options" }
                ExamTaskFormat.RICHTIG_FALSCH -> require(options.size == 2) { "question $qid needs 2 options" }
                ExamTaskFormat.SATZERGAENZUNG, ExamTaskFormat.ZUORDNUNG ->
                    require(pool != null && options.size > qs.length()) { "task $id pool must exceed the number of questions" }
            }
            ExamQuestion(qid, q.getString("stemDe"), options, correct, q.getString("explanationDe"))
        }
        if (format == ExamTaskFormat.SATZERGAENZUNG) {
            val text = passage ?: error("task $id needs passageDe")
            (1..questions.size).forEach { n -> require(text.contains("[$n]")) { "task $id passage lacks gap [$n]" } }
        }
        if (format == ExamTaskFormat.SATZERGAENZUNG || format == ExamTaskFormat.ZUORDNUNG) {
            require(questions.map { it.correctIndex }.toSet().size == questions.size) { "task $id reuses a pool entry" }
        }
        if (!seen.add(id)) return null
        val shuffled = if (random == null || format == ExamTaskFormat.RICHTIG_FALSCH) questions
        else shuffleQuestions(questions, format, random)
        return ExamTask(
            id, skill, e.getInt("teil"), format, e.getString("domain"), e.getString("titleDe"),
            e.getString("instructionDe"), passage, transcript, shuffled,
            licence = e.optString("licence").ifBlank { null } ?: e.optJSONObject("source")?.optString("textLicense")?.ifBlank { null },
            sourceUrl = e.optString("sourceUrl").ifBlank { null } ?: e.optJSONObject("source")?.optString("sourceUrl")?.ifBlank { null },
            attributionDe = e.optJSONObject("source")?.optString("attribution")?.ifBlank { null }
        )
    }

    /** Shuffles options and keeps correctIndex pointing at the same text. Pools share one order across the task. */
    private fun shuffleQuestions(qs: List<ExamQuestion>, format: ExamTaskFormat, random: Random): List<ExamQuestion> {
        if (format == ExamTaskFormat.MC) return qs.map { shuffleOne(it, random) }
        val order = qs.first().options.indices.shuffled(random)
        return qs.map { q ->
            q.copy(options = order.map { q.options[it] }, correctIndex = order.indexOf(q.correctIndex))
        }
    }

    private fun shuffleOne(q: ExamQuestion, random: Random): ExamQuestion {
        val order = q.options.indices.shuffled(random)
        return q.copy(options = order.map { q.options[it] }, correctIndex = order.indexOf(q.correctIndex))
    }
}
