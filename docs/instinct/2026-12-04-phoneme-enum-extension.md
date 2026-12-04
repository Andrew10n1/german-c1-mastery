# Four new phoneme categories (2026-12-04, Instinct)
- GermanPhonemeCategory gains AUSLAUTVERHAERTUNG, Z_TS, W_V, VOWEL_LENGTH (9 values).
- GermanPhonemeAnalyzer: the old final-devoicing rule (-nd, -rd, -ig, -ag, -ab) was filed under INITIAL_SP_ST_CLUSTERS; it now reports AUSLAUTVERHAERTUNG. New last-resort rules for z/tz, w and word-initial v, and long vowels (aa, ee, oo, vowel+h). Words that matched nothing before may now get a target.
- GeminiC1Service: the pronunciation schema and prompt now require auslautScore, zTsScore, wVScore, vowelLengthScore, and the scores map has 9 entries. UNVERIFIED against the live model: a response without these keys is rejected like any missing required score.
- Drill bank: the 23 held-back drills (3 duplicates dropped) are merged, so all 9 categories have drills.
- ExampleRobolectricTest: `assertEquals(5, categoryScores.size)` changed to `GermanPhonemeCategory.entries.size` (the category count is the enum size by design).
- Visible UI risk: PhonemeFeedbackCard.PhonemeCategoryStrip lays categories out in one Row with equal weight, so 9 columns instead of 5. NOT rendered or checked. Needs a render before merge.
- Compiles locally: domain-engine, audio-app, ai-gemini. Tests UNCOMPILED until CI: PhonemeEnumExtensionTest.

## Category strip layout (same day)
PhonemeCategoryStrip is now a FlowRow with at most five items per row (9 categories: 5 + 4) instead of nine equal columns. Render test PhonemeCategoryStripShotTest writes phoneme_category_strip_nine.png in CI. UNCOMPILED app test until CI.
