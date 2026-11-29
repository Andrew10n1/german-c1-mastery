package com.example.domain.engine

import org.json.JSONException
import org.json.JSONObject
import kotlin.math.roundToInt

enum class LearningEvidenceEventType(val id: String) {
    EXPOSURE("EXPOSURE"),
    PRACTICE("PRACTICE"),
    RECOGNITION("RECOGNITION"),
    DELAYED_RECALL("DELAYED_RECALL"),
    AUTOMATICITY_DEMONSTRATION("AUTOMATICITY_DEMONSTRATION"),
    HESITATION_PATTERN("HESITATION_PATTERN"),
    SELF_CORRECTION("SELF_CORRECTION"),
    TRANSFER_DEMONSTRATION("TRANSFER_DEMONSTRATION")
}

data class NonBinaryEvidence(
    val responseTimeMs: Long? = null,
    val hesitationCount: Int? = null,
    val hesitationMarkers: List<String>? = null,
    val selfCorrectionCount: Int? = null,
    val selfCorrectionTypes: List<String>? = null,
    val pausePattern: String? = null,
    val automaticityIndex: Float? = null,
    val confidenceRating: Float? = null,
    val metacognitiveNote: String? = null
) {
    companion object {
        /**
         * Parses stored non-binary evidence. Malformed JSON is a corrupt record and must
         * surface: it throws [IllegalArgumentException] naming the offending payload
         * instead of silently degrading to empty evidence (a silent empty would
         * misclassify the observation downstream).
         */
        fun fromRawEvidence(json: String): NonBinaryEvidence {
            try {
                val obj = JSONObject(json)
                return NonBinaryEvidence(
                    responseTimeMs = if (obj.has("responseTimeMs") && !obj.isNull("responseTimeMs")) obj.getLong("responseTimeMs") else null,
                    hesitationCount = if (obj.has("hesitationCount") && !obj.isNull("hesitationCount")) obj.getInt("hesitationCount") else null,
                    hesitationMarkers = if (obj.has("hesitationMarkers") && !obj.isNull("hesitationMarkers")) {
                        val arr = obj.getJSONArray("hesitationMarkers")
                        (0 until arr.length()).map { arr.getString(it) }
                    } else null,
                    selfCorrectionCount = if (obj.has("selfCorrectionCount") && !obj.isNull("selfCorrectionCount")) obj.getInt("selfCorrectionCount") else null,
                    selfCorrectionTypes = if (obj.has("selfCorrectionTypes") && !obj.isNull("selfCorrectionTypes")) {
                        val arr = obj.getJSONArray("selfCorrectionTypes")
                        (0 until arr.length()).map { arr.getString(it) }
                    } else null,
                    pausePattern = if (obj.has("pausePattern") && !obj.isNull("pausePattern")) obj.getString("pausePattern") else null,
                    automaticityIndex = if (obj.has("automaticityIndex") && !obj.isNull("automaticityIndex")) obj.getDouble("automaticityIndex").toFloat() else null,
                    confidenceRating = if (obj.has("confidenceRating") && !obj.isNull("confidenceRating")) obj.getDouble("confidenceRating").toFloat() else null,
                    metacognitiveNote = if (obj.has("metacognitiveNote") && !obj.isNull("metacognitiveNote")) obj.getString("metacognitiveNote") else null
                )
            } catch (e: JSONException) {
                throw IllegalArgumentException(
                    "Corrupt non-binary evidence JSON (first 120 chars): ${json.take(120)}",
                    e
                )
            }
        }

        fun empty(): NonBinaryEvidence = NonBinaryEvidence()
    }

    fun toJson(): String = JSONObject().apply {
        responseTimeMs?.let { put("responseTimeMs", it) }
        hesitationCount?.let { put("hesitationCount", it) }
        hesitationMarkers?.let { put("hesitationMarkers", org.json.JSONArray(it)) }
        selfCorrectionCount?.let { put("selfCorrectionCount", it) }
        selfCorrectionTypes?.let { put("selfCorrectionTypes", org.json.JSONArray(it)) }
        pausePattern?.let { put("pausePattern", it) }
        automaticityIndex?.let { put("automaticityIndex", it) }
        confidenceRating?.let { put("confidenceRating", it) }
        metacognitiveNote?.let { put("metacognitiveNote", it) }
    }.toString()

    fun hasHesitationPattern(): Boolean = hesitationCount != null && hesitationCount > 1
    fun hasSelfCorrection(): Boolean = selfCorrectionCount != null && selfCorrectionCount > 0
    fun hasAutomaticitySignal(): Boolean = automaticityIndex != null && automaticityIndex >= 0.8f
    fun hasTranslationRisk(): Boolean = responseTimeMs != null && responseTimeMs > 12500L && (automaticityIndex == null || automaticityIndex < 0.6f)
    fun evidenceWeight(): Float {
        var weight = 1.0f
        if (hasAutomaticitySignal()) weight += 0.4f
        if (hasHesitationPattern()) weight -= 0.15f
        if (hasSelfCorrection()) weight += 0.1f // self-correction shows metacognitive monitoring
        if (hasTranslationRisk()) weight -= 0.25f
        return weight.coerceIn(0.3f, 1.5f)
    }
}

