package com.example.domain.engine

/**
 * One-tap learner feedback after an answered exercise (8 Dec 2026): "Zu leicht · Passend · Zu schwer · Unklar".
 * Pure and deterministic. Counters only (per estimator band) plus the ids of items the learner called unclear; no answers, no text.
 *
 * Effect on the learner-relative level hint: EASY and HARD each add one extra answer to the band's counter through
 * [LevelCalibration.record] (EASY as correct, HARD as not correct). FIT and UNCLEAR do not touch the calibration;
 * UNCLEAR only flags the item so it is not offered again.
 */
object ExerciseFeedback {
    /** Flagged ids are kept FIFO up to this many, so the file stays small. */
    const val MAX_FLAGGED = 500

    enum class Rating(val tag: String, val labelDe: String) {
        EASY("easy", "Zu leicht"),
        FIT("fit", "Passend"),
        HARD("hard", "Zu schwer"),
        UNCLEAR("unclear", "Unklar")
    }

    data class Tally(val easy: Int = 0, val fit: Int = 0, val hard: Int = 0, val unclear: Int = 0) {
        val total: Int get() = easy + fit + hard + unclear
        fun plus(rating: Rating): Tally = when (rating) {
            Rating.EASY -> copy(easy = easy + 1)
            Rating.FIT -> copy(fit = fit + 1)
            Rating.HARD -> copy(hard = hard + 1)
            Rating.UNCLEAR -> copy(unclear = unclear + 1)
        }
    }

    data class Stats(
        val byBand: Map<TextLevelEstimator.Band, Tally> = emptyMap(),
        /** Insertion-ordered ids of items flagged unclear. */
        val flagged: Set<String> = emptySet()
    )

    /** Calibration signal of a rating: true = counts as one more correct answer, false = one more miss, null = no signal. */
    fun calibrationSignal(rating: Rating): Boolean? = when (rating) {
        Rating.EASY -> true
        Rating.HARD -> false
        Rating.FIT, Rating.UNCLEAR -> null
    }

    /** [band] may be null (text too short to estimate): then only the flag is kept. */
    fun record(stats: Stats, itemId: String, band: TextLevelEstimator.Band?, rating: Rating): Stats {
        val byBand = if (band == null) stats.byBand else stats.byBand + (band to (stats.byBand[band] ?: Tally()).plus(rating))
        var flagged = stats.flagged
        if (rating == Rating.UNCLEAR && itemId.isNotBlank()) {
            val next = LinkedHashSet(flagged)
            next.remove(itemId)
            next.add(itemId)
            while (next.size > MAX_FLAGGED) next.remove(next.first())
            flagged = next
        }
        return Stats(byBand, flagged)
    }

    /** The same nudge applied to the level counters (pure twin of what the store writes). */
    fun nudge(stats: LevelCalibration.Stats, band: TextLevelEstimator.Band, rating: Rating): LevelCalibration.Stats {
        val signal = calibrationSignal(rating) ?: return stats
        return LevelCalibration.record(stats, band, signal)
    }

    /** "B2:e:f:h:u;C1_1:..." for the tallies. Zero rows are skipped. */
    fun encodeTallies(stats: Stats): String = stats.byBand.entries.filter { it.value.total > 0 }.joinToString(";") {
        val t = it.value
        "${it.key.name}:${t.easy}:${t.fit}:${t.hard}:${t.unclear}"
    }

    fun decodeTallies(text: String?): Map<TextLevelEstimator.Band, Tally> {
        if (text.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<TextLevelEstimator.Band, Tally>()
        for (part in text.split(';')) {
            val f = part.split(':')
            if (f.size != 5) continue
            val band = TextLevelEstimator.Band.entries.firstOrNull { it.name == f[0] } ?: continue
            val n = f.drop(1).map { it.toIntOrNull() ?: -1 }
            if (n.any { it < 0 }) continue
            out[band] = Tally(n[0], n[1], n[2], n[3])
        }
        return out
    }

    fun encodeFlagged(ids: Set<String>): String = ids.filter { it.isNotBlank() && ',' !in it }.joinToString(",")

    fun decodeFlagged(text: String?): Set<String> {
        if (text.isNullOrBlank()) return emptySet()
        return text.split(',').map { it.trim() }.filter { it.isNotEmpty() }.takeLast(MAX_FLAGGED).toCollection(LinkedHashSet())
    }
}

/**
 * Process-wide, in-memory view of the items the learner flagged "Unklar". Pure (no Android, no I/O): anyone building
 * exercises (the session text pool, callers of the article extractor) asks [isFlagged] by item id. The persisted copy and its
 * loading at startup live in the app's `ExerciseFeedbackPrefs`, which keeps this view in sync.
 */
object ExerciseFeedbackStore {
    @Volatile
    private var flagged: Set<String> = emptySet()

    fun isFlagged(id: String): Boolean = id in flagged

    fun flaggedCount(): Int = flagged.size

    fun replaceFlagged(ids: Set<String>) {
        flagged = ids.toSet()
    }

    fun markFlagged(id: String) {
        if (id.isNotBlank()) flagged = flagged + id
    }

    /** Test hook and learner-data wipe. */
    fun clear() {
        flagged = emptySet()
    }
}
