# Authentic-content provenance guard — 30 Nov 2026

## Owner request

Make authentic publisher material the source of truth. AI may create or adapt practice around verified material, but must not supply fake source texts, transcripts, speaker attribution, quotations, or comprehension context.

## Changes

- `ContentTrustGate` now rejects reading passages whose source label explicitly identifies them as AI-generated, fictional, synthetic, or AI practice. They may remain in clearly labelled practice banks, but are not admitted as authentic publisher reading.
- `ScenarioFamilyGenerator` now admits only listening missions that pass the existing content trust gate.
- The generator always keeps a bounded speaking/writing transfer family for a trusted mission, including honest listen-only missions with no transcript.
- Transcript-based comprehension is generated only when transcript provenance is `PUBLISHER`, the transcript is substantial, the mission has comprehension probes, and at least two configured learning targets can be found in the transcript.
- The comprehension exercise uses the provider transcript verbatim. It no longer invents speakers or diarized transcript turns, creates a fictional reading passage, or supplies hard-coded sample claims as though they came from the episode.
- AI-generated, unknown, and missing transcript provenance do not enter the authentic comprehension path.

## Acceptance criteria

- Explicitly synthetic reading labels are dropped by the authentic reading gate.
- Untrusted listening missions produce no generated scenario families or exercises.
- A trusted `NONE` transcript mission may produce source-topic speaking/writing transfer, but no transcript comprehension exercise.
- A trusted `PUBLISHER` transcript mission may produce comprehension only when source text and learning-target prerequisites are met; transcript text is preserved verbatim and speaker diarization is not invented.

## Verification status

- Source changes and regression tests added: **implemented, not executed**.
- Android/Kotlin compilation and unit tests: **not run** in this environment.
- Live-source availability, transcript licences and editorial quality: **not end-to-end verified**.
- Existing learner data and Room schemas: unchanged.

## Deliberate non-changes

- No migration or learner-data reset.
- No removal of the existing listen-only path.
- No claim that a publisher name alone proves a source URL or licence.
- No new AI-generation service or session engine.
