package com.example.domain.weeklyletter

import com.example.data.local.MistakeLedgerEntity
import com.example.domain.engine.SkillAbility
import com.example.domain.engine.SkillAbilityEstimator
import com.example.domain.model.C1SkillDomain
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Wochenrückblick (12 Dec 2026, owner wave): what the learner can measurably do better this week, from the same
 * evidence the planner uses. Rewards are tied to ability (fast speech understood word for word, phrases used on three
 * different days, recurring mistakes fixed, a skill estimate that rose beyond its own uncertainty), never to streaks or
 * minutes. Every figure comes from stored results; when evidence is thin the recap says so instead of guessing.
 * The 72-point mark is the app's internal target on its own 0..100 scale, not an exam score or a C1 certificate.
 * Pure JVM, no Android.
 */
object WeeklyRecapComposer {
    const val TARGET = 72.0
    /** One-sided 80 % bound, the same width the estimator's credible range uses. */
    const val Z = 1.2816
    const val MIN_NEW_OBSERVATIONS = 3
    const val DAY_MS = 86_400_000L

    /** One checked Schnell-Diktat line: the publisher's transcript line, played at [speed]. */
    data class FastSpeechAttempt(val atMs: Long, val speed: Float, val correctWords: Int, val totalWords: Int) {
        val usable: Boolean get() = speed.isFinite() && speed > 0f && totalWords > 0 && correctWords in 0..totalWords
        val perfect: Boolean get() = usable && correctWords == totalWords
    }

    /** One everyday expression's own-use record (Alltagsdeutsch: mastered = used on 3 different days). */
    data class PhraseUse(val usedDays: Int, val lastUsedEpochDay: Long)

    enum class Move { UP, DOWN, NOISE, FIRST }

    data class SkillMove(
        val skill: C1SkillDomain,
        val before: SkillAbility?,
        val now: SkillAbility,
        val newObservations: Int,
        val move: Move,
    ) {
        val delta: Double? get() = before?.let { now.mean - it.mean }
    }

    data class FastSpeechWeek(
        val lines: Int,
        val wordsUnderstoodPercent: Int?,
        val previousWeekPercent: Int?,
        /** Lines understood word for word at original speed or faster. */
        val perfectAtFullSpeed: Int,
    )

    data class PhraseWeek(val newlyMastered: Int, val totalMastered: Int, val inProgress: Int)

    data class MistakeWeek(
        val recurringFixedThisWeek: Int,
        val recurringBackThisWeek: Int,
        val recurringOpen: Int,
    ) {
        val shrinking: Boolean get() = recurringFixedThisWeek > recurringBackThisWeek
    }

    /** An earned reward: [evidenceDe] states exactly which results earned it. */
    data class Milestone(val id: String, val titleDe: String, val evidenceDe: String)

    data class Recap(
        val skills: List<SkillMove>,
        val fastSpeech: FastSpeechWeek,
        val phrases: PhraseWeek,
        val mistakes: MistakeWeek,
        val milestones: List<Milestone>,
        /** True when nothing this week was measured; the screen shows an honest empty state. */
        val noEvidence: Boolean,
    )

    /** Skills shown first: the owner's priority (speaking and fast informal listening). */
    val PRIORITY = listOf(C1SkillDomain.SPEAKING, C1SkillDomain.LISTENING)

    fun compose(
        observations: List<SkillAbilityEstimator.Observation>,
        fastSpeech: List<FastSpeechAttempt>,
        phrases: List<PhraseUse>,
        mistakes: List<MistakeLedgerEntity>,
        weekStartMs: Long,
        nowMs: Long,
        previousWeekStartMs: Long = weekStartMs - 7 * DAY_MS,
    ): Recap {
        val skills = skillMoves(observations, weekStartMs, nowMs)
        val fast = fastSpeechWeek(fastSpeech, weekStartMs, nowMs, previousWeekStartMs)
        // Phrase logs only store a UTC day. Its start must be within the week to attribute it to this week.
        val firstCertainUtcDay = Math.floorDiv(weekStartMs, DAY_MS) + if (Math.floorMod(weekStartMs, DAY_MS) == 0L) 0 else 1
        val phraseWeek = phraseWeek(phrases, firstCertainUtcDay, Math.floorDiv(nowMs, DAY_MS))
        val mistakeWeek = mistakeWeek(mistakes, weekStartMs, nowMs)
        val milestones = milestones(skills, fast, phraseWeek, mistakeWeek)
        val noEvidence = skills.none { it.newObservations > 0 } && fast.lines == 0 &&
            phraseWeek.newlyMastered == 0 && mistakeWeek.recurringFixedThisWeek == 0 && mistakeWeek.recurringBackThisWeek == 0
        return Recap(skills, fast, phraseWeek, mistakeWeek, milestones, noEvidence)
    }

