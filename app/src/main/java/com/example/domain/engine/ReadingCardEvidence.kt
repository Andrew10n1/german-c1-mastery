package com.example.domain.engine

/**
 * Scoring rule for the long-text reading card. Only a FIRST choice counts (the card shows the
 * explanation right after a tap, so later changes are not evidence), and only a fully answered
 * card produces a score: tapping "finish" without answering every question grants nothing.
 */
object ReadingCardEvidence {
    /** Measurement reliability of an n-question card: small cards are weak evidence. */
    fun reliability(totalQuestions: Int): Float = (0.25f + 0.1f * totalQuestions).coerceIn(0.25f, 0.7f)

    /**
     * @param firstChoiceCorrect map of question index to whether the FIRST tap was correct.
     * @return score 0..100, or null when the card was not completely answered.
     */
    fun scorePercent(firstChoiceCorrect: Map<Int, Boolean>, totalQuestions: Int): Int? {
        if (totalQuestions <= 0) return null
        if ((0 until totalQuestions).any { it !in firstChoiceCorrect }) return null
        val correct = (0 until totalQuestions).count { firstChoiceCorrect.getValue(it) }
        return Math.round(correct * 100f / totalQuestions)
    }
}
