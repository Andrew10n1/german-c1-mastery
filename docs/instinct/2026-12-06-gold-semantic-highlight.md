# Antique Gold as fixed semantic highlight (6 Dec 2026, Berlin, Instinct)

Ruling (Main, 6 Dec 2026, user-delegated art direction): violet-only governs;
the 2 Dec 2026 owner retirement of the accent themes stands. No re-enabled
accent swap, no 5th selectable accent. Antique Gold #D2A452 (owner's exact
value, experience-direction 29 Nov 2026) may be used only as a fixed semantic
highlight: streaks, mastery, achievements, premium moments — sparingly,
contrast-checked.

Applied in this slice:
- PaletteB.AchievementGold = #D2A452, documented with computed WCAG ratios
  (min 6.0:1 on the tinted-pill bar; 8.9:1 canvas / 7.9:1 card as text;
  dark ink on gold 8.8:1). ThemeContrastTest pins the three allowed pairs.
- Fortschritt streak calendar: learned-day dots ivory -> AchievementGold
  (the achievement moment); today stays violet, open stays charcoal.
- TodayWidgetProvider: session progress segments stale amber #E8A33D ->
  violet #8B5CF6 (palette B); last shipped amber removed.
- docs/qa/theme-regression-matrix.md: stale four-accent-theme matrix
  corrected (themes retired 2 Dec; violet governs; gold semantic only).

Not in this slice: no picker changes, no AccentStyle enum changes (retired
entries untouched), no palette reversion. Verification: ThemeContrastTest
plus screenshot lanes in CI (streak card is covered by the Fortschritt shot
fixtures with streakDays=3).
