# Device QA checklist

**Status: PENDING-DEVICE.** No physical-device or emulator results are claimed by this checklist.

Run on at least one current Android phone and one smaller-screen device. Record the device model, Android version, app build, date, and pass/fail notes for every row.

| Screen / flow | Checks to perform | Result |
|---|---|---|
| First-run experience | No wizard per revised §41; verify the first session starts directly and theme/settings persist after relaunch. | PENDING-DEVICE |
| Learn / Hub | Start a session at each offered duration; verify the primary action starts a non-empty controller-selected session and rationale is readable. | PENDING-DEVICE |
| Session | Complete a scored quiz and a production task; verify only validated scores update evidence and completion alone does not. | PENDING-DEVICE |
| Explore | Refresh on Wi-Fi and offline; verify live-feed loading, empty/error states, source title/attribution, and that source links open the intended publisher. | PENDING-DEVICE |
| Speak | Grant and deny microphone permission; test live voice start/stop, interruption, reconnect, timing, and graceful offline/error handling. | PENDING-DEVICE |
| Learning Outcomes | Verify only observed skills appear, hypotheses are labeled, baselines compare like-for-like tasks, and no score is described as certification. | PENDING-DEVICE |
| Profile | Change settings and optional learner context; verify persistence and visible disclosure that context is sent with AI evaluations. | PENDING-DEVICE |
| Offline assessments | Submit a response while AI evaluation is unavailable; verify the response is queued, does not update mastery, then retries and disappears only after a valid scored result is saved. | PENDING-DEVICE |
| Delete learner data | Confirm deletion; verify progress, queued responses, recordings, caches, profile, and interests are removed after app relaunch. | PENDING-DEVICE |
| Accessibility | Test TalkBack labels/order, font scaling to 200%, contrast, touch targets, and reduced-motion behavior across screens. | PENDING-DEVICE |
| Backup / restore | Verify the configured backup behavior on supported Android versions. `android:allowBackup` is still `true`; product owner decision is pending. | PENDING-HUMAN / PENDING-DEVICE |

## In-session vocabulary device-test checklist (#18)

Execute this sequence end-to-end on a physical Android device for the FUNino pilot (`s4-argument`) and record pass/fail per step below:

| Step | Action the tester performs | What must be true (pass criteria) | Result |
|---|---|---|---|
| 1 | Start an `s4-argument` session and advance to the `VisualMemoryCard` vocabulary card. | Card shows C1 expression, German `exampleDe` with crisp contrast on `#171A1D` surface, 5-segment stability bar, and `"KI-generiert"` pill if `isAiGenerated == true`; `"Bedeutung & Hinweis zeigen"` starts collapsed. | PENDING-DEVICE |
| 2 | Tap `"Anhören"`. | TTS speaks the German expression cleanly with no crash or UI freeze; button touch target >= 48dp. | PENDING-DEVICE |
| 3 | Tap `"Bedeutung & Hinweis zeigen"`. | Card expands inline showing C1 meaning (`meaningEn`), `visualHint`, and `Hinweis:` trap warning without clipping or overlapping buttons; tapping again collapses it. | PENDING-DEVICE |
| 4 | Tap `"Nochmal"` or `"Gewusst"`. | Session records SRS review (`quality = 1` or `3`), updates stability state, and advances cleanly without freezing. | PENDING-DEVICE |
| 5 | Advance to the `s4-argument` reading passage (`ReadingContext`) and tap a highlighted term (e.g., `Geltungsbedingung` or `Plädoyer`). | Inline curated gloss expands below the passage (`pilot_gloss_explanation_*`) with accurate C1 definition while `WordMeaningSheet` also opens cleanly when triggered. | PENDING-DEVICE |
| 6 | Single-tap an unmarked German word (e.g., `Trainingspläne`), then close and **long-press** a multi-word phrase (e.g., `Kleinfeldspiele ohne Struktur`). | Single tap resolves the word; long press resolves the collocation phrase via `GermanWordTapTargets.phraseAround`. In `WordMeaningSheet`, `"WORTERKLÄRUNG"`, lemma, register pill, `"KI-generiert"` gold pill (when `provenance` is set), `meaningDe`, `"BEISPIELSATZ"`, `"AUS DEINEM TEXT"` pull-quote + `sourceTitle`, and `"Zu meinem Wortschatz"` scroll cleanly without clipping even at 200% font scale. | PENDING-DEVICE |
| 7 | Wait for AI lookup while offline (airplane mode). | `WordLookupUiState.Failed` renders the word and a clear German error message without saving a placeholder entry or crashing. | PENDING-DEVICE |
| 8 | Reconnect, look up a word, and tap `"Zu meinem Wortschatz"`. Force-stop the app in Android Settings and relaunch. | Pill changes immediately to `"In deinem Wortschatz ✓"`; word was NOT auto-saved before tap. After cold relaunch, the word remains in `Du` (`ProfileScreen`) → `Mein Wortschatz` and counts toward `dueCount` (`"1 fällig"`). | PENDING-DEVICE |
| 9 | On `Du` → `Mein Wortschatz`, inspect the saved card and tap `"Beispiel & Kontext zeigen"`. | Entry shows lemma, C1 `translation`, `registerDe` + `"KI-generiert"` (if `provenance` non-blank), `meaningDe`, and expands `Beispiel:`, `Fundstelle: „…“`, and `Quelle:`. Touch target height >= 48dp. | PENDING-DEVICE |
| 10 | Tap one of the 4 SRS rating buttons (`Nochmal`, `Schwer`, `Gut`, `Leicht`) or complete a subsequent session where the due saved word resurfaces as `"Eigenes Wort"`. | Buttons wrap cleanly in `FlowRow` (>= 48dp each) with zero overlap; rating persists to shared `srs_card_state` and updates `dueCount`. | PENDING-DEVICE |
| 11 | Tap `"Entfernen"` on the saved word in `Mein Wortschatz`. | Entry disappears immediately and stays absent after cold relaunch; touch target >= 48dp. | PENDING-DEVICE |

## Run record

Do not mark a row complete without recording the device/build and observed outcome here or in the release QA record.
