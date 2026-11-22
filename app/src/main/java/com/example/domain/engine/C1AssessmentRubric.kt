package com.example.domain.engine

import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import kotlin.math.sqrt

object C1AssessmentRubric {
    const val VERSION = "c1-assessment-rubric-v1"
    const val SPEAKING_VERSION = "c1-speaking-mediation-rubric-v2"
    const val MEDIATION_VERSION = "c1-mediation-rubric-v2"
    const val CONTRAST_VERSION = "c1-contrast-modules-v1"
    val dimensions = listOf(
        "task_achievement",
        "interaction",
        "coherence",
        "lexical_range",
        "grammar",
        "fluency",
        "pronunciation"
    )
    val speakingDimensions = listOf(
        "task_fulfilment",
        "argumentation",
        "interaction",
        "coherence",
        "lexical_range",
        "grammatical_range",
        "pronunciation_fluency"
    )
    val mediationDimensions = listOf(
        "source_completeness",
        "audience_adaptation",
        "register",
        "accuracy",
        "coherence"
    )
    val bandDescriptors = mapOf(
        "0-39" to "Does not establish independent C1 control; meaning or discourse is frequently incomplete.",
        "40-59" to "Shows emerging C1 control, but key precision, interaction or organization remains unstable.",
        "60-79" to "Performs effectively at C1 level with uneven precision or occasional register/control limitations.",
        "80-100" to "Uses the range consistently, precisely and flexibly for the intended audience and task."
    )
    val speakingDescriptors = mapOf(
        "task_fulfilment" to "Addresses the prompt, develops a clear position and includes relevant concessions and a well-supported conclusion.",
        "argumentation" to "Balances claims, evidence and counterarguments; adjusts stance under follow-up pressure without evasion.",
        "interaction" to "Negotiates turn-taking, clarifies misunderstandings and moves the exchange toward an explicit next step.",
        "coherence" to "Structures long turns through clear signposting, cohesive reference and controlled paragraph/turn boundaries.",
        "lexical_range" to "Uses precise, idiomatic and context-sensitive vocabulary rather than merely paraphrasing common words.",
        "grammatical_range" to "Controls complex structures, modality, nominalization and reported speech with only infrequent slips.",
        "pronunciation_fluency" to "Is consistently intelligible, uses connected speech naturally and sustains a coherent pace."
    )
    val mediationDescriptors = mapOf(
        "source_completeness" to "Preserves the source meaning, conditions, limitations and essential next action without omissions.",
        "audience_adaptation" to "Explains specialist or foreign-language content for the named recipient and anticipates practical concerns.",
        "register" to "Uses an appropriate, consistent register and does not reproduce unexplained bureaucratic or technical wording.",
        "accuracy" to "Avoids invented details, unsupported guarantees and false emphasis while marking uncertainty clearly.",
        "coherence" to "Organizes the reformulation logically and separates main information, qualifiers and recommendations."
    )
    val generalDomainCoverage = setOf(
        "ACADEMIC_RESEARCH",
        "LEGAL_ADMINISTRATIVE",
        "BUSINESS_CORPORATE",
        "MEDICAL_HEALTH",
        "MEDIA_JOURNALISM",
        "CULTURAL_LITERARY",
        "POLITICS_SOCIETY",
        "DIGITAL_ETHICS",
        "SUSTAINABILITY",
        "INTERCULTURAL_MOBILITY"
    )

    fun validateSpeakingWeights(weights: Map<String, Float>): Boolean {
        if (weights.keys != speakingWeightsNames) return false
        val total = weights.values.sum()
        return weights.values.all { it in 0.05f..0.4f } &&
            kotlin.math.abs(total - 1.0f) <= 0.001f
    }

    fun validateDomainCoverage(domains: Collection<String>): Boolean =
        domains.map { it.trim().uppercase() }.toSet().containsAll(generalDomainCoverage)

    private val speakingWeightsNames = setOf(
        "Aussprache",
        "Wortschatz",
        "Grammatik",
        "Interaktion",
        "Kohärenz"
    )

