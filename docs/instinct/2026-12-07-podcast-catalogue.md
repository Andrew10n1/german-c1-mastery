# Podcast catalogue: licence verification notes (7-8 Dec 2026, Instinct)

Asset: `app/src/main/assets/podcasts/podcast_catalogue.json` (22 entries, 9 shows). Loader and rules:
`data-app/.../audio/PodcastCatalogue.kt`. Screen: `app/.../ui/screens/PodcastsScreen.kt` (Studio tile
"Podcasts", route `podcasts`).

Owner decisions of 7 Dec 2026 that this follows (`2026-12-07-owner-decisions.md`): ASR transcripts for podcasts
without published text are allowed when labelled "KI-generiertes Transkript"; share-alike sources and Bundestag
Mediathek terms are allowed with source and licence shown. Nothing is copied into the APK: audio is streamed
from Wikimedia Commons / archive.org; the catalogue holds metadata only.

## How verification was done (and its limit)

The sandbox reaches only archive.org, commons.wikimedia.org and github.com. Every "verified" entry was therefore
checked against **primary metadata of those two hosts, via their APIs, on 7 Dec 2026**. No audio was listened to
(the sandbox cannot play audio), so nothing here says anything about audio quality, the spoken language of a
file beyond its title/description, or the real difficulty. The difficulty notes are labelled "modellgeschätzt" in
the app and are based on format and topic only.

Re-run the checks any time (needs network):

    python3 -I scripts/check_podcast_catalogue_commons.py app/src/main/assets/podcasts/podcast_catalogue.json
    python3 -I scripts/check_podcast_catalogue_archive.py app/src/main/assets/podcasts/podcast_catalogue.json

Both scripts compare licence, file size, duration and stream URL with the live API and print OK or BAD per entry.
On 8 Dec 2026 all 12 Commons entries and all 5 archive.org entries printed OK.

## Verified entries (17)

| Show | Entries | Licence | Evidence |
| --- | --- | --- | --- |
| Forschergeist | FG001, FG002, FG003, FG019, FG073, FG086 | CC BY-SA 4.0 | Commons API `extmetadata.LicenseShortName` = "CC BY-SA 4.0", `LicenseUrl` https://creativecommons.org/licenses/by-sa/4.0; artist and source URL (forschergeist.de) from the same record. These six are the whole Commons `Category:Forschergeist` audio set (the category was listed through the API; there are no more audio files in it). |
| Logbuch:Netzpolitik | LNP047, LNP102, LNP103, LNP104 | CC BY 3.0 DE | archive.org metadata field `licenseurl` = http://creativecommons.org/licenses/by/3.0/de/ on the item (stored as https in the catalogue; same document). Uploader account is the producer's (Metaebene). archive.org holds several duplicate items for LNP102/103 (two carry a wrong "LNP092" title); the catalogue uses the item whose title and file name match the episode. |
| Fokus Europa | FE004 | CC BY 3.0 DE | Same method on item `fe004-das-europaeisc` (show name taken from the logo file in the item). |
| Meine Wende, Unsere Einheit (ZDF) | Folgen 10, 22, 31, 36, 52 | CC BY-SA 2.0 DE | Commons API: licence "CC BY-SA 2.0 de", artist "ZDF", `restrictions` = "personality" (personality-rights marker, shown as a warning in the app). The category has 68 files (videos and thumbnails); five short or medium videos are listed. |
| Terra X clips (ZDF) | "Meinungsfreiheit und Demokratie" | CC BY 4.0 | Commons API record; in `Category:Terra X`, which has only this one video (plus images). 81 s clip, produced by ZDF/Tivi/logo!. Commons description is English; the spoken language was not checked. |

Per entry, `durationSec` and `audioBytes` come from the same API records (archive.org: length of the original
FLAC/Ogg, because the VBR MP3 length that archive.org stores is unreliable).

How each is handled in the app:
- Forschergeist, LNP, FE004: in-app stream with the existing `PodcastPlayerCard` (audio URL = Commons upload file
  or archive.org download). Transcript status "KI-Transkript möglich": no published transcript was found or could
  be verified; the learner may create a local Whisper transcript (existing consent flow).
- Meine Wende and Terra X: the files are **video** (WebM, 41 MB to 234 MB). The app does not stream a video file for
  its sound (untested on device, and it would move up to 234 MB); it shows licence and attribution and links the
  Commons file page. Follow-up: device-test audio-only playback of WebM and then enable streaming.

