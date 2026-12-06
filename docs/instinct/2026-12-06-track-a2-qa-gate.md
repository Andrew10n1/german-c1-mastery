# Track A2: QA gate on the hide-AI switch (6 Dec 2026)

`RealReadingReplacementStore` now flips a unit to its real human-authored text
only when the replacement passes the same QA bars
`C1ContentExpansionIntegrityTest` enforces pool-wide: 600..900 words, at least
three four-option items, option-length spread within 1.8x, longest option
correct in at most a third of the items. The gate fails closed.

Current pilot entries (s0-diagnose, s4-challenge, s4-ethics) fail the bars
(889-932 words, spread up to 4.7x, longest option correct in 8 of 9 items), so
no unit flips until the stronger generation + rubric review pass lifts the
items (owner directive via Main, 6 Dec 2026). `C1ContentExpansionIntegrityTest`
is unchanged: with zero flips its invariants hold exactly as on rc-7.
