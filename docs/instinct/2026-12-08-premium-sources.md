# Premium C1 listening sources (8 Dec 2026)

Owner request: drop Uni Innsbruck, media.ccc.de and the Bundestag Mediathek podcast cards and replace them with better,
high-quality German listening sources for C1. Everything below was checked with curl/Python on 8 Dec 2026 (feed GET, then a
`Range: bytes=0-1023` GET on the newest enclosure). Nothing was listened to; level statements are format-based estimates.

## Dropped (owner decision)

| Source | State in repo | Reason |
| --- | --- | --- |
| Zeit für Wissenschaft (Uni Innsbruck, `uibk.ac.at/podcast/zeit/`) | Card/catalogue entry (`uibk_zfw`) was already removed on 8 Dec (`scripts/add_commons_video_entries.py`). No code or asset reference left; docs marked DROPPED. | Stale, http-only, licence never confirmed. |
| media.ccc.de | Same (`ccc`). Docs marked DROPPED. | Mixed language (many English talks), licence per talk, no clear German C1 focus. |
| Bundestag Mediathek podcast card | Same (`bundestag`). Docs marked DROPPED. | No audio feed. |

Not touched: `BundestagSprechenScreen`, `SpeakHomeScreen` "Bundestagsreden" and the Bundestag speaking prompts (real parliamentary
speech for speaking practice, a different feature).

## Method and acceptance bar

Candidates came from the iTunes search API (country de) and broadcaster feed URLs. A feed passes when: HTTP 200 and valid RSS,
`<language>` de/de-AT, `<enclosure>` audio over https, the first enclosure answers 206/200 as audio/mpeg over https with no
http hop, newest episode under 90 days old, plausible duration, not already in `PodcastFeedLibrary`/`PodcastFeedCatalog`.
Transcripts: no checked feed carries `podcast:transcript`; the broadcaster episode pages (DLF, SWR, BR, ORF, SRF) have text
pages or manuscripts for many episodes, so the app's existing ASR path ("KI-generiertes Transkript") applies as for the other
library feeds. Licence gating is off by owner rule 7; the broadcaster is credited via `categoryDe` and `websiteUrl`.

## ADDED to `PodcastFeedLibrary` (20, all verified)

| Feed | Feed URL | Newest ep. | Typical length | https | Transcript | Verdict |
| --- | --- | --- | --- | --- | --- | --- |
| Essay und Diskurs (DLF) | deutschlandfunk.de/essay-und-diskurs-102.xml | 6 Dec | 30 min | yes | none in feed | ADD |
| Zeitfragen. Feature (DLF Kultur) | deutschlandfunkkultur.de/zeitfragen-feature-130.xml | 3 Dec | 30 min | yes | none | ADD |
| Lange Nacht (DLF Kultur) | deutschlandfunkkultur.de/lange-nacht-106.xml | 5 Dec | about 157 min | yes | none | ADD (very long format) |
| Eins zu Eins. Der Talk (BR) | feeds.br.de/eins-zu-eins-der-talk/feed.xml | 8 Dec | 38-45 min | yes | none | ADD |
| Kulturleben / Nachtstudio (BR) | feeds.br.de/nachtstudio/feed.xml | 8 Dec | 22-42 min | yes | none | ADD (title in feed is "Kulturleben") |
| hr2 Doppelkopf | podcast.hr.de/hr2_doppelkopf/podcast.xml | 8 Dec | 53 min | yes | none | ADD |
| Ö1 Radiokolleg | podcast.orf.at/.../oe1_radiokolleg.xml | 3 Dec | 13 min (some 46) | yes | none | ADD (de-AT) |
| Ö1 Betrifft: Geschichte | podcast.orf.at/.../oe1_geschichte.xml | 7 Dec | 42-57 min | yes | none | ADD (de-AT) |
| Ö1 Dimensionen | podcast.orf.at/.../oe1_dimensionen.xml | 7 Dec | 25 min | yes | none | ADD (de-AT) |
| Ö1 Journale - gehört vertieft | podcast.orf.at/.../oe1_gehoertvertieft.xml | 27 Nov | 39-70 min | yes | none | ADD (de-AT) |
| Ö1 Journal-Panorama | podcast.orf.at/.../oe1_panorama.xml | 7 Dec | 30 min | yes | none | ADD (de-AT) |
| Ö1 matrix | podcast.orf.at/.../oe1_matrix.xml | 4 Dec | 25 min | yes | none | ADD (de-AT) |
| Echo der Zeit (SRF) | srf.ch/feed/podcast/sd/28549e81-....xml | 7 Dec | 25-44 min | yes | none | ADD (Swiss standard German) |
| Perspektiven (SRF) | srf.ch/feed/podcast/sd/8c3fd307-....xml | 5 Dec | 29 min | yes | none | ADD |
| Input (SRF) | srf.ch/feed/podcast/sd/93f167b6-....xml | 2 Dec | 22-33 min | yes | none | ADD |
| Geschichte / Zeitblende (SRF) | srf.ch/feed/podcast/sd/c4d9aaaa-....xml | 1 Dec | 27-37 min | yes | none | ADD |
| Tagesgespräch (SRF) | srf.ch/feed/podcast/sd/26340aaf-....xml | 8 Dec | 26-29 min | yes | none | ADD |
| SWR Kultur Forum | swr.de/~podcast/swrkultur/programm/podcast-forum-100.xml | 8 Dec | 44 min | yes | none | ADD |
| SWR Kultur Essay | swr.de/~podcast/swrkultur/programm/podcast-essay-100.xml | 6 Dec | 55 min | yes | none | ADD |
| Die sogenannte Gegenwart (DIE ZEIT) | feeds.simplecast.com/iSy0hk_K | 30 Nov | 77-88 min | yes | none | ADD |

