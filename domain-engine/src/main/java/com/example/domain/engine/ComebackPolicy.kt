package com.example.domain.engine

import kotlin.math.ceil

/**
 * Comeback mode for returners after a break (4 Dec 2026, Instinct).
 *
 * Approved spec (learning lane chunk 34 + SHSVL backlog study, model-only
 * evidence):
 *  1. Re-engagement nudges around day 3 and day 7 of silence; calm du-form,
 *     no guilt or streak-shame wording. (Copy lives in LearningReminderWorker;
 *     this policy only picks the tier.)
 *  2. One-tap 2-week catch-up plan ([catchUpPlan]).
 *  3. Placement re-check only when the break exceeded ~4 weeks.
 *  4. Relearning review queue for 4 weeks, old items before new, capped so
 *     there is no backlog wall ([relearningQueue]).
 *  5. Absence up to the relearn switch: recall floor 0.7 in review ordering
 *     ([orderForComeback]) and no new cards for the first 3 days back.
 *  6. Longer absence: flashcard-style relearn pass of the deck instead of new
 *     introductions. The switch (default 21 days) is interpolated between the
 *     14- and 30-day sim cells and was NOT directly tested; keep it a config
 *     parameter ([Config.relearnSwitchDays]).
 *
 * Pure functions only; persistence and UI wire in elsewhere. The recall-floor
 * ordering intentionally mirrors VocabSrsSlice's NEARLY_LOST_FIRST arm (the
 * model's winning arm, also used on feat/fsrs-scheduler). Integration note:
 * once both branches land, the fsrs-scheduler short-session floor and this
 * comeback ordering share the same rank formula and should be unified.
 */
object ComebackPolicy {

    const val DEFAULT_RELEARN_SWITCH_DAYS = 21
    const val DEFAULT_PLACEMENT_RECHECK_DAYS = 28
    const val DEFAULT_NO_NEW_CARDS_DAYS = 3
    const val DEFAULT_RELEARNING_WEEKS = 4
    const val DEFAULT_CATCH_UP_DAYS = 14
    const val DEFAULT_RECALL_FLOOR = 0.70f
    const val DAY_3_NUDGE_FROM = 3L
    const val DAY_7_NUDGE_FROM = 7L

    /** Gap shorter than this is a normal rest, not a break. */
    const val MIN_BREAK_DAYS = 3L

    /** Lookback cap for gap detection so ancient history can't loop forever. */
    private const val MAX_LOOKBACK_DAYS = 400L

    data class Config(
        /** Absence up to this many days gets the short comeback treatment;
         *  longer gets the relearn pass. Interpolated, model-untested. */
        val relearnSwitchDays: Int = DEFAULT_RELEARN_SWITCH_DAYS,
        /** Break longer than this suggests a placement re-check (~4 weeks). */
        val placementRecheckDays: Int = DEFAULT_PLACEMENT_RECHECK_DAYS,
        /** No new flashcard introductions for this many days after a return. */
        val noNewCardsAfterReturnDays: Int = DEFAULT_NO_NEW_CARDS_DAYS,
        /** Relearning queue window; also how long a relearn pass blocks new
         *  flashcard introductions. */
        val relearningWeeks: Int = DEFAULT_RELEARNING_WEEKS,
        /** Length of the one-tap catch-up plan. */
        val catchUpDays: Int = DEFAULT_CATCH_UP_DAYS,
        /** Recall floor for comeback review ordering. */
        val recallFloor: Float = DEFAULT_RECALL_FLOOR
    )

    enum class ReminderTier { NORMAL, DAY_3, DAY_7 }

    enum class ReturnStage { NONE, COMEBACK, RELEARN }

    data class ComebackState(
        /** Days since the last activity (0 when active today). */
        val absenceDays: Long,
        /** Days since the first active day after the most recent break
         *  (0 while still absent or when there is no qualifying break). */
        val daysSinceReturn: Long,
        val stage: ReturnStage,
        val reminderTier: ReminderTier,
        val newCardsAllowed: Boolean,
        val placementRecheckSuggested: Boolean
    )

