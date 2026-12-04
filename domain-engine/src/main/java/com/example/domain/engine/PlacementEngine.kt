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
        val calibrated: Boolean,
        /** Coverage level the first sessions should be pitched at (see [CoverageLevel]). */
        val coverageLevel: CoverageLevel = CoverageLevel.NEAR_C1,
        /** Pillars whose answers disagree or are too few to trust; a re-ask there adds the most evidence. */
        val lowEvidencePillars: List<C1Pillar> = emptyList()
    )

    /** Coarse starting band. Wording in the UI stays orientation, never a grade. */
    enum class CoverageLevel { FAR_BELOW_C1, BELOW_C1, NEAR_C1 }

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

    /** Items answered at a tier far from the pillar's current estimate move it more. */
    private const val TIER_WEIGHT = 4.0f

    /** Extra pull toward the floor for a wrong answer on a tier 1-2 item. */
    private const val EASY_MISS_PULL = 0.25f

    private const val FAR_BELOW_MAX = 38f
    private const val BELOW_MAX = 52f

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
                for (answer in items) {
                    val tierBand = (answer.difficultyTier * 20f).coerceIn(B1_FLOOR, C1_CEILING)
                    if (answer.correct) {
                        mastery += (tierBand - mastery).coerceAtLeast(0f) * 0.30f
                    } else {
                        val miss = (mastery - tierBand).coerceAtLeast(0f)
                        mastery -= (miss * 0.35f + TIER_WEIGHT * answer.difficultyTier * 0.25f)
                        // A miss on an easy item (tier <= 2) is strong evidence of a learner far
                        // below C1: pull toward the floor so the start is not pitched too high.
                        if (answer.difficultyTier <= 2) {
                            mastery -= (mastery - B1_FLOOR).coerceAtLeast(0f) * EASY_MISS_PULL
                        }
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
        val lowEvidence = C1Pillar.entries.filter { pillar ->
            val items = byPillar[pillar].orEmpty()
            items.size < MIN_ITEMS_PER_PILLAR ||
                (items.size >= 2 && items.any { it.correct } && items.any { !it.correct })
        }
        // Without any answers there is no measurement: stay at the neutral band.
        val level = when {
            answers.isEmpty() -> CoverageLevel.NEAR_C1
            overallGrammar <= FAR_BELOW_MAX -> CoverageLevel.FAR_BELOW_C1
            overallGrammar <= BELOW_MAX -> CoverageLevel.BELOW_C1
            else -> CoverageLevel.NEAR_C1
        }
        return PlacementResult(
            placedPillars = placed,
            overallGrammarMastery = overallGrammar,
            calibrated = calibrated,
            coverageLevel = level,
            lowEvidencePillars = lowEvidence
        )
    }
}
