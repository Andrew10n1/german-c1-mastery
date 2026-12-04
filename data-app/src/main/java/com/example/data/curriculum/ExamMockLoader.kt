package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Modelltest loader (4 Dec 2026, Instinct). UNCOMPILED at app level until CI says otherwise.
 *
 * A mock is a fixed Goethe-C1-format test: Lesen (4 Teile), Hören (4 Teile), Schreiben (2 Aufgaben),
 * Sprechen (2 Teile). Lesen and Hören parts become [ExamTask]s so the Prüfungstraining player
 * renders and scores them. Hören Teil 3 is split into one task per Abschnitt (each is heard once).
 * [ExamTask.maxPlays] carries the exam rule (einmal / zweimal) for the Prüfungsmodus.
 * Texts are self-written, machine-written, pending human German review. Per the 4 Dec 2026 owner
 * directive the machine-written JSON assets are NOT committed; human free-licence replacements carry
 * per-part "licence" and "sourceUrl" attribution, parsed into the tasks below.
 *
 * One bad part is skipped (logged); a missing file is an empty list.
 */
data class ExamWritingTask(
    val teil: Int,
    val typeDe: String,
    val minutes: Int,
    val words: Int,
    val taskDe: String,
    val criteriaDe: String,
    val modelDe: String?,
    /** Attribution for human free-licence sources; null while texts are unreplaced. */
    val licence: String? = null,
    val sourceUrl: String? = null
)

data class ExamSpeakingTask(
    val teil: Int,
    val typeDe: String,
    val minutes: Int,
    val prepMinutes: Int?,
    val taskDe: String,
    val noteDe: String,
    val modelDe: String?,
    /** Attribution for human free-licence sources; null while texts are unreplaced. */
    val licence: String? = null,
    val sourceUrl: String? = null
)

data class ExamMock(
    val id: String,
    val titleDe: String,
    val lesen: List<ExamTask>,
    val hoeren: List<ExamTask>,
    val schreiben: List<ExamWritingTask>,
    val sprechen: List<ExamSpeakingTask>
) {
    val lesenItemCount: Int get() = lesen.sumOf { it.questions.size }
    val hoerenItemCount: Int get() = hoeren.sumOf { it.questions.size }
}

object ExamMockLoader {
    private const val TAG = "ExamMockLoader"
    const val MOCKS_FILE = "c1_exam_mocks.json"
    const val ANSWERS_FILE = "c1_exam_model_answers.json"

    /** Exam time budgets in minutes (Goethe C1 Modul structure, shown only in Prüfungsmodus). */
    const val LESEN_MINUTES = 65
    const val HOEREN_MINUTES = 40

    fun load(context: Context?): List<ExamMock> {
        if (context == null) return emptyList()
        val mocks = readJson(context, MOCKS_FILE) ?: return emptyList()
        return parse(mocks, readJson(context, ANSWERS_FILE))
    }

    private fun readJson(context: Context, name: String): JSONObject? =
        runCatching { JSONObject(context.assets.open(name).bufferedReader().use { it.readText() }) }
            .onFailure { Log.w(TAG, "$name unreadable: ${it.message}") }
            .getOrNull()

