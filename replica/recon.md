# Recon: Lingvist vocabulary features (feature-only, clean-room)

Purpose: learn which vocabulary features are worth adding to our own trainer.
Scope: functional features only. No screenshots, no visual design, no copied
layout, copy or assets. The dark-mode UI is designed for our app separately.

## Scope (proposed, not yet confirmed by owner)
1. App: Lingvist, web and mobile, German course.
2. Slice: vocabulary core loop (placement, deck building, review, custom decks).
3. For: our in-app vocabulary trainer, not a clone of Lingvist.

## Sources
| source | URL | gives us |
| --- | --- | --- |
| Lingvist German course page | https://lingvist.com/course/learn-german-online/ | positioning, placement claim |
| Lingvist custom decks help | https://lingvist.com/help/how-to-create-custom-decks/ | custom deck flow |
| Lingvist custom decks blog | https://lingvist.com/blog/create-your-own-vocabulary-courses-with-custom-decks/ | custom deck flow, translations |
| Lingvist "Why do I see new words?" | https://lingvist.com/help/why-do-i-see-new-words/ | new-word ordering |
| App Store listing | https://apps.apple.com/us/app/lingvist-learn-languages-fast/id969093402 | pitch, frequency claim |

Caveat: the help pages may be dated. No current official page on a placement
test was found. Verify before relying on it.

## Feature flow (text only, no screens)
- **F01 Placement:** user is placed at a level from a vocabulary check (claimed on the course page; details not found publicly).
- **F02 New-word order:** common words are introduced first (App Store and help page).
- **F03 Custom deck:** user creates a deck from a typed word list, from pasted text, or from an uploaded image or text file. The app pulls words from the content. Words can be edited: pick another example sentence, write your own, add your own translation.
- **F04 Review:** spaced repetition with flashcards.

## Data model (inferred, feature level)
- Deck: id, owner, language, name, words[].
- Word: expression, translation, example sentence, source (library | custom), frequency rank.

## What we already have (from our code)
- Frequency ranking: `VocabularyFrequencyRanker`, `rankOf` in `FlashcardEngine`.
- Saved words from reader/video/audio: `FlashcardEngine.fromSavedWord`, `mergeDecks`.
- Leitner SRS with cloze and typed answers.

## Correction (11 Dec 2026)
An earlier version of this map said placement and frequency onboarding were not built. That was wrong:
- A general pre-course placement quiz exists (`PlacementScreen`, `PlacementEngine`). It is grammar-level, not vocabulary.
- Frequency ordering is already in the flashcard session (`FlashcardScreen` passes `rankOf` into `buildSession`) and in the coverage view (`VocabCoverage.curve`).

## Gaps (what to build, our own design)
- Vocabulary-specific placement: no know/don't-know sweep over frequency bands. Coverage was only estimated from cards the learner had already rated.
- Custom-deck import from a pasted list: not built. Our saved-word path is manual, one word at a time from a text.

## Rules applied
- No Lingvist source code, bundles, private APIs or network calls read.
- No screenshots saved; no visual copy.
- Any generated sentence or translation in a custom deck is labelled "modellgeschätzt" (owner rule 1).
- Content for placement and frequency comes from our own sourced material.

## Size
- Placement check: M.
- Frequency onboarding: S.
- Custom-deck import: M (needs a sourced-sentence rule, or model-estimated labels).

## Next step
Owner to confirm the scope (placement + frequency, import, or dark UI), then `/replica-architect` if a schema is needed. Visual design goes to our own design work, not to a clone.