    data class CatchUpPlan(
        val days: Int,
        val perDay: Int,
        val covered: Int,
        /** Backlog items the 2-week plan cannot cover (the cap working as
         *  intended: no backlog wall). */
        val deferred: Int
    )

    data class RelearningPlan<T>(
        /** Daily queues, oldest items first, one list per day. */
        val days: List<List<T>>,
        /** Items beyond the relearning window; intentionally not scheduled. */
        val deferredCount: Int
    )

    fun reminderTierFor(absenceDays: Long): ReminderTier = when {
        absenceDays >= DAY_7_NUDGE_FROM -> ReminderTier.DAY_7
        absenceDays >= DAY_3_NUDGE_FROM -> ReminderTier.DAY_3
        else -> ReminderTier.NORMAL
    }

    /**
     * Tier for a once-a-day reminder: the day-3 and day-7 nudges fire on
     * exactly those days of silence (not every day after), so a returner is
     * never nagged. Other days keep the normal reminder.
     */
    fun nudgeTierOnDay(absenceDays: Long): ReminderTier = when (absenceDays) {
        DAY_7_NUDGE_FROM -> ReminderTier.DAY_7
        DAY_3_NUDGE_FROM -> ReminderTier.DAY_3
        else -> ReminderTier.NORMAL
    }

    /** Calm du-form copy (title, body) for a nudge tier; null for NORMAL. */
    fun nudgeCopy(tier: ReminderTier): Pair<String, String>? = when (tier) {
        ReminderTier.DAY_3 -> "Ä · Schön, wenn du wieder reinschaust" to
            "Ein paar Minuten reichen. Deine Wörter warten in Ruhe auf dich."
        ReminderTier.DAY_7 -> "Ä · Dein Platz ist noch da" to
            "Wenn du magst, starten wir klein: ein kurzer Einstieg, ohne Rückstand."
        ReminderTier.NORMAL -> null
    }

    fun stageFor(breakDays: Long, config: Config = Config()): ReturnStage = when {
        breakDays < MIN_BREAK_DAYS -> ReturnStage.NONE
        breakDays <= config.relearnSwitchDays -> ReturnStage.COMEBACK
        else -> ReturnStage.RELEARN
    }

    fun catchUpPlan(
        backlogCount: Int,
        dailyCap: Int,
        config: Config = Config()
    ): CatchUpPlan {
        if (backlogCount <= 0 || dailyCap <= 0) {
            return CatchUpPlan(config.catchUpDays, 0, 0, maxOf(0, backlogCount))
        }
        val spread = ceil(backlogCount.toDouble() / config.catchUpDays).toInt()
        val perDay = minOf(dailyCap, maxOf(1, spread))
        val covered = minOf(backlogCount, perDay * config.catchUpDays)
        return CatchUpPlan(config.catchUpDays, perDay, covered, backlogCount - covered)
    }

    /** Whether the one-tap catch-up entry should be offered: after a break, for two weeks. */
    fun catchUpOffered(state: ComebackState, config: Config = Config()): Boolean =
        state.stage != ReturnStage.NONE &&
            (state.absenceDays > 0 || state.daysSinceReturn < config.catchUpDays)

    /** Cards per catch-up session: the plan's daily share, never below 5 while anything is due. */
    fun catchUpSessionSize(dueCount: Int, dailyCap: Int = 20, config: Config = Config()): Int {
        if (dueCount <= 0) return 0
        return catchUpPlan(dueCount, dailyCap, config).perDay.coerceAtLeast(minOf(5, dueCount))
    }