Notes: Radiokolleg is one multi-part series at a time (13 min parts). SRF/ORF feeds are Swiss/Austrian standard German
(accent and vocabulary variation is a useful C1 listening skill, but flagged in `categoryDe` only by the broadcaster).
hr2 `websiteUrl` is `https://www.hr2.de/` (the feed's own `<link>` is the http form of the same host).

## Verified but NOT added (kept the batch at 20; any can be added the same way)

| Feed | Newest ep. | Reason |
| --- | --- | --- |
| Zeitfragen (magazine, DLF Kultur) | 7 Dec | 6 min items; short news-like, lower value than the Feature |
| Kommentar (DLF) | 7 Dec | 3 min commentary, too short for listening drills |
| Hintergrund Sachbuch / Andruck (DLF) | 30 Nov | mixed item length, feed starts with a trailer episode |
| Lesart (DLF Kultur) | 8 Dec | 2-11 min literature snippets, mixed length |
| Radioreportage (BR) | 2 Dec | 18-26 min reportage, good but overlaps with Feature feeds already present |
| Radiofeature (BR) | 4 Dec | mixes 1-2 min teasers with 50 min features |
| hr2 Dokumentation und Reportage | 13 Nov | 24 days old, only 24 episodes, infrequent |
| hr Der Tag | 7 Dec | news-of-the-day, overlaps with DLF/Tag feeds already in library |
| Fragen an den Autor (SR) | 6 Dec | no `itunes:duration` in feed, interview format duplicates existing author talks |
| Ö1 Gedanken für den Tag | 7 Dec | 2-3 min |
| Ö1 Wissen aktuell | 7 Dec | 5 min |
| Ö1 Europa-Journal | 4 Dec | fine (30 min) but only 20 episodes; politics duplicates Journal-Panorama |
| Ö1 Kulturtalk | 29 Nov | fine (45 min), only 12 episodes |
| Ö1 Diagonal gefragt | 28 Nov | only 3 episodes |
| SRF Wissen | 8 Dec | fine (20-35 min); overlaps with Dimensionen/Radiokolleg for science |
| SRF Kulturplatz Talk | 8 Dec | fine (30 min); culture interview overlap with hr2 Doppelkopf |

## REJECTED

| Candidate | Status | Reason |
| --- | --- | --- |
| SWR Aula (guessed feed URLs `.../podcast-aula-100.xml`) | HTTP 404 | No SWR Aula feed found: iTunes search returns none and guessed URLs 404. The show is only inside the existing "Das Wissen" feed. |
| SWR Kultur Tandem (`podcast-tandem-100.xml`) | 200 but 0 items | Empty feed (no episodes, no enclosure). |
| BR2 Notizbuch | not found | No directory or feed result. |
| SRF Wissenschaftsmagazin / Kontext | not found | No feed from the iTunes search; SRF Wissen (above) is the live equivalent. |
| DW Top-Thema, DW Kultur.21 (`rss.dw.com/xml/DKpodcast_topthema_de`, `..._kultur21_de`) | 200 but 0 items | Feeds returned no items (not parseable as podcast). Guessed names; iTunes search returned 403 for them. |
| DW Langsam Gesprochene Nachrichten | verified fine | B1-B2 slowed news, already in `PodcastFeedCatalog`; below the C1 target, not added. |
| Universität/Ringvorlesung feeds (LMU `xserve04.itunes.uni-muenchen.de`, `cast.itunes.uni-muenchen.de`) | feeds exist | Newest episodes 2011-2018 and `http://` hosts, stale. |
| Vorlesungspodcast (Bocher/Zschocke) | feed exists | Newest Feb 2023, stale. |
| Max-Planck feeds (Lawcast, Komm ins Beet, ...) | feeds exist | Specialist or English content, irregular; not general C1 listening. |
| Helmholtz "Wissenschaft auf die Ohren" | feed on `http://resonator-podcast.de` | http-only, newest 26 Mar 2026 (over 90 days). |
| Kontrafunk Audimax etc. | feeds exist | Politically partisan outlet (also excluded by `BAD` in the generator); not premium. |
| hr-iNFO Funkkolleg Mensch und Tier / funkkolleg Klima | feeds exist | Newest 2021 / 2023, stale. |
| Wikipedia-audio style feeds | none found | No maintained German "Wikipedia vorgelesen" feed in the directory search. |
| Uni Innsbruck, media.ccc.de, Bundestag Mediathek | dropped | See top table. |

## Not done / risks

- `c1_content_sources.json` (Entdecken discovery) was not extended; the optional third argument of
  `gen_podcast_feed_library.py` would also add the feeds there with `allowedHosts` (via `scripts/fix_feed_hosts.py`). The podcast
  screens read `PodcastFeedLibrary` directly, so the new feeds show up there without it.
- Audio hosts used by the new feeds (`podcast.orf.at`, `download-media.srf.ch`, `hr-podcast.ard-mcdn.de`, `swr-dl.ard-mcdn.de`,
  `media.neuland.br.de`, `podcast-mp3.dradio.de`, `zeitonline.simplecastaudio.com`) answered 206 over https with no http hop; not
  playback-tested on a device. Four SRF feeds already in the library use the same SRF host.
- Feed lists change; episode ages above are as of 8 Dec 2026.
- The edit is a hand-appended block, not regenerated by `gen_podcast_feed_library.py` (a regeneration would drop it unless the
  new entries are added to the generator input).
