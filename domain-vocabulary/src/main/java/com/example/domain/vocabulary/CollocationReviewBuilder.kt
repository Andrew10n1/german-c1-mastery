package com.example.domain.vocabulary

/**
 * Point 4 of the upgrade list: collocations and active vocabulary come back in
 * review, then get reused in an unfamiliar situation instead of only being
 * recognised. Each day the builder rotates a window through the
 * frequency-ordered registry, so later sessions bring back a different set of
 * the same expressions; the transfer task drops one of them into an authored
 * situation the learner has not seen it in.
 *
 * Nothing is invented: expressions trace to CollocationRegistry sources, the
 * situations are authored here.
 */
object CollocationReviewBuilder {

    data class TransferTask(
        val expression: String,
        val situationDe: String,
        /** Authored clunky equivalent, when the registry entry has one. */
        val clunkyEquivalentDe: String?,
        val promptDe: String
    )

    /**
     * Today's review set: a stable per-day window over the frequency-ordered
     * entries. Day 0 starts at the most frequent expression; later days step
     * through the rest and wrap around, so expressions return on rotation
     * instead of disappearing after first introduction.
     */
    fun dailyReview(
        entries: List<CollocationEntry>,
        ranker: VocabularyFrequencyRanker,
        epochDay: Long,
        count: Int = 3
    ): List<CollocationEntry> {
        if (entries.isEmpty() || count <= 0) return emptyList()
        val ordered = CollocationRegistry.orderedForIntroduction(entries, ranker)
        val start = ((epochDay % ordered.size) * count).toInt() % ordered.size
        return (0 until count.coerceAtMost(ordered.size)).map { ordered[(start + it) % ordered.size] }
    }

    /**
     * Reuse task for one of today's review entries: use the expression in an
     * unfamiliar situation, avoiding the literal rendering when one is authored.
     */
    fun transferTask(
        reviewSet: List<CollocationEntry>,
        epochDay: Long
    ): TransferTask? {
        if (reviewSet.isEmpty()) return null
        val entry = reviewSet[((epochDay % reviewSet.size) + 1).toInt() % reviewSet.size]
        val situation = SITUATIONS[((epochDay % SITUATIONS.size) + reviewSet.indexOf(entry)).toInt() % SITUATIONS.size]
        val prompt = buildString {
            append("Nutze „")
            append(entry.expression)
            append("“ in einer neuen Situation: ")
            append(situation)
            append(".")
            entry.clunkyEquivalentDe?.let {
                append(" Sage es nicht wie ")
                append(it)
                append(".")
            }
        }
        return TransferTask(
            expression = entry.expression,
            situationDe = situation,
            clunkyEquivalentDe = entry.clunkyEquivalentDe,
            promptDe = prompt
        )
    }

    private val SITUATIONS = listOf(
        "Kleingtalk vor dem Meeting mit einer Kollegin aus der IT",
        "Ein Mitarbeiterbriefing, bei dem du ein Problem erklärst",
        "Ein Telefonat mit einer verärgerten Kundin",
        "Eine E-Mail an deinen Vermieter",
        "Eine Sprechstunde an der Uni",
        "Ein Vorstellungsgespräch auf Deutsch",
        "Die Urlaubsplanung im Freundeskreis",
        "Ein Stand-up, in dem du einen technischen Fehler erklärst",
        "Smalltalk beim Firmenfeier-Buffet",
        "Ein Gespräch mit der Hausverwaltung über einen Termin"
    )
}
