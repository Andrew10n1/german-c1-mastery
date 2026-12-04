# Varied examples for polysemy recycling, 2026-12-04 (Instinct)

Status: engine only, no content, no UI. UNVERIFIED on device.

Recon: C1VocabCard has one exampleDe per card and no list of variants.

Change: FlashcardEngine.exampleForMeeting(base, extras, meeting) rotates through the card's own example and extra variants. missingExampleVariants tells how many more variants a word needs for TARGET_MEETINGS = 8 meetings without a repeat (the user said about 8 to 10).

Not done: no extra example data exists. New sentences must be self-authored or free-licence (CC BY, CC BY-SA, CC0, public domain) with provenance. Nothing stores or counts meetings per word yet.
