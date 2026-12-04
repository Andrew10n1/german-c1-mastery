# Comeback policy core (4 Dec 2026, Instinct)

Branch feat/comeback-mode, step 1: pure ComebackPolicy in domain-engine plus ComebackPolicyTest.

- Reminder tier from silence: day 3, day 7 (copy not wired yet).
- Stage: normal rest under 3 days, comeback up to 21 days, relearn beyond. The 21-day switch is Config.relearnSwitchDays (interpolated between model cells, untested).
- Short break: no new cards for 3 days after return. Relearn: no new cards for 4 weeks.
- Placement re-check suggested only after a break over 28 days.
- Catch-up plan: 14 days, capped per day, remainder deferred (no backlog wall).
- Relearning queue: old before new, 4 weeks, capped.
- Review ordering: nearly-lost-first with recall floor 0.7 (same rank as VocabSrsSlice NEARLY_LOST_FIRST).

NOT yet wired: LearningReminderWorker copy, FlashcardEngine maxNew gate, catch-up UI. Floor logic duplicates the feat/fsrs-scheduler one; unify at integration.

Step 2 (4 Dec 2026, Instinct): LearningReminderWorker now shows the day-3 and day-7 copy on exactly those days of silence (ComebackPolicy.nudgeTierOnDay), falls back to the normal reminder on any error. Quiet hours and POST_NOTIFICATIONS gate unchanged. Worker change is UNCOMPILED until the CI/local run below says otherwise.
