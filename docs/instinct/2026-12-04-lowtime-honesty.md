# Low-time honesty in the goal picker — 2026-12-04, Instinct

Owner-approved 4 Dec 2026 (via Main). There is no dedicated onboarding screen
(fresh installs land on Heute without a gate); the daily-goal choice lives in
ProfileScreen's "Deine Zeit" card, so that is where the honesty lives.

- At 10 min/day or less, the card says honestly that this MAINTAINS German
  ("hältst du dein Deutsch frisch"); 20 min/day moves toward C1.
- One-tap pill switches the goal to 20 minutes (same onSelectGoal as the knob).
- Calm du-form, PaletteB tokens, no cards-in-cards (copy sits inside the
  existing DaylightCard), no error wording.
- Grounding: SHSVL low-time evidence (target retention as workload dial; the
  0.7 recall floor handles the short-session review side on
  feat/fsrs-scheduler).
- LowTimeGuidance is pure and unit-tested (LowTimeGuidanceTest, 4 tests).
