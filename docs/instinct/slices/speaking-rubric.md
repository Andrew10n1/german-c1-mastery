# Slice speaking-rubric: "Sprechen im Verlauf" (9 Dec 2026)

## What existing speaking feedback offers (inspected)
- `SpeakingFeedback.kt` (Nachsprechen / Nacherzählen): rule-based `WordAlignment.Report` + optional KI text (free text only,
  no rubric scores). `speaking_benchmark_ratings` (Room) holds human-rater benchmark ratings, not learner attempts; not used.
- `RetellDelivery` measures words per speaking minute and fillers from recogniser timing.
- So: no AI rubric scores exist, none are shown. Everything below is measured on device.

## What changed
- `domain-engine/.../SpeakingProgress.kt`: pure aggregator (attempt -> dimension values -> weekly means -> 28-day trend) and
  `SpeakingAttemptStore` (append-only TSV `filesDir/progress/speaking_attempts.tsv`, dedupe by attempt key, trimmed at 200 KB).
  No Room change.
- Dimensions: Genauigkeit (% words recognised as in the target, both modes), Aussprache (% of exactly recognised words not
  flagged by the acoustic estimate; Nachsprechen only; labelled "Schätzung"), Tempo (Wörter/Min), Füllwörter (pro 100
  Wörter), Wortvielfalt (distinct words) (Nacherzählen only; "Gemessen"). NOT tracked: Kohärenz (nothing measures it without a model), pause ratio
  (recogniser reports speaking time only), Whisper confidence (recogniser used reports none). No CEFR level is shown.
- `SpeakingFeedbackSection` records one attempt per `attemptKey` (retell passes `delivery`). Ignored: shadowing with nothing
  recognised, retell under 10 words.
- `SpeakingTrendCard.kt` + one line in `VerlaufContent` (Fortschritt > Verlauf) and `VerlaufData.speaking`.
  Honest empty state under 3 attempts; per-dimension chart only with >= 3 attempts in >= 2 weeks.
- Trend text compares the mean of the last 28 days with the 28 days before (each needs >= 3 attempts).

## Backup scope (documentation only, BackupScope untouched)
`progress/` is outside the backup scope and wiped by "Alle Lerndaten löschen", like the other Verlauf histories. The attempt
history is therefore not restored from a backup; owner can decide to include `progress/speaking_attempts.tsv` later.

## Tests
- `SpeakingProgressTest` (9), `SpeakingTrendCardTest` (4); regression: `ProgressChartsTest`, `SpeakingFeedbackTest`. See final report for counts.

## UNVERIFIED
- Emulator: attempts actually written after a real Nachsprechen/Nacherzählen; card look on a phone; rc_walk (no strings/tags used by it changed).

## Strings for review
"Sprechen im Verlauf", "Noch zu wenig Daten", "Noch keine Sprechversuche. Der Verlauf entsteht aus Nachsprechen und Nacherzählen (Hörbuch).",
"Gemessen aus der Spracherkennung auf dem Gerät, N Versuche insgesamt. Keine KI-Bewertung und kein Sprachniveau. Kohärenz wird nicht gemessen.",
"besser als davor (28 Tage)", dimension hints in `SpeakingProgress.Dimension`.
