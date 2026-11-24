# Change log, 24 November 2026 (Europe/Berlin): source loading

## Implemented, CI-verified, not device-verified
- Article reader: `NativeArticleRepository.articleObjects` no longer throws when a JSON-LD object has no `@type` (null-safe). Two tests added (`NativeArticleExtractionTest`).
- Feeds: `GermanLearningResourceDiscovery` no longer rejects feeds over 1 MB. Feeds up to 8 MB are read and, above 1 MB, cut at the 60th `</item>` and closed (`truncateFeedAtItemBoundary`, `FeedTruncationTest`). Measured sizes on 24 Nov: Deutschland3000 1,648,946 bytes, SWR2 Wissen 3,175,637 bytes.
- Topic images: the image warm-up no longer depends on the article body parsing (`NativeArticleRepository.leadImage`), and Entdecken cards are filled from each publisher's own declared og:image after a refresh (`MainViewModel.enrichExploreImages`, first 16 article resources, publisher credit kept, no stock images). Two tests added.

## Verification
- GitHub Actions on the branch: Android CI, Android quality and card screenshots passed on 84b6e6c (reader + feeds). The image commit 408863f was checked by the same workflows at merge time. No Android build or device was available to the agent, so none of this was run on a phone.

## Not done (remaining scope)
- Visual learning inside source-based sessions. Article and media beats show at most the publisher lead image; the 36 unit visual decks only open on unit beats. Diagram or concept visuals that match an article's topic are not implemented, and nothing is invented for articles by design (AuthenticArticleLessonEngine honesty bars).
- Device check of the reader on the article that failed for the owner, and of Entdecken feeds and images.
- Earlier completion reports (`docs/qa/ws09-final-verification.md`, 23 Nov) said mission feeds were "live-verified" from HTTP 200 only, and listed 63 failing tests as pre-existing; they did not test the Entdecken screen.
