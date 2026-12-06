# patch R: honest Viewed note + STORY comprehension (6 Dec)

w3-patchR (vs aa720cd8), applied on f76a1e17 after a first atomic-failure
retry; clean. Passive beats show "Zaehlt als angesehen, nicht als geuebt"
(beat_continue_viewed_note); VISUAL_STORY gains one comprehension question
whose first answer is the Practised evidence (StoryComprehensionQuestion,
story_quiz_* tags); 9 tests in VisualStoryBeatInteractionTest. TRANSFER
bottom-continue gating and vocab onRate SRS wiring follow in worker 3's next
patch on f76a1e17. UNCOMPILED locally; CI is the compiler.
