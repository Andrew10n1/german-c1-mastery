# Varied examples for polysemy recycling, 2026-12-04 (Instinct)

Status: engine only, no content, no UI. UNVERIFIED on device.

Recon: C1VocabCard has one exampleDe per card and no list of variants.

Change: FlashcardEngine.exampleForMeeting(base, extras, meeting) rotates through the card's own example and extra variants. missingExampleVariants tells how many more variants a word needs for TARGET_MEETINGS = 8 meetings without a repeat (the user said about 8 to 10).

Not done: no extra example data exists. New sentences must be self-authored or free-licence (CC BY, CC BY-SA, CC0, public domain) with provenance. Nothing stores or counts meetings per word yet.

Content batch (2026-12-04, Instinct): assets/c1_example_variants.json, 36 sentences for 10 multi-meaning words (halten 5, stellen 5, bringen 4, annehmen 3, aufgeben 3, vertreten 3, erreichen 3, ansetzen 3, Stelle 4, Rahmen 3). Self-authored by Instinct (machine-written), pending human review; no third-party text. Not loaded by any code yet. Each word still needs 8 to 10 meetings, so this batch covers 3 to 5 distinct sentences per word, and the rotation repeats after that.

Collocation bank provenance (assets/c1_collocations_bank.json, 750 entries): git history shows commits by the repo owner on 2026-11-25/26/29 (200-entry "Goethe collocation bank", +250 expansion, LanguageTool corrections). No commit or doc states who or what wrote the entries, and the file has no license or provenance field. Treated as UNVERIFIED: not licence-clean, not to be expanded or shipped as a deck until authorship is established.
