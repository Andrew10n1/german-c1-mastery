package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.data.json.toStringList
import com.example.domain.model.C1SpeakingPromptSpec
import com.example.domain.model.C1AssessmentTask
import com.example.domain.model.C1OwnedDialogueBrief
import com.example.domain.model.PhoneticFocusWord
import com.example.domain.model.AssessmentPart
import com.example.domain.model.DialogueSpeakerSpec
import com.example.domain.model.AuditGapResolutionItem
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.C1ReadingPassage
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ContextTrack
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.GoetheExamModuleAudit
import com.example.domain.model.GoetheSpeakingScenario
import com.example.domain.model.ScenarioFormat
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.ScenarioFamily
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualSceneType
import com.example.domain.model.YearReleaseAuditReport
import com.example.domain.model.WritingPromptSpec
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

data class LoadedYearExpansion(
    val rawAuditReport: YearReleaseAuditReport,
    val extraFamilies: List<ScenarioFamily>,
    val extraExercises: List<PersonalizedExercise>,
    /**
     * Lane O's field-scenario overlays (c1_field_scenarios.json, 3 Dec 2026, Instinct).
     * Deliberately NOT part of [extraExercises]: these entries are lean (no audio spec,
     * comprehension tasks, register alternatives or speech reductions), so they must not
     * flow into the personalized library, whose content contract asserts those shapes.
     * Consumers (Tagesplan mix) merge them at read time via CurriculumGateway.getFieldExercises.
     */
    val fieldExercises: List<PersonalizedExercise>,
    val readingPassages: List<C1ReadingPassage>,
    val mediaMissions: List<MediaImmersionMission>,
    val authenticListeningMissions: List<AuthenticListeningMission>,
    val goetheSpeakingScenarios: List<GoetheSpeakingScenario>,
    val writingPrompts: List<WritingPromptSpec>,
    val extraVocabCards: List<C1VocabCard>,
    val extraQuizProbes: List<C1QuizItem>,
    val speakingPrompts: List<C1SpeakingPromptSpec>,
    val assessmentTasks: List<C1AssessmentTask>,
    val ownedDialogueBriefs: List<C1OwnedDialogueBrief>
)

object YearExpansionLoader {
    private const val TAG = "YearExpansionLoader"

    @Volatile
    private var cached: LoadedYearExpansion? = null

