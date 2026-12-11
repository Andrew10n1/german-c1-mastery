package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import java.io.File
import kotlin.math.exp
import kotlin.math.ln

/**
 * Primary-skill score weights of [DailySessionPlanner] (10 Dec 2026, Instinct; owner-approved 20/10 item 4).
 * [DEFAULT] is the §7.11 design value set the planner used as fixed constants before this change.
 */
data class PlannerWeights(
    val weakness: Float = 0.30f,
    val recent: Float = 0.25f,
    val srs: Float = 0.20f,
    val weekly: Float = 0.15f
) {
    val sum: Float get() = weakness + recent + srs + weekly

    companion object {
        val DEFAULT = PlannerWeights()
        const val MIN_EACH = 0.05f
        const val MAX_EACH = 0.60f
    }
}

/** The four inputs of one skill's planner score, as [DailySessionPlanner.skillFeatures] computed them. */
data class SkillFeatures(val weakness: Float, val recent: Float, val srs: Float, val weekly: Float) {
    fun score(w: PlannerWeights): Float = weakness * w.weakness + recent * w.recent + srs * w.srs + weekly * w.weekly
}

/**
 * Closed-loop tuning of [PlannerWeights] from the learner's own outcome history. Pure JVM, no I/O.
 *
 * Every planned session logs a [PlanSnapshot] (the features it scored). Later, [PlannerOutcomeJoiner] attaches what the
 * learner actually scored per skill after that plan. For a snapshot the "need" label is the skill with the lowest outcome
 * among skills that have one (only when it is clearly lower than the next, [MIN_OUTCOME_GAP]); the weights are fitted so the
 * planner's score ranks that skill first (softmax log-loss over the skills that have an outcome).
 *
 * Same safety pattern as [FsrsPersonalizer]: chronological 70/30 split, the candidate is accepted only if its HELD-OUT loss beats
 * the CURRENT weights by [MIN_GAIN]; otherwise nothing changes. The caller keeps the previous weights for rollback. The
 * fitted weights are blended [BLEND] toward the current ones, bounded per weight, and keep the same total as the defaults so
 * session budgets and explanations stay comparable.
 */
object PlannerWeightTuner {
    const val MIN_LABELLED = 20
    const val MIN_GAIN = 0.01
    const val MIN_HIT_GAIN = 0.05
    const val MIN_OUTCOME_GAP = 0.05f
    const val BLEND = 0.5
    private const val TEMPERATURE = 8.0

    data class Labelled(val features: Map<C1SkillDomain, SkillFeatures>, val outcomes: Map<C1SkillDomain, Float>) {
        /** Skill that turned out to need work, or null when the outcome gives no clear answer. */
        val needed: C1SkillDomain?
            get() {
                val sorted = outcomes.entries.filter { features.containsKey(it.key) }.sortedBy { it.value }
                if (sorted.size < 2) return null
                return if (sorted[1].value - sorted[0].value >= MIN_OUTCOME_GAP) sorted[0].key else null
            }
    }

    data class Result(
        val accepted: Boolean,
        val weights: PlannerWeights,
        val currentHeldOutLoss: Double,
        val candidateHeldOutLoss: Double,
        val labelled: Int,
        val reason: String
    )

    /** Mean softmax log-loss of ranking the needed skill first; NaN when nothing is scoreable. */
    fun loss(rows: List<Labelled>, w: PlannerWeights): Double {
        var sum = 0.0
        var n = 0
        for (row in rows) {
            val need = row.needed ?: continue
            val skills = row.outcomes.keys.filter { row.features.containsKey(it) }
            val logits = skills.associateWith { row.features.getValue(it).score(w) * TEMPERATURE }
            val max = logits.values.max()
            val z = logits.values.sumOf { exp(it - max) }
            sum += -(logits.getValue(need) - max - ln(z))
            n++
        }
        return if (n == 0) Double.NaN else sum / n
    }

