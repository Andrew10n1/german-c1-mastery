# 26 Nov 2026 (Instinct): UI redesign part 1, Heute

Scope: presentation only (ui/screens). No data, audio, engine or build files touched.

- Heute masthead: daily-goal ring (minutes left, check when done) next to greeting, date, plan pills.
- Today's session shown as a visible path: one node per planned unit with type, minutes and title, "+N weitere" tail.
- Segmented duration control (15/25/35/45/60) replaces five loose pills.
- 2x2 action tiles (Sprechen, Pruefung, Entdecken, Lesen) with captions.
- "Warum diese Empfehlung?" kept, moved into its own card under the hero.
- All test tags kept: start_session_btn, resume_session_btn, open_profile_btn, quick_speak_btn, exam_simulation_btn, home_explore_btn, home_lesesaal_btn, home_why_toggle.
- Render proof: RedesignShotTest (needs BEAT_SCREENSHOTS=1).
