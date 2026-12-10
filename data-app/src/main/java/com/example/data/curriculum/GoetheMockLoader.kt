package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Goethe-Struktur Modelltest loader (4 Dec 2026, Instinct; UNCOMPILED until CI). Lane G mock 01 in
 * the real Goethe C1 layout: Lesen 3 Aufgaben (Lückentext 10, Zuordnung, MC-Lückentext 5), Schreiben
 * 2 Aufgaben, Sprechen 2 Teile, Hören 2 Aufgaben (c1_goethe_hoeren_mock_NN.json, loaded by [load]). Source texts are human Wikipedia excerpts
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
/** Standalone Schreiben Teil 2 (formelle Mitteilung mit 10 Lücken) for training outside a full mock (5 Dec 2026, Instinct). */
data class GoetheSchreiben2Training(val id: String, val topicDe: String, val task: GoetheSchreiben2)
data class GoetheSprechen1(
    val prepMinutes: Int, val formatDe: String, val prompts: List<GoetheSpeakingPrompt>, val authorship: String
)
/** One scripted partner turn for Sprechen Teil 2 (written by Instinct, not human-reviewed). */
data class GoetheSpeakingTurn(val n: Int, val moveDe: String, val partnerDe: String, val modelDe: String)
data class GoetheSprechen2Partner(val id: String, val topicDe: String, val task: GoetheSprechen2, val turns: List<GoetheSpeakingTurn>)
/** Standalone Sprechen Teil 1 (Vortrag) topic for training outside a full mock (9 Dec 2026, Instinct). */
data class GoetheSprechen1Vortrag(
    val id: String, val topicDe: String, val task: String, val formatDe: String, val prepMinutes: Int,
    val stimulusDe: String, val points: List<String>, val ideas: List<String>, val authorship: String,
    /** Optional full sample Vortrag (~200 words), present on a subset of topics. */
    val modelVortragDe: String? = null
)
/** Teil-1 Vortrag bank: shared Redemittel by phase plus the topic list. */
data class GoetheSprechen1VortragBank(val redemittel: Map<String, List<String>>, val topics: List<GoetheSprechen1Vortrag>)
data class GoetheSprechen2(
    val formatDe: String, val situationDe: String, val instructionDe: String, val options: List<String>,
    val contentPoints: List<String>, val authorship: String
)

data class GoetheHoerenPassage(
    val id: String, val article: String, val sourceUrl: String, val audioSourceUrl: String,
    /** Path under assets/hoeren_passages/. */
    val audioFile: String, val durationSec: Double, val textLicence: String, val audioLicence: String,
    val audioCheckDe: String, val transcriptDe: String, val noteDe: String
) {
    val attributionDe: String
        get() = "Wikipedia-Artikel \u201E$article\u201C ($textLicence), gesprochen von Freiwilligen, Aufnahme $audioLicence. Text: $sourceUrl, Audio: $audioSourceUrl."
}
data class GoetheNote(val n: Int, val promptDe: String, val answer: String)
data class GoetheHoerenMcItem(val n: Int, val questionDe: String, val options: Map<String, String>, val answer: String, val passageId: String)
data class GoetheHoerenNotes(
    val instructionDe: String, val minutes: Int, val passage: GoetheHoerenPassage, val items: List<GoetheNote>,
    val deviationDe: String, val authorship: String
)
data class GoetheHoerenMc(
    val instructionDe: String, val minutes: Int, val passages: List<GoetheHoerenPassage>, val items: List<GoetheHoerenMcItem>,
    val deviationDe: String, val authorship: String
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
    val sprechen2: GoetheSprechen2?,
    val hoerenNotes: GoetheHoerenNotes? = null,
    val hoerenMc: GoetheHoerenMc? = null
)

