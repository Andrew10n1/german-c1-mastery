package com.example.domain.engine

import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import kotlin.math.sqrt

object C1AssessmentRubric {
    const val VERSION = "c1-assessment-rubric-v1"
    val dimensions = listOf(
        "task_achievement",
        "interaction",
        "coherence",
        "lexical_range",
        "grammar",
        "fluency",
        "pronunciation"
    )
    const val descriptors =
        "0-39: below independent B2 control; 40-59: emerging C1 control; " +
            "60-79: effective C1 performance with uneven precision; 80-100: consistently precise, " +
            "flexible and register-appropriate C1 performance. Score only the demonstrated dimension."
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