    /**
     * Estimate now vs. the estimate as it stood at [weekStartMs] (only older evidence, evaluated then). A move counts
     * only with [MIN_NEW_OBSERVATIONS] new results and a delta beyond [Z] x the combined standard error. Both estimates
     * share their older evidence, so this test is conservative: it under-claims rather than over-claims.
     */
    fun skillMoves(observations: List<SkillAbilityEstimator.Observation>, weekStartMs: Long, nowMs: Long): List<SkillMove> {
        val now = SkillAbilityEstimator.estimate(observations.filter { it.createdAt <= nowMs }, nowMs)
        val before = SkillAbilityEstimator.estimate(observations.filter { it.createdAt < weekStartMs }, weekStartMs)
        return now.values.map { ability ->
            val newObs = observations.count { it.skill == ability.skill && it.createdAt in weekStartMs..nowMs }
            val prior = before[ability.skill]
            val move = when {
                prior == null -> Move.FIRST
                newObs < MIN_NEW_OBSERVATIONS -> Move.NOISE
                else -> {
                    val d = ability.mean - prior.mean
                    val bound = Z * sqrt(ability.standardError * ability.standardError + prior.standardError * prior.standardError)
                    when {
                        d > bound -> Move.UP
                        d < -bound -> Move.DOWN
                        else -> Move.NOISE
                    }
                }
            }
            SkillMove(ability.skill, prior, ability, newObs, move)
        }.sortedWith(
            compareBy<SkillMove> { PRIORITY.indexOf(it.skill).let { i -> if (i < 0) PRIORITY.size else i } }
                .thenByDescending { it.newObservations }
                .thenBy { it.skill.ordinal }
        )
    }

    fun fastSpeechWeek(attempts: List<FastSpeechAttempt>, weekStartMs: Long, nowMs: Long,
        previousWeekStartMs: Long = weekStartMs - 7 * DAY_MS): FastSpeechWeek {
        val week = attempts.filter { it.atMs in weekStartMs..nowMs && it.usable }
        val previous = attempts.filter { it.atMs in previousWeekStartMs until weekStartMs && it.usable }
        fun pct(list: List<FastSpeechAttempt>): Int? =
            if (list.isEmpty()) null
            else (100.0 * list.sumOf { it.correctWords.toLong() } / list.sumOf { it.totalWords.toLong() }).roundToInt()
        return FastSpeechWeek(
            lines = week.size,
            wordsUnderstoodPercent = pct(week),
            previousWeekPercent = pct(previous),
            perfectAtFullSpeed = week.count { it.perfect && it.speed >= 1.0f },
        )
    }

    fun phraseWeek(phrases: List<PhraseUse>, weekStartEpochDay: Long, nowEpochDay: Long = Long.MAX_VALUE): PhraseWeek {
        val witnessed = phrases.filter { it.usedDays > 0 && it.lastUsedEpochDay in 0..nowEpochDay }
        val mastered = witnessed.filter { it.usedDays >= 3 }
        // With exactly three use-days, the last date is also the third date. With four or more, it is not known.
        val newly = mastered.count { it.usedDays == 3 && it.lastUsedEpochDay >= weekStartEpochDay }
        return PhraseWeek(newly, mastered.size, witnessed.count { it.usedDays in 1..2 })
    }

    /** Ledger facts: a repair pass or a resolution also stamps lastSeenAt; a fresh occurrence resets the passes to 0. */
    fun mistakeWeek(mistakes: List<MistakeLedgerEntity>, weekStartMs: Long, nowMs: Long = Long.MAX_VALUE): MistakeWeek {
        val recurring = mistakes.filter { it.occurrences >= 2 && it.lastSeenAt <= nowMs }
        return MistakeWeek(
            recurringFixedThisWeek = recurring.count { it.isResolved && it.lastSeenAt >= weekStartMs },
            recurringBackThisWeek = recurring.count { !it.isResolved && it.remediationPasses == 0 && it.lastSeenAt >= weekStartMs },
            recurringOpen = recurring.count { !it.isResolved },
        )
    }

