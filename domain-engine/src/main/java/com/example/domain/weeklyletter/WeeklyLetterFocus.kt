package com.example.domain.weeklyletter

/**
 * Wochen-Brief focus line — Lane H audit fix, 3 Dec 2026 (Instinct).
 *
 * Picks next week's focus from real weekly numbers only, never a hardcoded
 * sentence: the top active mistake theme when the journal has one, a
 * re-entry nudge when the week had no sessions, due saved-word reviews when
 * those are waiting, and only then the generic continuation line.
 */
object WeeklyLetterFocus {

    fun choose(
        topMistakeThemes: List<String>,
        sessionsThisWeek: Int,
        dueReviews: Int,
    ): String = when {
        topMistakeThemes.isNotEmpty() -> "Fehlerthema: ${topMistakeThemes.first()}"
        sessionsThisWeek == 0 -> "Wiedereinstieg: jeden Tag eine kurze Einheit"
        dueReviews > 0 -> "Wortschatz festigen: $dueReviews fällige Wiederholungen"
        else -> "Weiter an deinen aktiven Mustern arbeiten."
    }
}
