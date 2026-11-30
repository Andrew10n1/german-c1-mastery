# Change log, 30 November 2026: rights-protected sources keep an in-app route

## The bug

Commit `44b2f4a3` routed every article-like Entdecken source to the native
reader and rewrote the routing comment to say that `preferOriginal` cards "also
read in-app". The documented contract underneath had not changed:
`NativeArticleRepository.load()` still refuses those resources with
`require(!resource.preferOriginal)` — their graphics, interactions or rights
notes must be consumed at the publisher, and no text-reduced copy may be shown.
`ArticleImageEnricher` and `AuthenticArticleLessonEngine` exclude them for the
same reason.

So after `44b2f4a3` every tap on a `preferOriginal` article-like source ended
in the reader's failure state, "Nicht als Volltext verfügbar", while the card
promised "Lesen" and the comment promised in-app reading. The catalog flags
four article-like definitions — the `bpb-online-feed` and `quarks` feeds, whose
parsed items inherit the flag, and the curated `bpb-zahlen-fakten` and
`destatis-visualisiert` infographic cards.

## The fix

- `ExploreScreen.kt`: the click handler now asks one pure routing function,
  `exploreOpenRoute(resource)` (`ExploreOpenRoute`), instead of open-coding the
  format `when`. Article-like sources whose text may be reproduced open the
  reader; `preferOriginal` ones open the in-app study card
  (`ResourceStudyCard`), which shows the curated German description with
  `TappableGermanText`, the access note and a primary "Original öffnen
  (extern)" button. The provider page stays the only route to the full text,
  so the rights contract is untouched; §47.19 is still satisfied with an
  in-app surface rather than a bare link-out.
- The routing comment and the function's KDoc now state that split, including
  why the reader must not receive these sources.
- `actionLabelFor` / `actionIconFor`: a `preferOriginal` article-like card
  reads "Lernkarte" with the LEARN icon instead of "Lesen" with the READING
  icon, so the affordance matches the surface that opens.
- `ResourceStudyCard`: the LERNKARTE standfirst is format-aware — video keeps
  "kein Video-Transkript", every other resource now reads "kein Volltext der
  Quelle" (podcasts previously got the video wording too).

## Tests

- `VisualSourceBatchWiringTest.rightsProtectedArticlesOpenTheStudyCardNeverTheRefusingReader`
  (new, existing test file): `bpb-zahlen-fakten` routes to the study card as
  VISUAL_MAGAZINE and as a synthetic ARTICLE, the same source with
  `preferOriginal = false` routes to the reader, `NativeArticleRepository.load`
  still fails on it, and the podcast/video routes are unchanged. It fails on
  the pre-fix routing, which sent both article formats to the reader.
- `scripts/repo_consistency_check.py`: new `check_prefer_original_route` —
  fails when the routing branch is missing (the drift this change repairs) or
  when the repository drops its `preferOriginal` guard.
- `scripts/test_repo_consistency_check.py`: four tests (kept routing is clean,
  pre-fix routing warns, removed guard warns, the real repo is clean).

## Docs

- `docs/qa/audits/immersive-content-learning-audit.md`: dated status update in
  §3.4, corrections on P1-2 and on the "catalog items open externally" finding,
  and a dated correction under Fix 4.
- `docs/qa/master-spec-traceability.md`: dated note in the §47.5 row.

## Verification

Ran in this workspace: `npm run lint`, `npm test` (includes the four new
consistency tests and `check_prefer_original_route` against the real tree),
`npm run build`.

Not verified: the Kotlin test was not executed. `./gradlew
:app:compileDebugUnitTestKotlin` was started on this 8 GB workspace with a 4 GB
Gradle heap and was stopped after more than ten minutes without producing a
result, so `rightsProtectedArticlesOpenTheStudyCardNeverTheRefusingReader` and
the screen change are written but not compiled here. The emulator cannot run
either (no KVM), so no screenshot evidence exists for this change.
