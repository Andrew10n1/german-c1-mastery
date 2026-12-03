package com.example.domain.engine


/**
 * Session variety guard, 3 Dec 2026, Instinct (owner direction: same-shape sessions
 * feel repetitive, so the planner needs a recency signal).
 *
 * One entry per played beat: which format, which topic/anchor, which item — never
 * personal data. The log is small and rolling (21 days, hard cap), so it lives in a
 * preferences DataStore in the app layer; ALL logic stays here, pure and testable.
 *
 * Consumers:
 *  - [recentFormats]/[recentTopics]: StintSequenceOptimizer's novelty bonus
 *    (formats/topics NOT seen in the last 2-3 days earn a bounded EVPM bonus).
 *  - [usedAnchorIds]: finished reading/listening anchors are excluded until the
 *    pool is used up (optimizer falls back to the full pool then).
 *  - [wildcardForDay]: one rotating wildcard slot per day (story, dictation,
 *    mini-game, reader deck), deterministic per epoch day.
 */
data class SessionContentEntry(
    val epochDay: Long,
    val beatType: String,
    val topicId: String,
    val itemId: String
)

/** The rotating daily wildcard format. */
enum class SessionWildcard(val id: String) {
    STORY("story"),
    DICTATION("dictation"),
    MINI_GAME("mini_game"),
    READER_DECK("reader_deck")
}

object SessionVarietyLog {

    /** Entries older than this many days fall out of the log. */
    const val RETENTION_DAYS = 21L

    /** Hard cap so the preference value stays small. */
    const val MAX_ENTRIES = 500

    /** Novelty window: formats/topics played within the last N days count as seen. */
    const val NOVELTY_WINDOW_DAYS = 3L

    /** Append [additions], prune entries older than the retention window, cap the size. */
    fun record(
        existing: List<SessionContentEntry>,
        additions: List<SessionContentEntry>,
        todayEpochDay: Long
    ): List<SessionContentEntry> {
        val cutoff = todayEpochDay - RETENTION_DAYS
        val merged = (existing + additions).filter { it.epochDay >= cutoff }
        return if (merged.size <= MAX_ENTRIES) merged else merged.takeLast(MAX_ENTRIES)
    }

    /** Beat formats played within the novelty window (today included). */
    fun recentFormats(
        log: List<SessionContentEntry>,
        todayEpochDay: Long,
        windowDays: Long = NOVELTY_WINDOW_DAYS
    ): Set<String> = log
        .filter { it.epochDay > todayEpochDay - windowDays }
        .map { it.beatType }
        .toSet()

    /** Topics/anchors played within the novelty window (today included). */
    fun recentTopics(
        log: List<SessionContentEntry>,
        todayEpochDay: Long,
        windowDays: Long = NOVELTY_WINDOW_DAYS
    ): Set<String> = log
        .filter { it.epochDay > todayEpochDay - windowDays && it.topicId.isNotBlank() }
        .map { it.topicId }
        .toSet()

    /** Item ids played within the novelty window (today included). */
    fun recentItems(
        log: List<SessionContentEntry>,
        todayEpochDay: Long,
        windowDays: Long = NOVELTY_WINDOW_DAYS
    ): Set<String> = log
        .filter { it.epochDay > todayEpochDay - windowDays && it.itemId.isNotBlank() }
        .map { it.itemId }
        .toSet()

    /**
     * Anchor ids used at any point inside the retention window. Feeds the
     * finished-anchor exclusion: anchors stay out until every fresh anchor is used.
     */
    fun usedAnchorIds(log: List<SessionContentEntry>): Set<String> = log
        .filter { it.topicId.isNotBlank() }
        .map { it.topicId }
        .toSet()

    /**
     * One rotating wildcard slot per day, deterministic from the epoch day so every
     * surface agrees on today's pick and the four formats cycle evenly.
     */
    fun wildcardForDay(epochDay: Long): SessionWildcard =
        SessionWildcard.entries[
        (((epochDay % SessionWildcard.entries.size) + SessionWildcard.entries.size) % SessionWildcard.entries.size).toInt()
    ]
}
