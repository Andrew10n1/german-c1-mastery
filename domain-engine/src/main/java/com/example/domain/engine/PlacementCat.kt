package com.example.domain.engine

import com.example.domain.model.C1Pillar
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Computerised adaptive placement (CAT) for weak-B2 learners heading to C1
 * (8 Dec 2026, owner decision 8 "Placement: improve massively; truly adaptive").
 * Design note: docs/design/placement-cat.md.
 *
 * Pure Kotlin, no Android types, no clock and no global randomness: every choice is a function of
 * (bank, [State], [Config]). A [State] is just a seed plus the ordered answers given so far, so it
 * serialises to one short string ([State.encode]) and the whole test can be resumed after process
 * death, or replayed in a unit test, with identical item order.
 *
 * Model: 3PL item response theory, the same item characteristic curve as
 * [PsychometricMathEngine.prob3Pl] (`c + (1 - c) / (1 + e^(-a (theta - b)))`), on the same logit
 * scale as the practice engine (`theta = (mastery - 50) / 22`). Item parameters come from the item's
 * difficulty tier through the practice engine's own defaults (uncalibrated priors, offsets fixed at
 * zero so a placement never depends on mutable fitted state) unless the item carries an override.
 * `c` is chance level, 1 / number of options.
 *
 * Ability: expected a posteriori (EAP) on a 0.1-logit grid with a Normal prior centred on low B2.
 * Pillar abilities borrow strength from the other pillars (leave-one-pillar-out prior), so a pillar
 * with two or three answers is shrunk toward the learner's overall level instead of swinging on one
 * lucky guess.
 *
 * Selection: balanced round-robin across the eight pillars (the pillars with the fewest answers are
 * eligible), inside them the item with maximum Fisher information at that pillar's current estimate,
 * with "randomesque" exposure control (a seeded draw among the near-best few).
 *
 * Stop: [Config.maxItems] reached, or at least [Config.minItems] answered, every pillar has
 * [Config.minPerPillar] answers and the overall standard error is at most [Config.seTarget].
 *
 * Result: an ESTIMATE, never a certificate. Bands are labelled B1 (hoch) to C1.2 for orientation.
 */
object PlacementCat {

    /** Orientation bands on the logit scale. Cut points sit between the tier difficulty anchors. */
    enum class Band(val labelDe: String, val hintDe: String, val lowerTheta: Double) {
        B1_HOCH("B1 (hoch)", "noch unter B2", Double.NEGATIVE_INFINITY),
        B2_1("B2.1", "unteres B2", -1.10),
        B2_2("B2.2", "oberes B2", -0.45),
        C1_1("C1.1", "Einstieg in C1", 0.20),
        C1_2("C1.2", "gefestigtes C1", 1.00);

        /** Upper edge (exclusive); +infinity for the top band. */
        val upperTheta: Double
            get() = entries.getOrNull(ordinal + 1)?.lowerTheta ?: Double.POSITIVE_INFINITY

        companion object {
            fun forTheta(theta: Double): Band = entries.last { theta >= it.lowerTheta }
        }
    }

    enum class StopReason { PRECISION, BUDGET, BANK_EXHAUSTED }

    data class Config(
        /** Prior for the learner population: weak B2 (about 37 on the 0-100 mastery scale). */
        val priorMean: Double = -0.6,
        val priorSd: Double = 0.9,
        /** How far a pillar may sit from the learner's other pillars before evidence must carry it. */
        val pillarTau: Double = 0.55,
        val minItems: Int = 16,
        val maxItems: Int = 28,
        val minPerPillar: Int = 2,
        /** Overall standard error (logits) at which the placement may stop early. */
        val seTarget: Double = 0.38,
        /** Randomesque exposure control: draw among this many near-best items. */
        val topK: Int = 3,
        /** An item must have at least this share of the best information to enter the draw. */
        val topKTolerance: Double = 0.85,
        /**
         * Items the learner has seen in an earlier placement or check-in. They are de-prioritised, not banned: within
         * the pillar chosen next, an unseen item is always preferred, and a seen one is asked only when that pillar has
         * no unseen item left. Never affects scoring.
         */
        val avoidItemIds: Set<String> = emptySet(),
        /** Four-skill placement: Lesen and Hören each need this many answers (capped by what the bank holds). 0 = off. */
        val minPerSkill: Int = 3,
        /**
         * Scored placement (15 Dec 2026): Schreiben and Sprechen each need this many answers (capped by what the bank
         * holds). Lower than [minPerSkill] because production tasks take the learner longer. 0 = off. A skill whose
         * items are absent from the bank (file missing, or Sprechen dropped without a speech recogniser) has no
         * reachable items and never blocks the stop rule: it is reported as not measured.
         */
        val minPerProductionSkill: Int = 2,
        /** A Lesen or Hören question is due on every n-th answer slot while a skill is still short of [minPerSkill]. */
        val skillSlotEvery: Int = 3
    )