data class EvidenceRichness(
    val eventType: LearningEvidenceEventType,
    val scorePercent: Int?,
    val nonBinary: NonBinaryEvidence,
    val adjustedWeight: Float,
    val contributesToMastery: Boolean,
    val masteryContribution: Float // 0.0 to 1.0
)

object LearningEvidenceRules {
    const val DELAYED_RECALL_GAP_MS = 48L * 60L * 60L * 1000L

    /**
     * Evaluator version stamped on SRS self-rating observations
     * (DiagnosticController.recordSrsReview). MASTER-SPEC §24: self-ratings never
     * establish production/naturalness/retention — these observations are scheduling
     * evidence only and must never move pillar mastery.
     */
    const val SRS_SELF_RATING_EVALUATOR_VERSION = "local-srs-v1"

    fun classify(
        taskType: String,
        isValid: Boolean,
        scorePercent: Int?,
        assisted: Boolean,
        rawEvidenceJson: String = "{}"
    ): LearningEvidenceEventType = when {
        taskType.equals("EXPOSURE", ignoreCase = true) -> LearningEvidenceEventType.EXPOSURE
        assisted || !isValid || scorePercent == null || scorePercent !in 0..100 ->
            LearningEvidenceEventType.PRACTICE
        taskType.equals("DELAYED_RECALL", ignoreCase = true) -> LearningEvidenceEventType.DELAYED_RECALL
        taskType.equals("AUTOMATICITY_DEMONSTRATION", ignoreCase = true) ->
            LearningEvidenceEventType.AUTOMATICITY_DEMONSTRATION
        taskType.equals("HESITATION_PATTERN", ignoreCase = true) ->
            LearningEvidenceEventType.HESITATION_PATTERN
        taskType.equals("SELF_CORRECTION", ignoreCase = true) ->
            LearningEvidenceEventType.SELF_CORRECTION
        taskType.equals("TRANSFER_DEMONSTRATION", ignoreCase = true) ->
            LearningEvidenceEventType.TRANSFER_DEMONSTRATION
        taskType.equals("DELAYED_TRANSFER", ignoreCase = true) ->
            LearningEvidenceEventType.TRANSFER_DEMONSTRATION
        taskType.equals("WEEKLY_TRANSFER", ignoreCase = true) ->
            LearningEvidenceEventType.TRANSFER_DEMONSTRATION
        else -> {
            val nonBinary = NonBinaryEvidence.fromRawEvidence(rawEvidenceJson)
            if (nonBinary.hasAutomaticitySignal() && scorePercent != null && scorePercent >= 85) {
                LearningEvidenceEventType.AUTOMATICITY_DEMONSTRATION
            } else if (nonBinary.hasHesitationPattern()) {
                LearningEvidenceEventType.HESITATION_PATTERN
            } else if (nonBinary.hasSelfCorrection()) {
                LearningEvidenceEventType.SELF_CORRECTION
            } else {
                LearningEvidenceEventType.RECOGNITION
            }
        }
    }

    fun classifyRich(
        taskType: String,
        isValid: Boolean,
        scorePercent: Int?,
        assisted: Boolean,
        rawEvidenceJson: String = "{}"
    ): EvidenceRichness {
        val eventType = classify(taskType, isValid, scorePercent, assisted, rawEvidenceJson)
        val nonBinary = NonBinaryEvidence.fromRawEvidence(rawEvidenceJson)
        val adjustedWeight = nonBinary.evidenceWeight()
        val contributes = contributesToMastery(eventType)
        val masteryContribution = calculateMasteryContribution(eventType, scorePercent, nonBinary, adjustedWeight)
        return EvidenceRichness(
            eventType = eventType,
            scorePercent = scorePercent,
            nonBinary = nonBinary,
            adjustedWeight = adjustedWeight,
            contributesToMastery = contributes,
            masteryContribution = masteryContribution
        )
    }

