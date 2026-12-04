package com.example.domain.engine

/**
 * Dead-time policy for answer feedback (4 Dec 2026, Instinct; user: "more active minutes inside
 * each session, less tapping and waiting").
 *
 * After a correct first answer the learner reads the "why" line and nothing else is needed, so the
 * item advances by itself after a dwell long enough to read it. A wrong answer never auto-advances:
 * that screen is where the correction is learned. The manual "Weiter" button stays live during the
 * dwell, so a fast reader taps early. The last item of a set never auto-advances (the end screen
 * needs an explicit step).
 *
 * All dwell numbers are ASSUMED design values (about 15 characters per second reading speed plus a
 * base for registering the result); they have not been tuned on learners.
 */
object AutoAdvancePolicy {
    const val BASE_MS = 1_200L
    const val MS_PER_CHAR = 45L
    const val MAX_MS = 4_000L

    /** Milliseconds to wait before advancing on its own, or null when the learner must tap. */
    fun dwellMs(
        correct: Boolean,
        usedHintOrIntervention: Boolean,
        isLastItem: Boolean,
        feedbackChars: Int
    ): Long? {
        if (!correct || usedHintOrIntervention || isLastItem) return null
        return (BASE_MS + MS_PER_CHAR * feedbackChars.coerceAtLeast(0)).coerceAtMost(MAX_MS)
    }
}