    const val descriptors =
        "0-39: below independent B2 control; 40-59: emerging C1 control; " +
            "60-79: effective C1 performance with uneven precision; 80-100: consistently precise, " +
            "flexible and register-appropriate C1 performance. Score only the demonstrated dimension."

    /**
     * The natural-German quality dimension (doc 1 §9): grammar can be perfect
     * while the sentence still does not sound like German. Scores idiomatic
     * collocations, register fit, natural sentence rhythm and conversational
     * logic - "verständlich, aber unnatürlich" scores low here even when
     * grammar scores high.
     */
    const val NATURALNESS_DESCRIPTOR =
        "naturalness: idiomatic collocations, register fit, natural rhythm and " +
            "conversational logic - penalize understandable-but-translated phrasing " +
            "even when grammar is correct."

    /**
     * Required production-assessment dimensions per skill. Speaking and
     * writing production are scored on naturalness as well; recognition
     * skills keep the original four.
     */
    fun productionDimensionsFor(skill: com.example.domain.model.C1SkillDomain): List<String> =
        when (skill) {
            com.example.domain.model.C1SkillDomain.SPEAKING ->
                listOf("grammar", "lexicalRange", "coherence", "communication", "naturalness")
            com.example.domain.model.C1SkillDomain.WRITING ->
                listOf("grammar", "lexicalRange", "coherence", "taskAchievement", "naturalness")
            else -> listOf("grammar", "lexicalRange", "coherence", "taskAchievement")
        }
}

data class C1ContrastModule(
    val id: String,
    val titleDe: String,
    val targetDomain: String,
    val promptDe: String,
    val contrastPair: Pair<String, String>,
    val microCheckOptions: List<String>,
    val correctIndex: Int,
    val editorialNoteDe: String
)

