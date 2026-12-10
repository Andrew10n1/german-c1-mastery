package com.example.data.curriculum

import com.example.domain.engine.PlacementDictation
import com.example.domain.engine.PlacementEngine
import org.json.JSONObject

/**
 * Turns the real-source Lesen and Hören placement banks (c1_placement_lesen_proto.json, c1_placement_hoeren_proto.json) into
 * [PlacementEngine.PlacementItem]s for the adaptive placement (10 Dec 2026). Pure org.json, no Android types, so it is
 * unit-testable on the JVM. The files are read as they are; nothing is rewritten, so items added to them later load
 * automatically.
 *
 * Difficulty on the shared theta scale (the practice engine's tier betas are -1.15 / -0.25 / 0.60 / 1.40). These are
 * UNCALIBRATED priors derived from the files' own heuristics, like the grammar tiers; every answer goes to the response
 * log so they can be fitted against real answers later:
 *  - Lesen: b = -0.1 + 0.28 x (difficultyScore - 7.5), clamped to [-0.8, 1.4]. difficultyScore is the file's word and
 *    sentence length score. a = 0.9, c = 1 / number of options (5 options -> 0.2).
 *  - Hören: b = -0.7 + 0.2 x (wordCount - 9) + 0.3 x (words per second - 3), clamped to [-1.0, 0.8]. a = 0.8. c = 0.03,
 *    because a typed sentence cannot be guessed.
 * One question per gap or text. Gaps of one reading text share a testlet id, so the CAT asks only one of them.
 */
object PlacementSkillBanks {

    fun lesenBeta(difficultyScore: Double): Double = (-0.1 + 0.28 * (difficultyScore - 7.5)).coerceIn(-0.8, 1.4)

    fun hoerenBeta(wordCount: Int, wordsPerSecond: Double): Double =
        (-0.7 + 0.2 * (wordCount - 9) + 0.3 * (wordsPerSecond - 3.0)).coerceIn(-1.0, 0.8)

    private const val AUDIO_DIR = "placement_hoeren/dictation_audio/"

    fun parseLesen(root: JSONObject, warn: (String) -> Unit = {}): List<PlacementEngine.PlacementItem> {
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<PlacementEngine.PlacementItem>()
        for (i in 0 until items.length()) {
            val entry = items.optJSONObject(i) ?: continue
            val task = entry.optJSONObject("task") ?: continue
            val taskId = task.optString("id")
            runCatching {
                require(task.optString("skill") == "LESEN") { "not a LESEN task" }
                val pool = task.getJSONArray("pool").let { a -> (0 until a.length()).map { a.getString(it) } }
                require(pool.size >= 3 && pool.distinct().size == pool.size) { "pool must have 3+ distinct options" }
                val passage = task.getString("passageDe").also { require(it.isNotBlank()) { "empty passage" } }
                val score = entry.optDouble("difficultyScore", Double.NaN)
                require(!score.isNaN()) { "no difficultyScore" }
                val isGap = task.optString("format") == "SATZERGAENZUNG"
                val src = task.optJSONObject("source")
                val title = src?.optString("sourceName").orEmpty().ifBlank { "Wikipedia (de)" } + ": " +
                    src?.optString("sourceTitle").orEmpty().ifBlank { task.optString("titleDe") }
                val licence = src?.optString("textLicense").orEmpty().replace("-", " ").ifBlank { "CC BY SA 4.0" }
                val qs = task.getJSONArray("questions")
                for (q in 0 until qs.length()) {
                    val question = qs.getJSONObject(q)
                    val qid = question.getString("id")
                    val correct = question.getInt("correctIndex")
                    require(correct in pool.indices) { "$qid correctIndex out of range" }
                    require(qid.none { it == ';' || it == ',' || it == ':' || it.isWhitespace() }) { "$qid has a reserved character" }
                    val stem = question.getString("stemDe") // "Lücke 2" or "Text B"
                    out += PlacementEngine.PlacementItem(
                        id = qid,
                        pillar = PlacementEngine.NON_GRAMMAR_PILLAR,
                        difficultyTier = 3,
                        promptDe = if (isGap) "Welcher Satz passt in $stem?" else "Welche Überschrift passt zu $stem?",
                        options = pool,
                        correctIndex = correct,
                        explanationDe = question.optString("explanationDe"),
                        instructionDe = task.optString("instructionDe").takeIf { it.isNotBlank() },
                        modelDrafted = false,
                        sourceLabel = "$title ($licence)",
                        sourceUrl = src?.optString("sourceUrl")?.takeIf { it.startsWith("https://") },
                        betaOverride = lesenBeta(score).toFloat(),
                        discriminationOverride = 0.9f,
                        guessingOverride = (1.0 / pool.size).toFloat(),
                        skill = PlacementEngine.PlacementSkill.LESEN,
                        passageDe = passage,
                        testletId = taskId
                    )
                }
            }.onFailure { warn("Skipping Lesen placement task '$taskId': ${it.message}") }
        }
        return out.distinctBy { it.id }
    }

    fun parseHoeren(root: JSONObject, warn: (String) -> Unit = {}): List<PlacementEngine.PlacementItem> {
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<PlacementEngine.PlacementItem>()
        for (i in 0 until items.length()) {
            val e = items.optJSONObject(i) ?: continue
            val id = e.optString("id")
            runCatching {
                require(e.optString("skill") == "HOEREN" && e.optString("format") == "DIKTAT") { "not a HOEREN dictation" }
                require(id.isNotBlank() && id.none { it == ';' || it == ',' || it == ':' || it.isWhitespace() }) { "bad id" }
                val audio = e.getString("audioFile").also { require(it.isNotBlank() && '/' !in it) { "bad audioFile" } }
                val reference = e.getString("referenceTextDe").also { require(PlacementDictation.words(it).size >= 4) { "reference too short" } }
                val wordCount = e.optInt("wordCount", PlacementDictation.words(reference).size)
                val wps = e.optJSONObject("screening")?.optDouble("wordsPerSecond", 3.0)?.takeIf { !it.isNaN() } ?: 3.0
                val src = e.optJSONObject("source")
                val label = src?.let {
                    "Tatoeba, Satz ${it.optString("sentenceId")} (${it.optString("textLicense").replace("-", " ")}), " +
                        "Audio von ${it.optString("speaker")} (${it.optString("audioLicense").replace("-", " ")})"
                }
                out += PlacementEngine.PlacementItem(
                    id = id,
                    pillar = PlacementEngine.NON_GRAMMAR_PILLAR,
                    difficultyTier = 2,
                    promptDe = "Hören Sie den Satz und schreiben Sie ihn auf.",
                    options = PlacementDictation.OPTIONS,
                    correctIndex = PlacementDictation.RIGHT,
                    explanationDe = "Gesprochen wurde: „$reference“",
                    instructionDe = "Sie können die Aufnahme beliebig oft abspielen. Auf Rechtschreibung kommt es nicht an, nur auf die Wörter.",
                    modelDrafted = false,
                    sourceLabel = label,
                    sourceUrl = src?.optString("sentenceUrl")?.takeIf { it.startsWith("https://") },
                    betaOverride = hoerenBeta(wordCount, wps).toFloat(),
                    discriminationOverride = 0.8f,
                    guessingOverride = 0.03f,
                    skill = PlacementEngine.PlacementSkill.HOEREN,
                    audioAsset = AUDIO_DIR + audio,
                    referenceTextDe = reference
                )
            }.onFailure { warn("Skipping Hören placement item '$id': ${it.message}") }
        }
        return out.distinctBy { it.id }
    }
}
