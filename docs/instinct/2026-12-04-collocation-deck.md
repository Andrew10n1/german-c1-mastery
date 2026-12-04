# Collocation deck, 2026-12-04 (Instinct)

Status: engine only, no new visible UI. UNVERIFIED on device.

Provenance of assets/c1_collocations_bank.json (750 entries): the owner states it was written by one of his lanes (agents). Treated as self-authored by Instinct lanes, 2026-11-25/26, machine-written, LanguageTool corrections applied 2026-11-29 (git: 85b1e723, b87eb27d, 76fa2ed3, dfb5f57f). No third-party text is known. Pending human review of German naturalness. The asset header now carries provenance and review fields; the loader reads only the "collocations" array, so the header is inert.

Engine: collocation entries already reach the flashcard deck through the vocabulary pipeline (ids start with col_). FlashcardEngine.collocationDeck, collocationSession and collocationProgress give a collocation-only session and a known/total count. Flashcard.slice is left alone because FlashcardScreen reads any non-null slice as "colloquial".

Not done: no screen offers a collocation session or shows the progress (visible UI, waits for the user's go). No new collocation content was authored.

## Cleanup pass (4 Dec 2026, Instinct)
- 750 -> 691 entries (first pass), 677 after the second pass: 47 duplicates (case and article insensitive), 4 exact matches of the existing vocab deck, 8 weak bare-pronoun entries dropped.
- 176 type tags corrected by rule (they drive the pillar mapping), 2 capitalisations fixed.
- Partnerwahl pins in CollocationPartnerBankTest updated to 691 / 553 tasks / 434 verb-final / 119 adjective-initial / 19 traps.
- German naturalness stays pending human review.
- Second pass: 14 near-duplicate variants dropped (same pattern, word-order or complement variants), 15 examples that did not contain their entry rewritten, 1 cue sharpened. Synonym-verb pairs (e.g. Anerkennung finden/erlangen) kept on purpose. Pins now 677 / 544 / 425 / 119 / 19.
