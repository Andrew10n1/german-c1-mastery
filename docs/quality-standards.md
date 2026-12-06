# Quality standards (draft, 6 Dec 2026, Instinct)

Standing bars every change must meet before it merges to main.

## CI gate (Andrew's merge rule)
- Green CI on the exact merged commit: all unit-test shards, compile check, syntax precheck.
- Android lint no worse than baseline: 41 app errors / 69 warnings + 7 audio errors / 6
  warnings, verified from the lint job log, not the job's red/green badge.
- Screenshot lanes 8/8; "Compare baselines and enforce outcomes" is red at baseline.
- Known non-code flakes (rerun failed jobs only, never merge on them): Gradle
  config-cache serialization (~20s BUILD FAILED, hiltAggregateDeps), Maven 429,
  Robolectric android-all downloads, runner-side job cancellations.
- Rollback tag on the pre-merge main tip before every merge; fast-forward pushes only.

## Honest labelling (owner directive 6 Dec 2026)
- No AI-generated learner content presented as human-authored; AI text is hidden unit by
  unit as real replacements land.
- Model-estimated feedback is always labelled "modellgeschaetzt"; no fabricated
  human-style judgement, ratings, waveforms or confidence.
- Copyrighted texts/audio/transcripts are never committed or shipped in CI artifacts;
  private broadcaster content is fetched on-device only.

## Content QA bars (repo-enforced, fail-closed)
- Real-reading flip gate (RealReadingReplacementStore): text 600..1250 words, >= 3 tasks,
  4 distinct options per task, option-length spread <= 1.8x, correct-is-longest <= 1/3
  per unit. Loaders fail closed: broken input flips nothing.
- Machine-drafted items on real texts must be labelled, follow Goethe/telc item types,
  have plausible distractors, and pass rubric review before shipping.

## Verification honesty
- Nothing is reported "passed", "done" or "verified" without evidence: CI run IDs, job
  logs, renders or test names. Unverified items are reported as unverified.
