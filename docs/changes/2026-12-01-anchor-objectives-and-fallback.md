# Anchor objectives rendered, fallback source opened — 1 Dec 2026

Follow-up to [the authentic-content-first migration](2026-12-01-authentic-content-first-curriculum.md).
That migration shipped schema v2 with `"objectives": []` in every one of the 46
units, and `AuthenticReadingLoader` parsed the field — but nothing rendered it,
so the learner never saw a unit's objectives and the fallback source was static
text with no way to open it.

## What changed

- `assets/c1_authentic_readings.json`: all 46 units now carry four objectives,
  each built from that unit's own data — the primary publisher, the two
  vocabulary items quoted verbatim from the text, the unit's grammar patterns,
  and the unit's speaking/writing transfer task. Nothing is invented: every
  objective names content already present in the same unit.
- `ui/components/AuthenticAnchorCard.kt`: renders `LERNZIELE` above the access
  note (the card's existing section-label style), and offers the fallback
  source as a real `DsGhostAction` (48 dp target) instead of a dead line of
  text.
- `ui/screens/VisualSessionBeat.kt`: wires that action to the composition's
  `UriHandler`, so a fallback source opens the same way every other external
  source in the session does.
- Two corrupted display titles repaired: `vierl` → `viel` (MDR live-music
  headline) and a WDR headline that had been truncated mid-phrase.
- `scripts/test_authentic_curriculum.py`: a pytest quality gate over the
  46-unit asset — one entry per curriculum unit, https sources with title,
  publisher and date, no two units on the same primary, verified availability
  with date, source-specific objectives, contextualised vocabulary, grammar
  patterns with examples, answerable comprehension items, production prompts.
  It fails on an empty `objectives` array, so the field cannot silently go
  blank again.

## Not verified here

The Kotlin changes are not compiled in this workspace (no Android SDK, 8 GB
host). The Gradle unit tests, including
`AuthenticReadingMappingTest` and `AuthenticAnchorShotTest`, are the arbiter and
run in CI.
