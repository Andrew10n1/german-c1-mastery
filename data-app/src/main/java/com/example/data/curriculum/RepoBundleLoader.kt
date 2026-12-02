package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.data.json.toStringList
import com.example.domain.model.BookBridgeInfo
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ClauseSnapPuzzle
import com.example.domain.model.GrammarRole
import com.example.domain.model.SentenceRoleSpan
import com.example.domain.model.ContextTrack
import com.example.domain.model.ContextTransformPair
import com.example.domain.model.ConversationScenarioItem
import com.example.domain.model.ConversationTurnItem
import com.example.domain.model.EmbeddedMicroCheck
import com.example.domain.model.ErrorArchetype
import com.example.domain.model.FootballTacticalScenario
import com.example.domain.model.ListeningEpisodeInfo
import com.example.domain.model.UnitVideoInfo
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.MediaQuizQuestion
import com.example.domain.model.shuffledOptions
import com.example.domain.model.MentalDiagramArchetype
import com.example.domain.model.RepoCurriculumUnit
import com.example.domain.model.RepoUnitContent
import com.example.domain.model.ReadingComprehensionTask
import com.example.domain.model.ReadingGloss
import com.example.domain.model.SentenceSurgeryItem
import com.example.domain.model.SurgeryStepSpanLink
import com.example.domain.model.TappableWord
import com.example.domain.model.TrackBranchQuality
import com.example.domain.model.TrackCharacter
import com.example.domain.model.TrackDialogueLine
import com.example.domain.model.TrackRoleplayOption
import com.example.domain.model.TrackRoleplayScenario
import com.example.domain.model.TrackSpeakingStep
import com.example.domain.model.TrackStoryArc
import com.example.domain.model.UnexpectedInterruptionItem
import com.example.domain.model.UnitVisualDeck
import com.example.domain.model.UnitVisualMotionSpec
import com.example.domain.model.UnitVisualMotionStyle
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualStepCard
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

data class LoadedRepoBundle(
    val stages: List<String>,
    val units: List<RepoCurriculumUnit>,
    val conversations: List<ConversationScenarioItem>,
    val mediations: List<MediationScenarioItem>,
    val footballScenarios: List<FootballTacticalScenario>,
    val trackRoleplayScenarios: List<TrackRoleplayScenario>,
    val trackStoryArcs: List<TrackStoryArc>,
    val trackCharacters: List<TrackCharacter> = emptyList(),
    val repoVocabCards: List<C1VocabCard>,
    val repoQuizItems: List<C1QuizItem>
)

object RepoBundleLoader {
    private const val TAG = "RepoBundleLoader"

    @Volatile
    private var cached: LoadedRepoBundle? = null