    fun load(context: Context? = null): LoadedYearExpansion {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            // D5 (29 Nov 2026): the expansion used to throw on any bad file
            // or entry and take everything down. Per-file and per-entry
            // fallbacks (see below) keep the good content; this outer guard
            // is the last resort for anything else. The fallback is NOT
            // cached: a later call retries the load.
            val parsed = runCatching { loadUnsafe(context) }
                .onFailure { Log.w(TAG, "Year expansion unreadable, serving empty expansion: ${it.message}", it) }
            val bundle = parsed.getOrDefault(emptyExpansion())
            if (parsed.isSuccess) cached = bundle
            return bundle
        }
    }

    private fun loadUnsafe(context: Context? = null): LoadedYearExpansion {
            val auditRoot = readJsonObject(context, "c1_year_media_audit.json")
            val pack1Root = readJsonObject(context, "c1_year_scenarios_pack1.json")
            val pack2Root = readJsonObject(context, "c1_year_scenarios_pack2.json")
            val pack3Root = readJsonObject(context, "c1_year_scenarios_pack3.json")
            val chunksRoot = readJsonObject(context, "c1_year_chunks_probes.json")
            val missionsRoot = readJsonObject(context, "c1_year_authentic_missions.json")
            val speakingRoot = readJsonObject(context, "c1_year_speaking_scenarios.json")
            val writingRoot = readJsonObject(context, "c1_year_writing_prompts.json")
            val generalDomainRoot = readJsonObject(context, "c1_new_domain_scenarios.json")
            val readingRoot = readJsonObject(context, "c1_reading_passages.json")
            val speakingPromptsRoot = readJsonObject(context, "c1_speaking_prompts.json")
            val assessmentRoot = readJsonObject(context, "c1_assessment_bank.json")
            val dialogueBriefsRoot = readJsonObject(context, "c1_owned_dialogue_briefs.json")
            // Fachgebiet-Textbanken (3 Dec 2026, Instinct): fehlende Dateien lesen sich
            // wie jedes andere fehlende Jahr-Pack als leeres Objekt (fail-closed).
            val fieldScenarioRoot = readJsonObject(context, "c1_field_scenarios.json")
            val fieldSpeakingRoot = readJsonObject(context, "c1_field_speaking_prompts.json")

            val extraFamilies = (
                parseFamilies(auditRoot.optJSONArray("extraScenarioFamilies")) +
                    parseFamilies(generalDomainRoot.optJSONArray("newScenarioFamilies"))
                ).distinctBy { it.id }
            val extraExercises = (
                PersonalizedLibraryLoader.parseExercisesArray(pack1Root.optJSONArray("exercises")) +
                    PersonalizedLibraryLoader.parseExercisesArray(pack2Root.optJSONArray("exercises")) +
                    PersonalizedLibraryLoader.parseExercisesArray(pack3Root.optJSONArray("exercises")) +
                    PersonalizedLibraryLoader.parseExercisesArray(generalDomainRoot.optJSONArray("newExercises"))
                ).distinctBy { it.id }
            val fieldExercises = PersonalizedLibraryLoader.parseExercisesArray(
                fieldScenarioRoot.optJSONArray("exercises")
            ).distinctBy { it.id }
            val readingPassages = parseReadingPassages(readingRoot.optJSONArray("readingPassages")) +
                parseReadingPassages(
                    readJsonObject(context, "c1_reading_passages_expansion.json")
                        .optJSONArray("readingPassages")
                ) +
                parseReadingPassages(
                    readJsonObject(context, "c1_reading_passages_long.json")
                        .optJSONArray("readingPassages")
                )

            val missions = (
                parseMediaMissions(auditRoot.optJSONArray("mediaImmersionMissions")) +
                    parseMediaMissions(pack2Root.optJSONArray("extraMediaMissions"))
                ).distinctBy { it.id }

            val authenticMissions = parseAuthenticMissions(missionsRoot.optJSONArray("authenticMissions"))
            val goetheSpeakingScenarios = parseGoetheSpeakingScenarios(speakingRoot.optJSONArray("speakingScenarios"))
            val baseWritingPrompts = parseWritingPrompts(writingRoot.optJSONArray("writingPrompts"))
            val speakingPrompts = (
                parseSpeakingPrompts(speakingPromptsRoot.optJSONArray("speakingPrompts")) +
                    parseSpeakingPrompts(fieldSpeakingRoot.optJSONArray("speakingPrompts"))
                ).distinctBy { it.id }
            val assessmentTasks = parseAssessmentTasks(assessmentRoot.optJSONArray("assessmentTasks"))
            val ownedDialogueBriefs = parseOwnedDialogueBriefs(dialogueBriefsRoot.optJSONArray("ownedDialogueBriefs"))
            // The assessment bank doubles as a writing source: every task with
            // a writing part contributes one production prompt to the pool the
            // writing-cycle beat rotates through.
            val assessmentWritingPrompts = assessmentTasks.mapNotNull { task ->
                val writingPart = task.parts.firstOrNull { it.kind.equals("WRITING", ignoreCase = true) }
                    ?: return@mapNotNull null
                WritingPromptSpec(
                    id = "awp_${task.taskId}",
                    goethePart = "",
                    writingType = "ASSESSMENT_TRANSFER",
                    topic = task.title,
                    promptDe = "${task.context}\n${task.sourceReading}\n${task.sourceListening}\n${writingPart.instructionDe}\nKriterien: ${writingPart.rubricDescriptors.joinToString("; ")}",
                    requiredRegister = "formell, adressatengerecht (${task.stream.lowercase()})",
                    minWords = writingPart.minWords.coerceAtLeast(60),
                    targetCollocations = emptyList(),
                    trapCollocations = emptyList(),
                    modelResponse = task.modelResponse,
                    rubricVersion = "assessment-bank-v1",
                    contextTrack = ContextTrack.GENERAL,
                    difficulty = "C1.1"
                )
            }
            val writingPrompts = baseWritingPrompts + assessmentWritingPrompts

            val vocabExtBatches = listOf(
                "c1_vocab_ext_001.json", "c1_vocab_ext_002.json", "c1_vocab_ext_003.json", "c1_vocab_ext_004.json",
                "c1_vocab_ext_005.json", "c1_vocab_ext_006.json", "c1_vocab_ext_007.json", "c1_vocab_ext_008.json",
                "c1_vocab_ext_009.json", "c1_vocab_ext_B001.json", "c1_vocab_ext_B002.json", "c1_vocab_ext_B003.json",
                "c1_vocab_ext_C001.json", "c1_vocab_ext_C002.json", "c1_vocab_ext_C003.json", "c1_vocab_ext_C004.json",
                "c1_vocab_ext_C005.json", "c1_vocab_ext_C006.json", "c1_vocab_ext_C007.json", "c1_vocab_ext_C008.json",
                "c1_vocab_ext_C009.json", "c1_vocab_ext_C010.json", "c1_vocab_ext_C011.json"
            ).flatMap { name ->
                runCatching { parseVocabCards(readJsonObject(context, name).optJSONArray("vocabCards")) }
                    .getOrDefault(emptyList())
            }
            // Dedupe on lowercased expression, first wins (deck cards before extension batches).
            // 4 Dec 2026 (owner pick via Main): the human-sentence rebuilds repeat expressions across
            // batches; the first occurrence wins so no word appears twice in the app.
            val extraVocab = (parseVocabCards(chunksRoot.optJSONArray("vocabCards")) + vocabExtBatches)
                .distinctBy { it.expression.trim().lowercase() }
            val explicitProbes = parseQuizProbes(chunksRoot.optJSONArray("quizProbes"))
            val scenarioDerivedProbes = deriveIrtProbesFromScenarios(extraExercises)
            val missionDerivedProbes = deriveIrtProbesFromAuthenticMissions(authenticMissions)

            val parsedAudit = parseAuditReport(auditRoot.optJSONObject("yearAuditReport") ?: JSONObject())

            val bundle = LoadedYearExpansion(
                rawAuditReport = parsedAudit,
                extraFamilies = extraFamilies,
                extraExercises = extraExercises,
                fieldExercises = fieldExercises,
                readingPassages = readingPassages,
                mediaMissions = missions,
                authenticListeningMissions = authenticMissions,
                goetheSpeakingScenarios = goetheSpeakingScenarios,
                writingPrompts = writingPrompts,
                extraVocabCards = extraVocab,
                extraQuizProbes = (explicitProbes + scenarioDerivedProbes + missionDerivedProbes).distinctBy { it.id },
                speakingPrompts = speakingPrompts,
                assessmentTasks = assessmentTasks,
                ownedDialogueBriefs = ownedDialogueBriefs
            )
            return bundle
    }

    // D5 (29 Nov 2026): one bad asset file used to kill the whole expansion
    // (14+ files, no error handling). A bad file falls back to an empty
    // object (logged); the remaining files still load.
    private fun readJsonObject(context: Context?, fileName: String): JSONObject =
        runCatching { JSONObject(readAssetFile(context, fileName)) }
            .onFailure { Log.w(TAG, "Year expansion file $fileName unreadable, skipping it: ${it.message}") }
            .getOrDefault(JSONObject())

    private fun emptyExpansion(): LoadedYearExpansion = LoadedYearExpansion(
        rawAuditReport = parseAuditReport(JSONObject()),
        extraFamilies = emptyList(),
        extraExercises = emptyList(),
        fieldExercises = emptyList(),
        readingPassages = emptyList(),
        mediaMissions = emptyList(),
        authenticListeningMissions = emptyList(),
        goetheSpeakingScenarios = emptyList(),
        writingPrompts = emptyList(),
        extraVocabCards = emptyList(),
        extraQuizProbes = emptyList(),
        speakingPrompts = emptyList(),
        assessmentTasks = emptyList(),
        ownedDialogueBriefs = emptyList()
    )

    private fun parseSpeakingPrompts(arr: JSONArray?): List<C1SpeakingPromptSpec> =
        (0 until (arr?.length() ?: 0)).mapNotNull { i ->
            val p = arr!!.optJSONObject(i) ?: return@mapNotNull null
            // D5 (29 Nov 2026): one bad entry used to fail the whole file.
            runCatching {
                val words = p.getJSONArray("phoneticFocusWords")
                C1SpeakingPromptSpec(
                    id = p.getString("id"), title = p.getString("title"),
                    targetSentence = p.getString("targetSentence"), category = p.getString("category"),
                    contextBrief = p.getString("contextBrief"), difficultyLevel = p.getString("difficultyLevel"),
                    phoneticFocusWords = (0 until words.length()).map { w ->
                        val word = words.getJSONObject(w)
                        PhoneticFocusWord(word.getString("word"), word.getString("ipa"),
                            word.getString("focusArea"), word.getString("tipDe"))
                    },
                    audioPromptSpeed = p.optDouble("audioPromptSpeed", 1.0).toFloat().coerceIn(0.7f, 1.2f),
                    tags = p.optJSONArray("tags").toStringList().toSet(),
                    targetSentenceInformell = p.optString("targetSentenceInformell")
                )
            }.onFailure { Log.w(TAG, "Skipping speaking prompt ${p.optString("id", "?")}: ${it.message}") }.getOrNull()
        }

    private fun parseAssessmentTasks(arr: JSONArray?): List<C1AssessmentTask> =
        (0 until (arr?.length() ?: 0)).mapNotNull { i ->
            val t = arr!!.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val parts = t.getJSONArray("parts")
                C1AssessmentTask(
                    taskId = t.getString("taskId"), stream = t.getString("stream"),
                    context = t.getString("context"), title = t.getString("title"),
                    sourceReading = t.getString("sourceReading"), sourceListening = t.optString("sourceListening"),
                    parts = (0 until parts.length()).map { j ->
                        val part = parts.getJSONObject(j)
                        AssessmentPart(part.getString("partId"), part.getString("kind"),
                            part.getString("instructionDe"), part.optInt("minWords", 0),
                            part.getJSONArray("rubricDescriptors").toStringList())
                    },
                    reviewerChecklist = t.getJSONArray("reviewerChecklist").toStringList(),
                    modelResponse = t.getString("modelResponse")
                )
            }.onFailure { Log.w(TAG, "Skipping assessment task ${t.optString("taskId", "?")}: ${it.message}") }.getOrNull()
        }

    private fun parseOwnedDialogueBriefs(arr: JSONArray?): List<C1OwnedDialogueBrief> =
        (0 until (arr?.length() ?: 0)).mapNotNull { i ->
            val b = arr!!.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val speakers = b.getJSONArray("speakers")
                C1OwnedDialogueBrief(
                    id = b.getString("id"), situation = b.getString("situation"), context = b.getString("context"),
                    speakers = (0 until speakers.length()).map { j ->
                        val speaker = speakers.getJSONObject(j)
                        DialogueSpeakerSpec(speaker.getString("label"), speaker.getString("roleDe"),
                            speaker.getString("personalityNote"))
                    },
                    targetSignals = b.getJSONArray("targetSignals").toStringList(),
                    requirements = b.getJSONArray("requirements").toStringList()
                )
            }.onFailure { Log.w(TAG, "Skipping dialogue brief ${b.optString("id", "?")}: ${it.message}") }.getOrNull()
        }

    private fun readAssetFile(context: Context?, fileName: String): String {
        if (context != null) {
            runCatching {
                return context.assets.open(fileName).bufferedReader().use { it.readText() }
            }
        }
        val candidates = listOf(
            File("app/src/main/assets/$fileName"),
            File("src/main/assets/$fileName"),
            File("/app/applet/app/src/main/assets/$fileName")
        )
        for (f in candidates) {
            if (f.exists()) return f.readText()
        }
        error("$fileName not found")
    }

    private fun parseAuditReport(obj: JSONObject): YearReleaseAuditReport {
        val gapArr = obj.optJSONArray("gapResolutions") ?: JSONArray()
        val gaps = (0 until gapArr.length()).mapNotNull { i ->
            val g = gapArr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                AuditGapResolutionItem(
                    dimension = g.optString("dimension"),
                    previousStatus = g.optString("previousStatus"),
                    finalReleaseSolution = g.optString("finalReleaseSolution"),
                    itemCountDelivered = g.optInt("itemCountDelivered", 0)
                )
            }.onFailure { Log.w(TAG, "Skipping audit gap resolution: ${it.message}") }.getOrNull()
        }
        val gmArr = obj.optJSONArray("goetheExamMatrix") ?: JSONArray()
        val matrix = (0 until gmArr.length()).mapNotNull { i ->
            val m = gmArr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                GoetheExamModuleAudit(
                    moduleCode = m.optString("moduleCode"),
                    officialFormatDe = m.optString("officialFormatDe"),
                    targetedSubskillsDe = m.optString("targetedSubskillsDe"),
                    embeddedPracticeCount = m.optInt("embeddedPracticeCount", 0)
                )
            }.onFailure { Log.w(TAG, "Skipping Goethe exam matrix entry: ${it.message}") }.getOrNull()
        }
        return YearReleaseAuditReport(
            releaseVersion = obj.optString("releaseVersion", "2026.12 · 365-Day Release"),
            totalAnnualCapacityDays = obj.optInt("totalAnnualCapacityDays", 365),
            totalMultiSpeakerScenarios = 0,
            totalContextualVocabChunks = 0,
            totalAdaptiveIrtProbes = 0,
            totalTextbookUnits = 0,
            totalLiveMediaMissions = 0,
            audioArchitectureSummaryDe = obj.optString("audioArchitectureSummaryDe"),
            gapResolutions = gaps,
            goetheExamMatrix = matrix
        )
    }

    private fun parseFamilies(arr: JSONArray?): List<ScenarioFamily> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val f = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                ScenarioFamily(
                    id = f.getString("id"),
                    title = f.optString("title"),
                    priorityRank = f.optInt("priorityRank", i + 7),
                    targetWeakness = f.optString("targetWeakness"),
                    environment = f.optString("environment"),
                    visualTheme = VisualSceneType.fromRaw(f.optString("visualTheme")),
                    description = f.optString("description")
                )
            }.onFailure { Log.w(TAG, "Skipping scenario family ${f.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    /** Test hook: parse a passage asset without running the full loader pipeline. */
    fun extractPassagesForTest(context: android.content.Context, assetName: String): List<C1ReadingPassage> =
        parseReadingPassages(
            org.json.JSONObject(readAssetFile(context, assetName)).optJSONArray("readingPassages")
        )

    /** Test hook: parse the authentic listening missions asset with its real parser. */
    fun extractAuthenticListeningMissionsForTest(context: android.content.Context): List<AuthenticListeningMission> =
        parseAuthenticMissions(
            org.json.JSONObject(readAssetFile(context, "c1_year_authentic_missions.json"))
                .optJSONArray("authenticMissions")
        )

    private fun parseReadingPassages(arr: JSONArray?): List<C1ReadingPassage> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val passage = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val taskArray = passage.optJSONArray("comprehensionTasks") ?: JSONArray()
                val tasks = (0 until taskArray.length()).mapNotNull { ti ->
                    val task = taskArray.optJSONObject(ti) ?: return@mapNotNull null
                    val options = task.optJSONArray("options").toStringList()
                    val correctIndex = task.optInt("correctIndex", 0)
                    // D15 (29 Nov 2026): skip probes whose answer is out of
                    // range or ambiguous instead of failing the passage.
                    if (options.isEmpty() || options.distinct().size != options.size || correctIndex !in options.indices) {
                        Log.w(TAG, "Skipping reading task in passage ${passage.optString("id", "?")}: invalid correctIndex $correctIndex for ${options.size} options.")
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
                C1ReadingPassage(
                    id = passage.getString("id"),
                    domain = passage.optString("domain"),
                    textType = passage.optString("textType"),
                    cefrLevel = passage.optString("cefrLevel"),
                    wordCount = passage.optInt("wordCount", 0),
                    source = passage.optString("source"),
                    title = passage.optString("title"),
                    text = passage.optString("text"),
                    comprehensionTasks = tasks
                )
            }.onFailure { Log.w(TAG, "Skipping reading passage ${passage.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    private fun parseMediaMissions(arr: JSONArray?): List<MediaImmersionMission> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val m = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val pillarRaw = m.optString("mappedPillar", "SATZGEFUEGE")
                val pillar = C1Pillar.entries.find { it.name.equals(pillarRaw, ignoreCase = true) }
                    ?: C1Pillar.SATZGEFUEGE
                val checkOptions = m.optJSONArray("checkOptions").toStringList()
                val correctOptionIndex = m.optInt("correctOptionIndex", 0)
                // D15 (29 Nov 2026): a check answer outside the options
                // would grade a wrong option correct. Skip the mission.
                require(checkOptions.isEmpty() || correctOptionIndex in checkOptions.indices) {
                    "Media mission ${m.optString("id")} correctOptionIndex $correctOptionIndex out of range."
                }
                require(checkOptions.distinct().size == checkOptions.size) {
                    "Media mission ${m.optString("id")} has duplicate check options."
                }
                MediaImmersionMission(
                    id = m.getString("id"),
                    title = m.optString("title"),
                    sourceName = m.optString("sourceName"),
                    sourceType = m.optString("sourceType", "PODCAST_LIVE_STREAM"),
                    podcastFeedId = m.optString("podcastFeedId", "ams_moove"),
                    externalUrl = m.optString("externalUrl"),
                    contextTrack = ContextTrack.fromId(m.optString("contextTrack")),
                    mappedPillar = pillar,
                    difficulty = m.optString("difficulty", "C1.1"),
                    goetheExamPartTag = m.optString("goetheExamPartTag"),
                    listeningMissionDe = m.optString("listeningMissionDe"),
                    keyCollocationsToCatch = m.optJSONArray("keyCollocationsToCatch").toStringList(),
                    spokenFeaturesNoteDe = m.optString("spokenFeaturesNoteDe"),
                    checkQuestionDe = m.optString("checkQuestionDe"),
                    checkOptions = checkOptions,
                    correctOptionIndex = correctOptionIndex,
                    checkExplanationDe = m.optString("checkExplanationDe"),
                    activeReactionPromptDe = m.optString("activeReactionPromptDe"),
                    sampleSovereignReactionDe = m.optString("sampleSovereignReactionDe")
                )
            }.onFailure { Log.w(TAG, "Skipping media mission ${m.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    private fun parseVocabCards(arr: JSONArray?): List<C1VocabCard> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val v = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val pillar = C1Pillar.entries.find { it.name.equals(v.optString("pillar"), ignoreCase = true) }
                    ?: C1Pillar.NOMEN_VERB
                val diag = VisualDiagramType.entries.find { it.name.equals(v.optString("diagramType"), ignoreCase = true) }
                    ?: VisualDiagramType.COLLOCATION_NETWORK
                C1VocabCard(
                    id = v.getString("id"),
                    pillar = pillar,
                    expression = v.optString("expression"),
                    grammarTag = v.optString("grammarTag"),
                    register = v.optString("register"),
                    meaningEn = v.optString("meaningEn"),
                    exampleDe = v.optString("exampleDe"),
                    trapWarning = v.optString("trapWarning"),
                    visualHint = v.optString("visualHint"),
                    diagramType = diag,
                    // Human-sentence attribution (4 Dec 2026, owner directive); null on cards without it.
                    exampleSource = v.optString("exampleSource").ifBlank { null },
                    exampleUrl = v.optString("exampleUrl").ifBlank { null },
                    exampleAuthor = v.optString("exampleAuthor").ifBlank { null },
                    exampleLicence = v.optString("exampleLicence").ifBlank { null },
                    exampleSelection = v.optString("exampleSelection").ifBlank { null }
                )
            }.onFailure { Log.w(TAG, "Skipping vocab card ${v.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    private fun parseQuizProbes(arr: JSONArray?): List<C1QuizItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val q = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val pillar = C1Pillar.entries.find { it.name.equals(q.optString("pillar"), ignoreCase = true) }
                    ?: C1Pillar.NOMEN_VERB
                val arch = ErrorArchetype.entries.find { it.name.equals(q.optString("archetype"), ignoreCase = true) }
                    ?: ErrorArchetype.REGISTER_COLLOCATION
                val diag = VisualDiagramType.entries.find { it.name.equals(q.optString("visualDiagram"), ignoreCase = true) }
                    ?: VisualDiagramType.COLLOCATION_NETWORK
                val options = q.optJSONArray("options").toStringList()
                val correctIndex = q.optInt("correctIndex", 0)
                // D15 (29 Nov 2026): an unchecked correctIndex either crashes
                // scoring or grades a wrong option correct; duplicate options
                // make the answer ambiguous. Skip the probe.
                require(options.isNotEmpty()) { "Quiz probe ${q.optString("id")} has no options." }
                require(options.distinct().size == options.size) { "Quiz probe ${q.optString("id")} has duplicate options." }
                require(correctIndex in options.indices) { "Quiz probe ${q.optString("id")} correctIndex $correctIndex out of range." }
                C1QuizItem(
                    id = q.getString("id"),
                    pillar = pillar,
                    difficulty = q.optInt("difficulty", 3).coerceIn(1, 4),
                    archetype = arch,
                    promptDe = q.optString("promptDe"),
                    contextSnippet = q.optString("contextSnippet"),
                    options = options,
                    correctIndex = correctIndex,
                    visualDiagram = diag,
                    explanationDe = q.optString("explanationDe"),
                    explanationEn = q.optString("explanationEn"),
                    trapNote = q.optString("trapNote")
                )
            }.onFailure { Log.w(TAG, "Skipping quiz probe ${q.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    private fun deriveIrtProbesFromScenarios(exercises: List<PersonalizedExercise>): List<C1QuizItem> {
        return exercises.mapNotNull { ex ->
            val comp = ex.comprehensionTasks.firstOrNull() ?: return@mapNotNull null
            if (comp.options.size < 3) return@mapNotNull null
            // D15 (29 Nov 2026): the parse validates correctIndex, but never
            // trust a derived probe to an unchecked index.
            if (comp.correctIndex !in comp.options.indices) return@mapNotNull null
            val diffTier = when {
                ex.difficulty.contains("Goethe", ignoreCase = true) -> 4
                ex.difficulty.contains("1.2") -> 3
                ex.difficulty.contains("1.1") -> 2
                else -> 2
            }
            val arch = when (ex.mappedPillar) {
                C1Pillar.MODALPARTIKELN -> ErrorArchetype.MOOD_MODALITY
                C1Pillar.SATZGEFUEGE -> ErrorArchetype.WORD_ORDER_KLAMMER
                C1Pillar.NOMINALISIERUNG -> ErrorArchetype.CASE_GOVERNMENT
                else -> ErrorArchetype.REGISTER_COLLOCATION
            }
            C1QuizItem(
                id = "sc_irt_${ex.id}",
                pillar = ex.mappedPillar,
                difficulty = diffTier,
                archetype = arch,
                promptDe = comp.question,
                // Include setup facts as well as dialogue: some questions refer
                // to the supplied decision table or case notes, not spoken turns.
                contextSnippet = listOf(
                    ex.germanInput,
                    ex.transcriptTurns.joinToString(" · ") { "${it.speaker}: „${it.line}“" }
                ).filter { it.isNotBlank() }.joinToString("\n\n").take(5_900),
                options = comp.options,
                correctIndex = comp.correctIndex,
                visualDiagram = VisualDiagramType.MODAL_PARTICLE_MATRIX,
                explanationDe = ex.correctionGuidance,
                explanationEn = ex.learningObjective,
                trapNote = "Ziel-Anker: ${ex.delayedRetrievalTarget}",
                isAiGenerated = true,
                assessedSkillId = "READING",
                sourceResourceTitle = "KI-generierte, fiktive Sprachübung",
                sourceResourceAccessNote = "Schriftliches Fallbeispiel, keine Originalaufnahme"
            )
        }
    }

    private fun deriveIrtProbesFromAuthenticMissions(missions: List<AuthenticListeningMission>): List<C1QuizItem> {
        return missions.flatMap { mission ->
            mission.comprehensionProbes.map { probe ->
                probe.copy(id = "miss_irt_${mission.id}_${probe.id}")
            }
        }
    }

    private fun parseAuthenticMissions(arr: JSONArray?): List<AuthenticListeningMission> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val m = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val pillar = C1Pillar.entries.find { it.name.equals(m.optString("mappedPillar"), ignoreCase = true) }
                    ?: C1Pillar.SATZGEFUEGE
                val contextTrack = ContextTrack.fromId(m.optString("contextTrack"))
                val probes = parseQuizProbes(m.optJSONArray("comprehensionProbes")).map { probe ->
                    probe.copy(isAiGenerated = true, assessedSkillId = "GRAMMAR",
                        sourceResourceTitle = "KI-generiertes Sprachbeispiel",
                        sourceResourceAccessNote = "Eigenständige Sprachübung, kein Test der aktuellen Podcastfolge")
                }
                AuthenticListeningMission(
                    id = m.getString("id"),
                    title = m.optString("title"),
                    sourceName = m.optString("sourceName"),
                    sourceType = m.optString("sourceType", "PODCAST"),
                    authenticityVerified = m.optBoolean("authenticityVerified", false),
                    speakerCount = m.optInt("speakerCount", 1),
                    voiceVariety = m.optString("voiceVariety", "Nicht unabhängig verifiziert"),
                    listeningConditions = m.optString("listeningConditions", "Natürlicher extern bereitgestellter Radiobeitrag"),
                    podcastFeedId = m.optString("podcastFeedId"),
                    externalUrl = m.optString("externalUrl"),
                    audioUrl = m.optString("audioUrl"),
                    segmentStartSec = m.optInt("segmentStartSec", 0),
                    segmentEndSec = m.optInt("segmentEndSec", 90),
                    contextTrack = contextTrack,
                    mappedPillar = pillar,
                    difficulty = m.optString("difficulty", "C1.1"),
                    goetheExamPartTag = m.optString("goetheExamPartTag"),
                    listeningMissionDe = m.optString("listeningMissionDe"),
                    keyCollocationsToCatch = m.optJSONArray("keyCollocationsToCatch").toStringList(),
                    spokenFeaturesNoteDe = m.optString("spokenFeaturesNoteDe"),
                    comprehensionProbes = probes,
                    speakingReactionPromptDe = m.optString("speakingReactionPromptDe"),
                    writingTransferPromptDe = m.optString("writingTransferPromptDe"),
                    transcriptDe = m.optString("transcriptDe"),
                    transcriptEn = m.optString("transcriptEn"),
                    // Fail closed: a bundled mission missing explicit provenance is
                    // UNKNOWN and will be dropped by ContentTrustGate.
                    transcriptOrigin = m.optString("transcriptOrigin", "UNKNOWN"),
                    // D22 (29 Nov 2026): an undated mission used to be stamped
                    // with the load time and sort as brand-new. Unknown dates
                    // are 0L (oldest) instead.
                    publishedAt = m.optLong("publishedAt", 0L)
                )
            }.onFailure { Log.w(TAG, "Skipping authentic mission ${m.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    private fun parseGoetheSpeakingScenarios(arr: JSONArray?): List<GoetheSpeakingScenario> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val s = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val format = ScenarioFormat.entries.find { it.id.equals(s.optString("format"), ignoreCase = true) }
                    ?: ScenarioFormat.GOETHE_SPEAKEN_T1
                val contextTrack = ContextTrack.fromId(s.optString("contextTrack"))
                val rubricWeights = s.optJSONObject("rubricWeights")?.toFloatMap() ?: mapOf(
                    "Aussprache" to 0.2f,
                    "Wortschatz" to 0.2f,
                    "Grammatik" to 0.2f,
                    "Interaktion" to 0.2f,
                    "Kohärenz" to 0.2f
                )
                GoetheSpeakingScenario(
                    id = s.getString("id"),
                    format = format,
                    topic = s.optString("topic"),
                    promptDe = s.optString("promptDe"),
                    expectedStructure = s.optJSONArray("expectedStructure").toStringList(),
                    keyCollocations = s.optJSONArray("keyCollocations").toStringList(),
                    followUpQuestions = s.optJSONArray("followUpQuestions").toStringList(),
                    rubricWeights = rubricWeights,
                    modelResponse = s.optString("modelResponse"),
                    contextTrack = contextTrack,
                    difficulty = s.optString("difficulty", "C1")
                )
            }.onFailure { Log.w(TAG, "Skipping Goethe speaking scenario ${s.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    // 1 Dec 2026 (Instinct): scan the task text (promptDe) too - the format
    // is usually named there ("Schreiben Sie einen Leserbrief ..."), not in
    // the topic. Explicit writingType in the asset wins; this is the fallback.
    private fun inferWritingType(topic: String, goethePart: String, promptDe: String = ""): String {
        val haystack = "$topic $goethePart $promptDe"
        return when {
            haystack.contains("Leserbrief", ignoreCase = true) -> "FORMAL_LETTER"
            haystack.contains("E-Mail", ignoreCase = true) || haystack.contains("Email", ignoreCase = true) -> "FORMAL_EMAIL"
            haystack.contains("Zusammenfassung", ignoreCase = true) || haystack.contains("Mediation", ignoreCase = true) -> "MEDIATION_SUMMARY"
            haystack.contains("Positionspapier", ignoreCase = true) -> "POSITIONSPAPIER"
            haystack.contains("Gastbeitrag", ignoreCase = true) -> "ARGUMENTATIVER_GASTBEITRAG"
            haystack.contains("Beschwerde", ignoreCase = true) -> "FORMELLE_BESCHWERDE"
            haystack.contains("Widerspruch", ignoreCase = true) -> "FORMELLER_WIDERSPRUCH"
            haystack.contains("Kommentar", ignoreCase = true) -> "KOMMENTAR"
            haystack.contains("Stellungnahme", ignoreCase = true) -> "STELLUNGNAHME"
            haystack.contains("Fachartikel", ignoreCase = true) -> "FACHARTIKEL"
            haystack.contains("Forumsbeitrag", ignoreCase = true) || haystack.contains("Forum", ignoreCase = true) -> "FORUMSBEITRAG"
            haystack.contains("Erörterung", ignoreCase = true) -> "EROERTERUNG"
            haystack.contains("Grafik", ignoreCase = true) || haystack.contains("Diagramm", ignoreCase = true) -> "GRAFIKBESCHREIBUNG"
            haystack.contains("Essay", ignoreCase = true) -> "ESSAY"
            haystack.contains("Antrag", ignoreCase = true) -> "FORMELLER_ANTRAG"
            else -> "ARGUMENTATIVE_ESSAY"
        }
    }

    private fun parseWritingPrompts(arr: JSONArray?): List<WritingPromptSpec> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val w = arr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                val contextTrack = ContextTrack.fromId(w.optString("contextTrack"))
                WritingPromptSpec(
                    id = w.getString("id"),
                    goethePart = w.optString("goethePart"),
                    writingType = w.optString("writingType", inferWritingType(w.optString("topic"), w.optString("goethePart"), w.optString("promptDe"))).ifBlank { inferWritingType(w.optString("topic"), w.optString("goethePart"), w.optString("promptDe")) },
                    topic = w.optString("topic"),
                    promptDe = w.optString("promptDe"),
                    requiredRegister = w.optString("requiredRegister"),
                    minWords = w.optInt("minWords", 150),
                    targetCollocations = w.optJSONArray("targetCollocations").toStringList(),
                    trapCollocations = w.optJSONArray("trapCollocations").toStringList(),
                    modelResponse = w.optString("modelResponse"),
                    rubricVersion = w.optString("rubricVersion", "goethe-c1-schreiben-v1"),
                    contextTrack = contextTrack,
                    difficulty = w.optString("difficulty", "C1")
                )
            }.onFailure { Log.w(TAG, "Skipping writing prompt ${w.optString("id", "?")}: ${it.message}") }.getOrNull()
        }
    }

    private fun JSONObject?.toFloatMap(): Map<String, Float> {
        if (this == null) return emptyMap()
        val out = mutableMapOf<String, Float>()
        val keys = keys()
        while (keys.hasNext()) {
            val k = keys.next()
            // D28 (29 Nov 2026): optDouble(k, 0.0) silently mapped a
            // non-numeric value (e.g. the string "0.2") to 0. Parse
            // leniently: JSON numbers and numeric strings count; anything
            // else is skipped (logged).
            val parsed = when (val value = opt(k)) {
                is Number -> value.toFloat()
                is String -> value.toFloatOrNull()
                else -> null
            }
            if (parsed != null) out[k] = parsed
            else Log.w(TAG, "Skipping non-numeric rubric weight for key $k.")
        }
        return out
    }

}
