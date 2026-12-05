package com.example.domain.engine

import com.example.domain.model.C1Pillar

/**
 * Pre-course placement (master-spec §1: "Placement by skill").
 *
 * Before this engine existed, `diagnosticCalibrated` was set true unconditionally
 * (DiagnosticController.ensureInitialized), so every learner started from the same
 * B2+→C1 priors and the adaptive session composer adapted from a guess, not a
 * measurement. This engine turns a short measured placement into real starting
 * per-pillar mastery values and starting difficulty tiers.
 *
 * Design constraints:
 *  - Pure and deterministic: same answers → same placement. No randomness, no time,
 *    no Android dependencies, so it is fully unit-testable.
 *  - Conservative when evidence is thin: an unanswered item keeps its prior weight;
 *    a wrong answer pulls the estimate down but never below the B1 floor for that
 *    pillar, and never above the C1 ceiling.
 *  - IRT-consistent: the resulting (mastery, sigma) pair feeds the same
 *    [PsychometricMathEngine.selectDifficultyTier] the practice engine uses, so the
 *    first practice beat starts at the placed tier, not at the default.
 */
object PlacementEngine {

    /** One placement item: a C1 quiz question tagged with the pillar it measures. */
    data class PlacementItem(
        val id: String,
        val pillar: C1Pillar,
        val difficultyTier: Int,
        val promptDe: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanationDe: String
    )

    /** The learner's answer to one placement item. */
    data class PlacementAnswer(
        val itemId: String,
        val pillar: C1Pillar,
        val difficultyTier: Int,
        val correct: Boolean
    )

    /** Measured starting state for one pillar. */
    data class PlacedPillar(
        val pillar: C1Pillar,
        val masteryScore: Float,
        val confidenceSigma: Float,
        val targetDifficultyTier: Int
    )

    data class PlacementResult(
        val placedPillars: List<PlacedPillar>,
        /** Average estimate across the eight assessed C1 pillars. */
        val overallGrammarMastery: Float,
        /** True when every assessed grammar pillar has the minimum evidence for a starting estimate. */
        val calibrated: Boolean
    )

    /** Floor/ceiling on the mastery scale per band, used to clamp estimates. */
    private const val B1_FLOOR = 25f
    private const val C1_CEILING = 95f

    /** Minimum independent item responses required in each C1 grammar pillar. */
    private const val MIN_ITEMS_PER_PILLAR = 2

    /** Prior per pillar: the same Day-1 priors ensureInitialized used before. */
    private val PRIOR_MASTERY = mapOf(
        C1Pillar.NOMINALISIERUNG to 48f,
        C1Pillar.SATZGEFUEGE to 45f,
        C1Pillar.MODALPARTIKELN to 46f,
        C1Pillar.RHETORIK to 49f,
        C1Pillar.KONJUNKTIV to 54f,
        C1Pillar.NOMEN_VERB to 56f,
        // D7 (29 Nov 2026): same Day-1 prior as NOMEN_VERB — same collocation family.
        C1Pillar.ADJEKTIV_NOMEN to 56f,
        C1Pillar.VERB_ADVERB to 56f
    )

    /**
     * Fixed floor penalty for any miss. The distance-scaled `miss` term carries
     * the "stronger pull for items well below the estimate" rule from the doc
     * below. This floor used to be tier-scaled (TIER_WEIGHT * tier * 0.25), which
     * penalised failing a hard item ~4x an easy one, the opposite of the doc
     * (5 Dec 2026 audit). 2.5 equals the old mean over tiers 1..4.
     */
    private const val MISS_BASE_PENALTY = 2.5f

    /**
     * Score the placement. Answers may cover any subset of items; unanswered pillars
     * keep their prior. Each correct answer lifts the estimate toward the item tier's
     * mastery band, each wrong answer pulls it down; the pull is stronger for items
     * well below the current estimate (a C1 learner missing a B2 item is a real signal).
     */
    fun score(answers: List<PlacementAnswer>): PlacementResult {
        val byPillar = answers.groupBy { it.pillar }
        val placed = C1Pillar.entries.map { pillar ->
            val items = byPillar[pillar].orEmpty()
            if (items.isEmpty()) {
                PlacedPillar(
                    pillar = pillar,
                    masteryScore = PRIOR_MASTERY.getValue(pillar),
                    confidenceSigma = 18f,
                    targetDifficultyTier = PsychometricMathEngine.selectDifficultyTier(
                        PRIOR_MASTERY.getValue(pillar), 18f, currentTier = 2
                    )
                )
            } else {
                var mastery = PRIOR_MASTERY.getValue(pillar)
                // Order-independent (5 Dec 2026 audit): the sequential update made the
                // same answer set score differently by item order. Canonical order:
                // tier ascending, misses before hits within a tier.
                val canonical = items.sortedWith(compareBy({ it.difficultyTier }, { it.correct }))
                for (answer in canonical) {
                    val tierBand = (answer.difficultyTier * 20f).coerceIn(B1_FLOOR, C1_CEILING)
                    if (answer.correct) {
                        mastery += (tierBand - mastery).coerceAtLeast(0f) * 0.30f
                    } else {
                        val miss = (mastery - tierBand).coerceAtLeast(0f)
                        mastery -= (miss * 0.35f + MISS_BASE_PENALTY)
                    }
                }
                val clamped = mastery.coerceIn(B1_FLOOR, C1_CEILING)
                // More answers, tighter sigma: the placement is real evidence.
                val sigma = (18f - items.size.coerceAtMost(6) * 2f).coerceAtLeast(8f)
                PlacedPillar(
                    pillar = pillar,
                    masteryScore = clamped,
                    confidenceSigma = sigma,
                    targetDifficultyTier = PsychometricMathEngine.selectDifficultyTier(
                        clamped, sigma, currentTier = 2
                    )
                )
            }
        }
        val overallGrammar = placed.map { it.masteryScore }.average().toFloat()
        val calibrated = C1Pillar.entries.all { pillar ->
            byPillar[pillar].orEmpty().size >= MIN_ITEMS_PER_PILLAR
        }
        return PlacementResult(
            placedPillars = placed,
            overallGrammarMastery = overallGrammar,
            calibrated = calibrated
        )
    }
}
