package com.example.domain.vocabulary

import com.example.data.local.LearningObservationEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.LearningEvidenceRules
import org.json.JSONObject

/** Instinct, 2026-11-23. Stage is derived from persisted item-specific evidence, not a checkbox. */
enum class VocabularyMasteryStage(val labelDe: String) {
    NEW("Neu"), RECOGNIZED("Wiedererkannt"), RECALLED("Abgerufen"),
    USED_CORRECTLY("Korrekt verwendet"), USED_NATURALLY("Natürlich verwendet"), RETAINED("Langfristig behalten")
}

object VocabularyMasteryPolicy {
    const val RECALL_DELAY_MS = 48L * 60 * 60 * 1000
    fun delayedRecallEligible(lastSeenAt: Long, meaning: String, expression: String, now: Long): Boolean =
        lastSeenAt > 0 && now - lastSeenAt >= RECALL_DELAY_MS && meaning.isNotBlank() &&
            !meaning.contains(expression, ignoreCase = true)

    fun stage(cardId: String, observations: List<LearningObservationEntity>, now: Long): VocabularyMasteryStage {
        val itemEvidence = observations.filter { it.itemVersion == cardId || it.promptId == cardId }
        val assessed = itemEvidence.filter {
            it.isValid && it.confidence >= 0.6f && (it.scorePercent ?: -1) >= 70 &&
                !it.taskType.contains("SELF") && it.evaluatorVersion != LearningEvidenceRules.SRS_SELF_RATING_EVALUATOR_VERSION
        }
        fun data(event: LearningObservationEntity) = runCatching { JSONObject(event.rawEvidenceJson) }.getOrDefault(JSONObject())
        val production = assessed.filter { event ->
            val raw = data(event)
            event.taskType == "VOCABULARY_PRODUCTION" && !raw.optBoolean("assisted", true) &&
                runCatching { JSONObject(event.dimensionsJson).optInt("grammar", 0) >= 70 }.getOrDefault(false) &&
                raw.optString("response").isNotBlank() && raw.optString("contextId").isNotBlank()
        }
        val natural = production.filter { data(it).optInt("naturalnessScore", 0) >= 80 }
        val contexts = natural.map { data(it).optString("contextId") }.distinct()
        val delayedNatural = natural.any { later -> natural.any { earlier ->
            later.createdAt - earlier.createdAt >= 7 * 86_400_000L &&
                data(later).optString("contextId") != data(earlier).optString("contextId")
        } }
        return when {
            contexts.size >= 2 && delayedNatural && now - natural.maxOf { it.createdAt } <= 30 * 86_400_000L -> VocabularyMasteryStage.RETAINED
            contexts.size >= 2 -> VocabularyMasteryStage.USED_NATURALLY
            production.isNotEmpty() -> VocabularyMasteryStage.USED_CORRECTLY
            assessed.any { it.taskType == "VOCABULARY_RECALL" } -> VocabularyMasteryStage.RECALLED
            itemEvidence.any { it.isValid || it.taskType == "PERSONAL_VOCAB_SELF_REVIEW" || it.taskType == "EXPOSURE" } -> VocabularyMasteryStage.RECOGNIZED
            else -> VocabularyMasteryStage.NEW
        }
    }

    /**
     * Exact §14.5 tier order; tie-breaking retains the existing adaptive urgency model.
     * A genuinely due card is always reviewed, but a mastered, not-yet-due card
     * drops to the lowest tier so it is not needlessly re-served ahead of new or
     * weak language. Mastery never suppresses a lapse or an urgent review (§14.6).
     */
    fun reviewTier(
        state: SrsCardStateEntity?,
        recurringError: Boolean,
        importantWeak: Boolean,
        now: Long,
        stage: VocabularyMasteryStage? = null
    ): Int = when {
        state != null && state.nextReviewAt <= now -> 0
        (state?.lapses ?: 0) >= 2 -> 1
        recurringError -> 2
        importantWeak -> 3
        stage == VocabularyMasteryStage.RETAINED || stage == VocabularyMasteryStage.USED_NATURALLY -> 5
        state != null -> 4
        else -> 5
    }
}
