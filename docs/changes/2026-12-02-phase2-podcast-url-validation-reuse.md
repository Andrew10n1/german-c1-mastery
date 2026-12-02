# Phase 2: validate podcast feed links once

Date: 2 December 2026

## Finding

PodcastRssClient.parseRssReader called validHttpsUrl twice for transcript and enclosure links: once in the condition and again when assigning the accepted URL. Hostname validation resolves DNS through hostResolver and fails closed if any resolved address is not public. Repeating the lookup for the same URL wastes a resolver call and can produce an inconsistent result if the DNS answer changes between calls.

## Change

- Validate a transcript URL once, only when its MIME type is supported, and reuse the exact validated string.
- Check whether an enclosure is audio by MIME type or path before resolving its host; validate a qualifying URL once and reuse the result.
- Add a parser regression test with a deterministic resolver that records lookups independently for the audio and transcript hosts.

The URL policy, HTTPS requirement, host checks, allowed transcript MIME types, enclosure media rules, and parsed model values are unchanged. This only removes duplicate DNS resolution for the same link.

## Validation

- Source assertions confirmed both duplicate validation patterns are absent and each parser branch assigns the value returned by one validation call.
- The regression test asserts one DNS lookup per accepted transcript/enclosure host and verifies the accepted URLs are retained.
- Kotlin/Gradle tests were not run locally. CI remains the execution gate.
