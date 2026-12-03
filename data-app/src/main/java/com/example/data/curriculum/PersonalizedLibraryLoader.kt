package com.example.data.curriculum

import android.content.Context
import android.util.Log
import com.example.data.json.toStringList
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.BatchValidationReport
import com.example.domain.model.C1VocabCard
import com.example.domain.model.ComprehensionProbe
import com.example.domain.model.ContentAuditReport
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.PersonalizedLibraryBundle
import com.example.domain.model.RegisterAlternative
import com.example.domain.model.ScenarioFamily
import com.example.domain.model.SpeakerPersona
import com.example.domain.model.SpeechReductionPair
import com.example.domain.model.TranscriptTurn
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualDiagramType
import com.example.domain.model.VisualSceneType
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

object PersonalizedLibraryLoader {
    private const val TAG = "PersonalizedLibraryLoader"

    @Volatile
    private var cached: PersonalizedLibraryBundle? = null

    fun load(context: Context? = null): PersonalizedLibraryBundle {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            // D5 (29 Nov 2026): a malformed library file used to throw and
            // take the whole library down. A broken file now serves an empty
            // base bundle (the year expansion still merges in below); bad
            // entries are skipped per entry (see parse/parseExercisesArray).
            // The fallback is NOT cached: a later call retries the parse.
            val parsed = runCatching {
                val raw = readJson(context)
                parse(JSONObject(raw))
            }.onFailure {
                Log.w(TAG, "Personalized library unreadable, serving empty base library: ${it.message}", it)
            }
            val baseBundle = parsed.getOrDefault(emptyBundle())
            val expansion = YearExpansionLoader.load(context)

            val mergedFamilies = (baseBundle.scenarioFamilies + expansion.extraFamilies)
                .distinctBy { it.id }
            val allExercises = baseBundle.exercises + expansion.extraExercises
            val mergedExercises = allExercises.distinctBy { it.id }

            val mergedReport = baseBundle.validationReport.copy(
                batchName = "Übungsbibliothek · Bestandsaufnahme",
                totalExercises = mergedExercises.size,
                scenarioFamiliesCount = mergedFamilies.size,
                skillsCovered = mergedExercises.groupingBy { it.skill }.eachCount(),
                contextDistribution = mergedExercises.groupingBy { it.context }.eachCount(),
                difficultyDistribution = mergedExercises.groupingBy { it.difficulty }.eachCount(),
                duplicatesDetected = allExercises.size - mergedExercises.size,
                missingAudioAssets = mergedExercises.filter {
                    it.audioRequirements.nativeAudioAsset.isBlank() ||
                        it.audioRequirements.nativeAudioAsset == "MISSING_NATIVE_AUDIO"
                }.map { it.id },
                integrationStatus = "Übungen geladen; Audio und sprachliche Qualität nicht vollständig geprüft"
            )

            val fullBundle = baseBundle.copy(
                validationReport = mergedReport,
                scenarioFamilies = mergedFamilies,
                exercises = mergedExercises
            )
            // Cache only a successful base parse (even if empty): a failed
            // load retries on the next call instead of poisoning the cache.
            if (parsed.isSuccess) cached = fullBundle
            return fullBundle
        }
    }

    private fun emptyBundle(): PersonalizedLibraryBundle = PersonalizedLibraryBundle(
        contentAudit = ContentAuditReport("", "", emptyList(), emptyList(), emptyList()),
        validationReport = BatchValidationReport(
            "", 0, 0, emptyMap(), emptyMap(), emptyMap(), 0, emptyList(), emptyList(), ""
        ),
        scenarioFamilies = emptyList(),
        exercises = emptyList()
    )

    fun extractContextualExpressionCards(bundle: PersonalizedLibraryBundle): List<C1VocabCard> {
        val out = mutableListOf<C1VocabCard>()
        for (ex in bundle.exercises) {
            val diag = when (ex.visualSceneType) {
                VisualSceneType.PARTICLE_TONE_DIAL, VisualSceneType.RECEIPT_REGISTER_MORPH -> VisualDiagramType.MODAL_PARTICLE_MATRIX
                VisualSceneType.POWERTRAIN_SIGNAL_FLOW -> VisualDiagramType.NOMINAL_TRANSFORM_FLOW
                VisualSceneType.FUNINO_PITCH_SPLIT -> VisualDiagramType.TEKAMOLO_PIPELINE
                else -> VisualDiagramType.SENTENCE_BRACKET_ARCH
            }
            val topExpr = ex.usefulExpressions.firstOrNull() ?: ex.delayedRetrievalTarget
            out += C1VocabCard(
                id = "pf_voc_${ex.id}",
                pillar = ex.mappedPillar,
                expression = topExpr,
                grammarTag = "${ex.difficulty} · ${ex.skill.replace('_', ' ')}",
                register = ex.subRegister,
                meaningEn = ex.learningObjective,
                exampleDe = ex.acceptableAlternatives.firstOrNull()?.text ?: topExpr,
                trapWarning = "Verständliche Basis: „${ex.understandableBaseline.userPhrase}“ — ${ex.understandableBaseline.verdict}",
                visualHint = ex.delayedRetrievalTarget,
                diagramType = diag
            )
            ex.vocabulary.take(2).forEachIndexed { idx, collocation ->
                val altSentence = ex.acceptableAlternatives.getOrNull(idx % ex.acceptableAlternatives.size.coerceAtLeast(1))?.text
                    ?: topExpr
                out += C1VocabCard(
                    id = "pf_col_${ex.id}_$idx",
                    pillar = ex.mappedPillar,
                    expression = collocation,
                    grammarTag = "Kontext-Kollokation · ${ex.difficulty}",
                    register = ex.subRegister,
                    meaningEn = "${ex.title} — ${ex.subskill}",
                    exampleDe = altSentence,
                    trapWarning = ex.correctionGuidance,
                    visualHint = ex.delayedRetrievalTarget,
                    diagramType = diag
                )
            }
        }
        return out
    }

    private fun readJson(context: Context?): String {
        if (context != null) {
            runCatching {
                return context.assets.open("c1_personalized_library.json").bufferedReader().use { it.readText() }
            }
        }
        val candidates = listOf(
            File("app/src/main/assets/c1_personalized_library.json"),
            File("src/main/assets/c1_personalized_library.json"),
            File("/app/applet/app/src/main/assets/c1_personalized_library.json")
        )
        for (f in candidates) {
            if (f.exists()) return f.readText()
        }
        error("c1_personalized_library.json not found")
    }

    private fun parse(root: JSONObject): PersonalizedLibraryBundle {
        // D5 (29 Nov 2026): the audit/report sections are optional here —
        // a file missing one still serves its families and exercises.
        val ca = root.optJSONObject("contentAudit") ?: JSONObject()
        val audit = ContentAuditReport(
            learnerSummary = ca.optString("learnerSummary"),
            provisionalNote = ca.optString("provisionalNote"),
            coveredWell = ca.optJSONArray("coveredWell").toStringList(),
            coveredSuperficially = ca.optJSONArray("coveredSuperficially").toStringList(),
            missingCriticalGaps = ca.optJSONArray("missingCriticalGaps").toStringList()
        )

        val vr = root.optJSONObject("validationReport") ?: JSONObject()
        val report = BatchValidationReport(
            batchName = vr.optString("batchName"),
            totalExercises = vr.optInt("totalExercises", 0),
            scenarioFamiliesCount = vr.optInt("scenarioFamiliesCount", 0),
            skillsCovered = vr.optJSONObject("skillsCovered").toIntMap(),
            contextDistribution = vr.optJSONObject("contextDistribution").toIntMap(),
            difficultyDistribution = vr.optJSONObject("difficultyDistribution").toIntMap(),
            duplicatesDetected = vr.optInt("duplicatesDetected", 0),
            qualityChecksCompleted = vr.optJSONArray("qualityChecksCompleted").toStringList(),
            missingAudioAssets = vr.optJSONArray("missingAudioAssets").toStringList(),
            integrationStatus = vr.optString("integrationStatus")
        )

        val famArr = root.optJSONArray("scenarioFamilies") ?: JSONArray()
        val families = (0 until famArr.length()).mapNotNull { i ->
            val f = famArr.optJSONObject(i) ?: return@mapNotNull null
            runCatching {
                ScenarioFamily(
                    id = f.getString("id"),
                    title = f.optString("title"),
                    priorityRank = f.optInt("priorityRank", i + 1),
                    targetWeakness = f.optString("targetWeakness"),
                    environment = f.optString("environment"),
                    visualTheme = VisualSceneType.fromRaw(f.optString("visualTheme")),
                    description = f.optString("description")
                )
            }.onFailure {
                Log.w(TAG, "Skipping scenario family ${f.optString("id", "?")}: ${it.message}")
            }.getOrNull()
        }

        val exercises = parseExercisesArray(root.optJSONArray("exercises"))

        return PersonalizedLibraryBundle(
            contentAudit = audit,
            validationReport = report,
            scenarioFamilies = families,
            exercises = exercises
        )
    }

    fun parseExercisesArray(exArr: JSONArray?): List<PersonalizedExercise> {
        if (exArr == null) return emptyList()
        return (0 until exArr.length()).mapNotNull { i ->
            val e = exArr.optJSONObject(i) ?: return@mapNotNull null
            // D5 (29 Nov 2026): one bad exercise used to throw and fail the
            // whole library/year expansion. Skip it (logged), keep the rest.
            runCatching {
            val ar = e.optJSONObject("audioRequirements") ?: JSONObject()
            val spArr = e.optJSONArray("speakers") ?: JSONArray()
            val speakers = (0 until spArr.length()).map { si ->
                val s = spArr.getJSONObject(si)
                SpeakerPersona(
                    name = s.optString("name"),
                    role = s.optString("role"),
                    personality = s.optString("personality"),
                    variety = s.optString("variety")
                )
            }
            val trArr = e.optJSONArray("transcriptTurns") ?: JSONArray()
            val turns = (0 until trArr.length()).map { ti ->
                val t = trArr.getJSONObject(ti)
                TranscriptTurn(
                    speaker = t.optString("speaker"),
                    line = t.optString("line"),
                    cue = t.optString("cue")
                )
            }
            val redArr = e.optJSONArray("connectedSpeechReductions") ?: JSONArray()
            val reductions = (0 until redArr.length()).map { ri ->
                val r = redArr.getJSONObject(ri)
                SpeechReductionPair(
                    spoken = r.optString("spoken"),
                    standard = r.optString("standard"),
                    note = r.optString("note")
                )
            }
            val ctArr = e.optJSONArray("comprehensionTasks") ?: JSONArray()
            val compTasks = (0 until ctArr.length()).mapNotNull { ci ->
                val c = ctArr.optJSONObject(ci) ?: return@mapNotNull null
                val options = c.optJSONArray("options").toStringList()
                val correctIndex = c.optInt("correctIndex", 0)
                // D15 (29 Nov 2026): an unchecked correctIndex either crashes
                // scoring or grades a wrong option correct; duplicate options
                // make the answer ambiguous. Skip the probe, keep the exercise.
                if (options.isEmpty() || options.distinct().size != options.size || correctIndex !in options.indices) {
                    Log.w(TAG, "Skipping comprehension task in exercise ${e.optString("id", "?")}: invalid correctIndex $correctIndex for ${options.size} options.")
                    return@mapNotNull null
                }
                ComprehensionProbe(
                    type = c.optString("type"),
                    question = c.optString("question"),
                    options = options,
                    correctIndex = correctIndex,
                    acceptableInterpretations = c.optJSONArray("acceptableInterpretations").toStringList()
                )
            }
            val ub = e.optJSONObject("understandableBaseline") ?: JSONObject()
            val altArr = e.optJSONArray("acceptableAlternatives") ?: JSONArray()
            val alts = (0 until altArr.length()).map { ai ->
                val a = altArr.getJSONObject(ai)
                RegisterAlternative(
                    register = a.optString("register"),
                    text = a.optString("text")
                )
            }

            PersonalizedExercise(
                id = e.getString("id"),
                scenarioFamilyId = e.getString("scenarioFamilyId"),
                title = e.optString("title"),
                skill = e.optString("skill"),
                subskill = e.optString("subskill"),
                context = e.optString("context"),
                subRegister = e.optString("subRegister"),
                difficulty = e.optString("difficulty"),
                visualSceneType = VisualSceneType.fromRaw(e.optString("visualSceneType")),
                learningObjective = e.optString("learningObjective"),
                germanInput = e.optString("germanInput"),
                audioRequirements = AudioDeliverySpec(
                    deliveryStyle = ar.optString("deliveryStyle"),
                    speakerCount = ar.optInt("speakerCount", 2),
                    regionalVariety = ar.optString("regionalVariety"),
                    ttsDisclosure = ar.optString("ttsDisclosure"),
                    nativeAudioAsset = ar.optString("nativeAudioAsset")
                ),
                speakers = speakers,
                transcriptTurns = turns,
                transcript = e.optString("transcript"),
                connectedSpeechReductions = reductions,
                vocabulary = e.optJSONArray("vocabulary").toStringList(),
                usefulExpressions = e.optJSONArray("usefulExpressions").toStringList(),
                grammarPatterns = e.optJSONArray("grammarPatterns").toStringList(),
                comprehensionTasks = compTasks,
                speakingTask = e.optString("speakingTask"),
                interactionTask = e.optString("interactionTask"),
                expectedResponseCharacteristics = e.optJSONArray("expectedResponseCharacteristics").toStringList(),
                understandableBaseline = UnderstandableBaseline(
                    userPhrase = ub.optString("userPhrase"),
                    verdict = ub.optString("verdict")
                ),
                acceptableAlternatives = alts,
                errorClassifications = e.optJSONArray("errorClassifications").toStringList(),
                correctionGuidance = e.optString("correctionGuidance"),
                transferTask = e.optString("transferTask"),
                delayedRetrievalTarget = e.optString("delayedRetrievalTarget"),
                reviewSchedule = e.optString("reviewSchedule"),
                // Fachgebiet/Register-Erweiterung (3 Dec 2026, Instinct): beide Keys sind
                // optional; Packs ohne sie laden unverändert als neutrale Inhalte.
                tags = e.optJSONArray("tags").toStringList().toSet(),
                germanInputInformell = e.optString("germanInputInformell"),
                speakingTaskInformell = e.optString("speakingTaskInformell"),
                interactionTaskInformell = e.optString("interactionTaskInformell"),
                transferTaskInformell = e.optString("transferTaskInformell")
            )
            }.onFailure {
                Log.w(TAG, "Skipping library exercise ${e.optString("id", "?")}: ${it.message}")
            }.getOrNull()
        }
    }


    private fun JSONObject?.toIntMap(): Map<String, Int> {
        if (this == null) return emptyMap()
        val out = linkedMapOf<String, Int>()
        val keys = keys()
        while (keys.hasNext()) {
            val k = keys.next()
            // D28 (29 Nov 2026): optInt(k, 0) silently mapped a non-numeric
            // value (e.g. the string "3") to 0. Parse leniently: JSON numbers
            // and numeric strings count; anything else is skipped (logged).
            val parsed = when (val value = opt(k)) {
                is Number -> value.toInt()
                is String -> value.toIntOrNull()
                else -> null
            }
            if (parsed != null) out[k] = parsed
            else Log.w(TAG, "Skipping non-numeric validation-report count for key $k.")
        }
        return out
    }
}
