# Media surfaces: native video frame, real waveform, atmospheric article hero

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

Date: 28 Nov 2026

## Why

A visual review of the three media surfaces found each one inspected only through its
weakest state: the article shot had no source image, the audio cover was typographic
with no waveform, and the only video screenshots were the external-source fallback.
The code for all three existed but nothing had rendered the strong state.

## What changed

- `VideoLearningPlayer` — the native theatre now opens on the topic photograph. The stage
  draws `video_poster` (credited domain hero, labelled "THEMENBILD") behind the `PlayerView`
  and hands the frame over 280 ms after playback starts; under reduced motion the handover
  is instant. The header pills moved into a `FlowRow`, because at 390 dp the pair
  "Native Wiedergabe" + "Kein geprüftes Transkript verfügbar" forced the column to 410 dp
  and pushed the seek bar 30 px off both edges. `VideoNativeFrameRenderTest` renders the
  player with a policy-approved direct stream (`dw.com`, `.m3u8`), asserts the native
  theatre ("Native Wiedergabe", seek, elapsed, play/pause, speed, fullscreen), asserts the
  external fallback does **not** appear, asserts the poster exists and asserts that the
  seek bar and the long caption pill stay inside the screen width. Captures:
  `build/screenshots/video_native_theatre_390.png` and `..._1280.png`.
- `PodcastTranscriptPlayer.ListeningTimeline` — `private` → `internal` so the widget can
  be rendered directly. `ListeningTimelineRenderTest` covers both halves: with real RMS
  samples the timeline announces and draws a live level; with the amplitude meter
  detached it stays a plain scrubber with chapter ticks and never claims a level.
  Captures: `podcast_waveform_live_390.png`, `podcast_waveform_quiet_390.png`.
- `EditorialCoverPanel` — editorial covers without publisher artwork now carry warm app-drawn
  artwork behind the title, matching the reference's warm artwork rather than a flat field;
  a feed-supplied image still wins and is labelled as the publisher's. App-made decoration:
  no publisher credit is implied. `PodcastCoverArtworkRenderTest` renders the no-artwork
  case, asserts `podcast_cover_artwork` is present and the publisher-image path is absent;
  capture `podcast_cover_artwork_390.png`.
- `ArticleReader` — the `article_atmospheric_hero` fallback already existed but had only
  semantics coverage. `ArticleHeroRenderTest` renders an article whose source supplies no
  image, at 390 dp and 1280 dp, asserts the credited app photograph and its
  "APP-GRAFIK · NICHT VOM ANBIETER" label, asserts it never overflows the column, and
  captures `article_hero_390.png` / `article_hero_1280.png` for inspection.

## Follow-up after inspecting the first captures

The first video capture exposed two defects the semantics test could not see: the caption
pill and seek bar hung 30 px outside a 390 dp screen, and the stage was a black rectangle
while the stream prepared. Both are fixed above; the poster is honest about what it is —
the topic photograph, not a decoded frame.

## Second pass: the waveform was drawn off the canvas

Inspecting `podcast_waveform_live_390.png` showed the live bars cut flat along the bottom
edge. `ListeningTimeline` drew them from a 62% baseline with a 16 dp half-height on a
32 dp canvas, so the lower half of every bar fell outside the 35.8 dp limit. The geometry
is now one helper, `waveformBarSpan(heightPx, amplitude)`: bars centre on the playhead line
and reach at most 42% of the height each way, rounded caps included. The render test asserts
the span for amplitudes 0, 0.01, 0.5 and 1 stays inside the canvas, so the clipping cannot
return silently.

## Limits, stated plainly

- Robolectric has no media codecs, so the native video tests prove the frame and chrome
  compose, not that pixels decode. Decoded playback still needs a device run.
- The live waveform requires `RECORD_AUDIO` (declared in the manifest) and an attached
  amplitude meter during playback. Without it the player shows the calm scrubber by
  design; no amplitude is invented.
