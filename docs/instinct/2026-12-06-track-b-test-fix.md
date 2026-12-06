# Track B: beat-contract tests use a real DailyBeatType name (6 Dec 2026)

Worker 3's new contract tests passed "VISUAL_LESSON" as a recognized beat type,
but that is a VisualBeatType name (render-side). The production contract in
DiagnosticController.recordPersonalizedBeat recognizes current DailyBeatType
names plus the legacy markers BLIND_LISTEN / SPONTANEOUS_SPEAK / TRANSFER; the
renderer only ever passes beat.beatType.name (a DailyBeatType). Both tests now
use TEXTBOOK_VISUAL_BLUEPRINT for the recognized-name leg. Production code
unchanged; the unrecognized-name legs (SOME_FUTURE_BEAT_TYPE, VISUAL_COMPLETE)
already matched the contract.
