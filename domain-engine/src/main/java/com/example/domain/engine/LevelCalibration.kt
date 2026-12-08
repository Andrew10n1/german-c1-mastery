package com.example.domain.engine

/**
 * Learner-relative reading of [TextLevelEstimator] bands (8 Dec 2026). Pure and deterministic.
 *
 * The estimator band is a text-only prior ("Schätzung"). This adds a second, separate signal: how the learner's own gap
 * exercises (answered under articles of that estimated band) went. The result is a hint, "für dich: eher leicht / passend /
 * eher schwer", never a CEFR claim and never a replacement for the "Schätzung" label. Below [MIN_TOTAL] answered exercises
 * there is no hint at all. Gap exercises have four options, so chance level is 25 percent; thresholds are priors, not fitted.
 */
object LevelCalibration {
    const val MIN_TOTAL = 15
    /** A band's own success rate is used only from this many answers in that band. */
    const val MIN_PER_BAND = 5
    const val EASY_RATE = 0.85
    const val HARD_RATE = 0.60
    /** Rate at or above which a band counts as comfortable when picking [comfortBand]. */
    const val COMFORT_RATE = 0.70
    /** Per-band counters are halved when they reach this, so the numbers follow recent answers. */
    const val DECAY_AT = 60

    enum class Hint(val labelDe: String) {
        EASIER("für dich: eher leicht"),
        FITTING("für dich: passend"),
        HARDER("für dich: eher schwer")
    }

    data class Counter(val answered: Int = 0, val correct: Int = 0) {
        val rate: Double get() = if (answered == 0) 0.0 else correct.toDouble() / answered
    }

    data class Stats(val byBand: Map<TextLevelEstimator.Band, Counter> = emptyMap()) {
        val total: Int get() = byBand.values.sumOf { it.answered }
        val isCalibrated: Boolean get() = total >= MIN_TOTAL
    }

    fun record(stats: Stats, band: TextLevelEstimator.Band, correct: Boolean): Stats {
        var c = stats.byBand[band] ?: Counter()
        c = Counter(c.answered + 1, c.correct + if (correct) 1 else 0)
        if (c.answered >= DECAY_AT) c = Counter(c.answered / 2, c.correct / 2)
        return Stats(stats.byBand + (band to c))
    }

    /**
     * The hardest band the learner handles comfortably, or null while uncalibrated. Uses the highest band with enough answers
     * and a rate of at least [COMFORT_RATE]; if no band has enough answers, the answer-weighted mean band shifted by the overall
     * rate (easy: one up, hard: one down).
     */
    fun comfortBand(stats: Stats): TextLevelEstimator.Band? {
        if (!stats.isCalibrated) return null
        val bands = TextLevelEstimator.Band.entries
        val solid = bands.filter { b ->
            val c = stats.byBand[b]
            c != null && c.answered >= MIN_PER_BAND && c.rate >= COMFORT_RATE
        }
        if (solid.isNotEmpty()) return solid.last()
        val mean = bands.sumOf { b -> b.ordinal * (stats.byBand[b]?.answered ?: 0) }.toDouble() / stats.total
        val overall = stats.byBand.values.sumOf { it.correct }.toDouble() / stats.total
        val shift = when {
            overall >= EASY_RATE -> 1
            overall < HARD_RATE -> -1
            else -> 0
        }
        return bands[(Math.round(mean).toInt() + shift).coerceIn(0, bands.lastIndex)]
    }

    /** Null while uncalibrated (show nothing). */
    fun hint(stats: Stats, band: TextLevelEstimator.Band): Hint? {
        if (!stats.isCalibrated) return null
        val own = stats.byBand[band]
        if (own != null && own.answered >= MIN_PER_BAND) {
            return when {
                own.rate >= EASY_RATE -> Hint.EASIER
                own.rate < HARD_RATE -> Hint.HARDER
                else -> Hint.FITTING
            }
        }
        val comfort = comfortBand(stats) ?: return null
        return when {
            band.ordinal < comfort.ordinal -> Hint.EASIER
            band.ordinal > comfort.ordinal -> Hint.HARDER
            else -> Hint.FITTING
        }
    }

    /** Compact persistence form, e.g. "B2:10:9;C1_1:8:5". Unknown or malformed parts are skipped. */
    fun encode(stats: Stats): String = stats.byBand.entries
        .filter { it.value.answered > 0 }
        .joinToString(";") { "${it.key.name}:${it.value.answered}:${it.value.correct}" }

    fun decode(text: String?): Stats {
        if (text.isNullOrBlank()) return Stats()
        val map = LinkedHashMap<TextLevelEstimator.Band, Counter>()
        for (part in text.split(';')) {
            val f = part.split(':')
            if (f.size != 3) continue
            val band = TextLevelEstimator.Band.entries.firstOrNull { it.name == f[0] } ?: continue
            val n = f[1].toIntOrNull() ?: continue
            val k = f[2].toIntOrNull() ?: continue
            if (n < 0 || k < 0 || k > n) continue
            map[band] = Counter(n, k)
        }
        return Stats(map)
    }

    /**
     * Orders items by closeness of their estimated band to [comfort]; equally close: easier before harder; no estimate last.
     * Stable, so the incoming order (interest ranking) survives inside each group. Null [comfort] returns the list unchanged.
     */
    fun <T> orderByFit(items: List<T>, comfort: TextLevelEstimator.Band?, bandOf: (T) -> TextLevelEstimator.Band?): List<T> {
        if (comfort == null) return items
        return items.sortedBy { item ->
            val b = bandOf(item)
            if (b == null) {
                Int.MAX_VALUE
            } else {
                val d = b.ordinal - comfort.ordinal
                Math.abs(d) * 2 + if (d > 0) 1 else 0
            }
        }
    }
}
