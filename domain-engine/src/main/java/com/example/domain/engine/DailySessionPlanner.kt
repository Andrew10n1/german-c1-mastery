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
    /** Genuinely due review cards (count behind [dueSrsRatio]); only used to word the explanation. */
    val dueSrsCount: Int = 0,
    val interestScores: Map<String, Float> = emptyMap(),
    /** Primary-skill score weights; defaults to the §7.11 design values, replaced by [PlannerWeightTuner] output. */
    val weights: PlannerWeights = PlannerWeights.DEFAULT,
    /** Stated focus skills still below target ([LearnerFocus.active]); with a focus primary the fluency budget applies. */
    val fluencyFocus: Set<C1SkillDomain> = emptySet()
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
    /** Structured evidence behind this plan (pure data; the UI only renders [PlanReason.textDe]). */
    val reasons: List<PlanReason> = emptyList()
) {
    val totalMinutes: Int get() = phases.sumOf { it.minutes }
}

/** Which piece of existing planner evidence a [PlanReason] reports. */
enum class PlanReasonKind { WEAKNESS, RECENT_PERFORMANCE, DUE_REVIEWS, WEEKLY_RHYTHM, PHASE_BUDGET, HOERBUCH, LEARNER_FOCUS }

/**
 * One reason for today's plan. [textDe] is a templated German sentence filled only with numbers the
 * planner really used (weakness score, observation count, due cards, phase minutes); nothing is invented.
 * [phase] is the loop phase the reason belongs to, or null for a whole-session reason.
 */
data class PlanReason(
    val kind: PlanReasonKind,
    val phase: SessionPhase?,
    val skill: C1SkillDomain?,
    val textDe: String,
    /** The concrete numbers inside [textDe], for tests and any future UI. */
    val numbers: List<Int> = emptyList()
)

/** A Hörbuch clip stint offered on top of the session (reuses the existing Hörbuch route). */
data class HoerbuchStint(val minutes: Int, val daysSinceLast: Int?, val textDe: String)

/** Real-voice shadowing offered on a speaking day (12 Dec 2026): sentences of human Hörbuch recordings to repeat. */
data class ShadowingStint(val minutes: Int, val textDe: String)

/** Everyday-speech drill offered on a speaking day (12 Dec 2026): natural phrasing for work, football and daily life. */
data class AlltagStint(val minutes: Int, val dueCount: Int?, val textDe: String)

object DailySessionPlanner {

    /** Days without opening the Hörbuch after which a listening-focus day adds a Hörbuch stint. */
    const val HOERBUCH_GAP_DAYS = 3
    private const val HOERBUCH_MAX_MINUTES = 5
    private const val HOERBUCH_MIN_MINUTES = 3
    private const val SHADOW_MIN_MINUTES = 2
    private const val SHADOW_MAX_MINUTES = 5
    private const val ALLTAG_MIN_MINUTES = 3
    private const val ALLTAG_MAX_MINUTES = 8

    /** The loop phase that trains a skill most directly. */
    fun phaseForSkill(skill: C1SkillDomain): SessionPhase = when (skill) {
        C1SkillDomain.READING -> SessionPhase.INPUT
        C1SkillDomain.LISTENING -> SessionPhase.LISTEN
        C1SkillDomain.SPEAKING, C1SkillDomain.WRITING -> SessionPhase.PRODUCE
        C1SkillDomain.GRAMMAR, C1SkillDomain.VOCABULARY -> SessionPhase.LANGUAGE
        else -> SessionPhase.INPUT
    }

    private fun pct(v: Float): Int = (v.coerceIn(0f, 1f) * 100f).toInt()

