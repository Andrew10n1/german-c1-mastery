# Phase 2: reuse the parsed podcast enclosure URI

Date: 2 December 2026

## Finding

`PodcastRssClient.parseRssReader` parsed an enclosure URL once to inspect its
path extension, then passed the original string to `validHttpsUrl`, which
parsed the same URI again before host and DNS validation. The extra parse was
unnecessary for every qualifying enclosure.

## Change

- Added a private `parseUri` helper and a private URI overload of
  `validHttpsUrl`; the existing public `validHttpsUrl(String)` signature is
  unchanged and delegates through the same parser.
- The enclosure branch now reuses the already-parsed URI for both path-based
  audio detection and HTTPS/public-host validation.
- Preserved path-only extension detection, audio MIME qualification, URL
  trimming, HTTPS/credential/port/local-host checks, public-address validation,
  DNS resolver behavior, and the exact returned URI string.
- No podcast model, playback, content, or public API behavior changed.

## Existing regression coverage

- `PodcastRssClientTest.enclosure mp3 substring in query does not count as audio`
  continues to cover path-based rather than query-string extension detection.
- `PodcastRssUrlValidationTest.feedParserResolvesEachTranscriptAndEnclosureHostOnlyOnce`
  covers one DNS lookup per accepted enclosure/transcript host.

## Validation

- Source assertions verify that the enclosure URI is parsed once and reused,
  the public string validator remains, and all validation branches remain.
- The existing Kotlin tests were not run locally. No Gradle resolution or
  compilation is claimed.
