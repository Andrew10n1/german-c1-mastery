package com.example.domain.engine

import com.example.domain.model.C1SkillDomain

/**
 * The connected daily session (owner spec 24 Nov 2026, MASTER-SPEC §7.8–7.14).
 *
 * A session is NOT a playlist of exercises. It is generated around one topic and one
 * authentic anchor, then runs one connected learning loop:
 * Discover → Input → Language → Listen → Produce → Refine → Retain.
 *
 * This is pure domain logic: it decides profile, phase budgets, and which skill to
 * emphasize. It has no Android/Compose dependencies so it can be unit tested.
 */

enum class SessionPhase(val id: String, val labelDe: String, val purposeDe: String) {
    DISCOVER("discover", "Entdecken", "Neugier wecken und Vorwissen aktivieren"),
    INPUT("input", "Lesen / Verstehen", "Authentisches Deutsch verstehen"),
    LANGUAGE("language", "Sprachgefühl", "Nutzbare Ausdrücke und Muster erwerben"),
    LISTEN("listen", "Hören", "Echtes gesprochenes Deutsch verstehen"),
    PRODUCE("produce", "Produzieren", "Sprache aktiv und selbstständig verwenden"),
    REFINE("verbessern", "Verbessern", "Fehler in Lernfortschritt verwandeln"),
    RETAIN("retain", "Behalten", "Abruf und künftige Wiederholung");

    companion object {
        val LOOP: List<SessionPhase> = entries
    }
}

enum class SessionProfile(val id: String, val labelDe: String) {
    BALANCED("balanced", "Ausgewogen"),
    READING("reading", "Lesefokus"),
    LISTENING("listening", "Hörfokus"),
    SPEAKING("speaking", "Sprechfokus"),
    WRITING("writing", "Schreibfokus"),
    SPRACHGEFUEHL("sprachgefuehl", "Sprachgefühl"),
    IMMERSION("immersion", "Real-Life Immersion");

    companion object {
        /** Light weekly rhythm (§7.12). Adaptive need always overrides it. */
        fun forWeekday(javaDay: Int): SessionProfile = when (javaDay) {
            java.util.Calendar.MONDAY -> SPRACHGEFUEHL
            java.util.Calendar.TUESDAY -> LISTENING
            java.util.Calendar.WEDNESDAY -> SPEAKING
            java.util.Calendar.THURSDAY -> READING // Beruf & Studium
            java.util.Calendar.FRIDAY -> WRITING
            java.util.Calendar.SATURDAY -> IMMERSION
            java.util.Calendar.SUNDAY -> BALANCED // Review & Adapt
            else -> BALANCED
        }

        fun fromId(id: String?): SessionProfile = entries.find { it.id == id } ?: BALANCED
    }
}

enum class SessionDuration(val minutes: Int) {
    QUICK_15(15), COMPACT_25(25), STANDARD_35(35), DEEP_45(45), IMMERSION_60(60);

    companion object {
        fun fromMinutes(minutes: Int): SessionDuration = entries.minByOrNull { kotlin.math.abs(it.minutes - minutes) } ?: STANDARD_35
    }
}

/** One phase of a generated session with its time budget and concrete objective. */
data class SessionPhasePlan(
    val phase: SessionPhase,
    val minutes: Int,
    val objectiveDe: String,
    val anchorRef: String? = null
)

/** Evidence used to weight the planner (§7.11). Scores are 0f..1f. */
data class PlannerInput(
    val duration: SessionDuration = SessionDuration.STANDARD_35,
    /** Exact requested minutes, which may fall between the named presets. */
    val targetMinutes: Int? = null,
    val weeklyProfile: SessionProfile = SessionProfile.BALANCED,
    val weaknessScores: Map<C1SkillDomain, Float> = emptyMap(),
    /** Number of recent observations backing each weakness. 1 = temporary dip, 2+ = recurring. */
    val weaknessEvidenceCounts: Map<C1SkillDomain, Int> = emptyMap(),
    val recentPerformanceScores: Map<C1SkillDomain, Float> = emptyMap(),
    val dueSrsRatio: Float = 0f,
    /** Known-vocabulary coverage 0..1 (VocabCoverage math). Shrinks the vocab block. */
    val vocabCoverage: Double = 0.0,
    /** Vocab-block share config parameter (owner decision 4 Dec 2026: not hard-coded). */
    val vocabBlockShare: Float = VocabBlockPolicy.DEFAULT_SHARE,
    val interestScores: Map<String, Float> = emptyMap(),
    /** Speaking practice minutes already done this week. null = unknown, no nudge. */
    val speakingMinutesThisWeek: Int? = null,
    /** Epoch day of the session date; drives the rotating daily wildcard slot. */
    val epochDay: Long = 0L
) {
    init {
        require(targetMinutes == null || targetMinutes in 1..60) {
            "Target session duration must be between 1 and 60 minutes."
        }
    }
}

