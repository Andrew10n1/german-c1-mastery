# Track H2: UI wiring for aligned-word pronunciation feedback

- StreamingAsrClient accumulates AlignedWord results across streaming windows into StreamingAsrState.alignedWords, so word-level alignment survives chunked recognition.
- NativeShadowingCard shows a labelled "Aussprache-Check (On-Device, modellgeschaetzt)" section (overall %, up to 4 FOCUS/BORDERLINE tips, explicit no-human-judgement note) only when alignment data exists.
- Honest-labelling rule: model-estimated feedback is always marked "modellgeschaetzt"; no fabricated human-style judgement.