    private fun isUnmeasured(item: PlacementEngine.PlacementItem): Boolean =
        item.excludeFromAssessment || item.skill == PlacementEngine.PlacementSkill.SPRECHEN

    /** Source-word clozes, unreviewed dictations and transcript confirmations do not enter the product CAT. */
    fun assessedBank(bank: List<PlacementEngine.PlacementItem>): List<PlacementEngine.PlacementItem> =
        bank.filterNot(::isUnmeasured)

    /** The exact pre-clamp v1 response sequence for looking up a completion receipt, never for scoring. */
    fun preClampReceiptState(bank: List<PlacementEngine.PlacementItem>, draft: State): State {
        val speechIds = bank.filter { it.skill == PlacementEngine.PlacementSkill.SPRECHEN }.map { it.id }.toSet()
        return draft.copy(responses = draft.responses.filterNot { it.itemId in speechIds })
    }

    /** v2 additionally excluded source clozes; it still scored dictations. Receipt lookup only. */
    fun preDictationHoldReceiptState(bank: List<PlacementEngine.PlacementItem>, draft: State): State {
        val retiredIds = bank.filter { isUnmeasured(it) && !it.isDictation }.map { it.id }.toSet()
        return draft.copy(responses = draft.responses.filterNot { it.itemId in retiredIds })
    }

    /** Drop only recognized unmeasured responses from legacy drafts; preserve all other responses. */
    fun assessedState(bank: List<PlacementEngine.PlacementItem>, state: State): State {
        val unmeasuredIds = bank.filter(::isUnmeasured).map { it.id }.toSet()
        return state.copy(responses = state.responses.filterNot { it.itemId in unmeasuredIds })
    }

    /** One answer: which option (index into the bank item's [PlacementEngine.PlacementItem.options]) was chosen. */
    data class Response(val itemId: String, val chosenIndex: Int)

    /** The complete adaptive state: seed plus answers in order. Replaying it reproduces every choice. */
    data class State(val seed: Long, val responses: List<Response> = emptyList()) {
        fun with(response: Response): State = copy(responses = responses + response)

        /** Same state with the answers from position [keep] onward dropped. */
        fun truncated(keep: Int): State = copy(responses = responses.take(keep.coerceAtLeast(0)))

        /** `v1;<seed>;<id>:<idx>,<id>:<idx>`. Item ids must not contain `;` `,` or `:` (the bank checks this). */
        fun encode(): String =
            "v1;$seed;" + responses.joinToString(",") { "${it.itemId}:${it.chosenIndex}" }

        companion object {
            /** Null for anything that is not a well-formed encoding (a stale or damaged saved state). */
            fun decode(raw: String?): State? {
                if (raw.isNullOrBlank()) return null
                val parts = raw.split(';', limit = 3)
                if (parts.size != 3 || parts[0] != "v1") return null
                val seed = parts[1].toLongOrNull() ?: return null
                val responses = if (parts[2].isEmpty()) emptyList() else parts[2].split(',').map { token ->
                    val i = token.lastIndexOf(':')
                    if (i <= 0) return null
                    val idx = token.substring(i + 1).toIntOrNull() ?: return null
                    Response(token.substring(0, i), idx)
                }
                return State(seed, responses)
            }
        }
    }

    /** 3PL parameters of one item on the logit scale. */
    data class Params(val a: Double, val b: Double, val c: Double)

    data class PillarEstimate(
        val pillar: C1Pillar,
        val theta: Double,
        val se: Double,
        val answered: Int,
        val correct: Int,
        val band: Band,
        val limitedByBank: Boolean
    )

    /** Ability on the shared theta scale for one skill, from that skill's items only (prior: the learner's other skills). */
    data class SkillEstimate(
        val skill: PlacementEngine.PlacementSkill,
        val theta: Double,
        val se: Double,
        val answered: Int,
        val correct: Int,
        val band: Band
    )

