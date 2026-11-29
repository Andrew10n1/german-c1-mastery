# Video sources — live-check verdicts and N1 (28 Nov 2026)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **N1 commit SHA:** the provider-embed fallback (N1) landed at `1d676e71`. This dated record
  is otherwise accurate as written.

Dated record of the per-source video verdicts gathered 28 Nov 2026 and of
the N1 change (Failed → provider embed) that landed with them. Nothing here
claims a check that did not happen.

## What the resolver needs

`ZdfVideoStreamResolver` fetches the publisher page and extracts the first
`VideoObject.contentUrl` from `application/ld+json`; `VideoSourcePolicy`
accepts it only if the path ends `.mp4` / `.webm` / `.m4v` / `.mp3` / `.m3u8`
and the host is in `APPROVED_DIRECT_MEDIA_HOSTS`. A stream that exists
somewhere else (e.g. a publisher's own media API) does not count unless the
page publishes it as a `VideoObject.contentUrl` on a permitted host.

## Fetch outage in this pass

Direct page fetches were not possible in this environment: `browser.open`
failed with `destination_unavailable` for the DW RSS feed, the tagesschau
RSS feed, the SWR Landesschau page and the ZDF Terra X page (URLs verbatim
from the repo). `browser.search` worked, so the verdicts below rest on
search-index evidence plus repo code read live at HEAD — not on a fetched
page. A live page/device re-check is still needed per source.

## Per-source verdicts (28 Nov 2026)

| Source | Verdict | Evidence |
|---|---|---|
| DW (dw.com) | Native PLAUSIBLE, not proven | Indexed DW video shows an HLS master manifest on `hlsvod.dw.com` (`…/sonderen20261026_TheDip72_,…,.mp4.csmil/master.m3u8`); the host suffix-matches permitted `dw.com` and the path ends `.m3u8`, so if a dw.com page published it as `VideoObject.contentUrl` the resolver would go native today. No evidence dw.com pages publish such a `contentUrl`. Live page check still required. |
| SWR (swr.de) | UNVERIFIED | No stream evidence found; page fetch failed. `swr.de` is in both allowlists, so a compliant `contentUrl` would go native; whether SWR pages publish one is unknown. |
| ARD (ardmediathek.de) | UNVERIFIED for the resolver path | HLS exists via ARD's own media API (tested live manifest `https://daserste-live.ard-mcdn.de/daserste/live/hls/int/master.m3u8`; `ard-mcdn.de` is a permitted host), but the resolver reads `VideoObject.contentUrl` from page HTML, for which there is no evidence. |
| tagesschau.de | UNVERIFIED, gated by N2 | Same ARD-HLS evidence; no `VideoObject` evidence. Also `tagesschau.de` is not in `APPROVED_EMBED_HOSTS` at HEAD, so today it resolves to `EXTERNAL_FALLBACK`. Adding it is design-prep diff N2, not done here. |
| deutschlandfunk.de | UNVERIFIED | No live evidence gathered. Code facts only: in `APPROVED_DIRECT_MEDIA_HOSTS` but not in `APPROVED_EMBED_HOSTS` at HEAD (only `deutschlandfunkkultur.de` is), so DLF video items resolve to `EXTERNAL_FALLBACK` today; adding it is diff N2. |
| YouTube | Cannot go native (code-verified) | `youtube.com` is in neither allowlist and no YouTube CDN host is permitted; native playback would require stream extraction, which the policy forbids. Curated entries are channel URLs, so even the nocookie WebView rewrite cannot apply. Fallback stays honest: static cover + "Beim Anbieter öffnen". |
| ZDF (zdf.de) | Native proven by prior evidence; not re-verified here | Prior device test resolves a Global Politix URL to HLS and plays; unit test proves the `.m3u8` pattern. Page fetch failed in this pass. |
| SRF (srf.ch) | BLOCKED — cannot go native (code-verified) | Approved embed host but absent from `APPROVED_DIRECT_MEDIA_HOSTS`. Native needs a verified SRF CDN host first; do not guess it. After N1 the failure case at least becomes the provider embed. |
| ARTE (arte.tv) | BLOCKED — cannot go native (code-verified) | In neither allowlist at HEAD. Would need `arte.tv` in embed hosts and a verified ARTE CDN host in the direct-media list and verified `VideoObject` markup — all three unknown. |

## N1 — Failed → provider embed (landed with this record)

Design-prep 02 diff N1, taken 28 Nov 2026 under the user's blanket
authorization to complete the work: when resolution fails and
`decision.mode == PUBLISHER_EMBED`, `VideoLearningPlayer` now renders the
provider embed (`PublisherMediaPage`, height 260) + "Vollbild" action +
`decision.reasonDe`, instead of a dead-end error view. Other failures keep
the unchanged error/offline view. The dead standalone `PUBLISHER_EMBED`
branch was removed (prep D4; N1 and D4 are one change). The WebView path is
the provider embed; it is not called immersive anywhere. Verification of
N1 needs a unit test run and a device pass (Failed → embed on an approved
page, e.g. SRF; Failed → error preserved for non-embed decisions) — CI is
the arbiter.
