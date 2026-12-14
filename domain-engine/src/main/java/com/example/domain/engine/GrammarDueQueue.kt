package com.example.domain.engine

import com.example.domain.errorjournal.MistakeRecord

/**
 * Persisted state of one grammar-pattern card. Same fields FSRS needs for a vocabulary card
 * (stability, difficulty, last review); [dueMs] is derived from FSRS's interval at the learner's target retention.
 */
data class GrammarCardState(
    val patternId: String,
    val stabilityDays: Float,
    val difficulty: Float,
    val lastReviewedMs: Long,
    val dueMs: Long,
    val reviews: Int,
    val lapses: Int
)

/**
 * Pattern-level review on top of the existing [FsrsScheduler] (not a second scheduler). One review event is one
 * round of exercises tagged with the pattern: the share answered correctly becomes the FSRS grade.
 */
object GrammarPatternScheduler {
    private const val DAY_MS = 86_400_000L

    /** 1 = mostly wrong (lapse), 2 = half or more right, 3 = all right. Null when nothing was answered. */
    fun gradeForRound(correct: Int, total: Int): Int? {
        if (total <= 0) return null
        val c = correct.coerceIn(0, total)
        return when {
            c == total -> 3
            c * 2 >= total -> 2
            else -> 1
        }
    }

    fun review(
        prev: GrammarCardState?,
        patternId: String,
        grade: Int,
        nowMs: Long,
        targetRetention: Float = 0.90f,
        weights: FsrsWeights = FsrsWeights.DEFAULT
    ): GrammarCardState {
        val g = grade.coerceIn(1, 4)
        val elapsedDays = if (prev == null) 0f else (nowMs - prev.lastReviewedMs).coerceAtLeast(0L).toFloat() / DAY_MS
        val s = FsrsScheduler.next(prev?.stabilityDays, prev?.difficulty, g, elapsedDays, targetRetention, weights)
        return GrammarCardState(
            patternId = patternId,
            stabilityDays = s.stabilityDays,
            difficulty = s.difficulty,
            lastReviewedMs = nowMs,
            dueMs = nowMs + (s.intervalDays * DAY_MS).toLong(),
            reviews = (prev?.reviews ?: 0) + 1,
            lapses = (prev?.lapses ?: 0) + if (g == 1) 1 else 0
        )
    }
}

/** A pattern the learner should practise now. [retrievability] is null for a pattern never reviewed. */
data class DueGrammarPattern(
    val pattern: GrammarPattern,
    val retrievability: Float?,
    val overdueDays: Float,
    val isNew: Boolean
)

/**
 * Which grammar patterns are due. Pure, so other screens (Heute, Schwachstellen) can read the same list through
 * [due] / [count] without depending on this feature's screen.
 *
 * A pattern is due when it has a card whose due time has passed, or when it has no card yet but is in [seeds]
 * (patterns the learner's own Fehler-Journal points at, see [seedsFromJournal]). Patterns never seen and never
 * journaled are not due: the queue does not dump the whole catalogue on a new learner.
 */
object GrammarDueQueue {
    private const val DAY_MS = 86_400_000L

    fun due(
        states: Map<String, GrammarCardState>,
        seeds: Set<String>,
        nowMs: Long,
        limit: Int = Int.MAX_VALUE,
        /** When set, only these pattern ids are offered (those with real exercises available). */
        available: Set<String>? = null
    ): List<DueGrammarPattern> {
        val reviewed = mutableListOf<DueGrammarPattern>()
        val fresh = mutableListOf<DueGrammarPattern>()
        for (p in GrammarPatternCatalog.all) {
            if (available != null && p.id !in available) continue
            val st = states[p.id]
            if (st != null) {
                if (st.dueMs > nowMs) continue
                val elapsed = (nowMs - st.lastReviewedMs).coerceAtLeast(0L).toFloat() / DAY_MS
                reviewed += DueGrammarPattern(
                    p, FsrsScheduler.retrievability(st.stabilityDays, elapsed),
                    (nowMs - st.dueMs).toFloat() / DAY_MS, isNew = false
                )
            } else if (p.id in seeds) {
                fresh += DueGrammarPattern(p, null, 0f, isNew = true)
            }
        }
        return (reviewed.sortedBy { it.retrievability } + fresh).take(limit.coerceAtLeast(0))
    }

    fun count(states: Map<String, GrammarCardState>, seeds: Set<String>, nowMs: Long, available: Set<String>? = null): Int =
        due(states, seeds, nowMs, available = available).size

    /**
     * Patterns the learner named as recurring weak spots (verb position after connectors, spoken register,
     * noun-verb phrases). Only ids that already exist in [GrammarPatternCatalog]: adjective endings, capitalisation
     * and writing word order have no catalogue pattern yet, so they are not listed and nothing is invented.
     */
    val SELF_REPORTED_SEEDS: Set<String> = setOf(
        "konnektor_konzessiv", "konnektor_kausal", "konnektor_temporal", "konnektor_konditional",
        "umgangssprache_wort", "umgangssprache_partikel", "umgangssprache_kontraktion",
        "funktionsverbgefuege"
    )

    /** Pattern ids named by active (not mastered) journal records. */
    fun seedsFromJournal(records: List<MistakeRecord>): Set<String> =
        records.asSequence().filter { !it.mastered }
            .mapNotNull { GrammarPatternCatalog.forMistake(it.category, it.wrongForm, it.correctForm)?.id }
            .toSet()
}
