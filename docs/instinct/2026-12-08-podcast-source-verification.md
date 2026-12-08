# Podcast source verification (8 Dec 2026)

Scope: the five sources the handover calls "unverified" (Uni Innsbruck, Bundestag Mediathek, media.ccc.de, tagesschau, LNP aktuell;
see `2026-12-07-podcast-catalogue.md` and `2026-12-08-handover-next-steps.md` §3.1). Checked live on 8 Dec 2026 from the build
sandbox through the agent proxy (TLS verified, browser-like User-Agent as the app sends). Nothing was listened to.

Finding about the premise: on current main none of the five exists as a `needs_verification` card any more. The 8 Dec update in the
catalogue doc removed the five link cards (uibk, bundestag, ccc, tagesschau, lnp_aktuell) and the shipped catalogue asset contains no
`needs_verification` entry. Two of the five already exist as playable catalogue feeds in `PodcastFeedCatalog` (`lnp`, `ts_20`,
`tagesschau_100s`). The other three (Innsbruck, CCC, Bundestag) are in no feed list. So this is a verification of the candidate
sources, not of cards in code. No code was changed.

## Results

| Feed | Status | Newest episode | Enclosure type | Audio host (redirects) | Transcripts | Issue |
| --- | --- | --- | --- | --- | --- | --- |
| Zeit für Wissenschaft (Uni Innsbruck). Real RSS: `https://www.uibk.ac.at/downloads/c115/zeit/zeit_mp3.xml` (found via the "Das Abo" page; 1 redirect to `www2.uibk.ac.at`). `zfw-3.atom` is Atom with image enclosures only and is not usable. | 200, valid RSS, lang de-at, 57 items, `<copyright>CC BY 3.0 AT` | Thu 4 Jul 2024 (ZfW_056 "Gehen") | audio/mpeg, 57 of 57 | `www2.uibk.ac.at`, 0 redirects, HEAD 200 audio/mpeg | none in feed (0 `<podcast:transcript>`) | (1) Enclosure URLs in the feed are `http://`; `PodcastRssClient.validHttpsUrl` rejects non-https, so every episode would be dropped (same path over https answers 200, so a fix needs an https rewrite in the client, not a URL change). (2) Stale: nothing since July 2024. (3) Licence per feed is machine-readable (CC BY 3.0 AT) but nothing here proves it covers every episode. needs-owner. |
| media.ccc.de audio feed `https://media.ccc.de/podcast-audio-only.xml` | 200, valid RSS, 2122 items, 8.5 MB, no `<language>` | Thu 3 Dec 2026 (items are oldest first, 2003 to 2026) | audio/mpeg 2121, audio/opus 1 | `cdn.media.ccc.de`, 1 redirect to `us.mirror.ionos.com` (HEAD 200 audio/mpeg) | none in feed | (1) Mixed English and German (first 100 recent talks: 68 eng, 32 deu), no language tag in the feed. (2) Licence is not machine-readable: feed copyright is "see video outro", and the public API returned no `license` field for 12 sampled events. (3) 8.5 MB feed on a phone and oldest-first order; the app would need a cap. (4) Nothing to confirm "CC BY 4.0 for recent talks". needs-owner (licence per talk), and also needs a German-only filter. |
| Bundestag Mediathek `https://www.bundestag.de/mediathek` | Page 200 (HTML). No podcast or audio RSS found. Site RSS feeds exist (`aktuellethemen.rss` etc., 200) but carry news items with 0 enclosures | n/a | n/a | n/a | Live subtitles exist for all Parlamentsfernsehen broadcasts, but no per-video subtitle file link was found | There is no feed to wire. Playback would be per-debate page links or the Mediathek player. Terms were not re-read (still only the search summary). needs-owner: decide link-only. |
| tagesschau 20 Uhr (audio), catalogue id `ts_20`: `https://www.tagesschau.de/multimedia/sendung/tagesschau_20_uhr/podcast-ts2000-audio-100~podcast.xml` | 200, valid RSS, lang de, 25 items | Mon 7 Dec 2026 | audio/mpeg 25 of 25 | `tagesschau-podcast.ard-mcdn.de`, 0 redirects, HEAD 200 audio/mpeg | none (0 `<podcast:transcript>`) | Works. Host is a public https host so the client accepts it; `ard-mcdn.de` is also on the `VideoSourcePolicy` direct-media list. No transcript, so listening use needs ASR or a link-only card. Licence/terms not re-read (ARD terms restrict copying; stays stream/link). |
| tagesschau in 100 Sekunden (audio), id `tagesschau_100s`: `.../tagesschau_in_100_sekunden/podcast-ts100-audio-100~podcast.xml` | 200, valid RSS, lang de, 1 item | Tue 8 Dec 2026 | audio/mpeg | `tagesschau-podcast.ard-mcdn.de` | none | Works; the feed holds only the latest episode (1 item). |
| Logbuch:Netzpolitik (current), id `lnp`: `https://feeds.metaebene.me/lnp/mp3` (also reached by `logbuch-netzpolitik.de/feed/mp3`, which redirects to it) | 200, valid RSS, lang de, 568 items, 7.3 MB | Sat 28 Nov 2026 (LNP565) | audio/mpeg 568 of 568 | `logbuch-netzpolitik.de/podlove/file/...`, 1 redirect to `media.metaebene.me` (HEAD 200 audio/mpeg) | Yes: 537 of 568 items carry `<podcast:transcript>` (text/vtt and application/json); the LNP565 VTT URL answers 200 text/vtt | Works and is the best of the five for listening plus transcript. Feed `<copyright>` is only "Metaebene Personal Media"; the CC BY-NC-SA claim in the old notes is not in the feed (not confirmed). The transcripts are said to be machine-made, so label them as such. 7.3 MB feed. |

## Allowed-host check (app rules)

- Feed episodes: `PodcastRssClient.validHttpsUrl` accepts any https URL on port 443 that is not localhost, `.local` or a private literal
  address; there is no per-host allowlist for catalogue feed audio. So the hosts above pass, with one exception: Innsbruck's
  `http://` enclosures fail (https only).
- `ContentTrustGate.trustedAudioHosts` (missions) is a separate allowlist. Registered feeds are trusted by feed id, so adding a feed
  to `PodcastFeedCatalog` does not require host entries; the hosts in this table were not added to that list and need no change for
  the podcast screen.
- `VideoSourcePolicy` (video only): `ard-mcdn.de`, `swr.de`, `deutschlandfunk.de` are direct-media hosts. `uibk.ac.at`, `ccc.de`,
  `metaebene.me`, `bundestag.de` are on neither list; irrelevant for audio, relevant only if a video feed were added.

## Decisions for the owner

1. Innsbruck: stale since July 2024 and http-only enclosures. Wire only if you want the archive (57 older episodes); it needs an
   http-to-https upgrade for enclosures, to be tested first. Licence per feed is stated as CC BY 3.0 AT.
2. CCC: cannot confirm any per-talk licence from the API and the feed mixes languages; stays link-only unless you accept the
   feed-level "see video outro" notice and a German filter.
3. Bundestag: no feed; stays link-only to the Mediathek.
4. tagesschau and LNP are already playable in the catalogue. They were checked, work, and nothing needs fixing. Only LNP has
   published transcripts.

No feed URL was found dead or wrong, so no URL changed and nothing was removed.

## Not verified

- No audio was played; HEAD requests only (status and content type, `len=0` is a HEAD artefact). No device or emulator check.
- Licence wording on each publisher site was not re-read, except the Innsbruck feed copyright field.
- Bundestag terms of use and per-debate audio availability.