object C1ContrastModules {
    val modules = listOf(
        C1ContrastModule("contrast-rechtsprechung-normen", "Recht: Grundsatz vs. Ausnahmeregel", "LEGAL_ADMINISTRATIVE",
            "Ordnen Sie den Behördentext so ein, dass Regel und Ausnahme nicht vertauscht werden.",
            "grundsätzlich zulässig" to "nur ausnahmsweise zulässig",
            listOf("Die Regel ist die Ausnahme.", "Grundsatz und Ausnahme bleiben unterscheidbar.", "Ausnahmen werden garantiert.", "Die Behörde entscheidet nicht."), 1,
            "Klären Sie Modalität und Frist; keine Zusicherung ohne Rechtsgrundlage."),
        C1ContrastModule("contrast-evidence-causality", "Wissenschaft: Zusammenhang vs. Ursache", "ACADEMIC_RESEARCH",
            "Unterscheiden Sie Korrelation, Kausalität und methodische Limitation.",
            "mit X verbunden" to "durch X verursacht",
            listOf("X verursacht Y.", "X und Y korrelieren nur.", "Y beweist X.", "Beide Begriffe sind gleich."), 1,
            "Vermeiden Sie kausale Überdehnung bei Beobachtungsdaten."),
        C1ContrastModule("contrast-risk-uncertainty", "Risiko: belegt vs. offen", "DIGITAL_ETHICS",
            "Formulieren Sie eine Ethikposition ohne unbelegte Gewissheit.",
            "ein dokumentiertes Risiko" to "ein noch nicht geprüftes Szenario",
            listOf("Beides ist sicher.", "Beides ist spekulativ.", "Dokumentiertes Risiko und offene Prüfung bleiben getrennt.", "Das Risiko ist widerlegt."), 2,
            "Nennen Sie Evidenzstatus und bestehende Unsicherheit."),
        C1ContrastModule("contrast-measure-objective", "Nachhaltigkeit: Maßnahme vs. Ziel", "SUSTAINABILITY",
            "Trennen Sie eine konkrete Maßnahme von einem langfristigen Ziel.",
            "die Emission bis 2030 um 50 Prozent senken" to "eine klimaneutrale Kreislaufwirtschaft",
            listOf("Ziel und Maßnahme sind identisch.", "Die Maßnahme ist nicht terminiert.", "Die Senkung ist die konkrete Zwischenleistung; das Ziel steht darüber.", "Der Bericht garantiert Klimaneutralität."), 2,
            "Bewahren Sie Zahl, Zeitraum, Systemgrenze und Ziel."),
        C1ContrastModule("contrast-observation-inference", "Medien: Beobachtung vs. Schlussfolgerung", "MEDIA_JOURNALISM",
            "Kennzeichnen Sie, welche Aussage unmittelbar belegt und welche interpretiert ist.",
            "die Daten zeigen einen Rückgang" to "die Daten belegen politisches Versagen",
            listOf("Beide Aussagen sind beobachtet.", "Der Rückgang ist eine Beobachtung; politische Schuld ist eine Interpretation.", "Versagen ist gemessen.", "Es gibt keine Daten."), 1,
            "Nennen Sie die Inferenz explizit und prüfen Sie Alternativerklärungen."),
        C1ContrastModule("contrast-consent-suggestion", "Medizin: Zustimmung vs. Empfehlung", "MEDICAL_HEALTH",
            "Erklären Sie eine Therapieempfehlung und die informierte Entscheidung getrennt.",
            "die Ärztin empfiehlt die Therapie" to "die Patientin stimmt nach Aufklärung zu",
            listOf("Empfehlung ersetzt Zustimmung.", "Zustimmung ersetzt Aufklärung.", "Empfehlung und informierte Zustimmung sind unterschiedliche Schritte.", "Die Therapie ist verpflichtend."), 2,
            "Keine Ersatzentscheidung und keine unbegründete Entwarnung."),
        C1ContrastModule("contrast-fact-opinion", "Kultur: Befund vs. Wertung", "CULTURAL_LITERARY",
            "Trennen Sie den beschreibbaren Textbefund von einer interpretativen Wertung.",
            "der Roman nutzt einen auktorialen Erzähler" to "der Erzähler macht den Roman übermächtig",
            listOf("Beides ist objektiv.", "Der Befund ist beschreibbar; die Wertung begründet.", "Wertung ersetzt den Textbeleg.", "Beides ist eine Inhaltsangabe."), 1,
            "Verbinden Sie Wertungen mit konkreten Textmerkmalen."),
        C1ContrastModule("contrast-policy-scope", "Politik: Beschluss vs. Zuständigkeit", "POLITICS_SOCIETY",
            "Verwechseln Sie keinen Beschlussvorschlag mit einer bereits rechtlich wirksamen Entscheidung.",
            "der Ausschuss empfiehlt" to "die Verwaltung setzt um",
            listOf("Empfehlung und Umsetzung sind identisch.", "Empfehlung bedarf weiterer Beschluss- oder Zuständigkeitswege.", "Umsetzung erfolgt vor dem Beschluss.", "Der Ausschuss erlässt Bundesrecht."), 1,
            "Nennen Sie Zuständigkeit, Beschlussweg und Zeitbezug."),
        C1ContrastModule("contrast-cost-saving", "Wirtschaft: Einsparung vs. Investition", "BUSINESS_CORPORATE",
            "Vergleichen Sie laufende Kosten und einmalige Investition ohne Vermischung.",
            "jährliche Betriebskosten sinken" to "Investitionssumme wird in Q2 gebunden",
            listOf("Beides ist dieselbe Ausgabe.", "Betriebsersparnis und gebundene Investition werden getrennt.", "Keine Investition ist nötig.", "Die Einsparung ist garantiert."), 1,
            "Zeigen Sie Zeithorizont, Unsicherheit und Total-Cost-of-Ownership."),
        C1ContrastModule("contrast-adaptation-integration", "Mobilität: Anpassung vs. Assimilation", "INTERCULTURAL_MOBILITY",
            "Beschreiben Sie Mehrfachzugehörigkeit ohne defizitäre Gleichsetzung.",
            "sich situativ anpassen" to "die eigene Identität aufgeben",
            listOf("Beides bedeutet dasselbe.", "Anpassung ist situationsbezogen; Aufgabe der Identität ist nicht notwendig.", "Integration verbietet Mehrsprachigkeit.", "Jedes Verhalten ist gleich."), 1,
            "Vermeiden Sie Normativierung und seien Sie nicht essentialistisch.")
    )

