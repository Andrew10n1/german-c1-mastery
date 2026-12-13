# Live feeds wired into the Podcasts screen (12 Dec 2026)

Branch `claude/project-thread-1iwvmy`. Written in a cloud session without an Android SDK: nothing here is compiled,
unit-tested or emulator-verified yet. CI on the exact tip is the first proof.

## What was there
- `assets/podcasts/feed_registry.json` (10 Dec, design `docs/listening_living_catalogue_design.md`) was read by no code.
- The plumbing it needs already existed: `PodcastRssClient.fetchFeed` (size limits, 6 h cache), `<podcast:transcript>`
  parsing, `PodcastTranscriptRepository` (VTT, SRT, Podcast Index JSON, plain text), and `PodcastPlayerCard` with the
  rule-made gap exercises and word list under a publisher transcript (`podcastTranscriptExtras`, never under a KI transcript).

## Transcript check of the feeds (12 Dec 2026)
| Feed | `<podcast:transcript>` | Note |
| --- | --- | --- |
| Forschergeist `feeds.metaebene.me/forschergeist/mp3` | yes, VTT + JSON per item | Podlove `?podlove_transcript=webvtt` |
| CRE `feeds.metaebene.me/cre/mp3` | yes, VTT + JSON per item | newest item May 2022 |
| Logbuch:Netzpolitik `feeds.metaebene.me/lnp/mp3` | yes, 537 of 568 items (check of 8 Dec) | |
| Geschichten aus der Geschichte (podigee) | no | checked 12 Dec; audio only |
| DLF Nova / DLF Kultur feeds | not checked here | the 8 Dec premium-sources scan found none on broadcaster feeds |

The cloud sandbox blocks the publisher hosts, so the check went through a web fetcher. Re-check on a device if in doubt.

## What changed
1. `feed_registry.json`: Forschergeist, CRE and LNP added (active, transcript feeds); new fields `transcriptInFeed`
   (true / false / null = not checked) and `transcriptCheckedOn`; `warningDe` on Eine Stunde Liebe. Licence fields
   stay as data only (owner rule 7: no licence chips).
2. `LiveFeedRegistryLoader` (data-app): active feeds only, skip-bad-entry, transcript feeds first, then `priority`.
   `LiveFeed.toFeedSpec()` uses id `reg_<id>` so its cache file never collides with a catalogue feed.
3. `PodcastRssClient`: when an item lists several transcripts, the best format wins (VTT, SRT, JSON, plain text)
   instead of the last tag. Before, Podlove items ended on the bigger JSON file.
4. Podcasts screen: section "Neue Folgen aus den Feeds" above the curated catalogue (Podcasts route only, not the
   video route). Feed card, then the newest episodes fetched at open time; each episode has a chip from the fetched
   item ("Transkript vom Anbieter" or "Ohne Transkript"); a tap opens the existing player under the episode. With a
   publisher transcript the player shows it with its notice ("Vom Anbieter veröffentlicht; nicht unabhängig geprüft.")
   and the rule-made exercises. No model writes anything here; the Gemini exercises of the design doc are not wired.

## Tests added
`LiveFeedRegistryTest` (shipped file parses, order, bad entries), `PodloveTranscriptFeedTest` (VTT preferred in either
order, offline fake DNS), `PodcastsLiveFeedsTest` (card, episodes, chips, player toggle, error state, fixture
catalogue keeps its list).

## Not done
- `rc_walk.py` does not walk the new section yet. The section adds about 13 cards above the catalogue; the
  "Video in der App" scan swipes to the bottom (40-swipe cap), so it should still pass. Confirm on RC smoke.
- Tagesplan wiring (design section 5), new-episode detection by guid, and per-day pick: not started.
- Podlove transcripts may be machine-made by the publisher; the UI says "vom Anbieter, nicht unabhängig geprüft",
  not "von Menschen".

## Follow-up slice (branch `claude/live-feeds-more`)
- Five more feeds with `<podcast:transcript>` (checked 12 Dec 2026 through a web fetcher): Freak Show (very colloquial
  round, priority 1, warning note), Lage der Nation, Raumzeit, Flurfunk Geschichte, China und wir.
