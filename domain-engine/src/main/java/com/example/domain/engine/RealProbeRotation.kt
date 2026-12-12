package com.example.domain.engine

import com.example.domain.model.C1QuizItem

/**
 * Real-sentence probes in the daily quiz pool (12 Dec 2026 engine audit, finding 3).
 *
 * The 3,900 sourced cloze items (Tatoeba, Wikipedia, Wikinews, UD German-GSD) used to be reachable only from
 * the "Grammatik fällig" screen, while the daily probe and repair pool was almost all model-written. Each day a
 * bounded, pillar-balanced slice joins the pool, so the pool stays small and the items rotate day by day.
 * [repairRank] lets repair prefer real material: real sourced first, then items generated for this learner's
 * mistakes, then everything else.
 */
object RealProbeRotation {
    const val PER_PILLAR_PER_DAY = 40

    /** Up to [perPillar] items per pillar, a different deterministic slice each [epochDay]. */
    fun forDay(items: List<C1QuizItem>, epochDay: Long, perPillar: Int = PER_PILLAR_PER_DAY): List<C1QuizItem> {
        if (items.isEmpty() || perPillar <= 0) return emptyList()
        return items.groupBy { it.pillar }
            .toSortedMap(compareBy { it.ordinal })
            .flatMap { (pillar, group) ->
                val seed = epochDay * 31 + pillar.ordinal
                group.sortedBy { it.id }.shuffled(java.util.Random(seed)).take(perPillar)
            }
    }

    /** Probe-id prefixes of the everyday banks: colloquial reduced forms/particles and Schwäbisch (12 Dec 2026). */
    val EVERYDAY_PREFIXES = listOf("cloze_ugs-", "cloze_schwaeb-", "cloze_alltag-")
    const val EVERYDAY_PER_BANK_PER_DAY = 12

    /**
     * Owner focus (12 Dec 2026): fast informal German and Schwäbisch every day. Takes [perBank] items from each
     * everyday bank, day-seeded like [forDay]; duplicates of the pillar slice are removed by the caller's distinctBy.
     */
    fun everyday(items: List<C1QuizItem>, epochDay: Long, perBank: Int = EVERYDAY_PER_BANK_PER_DAY): List<C1QuizItem> =
        EVERYDAY_PREFIXES.flatMapIndexed { i, prefix ->
            items.filter { it.id.startsWith(prefix) }.sortedBy { it.id }
                .shuffled(java.util.Random(epochDay * 53 + i)).take(perBank)
        }

    fun isRealSourced(item: C1QuizItem): Boolean = !item.isAiGenerated && !item.sourceResourceUrl.isNullOrBlank()

    /** 0 = real sourced, 1 = generated for this learner, 2 = other. Lower ranks first. */
    fun repairRank(item: C1QuizItem): Int = when {
        isRealSourced(item) -> 0
        item.isAiGenerated -> 1
        else -> 2
    }
}