    data class Estimate(
        val theta: Double,
        val se: Double,
        val band: Band,
        /** Posterior probability of each band (sums to 1). */
        val bandProbabilities: Map<Band, Double>,
        val pillars: List<PillarEstimate>,
        val skills: List<SkillEstimate>,
        val answered: Int,
        val stopReason: StopReason?,
        /** 0..1: how far the overall standard error has come from the prior toward [Config.seTarget]. */
        val precision: Double
    )

    /** Summary carried on [PlacementEngine.PlacementResult.cat]. */
    data class Summary(
        val theta: Float,
        val standardError: Float,
        val band: Band,
        val bandProbability: Float,
        /** The neighbouring band when the main band holds under 60 % of the posterior, else null. */
        val neighbourBand: Band?,
        /** Posterior probability per band, in [Band.entries] order. */
        val bandProbabilities: List<Float>,
        val answered: Int,
        /** Of the answered items: taken from real sources vs drafted by a model ("modellgeschätzt"). */
        val realItems: Int,
        val modelDraftedItems: Int,
        val stopReason: StopReason?,
        /** Per skill (Grammatik, Lesen, Hören, Schreiben, Sprechen) on the same scale; a skill with answered == 0 was not measured. */
        val skills: List<SkillEstimate> = emptyList()
    )

    // ---------------------------------------------------------------- item parameters

    fun params(item: PlacementEngine.PlacementItem): Params {
        val tier = item.difficultyTier.coerceIn(1, 4)
        val b = item.betaOverride
            ?: PsychometricMathEngine.difficultyToBeta(tier, FloatArray(4))
        val a = item.discriminationOverride
            ?: PsychometricMathEngine.difficultyToDiscrimination(tier, false, FloatArray(0))
        val c = item.guessingOverride
            ?: (1f / item.options.size.coerceAtLeast(2))
        return Params(a.toDouble(), b.toDouble(), c.toDouble().coerceIn(0.0, 0.5))
    }

    private fun prob(theta: Double, p: Params): Double =
        p.c + (1.0 - p.c) / (1.0 + exp(-p.a * (theta - p.b)))

    /** 3PL Fisher information. Same ICC as [PsychometricMathEngine.fisherInformation3Pl], without its 0.04 floor. */
    fun information(theta: Double, p: Params): Double {
        val pr = prob(theta, p)
        val ratio = (pr - p.c) / (1.0 - p.c)
        return p.a * p.a * ratio * ratio * ((1.0 - pr) / pr)
    }

    // ---------------------------------------------------------------- estimation

    private const val GRID_MIN = -3.5
    private const val GRID_STEP = 0.1
    private const val GRID_SIZE = 71
    private val GRID = DoubleArray(GRID_SIZE) { GRID_MIN + it * GRID_STEP }

    private class Posterior(val weights: DoubleArray, val mean: Double, val sd: Double)

    private fun posterior(
        scored: List<Pair<Params, Boolean>>,
        priorMean: Double,
        priorSd: Double
    ): Posterior {
        val logp = DoubleArray(GRID_SIZE)
        for (g in 0 until GRID_SIZE) {
            val z = (GRID[g] - priorMean) / priorSd
            var lp = -0.5 * z * z
            for ((p, correct) in scored) {
                val pr = prob(GRID[g], p)
                lp += ln(if (correct) pr else 1.0 - pr)
            }
            logp[g] = lp
        }
        val top = logp.max()
        val w = DoubleArray(GRID_SIZE) { exp(logp[it] - top) }
        val total = w.sum()
        for (g in 0 until GRID_SIZE) w[g] /= total
        var mean = 0.0
        for (g in 0 until GRID_SIZE) mean += w[g] * GRID[g]
        var variance = 0.0
        for (g in 0 until GRID_SIZE) variance += w[g] * (GRID[g] - mean) * (GRID[g] - mean)
        return Posterior(w, mean, sqrt(variance))
    }

    private class Scored(val item: PlacementEngine.PlacementItem, val params: Params, val correct: Boolean)

    private fun scoredResponses(bank: List<PlacementEngine.PlacementItem>, state: State): List<Scored> {
        val byId = bank.filterNot { it.excludeFromAssessment }.associateBy { it.id }
        val seen = HashSet<String>()
        return state.responses.mapNotNull { r ->
            val item = byId[r.itemId] ?: return@mapNotNull null
            if (!seen.add(item.id)) return@mapNotNull null
            Scored(item, params(item), r.chosenIndex == item.correctIndex)
        }
    }