    /** Share of sessions where the planner's top-scoring skill (among skills with an outcome) was the one that needed work. */
    fun hitRate(rows: List<Labelled>, w: PlannerWeights): Double {
        var hit = 0
        var n = 0
        for (row in rows) {
            val need = row.needed ?: continue
            val top = row.outcomes.keys.filter { row.features.containsKey(it) }
                .maxByOrNull { row.features.getValue(it).score(w) }
            n++
            if (top == need) hit++
        }
        return if (n == 0) Double.NaN else hit.toDouble() / n
    }

    private fun pct(v: Double) = "${Math.round(v * 100)} %"

    private fun usable(rows: List<Labelled>) = rows.filter { it.needed != null }

    private fun clampAndScale(raw: DoubleArray, total: Float): PlannerWeights {
        val v = FloatArray(4) { raw[it].toFloat().coerceIn(PlannerWeights.MIN_EACH, PlannerWeights.MAX_EACH) }
        // Re-scale to the default total, then clamp again; two rounds is enough for four values.
        repeat(2) {
            val s = v.sum()
            for (i in v.indices) v[i] = (v[i] * total / s).coerceIn(PlannerWeights.MIN_EACH, PlannerWeights.MAX_EACH)
        }
        return PlannerWeights(v[0], v[1], v[2], v[3])
    }

    private fun apply(base: PlannerWeights, m: DoubleArray): PlannerWeights = clampAndScale(
        doubleArrayOf(
            base.weakness * exp(m[0]), base.recent * exp(m[1]), base.srs * exp(m[2]), base.weekly * exp(m[3])
        ),
        PlannerWeights.DEFAULT.sum
    )

    fun tune(rows: List<Labelled>, current: PlannerWeights): Result {
        val labelled = usable(rows)
        if (labelled.size < MIN_LABELLED) {
            return Result(false, current, Double.NaN, Double.NaN, labelled.size,
                "under $MIN_LABELLED sessions with a clear outcome (${labelled.size}): defaults kept")
        }
        val split = (labelled.size * 0.7).toInt()
        val train = labelled.subList(0, split)
        val held = labelled.subList(split, labelled.size)
        val m = DoubleArray(4)
        fun trainLoss(v: DoubleArray): Double {
            val l = loss(train, apply(current, v))
            if (l.isNaN()) return Double.MAX_VALUE
            return l + 0.05 * v.sumOf { it * it }
        }
        var best = trainLoss(m)
        var step = 0.4
        repeat(5) {
            for (i in 0 until 4) for (dir in doubleArrayOf(1.0, -1.0)) {
                val t = m.copyOf()
                t[i] = (t[i] + dir * step).coerceIn(-1.0, 1.0)
                val l = trainLoss(t)
                if (l < best - 1e-9) { best = l; t.copyInto(m) }
            }
            step *= 0.5
        }
        val candidate = apply(current, DoubleArray(4) { m[it] * BLEND })
        val cur = loss(held, current)
        val cand = loss(held, candidate)
        if (cur.isNaN() || cand.isNaN()) {
            return Result(false, current, cur, cand, labelled.size, "held-out set has no scoreable sessions")
        }
        // A change must help on held-out sessions in BOTH ways: lower loss, and the top pick hits the needed skill more often.
        // Loss alone would reward merely sharper scores that rank the same.
        val curHit = hitRate(held, current)
        val candHit = hitRate(held, candidate)
        val ok = cand < cur - MIN_GAIN && candHit >= curHit + MIN_HIT_GAIN
        return Result(
            ok, if (ok) candidate else current, cur, cand, labelled.size,
            if (ok) "accepted: held-out loss ${"%.4f".format(cur)} -> ${"%.4f".format(cand)}, right skill first ${pct(curHit)} -> ${pct(candHit)}"
            else "rejected: no held-out gain (loss ${"%.4f".format(cur)} -> ${"%.4f".format(cand)}, right skill first ${pct(curHit)} -> ${pct(candHit)})"
        )
    }
}

