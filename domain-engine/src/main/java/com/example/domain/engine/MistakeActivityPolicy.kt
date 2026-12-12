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
 *    oldest open production mistake of that archetype; [PRODUCTION_PASSES] independent passes resolve it.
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

    /**
     * Clean passes a production mistake needs (owner rule, 12 Dec 2026): mastered only after correct use in several
     * independent contexts. Each pass is a correct answer to a DIFFERENT exercise of the same error type, so 3 passes are
     * 3 independent contexts; a recurring error needs 4.
     */
    const val PRODUCTION_PASSES = 3

    fun requiredProductionPasses(mistake: MistakeLedgerEntity): Int =
        if (mistake.occurrences >= 2) PRODUCTION_PASSES + 1 else PRODUCTION_PASSES

    /** One clean repair pass from an independent exercise; resolves after [requiredProductionPasses]. */
    fun applyRepairPass(mistake: MistakeLedgerEntity, nowMs: Long): MistakeLedgerEntity {
        val passes = mistake.remediationPasses + 1
        val required = requiredProductionPasses(mistake)
        return mistake.copy(remediationPasses = passes, isResolved = passes >= required, lastSeenAt = nowMs)
    }

    /**
     * A production mistake seen again (owner's diagnosis, 12 Dec 2026: track recurrence). The ledger keeps one row per
     * error, so a repeat counts up [MistakeLedgerEntity.occurrences], reopens the row and restarts the repair passes;
     * with occurrences >= 2 it then needs one extra independent correct use ([requiredProductionPasses]).
     */
    fun recordOccurrence(existing: MistakeLedgerEntity?, fresh: MistakeLedgerEntity): MistakeLedgerEntity =
        fresh.copy(
            occurrences = (existing?.occurrences ?: 0) + 1,
            remediationPasses = 0,
            isResolved = false
        )
}
