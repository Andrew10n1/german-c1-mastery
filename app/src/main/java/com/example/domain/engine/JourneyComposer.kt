package com.example.domain.engine

/**
 * Anchor-first journey composition (§7.9 activity layouts, traceability 26 Nov 2026).
 *
 * [DailySessionPlanner] allocates minutes per phase; this composer turns the budget
 * into an actual activity configuration: ONE anchor drives the whole journey and each
 * phase of the Discover→Input→Language→Listen→Produce→Refine→Retain loop receives the
 * concrete activities that can actually be played. Three contracts:
 *
 * 1. Content dependencies — a phase's activities presuppose an earlier phase's
 *    output: LANGUAGE extraction needs INPUT (nothing to extract without meaningful
 *    input), PRODUCE needs INPUT (output is about the anchor's content), REFINE needs
 *    PRODUCE (correction reforms that output) and RETAIN needs LANGUAGE (the extracted
 *    language is what is retrieved without looking at previous answers). A phase whose
 *    prerequisites have no selected activity is left empty instead of being faked.
 * 2. Duration is calculated from the selected activity configuration — the sum of the
 *    effective minutes of the activities that survived — never copied from the phase
 *    allocation. Depth adapts to the session length: short sessions pick COMPACT
 *    variants, long sessions pick DEEP ones (variants only exist where the content
 *    actually declares them; otherwise the activity keeps its base minutes).
 * 3. Honest underfill — when playable material does not cover the requested duration,
 *    the journey reports a shorter actual duration (underfilled + shortfallMinutes)
 *    instead of pretending a 35-minute session contains 35 minutes of learning.
 */
enum class JourneyDepth { COMPACT, STANDARD, DEEP }

/** One playable activity option a phase can be composed from. */
data class JourneyActivity(
    val id: String,
    val phase: SessionPhase,
    val baseMinutes: Int,
    /** True when the activity is derived from the journey's single anchor. */
    val anchorLinked: Boolean = false,
    /** Declared depth variants; a missing depth falls back to [baseMinutes]. */
    val depthMinutes: Map<JourneyDepth, Int> = emptyMap(),
    /** Higher wins when several activities could fill the same phase. */
    val priority: Int = 0
) {
    fun minutesAt(depth: JourneyDepth): Int = depthMinutes[depth] ?: baseMinutes
}

/** One composed phase of the journey with the activities actually selected for it. */
data class ComposedPhase(
    val phase: SessionPhase,
    val budgetMinutes: Int,
    val activities: List<JourneyActivity>
) {
    val minutes: Int get() = activities.sumOf { it.baseMinutes }
    val covered: Boolean get() = activities.isNotEmpty()
}

/** The composed journey: actual activities, actual duration, honest shortfall. */
data class ComposedJourney(
    val anchorId: String,
    val requestedMinutes: Int,
    val phases: List<ComposedPhase>
) {
    val actualMinutes: Int get() = phases.sumOf { it.minutes }
    val underfilled: Boolean get() = actualMinutes < requestedMinutes
    val shortfallMinutes: Int get() = (requestedMinutes - actualMinutes).coerceAtLeast(0)
    val coveredPhases: List<SessionPhase> get() = phases.filter { it.covered }.map { it.phase }
    fun activitiesOf(phase: SessionPhase): List<JourneyActivity> =
        phases.firstOrNull { it.phase == phase }?.activities ?: emptyList()
}

object JourneyComposer {

    /**
     * The content dependencies of each phase onto earlier phases of the loop; a phase
     * is composed only when AT LEAST ONE of its prerequisite phases has selected
     * activities. Phases without an entry (DISCOVER, INPUT, LISTEN) are self-contained.
     * This is the strict journey map: extraction and production presuppose today's
     * meaningful input, correction presupposes the produced output it reforms.
     * [OPTIMIZER_DEPENDENCIES] relaxes it for the optimizer's mixed queue.
     */
    val PHASE_DEPENDENCIES: Map<SessionPhase, List<SessionPhase>> = mapOf(
        SessionPhase.LANGUAGE to listOf(SessionPhase.INPUT),
        SessionPhase.PRODUCE to listOf(SessionPhase.INPUT),
        SessionPhase.REFINE to listOf(SessionPhase.PRODUCE),
        SessionPhase.RETAIN to listOf(SessionPhase.LANGUAGE)
    )

