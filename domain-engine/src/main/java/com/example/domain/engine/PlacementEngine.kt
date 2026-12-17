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
 * Two scorers live here. [score] is the original fixed-form heuristic (kept: other code and its
 * tests pin it). The adaptive path (8 Dec 2026, owner decision "CAT placement") is
 * [PlacementCat]: IRT item selection and EAP ability estimates, which produces the same
 * [PlacementResult] so every consumer keeps working.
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

    /**
     * Which skill an item measures. Every skill is scored on the SAME theta scale (10 Dec 2026, four-skill placement):
     * GRAMMATIK items are the eight-pillar grammar and lexis bank, LESEN items are real-text gap tasks, HOEREN items are
     * real-audio dictations. SCHREIBEN and SPRECHEN (15 Dec 2026) are guided-production items: a short typed or spoken
     * production scored deterministically against acceptable answers ([PlacementProduction]), never model-judged. A skill
     * whose bank is missing or whose input channel is unavailable (no microphone / no speech recogniser for SPRECHEN) is
     * simply not measured and the result says so ("Nicht bewertet") — there is no fallback fake score.
     */
    enum class PlacementSkill(val labelDe: String, val operationDe: String) {
        GRAMMATIK("Grammatik und Wortschatz", "Grammatik und Wortschatz im Auswahltest"),
        LESEN("Lesen", "Lücken in Lesetexten"),
        HOEREN("Hören", "Gehörtes aufschreiben"),
        SCHREIBEN("Schreiben", "Kurze Antworten nach Vorgabe"),
        SPRECHEN("Sprechen", "Vorlesen oder kurz antworten (Transkript)")
    }

    /**
     * Placeholder pillar carried by LESEN and HOEREN items, which belong to no grammar pillar. Never read for those
     * items: every pillar computation in [PlacementCat] filters on [PlacementItem.skill] first.
     */
    val NON_GRAMMAR_PILLAR: C1Pillar = C1Pillar.RHETORIK

    /** One placement item: a C1 quiz question tagged with the pillar it measures. */
    data class PlacementItem(
        val id: String,
        val pillar: C1Pillar,
        val difficultyTier: Int,
        val promptDe: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanationDe: String,
        /** Short instruction shown above the prompt (cloze items: "Welches Wort stand im Originalsatz?"). */
        val instructionDe: String? = null,
        /**
         * True when the item text was drafted by a model and not by a human or taken from a real
         * source. The UI labels such items "modellgeschätzt" (owner rule 1). Defaults to true so an
         * item without provenance is never presented as human-authored.
         */
        val modelDrafted: Boolean = true,
        /** Provenance line for real-source items, e.g. "Wikipedia, Caligula (CC BY-SA 4.0)". */
        val sourceLabel: String? = null,
        val sourceUrl: String? = null,
        /** Per-item overrides on the logit scale; null = derive from [difficultyTier] (see [PlacementCat]). */
        val betaOverride: Float? = null,
        val discriminationOverride: Float? = null,
        val guessingOverride: Float? = null,
        /** The skill this item measures; GRAMMATIK for the original bank. */
        val skill: PlacementSkill = PlacementSkill.GRAMMATIK,
        /** LESEN: the text the question refers to (shown above the prompt). */
        val passageDe: String? = null,
        /** HOEREN: bundled audio asset path. An item with audio is a dictation: see [PlacementDictation]. */
        val audioAsset: String? = null,
        /**
         * HOEREN: the sentence that was spoken; shown after answering and used to score the typed answer.
         * SPRECHEN (format VORLESEN): the sentence to read aloud; the spoken answer (as recognised on-device) is scored
         * against it. Shown after answering for HOEREN; shown up front for SPRECHEN.
         */
        val referenceTextDe: String? = null,
        /**
         * SCHREIBEN and SPRECHEN (format ANTWORT): the acceptable answers, several surface variants of the same target
         * production. The response is scored against the best-matching one ([PlacementProduction]); task and answers are
         * written by us and the item is labelled "modellgeschätzt" (owner rule: tasks on real sources are labelled).
         */
        val acceptableAnswersDe: List<String> = emptyList(),
        /**
         * SCHREIBEN and SPRECHEN: target forms that must appear in the response (e.g. the nominalised word in a
         * Nominalisierung task), so recalling unrelated fluent German cannot pass. Matched word by word with the same
         * forgiveness as the dictation scorer. Every required word must occur in at least one acceptable answer (the
         * bank parser enforces this).
         */
        val requiredWordsDe: List<String> = emptyList(),
        /**
         * Items sharing a testlet (several gaps of one reading text) are not independent. The CAT asks at most one item per
         * testlet so local dependence cannot overstate precision. Null = its own testlet.
         */
        val testletId: String? = null,
        /** Kept as a lookup for old drafts, but not askable or usable as placement evidence. */
        val excludeFromAssessment: Boolean = false
    ) {
        val isDictation: Boolean get() = audioAsset != null

        /** SCHREIBEN/SPRECHEN: a guided-production item scored by [PlacementProduction], not by option tiles. */
        val isProduction: Boolean get() = skill == PlacementSkill.SCHREIBEN || skill == PlacementSkill.SPRECHEN
    }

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
        val targetDifficultyTier: Int,
        /** Adaptive placement only (null for the legacy fixed-form [score]): ability on the logit scale. */
        val theta: Float? = null,
        /** Standard error of [theta] (logits). */
        val standardError: Float? = null,
        val band: PlacementCat.Band? = null,
        val answered: Int = 0,
        val correct: Int = 0,
        /** The learner is above the hardest item the bank has for this pillar: read the band as "mindestens". */
        val limitedByBank: Boolean = false
    )

    data class PlacementResult(
        val placedPillars: List<PlacedPillar>,
        /** Average estimate across the eight assessed C1 pillars. */
        val overallGrammarMastery: Float,
        /** True when every assessed grammar pillar has the minimum evidence for a starting estimate. */
        val calibrated: Boolean,
        /** Adaptive placement summary; null for the legacy fixed-form [score]. */
        val cat: PlacementCat.Summary? = null
    ) {
        val measuredPillars: List<PlacedPillar> get() = placedPillars.filter { it.answered > 0 }
        val hasMeasuredEvidence: Boolean get() = cat?.let { it.answered > 0 } ?: measuredPillars.isNotEmpty()
    }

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
                    ),
                    answered = items.size,
                    correct = items.count { it.correct }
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
