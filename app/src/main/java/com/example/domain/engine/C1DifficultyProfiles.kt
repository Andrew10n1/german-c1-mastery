package com.example.domain.engine

/**
 * Difficulty profiles (doc 1 §9 P2): three profiles instead of one flat
 * level.
 *
 * Honesty boundary: a profile changes SUPPORT and SESSION TARGETS, never
 * the meaning of a recorded score. The rubric and the evaluator judge
 * every response against the same C1 standard, so scores stay comparable
 * across profiles; what changes is how much scaffolding the tasks carry
 * and which session target counts as reached. Graduation language stays
 * tied to the C1 standard - a BRIDGE learner is on the way, and the app
 * says so instead of quietly lowering the bar.
 */
enum class C1DifficultyProfile(
    val id: String,
    val labelDe: String,
    /** Session target for loop verdicts and transfer passes. */
    val sessionTargetPercent: Int,
    /** Every rubric dimension should clear this floor at target. */
    val dimensionFloorPercent: Int,
    /** Human-facing description of what the profile means. */
    val descriptionDe: String,
) {
    BRIDGE(
        id = "bridge",
        labelDe = "Brücke (B2+ → C1)",
        sessionTargetPercent = 70,
        dimensionFloorPercent = 60,
        descriptionDe = "Gestützte C1-Arbeit mit mehr Gerüst: kürzere Aufträge, mehr Strukturhilfe, " +
            "Sitzungsziele unter der vollen C1-Marke. Bewertet wird weiterhin gegen denselben C1-Maßstab."
    ),
    CORE(
        id = "core",
        labelDe = "C1 Standard",
        sessionTargetPercent = 80,
        dimensionFloorPercent = 70,
        descriptionDe = "Der volle C1-Maßstab mit üblichem Gerüst."
    ),
    STRETCH(
        id = "stretch",
        labelDe = "C1 Plus",
        sessionTargetPercent = 85,
        dimensionFloorPercent = 78,
        descriptionDe = "Reduziertes Gerüst und höhere Sitzungsziele für stabile C1-Leistung: " +
            "längere freie Produktion, Transfer ohne Stützen, strengere Ziele bei Natürlichkeit."
    );

    companion object {
        fun fromId(id: String?): C1DifficultyProfile? = entries.firstOrNull { it.id == id }
    }
}

object C1DifficultyProfiler {
    /** Below this many observations there is no evidence; never guess down. */
    const val MINIMUM_EVIDENCE = 3
    const val BRIDGE_BELOW_AVERAGE = 65
    const val STRETCH_AT_OR_ABOVE_AVERAGE = 85

    /**
     * Selects the profile from recent evidence. Without enough valid
     * observations the answer is CORE - the standard, not a guess.
     */
    fun select(validObservationCount: Int, recentAveragePercent: Int?): C1DifficultyProfile {
        if (validObservationCount < MINIMUM_EVIDENCE || recentAveragePercent == null) {
            return C1DifficultyProfile.CORE
        }
        return when {
            recentAveragePercent < BRIDGE_BELOW_AVERAGE -> C1DifficultyProfile.BRIDGE
            recentAveragePercent >= STRETCH_AT_OR_ABOVE_AVERAGE -> C1DifficultyProfile.STRETCH
            else -> C1DifficultyProfile.CORE
        }
    }
}
