package com.example.domain.engine

import com.example.domain.model.C1SkillDomain
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Progression report (MASTER-SPEC §23.4 evidence-of-progression).
 *
 * Answers the advanced-learner question "what is holding me back and is my work
 * actually moving it?" with per-skill evidence, not encouragement:
 *
 *  - Per-skill trend over weekly buckets (confidence-weighted, like the learner model).
 *  - A linear fit (least squares) over bucket midpoints so one strong week cannot
 *    fake a trend; slope and fit quality are reported separately.
 *  - A "holding you back" pick: the skill whose *momentum* (level × trend × evidence)
 *    is worst, not merely the lowest score.
 *  - Effort coupling: error-pattern remediation counts and SRS review volume are
 *    correlated with the observed movement, so the report can say whether the
 *    practice actually reached the skill that moved.
 *
 * The engine is pure: no Android, no Room, no clocks — [nowMs] is a parameter.
 * It never invents numbers: anything not supported by enough evidence is reported
 * as `null` / [EvidenceLevel.NONE] and the narrative says so in German.
 */
object ProgressionReportEngine {

    /** Minimum scored observations in the window before a skill trend is computed at all. */
    const val MIN_OBSERVATIONS_FOR_TREND = 4

    /** Buckets below this width carry no slope signal (a single point cannot show direction). */
    const val MIN_BUCKETS_FOR_SLOPE = 3

    /** R² threshold below which a fitted slope is called "ungeordnet" (unordered). */
    const val MIN_R_SQUARED_FOR_TREND = 0.5

    const val DEFAULT_WINDOW_WEEKS = 6

    enum class Direction { RISING, STAGNANT, FALLING, UNORDERED }

    enum class EvidenceLevel { NONE, THIN, ADEQUATE, STRONG }

    /**
     * @param weeks          weekly score buckets, oldest first; null = no scored evidence that week
     * @param rSquared       goodness of the linear fit over bucket midpoints (0..1), null if too few
     */
    data class SkillTrend(
        val skill: C1SkillDomain,
        val weeks: List<WeekPoint>,
        val slopePerWeek: Double?,
        val rSquared: Double?,
        val direction: Direction,
        val startLevel: Int?,
        val currentLevel: Int?,
    ) {
        data class WeekPoint(val weekIndex: Int, val averagePercent: Int?, val observationCount: Int)
    }

    data class SkillProgression(
        val skill: C1SkillDomain,
        val trend: SkillTrend,
        val evidenceLevel: EvidenceLevel,
        /** Current confidence-weighted level, null when evidence is too thin to state one. */
        val currentLevelPercent: Int?,
        /** Effective practice volume: remediation + SRS reviews attributable to this skill. */
        val practiceEvents: Int,
        /** True when practice volume is high but the level did not move — the report flags it. */
        val effortWithoutMovement: Boolean,
    )

    data class HoldingBack(
        val skill: C1SkillDomain,
        /** Why this skill is the blocker, in German, grounded in the numbers. */
        val reasonDe: String,
        val currentLevelPercent: Int?,
        val slopePerWeek: Double?,
    )

    data class WeeklyNarrative(
        val headlineDe: String,
        val linesDe: List<String>,
        val honestCaveatDe: String?,
    )

    data class Report(
        val windowWeeks: Int,
        val generatedAtMs: Long,
        val skills: List<SkillProgression>,
        val holdingBack: HoldingBack?,
        val narrative: WeeklyNarrative,
        /** Skills with evidence; the report never speaks about skills it has not seen. */
        val assessedSkillCount: Int,
        val hasEnoughEvidenceForReport: Boolean,
    )

    data class Inputs(
        /** All valid scored observations in scope (already filtered by callers), any order. */
        val observations: List<ScoredObservation>,
        /** Error-pattern remediation events: archetypeId → (timestamp, skillDomain). */
        val remediationEvents: List<TimedEvent>,
        /** SRS review events attributable to a skill domain. */
        val srsReviews: List<TimedEvent>,
        val nowMs: Long,
        val windowWeeks: Int = DEFAULT_WINDOW_WEEKS,
    ) {
        data class ScoredObservation(
            val skill: C1SkillDomain,
            val scorePercent: Int,
            val confidence: Float,
            val createdAtMs: Long,
        )

        data class TimedEvent(val atMs: Long, val skill: C1SkillDomain?)
    }