    fun validate(): Boolean = modules.size == 10 &&
        modules.map { it.id }.toSet().size == 10 &&
        modules.all { it.microCheckOptions.size >= 3 &&
            it.correctIndex in it.microCheckOptions.indices &&
            it.contrastPair.first.isNotBlank() &&
            it.contrastPair.second.isNotBlank() &&
            it.editorialNoteDe.isNotBlank() }
}

object ReadingMissionPlan {
    val steps = listOf(
        "orient" to "Skim the title and identify the topic without searching for vocabulary.",
        "read" to "Read the complete fresh passage once without a dictionary.",
        "claim" to "Select the passage's main claim and cite its supporting sentence.",
        "structure" to "Map one claim-to-evidence relationship in the argument.",
        "infer" to "Answer an inference question using only textual evidence.",
        "language" to "Use a contextual clue to explain one key expression.",
        "reflect" to "Review scored answers and distinguish supported from unsupported reasoning.",
        "transfer" to "After at least 24 hours, apply the same reading strategy to a fresh passage."
    )
}

data class HumanC1Rating(
    val sampleId: String,
    val raterId: String,
    val dimensionScores: Map<String, Int>,
    val overallScore: Int
)

data class C1ScorePair(
    val sampleId: String,
    val modelScore: Int,
    val humanScore: Int
)

data class C1AssessmentComparisonReport(
    val pairedSampleCount: Int,
    val pearsonCorrelation: Double?,
    val meanAbsoluteError: Double
)

object HumanC1RatingCsv {
    private val requiredColumns = listOf(
        "sample_id",
        "rater_id",
        *C1AssessmentRubric.dimensions.toTypedArray(),
        "overall"
    )

    fun load(csv: String): List<HumanC1Rating> {
        val rows = parseCsv(csv)
        require(rows.isNotEmpty()) { "Human-rating CSV is empty." }
        val header = rows.first().map { it.trim().lowercase() }
        require(header == requiredColumns) {
            "Human-rating CSV header must be: ${requiredColumns.joinToString(",")}."
        }
        return rows.drop(1)
            .filter { row -> row.any(String::isNotBlank) }
            .mapIndexed { index, row ->
                require(row.size == header.size) { "CSV row ${index + 2} has ${row.size} columns; expected ${header.size}." }
                val values = header.zip(row).toMap()
                val sampleId = values.getValue("sample_id").trim()
                val raterId = values.getValue("rater_id").trim()
                require(sampleId.isNotBlank() && raterId.isNotBlank()) {
                    "CSV row ${index + 2} requires sample_id and rater_id."
                }
                val dimensions = C1AssessmentRubric.dimensions.associateWith { key ->
                    parseScore(values.getValue(key), key, index + 2)
                }
                HumanC1Rating(
                    sampleId = sampleId,
                    raterId = raterId,
                    dimensionScores = dimensions,
                    overallScore = parseScore(values.getValue("overall"), "overall", index + 2)
                )
            }
    }

    private fun parseScore(value: String, column: String, row: Int): Int {
        val score = value.trim().toIntOrNull()
            ?: throw IllegalArgumentException("CSV row $row has a non-integer $column score.")
        require(score in 0..100) { "CSV row $row has a $column score outside 0..100." }
        return score
    }

