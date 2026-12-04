# Grammar cloze from human sources (4 Dec 2026, Instinct)
- GrammarClozeLoader (data-app) parses lane G cloze batches: c1_cloze_tatoeba_002.json (300 items,
  Tatoeba, CC BY 2.0 FR) and c1_cloze_wikinews_003.json (25 items, de.wikinews.org, CC BY 2.5,
  articles before 25 Sep 2005 public domain). Per-item attribution kept: source, source_title
  (Wikinews), source_url, author, licence, licence_url, processing.
- Prompt constant "Welches Wort stand im Originalsatz?" (per item in the files, loader default).
  Item rules: answer in options, options distinct, ____ gap marker, https source_url, known
  C1Pillar, author and licence non-blank, unique id. A bad item is skipped (logged), a missing file
  is an empty list, a duplicate id keeps the first.
- Wikipedia batches wired (4 Dec 2026, lane G): c1_cloze_wikipedia_004_nomen_verb.json (256),
  005_nominalisierung.json (400), 006_adjektiv_nomen.json (400); 1,056 items, all CC BY-SA 4.0,
  source de.wikipedia.org with per-item oldid URL and article title. ADJEKTIV_NOMEN is an existing
  C1Pillar enum entry, so no pillar mapping was needed. The per-item "topic" field (e.g.
  funktionsverbgefuege) is kept in the files but not parsed.
- Not wired to any screen yet. Tests: GrammarClozeLoaderTest (inline fixtures),
  ClozeBatchIntegrityTest (real assets). Local pre-check of all batches passed (counts, options,
  prompts, URLs). App side UNCOMPILED until CI.
- Wikipedia batches 007-009 wired (lane G, 1,200 items, CC BY-SA 4.0, ids offset, all unique across the 8 files): total cloze items 2,581. UNCOMPILED at app level until CI.

- 13:17 (Instinct): fixed missingPromptFallsBackToConstant, the test fixture string replace was malformed (test bug, not loader). UNCOMPILED until CI.