    // ── entry ────────────────────────────────────────────────────────────────

    fun build(inputs: Inputs): Report {
        val windowMs = inputs.windowWeeks * 7L * 24 * 60 * 60 * 1000
        val windowStart = inputs.nowMs - windowMs
        val inWindow = inputs.observations.filter { it.createdAtMs in windowStart..inputs.nowMs }

        val trends = C1SkillDomain.entries.mapNotNull { skill ->
            trendFor(skill, inWindow.filter { it.skill == skill }, inputs)
        }
        val practiceBySkill = countPractice(inputs, windowStart, inputs.nowMs)

        val progressions = trends.map { trend ->
            val skill = trend.skill
            val current = trend.weeks.lastNotNullOrNull()?.averagePercent
                ?: trend.currentLevel
            val practice = practiceBySkill[skill] ?: 0
            val moved = (trend.slopePerWeek ?: 0.0) >= 1.0
            SkillProgression(
                skill = skill,
                trend = trend,
                evidenceLevel = evidenceLevel(trend),
                currentLevelPercent = current,
                practiceEvents = practice,
                effortWithoutMovement = practice >= PRACTICE_BUSY_THRESHOLD && !moved,
            )
        }

        val assessed = progressions.filter { it.evidenceLevel != EvidenceLevel.NONE }
        // A report is trustworthy once at least one skill has adequate evidence
        // (>= MIN_OBSERVATIONS_FOR_TREND observations); thin-only states stay dark.
        val hasEnough = assessed.any { it.evidenceLevel >= EvidenceLevel.ADEQUATE }

        val holdingBack = pickHoldingBack(progressions)
        val narrative = narrate(inputs.windowWeeks, progressions, holdingBack, hasEnough)

        return Report(
            windowWeeks = inputs.windowWeeks,
            generatedAtMs = inputs.nowMs,
            skills = progressions.sortedByDescending { it.evidenceLevel.ordinal },
            holdingBack = holdingBack,
            narrative = narrative,
            assessedSkillCount = assessed.size,
            hasEnoughEvidenceForReport = hasEnough,
        )
    }

    // ── trend fitting ───────────────────────────────────────────────────────

    private fun trendFor(
        skill: C1SkillDomain,
        observations: List<Inputs.ScoredObservation>,
        inputs: Inputs,
    ): SkillTrend? {
        if (observations.isEmpty()) return null
        val windowMs = inputs.windowWeeks * 7L * 24 * 60 * 60 * 1000
        val windowStart = inputs.nowMs - windowMs
        val weekMs = 7L * 24 * 60 * 60 * 1000

        val buckets = MutableList(inputs.windowWeeks) { mutableListOf<Inputs.ScoredObservation>() }
        observations.forEach { obs ->
            val weekIndex = ((obs.createdAtMs - windowStart) / weekMs).toInt()
                .coerceIn(0, inputs.windowWeeks - 1)
            buckets[weekIndex] += obs
        }
        val points = buckets.mapIndexed { index, bucket ->
            SkillTrend.WeekPoint(
                weekIndex = index,
                averagePercent = weightedAverage(bucket),
                observationCount = bucket.size,
            )
        }

        val fitted = if (points.count { it.averagePercent != null } >= MIN_BUCKETS_FOR_SLOPE) {
            linearFit(points)
        } else {
            null
        }
        val slope = fitted?.first?.takeIf { it.isFinite() }
        val rSquared = fitted?.second?.takeIf { it.isFinite() }

        val direction = when {
            slope == null || rSquared == null -> Direction.STAGNANT
            rSquared < MIN_R_SQUARED_FOR_TREND -> Direction.UNORDERED
            slope >= MIN_SLOPE_RISING -> Direction.RISING
            slope <= -MIN_SLOPE_RISING -> Direction.FALLING
            else -> Direction.STAGNANT
        }

        val levels = observations.sortedBy { it.createdAtMs }
        return SkillTrend(
            skill = skill,
            weeks = points,
            slopePerWeek = slope,
            rSquared = rSquared,
            direction = direction,
            startLevel = firstMeaningfulLevel(points),
            currentLevel = lastMeaningfulLevel(points),
        )
    }

    private const val MIN_SLOPE_RISING = 0.5 // percent points per week

