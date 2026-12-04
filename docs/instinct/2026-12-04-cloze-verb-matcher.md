# Cloze matcher for separable and strong verbs (2026-12-04, Instinct)
- New VerbClozeMatcher (domain-vocabulary): a single lowercase verb expression is matched against its real forms in the sentence: separable (finite form with the prefix later in the sentence, attached forms, zu-infinitive, participle), strong ablaut (er-form, preterite, Konjunktiv II, participle, imperative), inseparable strong verbs (verstehen -> verstand), weak separable verbs (einstellen).
- Only the finite or attached form is blanked; a separated prefix stays visible. About 120 strong verbs listed by hand.
- FlashcardEngine.makeCloze: exact phrase first (unchanged), then this matcher, then the old key-word fallback.
- Not covered: multi-word expressions (old fallback), ambiguous prefixes (durch-, über-, unter-, hinter-, wider-), imperatives beyond the listed forms.
- Compiles locally (domain-vocabulary). Tests VerbClozeMatcherTest UNCOMPILED until CI.
- Effect on shipped cards (UNVERIFIED): some cards previously blanked a prefix-matched word and will now blank the real verb form.