/** The generated session blueprint. */
data class DailySessionBlueprint(
    val topic: String,
    val anchorId: String,
    val anchorType: String,
    val profile: SessionProfile,
    val duration: SessionDuration,
    val primarySkill: C1SkillDomain,
    val secondarySkill: C1SkillDomain,
    val phases: List<SessionPhasePlan>,
    val reviewItemIds: List<String>,
    val objectiveDe: String,
    /** One rotating wildcard slot per day (story, dictation, mini-game, reader deck). */
    val wildcard: SessionWildcard = SessionWildcard.STORY
) {
    val totalMinutes: Int get() = phases.sumOf { it.minutes }
}

object DailySessionPlanner {

    /** Weights from §7.11 (design defaults, tunable from outcomes). */
    private const val W_WEAKNESS = 0.30f
    private const val W_RECENT = 0.25f
    private const val W_SRS = 0.20f
    private const val W_WEEKLY = 0.15f
    private const val W_INTEREST = 0.10f

    /** Minimum weekly speaking dose (minutes). Below it, Sprechen gets a bounded nudge. */
    const val SPEAKING_WEEKLY_MIN_MINUTES = 30
    private const val W_SPEAKING_DOSE = 0.15f

    /** 0 when the dose is met or unknown, up to 1 when nothing was spoken yet this week. */
    fun speakingDoseDeficit(minutesThisWeek: Int?): Float {
        if (minutesThisWeek == null) return 0f
        val done = minutesThisWeek.coerceAtLeast(0)
        return ((SPEAKING_WEEKLY_MIN_MINUTES - done).coerceAtLeast(0).toFloat() / SPEAKING_WEEKLY_MIN_MINUTES)
    }

    /**
     * Declared topic interests are content preferences, not skill evidence.
     * They must rank eligible source/topic candidates, never bias the learner's
     * primary skill toward Reading or Listening merely because interests exist.
     * Kept as a compatibility seam until source selection consumes topic terms.
     */
    fun interestScoresFor(declaredTopics: Set<String>): Map<String, Float> = emptyMap()

    /** Standard 35-min budgets with a dedicated retrieval slot. */
    private val STANDARD_BUDGET = mapOf(
        SessionPhase.DISCOVER to 3,
        SessionPhase.INPUT to 7,
        SessionPhase.LANGUAGE to 5,
        SessionPhase.LISTEN to 6,
        SessionPhase.PRODUCE to 8,
        SessionPhase.REFINE to 3,
        SessionPhase.RETAIN to 3
    )

    /** 15-min compressed loop; every one of the seven learner actions remains present. */
    private val QUICK_BUDGET = mapOf(
        SessionPhase.DISCOVER to 1,
        SessionPhase.INPUT to 3,
        SessionPhase.LANGUAGE to 2,
        SessionPhase.LISTEN to 3,
        SessionPhase.PRODUCE to 3,
        SessionPhase.REFINE to 2,
        SessionPhase.RETAIN to 1
    )