    fun parse(root: JSONObject, answers: JSONObject?): List<ExamMock> {
        val arr = root.optJSONArray("mocks") ?: return emptyList()
        val model = answers?.optJSONObject("modelAnswers")
        val seen = mutableSetOf<String>()
        val out = mutableListOf<ExamMock>()
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            runCatching {
                val id = m.getString("mockId")
                if (!seen.add(id)) return@runCatching
                out += parseMock(id, m, model?.optJSONObject(id))
            }.onFailure { Log.w(TAG, "Skipping mock #$i: ${it.message}") }
        }
        return out
    }

    private fun parseMock(id: String, m: JSONObject, model: JSONObject?): ExamMock {
        val short = id.removePrefix("goethe_c1_mock_").trimStart('0').ifEmpty { "0" }
        val lesen = m.getJSONObject("lesen")
        val hoeren = m.getJSONObject("hoeren")
        val schreiben = m.getJSONObject("schreiben")
        val sprechen = m.getJSONObject("sprechen")
        return ExamMock(
            id = id,
            titleDe = "Modelltest $short",
            lesen = parts("Lesen $id") { lesenTasks(id, lesen) },
            hoeren = parts("Hören $id") { hoerenTasks(id, hoeren) },
            schreiben = listOf(1, 2).mapNotNull { t ->
                runCatching {
                    val s = schreiben.getJSONObject("teil$t")
                    ExamWritingTask(
                        teil = t, typeDe = s.getString("typ"), minutes = s.getInt("zeitMin"), words = s.getInt("woerter"),
                        taskDe = s.getString("aufgabeDe"), criteriaDe = s.getString("bewertungDe"),
                        modelDe = model?.optJSONObject("schreiben")?.optJSONObject("teil$t")?.optString("modell")?.takeIf { it.isNotBlank() },
                        licence = licenceOf(s), sourceUrl = sourceUrlOf(s)
                    )
                }.onFailure { Log.w(TAG, "$id Schreiben Teil $t skipped: ${it.message}") }.getOrNull()
            },
            sprechen = sprechenTasks(id, sprechen, model?.optJSONObject("sprechen"))
        )
    }

    private fun parts(label: String, block: () -> List<ExamTask>): List<ExamTask> =
        runCatching(block).onFailure { Log.w(TAG, "$label skipped: ${it.message}") }.getOrDefault(emptyList())

    private fun letterIndex(letter: String): Int = letter.trim().uppercase()[0] - 'A'

    private fun strings(a: JSONArray): List<String> = (0 until a.length()).map(a::getString)

    /** Per-part attribution for human free-licence sources; blank counts as absent. */
    private fun licenceOf(o: JSONObject): String? = o.optString("licence").ifBlank { null }
    private fun sourceUrlOf(o: JSONObject): String? = o.optString("sourceUrl").ifBlank { null }

    private fun choiceQuestions(taskId: String, items: JSONArray, stem: (JSONObject) -> String): List<ExamQuestion> =
        (0 until items.length()).map { i ->
            val it = items.getJSONObject(i)
            val options = strings(it.getJSONArray("options"))
            val answer = it.getInt("correctIndex")
            require(options.size >= 2 && answer in options.indices) { "bad item ${it.optInt("nr")}" }
            ExamQuestion("${taskId}_q${it.getInt("nr")}", stem(it), options, answer, it.optString("explanationDe"))
        }

    private fun letterQuestions(taskId: String, items: JSONArray, optionCount: Int, stem: (JSONObject) -> String, what: String): List<ExamQuestion> =
        (0 until items.length()).map { i ->
            val it = items.getJSONObject(i)
            val letter = it.getString("correct")
            val answer = letterIndex(letter)
            require(answer in 0 until optionCount) { "bad key ${it.optInt("nr")}" }
            ExamQuestion("${taskId}_q${it.getInt("nr")}", stem(it), emptyList(), answer, "Richtig ist $what ${letter.trim().uppercase()}.")
        }

    private fun withOptions(q: List<ExamQuestion>, options: List<String>) = q.map { it.copy(options = options) }

    private fun lesenTasks(id: String, l: JSONObject): List<ExamTask> {
        val out = mutableListOf<ExamTask>()
        val t1 = l.getJSONObject("teil1")
        out += ExamTask(
            "${id}_l1", ExamTaskSkill.LESEN, 1, ExamTaskFormat.MC, "Modelltest", t1.getString("titel"),
            t1.getString("aufgabeDe"), t1.getString("text"), null,
            choiceQuestions("${id}_l1", t1.getJSONArray("items")) { "Lücke ${it.getInt("nr")}" },
            licence = licenceOf(t1), sourceUrl = sourceUrlOf(t1)
        )
        val t2 = l.getJSONObject("teil2")
        out += ExamTask(
            "${id}_l2", ExamTaskSkill.LESEN, 2, ExamTaskFormat.MC, "Modelltest", t2.getString("titel"),
            t2.getString("aufgabeDe"), t2.getString("text"), null,
            choiceQuestions("${id}_l2", t2.getJSONArray("items")) { it.getString("frage") },
            licence = licenceOf(t2), sourceUrl = sourceUrlOf(t2)
        )
        val t3 = l.getJSONObject("teil3")
        val sentences = t3.getJSONObject("saetze").let { o -> o.keys().asSequence().sorted().map { o.getString(it) }.toList() }
        out += ExamTask(
            "${id}_l3", ExamTaskSkill.LESEN, 3, ExamTaskFormat.SATZERGAENZUNG, "Modelltest", t3.getString("titel"),
            t3.getString("aufgabeDe"), t3.getString("text"), null,
            withOptions(letterQuestions("${id}_l3", t3.getJSONArray("items"), sentences.size, { "Lücke ${it.getInt("nr")}" }, "Satz"), sentences),
            licence = licenceOf(t3), sourceUrl = sourceUrlOf(t3)
        )
        val t4 = l.getJSONObject("teil4")
        val posts = t4.getJSONObject("beitraege")
        val keys = posts.keys().asSequence().sorted().toList()
        val authors = keys.map { posts.getJSONObject(it).getString("autor") }
        val passage = keys.joinToString("\n\n") { k -> "$k  ${posts.getJSONObject(k).getString("autor")}\n${posts.getJSONObject(k).getString("text")}" }
        out += ExamTask(
            "${id}_l4", ExamTaskSkill.LESEN, 4, ExamTaskFormat.ZUORDNUNG, "Modelltest", t4.getString("titel"),
            t4.getString("aufgabeDe"), passage, null,
            withOptions(letterQuestions("${id}_l4", t4.getJSONArray("items"), authors.size, { it.getString("aussage") }, "Beitrag"), authors),
            licence = licenceOf(t4), sourceUrl = sourceUrlOf(t4)
        )
        return out
    }

    private fun playsFor(hoerenDe: String): Int = if (hoerenDe.contains("zweimal")) 2 else 1

    private fun hoerenTasks(id: String, h: JSONObject): List<ExamTask> {
        val out = mutableListOf<ExamTask>()
        val t1 = h.getJSONObject("teil1")
        val books = t1.getJSONObject("buecher").let { o -> o.keys().asSequence().sorted().map { o.getString(it) }.toList() }
        out += ExamTask(
            "${id}_h1", ExamTaskSkill.HOEREN, 1, ExamTaskFormat.ZUORDNUNG, "Modelltest", "Teil 1: Podcast",
            t1.getString("aufgabeDe"), null, t1.getString("transkript"),
            withOptions(letterQuestions("${id}_h1", t1.getJSONArray("items"), books.size, { it.getString("aussage") }, "Buch"), books),
            playsFor(t1.getString("hoerenDe")),
            licence = licenceOf(t1), sourceUrl = sourceUrlOf(t1)
        )
        val t2 = h.getJSONObject("teil2")
        out += ExamTask(
            "${id}_h2", ExamTaskSkill.HOEREN, 2, ExamTaskFormat.MC, "Modelltest", "Teil 2: Interview",
            t2.getString("aufgabeDe"), null, t2.getString("transkript"),
            choiceQuestions("${id}_h2", t2.getJSONArray("items")) { it.getString("frage") },
            playsFor(t2.getString("hoerenDe")),
            licence = licenceOf(t2), sourceUrl = sourceUrlOf(t2)
        )
        val t3 = h.getJSONObject("teil3")
        val sections = t3.getJSONArray("abschnitte")
        val all = choiceQuestions("${id}_h3", t3.getJSONArray("items")) { it.getString("frage") }
        val per = all.size / sections.length()
        require(sections.length() > 0 && per > 0 && all.size % sections.length() == 0) { "Teil 3 items do not split evenly" }
        for (s in 0 until sections.length()) {
            val sec = sections.getJSONObject(s)
            val n = sec.getInt("nr")
            out += ExamTask(
                "${id}_h3_$n", ExamTaskSkill.HOEREN, 3, ExamTaskFormat.MC, "Modelltest", "Teil 3: Abschnitt $n",
                t3.getString("aufgabeDe"), null, sec.getString("transkript"),
                all.subList(s * per, (s + 1) * per), playsFor(t3.getString("hoerenDe")),
                licence = licenceOf(t3), sourceUrl = sourceUrlOf(t3)
            )
        }
        val t4 = h.getJSONObject("teil4")
        out += ExamTask(
            "${id}_h4", ExamTaskSkill.HOEREN, 4, ExamTaskFormat.MC, "Modelltest", "Teil 4: Vortrag",
            t4.getString("aufgabeDe"), null, t4.getString("transkript"),
            choiceQuestions("${id}_h4", t4.getJSONArray("items")) { it.getString("frage") },
            playsFor(t4.getString("hoerenDe")),
            licence = licenceOf(t4), sourceUrl = sourceUrlOf(t4)
        )
        return out
    }

    private fun sprechenTasks(id: String, s: JSONObject, model: JSONObject?): List<ExamSpeakingTask> {
        val out = mutableListOf<ExamSpeakingTask>()
        runCatching {
            val t1 = s.getJSONObject("teil1")
            val themen = t1.getJSONArray("themen")
            val text = buildString {
                append("Wählen Sie ein Thema.")
                for (i in 0 until themen.length()) {
                    val th = themen.getJSONObject(i)
                    append("\n\nThema ${th.getInt("nr")}: ${th.getString("titel")}\n${th.getString("einleitung")}")
                    strings(th.getJSONArray("punkte")).forEach { append("\n• $it") }
                }
            }
            out += ExamSpeakingTask(
                1, t1.getString("typ"), t1.getInt("minuten"), t1.optInt("vorbereitungMin", 0).takeIf { it > 0 }, text,
                t1.optString("hinweisDe"), model?.optString("teil1_vortragSkizze")?.takeIf { it.isNotBlank() },
                licence = licenceOf(t1), sourceUrl = sourceUrlOf(t1)
            )
        }.onFailure { Log.w(TAG, "$id Sprechen Teil 1 skipped: ${it.message}") }
        runCatching {
            val t2 = s.getJSONObject("teil2")
            val text = "${t2.getString("aufgabeDe")}\n\n${t2.getString("positionA")}\n${t2.getString("positionB")}"
            out += ExamSpeakingTask(
                2, t2.getString("typ"), t2.getInt("minuten"), null, text,
                t2.optString("hinweisDe"), model?.optString("teil2_diskussionBeispiel")?.takeIf { it.isNotBlank() },
                licence = licenceOf(t2), sourceUrl = sourceUrlOf(t2)
            )
        }.onFailure { Log.w(TAG, "$id Sprechen Teil 2 skipped: ${it.message}") }
        return out
    }
}