    private fun calculateMasteryContribution(
        eventType: LearningEvidenceEventType,
        score: Int?,
        nonBinary: NonBinaryEvidence,
        weight: Float
    ): Float {
        val baseContribution = when (eventType) {
            LearningEvidenceEventType.RECOGNITION -> 1.0f
            LearningEvidenceEventType.DELAYED_RECALL -> 1.3f
            LearningEvidenceEventType.AUTOMATICITY_DEMONSTRATION -> 1.5f
            LearningEvidenceEventType.TRANSFER_DEMONSTRATION -> 1.4f
            LearningEvidenceEventType.HESITATION_PATTERN -> 0.3f // Low but signals need for repair
            LearningEvidenceEventType.SELF_CORRECTION -> 0.6f // Shows metacognition
            else -> 0f
        }
        val scoreFactor = score?.let { (it / 100f).coerceIn(0f, 1f) } ?: 0.5f
        return (baseContribution * scoreFactor * weight).coerceIn(0f, 2f)
    }

    fun contributesToMastery(eventType: LearningEvidenceEventType): Boolean =
        eventType == LearningEvidenceEventType.RECOGNITION ||
            eventType == LearningEvidenceEventType.DELAYED_RECALL ||
            eventType == LearningEvidenceEventType.AUTOMATICITY_DEMONSTRATION ||
            eventType == LearningEvidenceEventType.TRANSFER_DEMONSTRATION

    fun isDelayedRecall(lastReviewedAt: Long?, now: Long): Boolean =
        lastReviewedAt != null &&
            lastReviewedAt > 0L &&
            now >= lastReviewedAt &&
            now - lastReviewedAt >= DELAYED_RECALL_GAP_MS

    fun extractNonBinaryEvidence(rawEvidenceJson: String): NonBinaryEvidence =
        NonBinaryEvidence.fromRawEvidence(rawEvidenceJson)

    fun buildRawEvidence(
        responseTimeMs: Long? = null,
        hesitationCount: Int? = null,
        hesitationMarkers: List<String>? = null,
        selfCorrectionCount: Int? = null,
        selfCorrectionTypes: List<String>? = null,
        pausePattern: String? = null,
        automaticityIndex: Float? = null,
        confidenceRating: Float? = null,
        metacognitiveNote: String? = null,
        extraFields: Map<String, Any> = emptyMap()
    ): String {
        val json = JSONObject()
        responseTimeMs?.let { json.put("responseTimeMs", it) }
        hesitationCount?.let { json.put("hesitationCount", it) }
        hesitationMarkers?.let { json.put("hesitationMarkers", org.json.JSONArray(it)) }
        selfCorrectionCount?.let { json.put("selfCorrectionCount", it) }
        selfCorrectionTypes?.let { json.put("selfCorrectionTypes", org.json.JSONArray(it)) }
        pausePattern?.let { json.put("pausePattern", it) }
        automaticityIndex?.let { json.put("automaticityIndex", it) }
        confidenceRating?.let { json.put("confidenceRating", it) }
        metacognitiveNote?.let { json.put("metacognitiveNote", it) }
        extraFields.forEach { (k, v) -> json.put(k, v) }
        return json.toString()
    }

    fun analyzeHesitationPattern(hesitationMarkers: List<String>?): String? =
        hesitationMarkers?.let { markers ->
            val freq = markers.groupBy { it }.mapValues { (_, v) -> v.size }
            val top = freq.maxByOrNull { it.value }?.key
            "Dominant marker: ${top ?: "mixed"} (${freq.entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key}: ${it.value}" }})"
        }

    fun analyzeSelfCorrection(selfCorrectionTypes: List<String>?): String? =
        selfCorrectionTypes?.let { types ->
            val freq = types.groupBy { it }.mapValues { (_, v) -> v.size }
            val categories = freq.keys.joinToString(", ")
            "Self-corrections: $categories (${freq.entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key}: ${it.value}" }})"
        }

    fun detectAutomaticityShift(
        currentAutomaticity: Float?,
        previousAutomaticity: Float?
    ): String? {
        if (currentAutomaticity == null || previousAutomaticity == null) return null
        val diff = currentAutomaticity - previousAutomaticity
        return when {
            diff > 0.15 -> "Significant automaticity improvement (+${(diff * 100).roundToInt()}%)"
            diff < -0.15 -> "Automaticity regression (${(diff * 100).roundToInt()}%)"
            else -> null
        }
    }
}