    /** Profile reallocations for a 35-min session; each sums to 35. */
    private val PROFILE_BUDGETS: Map<SessionProfile, Map<SessionPhase, Int>> = mapOf(
        SessionProfile.BALANCED to STANDARD_BUDGET,
        SessionProfile.READING to mapOf(
            SessionPhase.DISCOVER to 3, SessionPhase.INPUT to 11, SessionPhase.LANGUAGE to 7,
            SessionPhase.LISTEN to 4, SessionPhase.PRODUCE to 5, SessionPhase.REFINE to 2, SessionPhase.RETAIN to 3
        ),
        SessionProfile.LISTENING to mapOf(
            SessionPhase.DISCOVER to 2, SessionPhase.INPUT to 5, SessionPhase.LANGUAGE to 4,
            SessionPhase.LISTEN to 11, SessionPhase.PRODUCE to 7, SessionPhase.REFINE to 3, SessionPhase.RETAIN to 3
        ),
        SessionProfile.SPEAKING to mapOf(
            SessionPhase.DISCOVER to 2, SessionPhase.INPUT to 5, SessionPhase.LANGUAGE to 4,
            SessionPhase.LISTEN to 5, SessionPhase.PRODUCE to 13, SessionPhase.REFINE to 3, SessionPhase.RETAIN to 3
        ),
        SessionProfile.WRITING to mapOf(
            SessionPhase.DISCOVER to 2, SessionPhase.INPUT to 6, SessionPhase.LANGUAGE to 5,
            SessionPhase.LISTEN to 4, SessionPhase.PRODUCE to 12, SessionPhase.REFINE to 3, SessionPhase.RETAIN to 3
        ),
        SessionProfile.SPRACHGEFUEHL to mapOf(
            SessionPhase.DISCOVER to 2, SessionPhase.INPUT to 5, SessionPhase.LANGUAGE to 9,
            SessionPhase.LISTEN to 5, SessionPhase.PRODUCE to 8, SessionPhase.REFINE to 3, SessionPhase.RETAIN to 3
        ),
        SessionProfile.IMMERSION to mapOf(
            SessionPhase.DISCOVER to 3, SessionPhase.INPUT to 8, SessionPhase.LANGUAGE to 4,
            SessionPhase.LISTEN to 9, SessionPhase.PRODUCE to 6, SessionPhase.REFINE to 2, SessionPhase.RETAIN to 3
        )
    )

    /**
     * Choose the dominant skill by weighted score. A weakness backed by only one recent
     * observation is treated as a temporary dip (§7.11 "do not overcorrect") — its weight is
     * halved so a single bad result cannot dominate the next sessions.
     */
    fun primarySkill(input: PlannerInput): C1SkillDomain {
        val skills = C1SkillDomain.entries
        val weeklySkill = weeklySkillFor(input.weeklyProfile)
        fun score(skill: C1SkillDomain): Float {
            val rawWeakness = input.weaknessScores[skill] ?: 0f
            val evidence = input.weaknessEvidenceCounts[skill] ?: 0
            val weakness = if (evidence >= 2) rawWeakness else rawWeakness * 0.5f
            val recent = input.recentPerformanceScores[skill] ?: 0f
            val srs = if (skill == C1SkillDomain.VOCABULARY) input.dueSrsRatio else 0f
            val weekly = if (skill == weeklySkill) 1f else 0f
            val interest = input.interestScores[skill.name] ?: 0f
            val dose = if (skill == C1SkillDomain.SPEAKING) speakingDoseDeficit(input.speakingMinutesThisWeek) * W_SPEAKING_DOSE else 0f
            return weakness * W_WEAKNESS + recent * W_RECENT + srs * W_SRS + weekly * W_WEEKLY + interest * W_INTEREST + dose
        }
        return skills.maxByOrNull { score(it) } ?: C1SkillDomain.READING
    }

    private fun weeklySkillFor(profile: SessionProfile): C1SkillDomain = when (profile) {
        SessionProfile.READING -> C1SkillDomain.READING
        SessionProfile.LISTENING -> C1SkillDomain.LISTENING
        SessionProfile.SPEAKING -> C1SkillDomain.SPEAKING
        SessionProfile.WRITING -> C1SkillDomain.WRITING
        SessionProfile.SPRACHGEFUEHL -> C1SkillDomain.GRAMMAR
        SessionProfile.IMMERSION -> C1SkillDomain.PRAGMATICS
        SessionProfile.BALANCED -> C1SkillDomain.READING
    }

    /** Profile chosen when adaptivity points to a skill: the profile that trains it hardest. */
    fun profileForSkill(skill: C1SkillDomain, fallback: SessionProfile): SessionProfile = when (skill) {
        C1SkillDomain.READING -> SessionProfile.READING
        C1SkillDomain.LISTENING -> SessionProfile.LISTENING
        C1SkillDomain.SPEAKING -> SessionProfile.SPEAKING
        C1SkillDomain.WRITING -> SessionProfile.WRITING
        C1SkillDomain.GRAMMAR, C1SkillDomain.VOCABULARY -> SessionProfile.SPRACHGEFUEHL
        C1SkillDomain.PRAGMATICS, C1SkillDomain.TRANSFER -> SessionProfile.IMMERSION
        else -> fallback
    }

