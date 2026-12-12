package com.example.domain.engine

/**
 * Cross-day memory of the real sources the learner worked with (12 Dec 2026, resource pipeline). Pure: encode/decode
 * and update functions only; the app persists the encoded string.
 *
 * Why: the daily pick must keep bringing new material over weeks without repeating a text already practised, and the
 * learner's results per source should steer later picks. A text is identified by its content [ResourceVetter.fingerprint],
 * so the same story reached through two feeds or a later re-fetch still counts as seen.
 *
 * Rules:
 * - a text practised (at least one answer) within [REPEAT_BLOCK_DAYS] days is not offered again;
 * - per-source accuracy over at least [MIN_SOURCE_ANSWERS] answers gives a difficulty signal: above [TOO_EASY] the
 *   source is too easy for now, below [TOO_HARD] too hard, in between it is the productive zone (see [ResourceRoiRanker]);
 * - at most [MAX_RECORDS] records are kept, the least recently shown dropped first.
 */
data class StudyRecord(
    val fingerprint: String,
    val sourceName: String,
    val media: StudyMediaKind,
    val lastShownDay: Long,
    val answered: Int,
    val correct: Int
)

object StudyHistory {
    const val MAX_RECORDS = 400
    const val REPEAT_BLOCK_DAYS = 45L
    const val MIN_SOURCE_ANSWERS = 10
    const val TOO_EASY = 0.9
    const val TOO_HARD = 0.5

    private fun clean(s: String) = s.replace('|', '/').replace('\n', ' ').replace('\r', ' ')

    fun encode(records: List<StudyRecord>): String = records.joinToString("\n") { r ->
        listOf(r.fingerprint, r.lastShownDay, r.answered, r.correct, r.media.name, clean(r.sourceName)).joinToString("|")
    }

    /** Malformed lines are skipped; an unknown media name reads as ARTICLE. */
    fun decode(raw: String?): List<StudyRecord> = raw.orEmpty().lineSequence().mapNotNull { line ->
        val p = line.split('|')
        if (p.size < 6 || p[0].isBlank()) return@mapNotNull null
        val day = p[1].toLongOrNull() ?: return@mapNotNull null
        val answered = p[2].toIntOrNull() ?: return@mapNotNull null
        val correct = p[3].toIntOrNull() ?: return@mapNotNull null
        val media = StudyMediaKind.entries.firstOrNull { it.name == p[4] } ?: StudyMediaKind.ARTICLE
        StudyRecord(p[0], p.subList(5, p.size).joinToString("/"), media, day, answered.coerceAtLeast(0), correct.coerceIn(0, answered.coerceAtLeast(0)))
    }.toList()

    /** Adds one answer for [fingerprint] (creating the record on the first answer) and stamps [epochDay]. */
    fun recordAnswer(
        records: List<StudyRecord>,
        fingerprint: String,
        sourceName: String,
        media: StudyMediaKind,
        epochDay: Long,
        correct: Boolean
    ): List<StudyRecord> {
        val old = records.firstOrNull { it.fingerprint == fingerprint }
        val updated = StudyRecord(
            fingerprint, sourceName, media, epochDay,
            (old?.answered ?: 0) + 1, (old?.correct ?: 0) + if (correct) 1 else 0
        )
        return (records.filter { it.fingerprint != fingerprint } + updated)
            .sortedBy { it.lastShownDay }
            .takeLast(MAX_RECORDS)
    }

    /** Fingerprints practised within [REPEAT_BLOCK_DAYS] days before [epochDay] (inclusive of today). */
    fun blocked(records: List<StudyRecord>, epochDay: Long): Set<String> =
        records.filter { it.answered > 0 && epochDay - it.lastShownDay < REPEAT_BLOCK_DAYS }.map { it.fingerprint }.toSet()

    /** Accuracy per source name, only for sources with at least [MIN_SOURCE_ANSWERS] answers. */
    fun sourceAccuracy(records: List<StudyRecord>): Map<String, Double> =
        records.groupBy { it.sourceName }.mapNotNull { (source, rs) ->
            val a = rs.sumOf { it.answered }
            if (a < MIN_SOURCE_ANSWERS) null else source to rs.sumOf { it.correct }.toDouble() / a
        }.toMap()
}