- `PodcastTranscriptRepository.parseTimed`: a malformed or zero-length cue is skipped instead of failing the whole
  transcript (`TolerantVttTest`).

## Slice 3: Swabian and Stuttgart listening (branch `claude/live-feeds-swabian`)
Andrew lives in Stuttgart and asked for Swabian accent and local content (12 Dec 2026). Feed URLs from the iTunes
lookup API, feeds read through a web fetcher on 12 Dec 2026:
| Feed | Region / dialect | Transcript in feed |
| --- | --- | --- |
| Sag bloß! Der Schwäbische Alb Podcast (Alblust, `sag-bloss.podigee.io`) | Swabian Alb, Mundart, `REGIONAL_SWABIAN` | yes, VTT + JSON |
| PodCannstatt (StN/StZ, VfB weekly) | Stuttgart | some items (VTT) |
| Schwäbisch für Anfänger (StZ, 11 episodes, 2022) | Swabian, `REGIONAL_SWABIAN` | no |
| SWR1 Leute (SWR Stuttgart, daily interview) | Baden-Württemberg | not checked (swr.de blocked for the fetcher) |

New registry fields `regionDe` and `sourceTag` (only `REGIONAL_SWABIAN` is accepted, same tag Explore labels
"Schwäbisch"). Cards show a "Schwäbisch" chip or "aus Baden-Württemberg"; regional feeds lead their group in the list.
Looked at and not added: Spatzemitsoos (one episode from 2020), SWR Aktuell BW (TV, already a video feed).
- Everyday-speech feeds (12 Dec, Andrew's weak spot is fast informal speech), all `umgangssprachlich`: Mord auf Ex
  (3 of the 5 newest items carry VTT + JSON), Hotel Matze (some items), Baywatch Berlin (no transcript, audio only).
  DLF Nova feeds could not be read by the fetcher (site blocked), so their `transcriptInFeed` stays null.

## Slice 4: dozens of everyday-speech feeds (same branch)
Andrew asked for "way more" informal podcasts. Feed URLs from the iTunes lookup API (ids from the Apple comedy and
sports charts), 38 feeds added: comedy/talk (Gemischtes Hack, Mit den Waffeln einer Frau, Das Podcast UFO, DRINNIES,
Friendly Fire, Kalk & Welk, Bratwurst und Baklava, ...) and football talk (Phrasenmäher, Reif ist live, Copa TS,
Einfach mal Luppen, VfB STR, Zeigler & Köster, ...). Podigee feeds were checked for `<podcast:transcript>`; the
others keep `transcriptInFeed: null` (the app decides per episode). 15 informal feeds now carry transcripts.
Where no publisher site was verified, `websiteUrl` is the Apple Podcasts page. The Live section shows the first
6 feeds and a toggle "Alle N Sendungen zeigen", so the list above the catalogue stays short (rc_walk scrolls past it).

## Handover: what remains (13 Dec 2026, work stopped at the owner's request)
- Not checked for transcripts (`transcriptInFeed: null`): the DLF Nova / DLF Kultur feeds (fetcher blocked), SWR1 Leute,
  and the megaphone / acast / anchor / audiorella feeds of slice 4. Check them on a device or in a session that can
  reach those hosts, then set true/false with `transcriptCheckedOn`.
- Several podigee feeds put transcripts only on some items; the app reads 8 items per feed, so a feed marked true can
  still show "Ohne Transkript" on its newest episodes.
- Feeds whose `websiteUrl` is the Apple Podcasts page have no verified publisher site yet.
- Not built: new-episode detection by guid, "Neu aus deinen Podcasts" card and one-episode-per-day pick in the
  Tagesplan (design section 5). The resource pipeline (`docs/instinct/2026-12-12-resource-pipeline.md`) already pulls
  up to 6 podcast transcripts a run into the ranked daily pool, informal register first.
- Not done on a real phone: audible playback of the new feeds, transcript loading on a 3-4 h Freak Show episode.
- `rc_walk.py` does not walk the Live-Feeds section; add a step (open "Sag bloß!", play, check the transcript chip).
- Never run here: the Gemini exercise path of the design doc (`livingPodcastTranscriptExtras`) for live-feed
  episodes; live episodes only get the rule-made exercises.
