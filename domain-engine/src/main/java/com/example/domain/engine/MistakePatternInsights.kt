package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.model.ErrorArchetype

/**
 * Data for a mistake-insights screen (owner wave 4, 12 Dec 2026): which error patterns keep coming back over the weeks.
 * One row per error type from the mistake ledger, strongest problem first. It separates where a mistake came from
 * (own writing or speaking vs. a quiz answer), counts recurrences, and shows the newest wrong -> right example so the
 * screen can quote the learner's own sentence. Pure, no I/O.
 */
object MistakePatternInsights {
    private const val DAY_MS = 86_400_000L
    const val RECENT_DAYS = 14L

    enum class Trend { RISING, STEADY, FADING }

    data class Example(val wrong: String, val right: String, val explanationDe: String, val seenAt: Long)

    data class PatternRow(
        val archetypeId: String,
        val labelDe: String,
        /** All recorded occurrences of this error type (repeats included). */
        val totalOccurrences: Int,
        val open: Int,
        val mastered: Int,
        /** Open mistakes that already came back at least once. */
        val recurring: Int,
        /** Open mistakes from the learner's own writing or speaking (not quiz choices). */
        val openInOwnProduction: Int,
        /** Mistakes last seen within [RECENT_DAYS] vs. the [RECENT_DAYS] before that. */
        val seenRecently: Int,
        val seenBefore: Int,
        val trend: Trend,
        val latest: Example?
    )

    fun rows(mistakes: List<MistakeLedgerEntity>, nowMs: Long): List<PatternRow> {
        val recentCut = nowMs - RECENT_DAYS * DAY_MS
        val beforeCut = nowMs - 2 * RECENT_DAYS * DAY_MS
        return mistakes.groupBy { it.archetypeId }.map { (archetype, list) ->
            val open = list.filterNot { it.isResolved }
            val recent = list.count { it.lastSeenAt >= recentCut }
            val before = list.count { it.lastSeenAt in beforeCut until recentCut }
            val newest = open.maxByOrNull { it.lastSeenAt } ?: list.maxByOrNull { it.lastSeenAt }
            PatternRow(
                archetypeId = archetype,
                labelDe = ErrorArchetype.entries.firstOrNull { it.id == archetype }?.labelDe ?: archetype,
                totalOccurrences = list.sumOf { it.occurrences.coerceAtLeast(1) },
                open = open.size,
                mastered = list.size - open.size,
                recurring = open.count { it.occurrences >= 2 },
                openInOwnProduction = open.count { MistakeActivityPolicy.isProductionMistake(it) },
                seenRecently = recent,
                seenBefore = before,
                trend = when {
                    recent > before -> Trend.RISING
                    recent < before -> Trend.FADING
                    else -> Trend.STEADY
                },
                latest = newest?.let { Example(it.wrongChoice, it.correctForm, it.explanationDe, it.lastSeenAt) }
            )
        }.sortedWith(
            compareByDescending<PatternRow> { it.recurring }
                .thenByDescending { it.open }
                .thenByDescending { it.totalOccurrences }
        )
    }
}