object GoetheMockLoader {
    private const val TAG = "GoetheMockLoader"
    const val LESEN_FILE = "c1_goethe_lesen_mock_01.json"
    const val LESEN_FILE_2 = "c1_goethe_lesen_mock_02.json"
    const val LESEN_FILE_3 = "c1_goethe_lesen_mock_03.json"
    /** Mocks 04 to 06: Lesen, Schreiben/Sprechen and Hören files. */
    val LESEN_FILES_456 = listOf("c1_goethe_lesen_mock_04.json", "c1_goethe_lesen_mock_05.json", "c1_goethe_lesen_mock_06.json")
    val SCHREIBEN_SPRECHEN_FILES_456 = listOf("c1_goethe_schreiben_sprechen_mock_04.json", "c1_goethe_schreiben_sprechen_mock_05.json", "c1_goethe_schreiben_sprechen_mock_06.json")
    val HOEREN_FILES_456 = listOf("c1_goethe_hoeren_mock_04.json", "c1_goethe_hoeren_mock_05.json", "c1_goethe_hoeren_mock_06.json")
    val HOEREN_FILES = listOf("c1_goethe_hoeren_mock_01.json", "c1_goethe_hoeren_mock_02.json", "c1_goethe_hoeren_mock_03.json")
    const val SCHREIBEN_SPRECHEN_FILE = "c1_goethe_schreiben_sprechen_mock_01.json"
    const val SCHREIBEN_SPRECHEN_FILE_2 = "c1_goethe_schreiben_sprechen_mock_02.json"
    const val SCHREIBEN_SPRECHEN_FILE_3 = "c1_goethe_schreiben_sprechen_mock_03.json"

    /** Normal form for gap answers: trimmed, single spaces. Spelling and case count. */
    fun normalise(s: String): String = s.trim().replace(Regex("\\s+"), " ")

    fun isCorrect(answer: String, accepted: List<String>): Boolean =
        normalise(answer).isNotEmpty() && accepted.any { normalise(it) == normalise(answer) }

    /**
     * The exam simulation's Hören paper from one Hören mock (5 Dec 2026, Instinct, UNCOMPILED until
     * CI): 2 Aufgaben, 25 items, bundled Spoken-Wikipedia audio. [slot] picks the mock (wraps over
     * all six files), so the caller can rotate recordings between runs. Null when the file is
     * missing or has neither task, so the exam falls back to no Hören section.
     */
    fun loadExamHoerenPaper(context: Context?, slot: Int): com.example.domain.engine.ExamSimulationEngine.ExamHoerenPaper? {
        if (context == null) return null
        val files = HOEREN_FILES + HOEREN_FILES_456
        val name = files[Math.floorMod(slot, files.size)]
        val json = runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$name unreadable: ${it.message}") }.getOrNull() ?: return null
        val mock = parse(null, null, json) ?: return null
        return toExamHoerenPaper(mock)
    }

    fun toExamHoerenPaper(mock: GoetheMock): com.example.domain.engine.ExamSimulationEngine.ExamHoerenPaper? {
        val notes = mock.hoerenNotes
        val mc = mock.hoerenMc
        if (notes == null && mc == null) return null
        fun passage(p: GoetheHoerenPassage) = com.example.domain.engine.ExamSimulationEngine.ExamHoerenPassage(
            id = p.id, titleDe = p.article, audioFile = p.audioFile, durationSec = p.durationSec,
            attributionDe = p.attributionDe, audioCheckDe = p.audioCheckDe, transcriptDe = p.transcriptDe
        )
        val mcItems = mc?.items.orEmpty().mapNotNull { item ->
            val keys = item.options.keys.sorted()
            val correct = keys.indexOf(item.answer)
            if (correct < 0) null else com.example.domain.engine.ExamSimulationEngine.ExamHoerenMcItem(
                id = "hoeren-mc-${item.n}", questionDe = item.questionDe,
                options = keys.map { item.options.getValue(it) }, correctIndex = correct, passageId = item.passageId
            )
        }
        return com.example.domain.engine.ExamSimulationEngine.ExamHoerenPaper(
            notesInstructionDe = notes?.instructionDe.orEmpty(),
            notesMinutes = notes?.minutes ?: 0,
            notesPassage = notes?.passage?.let(::passage),
            notes = notes?.items.orEmpty().map {
                com.example.domain.engine.ExamSimulationEngine.ExamHoerenNote(it.n, it.promptDe, it.answer)
            },
            mcInstructionDe = mc?.instructionDe.orEmpty(),
            mcMinutes = mc?.minutes ?: 0,
            mcPassages = mc?.passages.orEmpty().map(::passage),
            mcItems = mcItems,
            authorshipDe = listOfNotNull(notes?.authorship, mc?.authorship).distinct().joinToString(" ")
        )
    }

