# Editorial review checklist (C1 content)

Every unit/asset must be marked against this checklist before its `reviewStatus`
is set to `reviewed`. Structural tests are not a substitute for this review.

## Per-unit (46 curriculum units)
- [ ] Reading is genuinely C1-level (complex syntax, implicit meaning, register variety).
- [ ] Reading questions have unambiguous correct answers with explanations.
- [ ] Listening audio matches the unit task; transcript reviewed.
- [ ] Key terms are grounded in the transcript and idiomatic.
- [ ] Grammar explanation is correct, complete, with ≥2 examples and a contrast/common-error note.
- [ ] Vocabulary expressions are natural, collocationally correct, register-appropriate.
- [ ] Speaking/interaction/writing/transfer prompts are clear and C1-appropriate.
- [ ] No fabricated facts, sources, or citations.
- [ ] No broken/empty/misleading content.

## Review status (initial)
All 46 units: **pending** (structural checks only; editorial review open).

## Assets
- Visual decks (46): pending (visual + content review).
- Reading passages (16): pending.
- Writing prompts (53): pending.
- Speaking scenarios (24): pending.
- Mediation tasks (15): pending.
- Collocations (750): pending (idiomaticity spot-check).

## Free automated pipeline (no paid human reviewer required)

`scripts/editorial_check.py` provides a triage layer:

- Always runs offline: C1 marker density, sentence complexity, frequent-word ratio
  (`de_frequency_ranks.json`).
- Optional LanguageTool grammar/style pass: `--languagetool-url <url>` (local server
  or the free public non-commercial API; rate-limited).
- Optional local-LLM second pass: `--ollama-url http://localhost:11434/api/generate
  --ollama-model qwen2.5:14b` (free on your own hardware; use a model family
  different from the one that generated the content).
- Output: `docs/content/editorial-review-report.json` (108 items: 46 readings +
  46 grammar explanations + 16 reading passages).

Run: `python scripts/editorial_check.py [--languagetool-url ...] [--ollama-url ...]`

This is a triage tool, not a human sign-off. `humanReviewStatus` stays `pending`
unless a qualified human reviews the item.

## Gate
"reviewed" status may only be claimed after this checklist is completed and
recorded. Automated tests must not assert "reviewed" for any unit not listed here
as reviewed.