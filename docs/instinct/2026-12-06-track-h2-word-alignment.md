# Track H2: on-device word-level pronunciation scoring (6 Dec 2026, Instinct)

First integrator slice of the speaking track (H2): the whisper JNI now emits
word-level alignment - per-word start/end (token timestamps) and a confidence
(mean token probability) - inside the existing transcription JSON.
`WhisperRecognizer` parses it into `AlignedWord` on `TranscriptionSegment`, and
`GermanPhonemeAnalyzer.analyzeWithAlignedAudio` turns it into scored
`PhonemeWordFeedback` (CLEAR/BORDERLINE/FOCUS at the same 84/70 thresholds as
the cloud path), with acoustic sanity caps inside the word's own span. Words
without alignment stay UNASSESSED - no invented scores. Reports are labelled
modellgeschätzt and the UNASSESSED fallback is unchanged, so a missing native
library degrades exactly as before. UI wiring (SpeakHomeScreen/shadowing deck)
is the joint H2 patch with worker 2; this slice is the data path + tests.