/** A logged plan: when it was made and the per-skill features it scored. */
data class PlanSnapshot(val timeMs: Long, val features: Map<C1SkillDomain, SkillFeatures>)

/** One measured result for a skill (0..1 success), e.g. from the mastery-event stream. */
data class SkillObservation(val skill: C1SkillDomain, val timeMs: Long, val score: Float)

/**
 * Attaches outcomes to snapshots: for snapshot i, observations in (t_i, min(t_{i+1}, t_i + [WINDOW_MS])]. A skill gets an
 * outcome only from at least [MIN_OBS] observations (their mean). The newest snapshot, still waiting for its window, is skipped.
 */
object PlannerOutcomeJoiner {
    const val WINDOW_MS = 3L * 86_400_000L
    const val MIN_OBS = 2

    fun join(snapshots: List<PlanSnapshot>, observations: List<SkillObservation>, nowMs: Long): List<PlannerWeightTuner.Labelled> {
        val ordered = snapshots.sortedBy { it.timeMs }
        return ordered.mapIndexedNotNull { i, snap ->
            val end = minOf(ordered.getOrNull(i + 1)?.timeMs ?: Long.MAX_VALUE, snap.timeMs + WINDOW_MS)
            if (i == ordered.lastIndex && nowMs < snap.timeMs + WINDOW_MS) return@mapIndexedNotNull null
            val inWindow = observations.filter { it.timeMs > snap.timeMs && it.timeMs <= end }
            val outcomes = inWindow.groupBy { it.skill }
                .filter { it.value.size >= MIN_OBS }
                .mapValues { (_, v) -> v.map { it.score }.average().toFloat() }
            if (outcomes.size < 2) null else PlannerWeightTuner.Labelled(snap.features, outcomes)
        }
    }
}

/**
 * File-backed plan log + weight store, same layout and guarantees as [FsrsPersonalizationStore]: current and previous weights
 * (one-call rollback), a pause marker, atomic writes, one process-wide lock per directory. No Room schema change.
 */
class PlannerTuningStore(private val dir: File) {
    private val lock: Any = lockFor(dir)
    private val log get() = File(dir, "planner_plan_log.tsv")
    private val cur get() = File(dir, "planner_weights_current.txt")
    private val prev get() = File(dir, "planner_weights_previous.txt")
    private val lastRun get() = File(dir, "planner_tuning_last.txt")
    private val pausedMarker get() = File(dir, "planner_tuning_paused")

    fun appendPlan(timeMs: Long, features: Map<C1SkillDomain, SkillFeatures>) { synchronized(lock) {
        dir.mkdirs()
        val body = features.entries.joinToString(";") { (s, f) -> "${s.name}:${f.weakness}:${f.recent}:${f.srs}:${f.weekly}" }
        log.appendText("$timeMs\t$body\n")
        if (log.length() > MAX_BYTES) {
            writeAtomic(log, log.readLines().takeLast(KEEP_LINES).joinToString("\n", postfix = "\n"))
        }
    } }

    /**
     * The planner is recomputed many times a day; one snapshot per [MIN_GAP_MS] keeps the log to real planning decisions.
     * Returns true when a snapshot was written.
     */
    fun appendPlanThrottled(timeMs: Long, features: Map<C1SkillDomain, SkillFeatures>): Boolean = synchronized(lock) {
        val last = loadPlans().lastOrNull()?.timeMs
        if (last != null && timeMs >= last && timeMs - last < MIN_GAP_MS) return false
        appendPlan(timeMs, features)
        true
    }