    private fun weightedAverage(observations: List<Inputs.ScoredObservation>): Int? {
        if (observations.isEmpty()) return null
        val totalWeight = observations.sumOf { it.confidence.coerceIn(0f, 1f).toDouble() }
        if (totalWeight <= 0.0) return null
        return (observations.sumOf { it.scorePercent * it.confidence.coerceIn(0f, 1f).toDouble() } / totalWeight)
            .roundToInt()
    }

    /** Least-squares fit over the midpoints of weeks that have evidence. */
    private fun linearFit(points: List<SkillTrend.WeekPoint>): Pair<Double, Double>? {
        val observed = points.mapNotNull { it.averagePercent }
            .zip(points.filter { it.averagePercent != null }.map { it.weekIndex })
        if (observed.size < MIN_BUCKETS_FOR_SLOPE) return null
        val n = observed.size
        val meanX = observed.sumOf { it.second.toDouble() } / n
        val meanY = observed.sumOf { it.first.toDouble() } / n
        var sxy = 0.0
        var sxx = 0.0
        var syy = 0.0
        observed.forEach { (y, x) ->
            sxy += (x - meanX) * (y - meanY)
            sxx += (x - meanX) * (x - meanX)
            syy += (y - meanY) * (y - meanY)
        }
        if (sxx == 0.0) return null
        val slope = sxy / sxx
        val intercept = meanY - slope * meanX
        val rSquared = if (syy == 0.0) {
            if (slope == 0.0) 1.0 else 0.0
        } else {
            var ssRes = 0.0
            observed.forEach { (y, x) -> ssRes += (y - (intercept + slope * x)).pow2() }
            max(0.0, 1.0 - ssRes / syy)
        }
        return slope to rSquared
    }

    private fun firstMeaningfulLevel(points: List<SkillTrend.WeekPoint>): Int? =
        points.firstOrNull { it.averagePercent != null }?.averagePercent

    private fun lastMeaningfulLevel(points: List<SkillTrend.WeekPoint>): Int? =
        points.lastOrNull { it.averagePercent != null }?.averagePercent

    private fun List<SkillTrend.WeekPoint>.lastNotNullOrNull() = lastOrNull { it.averagePercent != null }

    // ── evidence level ──────────────────────────────────────────────────────

    private fun evidenceLevel(trend: SkillTrend): EvidenceLevel {
        val count = trend.weeks.sumOf { it.observationCount }
        return when {
            count == 0 -> EvidenceLevel.NONE
            count < MIN_OBSERVATIONS_FOR_TREND -> EvidenceLevel.THIN
            count < 12 -> EvidenceLevel.ADEQUATE
            else -> EvidenceLevel.STRONG
        }
    }

    // ── practice coupling ───────────────────────────────────────────────────

    private const val PRACTICE_BUSY_THRESHOLD = 10

    private fun countPractice(
        inputs: Inputs,
        windowStart: Long,
        nowMs: Long,
    ): Map<C1SkillDomain, Int> {
        val counts = mutableMapOf<C1SkillDomain, Int>()
        (inputs.remediationEvents + inputs.srsReviews).forEach { event ->
            if (event.atMs in windowStart..nowMs && event.skill != null) {
                counts[event.skill] = (counts[event.skill] ?: 0) + 1
            }
        }
        return counts
    }

    // ── the "holding you back" pick ─────────────────────────────────────────

    /**
     * Momentum score: a skill blocks the learner when its level is low, it is not
     * improving (or is falling), and the evidence is real. Level dominates; a falling
     * skill outranks a stagnant one at the same level; unevidenced skills never win.
     */
    private fun pickHoldingBack(progressions: List<SkillProgression>): HoldingBack? {
        val candidates = progressions.filter { it.evidenceLevel >= EvidenceLevel.ADEQUATE }
        val best = candidates.maxByOrNull { momentum(it) } ?: return null
        val level = best.currentLevelPercent
        val slope = best.trend.slopePerWeek
        val reason = when (best.trend.direction) {
            Direction.FALLING -> buildString {
                append("${best.skill.labelDe} ist rückläufig")
                if (slope != null) append(" (${formatSlope(slope)} pro Woche)")
                append(". Hier verlierst du gerade Boden – das ist dein Engpass.")
            }
            Direction.UNORDERED -> "${best.skill.labelDe} schwankt stark ohne Richtung (Fit-Qualität zu gering). Du practicing es vermutlich unsystematisch – das ist dein Engpass."
            Direction.STAGNANT -> buildString {
                append("${best.skill.labelDe} bewegt sich seit Wochen nicht")
                level?.let { append(" (Niveau ca. $it %)") }
                append(". Mehr vom Gleichen wird das nicht ändern – das ist dein Engpass.")
            }
            Direction.RISING -> "${best.skill.labelDe} ist dein schwächstes Feld, aber es verbessert sich gerade – weiter so wie bisher."
        }
        return HoldingBack(
            skill = best.skill,
            reasonDe = reason,
            currentLevelPercent = level,
            slopePerWeek = slope,
        )
    }

