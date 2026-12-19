package com.example.domain.weeklyletter

import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeRecord

/** Local activity notes are distinct from the measured ability recap and its thresholds. */
object WeeklyBriefFacts {
    data class SessionResult(val id: String?, val timeMs: Long, val scoreUsable: Boolean)
    data class Stage(val completedAtMs: Long?, val estimatedMinutes: Int)
    data class SavedWord(val savedAtMs: Long, val dueAtMs: Long?)

    fun assemble(
        window: WeeklyBriefWindow,
        results: List<SessionResult>,
        completedStages: List<Stage>,
        savedWords: List<SavedWord>,
        journal: List<MistakeRecord>,
        categoryLabel: (MistakeRecord) -> String,
    ): WeeklyLetterContext {
        val sessions = results.filter { it.scoreUsable && window.containsMillis(it.timeMs) }
            .mapNotNull { it.id?.takeIf(String::isNotBlank) }.distinct().size
        val minutes = completedStages.filter { it.completedAtMs?.let(window::containsMillis) == true }
            .sumOf { it.estimatedMinutes.coerceAtLeast(0) }
        val newWords = savedWords.count { window.containsMillis(it.savedAtMs) }
        val dueWords = savedWords.count { it.dueAtMs?.let { due -> due in 1..window.asOfMs } == true }
        val witnessed = journal.filter { window.containsSeconds(it.lastSeenEpochSec) }
        val themes = ErrorJournalEngine.digest(witnessed, window.asOfMs / 1000, limit = witnessed.size)
            .map { categoryLabel(it.record) }.distinct().take(3)
        return WeeklyLetterContext(
            learnerName = "",
            weekLabel = window.label,
            sessionsCompleted = sessions,
            minutesLearned = minutes,
            wordsSaved = newWords,
            mistakesNew = journal.count { window.containsSeconds(it.firstSeenEpochSec) },
            // The journal has no timestamp for the resolved flag. This is its current total, not a weekly change.
            mistakesMastered = journal.count { it.mastered },
            topMistakeThemes = themes,
            nextWeekFocus = WeeklyLetterFocus.choose(themes, sessions, dueWords),
        )
    }
}
