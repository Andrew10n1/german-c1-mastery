package com.example.domain.engine

import com.example.data.local.LearningObservationEntity
import org.json.JSONObject

/**
 * Rebuilds [ReviewEvent]s for [FsrsFitter] from existing `learning_observations` rows, no schema change.
 *
 * Only PERSONAL_VOCAB_SELF_REVIEW rows are used: they store the real 1..4 grade in rawEvidenceJson.selfRating
 * and the card id in promptId. Reviews on the main SRS path store a mapped score, not the grade, and are NOT
 * used (inverting 0/45/75/95 back to grades would be a guess). So the fitter only sees the saved-words path
 * until an append-only review log exists (proposal: docs/engine/fsrs-fitting.md). UNVERIFIED on real data.
 */
object FsrsReviewHistory {
    const val TASK_TYPE = "PERSONAL_VOCAB_SELF_REVIEW"

    fun fromObservations(rows: List<LearningObservationEntity>): List<ReviewEvent> =
        rows.asSequence()
            .filter { it.taskType == TASK_TYPE }
            .mapNotNull { row ->
                val card = row.promptId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val grade = try {
                    JSONObject(row.rawEvidenceJson).optInt("selfRating", 0)
                } catch (e: org.json.JSONException) { 0 }
                if (grade !in 1..4) null else ReviewEvent(card, row.createdAt, grade)
            }
            .sortedBy { it.epochMs }
            .toList()

    /** Fit only when enough history exists; otherwise returns the fitter's own default-params result. */
    fun fit(rows: List<LearningObservationEntity>): FsrsFitResult = FsrsFitter.fit(fromObservations(rows))
}
