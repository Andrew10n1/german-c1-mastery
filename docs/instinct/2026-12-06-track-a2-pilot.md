# Track A2 pilot: 3 real-text units (6 Dec 2026)

- New asset app/src/main/assets/c1_real_readings_pilot.json: full-text excerpts of real
  human-authored Wikipedia articles (CC BY-SA 4.0) for units s0-diagnose
  (Dunning-Kruger-Effekt), s4-challenge (Bestaetigungsfehler), s4-ethics (Triage), each
  with source URL, license, attribution and retrieval date.
- Texts are unmodified excerpts. Comprehension questions and vocab picks are drafts
  derived from the real text only; every item carries per-item provenance
  (authorship: machine-draft-from-real-text, review: pending). No fabricated sources.
- Loader + per-unit hide-AI switch follow on this branch (Instinct). Pipeline script
  for all 46 units: worker 1 (scripts/fetch_real_readings.py).
