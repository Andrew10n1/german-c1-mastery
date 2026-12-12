package com.example.domain.engine

import com.example.data.local.MistakeLedgerEntity

/**
 * Which mistake-ledger rows count as "active" for the daily plan, and how production mistakes get repaired
 * (12 Dec 2026 engine audit, finding 1).
 *
 * Writing feedback (`writing_*`), situation speaking (`sit_*`) and spontaneous speaking (`pf_*`) record
 * mistakes that no exercise can ever re-present, so before this policy they stayed unresolved forever. Every
 * plan gate keyed on "any unresolved mistake" (Discover beat, weekly rhythm, authentic lesson, repair-first
 * order) then stayed on for good. Two rules fix that without deleting anything:
 *  - the planner only sees mistakes seen within [ACTIVE_WINDOW_DAYS]; older rows stay in the ledger;
 *  - a correct quiz answer of the same [com.example.domain.model.ErrorArchetype] is one repair pass for the
 *    oldest open production mistake of that archetype, with the quiz rule (1 pass, 2 for recurring errors).
 * Pure functions; the controller does the I/O.
 */
object MistakeActivityPolicy {
    const val ACTIVE_WINDOW_DAYS = 21
    private const val DAY_MS = 86_400_000L

    private val PRODUCTION_PREFIXES = listOf("writing_", "sit_", "pf_")

    fun isProductionMistake(mistake: MistakeLedgerEntity): Boolean =
        PRODUCTION_PREFIXES.any { mistake.mistakeKey.startsWith(it) }

    /** Unresolved mistakes seen within the active window, in the input order. */
    fun active(mistakes: List<MistakeLedgerEntity>, nowMs: Long): List<MistakeLedgerEntity> {
        val cutoff = nowMs - ACTIVE_WINDOW_DAYS * DAY_MS
        return mistakes.filter { !it.isResolved && it.lastSeenAt >= cutoff }
    }

    /** The open production mistake a correct answer of [archetypeId] repairs: the least recently seen one. */
    fun productionRepairTarget(mistakes: List<MistakeLedgerEntity>, archetypeId: String): MistakeLedgerEntity? =
        mistakes
            .filter { !it.isResolved && isProductionMistake(it) && it.archetypeId == archetypeId }
            .minWithOrNull(compareBy<MistakeLedgerEntity> { it.lastSeenAt }.thenBy { it.mistakeKey })

    /** One clean repair pass; resolves after 1 pass, or 2 when the error recurred (same rule as quiz mistakes). */
    fun applyRepairPass(mistake: MistakeLedgerEntity, nowMs: Long): MistakeLedgerEntity {
        val passes = mistake.remediationPasses + 1
        val required = if (mistake.occurrences >= 2) 2 else 1
        return mistake.copy(remediationPasses = passes, isResolved = passes >= required, lastSeenAt = nowMs)
    }
}