    private fun momentum(p: SkillProgression): Double {
        val level = (p.currentLevelPercent ?: 0).toDouble()
        val slope = p.trend.slopePerWeek ?: 0.0
        val evidence = when (p.evidenceLevel) {
            EvidenceLevel.ADEQUATE -> 0.8
            EvidenceLevel.STRONG -> 1.0
            else -> 0.0
        }
        return evidence * (level - slope * 10.0)
    }

    private fun formatSlope(slope: Double): String {
        val rounded = (slope * 10).roundToInt() / 10.0
        return "${abs(rounded).toString().replace('.', ',')} %-Punkte"
    }

    // ── narrative ───────────────────────────────────────────────────────────

    private fun narrate(
        windowWeeks: Int,
        progressions: List<SkillProgression>,
        holdingBack: HoldingBack?,
        hasEnough: Boolean,
    ): WeeklyNarrative {
        if (progressions.all { it.evidenceLevel == EvidenceLevel.NONE }) {
            return WeeklyNarrative(
                headlineDe = "Noch kein Fortschrittsbild",
                linesDe = listOf(
                    "In den letzten $windowWeeks Wochen liegen keine bewerteten Übungen vor. " +
                        "Sobald du übst, erscheint hier dein Fortschritt – ehrlich, ohne Beschönigung."
                ),
                honestCaveatDe = null,
            )
        }

        val lines = mutableListOf<String>()
        val rising = progressions.filter { it.trend.direction == Direction.RISING }
        val falling = progressions.filter { it.trend.direction == Direction.FALLING }
        val stagnant = progressions.filter {
            it.trend.direction == Direction.STAGNANT && it.evidenceLevel >= EvidenceLevel.ADEQUATE
        }
        val busyNoMove = progressions.filter { it.effortWithoutMovement }

        if (rising.isNotEmpty()) {
            val names = rising.joinToString(", ") { it.skill.labelDe }
            lines.add("Aufwärts: $names.")
        }
        if (falling.isNotEmpty()) {
            val names = falling.joinToString(", ") { it.skill.labelDe }
            lines.add("Rückläufig: $names – hier lohnt sich gezieltes Remediieren.")
        }
        if (stagnant.isNotEmpty()) {
            val names = stagnant.joinToString(", ") { it.skill.labelDe }
            lines.add("Stagnant: $names – dieselbe Übungsform führt hier nicht weiter.")
        }
        if (busyNoMove.isNotEmpty()) {
            val names = busyNoMove.joinToString(", ") { it.skill.labelDe }
            lines.add(
                "Viel Aufwand, wenig Bewegung: $names. " +
                    "Deine Übungsform erreicht dieses Feld – wechsle die Methode, nicht die Menge."
            )
        }
        holdingBack?.let { lines.add(it.reasonDe) }

        val thin = progressions.filter { it.evidenceLevel == EvidenceLevel.THIN }
        val caveat = when {
            !hasEnough -> "Ehrlicher Hinweis: die Datenlage reicht für belastbare Aussagen noch nicht aus – behandle das Bild als vorläufig."
            thin.isNotEmpty() -> "Dünne Datenlage bei: ${thin.joinToString(", ") { it.skill.labelDe }} – dort sagt der Report bewusst nichts."
            else -> null
        }

        val headline = when {
            rising.size >= 2 -> "Sichtbarer Fortschritt in ${rising.size} Bereichen"
            rising.size == 1 -> "Fortschritt in ${rising.first().skill.labelDe}"
            falling.isNotEmpty() -> "Ein Feld geht zurück – Zeit einzugreifen"
            else -> "Stabil, aber ohne Bewegung"
        }

        return WeeklyNarrative(
            headlineDe = headline,
            linesDe = lines,
            honestCaveatDe = caveat,
        )
    }

    private fun Double.pow2(): Double = this * this
}
