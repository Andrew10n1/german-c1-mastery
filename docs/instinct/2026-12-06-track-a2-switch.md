# Track A2: per-unit hide-AI switch (6 Dec 2026, Instinct)

- RealReadingReplacementStore (data-app): serves a human-authored reading replacement
  only when the unit's entry brings BOTH the real text and valid comprehension items
  (owner's quality bar: a real text without exam-style items is not a replacement).
- C1CurriculumRepository flips unit.content.reading/readingTitle/readingProvenance/
  readingQuestions at load; session beats, quiz pool and the long-reading player all
  read the same content, so one flip covers every surface. Fails closed.
- Active for the 3 pilot units (s0-diagnose, s4-challenge, s4-ethics); the other 43
  flip when their items pass the QA rubric step.
