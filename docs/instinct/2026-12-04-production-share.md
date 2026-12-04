# Production share, 2026-12-04 (Instinct)

Status: engine only, no new visible UI. UNVERIFIED on device.

Recon: a flashcard with a cloze is reviewed as a sentence with a blank; a card without one shows the meaning and the learner types the German. Both ask for the German word, but only the meaning-cue direction is free recall.

Change: FlashcardEngine.productionIds(session, today, share) returns the cards to review in the meaning-cue direction. Guarantee: at least ceil(share x session size). DEFAULT_PRODUCTION_SHARE = 0.4 (config parameter; the value is my default, not a user number). Day-rotated and deterministic. Share is clamped to 0..1, NaN falls back to the default.

Not done: FlashcardScreen does not read the set yet (one-line change: treat a card as non-cloze when its id is in the set). Left for integration because the comeback branch also edits FlashcardScreen.