    /**
     * Old-before-new, capped per day and in total: at most
     * relearningWeeks * 7 daily lists. Items that do not fit are deferred
     * ([RelearningPlan.deferredCount]) instead of piling into a backlog wall.
     */
    fun <T> relearningQueue(
        items: List<T>,
        ageDaysOf: (T) -> Long,
        dailyCap: Int,
        config: Config = Config()
    ): RelearningPlan<T> {
        val sorted = items.sortedByDescending(ageDaysOf)
        val capacityDays = config.relearningWeeks * 7
        val cap = if (dailyCap <= 0) 1 else dailyCap
        val scheduled = sorted.take(capacityDays * cap)
        val days = scheduled.chunked(cap)
        return RelearningPlan(days, sorted.size - scheduled.size)
    }

    /**
     * Comeback review ordering: nearly-lost-first. Cards at or above the
     * recall floor come first in ascending retrievability (closest to being
     * forgotten first); below-floor cards are deferred to the end. Same rank
     * formula as VocabSrsSlice's NEARLY_LOST_FIRST arm.
     */
    fun <T> orderForComeback(
        items: List<T>,
        retrievabilityOf: (T) -> Float,
        config: Config = Config()
    ): List<T> = items.sortedBy { item ->
        val r = retrievabilityOf(item)
        if (r < config.recallFloor) 1.0f + r else r
    }

    /**
     * Derive the comeback state from the set of epoch days with recorded
     * activity. Works both while absent (reminder path) and after a return
     * (session gating path), so notification copy and session policy never
     * disagree about what stage the learner is in.
     */
    fun analyze(
        activityDays: Collection<Long>,
        todayEpochDay: Long,
        config: Config = Config()
    ): ComebackState {
        val days = activityDays.filter { it <= todayEpochDay }.toSet()
        if (days.isEmpty()) {
            // No recorded activity (new install): never a comeback.
            return ComebackState(0, 0, ReturnStage.NONE, ReminderTier.NORMAL, true, false)
        }
        val lastActive = days.max()
        if (lastActive < todayEpochDay) {
            val absence = todayEpochDay - lastActive
            return ComebackState(
                absenceDays = absence,
                daysSinceReturn = 0,
                stage = stageFor(absence, config),
                reminderTier = reminderTierFor(absence),
                // No session is happening while absent; the gate matters on return.
                newCardsAllowed = true,
                placementRecheckSuggested = absence > config.placementRecheckDays
            )
        }

        // Active today: find the most recent break (inactive stretch of
        // MIN_BREAK_DAYS or more) before the current active run.
        var cursor = todayEpochDay - 1
        val floor = todayEpochDay - MAX_LOOKBACK_DAYS
        while (cursor > floor && days.contains(cursor)) cursor--
        val gapEnd = cursor
        if (gapEnd <= floor) {
            // History ran out inside the active run: no recent break.
            return ComebackState(0, 0, ReturnStage.NONE, ReminderTier.NORMAL, true, false)
        }
        while (cursor > floor && !days.contains(cursor)) cursor--
        if (!days.contains(cursor)) {
            // The inactive stretch runs back past the first recorded activity: a new
            // learner's first days, not a break. Never gate a fresh install.
            return ComebackState(0, 0, ReturnStage.NONE, ReminderTier.NORMAL, true, false)
        }
        val gapStart = cursor + 1
        val breakDays = gapEnd - gapStart + 1
        if (breakDays < MIN_BREAK_DAYS) {
            return ComebackState(0, 0, ReturnStage.NONE, ReminderTier.NORMAL, true, false)
        }
        val daysSinceReturn = todayEpochDay - (gapEnd + 1)
        val stage = stageFor(breakDays, config)
        val newCardsAllowed = when (stage) {
            ReturnStage.NONE -> true
            ReturnStage.COMEBACK -> daysSinceReturn >= config.noNewCardsAfterReturnDays
            ReturnStage.RELEARN -> daysSinceReturn >= config.relearningWeeks * 7L
        }
        return ComebackState(
            absenceDays = 0,
            daysSinceReturn = daysSinceReturn,
            stage = stage,
            reminderTier = ReminderTier.NORMAL,
            newCardsAllowed = newCardsAllowed,
            placementRecheckSuggested = breakDays > config.placementRecheckDays
        )
    }
}
