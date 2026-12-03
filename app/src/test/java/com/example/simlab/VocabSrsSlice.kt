package com.example.simlab

import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.FsrsScheduler
import com.example.domain.engine.PsychometricMathEngine
import java.util.Random
import kotlin.math.abs
import kotlin.math.roundToInt

/** Experiment arms. FULL uses Sonare's production SRS scheduler unchanged. */
/**
 * FULL = production urgency ranking over all introduced cards, top-N by the time budget (time-matched).
 * DUE_ONLY = production due rule only (stops early when nothing is due).
 * FLASHCARD = baseline "go through the deck": least recently seen first, no scheduling.
 */
enum class Arm { FULL, DUE_ONLY, FLASHCARD, NO_SRS_RANDOM, FIXED_SCHEDULE, DEGRADED_REVERSED, NEG_NO_STUDY, NEG_NO_LEARNING }

data class Sched(val stabilityDays: Float, val intervalDays: Float)

/** Scheduler port so the same experiment runs the production custom scheduler or the FSRS path. */
interface SrsPort {
    fun retrievability(id: String, nowMs: Long): Float
    fun urgency(id: String, nowMs: Long): Float
    fun isDue(id: String, nowMs: Long): Boolean
    fun review(id: String, grade: Int, nowMs: Long): Sched
}

/**
 * Adapter over PRODUCTION code (no re-implementation): PsychometricMathEngine custom SRS retrievability,
 * urgency and next-state, with SrsCardStateEntity as the state, exactly as the app persists it.
 * Note: the engine holds global mutable state (targetRetention), so the adapter pins it.
 */
class ProductionSrsAdapter : SrsPort {
    private val states = HashMap<String, SrsCardStateEntity>()
    fun state(id: String) = states[id]
    override fun retrievability(id: String, nowMs: Long): Float =
        PsychometricMathEngine.computeCustomSrsRetrievability(states[id], nowMs)
    override fun urgency(id: String, nowMs: Long): Float {
        val st = states[id]
        return PsychometricMathEngine.computeCustomSrsUrgency(st, PsychometricMathEngine.computeCustomSrsRetrievability(st, nowMs))
    }
    /** Same due rule as prioritizeSrsCards: unseen, past nextReviewAt, or retrievability <= 0.90. */
    override fun isDue(id: String, nowMs: Long): Boolean {
        val st = states[id] ?: return true
        return st.nextReviewAt <= nowMs || retrievability(id, nowMs) <= 0.90f
    }
    override fun review(id: String, grade: Int, nowMs: Long): Sched {
        val prev = states[id]
        val next = PsychometricMathEngine.computeCustomSrsNextState(prev, grade, nowMs)
        states[id] = SrsCardStateEntity(
            cardId = id,
            stabilityDays = next.stabilityDays,
            difficulty = next.difficulty,
            repetitions = (prev?.repetitions ?: 0) + 1,
            lapses = next.lapses,
            nextReviewAt = nowMs + (next.optimalIntervalDays * DAY_MS).toLong(),
            lastQuality = grade,
            lastReviewedAt = nowMs
        )
        return Sched(next.stabilityDays, next.optimalIntervalDays)
    }
    companion object { const val DAY_MS = 86_400_000L }
}

/**
 * FSRS path: the production FsrsScheduler.next / retrievability, used the same way VocabularySrsRollout.nextState uses
 * them (that function needs an Android Context import, so the 6-line state mapping is repeated here). Due rule: the
 * scheduled interval has elapsed. State is local to the simulation.
 */
class FsrsSrsAdapter(private val targetRetention: Float) : SrsPort {
    private class St(val s: Float, val d: Float, val lastMs: Long, val nextMs: Long)
    private val states = HashMap<String, St>()
    private val DAY = 86_400_000f
    override fun retrievability(id: String, nowMs: Long): Float {
        val st = states[id] ?: return 0f
        return FsrsScheduler.retrievability(st.s, (nowMs - st.lastMs).coerceAtLeast(0L) / DAY)
    }
    override fun urgency(id: String, nowMs: Long): Float = 1f - retrievability(id, nowMs)
    override fun isDue(id: String, nowMs: Long): Boolean = states[id]?.let { it.nextMs <= nowMs } ?: true
    override fun review(id: String, grade: Int, nowMs: Long): Sched {
        val prev = states[id]
        val elapsed = if (prev == null) 0f else (nowMs - prev.lastMs).coerceAtLeast(0L) / DAY
        val n = FsrsScheduler.next(prev?.s, prev?.d, grade, elapsed, targetRetention)
        states[id] = St(n.stabilityDays, n.difficulty, nowMs, nowMs + (n.intervalDays * DAY).toLong())
        return Sched(n.stabilityDays, n.intervalDays)
    }
}

