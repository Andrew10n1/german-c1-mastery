# Track H3 prep: shadowing session engine on real audio

- New: `ShadowingSessionEngine` (domain-engine) - pure-Kotlin multi-cue shadowing session scoring for REAL audio cues (native MP3 + published transcript, on-device fetch only; no copyrighted audio bundled).
- Each cue attempt is scored on two honest axes: transcript coverage (ShadowingCoverageScorer LCS) and word-level pronunciation feedback from whisper token alignment (PhonemeWordFeedback). The pronunciation part is always labelled "modellgeschätzt" via ACOUSTIC_NOTE_DE; when no acoustic evidence exists, the verdict says so.
- Verdicts are coverage-banded German strings; FOCUS words are capped at 4 per cue (weakest first), session summary aggregates mean coverage and the 5 most frequent FOCUS words.
- 6 unit tests in ShadowingSessionEngineTest. No UI strings changed, no content JSONs touched, no assets added - shots-safe.
- Not wired to UI yet: SpeakHomeScreen/NativeShadowingCard wiring is the follow-up slice.
