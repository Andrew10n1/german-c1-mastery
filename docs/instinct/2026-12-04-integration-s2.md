# Integration s2 (4 Dec 2026, Instinct)

integ/s2 = integ/s1 + feat/reminder-policy + feat/session-variety, applied as source diffs vs the r77 base 81f5c331 (own commits only).
Conflicts resolved, both sides kept:
- LearningReminderWorker: comeback day-3/7 nudges bypass ReminderPolicy thinning.
- DailySessionPlanner: budgets blend first, then the VocabBlockPolicy floor.
- StintSequenceOptimizer: series continuation and coverage pick operate on the variety-filtered fresh pools.
- Duplicate todayEpochDay parameter (writing cadence already had it) removed.