    fun load(context: Context? = null): LoadedRepoBundle {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            // D5 (29 Nov 2026): a malformed bundle used to throw and take the
            // whole curriculum down. A broken file now serves an empty bundle
            // (bad entries are skipped per entry below); the fallback is NOT
            // cached, so a later call retries the parse.
            val parsed = runCatching {
                val rawJson = readBundleJson(context)
                parseBundle(JSONObject(rawJson))
            }.onFailure {
                Log.w(TAG, "Repo bundle unreadable, serving empty bundle: ${it.message}", it)
            }
            val bundle = parsed.getOrDefault(emptyBundle())
            if (parsed.isSuccess) cached = bundle
            return bundle
        }
    }

    private fun emptyBundle(): LoadedRepoBundle = LoadedRepoBundle(
        stages = emptyList(),
        units = emptyList(),
        conversations = emptyList(),
        mediations = emptyList(),
        footballScenarios = emptyList(),
        trackRoleplayScenarios = emptyList(),
        trackStoryArcs = emptyList(),
        trackCharacters = emptyList(),
        repoVocabCards = emptyList(),
        repoQuizItems = emptyList()
    )

    private fun readBundleJson(context: Context?): String {
        if (context != null) {
            runCatching {
                return context.assets.open("c1_repo_bundle.json").bufferedReader().use { it.readText() }
            }
        }
        val candidates = listOf(
            File("app/src/main/assets/c1_repo_bundle.json"),
            File("src/main/assets/c1_repo_bundle.json"),
            File("/app/applet/app/src/main/assets/c1_repo_bundle.json")
        )
        for (file in candidates) {
            if (file.exists()) {
                return file.readText()
            }
        }
        error("c1_repo_bundle.json not found in assets or project path")
    }

    private fun parseBundle(root: JSONObject): LoadedRepoBundle {
        // D5 (29 Nov 2026): getJSONArray threw when "stages" was absent,
        // taking the whole bundle down. A missing stages array now means an
        // empty stage list; stage titles fall back to "Stufe N".
        val stages = root.optJSONArray("stages").toStringList()
        val bookBridgesByUnit = parseBookBridges(root)
        val listening = parseListeningAndVideos(root)
        val visualDecksByUnit = parseVisualDecks(root)
        val unitsParse = parseUnits(
            root, stages, bookBridgesByUnit, listening.episodesByUnit,
            listening.videosByUnit, visualDecksByUnit
        )
        val vocabParse = parseRepoVocab(root)
        val trackScenarios = parseTrackScenarios(root)
        val trackCharacters = parseTrackCharacters(root)
        val storyArcs = parseStoryArcs(root)
        val conversations = parseConversations(root)
        val mediations = parseMediations(root)
        val diagQuiz = parseDiagQuiz(root)

        return LoadedRepoBundle(
            stages = stages,
            units = unitsParse.units,
            conversations = conversations,
            mediations = mediations,
            footballScenarios = vocabParse.footballScenarios,
            trackRoleplayScenarios = trackScenarios,
            trackStoryArcs = storyArcs,
            trackCharacters = trackCharacters,
            repoVocabCards = vocabParse.repoVocab + unitsParse.unitVocabCards,
            repoQuizItems = diagQuiz + unitsParse.unitQuizItems
        )
    }

    private data class ListeningParseResult(
        val episodesByUnit: Map<String, ListeningEpisodeInfo>,
        val videosByUnit: Map<String, UnitVideoInfo>
    )

    private data class UnitsParseResult(
        val units: List<RepoCurriculumUnit>,
        val unitVocabCards: List<C1VocabCard>,
        val unitQuizItems: List<C1QuizItem>
    )

    private data class VocabParseResult(
        val repoVocab: List<C1VocabCard>,
        val footballScenarios: List<FootballTacticalScenario>
    )

    private fun parseBookBridges(root: JSONObject): Map<String, BookBridgeInfo> {
        // 1. Book Bridges (*Aspekte neu C1*, *Sicher! C1*, *Goethe/Telc C1*)
        val bookBridgesByUnit = mutableMapOf<String, BookBridgeInfo>()
        val bbArr = root.optJSONArray("lessonBookBridges") ?: JSONArray()
        for (i in 0 until bbArr.length()) {
            // D5 (29 Nov 2026): one bad bridge used to fail the whole bundle.
            try {
                val obj = bbArr.getJSONObject(i)
                val unitId = obj.getString("unitId")
                bookBridgesByUnit[unitId] = BookBridgeInfo(
                    unitId = unitId,
                    bookReference = obj.optString("bookReference"),
                    audioFilenameHint = obj.optString("audioFilenameHint"),
                    originalPrompt = obj.optString("originalPrompt")
                )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping book bridge #$i: ${e.message}")
            }
        }

        return bookBridgesByUnit
    }

    private fun parseListeningAndVideos(root: JSONObject): ListeningParseResult {
        // 2. Podcast / Broadcast Listening Episodes
        val episodesByUnit = mutableMapOf<String, ListeningEpisodeInfo>()
        val epArr = root.optJSONArray("lessonListeningEpisodes") ?: JSONArray()
        val episodeObjects = (0 until epArr.length()).map(epArr::getJSONObject)
        val allMediaAnswers = episodeObjects.flatMap(::mediaQuizAnswers)
        val answersByStage = episodeObjects
            .groupBy { it.optString("unitId").substringBefore('-') }
            .mapValues { (_, episodes) -> episodes.flatMap(::mediaQuizAnswers) }
        for (obj in episodeObjects) {
            // D5 (29 Nov 2026): one bad episode used to fail the whole bundle.
            try {
                val unitId = obj.getString("unitId")
            episodesByUnit[unitId] = ListeningEpisodeInfo(
                unitId = unitId,
                title = obj.optString("title"),
                url = obj.optString("url"),
                task = obj.optString("task"),
                audioUrl = obj.optString("audioUrl").takeIf { it.isNotBlank() && it != "null" },
                sourceLabel = obj.optString("sourceLabel").takeIf { it.isNotBlank() && it != "null" },
                keyTerms = obj.optJSONArray("keyTerms").toKeyTerms(),
                review = obj.optString("review", "metadata_only"),
                difficulty = obj.optString("difficulty", "C1"),
                speechType = obj.optString("speechType", "authentisch"),
                optionalWarmup = obj.optBoolean("optionalWarmup", false),
                quiz = parseMediaQuiz(
                    obj,
                    (answersByStage[unitId.substringBefore('-')].orEmpty() + allMediaAnswers),
                    unitId
                )
            )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping listening episode ${obj.optString("unitId", "?")}: ${e.message}")
            }
        }

        // 2b. Topic-matched videos (only curated where a verified same-subject video exists)
        val videosByUnit = mutableMapOf<String, UnitVideoInfo>()
        val vidArr = root.optJSONArray("lessonVideos") ?: JSONArray()
        for (i in 0 until vidArr.length()) {
            // D5 (29 Nov 2026): one bad video used to fail the whole bundle.
            // Compile-fix lane D (29 Nov 2026): `obj` is try-local, so the
            // catch below cannot see it — keep the id in a hoisted var.
            var videoUnitId = "?"
            try {
                val obj = vidArr.getJSONObject(i)
                videoUnitId = obj.optString("unitId", "?")
                val unitId = obj.getString("unitId")
            videosByUnit[unitId] = UnitVideoInfo(
                unitId = unitId,
                title = obj.optString("title"),
                url = obj.optString("url"),
                task = obj.optString("task"),
                keyTerms = obj.optJSONArray("keyTerms").toKeyTerms(),
                review = obj.optString("review", "metadata_only"),
                quiz = parseMediaQuiz(
                    obj,
                    (answersByStage[unitId.substringBefore('-')].orEmpty() + allMediaAnswers),
                    unitId
                )
            )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping lesson video $videoUnitId: ${e.message}")
            }
        }

        return ListeningParseResult(episodesByUnit, videosByUnit)
    }

    /** Public so unit tests can feed a mutated bundle (audit F2/F3, 2 Dec 2026, Instinct). */
    fun parseVisualDecks(root: JSONObject): Map<String, UnitVisualDeck> {
        // 3. Imprint Visual Lesson Decks (one per curriculum unit)
        val visualDecksByUnit = mutableMapOf<String, UnitVisualDeck>()
        val decksObj = root.optJSONObject("visualLessonDecks")
        if (decksObj != null) {
            val keys = decksObj.keys()
            while (keys.hasNext()) {
                val uId = keys.next()
                // D5 (29 Nov 2026): one bad deck used to fail the whole bundle.
                try {
                val d = decksObj.getJSONObject(uId)
                val stepsArr = d.getJSONArray("steps")
                val steps = (0 until stepsArr.length()).map { idx ->
                    val s = stepsArr.getJSONObject(idx)
                    VisualStepCard(
                        tag = s.optString("tag"),
                        title = s.optString("title"),
                        caption = s.optString("caption"),
                        nodes = s.getJSONArray("nodes").toStringList(),
                        highlightIndex = s.optInt("highlightIndex", 0)
                    )
                }
                val ctxObj = d.getJSONObject("contextTransforms")
                val transforms = ContextTrack.entries.associateWith { track ->
                    val tr = ctxObj.optJSONObject(track.id) ?: ctxObj.getJSONObject("GENERAL")
                    ContextTransformPair(
                        sceneLabel = tr.optString("sceneLabel"),
                        avoidLabel = tr.optString("avoidLabel"),
                        avoidPhrase = tr.optString("avoidPhrase"),
                        c1Phrase = tr.optString("c1Phrase"),
                        grammarHint = tr.optString("grammarHint")
                    )
                }
                val mc = d.getJSONObject("microCheck")
                // D15 (29 Nov 2026): the micro-check answer was unchecked —
                // an out-of-range or ambiguous correctIndex would crash
                // scoring or grade a wrong option correct. The deck is
                // skipped (logged) instead.
                val mcOptions = mc.getJSONArray("options").toStringList()
                val mcCorrect = mc.optInt("correctIndex", 0)
                require(mcOptions.isNotEmpty()) { "Micro-check for unit $uId has no options." }
                require(mcOptions.distinct().size == mcOptions.size) { "Micro-check for unit $uId has duplicate options." }
                require(mcCorrect in mcOptions.indices) { "Micro-check for unit $uId correctIndex $mcCorrect out of range." }
                val cp = d.getJSONObject("clausePuzzle")
                val sg = d.getJSONObject("surgery")
                val motion = d.getJSONObject("motion")
                val revealOrder = motion.getJSONArray("revealOrder")
                val highlightSequence = motion.getJSONArray("highlightSequence")
                val revealOrderIndices = (0 until revealOrder.length()).map { revealOrder.getInt(it) }
                val highlightIndices = (0 until highlightSequence.length()).map {
                    highlightSequence.getInt(it)
                }
                require(
                    revealOrderIndices.size == steps.size &&
                        revealOrderIndices.sorted() == steps.indices.toList()
                ) { "Visual reveal order is incomplete for unit $uId." }
                require(highlightIndices.size == steps.size) {
                    "Visual highlight sequence is incomplete for unit $uId."
                }
                visualDecksByUnit[uId] = UnitVisualDeck(
                    unitId = uId,
                    modelTitle = d.optString("modelTitle"),
                    diagramType = MentalDiagramArchetype.fromName(d.optString("diagramType")),
                    visualHook = d.optString("visualHook"),
                    steps = steps,
                    contextTransforms = transforms,
                    microCheck = EmbeddedMicroCheck(
                        prompt = mc.optString("prompt"),
                        options = mcOptions,
                        correctIndex = mcCorrect,
                        explanation = mc.optString("explanation")
                    ),
                    clausePuzzle = ClauseSnapPuzzle(
                        instruction = cp.optString("instruction"),
                        tiles = cp.getJSONArray("tiles").toStringList(),
                        targetOrder = cp.getJSONArray("targetOrder").toStringList(),
                        syntaxRule = cp.optString("syntaxRule")
                    ),
                    surgery = SentenceSurgeryItem(
                        label = sg.optString("label"),
                        before = sg.optString("before"),
                        diagnosis = sg.optString("diagnosis"),
                        after = sg.optString("after"),
                        steps = sg.getJSONArray("steps").toStringList(),
                        beforeSpans = sg.toRoleSpans("beforeSpans", sg.optString("before")),
                        afterSpans = sg.toRoleSpans("afterSpans", sg.optString("after")),
                        stepSpanLinks = sg.toStepSpanLinks(),
                        stepWhys = sg.optJSONArray("stepWhys").toStringList()
                    ),
                    motionSpec = UnitVisualMotionSpec(
                        style = runCatching { UnitVisualMotionStyle.valueOf(motion.getString("style")) }
                            .getOrDefault(UnitVisualMotionStyle.FLOW), // F2 2 Dec 2026 (Instinct): unknown style falls back
                        pulseDurationMs = motion.getInt("pulseDurationMs"),
                        flowDurationMs = motion.getInt("flowDurationMs"),
                        revealDurationMs = motion.getInt("revealDurationMs"),
                        staggerDelayMs = motion.getInt("staggerDelayMs"),
                        revealOrder = revealOrderIndices,
                        highlightSequence = highlightIndices
                    ),
                    recallPoints = d.optJSONArray("recallPoints").toStringList(),
                    summaryNodes = d.optJSONArray("summaryNodes").toStringList()
                )
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping visual deck $uId: ${e.message}")
                }
            }
        }

        return visualDecksByUnit
    }

    private fun parseUnits(
        root: JSONObject,
        stages: List<String>,
        bookBridgesByUnit: Map<String, BookBridgeInfo>,
        episodesByUnit: Map<String, ListeningEpisodeInfo>,
        videosByUnit: Map<String, UnitVideoInfo>,
        visualDecksByUnit: Map<String, UnitVisualDeck>
    ): UnitsParseResult {
        // 4. All Communicative Curriculum Units across Stages 0..6
        val unitsArr = root.getJSONArray("curriculumUnits")
        val units = mutableListOf<RepoCurriculumUnit>()
        val unitVocabCards = mutableListOf<C1VocabCard>()
        val unitQuizItems = mutableListOf<C1QuizItem>()

        for (i in 0 until unitsArr.length()) {
            // D5 (29 Nov 2026): one bad unit used to fail the whole bundle.
            // Compile-fix lane D (29 Nov 2026): `u`/`id` are try-local, so
            // the catch below cannot see them — keep the id in a hoisted var.
            var unitIdForLog = "?"
            try {
            val u = unitsArr.getJSONObject(i)
            val id = u.getString("id")
            unitIdForLog = id
            // D29 (29 Nov 2026): a string stage silently became 0 via optInt
            // and a negative stage crashed mapUnitToPillar (negative index).
            val stage = when (val rawStage = u.opt("stage")) {
                is Number -> rawStage.toInt().coerceAtLeast(0)
                null -> 0
                else -> {
                    Log.w(TAG, "Unit ${u.optString("id", "?")} has non-numeric stage $rawStage; using 0.")
                    0
                }
            }
            val title = u.getString("title")
            val stageTitle = stages.getOrElse(stage) { "Stufe $stage" }
            val mappedPillar = mapUnitToPillar(id, stage)

            val ctxJson = u.getJSONObject("contexts")
            val contextsMap = ContextTrack.entries.associateWith { tr ->
                ctxJson.optString(tr.id, "")
            }

            val cObj = u.optJSONObject("content") ?: continue
            val content = RepoUnitContent(
                reading = cObj.optString("reading"),
                listening = cObj.optString("listening"),
                expressions = cObj.optJSONArray("expressions").toStringList(),
                grammar = cObj.optString("grammar"),
                question = cObj.optString("question"),
                options = cObj.optJSONArray("options").toStringList(),
                correctOption = cObj.optInt("correctOption", 0),
                explanation = cObj.optString("explanation"),
                controlledPrompt = cObj.optString("controlledPrompt"),
                controlledModel = cObj.optString("controlledModel"),
                speaking = cObj.optString("speaking"),
                interaction = cObj.optString("interaction"),
                writing = cObj.optString("writing"),
                transfer = cObj.optString("transfer"),
                feedback = cObj.optString("feedback"),
                readingTitle = cObj.optString("readingTitle", title),
                readingProvenance = cObj.optString("readingProvenance", "KI-generiert"),
                readingQuestions = cObj.optJSONArray("readingQuestions")?.let { questions ->
                    (0 until questions.length()).mapNotNull { index ->
                        val q = questions.optJSONObject(index) ?: return@mapNotNull null
                        // D5/D15 (29 Nov 2026): one bad question used to fail
                        // the whole unit (require throws). Skip it instead.
                        runCatching {
                            val options = q.getJSONArray("options").toStringList()
                            val answer = q.getInt("correctIndex")
                            require(options.size == 4 && options.distinct().size == 4 && answer in options.indices)
                            ReadingComprehensionTask(q.optString("type", "Leseverstehen"), q.getString("question"),
                                options, answer, q.getString("explanation"))
                        }.onFailure { Log.w(TAG, "Skipping reading question in unit $id: ${it.message}") }.getOrNull()
                    }
                }.orEmpty(),
                readingGlosses = cObj.toReadingGlosses()
            )

            val deck = visualDecksByUnit[id]
            val bookBridge = bookBridgesByUnit[id]
            val episode = episodesByUnit[id]
            val video = videosByUnit[id]

            val unit = RepoCurriculumUnit(
                id = id,
                stage = stage,
                stageTitle = stageTitle,
                title = title,
                objectives = u.optJSONArray("objectives").toStringList(),
                contexts = contextsMap,
                prerequisites = u.optJSONArray("prerequisites").toStringList(),
                mappedPillar = mappedPillar,
                content = content,
                visualDeck = deck,
                bookBridge = bookBridge,
                listeningEpisode = episode,
                video = video,
                subjectTrack = u.optString("subjectTrack").takeIf { it.isNotBlank() }
                    ?.let { runCatching { ContextTrack.valueOf(it) }.getOrNull() }
            )
            units.add(unit)

            // Keep the source passage with older comprehension questions: many refer to it.
            // New c1x questions were deliberately authored to stand alone.
            if (content.options.size >= 4) {
                // D15 (29 Nov 2026): coerceIn silently remapped an
                // out-of-range authored answer onto option 3. Skip the quiz
                // item instead; the unit itself still loads.
                if (content.correctOption in content.options.take(4).indices) {
                    unitQuizItems.add(
                        C1QuizItem(
                            id = "uquiz_$id",
                            pillar = mappedPillar,
                            difficulty = if (content.readingQuestions.isNotEmpty()) 3 else (stage / 2 + 1).coerceIn(1, 4),
                            archetype = mapStageToArchetype(stage),
                            promptDe = content.question,
                            contextSnippet = "[${content.readingProvenance} · $title] ${content.reading}",
                            options = content.options.take(4),
                            correctIndex = content.correctOption,
                            visualDiagram = mapPillarDiagram(mappedPillar),
                            explanationDe = content.explanation,
                            explanationEn = content.grammar,
                            trapNote = content.feedback,
                            isAiGenerated = true,
                            assessedSkillId = "READING",
                            sourceResourceTitle = content.readingTitle,
                            sourceResourceAccessNote = content.readingProvenance
                        )
                    )
                } else {
                    Log.w(TAG, "Skipping unit quiz for $id: correctOption ${content.correctOption} out of range.")
                }
            }

            // Additional passage-specific checks use the same passage, never an unrelated RSS teaser.
            content.readingQuestions.drop(1).forEachIndexed { questionIndex, q ->
                unitQuizItems.add(C1QuizItem(
                    id = "uquiz_${id}_${questionIndex + 1}", pillar = mappedPillar,
                    difficulty = 3, archetype = ErrorArchetype.REGISTER_COLLOCATION,
                    promptDe = q.question, contextSnippet = "[${content.readingProvenance} · $title] ${content.reading}",
                    options = q.options, correctIndex = q.correctIndex,
                    visualDiagram = mapPillarDiagram(mappedPillar), explanationDe = q.explanation,
                    explanationEn = q.explanation, trapNote = "Begründe deine Antwort mit einer Textstelle.",
                    isAiGenerated = true, assessedSkillId = "READING",
                    sourceResourceTitle = content.readingTitle, sourceResourceAccessNote = content.readingProvenance
                ))
            }

            // Convert top C1 Redemittel from each unit into SRS vocabulary cards
            content.expressions.take(2).forEachIndexed { expIdx, expr ->
                val generalTransform = deck?.contextTransforms?.get(ContextTrack.GENERAL)
                unitVocabCards.add(
                    C1VocabCard(
                        id = "uvoc_${id}_$expIdx",
                        pillar = mappedPillar,
                        expression = expr,
                        grammarTag = bookBridge?.shortBookBadge ?: "Stufe $stage Redemittel",
                        register = title,
                        meaningEn = unit.objectives.firstOrNull() ?: stageTitle,
                        exampleDe = if (id.startsWith("c1x-")) expr else generalTransform?.c1Phrase ?: content.controlledModel,
                        trapWarning = generalTransform?.let { "Vermeiden (${it.avoidLabel}): „${it.avoidPhrase}“" } ?: content.grammar,
                        visualHint = deck?.visualHook ?: stageTitle,
                        diagramType = mapPillarDiagram(mappedPillar)
                    )
                )
            }
            } catch (e: Exception) {
                Log.w(TAG, "Skipping curriculum unit $unitIdForLog: ${e.message}")
            }
        }

        return UnitsParseResult(units, unitVocabCards, unitQuizItems)
    }

    private fun parseRepoVocab(root: JSONObject): VocabParseResult {
        // 5. Active Vocabulary from learningData.ts + Football U15 Coach Terms
        val repoVocab = mutableListOf<C1VocabCard>()
        val vocArr = root.optJSONArray("activeVocabulary") ?: JSONArray()
        for (i in 0 until vocArr.length()) {
            // D5 (29 Nov 2026): one bad card used to fail the whole bundle.
            try {
                val v = vocArr.getJSONObject(i)
                repoVocab.add(
                    C1VocabCard(
                        id = v.getString("id"),
                        pillar = C1Pillar.NOMEN_VERB,
                        expression = v.optString("expression"),
                        grammarTag = v.optString("type"),
                        register = v.optString("domain"),
                        meaningEn = v.optString("meaningDe"),
                        exampleDe = v.optString("naturalExample"),
                        trapWarning = "Statt B2/umgangssprachlich: „${v.optString("informalOrClunkyEquivalent")}“ · Einsatz: ${v.optString("requiredInContext")}",
                        visualHint = v.optString("requiredInContext"),
                        diagramType = VisualDiagramType.COLLOCATION_NETWORK
                    )
                )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping vocab card #$i: ${e.message}")
            }
        }

        val fcObj = root.optJSONObject("footballCoachU15Data")
        val footballScenarios = mutableListOf<FootballTacticalScenario>()
        if (fcObj != null) {
            val termsArr = fcObj.optJSONArray("terms") ?: JSONArray()
            for (i in 0 until termsArr.length()) {
                try {
                    val t = termsArr.getJSONObject(i)
                    repoVocab.add(
                        C1VocabCard(
                            id = t.getString("id"),
                            pillar = C1Pillar.MODALPARTIKELN,
                            expression = t.optString("term"),
                            grammarTag = "Fußball U15 · ${t.optString("category")}",
                            register = "Platzkommando & Taktik",
                            meaningEn = t.optString("tacticalMeaning"),
                            exampleDe = t.optString("pitchCommand"),
                            trapWarning = "Nicht unpräzise rufen: „${t.optString("avoidInstead")}“",
                            visualHint = "U15 Coaching-Ruf auf dem Platz",
                            diagramType = VisualDiagramType.TEKAMOLO_PIPELINE
                        )
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping football term #$i: ${e.message}")
                }
            }
            val scenArr = fcObj.optJSONArray("scenarios") ?: JSONArray()
            for (i in 0 until scenArr.length()) {
                try {
                    val sc = scenArr.getJSONObject(i)
                    val options = sc.getJSONArray("options").toStringList()
                    val correctIndex = sc.optInt("correctIndex", 0)
                    // D15 (29 Nov 2026): an unchecked correctIndex either
                    // crashes scoring or grades a wrong option correct.
                    require(options.isNotEmpty()) { "Football scenario ${sc.optString("id")} has no options." }
                    require(options.distinct().size == options.size) { "Football scenario ${sc.optString("id")} has duplicate options." }
                    require(correctIndex in options.indices) { "Football scenario ${sc.optString("id")} correctIndex $correctIndex out of range." }
                    footballScenarios.add(
                        FootballTacticalScenario(
                            id = sc.getString("id"),
                            title = sc.optString("title"),
                            matchPhase = sc.optString("matchPhase"),
                            situationDescription = sc.optString("situationDescription"),
                            options = options,
                            correctIndex = correctIndex,
                            coachingExplanation = sc.optString("coachingExplanation"),
                            keyCommandToShout = sc.optString("keyCommandToShout")
                        )
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping football scenario #$i: ${e.message}")
                }
            }
        }

        return VocabParseResult(repoVocab, footballScenarios)
    }

    private fun parseTrackScenarios(root: JSONObject): List<TrackRoleplayScenario> {
        // 5b. Coaching-track branching roleplay scenarios (doc 1 §9 P1),
        // including the scene-player fields (scene, dialogue lines, speaking step)
        val trackScenarios = mutableListOf<TrackRoleplayScenario>()
        val tsArr = root.optJSONArray("trackRoleplayScenarios") ?: JSONArray()
        for (i in 0 until tsArr.length()) {
            // D5 (29 Nov 2026): one bad scenario used to fail the whole bundle.
            try {
            val s = tsArr.getJSONObject(i)
            val optArr = s.getJSONArray("options")
            val dlgArr = s.optJSONArray("dialogueLines") ?: JSONArray()
            val dialogueLines = (0 until dlgArr.length()).map { d ->
                val line = dlgArr.getJSONObject(d)
                val tapArr = line.optJSONArray("tappableWords") ?: JSONArray()
                TrackDialogueLine(
                    speakerName = line.optString("speakerName"),
                    textDe = line.optString("textDe"),
                    speakerCharacterId = line.optString("speakerCharacterId"),
                    tappableWords = (0 until tapArr.length()).map { w ->
                        val tap = tapArr.getJSONObject(w)
                        TappableWord(
                            word = tap.optString("word"),
                            meaningDe = tap.optString("meaningDe")
                        )
                    }
                )
            }
            val spObj = s.optJSONObject("speakingStep")
            trackScenarios.add(
                TrackRoleplayScenario(
                    id = s.getString("id"),
                    contextTrack = ContextTrack.fromId(s.optString("contextTrack")),
                    institutionBadge = s.optString("institutionBadge"),
                    interlocutorName = s.optString("interlocutorName"),
                    interlocutorRole = s.optString("interlocutorRole"),
                    initialPromptDe = s.optString("initialPromptDe"),
                    arcBeat = s.optInt("arcBeat", 0),
                    arcBeatTitleDe = s.optString("arcBeatTitleDe"),
                    sceneTitleDe = s.optString("sceneTitleDe"),
                    sceneSettingDe = s.optString("sceneSettingDe"),
                    dialogueLines = dialogueLines,
                    speakingStep = spObj?.let {
                        TrackSpeakingStep(
                            instructionDe = it.optString("instructionDe"),
                            targetSentenceDe = it.optString("targetSentenceDe")
                        )
                    },
                    options = (0 until optArr.length()).map { o ->
                        val opt = optArr.getJSONObject(o)
                        TrackRoleplayOption(
                            id = opt.getString("id"),
                            textDe = opt.optString("textDe"),
                            quality = runCatching {
                                TrackBranchQuality.valueOf(opt.optString("quality"))
                            }.getOrDefault(TrackBranchQuality.INFORMAL_WEAK),
                            counterpartReactionDe = opt.optString("counterpartReactionDe"),
                            technicalRationaleDe = opt.optString("technicalRationaleDe")
                        )
                    }
                )
            )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping track roleplay scenario #$i: ${e.message}")
            }
        }

        return trackScenarios
    }

    private fun parseTrackCharacters(root: JSONObject): List<TrackCharacter> {
        // 5c-i. Stable character identities for the scene player
        // (consistent art + voice per character across scenes)
        val trackCharacters = mutableListOf<TrackCharacter>()
        val chArr = root.optJSONArray("trackCharacters") ?: JSONArray()
        for (i in 0 until chArr.length()) {
            // D5 (29 Nov 2026): one bad character used to fail the whole bundle.
            try {
                val c = chArr.getJSONObject(i)
                trackCharacters.add(
                    TrackCharacter(
                        characterId = c.getString("characterId"),
                        contextTrack = c.optString("contextTrack"),
                        nameDe = c.optString("nameDe"),
                        roleDe = c.optString("roleDe"),
                        isRecurring = c.optBoolean("isRecurring", false),
                        displayNames = (c.optJSONArray("displayNames") ?: JSONArray()).toStringList(),
                        visualDescriptionEn = c.optString("visualDescriptionEn"),
                        voiceKey = c.optString("voiceKey"),
                        voiceToneNotesDe = c.optString("voiceToneNotesDe"),
                        isAiGenerated = c.optBoolean("isAiGenerated", true)
                    )
                )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping track character #$i: ${e.message}")
            }
        }

        return trackCharacters
    }

    private fun parseStoryArcs(root: JSONObject): List<TrackStoryArc> {
        // 5c. Track story arcs: one continuing character per coaching track
        val storyArcs = mutableListOf<TrackStoryArc>()
        val arcArr = root.optJSONArray("trackStoryArcs") ?: JSONArray()
        for (i in 0 until arcArr.length()) {
            // D5 (29 Nov 2026): one bad arc used to fail the whole bundle.
            try {
                val a = arcArr.getJSONObject(i)
                storyArcs.add(
                    TrackStoryArc(
                        contextTrack = ContextTrack.fromId(a.optString("contextTrack")),
                        protagonistRoleDe = a.optString("protagonistRoleDe"),
                        recurringCharacterDe = a.optString("recurringCharacterDe"),
                        arcTitleDe = a.optString("arcTitleDe"),
                        arcSummaryDe = a.optString("arcSummaryDe"),
                        beats = a.optJSONArray("beats").let { arr ->
                            if (arr == null) emptyList()
                            else (0 until arr.length()).map { b ->
                                arr.getJSONObject(b).optString("scenarioId")
                            }.filter { it.isNotBlank() }
                        },
                        isAiGenerated = a.optBoolean("isAiGenerated", true)
                    )
                )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping track story arc #$i: ${e.message}")
            }
        }

        return storyArcs
    }

    private fun parseConversations(root: JSONObject): List<ConversationScenarioItem> {
        // 6. Conversation Simulator Scenarios (with Unexpected Interruptions)
        val conversations = mutableListOf<ConversationScenarioItem>()
        val convArr = root.optJSONArray("conversations") ?: JSONArray()
        for (i in 0 until convArr.length()) {
            // D5 (29 Nov 2026): one bad scenario used to fail the whole bundle.
            try {
            val c = convArr.getJSONObject(i)
            val turnsArr = c.optJSONArray("turns") ?: JSONArray()
            val turns = (0 until turnsArr.length()).map { idx ->
                val tr = turnsArr.getJSONObject(idx)
                ConversationTurnItem(
                    partnerSpeech = tr.optString("partnerSpeech"),
                    expectedUserRolePrompt = tr.optString("expectedUserRolePrompt"),
                    suggestedC1Connectors = tr.optJSONArray("suggestedC1Connectors").toStringList(),
                    targetRegister = tr.optString("targetRegister")
                )
            }
            val intrObj = c.optJSONObject("unexpectedInterruption")
            val intr = intrObj?.let {
                UnexpectedInterruptionItem(
                    triggerAfterSecond = it.optInt("triggerAfterSecond", 5),
                    partnerInterruptSpeech = it.optString("partnerInterruptSpeech"),
                    reactionObjective = it.optString("reactionObjective")
                )
            }
            conversations.add(
                ConversationScenarioItem(
                    id = c.getString("id"),
                    title = c.optString("title"),
                    rolePartner = c.optString("rolePartner"),
                    environment = c.optString("environment"),
                    openingStatement = c.optString("openingStatement"),
                    turns = turns,
                    unexpectedInterruption = intr,
                    evaluationFocus = c.optString("evaluationFocus")
                )
            )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping conversation scenario #$i: ${e.message}")
            }
        }

        return conversations
    }

    private fun parseMediations(root: JSONObject): List<MediationScenarioItem> {
        // 7. Mediation Scenarios
        val mediations = mutableListOf<MediationScenarioItem>()
        val medArr = root.optJSONArray("mediationTasks") ?: JSONArray()
        for (i in 0 until medArr.length()) {
            // D5 (29 Nov 2026): one bad task used to fail the whole bundle.
            try {
            val m = medArr.getJSONObject(i)
            mediations.add(
                MediationScenarioItem(
                    id = m.getString("id"),
                    title = m.optString("title"),
                    mediationType = m.optString("mediationType"),
                    sourceMaterial = m.optString("sourceMaterial"),
                    recipientContext = m.optString("recipientContext"),
                    criticalPitfallsToAvoid = m.optJSONArray("criticalPitfallsToAvoid").toStringList(),
                    targetReformulationModel = m.optString("targetReformulationModel"),
                    cefrDescriptor = m.optString("cefrDescriptor"),
                    targetRegister = m.optString("targetRegister", "neutral")
                )
            )
            } catch (e: Exception) {
                Log.w(TAG, "Skipping mediation task #$i: ${e.message}")
            }
        }

        return mediations
    }

    private fun parseDiagQuiz(root: JSONObject): List<C1QuizItem> {
        // 8. Repo Diagnostic Tasks (Full + Grammar/Vocab)
        val diagQuiz = mutableListOf<C1QuizItem>()
        val allDiagArrays = listOf(
            root.optJSONArray("diagnosticTasksFull"),
            root.optJSONArray("diagnosticTasksGrammarVocab")
        )
        allDiagArrays.filterNotNull().forEach { arr ->
            for (i in 0 until arr.length()) {
                // D5/D15 (29 Nov 2026): one bad diagnostic used to fail the
                // whole bundle, and coerceIn silently remapped an
                // out-of-range authored answer onto option 3. Skip it instead.
                try {
                val d = arr.getJSONObject(i)
                val opts = d.optJSONArray("multipleChoiceOptions").toStringList()
                if (opts.size >= 4) {
                    val correctOptionIndex = d.optInt("correctOptionIndex", 0)
                    require(opts.distinct().size == opts.size) { "Diagnostic ${d.optString("id")} has duplicate options." }
                    require(correctOptionIndex in opts.take(4).indices) { "Diagnostic ${d.optString("id")} correctOptionIndex $correctOptionIndex out of range." }
                    val skillCat = d.optString("skillCategory")
                    val pillar = mapSkillCategoryToPillar(skillCat)
                    // 29 Nov 2026 (lane 3a): Hörverstehen items carry their
                    // spoken text (`spokenAudioText`) — it is the audio of
                    // the exercise, not context. Keep it as its own field
                    // so the listening layout can play it; only
                    // non-listening items keep the old quoted embedding.
                    val isListening = skillCat == "HOERVERSTEHEN"
                    val spoken = d.optString("spokenAudioText").takeIf { it.isNotBlank() && it != "null" }
                    val snippet = buildString {
                        append(d.optString("contextDe"))
                        if (spoken != null && !isListening) {
                            append("\n„")
                            append(spoken)
                            append("“")
                        }
                    }
                    diagQuiz.add(
                        C1QuizItem(
                            id = "repo_${d.getString("id")}",
                            pillar = pillar,
                            difficulty = if (skillCat == "GRAMMATIK" || skillCat == "MEDIATION") 3 else 2,
                            archetype = mapSkillCategoryToArchetype(skillCat),
                            promptDe = d.optString("promptText"),
                            contextSnippet = snippet,
                            options = opts.take(4),
                            correctIndex = correctOptionIndex,
                            visualDiagram = mapPillarDiagram(pillar),
                            explanationDe = d.optString("analysisRationaleDe"),
                            explanationEn = d.optString("headlineDe"),
                            trapNote = d.optString("dialectNote").takeIf { it.isNotBlank() && it != "null" }
                                ?: "Ziel-Antwortlatenz: < ${d.optInt("maxLatencyBenchmarkSeconds", 4)}s",
                            spokenAudioText = if (isListening) spoken else null
                        )
                    )
                }
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping repo diagnostic #$i: ${e.message}")
                }
            }
        }

        return diagQuiz
    }


    private fun mapUnitToPillar(unitId: String, stage: Int): C1Pillar = when {
        unitId.contains("register") || unitId.contains("data") || unitId.contains("revise") -> C1Pillar.NOMINALISIERUNG
        unitId.contains("mediate") || unitId.contains("uncertainty") || unitId.contains("summarise") -> C1Pillar.KONJUNKTIV
        unitId.contains("explain") || unitId.contains("present") || unitId.contains("retrieve") -> C1Pillar.SATZGEFUEGE
        unitId.contains("agree") || unitId.contains("negotiate") || unitId.contains("specialist") -> C1Pillar.NOMEN_VERB
        unitId.contains("repair") || unitId.contains("deescalate") || unitId.contains("nuance") || unitId.contains("spontaneous") -> C1Pillar.MODALPARTIKELN
        stage >= 4 || unitId.contains("argument") || unitId.contains("justify") || unitId.contains("disagree") -> C1Pillar.RHETORIK
        // D29 (29 Nov 2026): stage % size is negative for a negative stage
        // (Kotlin % keeps the sign) and would crash with IndexOutOfBounds.
        // floorMod maps any stage onto a valid pillar; the caller also
        // coerces negative stages to 0, so this is belt and braces.
        else -> C1Pillar.entries[Math.floorMod(stage, C1Pillar.entries.size)]
    }

    private fun mapStageToArchetype(stage: Int): ErrorArchetype = when (stage) {
        0, 1 -> ErrorArchetype.WORD_ORDER_KLAMMER
        2 -> ErrorArchetype.CASE_GOVERNMENT
        3 -> ErrorArchetype.REGISTER_COLLOCATION
        4 -> ErrorArchetype.MOOD_MODALITY
        else -> ErrorArchetype.PARTICIPLE_AGREEMENT
    }

    private fun mapSkillCategoryToPillar(skill: String): C1Pillar = when (skill) {
        "GRAMMATIK" -> C1Pillar.NOMINALISIERUNG
        "MEDIATION" -> C1Pillar.KONJUNKTIV
        "LESEVERSTEHEN", "HOERVERSTEHEN" -> C1Pillar.SATZGEFUEGE
        "WORTSCHATZ" -> C1Pillar.NOMEN_VERB
        "INTERAKTION", "SPONTANES_SPRECHEN", "AUSSPRACHE_PROSODIE" -> C1Pillar.MODALPARTIKELN
        else -> C1Pillar.RHETORIK
    }

    private fun mapSkillCategoryToArchetype(skill: String): ErrorArchetype = when (skill) {
        "GRAMMATIK" -> ErrorArchetype.CASE_GOVERNMENT
        "WORTSCHATZ" -> ErrorArchetype.REGISTER_COLLOCATION
        "MEDIATION" -> ErrorArchetype.MOOD_MODALITY
        "INTERAKTION", "SPONTANES_SPRECHEN" -> ErrorArchetype.WORD_ORDER_KLAMMER
        else -> ErrorArchetype.PARTICIPLE_AGREEMENT
    }

    private fun mapPillarDiagram(pillar: C1Pillar): VisualDiagramType = when (pillar) {
        C1Pillar.NOMINALISIERUNG -> VisualDiagramType.NOMINAL_TRANSFORM_FLOW
        C1Pillar.KONJUNKTIV -> VisualDiagramType.KONJUNKTIV_SPECTRUM
        C1Pillar.SATZGEFUEGE -> VisualDiagramType.SENTENCE_BRACKET_ARCH
        C1Pillar.NOMEN_VERB -> VisualDiagramType.COLLOCATION_NETWORK
        C1Pillar.ADJEKTIV_NOMEN -> VisualDiagramType.COLLOCATION_NETWORK
        C1Pillar.VERB_ADVERB -> VisualDiagramType.COLLOCATION_NETWORK
        C1Pillar.MODALPARTIKELN -> VisualDiagramType.MODAL_PARTICLE_MATRIX
        C1Pillar.RHETORIK -> VisualDiagramType.ARGUMENT_PYRAMID
    }

    /** Optional grammar-role spans; every span must literally occur in its sentence. */
    private fun JSONObject.toStepSpanLinks(): List<SurgeryStepSpanLink> {
        val arr = optJSONArray("stepSpans") ?: return emptyList()
        val steps = getJSONArray("steps")
        require(arr.length() == steps.length()) { "stepSpans must align with surgery steps." }
        val beforeTexts = toRoleSpans("beforeSpans", optString("before")).map { it.text }.toSet()
        val afterTexts = toRoleSpans("afterSpans", optString("after")).map { it.text }.toSet()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val link = SurgeryStepSpanLink(
                before = o.optJSONArray("before").toStringList(),
                after = o.optJSONArray("after").toStringList()
            )
            require(link.before.all { it in beforeTexts }) { "stepSpans before text must be an existing beforeSpan." }
            require(link.after.all { it in afterTexts }) { "stepSpans after text must be an existing afterSpan." }
            link
        }
    }

    private fun JSONObject.toRoleSpans(key: String, sentence: String): List<SentenceRoleSpan> {
        val arr = optJSONArray(key) ?: return emptyList()
        // 2 Dec 2026 (Instinct, audit F3): a span with an unknown role token is skipped, the rest of the deck survives.
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val role = runCatching { GrammarRole.valueOf(o.getString("role")) }.getOrNull()
                ?: return@mapNotNull null
            val span = SentenceRoleSpan(o.getString("text"), role)
            require(sentence.contains(span.text)) { "Role span '${span.text}' not found in surgery sentence." }
            span
        }
    }

    private fun JSONObject.toReadingGlosses(): List<ReadingGloss> {
        val arr = optJSONArray("readingGlosses") ?: return emptyList()
        val passage = optString("reading")
        return (0 until arr.length()).mapNotNull { i ->
            // D5 (29 Nov 2026): one gloss not found in the passage used to
            // fail the whole unit (require). Skip that gloss instead.
            runCatching {
                val o = arr.getJSONObject(i)
                val gloss = ReadingGloss(o.getString("word"), o.getString("explanationDe"))
                require(passage.contains(gloss.word)) { "Reading gloss '${gloss.word}' not found in passage." }
                gloss
            }.onFailure { Log.w(TAG, "Skipping reading gloss: ${it.message}") }.getOrNull()
        }
    }

    private fun parseMediaQuiz(
        obj: JSONObject,
        distractorPool: List<String>,
        unitId: String
    ): List<MediaQuizQuestion> {
        val arr = obj.optJSONArray("quiz") ?: return emptyList()
        val legacyQuestions = (0 until arr.length()).mapNotNull { i ->
            val pair = arr.optJSONArray(i) ?: return@mapNotNull null
            val question = pair.optString(0).trim()
            val answer = pair.optString(1).trim()
            if (question.isEmpty() || answer.isEmpty()) null else question to answer
        }
        if (legacyQuestions.isNotEmpty()) {
            return legacyQuestions.mapNotNull { (question, answer) ->
                // D5/D15 (29 Nov 2026): a question with too few distinct
                // distractors used to fail the whole quiz (require). Skip it.
                runCatching {
                    val usedOptions = mutableSetOf(answer.lowercase())
                    val distractors = distractorPool.asSequence()
                        .map(String::trim)
                        .filter(String::isNotEmpty)
                        .filter { usedOptions.add(it.lowercase()) }
                        .take(3)
                        .toList()
                    require(distractors.size == 3) {
                        "Legacy listening quiz for $unitId does not have three distinct distractors."
                    }
                    val options = listOf(answer) + distractors
                    MediaQuizQuestion(
                        question = question,
                        options = options,
                        correctIndex = 0,
                        explanation = answer
                    )
                }.onFailure { Log.w(TAG, "Skipping legacy media quiz question in $unitId: ${it.message}") }.getOrNull()
            }.map { it.shuffledOptions() }
        }
        return (0 until arr.length()).mapNotNull { i ->
            val q = arr.optJSONObject(i) ?: return@mapNotNull null
            // D5/D15 (29 Nov 2026): one bad question used to fail the whole
            // quiz, and duplicate options made indexOf resolve the answer to
            // the wrong slot. Skip invalid questions; keep the authored index
            // (padding only appends, so existing indices never move).
            runCatching {
                val baseOpts = q.getJSONArray("options").toStringList().toMutableList()
                val correct = q.getInt("correctIndex")
                require(baseOpts.isNotEmpty()) { "Media quiz for $unitId has no options." }
                require(baseOpts.distinct().size == baseOpts.size) { "Media quiz for $unitId has duplicate options." }
                require(correct in baseOpts.indices) { "Media quiz correctIndex out of range." }
                val used = baseOpts.map { it.trim().lowercase() }.toMutableSet()
                val poolIter = distractorPool.asSequence()
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .filter { used.add(it.lowercase()) }
                    .iterator()
                while (baseOpts.size < 4 && poolIter.hasNext()) {
                    baseOpts.add(poolIter.next())
                }
                MediaQuizQuestion(
                    question = q.getString("question"),
                    options = baseOpts,
                    correctIndex = correct,
                    explanation = q.optString("explanation", "")
                )
            }.onFailure { Log.w(TAG, "Skipping media quiz question in $unitId: ${it.message}") }.getOrNull()
        }.map { it.shuffledOptions() }
    }

    private fun mediaQuizAnswers(obj: JSONObject): List<String> {
        val arr = obj.optJSONArray("quiz") ?: return emptyList()
        return buildList {
            // Prefer topically related distractors: the episode's own key terms
            // make better distractors than unrelated answers from other episodes.
            obj.optJSONArray("keyTerms")?.let { kt ->
                for (i in 0 until kt.length()) {
                    val entry = kt.opt(i)
                    val term = when (entry) {
                        is org.json.JSONArray -> entry.optString(0).trim()
                        is String -> entry.trim()
                        else -> ""
                    }
                    if (term.isNotBlank()) add(term)
                }
            }
            for (i in 0 until arr.length()) {
                val pair = arr.optJSONArray(i)
                if (pair != null) {
                    pair.optString(1).trim().takeIf(String::isNotEmpty)?.let(::add)
                    continue
                }
                val question = arr.optJSONObject(i) ?: continue
                val options = question.optJSONArray("options") ?: continue
                val correctIndex = question.optInt("correctIndex", -1)
                if (correctIndex in 0 until options.length()) {
                    options.optString(correctIndex).trim().takeIf(String::isNotEmpty)?.let(::add)
                }
            }
        }
    }

    private fun JSONArray?.toKeyTerms(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            val item = opt(index)
            val term = when (item) {
                is JSONArray -> item.optString(0)
                is JSONObject -> item.optString("term")
                null -> ""
                else -> item.toString()
            }.trim()
            term.takeIf(String::isNotEmpty)
        }
    }

}
