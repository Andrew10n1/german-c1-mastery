# Collocation deck, 2026-12-04 (Instinct)

Status: engine only, no new visible UI. UNVERIFIED on device.

Provenance of assets/c1_collocations_bank.json (750 entries): the owner states it was written by one of his lanes (agents). Treated as self-authored by Instinct lanes, 2026-11-25/26, machine-written, LanguageTool corrections applied 2026-11-29 (git: 85b1e723, b87eb27d, 76fa2ed3, dfb5f57f). No third-party text is known. Pending human review of German naturalness. The asset header now carries provenance and review fields; the loader reads only the "collocations" array, so the header is inert.

Engine: collocation entries already reach the flashcard deck through the vocabulary pipeline (ids start with col_). FlashcardEngine.collocationDeck, collocationSession and collocationProgress give a collocation-only session and a known/total count. Flashcard.slice is left alone because FlashcardScreen reads any non-null slice as "colloquial".

Not done: no screen offers a collocation session or shows the progress (visible UI, waits for the user's go). No new collocation content was authored.
