# Machine review of 46 units and 110 coach cases (2 Dec 2026, Instinct)

STATUS: machine-reviewed, NO human sign-off. This is not a teacher review and is not a CEFR certification.
Method: `tools/qa/machine_review.py` (standard library, offline, deterministic). Heuristics only: LIX readability, sentence length, C1 marker counts, level-label leaks, placeholders, duplicate sentences, answer-position and length bias, case consistency.
References the heuristics are modelled on (not fetched or quoted here): CEFR Companion Volume descriptors for C1 (Council of Europe 2020), Profile deutsch C1 grammar and vocabulary inventories, LIX (Bjornsson 1968). Duden and DWDS usage checks were NOT run by this script.

## Units (46)
- Reading words: min 603, median 675, max 855
- LIX: min 42.7, median 53.400000000000006, max 66.1 (above 50 reads as difficult, above 60 very difficult)
- Avg sentence length: min 15.8, median 21.15
- Konjunktiv II markers per reading: median 3.0; passive markers: median 5.0; nominal forms: median 26.0
- Correct-option position (index: count): {0: 8, 1: 15, 2: 12, 3: 11}
- Findings: 1

- c1x-exp-02: reading LIX low for C1 42.7

## Coach evaluation cases (110)
- Verdicts: {'ACCEPT': 99, 'FLAG': 11}
- Categories: {'writing': 18, 'speaking': 16, 'grammar': 18, 'vocabulary': 16, 'reading': 14, 'listening': 14, 'mediation': 14}
- Findings: 0


## Resolutions applied on 2 Dec 2026 (Instinct, by spec intent, no human sign-off)
- writing-008, reading-004, reading-011: verdict PASS normalised to ACCEPT. A correct learner response carries no flags; adding flags would mark correct answers wrong and undo the 28 Nov fix. Review status stays ai-reviewed.
- 9 ACCEPT cases whose expectedFlags held evaluator watch-for notes (writing-015, speaking-009, speaking-011, grammar-007, vocab-006, vocab-009, vocab-015, listening-012, mediation-014): the notes moved to a new field expectedNotes and expectedFlags is empty, so expectedFlags always equals the judgment flags.
- vocab-001, vocab-007, vocab-012 keep their flags: they are ACCEPT with a recorded valid-alternative note by design.
- c1x-exp-02 (LIX 42.7 vs median 53.4) is left as is: it is the only unit under LIX 45; whether that is intended is unverified and needs an editorial decision.

What this does not show: linguistic correctness of every sentence, naturalness, factual accuracy of source claims, or that a human found the items fit for C1. Those rows stay "machine-reviewed, no human sign-off".