    /** Mocks 01 to 06 each have Lesen, Hören, Schreiben and Sprechen. */
    fun load(context: Context?): List<GoetheMock> {
        if (context == null) return emptyList()
        fun read(name: String) = runCatching { context.assets.open(name).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$name unreadable: ${it.message}") }.getOrNull()
        return listOfNotNull(
            parse(read(LESEN_FILE), read(SCHREIBEN_SPRECHEN_FILE), read(HOEREN_FILES[0])),
            parse(read(LESEN_FILE_2), read(SCHREIBEN_SPRECHEN_FILE_2), read(HOEREN_FILES[1])),
            parse(read(LESEN_FILE_3), read(SCHREIBEN_SPRECHEN_FILE_3), read(HOEREN_FILES[2]))
        ) + LESEN_FILES_456.indices.mapNotNull { parse(read(LESEN_FILES_456[it]), read(SCHREIBEN_SPRECHEN_FILES_456[it]), read(HOEREN_FILES_456[it])) }
    }

    fun parse(lesenJson: String?, schreibenSprechenJson: String?, hoerenJson: String? = null): GoetheMock? {
        val lesen = lesenJson?.let { runCatching { JSONObject(it) }.getOrNull() }
        val ss = schreibenSprechenJson?.let { runCatching { JSONObject(it) }.getOrNull() }
        val hoeren = hoerenJson?.let { runCatching { JSONObject(it) }.getOrNull() }
        if (lesen == null && ss == null && hoeren == null) return null
        fun part(root: JSONObject?, name: String): JSONObject? {
            val arr = root?.optJSONArray("tasks") ?: return null
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.firstOrNull { it.optString("task") == name }
        }
        fun <T> safe(name: String, block: () -> T?): T? =
            runCatching(block).onFailure { Log.w(TAG, "Skipping $name: ${it.message}") }.getOrNull()
        return GoetheMock(
            id = lesen?.optString("id").orEmpty().ifBlank { ss?.optString("id").orEmpty() }.ifBlank { hoeren?.optString("id").orEmpty() },
            structureNoteDe = lesen?.optString("structure_note").orEmpty(),
            lesen1 = safe("Lesen 1") { part(lesen, "Lesen Aufgabe 1")?.let(::lesen1) },
            lesen2 = safe("Lesen 2") { part(lesen, "Lesen Aufgabe 2")?.let(::lesen2) },
            lesen3 = safe("Lesen 3") { part(lesen, "Lesen Aufgabe 3")?.let(::lesen3) },
            schreiben1 = safe("Schreiben 1") { part(ss, "Schreiben Aufgabe 1")?.let(::schreiben1) },
            schreiben2 = safe("Schreiben 2") { part(ss, "Schreiben Aufgabe 2")?.let(::schreiben2) },
            sprechen1 = safe("Sprechen 1") { part(ss, "Sprechen Aufgabe 1")?.let(::sprechen1) },
            sprechen2 = safe("Sprechen 2") { part(ss, "Sprechen Aufgabe 2")?.let(::sprechen2) },
            hoerenNotes = safe("Hören 1") { part(hoeren, "Hören Aufgabe 1")?.let(::hoerenNotes) },
            hoerenMc = safe("Hören 2") { part(hoeren, "Hören Aufgabe 2")?.let(::hoerenMc) }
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

    const val SCHREIBEN2_TRAINING_FILE = "c1_schreiben_teil2_training.json"

    /** Standalone Teil-2 gap-fill tasks; a malformed task is skipped, not the whole file. */
    fun parseSchreiben2Training(json: String?): List<GoetheSchreiben2Training> {
        val arr = json?.let { runCatching { JSONObject(it).optJSONArray("tasks") }.getOrNull() } ?: return emptyList()
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val id = o.getString("id")
                if (!seen.add(id)) return@runCatching null
                GoetheSchreiben2Training(id, o.optString("topicDe"), schreiben2(o))
            }.onFailure { runCatching { Log.w(TAG, "Skipping Schreiben-2 training task $i: ${it.message}") } }.getOrNull()
        }
    }

    fun loadSchreiben2Training(context: Context?): List<GoetheSchreiben2Training> {
        if (context == null) return emptyList()
        val text = runCatching { context.assets.open(SCHREIBEN2_TRAINING_FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$SCHREIBEN2_TRAINING_FILE unreadable: ${it.message}") }.getOrNull()
        return parseSchreiben2Training(text)
    }

    const val SPRECHEN2_PARTNER_FILE = "c1_sprechen_teil2_partner.json"

    fun parseSprechen2Partner(json: String?): List<GoetheSprechen2Partner> {
        val arr = json?.let { runCatching { JSONObject(it).optJSONArray("tasks") }.getOrNull() } ?: return emptyList()
        val seen = mutableSetOf<String>()
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val id = o.getString("id")
                if (!seen.add(id)) return@runCatching null
                val ta = o.getJSONArray("turns")
                val turns = (0 until ta.length()).map { j ->
                    val t = ta.getJSONObject(j)
                    GoetheSpeakingTurn(t.getInt("n"), t.getString("move"), t.getString("partner"), t.getString("model"))
                }
                require(turns.isNotEmpty()) { "no turns" }
                GoetheSprechen2Partner(id, o.optString("topicDe"), sprechen2(o), turns)
            }.onFailure { runCatching { Log.w(TAG, "Skipping Sprechen-2 partner task $i: ${it.message}") } }.getOrNull()
        }
    }

    /** Shared discussion Redemittel for Teil 2, keyed by move (position, widerspruch, vergleich, rueckfrage, teilzustimmung, entscheidung). */
    fun parseSprechen2Redemittel(json: String?): Map<String, List<String>> {
        val rm = json?.let { runCatching { JSONObject(it).optJSONObject("redemittel") }.getOrNull() } ?: return emptyMap()
        return rm.keys().asSequence().associateWith { k -> strings(rm.optJSONArray(k)) }
    }

    fun loadSprechen2Redemittel(context: Context?): Map<String, List<String>> {
        if (context == null) return emptyMap()
        val text = runCatching { context.assets.open(SPRECHEN2_PARTNER_FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$SPRECHEN2_PARTNER_FILE unreadable: ${it.message}") }.getOrNull()
        return parseSprechen2Redemittel(text)
    }

    /** Colloquial (du among friends) variants of the same six moves, key redemittelUmgangssprache. */
    fun parseSprechen2RedemittelUmgang(json: String?): Map<String, List<String>> {
        val rm = json?.let { runCatching { JSONObject(it).optJSONObject("redemittelUmgangssprache") }.getOrNull() } ?: return emptyMap()
        return rm.keys().asSequence().associateWith { k -> strings(rm.optJSONArray(k)) }
    }

    fun loadSprechen2RedemittelUmgang(context: Context?): Map<String, List<String>> {
        if (context == null) return emptyMap()
        val text = runCatching { context.assets.open(SPRECHEN2_PARTNER_FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$SPRECHEN2_PARTNER_FILE unreadable: ${it.message}") }.getOrNull()
        return parseSprechen2RedemittelUmgang(text)
    }

    fun loadSprechen2Partner(context: Context?): List<GoetheSprechen2Partner> {
        if (context == null) return emptyList()
        val text = runCatching { context.assets.open(SPRECHEN2_PARTNER_FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$SPRECHEN2_PARTNER_FILE unreadable: ${it.message}") }.getOrNull()
        return parseSprechen2Partner(text)
    }

    const val SPRECHEN1_VORTRAG_FILE = "c1_sprechen_teil1_vortrag.json"

    /** Standalone Teil-1 Vortrag bank; a malformed topic is skipped, not the whole file. */
    fun parseSprechen1Vortrag(json: String?): GoetheSprechen1VortragBank {
        val root = json?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return GoetheSprechen1VortragBank(emptyMap(), emptyList())
        val redemittel = root.optJSONObject("redemittel")?.let { rm ->
            rm.keys().asSequence().associateWith { k -> strings(rm.optJSONArray(k)) }
        } ?: emptyMap()
        val arr = root.optJSONArray("topics") ?: return GoetheSprechen1VortragBank(redemittel, emptyList())
        val seen = mutableSetOf<String>()
        val topics = (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val id = o.getString("id")
                if (!seen.add(id)) return@runCatching null
                val points = strings(o.getJSONArray("points"))
                val ideas = strings(o.getJSONArray("ideas"))
                require(points.isNotEmpty() && ideas.isNotEmpty()) { "no points/ideas" }
                GoetheSprechen1Vortrag(
                    id, o.getString("topicDe"), o.optString("task"), o.optString("format"),
                    o.optInt("prep_min", 15), o.getString("stimulus"), points, ideas, o.optString("authorship"),
                    o.optString("modelVortragDe").takeIf { it.isNotBlank() }
                )
            }.onFailure { runCatching { Log.w(TAG, "Skipping Sprechen-1 Vortrag topic $i: ${it.message}") } }.getOrNull()
        }
        return GoetheSprechen1VortragBank(redemittel, topics)
    }

    fun loadSprechen1Vortrag(context: Context?): GoetheSprechen1VortragBank {
        if (context == null) return GoetheSprechen1VortragBank(emptyMap(), emptyList())
        val text = runCatching { context.assets.open(SPRECHEN1_VORTRAG_FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$SPRECHEN1_VORTRAG_FILE unreadable: ${it.message}") }.getOrNull()
        return parseSprechen1Vortrag(text)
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

    private fun hoerenPassage(o: JSONObject): GoetheHoerenPassage {
        val src = o.getString("source")
        val audioSrc = o.getString("audio_source")
        require(src.startsWith("https://") && audioSrc.startsWith("https://")) { "urls must be https" }
        val tl = o.getString("text_licence")
        val al = o.getString("audio_licence")
        require(tl.isNotBlank() && al.isNotBlank()) { "licence missing" }
        return GoetheHoerenPassage(
            o.getString("passage_id"), o.getString("article"), src, audioSrc, o.getString("audio_file_in_lane_S_bundle"),
            o.optDouble("duration_sec", 0.0), tl, al, o.optString("audio_check"), o.getString("transcript_de"), o.optString("note")
        )
    }

    private fun hoerenNotes(o: JSONObject): GoetheHoerenNotes {
        val items = o.getJSONArray("items")
        return GoetheHoerenNotes(
            o.getString("instruction"), o.optInt("time_min"), hoerenPassage(o.getJSONObject("passage")),
            (0 until items.length()).map { items.getJSONObject(it) }.map { GoetheNote(it.getInt("n"), it.getString("note_prompt"), it.getString("answer")) },
            o.optString("deviation_from_exam"), o.optString("authorship")
        )
    }

    private fun hoerenMc(o: JSONObject): GoetheHoerenMc {
        val ps = o.getJSONArray("passages")
        val items = o.getJSONArray("items")
        return GoetheHoerenMc(
            o.getString("instruction"), o.optInt("time_min"),
            (0 until ps.length()).map { hoerenPassage(ps.getJSONObject(it)) },
            (0 until items.length()).map { items.getJSONObject(it) }.map {
                val opts = it.getJSONObject("options")
                GoetheHoerenMcItem(
                    it.getInt("n"), it.getString("question"),
                    opts.keys().asSequence().sorted().associateWith { k -> opts.getString(k) },
                    it.getString("answer"), it.getString("passage_id")
                )
            },
            o.optString("deviation_from_exam"), o.optString("authorship")
        )
    }
}
