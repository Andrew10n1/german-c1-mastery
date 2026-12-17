package com.example.data.curriculum

import com.example.domain.engine.PlacementDictation
import com.example.domain.engine.PlacementEngine
import com.example.domain.engine.PlacementProduction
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
 *  - Schreiben/Sprechen (15 Dec 2026, guided production): b from the task's difficulty tier on the practice engine's
 *    anchors (tier 1..4 -> -1.15 / -0.25 / 0.60 / 1.40), a = 0.9, c = 0.03, because a produced answer cannot be
 *    guessed either. Sprechen read-aloud (VORLESEN) items instead reuse the Hören length heuristic without its
 *    tempo term: b = -0.7 + 0.2 x (wordCount - 9), clamped to [-1.0, 0.8].
 * One question per gap or text. Gaps of one reading text share a testlet id, so the CAT asks only one of them.
 */
object PlacementSkillBanks {

    fun lesenBeta(difficultyScore: Double): Double = (-0.1 + 0.28 * (difficultyScore - 7.5)).coerceIn(-0.8, 1.4)

    fun hoerenBeta(wordCount: Int, wordsPerSecond: Double): Double =
        (-0.7 + 0.2 * (wordCount - 9) + 0.3 * (wordsPerSecond - 3.0)).coerceIn(-1.0, 0.8)

    /** Practice-engine tier anchors (uncalibrated priors, offsets zero, same as [PlacementCat] derives them). */
    fun tierBeta(difficultyTier: Int): Double = when (difficultyTier.coerceIn(1, 4)) {
        1 -> -1.15
        2 -> -0.25
        3 -> 0.60
        else -> 1.40
    }