    /** Phase minutes for a profile at a given duration, always summing to duration.minutes. */
    fun phaseBudgets(
        profile: SessionProfile,
        duration: SessionDuration,
        targetMinutes: Int = duration.minutes
    ): Map<SessionPhase, Int> {
        require(targetMinutes in 1..60) { "Target session duration must be between 1 and 60 minutes." }

        // Select the quick-session shape by the exact requested duration. The nearest
        // named preset is only a compatibility label and must not turn a 20-minute
        // session into a 15-minute quick loop.
        val source = if (targetMinutes <= SessionDuration.QUICK_15.minutes) {
            QUICK_BUDGET
        } else {
            PROFILE_BUDGETS[profile] ?: STANDARD_BUDGET
        }
        if (targetMinutes == SessionDuration.QUICK_15.minutes) return QUICK_BUDGET
        val sourceTotal = source.values.sum().coerceAtLeast(1)

        // Seven genuine phases need at least one minute each. Under seven minutes
        // the planner can only report the available partial allocation honestly.
        val minimumPerPhase = if (targetMinutes >= SessionPhase.LOOP.size) 1 else 0
        val distributable = targetMinutes - minimumPerPhase * SessionPhase.LOOP.size
        val exact = SessionPhase.LOOP.associateWith { phase ->
            source.getValueOrDefault(phase).toDouble() * distributable / sourceTotal
        }
        val scaled = exact.mapValues { (_, value) ->
            kotlin.math.floor(value).toInt() + minimumPerPhase
        }.toMutableMap()
        var remaining = targetMinutes - scaled.values.sum()
        val remainderOrder = SessionPhase.LOOP.sortedByDescending { exact.getValue(it) - kotlin.math.floor(exact.getValue(it)) }
        var index = 0
        while (remaining > 0) {
            val phase = remainderOrder[index % remainderOrder.size]
            scaled[phase] = scaled.getValue(phase) + 1
            remaining--
            index++
        }
        return scaled
    }

    private fun Map<SessionPhase, Int>.getValueOrDefault(phase: SessionPhase): Int = this[phase] ?: 0

    /**
     * Assemble the blueprint. `anchorId`/`anchorType` tie reading, listening and vocabulary
     * to one authentic topic so the session is one connected experience (§7.13).
     */
    /**
     * Phase minutes blending the adaptive emphasis with the weekly rhythm 60/40.
     * A recurring weakness still steers the session toward its skill profile, but
     * the weekday rhythm keeps a 40% share so sessions do not collapse into one
     * shape day after day (MASTER-SPEC §7.11 "do not overcorrect", variety guard).
     * 3 Dec 2026, Instinct.
     */
    fun blendedPhaseBudgets(
        adaptive: SessionProfile,
        weekly: SessionProfile,
        duration: SessionDuration,
        targetMinutes: Int = duration.minutes
    ): Map<SessionPhase, Int> {
        require(targetMinutes in 1..60) { "Target session duration must be between 1 and 60 minutes." }
        if (adaptive == weekly || targetMinutes <= SessionDuration.QUICK_15.minutes) {
            return phaseBudgets(adaptive, duration, targetMinutes)
        }
        val adaptiveSource = PROFILE_BUDGETS[adaptive] ?: STANDARD_BUDGET
        val weeklySource = PROFILE_BUDGETS[weekly] ?: STANDARD_BUDGET
        val blended = SessionPhase.LOOP.associateWith { phase ->
            ADAPTIVE_BLEND * (adaptiveSource[phase] ?: 0).toFloat() +
                (1f - ADAPTIVE_BLEND) * (weeklySource[phase] ?: 0).toFloat()
        }
        return distributeByLargestRemainder(blended, targetMinutes)
    }

    private const val ADAPTIVE_BLEND = 0.6f

    /** Largest-remainder distribution of Float phase weights onto targetMinutes; stable by weight. */
    private fun distributeByLargestRemainder(
        weights: Map<SessionPhase, Float>,
        targetMinutes: Int
    ): Map<SessionPhase, Int> {
        val totalWeight = weights.values.sum()
        if (totalWeight <= 0f) return emptyMap()
        val shares = weights.mapValues { (_, w) -> w / totalWeight * targetMinutes }
        val minutes = shares.mapValues { (_, share) -> share.toInt() }.toMutableMap()
        var remaining = targetMinutes - minutes.values.sum()
        while (remaining > 0) {
            val phase = shares.maxByOrNull { (p, share) ->
                (share - (minutes[p] ?: 0)) * 1_000_000f + share
            }?.key ?: break
            minutes[phase] = (minutes[phase] ?: 0) + 1
            remaining--
        }
        return minutes
    }