    /**
     * Why this plan, per phase, from the SAME evidence [primarySkill] scored. Skills are listed by their actual
     * score contribution to the primary skill; declared interests are deliberately absent (they pick content,
     * not skill, see [interestScoresFor]). Pure and deterministic.
     */
    fun explain(
        input: PlannerInput,
        primary: C1SkillDomain,
        profile: SessionProfile,
        budgets: Map<SessionPhase, Int>
    ): List<PlanReason> {
        val out = mutableListOf<PlanReason>()
        val weeklySkill = weeklySkillFor(input.weeklyProfile)
        val phase = phaseForSkill(primary)
        val rawWeakness = input.weaknessScores[primary] ?: 0f
        val evidence = input.weaknessEvidenceCounts[primary] ?: 0
        val recent = input.recentPerformanceScores[primary] ?: 0f
        data class Part(val value: Float, val reason: PlanReason)
        val parts = mutableListOf<Part>()
        if (rawWeakness > 0f) {
            val effective = if (evidence >= 2) rawWeakness else rawWeakness * 0.5f
            val text = if (evidence >= 2) {
                "${primary.labelDe} ist dein schwächster Bereich: Schwächewert ${pct(rawWeakness)} % aus $evidence Beobachtungen."
            } else {
                "${primary.labelDe}: Schwächewert ${pct(rawWeakness)} %, aber erst $evidence Beobachtung – zählt nur halb."
            }
            parts += Part(effective * input.weights.weakness, PlanReason(PlanReasonKind.WEAKNESS, phase, primary, text, listOf(pct(rawWeakness), evidence)))
        }
        if (recent > 0f) {
            parts += Part(
                recent * input.weights.recent,
                PlanReason(PlanReasonKind.RECENT_PERFORMANCE, phase, primary,
                    "${primary.labelDe}: jüngste Messung liegt ${pct(recent)} % unter dem Zielwert.", listOf(pct(recent)))
            )
        }
        if (primary == weeklySkill) {
            parts += Part(
                input.weights.weekly,
                PlanReason(PlanReasonKind.WEEKLY_RHYTHM, phase, primary, "Wochenrhythmus: heute ist ${input.weeklyProfile.labelDe}-Tag.")
            )
        }
        out += parts.sortedByDescending { it.value }.map { it.reason }
        if (input.dueSrsCount > 0) {
            out += PlanReason(
                PlanReasonKind.DUE_REVIEWS, SessionPhase.RETAIN, C1SkillDomain.VOCABULARY,
                "${input.dueSrsCount} Karten sind fällig und kommen in „Behalten“ dran.", listOf(input.dueSrsCount)
            )
        }
        val total = budgets.values.sum()
        val minutes = budgets[phase] ?: 0
        if (minutes > 0 && total > 0) {
            out += PlanReason(
                PlanReasonKind.PHASE_BUDGET, phase, primary,
                "${phase.labelDe} bekommt $minutes von $total Min (${profile.labelDe}).", listOf(minutes, total)
            )
        }
        return out
    }

    /**
     * Hörbuch day variant: on a listening-focus day, when no Hörbuch clip was opened for [HOERBUCH_GAP_DAYS]+
     * days (or never), offer a short Hörbuch clip stint sized from the Listen phase budget. [daysSinceLast] is
     * null when the learner never opened the Hörbuch. Returns null otherwise (no filler).
     */
    fun hoerbuchStint(
        profile: SessionProfile,
        primary: C1SkillDomain,
        listenMinutes: Int,
        daysSinceLast: Int?,
        available: Boolean = true
    ): HoerbuchStint? {
        if (!available) return null
        if (profile != SessionProfile.LISTENING && primary != C1SkillDomain.LISTENING) return null
        if (daysSinceLast != null && daysSinceLast < HOERBUCH_GAP_DAYS) return null
        if (listenMinutes < HOERBUCH_MIN_MINUTES) return null
        val minutes = listenMinutes.coerceAtMost(HOERBUCH_MAX_MINUTES)
        val text = if (daysSinceLast == null) {
            "Hörfokus und noch kein Hörbuch geöffnet: $minutes Min Hörbuch-Clip (echte Sprecherstimme)."
        } else {
            "Hörfokus und das Hörbuch war zuletzt vor $daysSinceLast Tagen offen: $minutes Min Hörbuch-Clip."
        }
        return HoerbuchStint(minutes, daysSinceLast, text)
    }


    /**
     * Speaking-day variant (12 Dec 2026, engine wave 2): when speaking leads today (weekly profile or the measured primary
     * skill), offer a short real-voice shadowing round from the Produce budget, so the model speech is a human recording
     * rather than a drafted prompt. Up to half the Produce minutes, [SHADOW_MIN_MINUTES]..[SHADOW_MAX_MINUTES]; null
     * otherwise (no filler).
     */
    fun shadowingStint(
        profile: SessionProfile,
        primary: C1SkillDomain,
        produceMinutes: Int,
        available: Boolean = true
    ): ShadowingStint? {
        if (!available) return null
        if (profile != SessionProfile.SPEAKING && primary != C1SkillDomain.SPEAKING) return null
        val minutes = (produceMinutes / 2).coerceAtMost(SHADOW_MAX_MINUTES)
        if (minutes < SHADOW_MIN_MINUTES) return null
        return ShadowingStint(minutes, "Sprechfokus: $minutes Min Nachsprechen mit echter Sprecherstimme (Hörbuch-Sätze).")
    }

    /**
     * Speaking-day everyday-speech drill (12 Dec 2026, owner's top priority: sound natural at work, on the football
     * pitch and in daily life). Same trigger as [shadowingStint]; takes the Produce minutes the shadowing round leaves,
     * [ALLTAG_MIN_MINUTES]..[ALLTAG_MAX_MINUTES]. [dueCount] is the drill's own due phrases when the caller knows it.
     * Null when the drill is not available or there is no room (no filler).
     */
    fun alltagStint(
        profile: SessionProfile,
        primary: C1SkillDomain,
        produceMinutes: Int,
        shadowMinutes: Int = 0,
        dueCount: Int? = null,
        available: Boolean = true
    ): AlltagStint? {
        if (!available) return null
        if (profile != SessionProfile.SPEAKING && primary != C1SkillDomain.SPEAKING) return null
        val minutes = (produceMinutes - shadowMinutes).coerceAtMost(ALLTAG_MAX_MINUTES)
        if (minutes < ALLTAG_MIN_MINUTES) return null
        val due = dueCount?.takeIf { it > 0 }?.let { if (it == 1) " (1 Wendung fällig)" else " ($it Wendungen fällig)" } ?: ""
        return AlltagStint(minutes, dueCount, "Alltagsdeutsch: $minutes Min natürlich sagen, was du bei der Arbeit, im Training und im Alltag brauchst$due.")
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
        val features = skillFeatures(input)
        return C1SkillDomain.entries.maxByOrNull { features.getValue(it).score(input.weights) } ?: C1SkillDomain.READING
    }