    private fun overallPosterior(scored: List<Scored>, config: Config): Posterior =
        posterior(scored.map { it.params to it.correct }, config.priorMean, config.priorSd)

    private fun pillarEstimates(
        bank: List<PlacementEngine.PlacementItem>,
        scored: List<Scored>,
        config: Config
    ): List<PillarEstimate> = C1Pillar.entries.map { pillar ->
        val grammar = scored.filter { it.item.skill == PlacementEngine.PlacementSkill.GRAMMATIK }
        val others = overallPosterior(grammar.filter { it.item.pillar != pillar }, config)
        val own = grammar.filter { it.item.pillar == pillar }
        val priorSd = sqrt(config.pillarTau * config.pillarTau + others.sd * others.sd)
        val post = posterior(own.map { it.params to it.correct }, others.mean, priorSd)
        val maxB = bank.filter { !it.excludeFromAssessment && it.skill == PlacementEngine.PlacementSkill.GRAMMATIK && it.pillar == pillar }
            .maxOfOrNull { params(it).b }
        PillarEstimate(
            pillar = pillar,
            theta = post.mean,
            se = post.sd,
            answered = own.size,
            correct = own.count { it.correct },
            band = Band.forTheta(post.mean),
            limitedByBank = maxB != null && own.isNotEmpty() && post.mean > maxB
        )
    }

    /** One estimate per skill. A skill's prior is the pooled posterior of the other skills, widened by [Config.pillarTau]. */
    private fun skillEstimates(scored: List<Scored>, config: Config): List<SkillEstimate> =
        PlacementEngine.PlacementSkill.entries.map { skill ->
            val others = overallPosterior(scored.filter { it.item.skill != skill }, config)
            val own = scored.filter { it.item.skill == skill }
            val priorSd = sqrt(config.pillarTau * config.pillarTau + others.sd * others.sd)
            val post = posterior(own.map { it.params to it.correct }, others.mean, priorSd)
            SkillEstimate(skill, post.mean, post.sd, own.size, own.count { it.correct }, Band.forTheta(post.mean))
        }

    fun estimate(
        bank: List<PlacementEngine.PlacementItem>,
        state: State,
        config: Config = Config()
    ): Estimate {
        val scored = scoredResponses(bank, state)
        val overall = overallPosterior(scored, config)
        val probs = Band.entries.associateWith { band ->
            var m = 0.0
            for (g in 0 until GRID_SIZE) {
                if (GRID[g] >= band.lowerTheta && GRID[g] < band.upperTheta) m += overall.weights[g]
            }
            m
        }
        val span = config.priorSd - config.seTarget
        val precision = if (scored.isEmpty()) 0.0
        else ((config.priorSd - overall.sd) / span).coerceIn(0.0, 1.0)
        return Estimate(
            theta = overall.mean,
            se = overall.sd,
            band = Band.forTheta(overall.mean),
            bandProbabilities = probs,
            pillars = pillarEstimates(bank, scored, config),
            skills = skillEstimates(scored, config),
            answered = scored.size,
            stopReason = stopReason(bank, state, config),
            precision = precision
        )
    }

    // ---------------------------------------------------------------- selection and stopping

    /** Non-grammar skills in the order ties between them are broken (deficit size wins first). */
    private val SKILL_ORDER = listOf(
        PlacementEngine.PlacementSkill.LESEN,
        PlacementEngine.PlacementSkill.HOEREN,
        PlacementEngine.PlacementSkill.SCHREIBEN,
        PlacementEngine.PlacementSkill.SPRECHEN
    )

    /** How many answers [skill] must contribute before the stop rule may fire (0 when the skill is off). */
    private fun minAnswers(skill: PlacementEngine.PlacementSkill, config: Config): Int = when (skill) {
        PlacementEngine.PlacementSkill.SCHREIBEN, PlacementEngine.PlacementSkill.SPRECHEN -> config.minPerProductionSkill
        else -> config.minPerSkill
    }

    private fun testletOf(item: PlacementEngine.PlacementItem): String = item.testletId ?: item.id

    /** Items still askable: not answered, and not from a testlet that already contributed an answer. */
    private fun openItems(bank: List<PlacementEngine.PlacementItem>, scored: List<Scored>): List<PlacementEngine.PlacementItem> {
        val answeredIds = scored.map { it.item.id }.toSet()
        val usedTestlets = scored.map { testletOf(it.item) }.toSet()
        return bank.filter { !it.excludeFromAssessment && it.id !in answeredIds && testletOf(it) !in usedTestlets }
    }

