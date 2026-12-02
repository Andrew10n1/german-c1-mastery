package com.example.domain.weeklyletter

/**
 * Wochen-Brief (weekly coach letter) — Lane H new feature, 2 Dec 2026 (Instinct).
 *
 * Extends the session-level AI debrief to a weekly rhythm: once a week the
 * coach writes the learner a short German letter. This composer builds both
 * 1. the context package an AI writer (Gemini) receives, and
 * 2. a complete offline fallback letter, so the feature works without an
 *    API key and never fabricates numbers: every figure comes from the caller.
 *
 * Pure domain logic; rendering and AI calls live elsewhere.
 */

/** Real weekly numbers, supplied by the progress/journal stores. */
data class WeeklyLetterContext(
    val learnerName: String,
    /** ISO week label for the subject line, e.g. "KW 49". */
    val weekLabel: String,
    val sessionsCompleted: Int,
    val minutesLearned: Int,
    val wordsSaved: Int,
    val mistakesNew: Int,
    val mistakesMastered: Int,
    /** Up to three active mistake categories, as readable German labels. */
    val topMistakeThemes: List<String>,
    /** The planned focus for next week, e.g. "Hörverstehen: Nachrichten". */
    val nextWeekFocus: String,
)

data class WeeklyLetter(
    val subject: String,
    val body: String,
    /** True when [body] is the deterministic offline template, not AI-written. */
    val offlineFallback: Boolean,
    /** Prompt for the AI writer; null-free and self-contained. */
    val aiPrompt: String,
)

object WeeklyLetterComposer {

    fun aiPrompt(context: WeeklyLetterContext): String = buildString {
        append("Schreibe einen kurzen, warmen Wochenbrief auf Deutsch (Niveau C1) an die Lernperson ")
        append(context.learnerName).append(".\n")
        append("Fakten der Woche (nur diese Zahlen verwenden, nichts erfinden):\n")
        append("- Einheiten: ").append(context.sessionsCompleted).append('\n')
        append("- Minuten: ").append(context.minutesLearned).append('\n')
        append("- Neu gespeicherte Wörter: ").append(context.wordsSaved).append('\n')
        append("- Neue Fehler im Journal: ").append(context.mistakesNew).append('\n')
        append("- Als gemeistert markiert: ").append(context.mistakesMastered).append('\n')
        if (context.topMistakeThemes.isNotEmpty()) {
            append("- Häufigste Fehlerthemen: ").append(context.topMistakeThemes.joinToString(", ")).append('\n')
        }
        append("Fokus nächste Woche: ").append(context.nextWeekFocus).append('\n')
        append("Ton: direkte Ansprache, konkret, ohne Floskeln, höchstens 150 Wörter.")
    }

    /** Deterministic offline letter. Same facts, same no-invention rule. */
    fun compose(context: WeeklyLetterContext): WeeklyLetter {
        val body = buildString {
            if (context.learnerName.isBlank()) {
                append("Hallo,\n\n")
            } else {
                append("Hallo ").append(context.learnerName).append(",\n\n")
            }
            if (context.sessionsCompleted > 0) {
                append("diese Woche hast du ")
                    .append(context.sessionsCompleted)
                    .append(if (context.sessionsCompleted == 1) " Einheit" else " Einheiten")
                    .append(" abgeschlossen")
                if (context.minutesLearned > 0) {
                    append(", insgesamt ").append(context.minutesLearned).append(" Minuten")
                }
                append(". ")
            } else {
                append("diese Woche war es still. Das kommt vor. Entscheidend ist der Wiedereinstieg. ")
            }
            if (context.wordsSaved > 0) {
                append(context.wordsSaved)
                    .append(if (context.wordsSaved == 1) " neues Wort ist" else " neue Wörter sind")
                    .append(" in deinem Wortschatz gelandet. ")
            }
            if (context.mistakesMastered > 0) {
                append("Stark: ")
                    .append(context.mistakesMastered)
                    .append(if (context.mistakesMastered == 1) " Fehler gilt" else " Fehler gelten")
                    .append(" jetzt als gemeistert. ")
            }
            if (context.topMistakeThemes.isNotEmpty()) {
                append("\n\nDein Journal zeigt gerade vor allem: ")
                    .append(context.topMistakeThemes.joinToString(", "))
                    .append(". Genau daran arbeiten wir weiter.")
            }
            append("\n\nNächste Woche liegt der Fokus auf: ")
                .append(context.nextWeekFocus)
                .append(".\n\nBis dahin,\ndein Coach")
        }
        return WeeklyLetter(
            subject = "Dein Wochenbrief (${context.weekLabel})",
            body = body,
            offlineFallback = true,
            aiPrompt = aiPrompt(context),
        )
    }
}