    /**
     * The four score inputs per skill, exactly as [primarySkill] sees them (weakness already halved when backed by
     * a single observation). This is what the closed-loop tuner logs, so tuning replays the real decision.
     */
    fun skillFeatures(input: PlannerInput): Map<C1SkillDomain, SkillFeatures> {
        val weeklySkill = weeklySkillFor(input.weeklyProfile)
        return C1SkillDomain.entries.associateWith { skill ->
            val rawWeakness = input.weaknessScores[skill] ?: 0f
            val evidence = input.weaknessEvidenceCounts[skill] ?: 0
            SkillFeatures(
                weakness = if (evidence >= 2) rawWeakness else rawWeakness * 0.5f,
                recent = input.recentPerformanceScores[skill] ?: 0f,
                srs = if (skill == C1SkillDomain.VOCABULARY) input.dueSrsRatio else 0f,
                weekly = if (skill == weeklySkill) 1f else 0f
            )
        }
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
     * Fluency focus (12 Dec 2026, [LearnerFocus]): about 80 % Hören + Produzieren, every other phase keeps at least one
     * minute and Behalten keeps its share so due reviews do not decay. Same scaling as [phaseBudgets].
     */
    val FLUENCY_BUDGET: Map<SessionPhase, Int> = mapOf(
        SessionPhase.DISCOVER to 1, SessionPhase.INPUT to 1, SessionPhase.LANGUAGE to 2,
        SessionPhase.LISTEN to 13, SessionPhase.PRODUCE to 15, SessionPhase.REFINE to 1, SessionPhase.RETAIN to 2
    )

    fun fluencyBudgets(targetMinutes: Int): Map<SessionPhase, Int> {
        require(targetMinutes in 1..60) { "Target session duration must be between 1 and 60 minutes." }
        val source = FLUENCY_BUDGET
        val sourceTotal = source.values.sum()
        val minimumPerPhase = if (targetMinutes >= SessionPhase.LOOP.size) 1 else 0
        val distributable = targetMinutes - minimumPerPhase * SessionPhase.LOOP.size
        // The minute floors already cover the small phases, so only Hören/Produzieren/Behalten/Sprachgefühl share the rest.
        val exact = SessionPhase.LOOP.associateWith { phase ->
            (source.getValueOrDefault(phase) - minimumPerPhase).coerceAtLeast(0).toDouble() * distributable /
                (sourceTotal - minimumPerPhase * SessionPhase.LOOP.size).coerceAtLeast(1)
        }
        val scaled = exact.mapValues { (_, v) -> kotlin.math.floor(v).toInt() + minimumPerPhase }.toMutableMap()
        var remaining = targetMinutes - scaled.values.sum()
        val order = SessionPhase.LOOP.sortedByDescending { exact.getValue(it) - kotlin.math.floor(exact.getValue(it)) }
        var i = 0
        while (remaining > 0) { val ph = order[i % order.size]; scaled[ph] = scaled.getValue(ph) + 1; remaining--; i++ }
        return scaled
    }

    private fun fluencyReason(budgets: Map<SessionPhase, Int>, primary: C1SkillDomain): PlanReason {
        val focus = (budgets[SessionPhase.LISTEN] ?: 0) + (budgets[SessionPhase.PRODUCE] ?: 0)
        val total = budgets.values.sum().coerceAtLeast(1)
        return PlanReason(
            PlanReasonKind.LEARNER_FOCUS, null, primary,
            "Dein Schwerpunkt: flüssig sprechen und schnelles Alltagsdeutsch verstehen. $focus von $total Min gehen an Hören und Sprechen, bis deine Messwerte dort das Ziel erreichen.",
            listOf(focus, total)
        )
    }

    /**
     * Assemble the blueprint. `anchorId`/`anchorType` tie reading, listening and vocabulary
     * to one authentic topic so the session is one connected experience (§7.13).
     */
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
        // Adaptive need overrides the weekly rhythm; otherwise keep the planned profile.
        val profile = if (input.weaknessScores.isNotEmpty()) profileForSkill(primary, input.weeklyProfile)
        else input.weeklyProfile
        val fluency = primary in input.fluencyFocus
        val budgets = if (fluency) fluencyBudgets(input.targetMinutes ?: input.duration.minutes)
        else phaseBudgets(profile, input.duration, input.targetMinutes ?: input.duration.minutes)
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
            reasons = (if (fluency) listOf(fluencyReason(budgets, primary)) else emptyList()) +
                explain(input, primary, profile, budgets),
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