    /**
     * Skills still short of their minimum answers ([Config.minPerSkill] for Lesen/Hören,
     * [Config.minPerProductionSkill] for Schreiben/Sprechen) and able to deliver more, with how many are missing.
     */
    private fun skillDeficits(
        bank: List<PlacementEngine.PlacementItem>,
        scored: List<Scored>,
        config: Config
    ): Map<PlacementEngine.PlacementSkill, Int> {
        val open = openItems(bank, scored)
        val out = LinkedHashMap<PlacementEngine.PlacementSkill, Int>()
        for (skill in SKILL_ORDER) {
            val minimum = minAnswers(skill, config)
            if (minimum <= 0) continue
            val have = scored.count { it.item.skill == skill }
            val reachable = have + open.filter { it.skill == skill }.map(::testletOf).distinct().size
            val need = min(minimum, reachable) - have
            if (need > 0) out[skill] = need
        }
        return out
    }

    /** Null while the test should go on, otherwise why it ends. */
    fun stopReason(
        bank: List<PlacementEngine.PlacementItem>,
        state: State,
        config: Config = Config()
    ): StopReason? {
        val scored = scoredResponses(bank, state)
        val n = scored.size
        if (n >= config.maxItems) return StopReason.BUDGET
        if (openItems(bank, scored).isEmpty()) return StopReason.BANK_EXHAUSTED
        if (n >= config.minItems) {
            val covered = C1Pillar.entries.all { pillar ->
                val inBank = bank.count { !it.excludeFromAssessment && it.skill == PlacementEngine.PlacementSkill.GRAMMATIK && it.pillar == pillar }
                scored.count { it.item.skill == PlacementEngine.PlacementSkill.GRAMMATIK && it.item.pillar == pillar } >= min(config.minPerPillar, inBank)
            } && skillDeficits(bank, scored, config).isEmpty()
            if (covered && overallPosterior(scored, config).sd <= config.seTarget) return StopReason.PRECISION
        }
        return null
    }

    /**
     * The next item to ask, or null when the placement is finished. Never returns an item that was
     * already answered. Deterministic for a given (bank order irrelevant, seed, responses).
     */
    fun nextItem(
        bank: List<PlacementEngine.PlacementItem>,
        state: State,
        config: Config = Config()
    ): PlacementEngine.PlacementItem? {
        if (stopReason(bank, state, config) != null) return null
        val scored = scoredResponses(bank, state)
        val open = openItems(bank, scored)
        if (open.isEmpty()) return null
        val grammarOpen = open.filter { it.skill == PlacementEngine.PlacementSkill.GRAMMATIK }

        // Skill slot: a Lesen/Hören/Schreiben/Sprechen question when one is due (every n-th answer, or when the
        // remaining budget is only just enough for the missing ones), or when no grammar item is left.
        val deficits = skillDeficits(bank, scored, config)
        val n = scored.size
        val slotDue = deficits.isNotEmpty() &&
            (n % config.skillSlotEvery.coerceAtLeast(1) == config.skillSlotEvery.coerceAtLeast(1) - 1 ||
                config.maxItems - n <= deficits.values.sum())
        if (slotDue || (grammarOpen.isEmpty() && open.isNotEmpty())) {
            val skill = deficits.entries.maxWithOrNull(compareBy<Map.Entry<PlacementEngine.PlacementSkill, Int>> { it.value }
                .thenBy { -SKILL_ORDER.indexOf(it.key) })?.key
                ?: open.first().skill
            val skillItems = open.filter { it.skill == skill }.ifEmpty { open }
            val theta = skillEstimates(scored, config).first { it.skill == skill }.theta
            val pool = skillItems.filter { it.id !in config.avoidItemIds || skillItems.none { o -> o.id !in config.avoidItemIds } }
            val ranked = pool.map { it to information(theta, params(it)) }
                .sortedWith(compareByDescending<Pair<PlacementEngine.PlacementItem, Double>> { it.second }.thenBy { it.first.id })
            val best = ranked.first().second
            val top = ranked.take(config.topK.coerceAtLeast(1)).filter { it.second >= best * config.topKTolerance }
            val rngS = java.util.Random(state.seed * 1_000_003L + scored.size)
            return top[rngS.nextInt(top.size)].first
        }

        val countByPillar = C1Pillar.entries.associateWith { p -> scored.count { it.item.skill == PlacementEngine.PlacementSkill.GRAMMATIK && it.item.pillar == p } }
        val availablePillars = C1Pillar.entries.filter { p -> grammarOpen.any { it.pillar == p } }
        val fewest = availablePillars.minOf { countByPillar.getValue(it) }
        val eligible = availablePillars.filter { countByPillar.getValue(it) == fewest }.toSet()

        val estimates = pillarEstimates(bank, scored, config).associateBy { it.pillar }
        val inPillars = grammarOpen.filter { it.pillar in eligible }
        // Items from an earlier run are de-prioritised per pillar: unseen first, seen only when a pillar has nothing else.
        val candidates = inPillars.filter { it.id !in config.avoidItemIds || inPillars.none { o -> o.pillar == it.pillar && o.id !in config.avoidItemIds } }
        val ranked = candidates
            .map { item -> item to information(estimates.getValue(item.pillar).theta, params(item)) }
            .sortedWith(compareByDescending<Pair<PlacementEngine.PlacementItem, Double>> { it.second }.thenBy { it.first.id })
        val best = ranked.first().second
        val pool = ranked.take(config.topK.coerceAtLeast(1)).filter { it.second >= best * config.topKTolerance }
        val rng = java.util.Random(state.seed * 1_000_003L + scored.size)
        return pool[rng.nextInt(pool.size)].first
    }

