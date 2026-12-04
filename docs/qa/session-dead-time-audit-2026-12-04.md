# Session dead-time audit (4 Dec 2026, Instinct)

Request: more active minutes inside each session, less tapping and waiting. Method: static code read,
counting taps and fixed waits on the happy path per flow. No device run, no stopwatch. Nothing here is
a measured duration. Flows read: arena quiz (AiTrainingScreen, MainViewModelArena), reading mission
recall (VisualSessionBeat), grammar lesson deck (VisualLessonDeck), vocabulary memory beat
(VisualMemoryBeat), session chrome (SessionPlayerScreen). NOT read in depth: media, situation and
production beats, exam, flashcards (owned by another lane).

## Counts (happy path, per item)
| Flow | Phase of the 7-phase loop | Taps before | Fixed waits before | After this change |
|---|---|---|---|---|
| Arena quiz item (AiTrainingScreen.kt:175/212/220) | LANGUAGE / REFINE drills | 3: option, "Antwort prüfen", "Weiter" | "Antwort wird gespeichert" (DB write) then "Nächste Aufgabe wird geladen" (local selection); durations not measured | correct first answer: 2 taps, advances itself after a reading dwell (1.2 s + 45 ms per feedback char, max 4 s, ASSUMED). Wrong answer: still 3 taps |
| Reading mission recall question (VisualSessionBeat.kt:1020-1060) | INPUT | 2: option, "Nächste Abruffrage" | none | unchanged (candidate) |
| Grammar lesson deck (VisualLessonDeck.kt:95-160) | LANGUAGE | per slide 3 steps (Sehen, Beispiel, Falle) + Verdichten when a formula exists + Check when a checkpoint exists; 1 "Weiter" tap each, Falle and Verdichten need a reveal tap first: 4 to 7 taps per slide, most with no decision | none | unchanged (candidate: merge reveal and advance) |
| Vocabulary memory card (VisualMemoryBeat.kt) | LANGUAGE / RETAIN | rating tap per card, advances directly | asset read and seen-timestamp read on card change (async, off the tap path) | unchanged |
| Skip (SessionPlayerScreen.kt:455-479) | any | 2 taps, only when skipping | disarms after 4 s | unchanged |

## Active-time ratio
Formula, to be filled with measured values: active ratio = think seconds / (think seconds + taps x tap cost + fixed waits).
Think seconds and tap cost have not been measured, so no ratio is reported. Measured so far: arena correct answers lose one tap
and the loading wait is hidden behind the reading dwell.

## Next candidates (not done, in order of taps removed)
1. Lesson deck: merge "Falle zeigen"/"Verdichten" reveal with the advance (saves 1-2 taps per slide).
2. Reading recall: same auto-advance rule after a correct first pick.
3. Measure real waits on a device: record save and next-item selection in the arena.