    fun loadPlans(): List<PlanSnapshot> = synchronized(lock) {
        if (!log.exists()) return emptyList()
        log.readLines().mapNotNull { line ->
            val p = line.split('\t')
            if (p.size != 2) return@mapNotNull null
            val t = p[0].toLongOrNull() ?: return@mapNotNull null
            val map = LinkedHashMap<C1SkillDomain, SkillFeatures>()
            for (part in p[1].split(';')) {
                val f = part.split(':')
                if (f.size != 5) continue
                val skill = C1SkillDomain.entries.firstOrNull { it.name == f[0] } ?: continue
                val v = f.drop(1).map { it.toFloatOrNull() ?: return@mapNotNull null }
                map[skill] = SkillFeatures(v[0], v[1], v[2], v[3])
            }
            if (map.isEmpty()) null else PlanSnapshot(t, map)
        }
    }

    fun currentWeights(): PlannerWeights = read(cur) ?: PlannerWeights.DEFAULT
    fun previousWeights(): PlannerWeights? = read(prev)

    fun saveAccepted(w: PlannerWeights) { synchronized(lock) {
        dir.mkdirs()
        write(prev, currentWeights())
        write(cur, w)
    } }

    /** Restores the previous weights; false when there is nothing to roll back to. */
    fun rollback(): Boolean = synchronized(lock) {
        val p = read(prev) ?: return false
        write(cur, p)
        prev.delete()
        true
    }

    /** Learner reset to the design defaults; the tuned weights stay as the rollback target and tuning pauses. */
    fun resetToDefaults(): Boolean = synchronized(lock) {
        val now = currentWeights()
        if (now == PlannerWeights.DEFAULT) return false
        dir.mkdirs()
        write(prev, now)
        cur.delete()
        pausedMarker.writeText("1")
        true
    }

    fun isPaused(): Boolean = synchronized(lock) { pausedMarker.exists() }
    fun setPaused(paused: Boolean) { synchronized(lock) {
        if (paused) { dir.mkdirs(); pausedMarker.writeText("1") } else pausedMarker.delete()
    } }

    /** One tuning pass over the logged plans and the learner's [observations]; a verdict is also kept for display. */
    fun runTuning(observations: List<SkillObservation>, nowMs: Long = System.currentTimeMillis()): PlannerWeightTuner.Result {
        val current = currentWeights()
        if (isPaused()) {
            return PlannerWeightTuner.Result(false, current, Double.NaN, Double.NaN, 0, "paused by the learner: no tuning")
        }
        val rows = PlannerOutcomeJoiner.join(loadPlans(), observations, nowMs)
        val result = PlannerWeightTuner.tune(rows, current)
        synchronized(lock) {
            dir.mkdirs()
            lastRun.writeText("$nowMs\t${result.accepted}\t${result.labelled}\t${result.reason.replace('\t', ' ').replace('\n', ' ')}")
        }
        if (result.accepted) saveAccepted(result.weights)
        return result
    }

    /** "time\taccepted\tlabelled\treason" of the last pass, or null. */
    fun lastRunLine(): String? = synchronized(lock) { if (lastRun.exists()) lastRun.readText() else null }

    private fun write(f: File, w: PlannerWeights) = writeAtomic(f, listOf(w.weakness, w.recent, w.srs, w.weekly).joinToString(","))

    private fun writeAtomic(f: File, text: String) {
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(f)) { f.writeText(text); tmp.delete() }
    }

    private fun read(f: File): PlannerWeights? = synchronized(lock) {
        if (!f.exists()) return null
        val v = f.readText().trim().split(',').mapNotNull { it.toFloatOrNull() }
        if (v.size != 4 || v.any { it.isNaN() || it <= 0f }) return null
        PlannerWeights(v[0], v[1], v[2], v[3])
    }

    private companion object {
        private val locks = HashMap<String, Any>()
        fun lockFor(dir: File): Any = synchronized(locks) {
            locks.getOrPut(runCatching { dir.canonicalPath }.getOrDefault(dir.path)) { Any() }
        }
        const val MIN_GAP_MS = 6L * 3_600_000L
        const val MAX_BYTES = 200_000L
        const val KEEP_LINES = 1500
    }
}