    // ---------------------------------------------------------------- result

    /** Convert the adaptive estimate into the placement result every existing consumer reads. */
    fun result(
        bank: List<PlacementEngine.PlacementItem>,
        state: State,
        config: Config = Config()
    ): PlacementEngine.PlacementResult {
        val est = estimate(bank, state, config)
        val answeredIds = state.responses.map { it.itemId }.toSet()
        val answeredItems = bank.filter { !it.excludeFromAssessment && it.id in answeredIds }
        val placed = est.pillars.map { pe ->
            val mastery = PsychometricMathEngine.thetaToMastery(pe.theta.toFloat()).coerceIn(25f, 95f)
            val sigma = (pe.se * 22.0).toFloat().coerceIn(5f, 20f)
            PlacementEngine.PlacedPillar(
                pillar = pe.pillar,
                masteryScore = mastery,
                confidenceSigma = sigma,
                targetDifficultyTier = PsychometricMathEngine.selectDifficultyTier(mastery, sigma, currentTier = 2),
                theta = pe.theta.toFloat(),
                standardError = pe.se.toFloat(),
                band = pe.band,
                answered = pe.answered,
                correct = pe.correct,
                limitedByBank = pe.limitedByBank
            )
        }
        // Same rule as the fixed-form scorer: every pillar needs its minimum evidence, no exceptions.
        val calibrated = est.pillars.all { it.answered >= config.minPerPillar }
        val mainP = est.bandProbabilities.getValue(est.band)
        val neighbour = if (mainP >= 0.6) null else {
            val below = est.bandProbabilities[Band.entries.getOrNull(est.band.ordinal - 1)] ?: -1.0
            val above = est.bandProbabilities[Band.entries.getOrNull(est.band.ordinal + 1)] ?: -1.0
            if (below < 0 && above < 0) null
            else if (above >= below) Band.entries[est.band.ordinal + 1] else Band.entries[est.band.ordinal - 1]
        }
        return PlacementEngine.PlacementResult(
            placedPillars = placed,
            overallGrammarMastery = placed.map { it.masteryScore }.average().toFloat(),
            calibrated = calibrated,
            cat = Summary(
                theta = est.theta.toFloat(),
                standardError = est.se.toFloat(),
                band = est.band,
                bandProbability = mainP.toFloat(),
                neighbourBand = neighbour,
                bandProbabilities = Band.entries.map { est.bandProbabilities.getValue(it).toFloat() },
                answered = est.answered,
                realItems = answeredItems.count { !it.modelDrafted },
                modelDraftedItems = answeredItems.count { it.modelDrafted },
                stopReason = est.stopReason,
                skills = est.skills
            )
        )
    }

    /** True when [chosenIndex] is the keyed answer. */
    fun isCorrect(item: PlacementEngine.PlacementItem, chosenIndex: Int): Boolean = chosenIndex == item.correctIndex
}
