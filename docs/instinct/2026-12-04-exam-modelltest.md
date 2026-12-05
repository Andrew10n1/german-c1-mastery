# Modelltest: screen, loader, attribution fields (4 Dec 2026, Instinct)
- Route `exam_mock`, opened from the "Modelltest" tile on Prüfungstraining; dock parent Heute.
- `ExamMockLoader` (data-app): parses `c1_exam_mocks.json` plus `c1_exam_model_answers.json` into
  Lesen/Hören `ExamTask`s (Hören Teil 3 split per Abschnitt, `maxPlays` from the einmal/zweimal
  rule) and Schreiben/Sprechen tasks with optional model answers. A bad part is skipped, a missing
  file is an empty list.
- `ExamMockScreen` (app): list, hub, Lesen/Hören sections on the shared `ExamTaskPlayer`, Schreiben
  input with Mustertext, Sprechen with Musterskizze. One "Prüfungsmodus" switch, default off. On:
  Hören einmal/zweimal, a clock per skill, time up checks the open part, no retry. Off: free
  replays, no clock. PaletteB only, du-form UI, Sie only inside exam task instructions.
- Content status (owner directive, 4 Dec 2026): the machine-written mock JSON assets are NOT
  committed. Human free-licence replacements will carry per-part `licence` and `sourceUrl`; both
  fields are parsed by `ExamTaskBankLoader` and `ExamMockLoader` and stay null until then.
- Tests: `ExamMockLoaderTest` and `ExamTaskBankAttributionTest` (hand-written inline fixtures),
  `ExamMockShotTest` (hand-written placeholder fixture, render only).
- CI fix 4 Dec 2026: clock chip reads the full budget before the first tick (secondsLeft falls back to budgetSeconds), so Prüfungsmodus shows the timer on the first frame; shot test advances the frozen clock 200 ms. UNCOMPILED until CI.