    /**
     * Dependency map for the optimizer's mixed queue: its LANGUAGE, PRODUCE and
     * RETAIN beat types (SRS vocab bursts, writing prompts, adaptive probe bursts)
     * are self-contained — they carry their own material instead of extracting from
     * a same-session input beat (the probe bursts draw on stored learner evidence,
     * which even a 5-minute stint has). Its REFINE stage (live tactical transfer)
     * applies material met in any comprehension phase (input reading, listening
     * scene or discovery immersion), not a same-session produce beat.
     */
    val OPTIMIZER_DEPENDENCIES: Map<SessionPhase, List<SessionPhase>> = mapOf(
        SessionPhase.REFINE to listOf(
            SessionPhase.INPUT, SessionPhase.LISTEN, SessionPhase.DISCOVER
        )
    )

    /**
     * A phase may proceed when any one of its listed prerequisites is covered.
     * Multiple entries represent alternative source/context phases, not an
     * AND-requirement. Keep this rule shared with optimizer backfill.
     */
    internal fun dependenciesSatisfied(
        phase: SessionPhase,
        coveredPhases: Set<SessionPhase>,
        dependencies: Map<SessionPhase, List<SessionPhase>>
    ): Boolean {
        val required = dependencies[phase].orEmpty()
        return required.isEmpty() || required.any { it in coveredPhases }
    }

    fun depthFor(duration: SessionDuration): JourneyDepth = when (duration) {
        SessionDuration.QUICK_15, SessionDuration.COMPACT_25 -> JourneyDepth.COMPACT
        SessionDuration.STANDARD_35 -> JourneyDepth.STANDARD
        SessionDuration.DEEP_45, SessionDuration.IMMERSION_60 -> JourneyDepth.DEEP
    }

    /**
     * Composes the journey phase by phase in loop order. Within a phase the anchor-
     * linked, then highest-priority activities are selected (stable: ties keep the
     * caller's ranking order); the first
     * activity always represents the phase (as with [StintSequenceOptimizer.applyPhaseBudgets]),
     * every following activity must fit inside the phase's budget entirely. A phase whose
     * dependency has no selected activity is left uncovered — an honest gap, not filler.
     */
    fun compose(
        anchorId: String,
        requestedMinutes: Int,
        budgets: Map<SessionPhase, Int>,
        candidates: List<JourneyActivity>,
        depth: JourneyDepth = JourneyDepth.STANDARD,
        dependencies: Map<SessionPhase, List<SessionPhase>> = PHASE_DEPENDENCIES
    ): ComposedJourney {
        val composed = mutableListOf<ComposedPhase>()
        for (phase in SessionPhase.LOOP) {
            val coveredPhases = composed.filter { it.covered }.map { it.phase }.toSet()
            val dependenciesMet = dependenciesSatisfied(phase, coveredPhases, dependencies)
            val activities = if (dependenciesMet) {
                selectPhaseActivities(
                    pool = candidates.filter { it.phase == phase },
                    budget = budgets[phase] ?: 0,
                    depth = depth
                )
            } else {
                emptyList()
            }
            // Bake the depth-resolved minutes into the phase's activities so the
            // journey's duration is the actual configuration at the chosen depth.
            val resolved = activities.map {
                if (it.depthMinutes.isEmpty()) it else it.copy(baseMinutes = it.minutesAt(depth))
            }
            composed += ComposedPhase(phase, budgets[phase] ?: 0, resolved)
        }
        return ComposedJourney(anchorId, requestedMinutes, composed)
    }

    private fun selectPhaseActivities(
        pool: List<JourneyActivity>,
        budget: Int,
        depth: JourneyDepth
    ): List<JourneyActivity> {
        val ranked = pool.sortedWith(
            compareByDescending<JourneyActivity> { it.anchorLinked }
                .thenByDescending { it.priority }
        ) // stable sort: ties keep the caller's ranking order (e.g. EVPM)
        val selected = mutableListOf<JourneyActivity>()
        var used = 0
        for (activity in ranked) {
            val minutes = activity.minutesAt(depth)
            if (selected.isEmpty()) {
                selected += activity
                used += minutes
            } else if (used + minutes <= budget) {
                selected += activity
                used += minutes
            }
        }
        return selected
    }
}
