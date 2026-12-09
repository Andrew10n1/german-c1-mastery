package com.example.domain.engine

/**
 * The 4-week "Check-in" (9 Dec 2026, slice placement-checkin): a short re-placement on the same CAT engine, with items the
 * learner already answered de-prioritised, whose result is one more point on the level history line in Fortschritt.
 *
 * Honest by design: it is offered (a card on Fortschritt, never a notification), it does not touch the learner model
 * (pillar masteries stay as the practice engine has them), and its result is an ESTIMATE from about 12-16 questions, so it
 * is wider than the first placement and says so.
 */
object CheckIn {
    const val INTERVAL_DAYS = 28
    private const val DAY_MS = 86_400_000L

    /** Shorter than the first placement (16-28 questions): at least one answer per pillar, fewer in total. */
    fun config(seenItemIds: Set<String>): PlacementCat.Config = PlacementCat.Config(
        minItems = 12,
        maxItems = 16,
        minPerPillar = 1,
        seTarget = 0.45,
        avoidItemIds = seenItemIds
    )

    sealed interface Status {
        /** No placement has ever produced a level point: the Einstufung comes first, no check-in card. */
        data object NoBaseline : Status
        data class NotYet(val daysSinceLast: Int, val daysLeft: Int) : Status
        data class Due(val daysSinceLast: Int) : Status
    }

    /** Based on the latest level measurement of any kind (a placement counts as a check-in). Clock moved back counts as 0 days. */
    fun status(history: List<ProgressSeries.LevelMeasurement>, nowMs: Long): Status {
        val last = history.maxOfOrNull { it.timeMs } ?: return Status.NoBaseline
        val days = ((nowMs - last) / DAY_MS).coerceAtLeast(0).toInt()
        return if (days >= INTERVAL_DAYS) Status.Due(days) else Status.NotYet(days, INTERVAL_DAYS - days)
    }

    /** z for an 80 % interval of the estimate. */
    private const val Z80 = 1.2816

    /** The bands an 80 % interval of the estimate (theta +- 1.28 se) spans; both equal when it stays inside one band. */
    fun bandRange(theta: Double, se: Double): Pair<PlacementCat.Band, PlacementCat.Band> {
        val half = Z80 * se.coerceAtLeast(0.0)
        return PlacementCat.Band.forTheta(theta - half) to PlacementCat.Band.forTheta(theta + half)
    }

    /** German one-liner for the confidence band; null when [se] is not a usable number. */
    fun rangeSentence(theta: Double, se: Double): String? {
        if (!theta.isFinite() || !se.isFinite()) return null
        val (lo, hi) = bandRange(theta, se)
        return if (lo == hi) "Mit etwa 80 % Sicherheit liegst du innerhalb von ${lo.labelDe}."
        else "Mit etwa 80 % Sicherheit liegst du zwischen ${lo.labelDe} und ${hi.labelDe}."
    }
}