    private fun parseCsv(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < input.length) {
            val char = input[index]
            when {
                char == '"' && inQuotes && input.getOrNull(index + 1) == '"' -> {
                    field.append('"')
                    index++
                }
                char == '"' -> inQuotes = !inQuotes
                char == ',' && !inQuotes -> {
                    row += field.toString()
                    field.setLength(0)
                }
                (char == '\n' || char == '\r') && !inQuotes -> {
                    if (char == '\r' && input.getOrNull(index + 1) == '\n') index++
                    row += field.toString()
                    field.setLength(0)
                    if (row.any(String::isNotBlank)) rows += row.toList()
                    row.clear()
                }
                else -> field.append(char)
            }
            index++
        }
        require(!inQuotes) { "Human-rating CSV contains an unterminated quoted field." }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            if (row.any(String::isNotBlank)) rows += row.toList()
        }
        return rows
    }
}

object C1AssessmentComparison {
    fun compare(
        modelScores: Map<String, Int>,
        humanRatings: List<HumanC1Rating>
    ): C1AssessmentComparisonReport {
        require(modelScores.values.all { it in 0..100 })
        val humanBySample = humanRatings.groupBy { it.sampleId }
        val pairs = modelScores.mapNotNull { (sampleId, modelScore) ->
            val ratings = humanBySample[sampleId].orEmpty()
            if (ratings.isEmpty()) null else {
                C1ScorePair(sampleId, modelScore, ratings.map { it.overallScore }.average().toInt())
            }
        }
        require(pairs.isNotEmpty()) { "No model scores match human-rated samples." }
        val absoluteError = pairs.map { kotlin.math.abs(it.modelScore - it.humanScore) }.average()
        return C1AssessmentComparisonReport(
            pairedSampleCount = pairs.size,
            pearsonCorrelation = pearson(pairs),
            meanAbsoluteError = absoluteError
        )
    }

    private fun pearson(pairs: List<C1ScorePair>): Double? {
        if (pairs.size < 2) return null
        val modelMean = pairs.map { it.modelScore.toDouble() }.average()
        val humanMean = pairs.map { it.humanScore.toDouble() }.average()
        val covariance = pairs.sumOf {
            (it.modelScore - modelMean) * (it.humanScore - humanMean)
        }
        val modelVariance = pairs.sumOf { (it.modelScore - modelMean) * (it.modelScore - modelMean) }
        val humanVariance = pairs.sumOf { (it.humanScore - humanMean) * (it.humanScore - humanMean) }
        if (modelVariance == 0.0 || humanVariance == 0.0) return null
        return covariance / sqrt(modelVariance * humanVariance)
    }
}

object WritingFeedbackTaxonomy {
    fun validate(originalValidity: WritingOriginalValidity, category: WritingFeedbackCategory) {
        require(originalValidity != WritingOriginalValidity.VALID || category != WritingFeedbackCategory.ERROR) {
            "A valid alternative must not be labeled as an error."
        }
        require(originalValidity != WritingOriginalValidity.UNCERTAIN || category != WritingFeedbackCategory.ERROR) {
            "Uncertain language cannot be labeled as an error."
        }
    }
}

data class WritingRecurringErrorSummary(
    val recurringRuleTags: List<String>,
    val recurringArchetypes: List<String>,
    val attemptNumber: Int,
    val rewriteSaved: Boolean
)

object WritingAttemptLoop {
    fun summarize(
        attemptNumber: Int,
        rewrittenText: String?,
        previousRuleTags: Collection<String>,
        previousArchetypes: Collection<String>,
        currentRuleTags: Collection<String>,
        currentArchetypes: Collection<String>
    ): WritingRecurringErrorSummary {
        require(attemptNumber >= 1)
        val previousTags = previousRuleTags.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val previousArchetypes = previousArchetypes.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        return WritingRecurringErrorSummary(
            recurringRuleTags = currentRuleTags.map { it.trim() }.filter { it.isNotBlank() }
                .distinct().filter { it in previousTags }.sorted(),
            recurringArchetypes = currentArchetypes.map { it.trim() }.filter { it.isNotBlank() }
                .distinct().filter { it in previousArchetypes }.sorted(),
            attemptNumber = attemptNumber,
            rewriteSaved = !rewrittenText.isNullOrBlank()
        )
    }
}
