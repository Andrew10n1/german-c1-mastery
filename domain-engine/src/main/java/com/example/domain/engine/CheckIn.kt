package com.example.domain.engine

/**
 * The 4-week "Check-in" (9 Dec 2026, slice placement-checkin): a short re-placement on the same CAT engine, with items the
 * learner already answered de-prioritised, whose result is one more point on the level history line in Fortschritt.
 *
 * It is offered on Fortschritt, not as a notification. Only measured grammar pillars may nudge prior estimates;
 * check-in is short and is not proof that an unmeasured or unchanged area was confirmed.
 */
object CheckIn {
    const val INTERVAL_DAYS = 28
    private const val DAY_MS = 86_400_000L

    /**
     * Shorter than the first placement (16-28 questions): at least one answer per pillar, fewer in total.
     * Schreiben/Sprechen contribute one production task each (15 Dec 2026): 8 pillar + 2 Lesen + 2 Hören + 1 + 1
     * still fits the 16-item budget.
     */
    fun config(seenItemIds: Set<String>): PlacementCat.Config = PlacementCat.Config(
        minItems = 12,
        maxItems = 16,
        minPerPillar = 1,
        seTarget = 0.45,
        avoidItemIds = seenItemIds,
        minPerSkill = 2,
        minPerProductionSkill = 1
    )

    /** Largest move of one pillar's mastery (0-100 scale) a single check-in may cause. */
    const val BLEND_MAX_STEP = 6f
    /** Share of the Kalman gain that is applied: a short, noisy measurement only nudges. */
    private const val BLEND_DAMPING = 0.5f
    private const val BLEND_MAX_WEIGHT = 0.35f

    /** One pillar after blending: [after] is what the learner model should hold now. */
    data class BlendedPillar(
        val pillar: com.example.domain.model.C1Pillar,
        val before: Float,
        val measured: Float,
        val after: Float,
        val sigmaAfter: Float,
        val weight: Float
    )

    /**
     * Blend a check-in into the level the learner model already holds (10 Dec 2026, owner decision: "nudge toward measured,
     * damped"). Per pillar that has at least one check-in answer: weight = 0.5 x Kalman gain (current sigma^2 over current plus
     * measured sigma^2), capped at 0.35; the move is capped at [BLEND_MAX_STEP] mastery points; the sigma shrinks only by half
     * of the information the measurement carries. Pillars without an answer are untouched. A pillar that moved a lot in
     * practice since the last placement is pulled back only a little, because the measurement is short and the practice
     * estimate is the better-informed one. Pure.
     */
    fun blend(
        current: Map<com.example.domain.model.C1Pillar, Pair<Float, Float>>,
        result: PlacementEngine.PlacementResult
    ): List<BlendedPillar> = result.placedPillars.mapNotNull { placed ->
        if (placed.answered < 1) return@mapNotNull null
        val (mastery, sigma) = current[placed.pillar] ?: return@mapNotNull null
        val sCur = sigma.coerceAtLeast(1f)
        val sMeas = placed.confidenceSigma.coerceAtLeast(1f)
        val gain = (sCur * sCur) / (sCur * sCur + sMeas * sMeas)
        val weight = (gain * BLEND_DAMPING).coerceIn(0f, BLEND_MAX_WEIGHT)
        val step = ((placed.masteryScore - mastery) * weight).coerceIn(-BLEND_MAX_STEP, BLEND_MAX_STEP)
        val after = (mastery + step).coerceIn(25f, 95f)
        val infoAfter = 1f / (sCur * sCur) + BLEND_DAMPING / (sMeas * sMeas)
        BlendedPillar(placed.pillar, mastery, placed.masteryScore, after, (1f / kotlin.math.sqrt(infoAfter)).coerceIn(5f, 20f), weight)
    }

    /** German sentence for the check-in result: how many pillars moved, and that the move is small. */
    fun blendSentence(blended: List<BlendedPillar>): String {
        val moved = blended.count { kotlin.math.abs(it.after - it.before) >= 0.5f }
        if (blended.isEmpty()) return "Keine Grammatikbereiche wurden gemessen. Deine Einstufung bleibt unverändert."
        return if (moved == 0) "In den gemessenen Grammatikbereichen gab es keine nennenswerte Änderung."
        else "Das Check-in hat $moved Bereiche leicht in Richtung des Messwerts verschoben (höchstens ${BLEND_MAX_STEP.toInt()} Punkte je Bereich). " +
            "Es ist eine kurze Messung, deshalb zählt sie nur gedämpft."
    }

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