    fun build(
        topic: String,
        anchorId: String,
        anchorType: String,
        input: PlannerInput,
        reviewItemIds: List<String> = emptyList()
    ): DailySessionBlueprint {
        val primary = primarySkill(input)
        val secondary = C1SkillDomain.entries.filter { it != primary }
            .maxByOrNull { (input.recentPerformanceScores[it] ?: 0f) + (input.weaknessScores[it] ?: 0f) }
            ?: C1SkillDomain.VOCABULARY
        // The adaptive profile steers, the weekly rhythm keeps its share (60/40),
        // so a recurring weakness never turns every session into the same shape.
        val profile = if (input.weaknessScores.isNotEmpty()) profileForSkill(primary, input.weeklyProfile)
        else input.weeklyProfile
        val targetTotal = input.targetMinutes ?: input.duration.minutes
        val targetMin = targetTotal
        // Session variety (blend with the weekly profile) first, then the vocab block floor.
        val rawBudgets = if (profile != input.weeklyProfile) {
            blendedPhaseBudgets(profile, input.weeklyProfile, input.duration, targetMin)
        } else {
            phaseBudgets(profile, input.duration, targetMin)
        }
        // Frequency-first vocab block (owner-approved, 4 Dec 2026, Instinct): ~25%
        // of session time as a config parameter, shrinking with vocab coverage,
        // never below the speaking minimum (the SPEAKING profile's PRODUCE budget).
        val speakingProduceMinimum = phaseBudgets(
            SessionProfile.SPEAKING, input.duration, targetTotal
        )[SessionPhase.PRODUCE] ?: 0
        val budgets = VocabBlockPolicy.enforceLanguageFloor(
            budgets = rawBudgets,
            coverage = input.vocabCoverage,
            baseShare = input.vocabBlockShare,
            speakingProduceMinimum = speakingProduceMinimum
        )
        val hasAuthenticAnchor = anchorType != "UnanchoredSession" && anchorId.isNotBlank()
        val phases = SessionPhase.LOOP.map { phase ->
            SessionPhasePlan(
                phase = phase,
                minutes = budgets[phase] ?: 0,
                objectiveDe = objectiveFor(phase, topic, hasAuthenticAnchor),
                anchorRef = if (hasAuthenticAnchor && phase in setOf(SessionPhase.INPUT, SessionPhase.LISTEN, SessionPhase.LANGUAGE)) anchorId else null
            )
        }
        return DailySessionBlueprint(
            topic = topic,
            anchorId = anchorId,
            anchorType = anchorType,
            profile = profile,
            duration = input.duration,
            primarySkill = primary,
            secondarySkill = secondary,
            phases = phases,
            reviewItemIds = reviewItemIds,
            wildcard = SessionVarietyLog.wildcardForDay(input.epochDay),
            objectiveDe = if (hasAuthenticAnchor) {
                "Verstehe „$topic“ aus einer authentischen Quelle und verwende die neuen Ausdrücke aktiv."
            } else {
                "Arbeite mit verfügbaren C1-Materialien zu „$topic“ und verwende neue Ausdrücke aktiv."
            }
        )
    }

    private fun objectiveFor(phase: SessionPhase, topic: String, hasAuthenticAnchor: Boolean): String = when (phase) {
        SessionPhase.DISCOVER -> "Neugier auf „$topic“ wecken und Vorwissen aktivieren."
        SessionPhase.INPUT -> if (hasAuthenticAnchor) "Einen authentischen Text zu „$topic“ verstehen." else "Verfügbares C1-Material zu „$topic“ verstehen."
        SessionPhase.LANGUAGE -> if (hasAuthenticAnchor) "3–5 wertvolle Ausdrücke aus der Quelle aktiv aufnehmen." else "3–5 wertvolle Ausdrücke aus dem verfügbaren Material aktiv aufnehmen."
        SessionPhase.LISTEN -> if (hasAuthenticAnchor) "Echtes gesprochenes Deutsch zum gleichen Thema verstehen." else "Verfügbare Hörmaterialien gezielt verstehen."
        SessionPhase.PRODUCE -> "Eigene Meinung zu „$topic“ mit heute gelernten Ausdrücken formulieren."
        SessionPhase.REFINE -> "Zwei bis drei wertvolle Verbesserungen in eine neue Fassung übernehmen."
        SessionPhase.RETAIN -> "Ausdrücke und Muster aus dem Gedächtnis abrufen."
    }
}
