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
- Verdicts: {'ACCEPT': 96, 'FLAG': 11, 'PASS': 3}
- Categories: {'writing': 18, 'speaking': 16, 'grammar': 18, 'vocabulary': 16, 'reading': 14, 'listening': 14, 'mediation': 14}
- Findings: 15

- writing-008: PASS without flags
- writing-015: expectedFlags differs from judgment flags
- speaking-009: expectedFlags differs from judgment flags
- speaking-011: expectedFlags differs from judgment flags
- grammar-007: expectedFlags differs from judgment flags
- vocab-001: ACCEPT with flags valid alternative
- vocab-006: expectedFlags differs from judgment flags
- vocab-007: ACCEPT with flags valid alternative; 'abnehmend' or 'sinkend' would also be correct
- vocab-009: expectedFlags differs from judgment flags
- vocab-012: ACCEPT with flags valid alternative: 'ansteigen', 'anwachsen' also correct
- vocab-015: expectedFlags differs from judgment flags
- reading-004: PASS without flags
- reading-011: PASS without flags
- listening-012: expectedFlags differs from judgment flags
- mediation-014: expectedFlags differs from judgment flags

What this does not show: linguistic correctness of every sentence, naturalness, factual accuracy of source claims, or that a human found the items fit for C1. Those rows stay "machine-reviewed, no human sign-off".