    fun milestones(skills: List<SkillMove>, fast: FastSpeechWeek, phrases: PhraseWeek, mistakes: MistakeWeek): List<Milestone> {
        val out = mutableListOf<Milestone>()
        tier(fast.perfectAtFullSpeed, intArrayOf(5, 15, 30))?.let { t ->
            out += Milestone(
                "fast_speech_$t",
                "Schnelle Sprache: $t Diktatversuche",
                "${fast.perfectAtFullSpeed} Diktatversuche diese Woche ohne Wortfehler, " +
                    "in Originaltempo oder schneller.",
            )
        }
        if (fast.lines >= 10 && fast.wordsUnderstoodPercent != null && fast.previousWeekPercent != null &&
            fast.wordsUnderstoodPercent - fast.previousWeekPercent >= 10
        ) {
            out += Milestone(
                "fast_speech_gain",
                "Mehr Wörter im Schnell-Diktat",
                "Schnell-Diktat: ${fast.wordsUnderstoodPercent} % der Wörter verstanden, letzte Woche ${fast.previousWeekPercent} % " +
                    "(${fast.lines} Versuche).",
            )
        }
        tier(phrases.newlyMastered, intArrayOf(1, 5, 15))?.let { t ->
            out += Milestone(
                "phrases_$t",
                if (t == 1) "Erste Wendung sitzt" else "$t Wendungen sitzen",
                "${phrases.newlyMastered} ${if (phrases.newlyMastered == 1) "Wendung" else "Wendungen"} diese Woche " +
                    "am dritten Tag selbst benutzt.",
            )
        }
        if (mistakes.recurringFixedThisWeek >= 1 && mistakes.shrinking) {
            out += Milestone(
                "mistakes_shrinking",
                "Fehler schrumpfen",
                "${mistakes.recurringFixedThisWeek} wiederkehrende ${if (mistakes.recurringFixedThisWeek == 1) "Fehler" else "Fehler"} " +
                    "behoben, ${mistakes.recurringBackThisWeek} zurückgekommen.",
            )
        }
        skills.filter { it.move == Move.UP }.forEach { s ->
            val before = s.before ?: return@forEach
            out += Milestone(
                "skill_up_${s.skill.id.lowercase()}",
                "${s.skill.labelDe}: messbar besser",
                "Schätzung ${before.mean.roundToInt()} → ${s.now.mean.roundToInt()} aus ${s.newObservations} neuen Ergebnissen, " +
                    "mehr als die Messunsicherheit.",
            )
            if (before.probabilityBelow(TARGET) >= 0.2 && s.now.probabilityBelow(TARGET) < 0.2) {
                out += Milestone(
                    "skill_mark_${s.skill.id.lowercase()}",
                    "${s.skill.labelDe}: über der Zielmarke",
                    "Mit über 80 % Sicherheit über der internen Marke ${TARGET.roundToInt()}. Keine Prüfungsnote.",
                )
            }
        }
        return out
    }

    private fun tier(value: Int, tiers: IntArray): Int? = tiers.lastOrNull { value >= it }

    /** One plain line per skill move, for the screen and the letter. */
    fun moveLineDe(s: SkillMove): String {
        val now = s.now.mean.roundToInt()
        val range = "${s.now.low.roundToInt()}–${s.now.high.roundToInt()}"
        return when (s.move) {
            Move.FIRST -> "Erste Messung: etwa $now (Spanne $range)."
            Move.UP -> "Gestiegen: ${s.before!!.mean.roundToInt()} → $now (Spanne $range)."
            Move.DOWN -> "Gesunken: ${s.before!!.mean.roundToInt()} → $now (Spanne $range). Das holen wir nach."
            Move.NOISE -> if (s.newObservations < MIN_NEW_OBSERVATIONS) {
                "Etwa $now (Spanne $range). Zu wenig neue Ergebnisse diese Woche für eine Aussage."
            } else {
                "Etwa $now (Spanne $range). Veränderung noch im Messrauschen."
            }
        }
    }
}