enum class SchedKind { CUSTOM, FSRS }

/** How candidate cards are ordered under a time budget. NEARLY_LOST_FIRST skips cards below [SliceConfig.forgottenFloor] until last. */
enum class Ranker { URGENCY, LOWEST_R, NEARLY_LOST_FIRST }

/** Candidate retention features, modelled behaviourally (assumptions in the registry). */
enum class Feature { DAILY_APPOINTMENT, MIN_5_SESSION, STREAK_FREEZE, COMMIT_SLOT }

data class SliceConfig(
    val experimentId: String = "slice1-vocab-srs",
    val populationSeed: Long = 20261203L,
    val learners: Int = 10,
    val deckSize: Int = 200,
    val newPerDay: Int = 10,
    val days: Int = 30,
    val delayedTestExtraDays: Int = 7,
    val secondsPerReview: Double = 12.0,
    val targetRetention: Float = 0.90f,
    val tauMedianDays: Double = 7.2,
    val sched: SchedKind = SchedKind.CUSTOM,
    val ranker: Ranker = Ranker.URGENCY,
    /** Due cards first (by the ranker), then the rest. */
    val dueFirst: Boolean = false,
    val forgottenFloor: Double = 0.4,
    /** If set, every active day uses exactly this many SRS minutes (low-time study). */
    val fixedMinutes: Double? = null,
    /** Forced absence window (backlog study): no activity on days [blackoutStart, blackoutStart+blackoutLen). */
    val blackoutStart: Int = -1,
    val blackoutLen: Int = 0,
    /** Comeback policy: no new cards for this many active days after returning. */
    val noNewAfterReturnDays: Int = 0,
    val features: Set<Feature> = emptySet(),
    /** Real app reminder settings. null = no reminders. Delivery hour comes from the real NotificationPreferences code. */
    val reminder: com.example.notification.NotificationPreferences? = null
)

data class LearnerOutcome(
    val arm: Arm, val learnerId: Int,
    val immediateTrueRecall: Double,   // sim truth at end of study, mean over full deck
    val immediateTestScore: Double,    // independent Bernoulli test on all deck items at end
    val delayedTestScore: Double,      // independent test after delayed days with no study
    val estimationMae: Double?,        // |Sonare R - true p| over introduced items at end; null if none
    val estimationBias: Double?,       // Sonare minus truth, signed
    val reviews: Int, val activeDays: Int, val quit: Boolean, val introducedItems: Int, val minutes: Double = 0.0,
    val knownWordsDelayed: Int = 0,        // introduced words recalled on the delayed test (item-matched noise)
    val retentionIntroduced: Double = 0.0  // knownWordsDelayed / introducedItems
)

object VocabSrsSlice {
    private const val GUESS = 0.02
    private const val DAY_MS = ProductionSrsAdapter.DAY_MS
    private val FIXED_INTERVALS = intArrayOf(1, 3, 7, 14, 30)

    fun run(cfg: SliceConfig, arm: Arm, log: EventLog?): List<LearnerOutcome> =
        (0 until cfg.learners).map { runLearner(cfg, arm, LearnerProfile.generate(it, cfg.populationSeed), log) }

    fun runLearner(cfg: SliceConfig, arm: Arm, p: LearnerProfile, log: EventLog?): LearnerOutcome {
        val savedTarget = PsychometricMathEngine.targetRetention
        PsychometricMathEngine.targetRetention = cfg.targetRetention
        try { return runInner(cfg, arm, p, log) } finally { PsychometricMathEngine.targetRetention = savedTarget }
    }