## Link cards that need verification (5)

These carry no licence, no audio URL and no transcript; the app shows "Lizenz nicht geprüft" and opens the
publisher page in the browser. The sandbox could not reach any of these hosts (proxy 403), so nothing about their
terms was read.

| Card | Page | What is open |
| --- | --- | --- |
| Zeit für Wissenschaft (Universität Innsbruck) | https://www.uibk.ac.at/podcast/zeit/ | A search summary says the episodes are CC licensed (CC BY 4.0 claimed); not confirmed. Audio URLs not verified, so no stream and no ASR yet. Owner allows ASR for this show once the licence and stream URL are confirmed. **DROPPED 8 Dec 2026 (owner): replaced by the premium sources in `2026-12-08-premium-sources.md`.** |
| Bundestag Mediathek | https://www.bundestag.de/mediathek | Terms known only from a search summary (attribution "Deutscher Bundestag", no alteration, non-commercial/educational). Owner allows the terms; confirm the live wording and whether audio/subtitle files can be linked per debate. Political-content warning is shown. **DROPPED 8 Dec 2026 (owner): replaced by the premium sources in `2026-12-08-premium-sources.md`.** (Bundestag speaking prompts are a different feature and stay.) |
| media.ccc.de | https://media.ccc.de/ | Licence is set per talk (recent talks CC BY 4.0 per search summary, older ones BY-NC-ND). Needs per-talk verification via its API. **DROPPED 8 Dec 2026 (owner): replaced by the premium sources in `2026-12-08-premium-sources.md`.** |
| tagesschau | https://www.tagesschau.de/ | Search summary says selected clips are CC BY-NC-ND; current status and subtitle availability unverified. |
| Logbuch:Netzpolitik, current episodes | https://logbuch-netzpolitik.de/ | The four early episodes above are verified; the current feed is reported as CC BY-NC-SA 3.0 DE (search summary only) and has Podlove transcript pages said to be auto-generated. Unverified. |

## Rules the loader enforces (tests in `PodcastCatalogueTest`)

- Every entry is either `verified` (licence name + licence URL + attribution + how/when verified) or
  `needs_verification` (no licence, no audio URL, no transcript, a note on what is open).
- Only verified entries may stream; `ki_moeglich` needs a stream; `veroeffentlicht` needs an https transcript URL
  and a mime type `PodcastTranscriptRepository` can parse; ids unique; https everywhere.
- A broken entry is skipped and listed in `PodcastCatalogue.skipped`; the shipped asset must skip none.

## Known risks (not verifiable here)

- Wikimedia asks for a descriptive user agent and rate-limits generic clients (upload.wikimedia.org answered
  HTTP 429 to a plain HEAD in the sandbox). Android `MediaPlayer` streams with its default agent; if Commons
  throttles it the player shows its normal error and the entry still offers the Commons page. Device test needed.
- ASR on a 1.5 to 2.2 hour episode downloads 45 to 81 MB and needs the ~190 MB model; it is long and
  memory-hungry. The screen says so before the learner starts.
- The Commons `.opus` / `.oga` files (Ogg Opus/Vorbis) and archive.org Ogg Vorbis files need to play on API 24
  (Opus in Ogg is supported from API 21); not device-tested.

## 8 Dec 2026 update: playable Commons videos, link-only cards replaced

- The five unchecked link cards (uibk, bundestag, ccc, tagesschau, lnp_aktuell) are removed. Their hosts were not reachable from the
  build sandbox, so no licence could be read; the owner asked for resources the app can play instead.
- `scripts/add_commons_video_entries.py` adds 25 German videos from Wikimedia Commons (Planet Wissen x10 CC BY-SA 4.0, BR Faust and
  drama analysis x3 CC BY 3.0, explainers x12 CC BY 3.0/4.0). Licence, size, duration and author come from the Commons API.
  Not listened to; level notes are format-based estimates ("Einschätzung").
- New optional field `videoUrl` (https://upload.wikimedia.org only, verified video entries only). With it the detail screen plays the
  file in `VideoLearningPlayer`; `upload.wikimedia.org` joins `VideoSourcePolicy` direct-media hosts (the `.webm` extension rule still
  applies). Without it the entry stays a link card. The six earlier Commons videos (Meine Wende x5, Terra X) now play too.
- Unverified on a device: WebM decoding on API 24 and large-file seeking. Check with the emulator before calling it done.
