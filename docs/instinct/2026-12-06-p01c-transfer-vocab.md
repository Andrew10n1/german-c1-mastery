# P0.1c + P0.2: transfer recall, vocab recall, resource classes (6 Dec)

w1-cum48: VISUAL_TRANSFER now requires typed recall, optional model-answer
reveal, self-check (Sitzt / Noch unsicher); onComplete fires only after
interaction, so the existing beat-completion channel persists it as Practised
(P0.1a semantics) - no new sink needed. MascotTyping out of VisualProductionBeat.
w2-brief-ab: ExploreResourceClass (FULL_IN_APP / EXTERNAL_WITH_SUPPORT /
PREVIEW_ONLY) derived from the open route; VocabWordCards recall-then-reveal
with self-rating via optional onRate (host SRS wiring is VisualSessionBeat,
UI worker lane). Conflict in VocabWordCards resolved (vocabscene superseded).
UNCOMPILED locally; CI is the compiler.