    private fun runInner(cfg: SliceConfig, arm: Arm, p: LearnerProfile, log: EventLog?): LearnerOutcome {
        val itemRnd = Random(childSeed(p.seed, "items"))
        val items = (0 until cfg.deckSize).map { TrueTrace(itemRnd.lognormal(cfg.tauMedianDays, 0.5) * p.memoryRate) }
        fun id(i: Int) = "w${i.toString().padStart(3, '0')}"
        val adapter: SrsPort = if (cfg.sched == SchedKind.FSRS) FsrsSrsAdapter(cfg.targetRetention) else ProductionSrsAdapter()
        var streak = 0; var lastFreezeDay = -100; var minutes = 0.0
        val fixedStep = IntArray(cfg.deckSize)          // FIXED arm: index into FIXED_INTERVALS
        val fixedDue = DoubleArray(cfg.deckSize)        // FIXED arm: due day
        val lastSeen = IntArray(cfg.deckSize) { -1 }
        val dyn = Dynamics(p)
        val learnable = arm != Arm.NEG_NO_LEARNING
        var seq = 0; var reviews = 0; var activeDays = 0; var nextNew = 0

        fun emit(type: String, day: Int, item: String?, pBefore: Double?, rBefore: Double?, grade: Int?, correct: Boolean?,
                 rt: Int?, interval: Double?, stab: Double?, pAfter: Double?) {
            log ?: return
            log.add(listOf(
                "schema_version" to EventSchema.VERSION, "experiment_id" to cfg.experimentId, "arm" to arm.name,
                "seed" to p.seed, "learner_id" to p.id, "day" to day, "seq" to seq++, "event_type" to type,
                "item_id" to item, "sim_true_p_before" to pBefore, "sonare_est_r_before" to rBefore,
                "action_grade" to grade, "correct" to correct, "response_time_ms" to rt, "hint_used" to false,
                "feedback" to (if (correct == null) "none" else if (correct) "confirmed" else "shown_answer"),
                "sonare_next_interval_days" to interval, "sonare_stability_after" to stab,
                "sim_true_p_after" to pAfter, "sim_motivation" to dyn.motivation, "sim_frustration" to dyn.frustration
            ))
        }

        for (day in 0 until cfg.days) {
            if (dyn.quit) break
            val dayRnd = Random(childSeed(p.seed, "day", day))   // fixed draw order, matched across arms
            val skipDraw = dayRnd
            val jitter = 0.7 + 0.6 * dayRnd.nextDouble()
            val f = cfg.features
            var lift = Reminders.attendanceLift(cfg.reminder, p, day) + 0.06 * minOf(streak, 14) / 14.0 // streak pull (all arms)
            if (Feature.DAILY_APPOINTMENT in f) lift += 0.08 * Math.exp(-0.02 * day)
            if (Feature.COMMIT_SLOT in f) lift += 0.12 * Math.exp(-0.01 * day)
            var skip = dyn.skipsDay(skipDraw, lift) || (cfg.blackoutLen > 0 && day >= cfg.blackoutStart && day < cfg.blackoutStart + cfg.blackoutLen)
            val afterRnd = Random(childSeed(p.seed, "after", day))
            var micro = false
            if (skip && Feature.MIN_5_SESSION in f && Random(childSeed(p.seed, "micro", day)).nextDouble() < 0.30 * (0.5 + dyn.motivation)) { skip = false; micro = true }
            if (skip || arm == Arm.NEG_NO_STUDY) {
                if (streak > 0) {
                    if (Feature.STREAK_FREEZE in f && day - lastFreezeDay >= 7) lastFreezeDay = day
                    else { dyn.motivation = (dyn.motivation - 0.15 * minOf(streak, 14) / 14.0).coerceAtLeast(0.02); streak = 0 }
                }
                emit("skip", day, null, null, null, null, null, null, null, null, null); continue
            }
            streak++
            activeDays++
            val nowMs = day * DAY_MS + 9L * 3_600_000L
            val budget = if (micro) (5.0 * 60.0 / cfg.secondsPerReview).toInt() else ((cfg.fixedMinutes ?: (p.capacityMinutes * p.srsShare * jitter)) * 60.0 / cfg.secondsPerReview).toInt().coerceAtLeast(1)
            // New-card quota is reserved first (at most 25 percent of the time budget), same for every arm.
            // Earlier draft let reviews consume the whole budget, which starved new cards after day 2 (sim bug).
            val inComeback = cfg.blackoutLen > 0 && day >= cfg.blackoutStart + cfg.blackoutLen && day < cfg.blackoutStart + cfg.blackoutLen + cfg.noNewAfterReturnDays
            val newQuota = if (inComeback) 0 else minOf(cfg.newPerDay, Math.ceil(budget * 0.25).toInt(), cfg.deckSize - nextNew).coerceAtLeast(0)
            val reviewBudget = budget - newQuota
            val introduced = (0 until nextNew).toList()
            val picks = ArrayList<Int>()
            when (arm) {
                Arm.FULL, Arm.NEG_NO_LEARNING -> {
                    fun order(xs: List<Int>): List<Int> = when (cfg.ranker) {
                        Ranker.URGENCY -> xs.sortedByDescending { adapter.urgency(id(it), nowMs) }
                        Ranker.LOWEST_R -> xs.sortedBy { adapter.retrievability(id(it), nowMs) }
                        Ranker.NEARLY_LOST_FIRST -> xs.sortedBy {
                            val r = adapter.retrievability(id(it), nowMs).toDouble()
                            if (r < cfg.forgottenFloor) 1.0 + r else r
                        }
                    }
                    val ordered = if (cfg.dueFirst) {
                        val (due, rest) = introduced.partition { adapter.isDue(id(it), nowMs) }
                        order(due) + order(rest)
                    } else order(introduced)
                    picks += ordered.take(reviewBudget)
                }
                Arm.DUE_ONLY ->
                    picks += introduced.filter { adapter.isDue(id(it), nowMs) }
                        .sortedByDescending { adapter.urgency(id(it), nowMs) }.take(reviewBudget)
                Arm.DEGRADED_REVERSED ->
                    picks += introduced.sortedBy { adapter.urgency(id(it), nowMs) }.take(reviewBudget)
                Arm.FLASHCARD ->
                    picks += introduced.sortedBy { lastSeen[it] }.take(reviewBudget)
                Arm.FIXED_SCHEDULE ->
                    picks += introduced.filter { fixedDue[it] <= day }.sortedBy { fixedDue[it] }.take(reviewBudget)
                Arm.NO_SRS_RANDOM -> {
                    val sh = introduced.toMutableList(); sh.shuffle(Random(childSeed(p.seed, "rand", day)))
                    picks += sh.take(reviewBudget)
                }
                Arm.NEG_NO_STUDY -> {}
            }
            var room = budget - picks.size
            var newToday = 0
            while (room > 0 && newToday < cfg.newPerDay && nextNew < cfg.deckSize) { picks += nextNew; nextNew++; newToday++; room-- }

            var ok = 0
            for (i in picks) {
                val r = Random(childSeed(p.seed, "rev", day, i))
                val tr = items[i]
                val nowDay = day + 9.0 / 24.0
                val pBefore = tr.pRecall(nowDay, GUESS)
                val seen = tr.introduced
                val success = seen && r.nextDouble() < pBefore
                val grade = if (!seen) 3 else if (success) {
                    if (pBefore > 0.92) 4 else if (r.nextDouble() < (1 - pBefore) * 0.8) 2 else 3
                } else if (r.nextDouble() < p.overconfidence) 2 else 1
                val rBefore = adapter.retrievability(id(i), nowMs).toDouble()
                tr.study(nowDay, success, pBefore, learnable)
                lastSeen[i] = day
                val sched = when (arm) {
                    Arm.FIXED_SCHEDULE -> {
                        fixedStep[i] = if (grade >= 3) minOf(fixedStep[i] + 1, FIXED_INTERVALS.size - 1) else 0
                        fixedDue[i] = day + FIXED_INTERVALS[fixedStep[i]].toDouble()
                        null
                    }
                    else -> adapter.review(id(i), grade, nowMs)
                }
                if (success) ok++
                reviews++
                minutes += cfg.secondsPerReview / 60.0
                val rt = (2500 + 6000 * (1 - pBefore) + r.gauss(0.0, 400.0)).roundToInt().coerceAtLeast(600)
                emit("review", day, id(i), pBefore, rBefore, grade, success, rt,
                    sched?.intervalDays?.toDouble(), sched?.stabilityDays?.toDouble(), tr.pRecall(nowDay, GUESS))
            }
            dyn.afterSession(day, if (picks.isEmpty()) 0.8 else ok.toDouble() / picks.size, afterRnd)
            if (dyn.quit) emit("quit", day, null, null, null, null, null, null, null, null, null)
        }

        val endDay = cfg.days.toDouble()
        val endMs = cfg.days * DAY_MS + 9L * 3_600_000L
        val trueP = items.map { it.pRecall(endDay, GUESS) }
        val test0 = Random(childSeed(p.seed, "test", "immediate"))
        val test1 = Random(childSeed(p.seed, "test", "delayed"))
        val immediate = items.indices.count { test0.nextDouble() < trueP[it] } / items.size.toDouble()
        val delayed = items.indices.count { test1.nextDouble() < items[it].pRecall(endDay + cfg.delayedTestExtraDays, GUESS) } / items.size.toDouble()
        val seenIdx = items.indices.filter { items[it].introduced }
        val known = seenIdx.count { Random(childSeed(p.seed, "dk", it)).nextDouble() < items[it].pRecall(endDay + cfg.delayedTestExtraDays, GUESS) }
        val errs = seenIdx.map { adapter.retrievability(id(it), endMs).toDouble() - trueP[it] }
        val estimated = arm != Arm.FIXED_SCHEDULE && errs.isNotEmpty()
        emit("delayed_test", cfg.days + cfg.delayedTestExtraDays, null, null, null, null, null, null, null, null, delayed)
        return LearnerOutcome(arm, p.id, trueP.average(), immediate, delayed,
            if (estimated) errs.map { abs(it) }.average() else null, if (estimated) errs.average() else null,
            reviews, activeDays, dyn.quit, seenIdx.size, minutes, known, if (seenIdx.isEmpty()) 0.0 else known.toDouble() / seenIdx.size)
    }
}
