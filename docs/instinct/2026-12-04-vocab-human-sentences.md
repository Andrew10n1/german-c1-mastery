# Vocab batches rebuilt with human sentences (4 Dec 2026, Instinct)
- All c1_vocab_ext_* batches now carry attributed human example sentences (Tatoeba, some Wiktionary)
  with per-card fields exampleSource/exampleUrl/exampleAuthor/exampleLicence/exampleSelection.
  C1VocabCard and YearExpansionLoader.parseVocabCards keep them (null on cards without). No
  machine-written example sentences remain in these files.
- Replaced: 001-006, B001, C001-C003. New: 007 (247), 008 (260), 009 (224), B002 (130), B003 (130),
  C004 (112), C005 (95), C006 (249), C007 (249), C008 (60). Total cards 1988 -> 3582.
- Set-phrase filter (lane C rule, exact match): dropped xv_C006_237 "eine Reihe", xv_C007_167
  "nie mehr", xv_C008_016 "was für", xv_C008_031 "wie viele" (4 cards).
- Labels: 009 review = "glosses auto-taken, not reviewed; example sentences auto-selected from
  Tatoeba, not reviewed" (owner instruction). B/C batches keep their lane labels (auto-selected,
  not reviewed; lane C flags sense-mismatch risk on some cards, e.g. Gesundheit, schaffen).
- C002 MODALPARTIKELN: 121 cards across the new batches carry pillar MODALPARTIKELN, a valid
  C1Pillar enum name that the loader matches by name. VocabExtAttributionTest asserts every pillar
  value maps to a C1Pillar entry, so no silent NOMEN_VERB fallback can return.
- Known data gap: xv_B001_084, xv_B003_008, xv_B003_032 ship without exampleAuthor (lane B informed
  via Main); the attribution test tolerates exactly these three ids.
- credits.md section 8 (Vocabulary lists): sentences now credited to Tatoeba contributors
  (CC BY 2.0 FR, single sentences CC0 1.0; a few Wiktionary, CC BY-SA 4.0); glosses stay Wiktionary
  CC BY-SA 4.0. Nothing else in credits.md or any Impressum text touched.
- VocabExtBatchIntegrityTest counts updated: total 1988 -> 3582, batch 001 120 -> 119; file list
  extended to the 20 batches. VocabExtAttributionTest added.
- Sources (delivered 4 Dec 2026): vocab lane A batches 001-009, lane B B001-B003, lane C C001-C008.
