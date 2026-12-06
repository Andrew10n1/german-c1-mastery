# Track A2: flip-gate word band widened to 600..1250

Owner decision via Main (6 Dec 2026, "what's best" - widen): the per-unit flip gate in
RealReadingReplacementStore.passesQualityBar now accepts real texts of 600..1250 words
(was 600..900). Measured corpus: c1_real_readings.json holds 46 real texts at 664..1200
words, so 43 of 46 exceeded the old band and could never flip regardless of item quality.

- Code: `words !in 600..1250` in RealReadingReplacementStore.kt (+ KDoc).
- Test: RealReadingReplacementStoreTest.pilotUnitsStayHiddenUntilItemsPassQaBar still
  asserts all 3 pilot units stay hidden - the word band now passes for 889-932-word texts,
  but the item bars (spread up to 4.7x, longest-option-correct 8/9) still hold them back.
  Fail-closed behaviour unchanged.
- Not touched: C1ContentExpansionIntegrityTest's 600..900 pool bar and GeminiC1Service's
  600-900 generation constraint - those govern the AI-generated pool, not real-text flips.
- Content JSONs untouched (user's lifting pass runs on feat/track-a3-item-lift).
