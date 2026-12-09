# Slice known-words (9 Dec 2026)

Known-word highlighting and "% bekannt" in the Originaltexte reader and Meine Quellen reader.

## What changed
- `domain-engine/.../domain/vocabulary/WordKnowledge.kt` (pure): statuses LEARNED / LEARNING / ASSUMED_KNOWN / UNKNOWN.
  Saved words (surface + lemma + regular inflections via `GermanInflection`) are LEARNED when the FSRS card has stability >= 7 d and
  >= 2 repetitions, else LEARNING. Words in the top 1 500 of `de_frequency_ranks.json` are ASSUMED_KNOWN. Percent = (learned + assumed) /
  running words; LEARNING does not count as known but is not underlined. Per-text LRU cache (24).
- `data-local/.../SavedVocabularyDao.kt`: read-only query `observeKnowledgeRows()` (saved words LEFT JOIN srs_card_state). No schema change.
- `ui-components/.../TappableGermanText.kt`: new optional `unknownRanges` (underline + 10 % violet tint; additive, default empty).
- `app/.../KnownWordsSupport.kt`: `rememberKnownWordsState` (Room flow on IO, analysis on Default, refreshes after a tap-save),
  `KnownWordsBar` (chip, switch, counts, expandable help), persisted toggle (default on). `LocalWordKnowledgeEntries` for tests.
- Wired into `LesetexteScreen` and `MeineQuellenScreen` readers. No MainActivity/ViewModel/rc_walk changes; tap still goes to the existing lookup/save sheet.

## Tests (local, `scripts/local-test.sh`)
`WordKnowledgeTest` 18, `KnownWordsReaderTest` 7 (chip text, toggle on/off, help text, underline spans present/absent, Meine Quellen chip),
plus regression `LesetexteReaderTest` 7, `MeineQuellenScreenTest` 8, `WordTapGestureTest` 3: 43/43 pass.

## Not done / UNVERIFIED
- Not wired into Entdecken ArticleReader, podcast/video transcript views (other agents' files; `TappableGermanText(unknownRanges=...)` is ready).
- Not seen on an emulator or phone: visual weight of underline+tint on the real dark surface, TalkBack reading of the switch row, scroll performance on very long pasted texts.
- Only saved words feed the estimate; grammar/pillar flashcards are not words. Irregular verb forms, rare inflections of frequent words and proper names show as unknown (stated in the help text).
- The 1 500 rank cut-off and 7 d / 2 reps thresholds are assumptions (priors), not fitted.

## UI strings for editorial review
"NN % bekannt", "Unbekannte unterstrichen" / "Markierung aus", "X von Y Wörtern bekannt · Z verschiedene unbekannt (Schätzung)",
"Wie wird das geschätzt?" / "Zuklappen", the help paragraph, a11y "NN Prozent bekannt, Schätzung. Unbekannte Wörter unterstreichen".
