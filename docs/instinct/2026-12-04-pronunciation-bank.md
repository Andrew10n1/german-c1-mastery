# Pronunciation drill bank (2026-12-04, Instinct)
- app asset c1_pronunciation_drills.json: 99 drills (4 duplicate words dropped; 9 words overlap the built-in catalog and are skipped by the engine), five existing GermanPhonemeCategory values (incl. C1_WORD_STRESS). Self-written by lane S, IPA and tips pending human German review.
- data-app PronunciationDrillBankLoader: tolerant loader (unknown category, blank field, duplicate word skipped).
- PronunciationDrillEngine.catalogDrills/mergeCatalog take an optional `extra` list (default empty, so existing behaviour is unchanged; catalog words win over bank words).
- Wired (Main go 4 Dec): MainViewModel seeds the queue with PronunciationDrillEngine.seedQueue (catalog + bank, round-robin over categories, cap 12).
- The 26 items needing new enum values (AUSLAUTVERHAERTUNG, Z_TS, W_V, VOWEL_LENGTH) are NOT shipped. UNCOMPILED except engine.
