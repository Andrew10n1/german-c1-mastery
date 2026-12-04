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

Step 3 (4 Dec 2026, Instinct): flashcard session gate. FlashcardScreen asks ComebackPolicy.analyze (daily_activity, local day) and passes maxNew = 0 to FlashcardEngine.buildSession while new cards are blocked (3 days after a short break, 4 weeks after a long one). Reviews are unaffected. No visible UI change. Compile status recorded in the report that accompanies this commit.

Step 4 (4 Dec 2026, Instinct): catch-up entry and placement re-check hook.
- Flashcard overview shows a flat text block plus one button ("Aufholplan starten") after a break and for 14 days back, only when cards are due. The session is capped at the plan's daily share (min 5), no new cards, most overdue first. Tokens only, no card, du-form. Visible UI: waits for the user's go.
- DiagnosticController.isPlacementRecheckSuggested: true only for an already-calibrated learner after a break over 28 days. Read-only; does not reopen the first-run gate.
- Bug fixed in analyze: a fresh install with 1-2 days of history was read as a long-break returner (inactive stretch ran back past the first recorded day) and would have blocked new cards. Regression test added.
