package com.example.data.curriculum

/**
 * Scoring for one Prüfungstraining task (4 Dec 2026, Instinct). Pure: no state, no storage.
 * An unanswered question counts as wrong.
 */
data class ExamQuestionOutcome(val questionId: String, val chosenIndex: Int?, val correct: Boolean)

data class ExamTaskResult(val taskId: String, val outcomes: List<ExamQuestionOutcome>) {
    val total: Int get() = outcomes.size
    val correctCount: Int get() = outcomes.count { it.correct }
    val allCorrect: Boolean get() = total > 0 && correctCount == total
}

object ExamTaskScoring {
    fun score(task: ExamTask, answers: Map<String, Int>): ExamTaskResult =
        ExamTaskResult(
            task.id,
            task.questions.map { q ->
                val chosen = answers[q.id]?.takeIf { it in q.options.indices }
                ExamQuestionOutcome(q.id, chosen, chosen == q.correctIndex)
            }
        )

    fun formatLabelDe(format: ExamTaskFormat): String = when (format) {
        ExamTaskFormat.MC -> "Multiple Choice"
        ExamTaskFormat.RICHTIG_FALSCH -> "Richtig oder falsch"
        ExamTaskFormat.SATZERGAENZUNG -> "Sätze ergänzen"
        ExamTaskFormat.ZUORDNUNG -> "Zuordnung"
    }
}