    /** Read-aloud length heuristic: the Hören one without the tempo term (the learner sets the pace). */
    fun vorlesenBeta(wordCount: Int): Double = (-0.7 + 0.2 * (wordCount - 9)).coerceIn(-1.0, 0.8)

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
                    instructionDe = "Sie können die Aufnahme wiederholen. Großschreibung und Satzzeichen zählen nicht.",
                    modelDrafted = false,
                    sourceLabel = label,
                    sourceUrl = src?.optString("sentenceUrl")?.takeIf { it.startsWith("https://") },
                    betaOverride = hoerenBeta(wordCount, wps).toFloat(),
                    discriminationOverride = 0.8f,
                    guessingOverride = 0.03f,
                    skill = PlacementEngine.PlacementSkill.HOEREN,
                    audioAsset = AUDIO_DIR + audio,
                    referenceTextDe = reference,
                    // This bank is script-screened only. Keep stable IDs for receipt lookup;
                    // the same audio stays available in “Diktat mit Aufnahmen”, not as CAT evidence.
                    excludeFromAssessment = true
                )
            }.onFailure { warn("Skipping Hören placement item '$id': ${it.message}") }
        }
        return out.distinctBy { it.id }
    }

    /**
     * Schreiben guided-production items (c1_placement_schreiben_proto.json, 15 Dec 2026). Each item gives a real
     * source sentence and asks for one short production (UMFORMUNG: rewrite with the target structure; PRODUKTION:
     * a guided free sentence). The typed answer is scored by [com.example.domain.engine.PlacementProduction]
     * against `acceptableAnswersDe`; `requiredWordsDe` pins the target form. Tasks and acceptable answers are
     * written by us, so every item is modelDrafted = true ("modellgeschätzt"); the source sentence keeps its
     * label and URL.
     */
    fun parseSchreiben(root: JSONObject, warn: (String) -> Unit = {}): List<PlacementEngine.PlacementItem> =
        parseProduction(root, PlacementEngine.PlacementSkill.SCHREIBEN, warn)

    /**
     * Sprechen items (c1_placement_sprechen_proto.json, 15 Dec 2026). VORLESEN: read one real sentence aloud, the
     * on-device transcript is scored against it ([PlacementProduction.chosenIndexReadAloud]). ANTWORT: answer a
     * short prompt aloud, scored like the Schreiben production. Sprechen needs a working speech recogniser; the
     * bank is dropped device-side when none exists, and the skill is then honestly not measured.
     */
    fun parseSprechen(root: JSONObject, warn: (String) -> Unit = {}): List<PlacementEngine.PlacementItem> =
        parseProduction(root, PlacementEngine.PlacementSkill.SPRECHEN, warn)

    private fun parseProduction(
        root: JSONObject,
        skill: PlacementEngine.PlacementSkill,
        warn: (String) -> Unit
    ): List<PlacementEngine.PlacementItem> {
        require(skill == PlacementEngine.PlacementSkill.SCHREIBEN || skill == PlacementEngine.PlacementSkill.SPRECHEN)
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<PlacementEngine.PlacementItem>()
        for (i in 0 until items.length()) {
            val e = items.optJSONObject(i) ?: continue
            val id = e.optString("id")
            runCatching {
                require(e.optString("skill") == skill.name) { "not a $skill item" }
                require(id.isNotBlank() && id.none { it == ';' || it == ',' || it == ':' || it.isWhitespace() }) { "bad id" }
                val format = e.getString("format")
                val tier = e.optInt("difficultyTier", 3).coerceIn(1, 4)
                val src = e.optJSONObject("source")
                val label = src?.let {
                    val name = it.optString("sourceName").ifBlank { "freie Quelle" }
                    val title = it.optString("sourceTitle").ifBlank { it.optString("sentenceId") }
                    val licence = it.optString("textLicense").replace("-", " ").ifBlank { return@let null }
                    "$name, $title ($licence)"
                }
                val url = src?.optString("sentenceUrl")?.takeIf { it.startsWith("https://") }
                    ?: src?.optString("sourceUrl")?.takeIf { it.startsWith("https://") }
                when (format) {
                    "VORLESEN" -> {
                        require(skill == PlacementEngine.PlacementSkill.SPRECHEN) { "VORLESEN is a Sprechen format" }
                        val reference = e.getString("referenceTextDe")
                            .also { require(PlacementDictation.words(it).size >= 4) { "reference too short" } }
                        out += PlacementEngine.PlacementItem(
                            id = id,
                            pillar = PlacementEngine.NON_GRAMMAR_PILLAR,
                            difficultyTier = tier,
                            promptDe = "Lesen Sie den Satz laut vor.",
                            options = PlacementProduction.OPTIONS,
                            correctIndex = PlacementProduction.RIGHT,
                            explanationDe = "Der Satz lautet: „$reference“",
                            instructionDe = e.optString("instructionDe").takeIf { it.isNotBlank() }
                                ?: "Sprechen Sie deutlich und in normalem Tempo. Die Erkennung läuft auf Ihrem Gerät.",
                            // Task and scoring key written by us on a real sentence (owner rule: labelled).
                            modelDrafted = true,
                            sourceLabel = label,
                            sourceUrl = url,
                            betaOverride = vorlesenBeta(PlacementDictation.words(reference).size).toFloat(),
                            discriminationOverride = 0.8f,
                            guessingOverride = 0.03f,
                            skill = skill,
                            // The sentence is the task itself: shown up front in the passage box (for HOEREN
                            // dictations referenceTextDe stays hidden until after answering).
                            passageDe = reference,
                            referenceTextDe = reference,
                            acceptableAnswersDe = listOf(reference)
                        )
                    }
                    "UMFORMUNG", "PRODUKTION", "ANTWORT" -> {
                        require(format != "UMFORMUNG" || skill == PlacementEngine.PlacementSkill.SCHREIBEN) {
                            "UMFORMUNG is a Schreiben format"
                        }
                        val answers = e.getJSONArray("acceptableAnswersDe")
                            .let { a -> (0 until a.length()).map { a.getString(it) } }
                            .filter { it.isNotBlank() }
                        require(answers.isNotEmpty()) { "no acceptable answers" }
                        answers.forEach { require(PlacementDictation.words(it).size >= PlacementProduction.MIN_RESPONSE_WORDS) { "answer too short" } }
                        val required = e.optJSONArray("requiredWordsDe")
                            ?.let { a -> (0 until a.length()).map { a.getString(it) } }
                            ?.filter { it.isNotBlank() } ?: emptyList()
                        required.forEach { req ->
                            require(answers.any { PlacementProduction.requiredPresent(listOf(req), it) }) {
                                "required word '$req' occurs in no acceptable answer"
                            }
                        }
                        val prompt = e.getString("promptDe").also { require(it.isNotBlank()) { "empty prompt" } }
                        val sourceSentence = e.optString("sourceSentenceDe").takeIf { it.isNotBlank() }
                        out += PlacementEngine.PlacementItem(
                            id = id,
                            pillar = PlacementEngine.NON_GRAMMAR_PILLAR,
                            difficultyTier = tier,
                            promptDe = prompt,
                            options = PlacementProduction.OPTIONS,
                            correctIndex = PlacementProduction.RIGHT,
                            explanationDe = e.optString("explanationDe").ifBlank {
                                "Mögliche Antwort: „${answers.first()}“"
                            },
                            instructionDe = e.optString("instructionDe").takeIf { it.isNotBlank() },
                            modelDrafted = true,
                            sourceLabel = label,
                            sourceUrl = url,
                            betaOverride = tierBeta(tier).toFloat(),
                            discriminationOverride = 0.9f,
                            guessingOverride = 0.03f,
                            skill = skill,
                            passageDe = sourceSentence,
                            referenceTextDe = null,
                            acceptableAnswersDe = answers,
                            requiredWordsDe = required
                        )
                    }
                    else -> throw IllegalArgumentException("unknown format '$format'")
                }
            }.onFailure { warn("Skipping $skill placement item '$id': ${it.message}") }
        }
        return out.distinctBy { it.id }
    }
}
