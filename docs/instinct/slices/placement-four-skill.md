# Slice placement-four-skill (10 Dec 2026)

Item 5 of the 20/10 list. Lesen and Hören join the adaptive placement on the same theta scale; a Check-in now blends into the learner model.

## What changed
- `PlacementEngine.PlacementSkill` (GRAMMATIK, LESEN, HOEREN); `PlacementItem` gets `skill`, `passageDe`, `audioAsset`, `referenceTextDe`, `testletId`.
- `PlacementSkillBanks` (data-app) reads `c1_placement_lesen_proto.json` and `c1_placement_hoeren_proto.json` as they are; `PlacementBankLoader.load` appends them. A missing or bad skill file only drops that skill.
- Lesen: one question per gap or text; gaps of one text share a testlet and the CAT asks only one. Hören: real Tatoeba recording, learner types the sentence, `PlacementDictation` scores it word by word (case, punctuation, ß/ss ignored, one-letter slips tolerated in words of 5+ letters, pass at 75 % of words in order). The result enters the CAT as right/wrong.
- Item parameters are uncalibrated priors from the files' own heuristics (formulas in `PlacementSkillBanks` header). Every answer already goes to the response log for later fitting.
- `PlacementCat`: overall theta pools all items; pillar estimates use grammar items only (unchanged); new per-skill estimates (prior = the learner's other skills); skill slots (every 3rd answer while Lesen/Hören are short of `minPerSkill`, 3 for placement, 2 for check-in, plus a budget guard); stop rule also requires skill coverage. Grammar-only banks behave as before.
- Result screen: "Deine Fertigkeiten" rows, "Nicht bewertet" now lists only what was not measured (Schreiben, Sprechen).
- Check-in blend: `CheckIn.blend` per pillar with a check-in answer, weight = 0.5 x Kalman gain capped at 0.35, move capped at 6 mastery points, sigma shrinks by half the measurement's information. `DiagnosticController.applyCheckInBlend` writes it; result screen says how many pillars moved. The level-history line still records the raw measured theta (now pooled over all three skills).

## Tests
`PlacementFourSkillTest` (17), `PlacementCatTest` (23, unchanged, still green). Run on the JVM against the real assets with the engine and loader sources.

## UNVERIFIED
- Gradle/Robolectric/CI compile of the UI (`PlacementScreen`), `DiagnosticController.applyCheckInBlend`, `MainViewModel`. No Android SDK was available; only the pure code was compiled and run.
- Audio playback and typing on a device; the dictation pass mark and all Lesen/Hören difficulties are priors, not calibrated.
- Lesen/Hören skill thetas are not stored in the learner model or level history, only shown on the result screen.
