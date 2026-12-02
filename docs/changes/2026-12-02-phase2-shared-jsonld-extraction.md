# Phase 2: share JSON-LD article extraction

**Date:** 2 December 2026

## Finding

`NativeArticleRepository.parse` and `leadImageFromHtml` independently scanned every `application/ld+json` script, parsed each payload with `JSONTokener`, expanded article objects and `@graph` entries, and collected the results. The two blocks were identical.

## Change

- Extracted the exact shared traversal into private `structuredArticles(html)`.
- Both article-body parsing and lead-image extraction now consume that same ordered list.
- Kept article-type recognition, malformed-script handling, `@graph` recursion, paywall checks, image URL validation, and HTML fallback behavior unchanged.
- Added a regression test with multiple JSON-LD script tags and a nested `@graph`; it checks that text parsing and lead-image extraction select the same publisher article.

## Validation

- Source assertions: 10/10 passed for the two call sites, one shared parser, retained recursive article traversal, and regression-test coverage.
- Existing tests for restricted structured articles, untyped data, publisher images, and HTML/OG-image fallback remain in place.
- The new Robolectric/JUnit test has not been executed locally. Gradle resolution, Kotlin compilation, and Android test execution remain CI-dependent.
