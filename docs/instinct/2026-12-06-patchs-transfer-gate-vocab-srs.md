# patch S: TRANSFER gate + vocab SRS wiring (6 Dec)

w3-patchS on c4062450, applied clean. TRANSFER generic Weiter is gated until
the recall self-check fires; VocabWordCards onRate forwards to SRS via exact
normalized phrase match (matchVocabCardId/forwardSrsRating in BeatKit.kt).
KNOWN GAP (verified in assets): pilot unit expressions are long
"sentence - explanation" frames, curriculum card expressions are short
collocations; 0 of 312 pilot words exact-match, so per-card SRS ratings from
the pilot vocab beat do not fire yet. No cheap honest content fix; recall UI
works, beat completion still records Practised, no fake ratings. Content
backlog: link pilot frames to card ids.
