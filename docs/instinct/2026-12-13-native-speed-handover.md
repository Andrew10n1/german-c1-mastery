# Native-speed content: handover (13 Dec 2026)

Thread "Add more native-speed content". The owner asked on 13 Dec to merge what is done, write this handover, and stop.

## What landed
- `scripts/native_speed/discover.py` runs on a GitHub runner. It searches iTunes for 48 German terms (VfB, Stuttgart,
  Schwäbisch, Fußball, Kreisliga, Arbeit, Werkstatt, Autoindustrie and more) and rechecks every feed the app already ships.
  It writes `docs/instinct/native-speed/discover_report.json`, which covers 1,122 feeds; 231 of them carry `<podcast:transcript>`.
- `scripts/native_speed/clip_logic.py` (+ `test_clip_logic.py`, 6 offline tests) is the pure logic. It picks clip windows
  (skipping intros and outros), groups recognised words into timed lines, and measures tempo (words per minute, syllables
  per second, informal markers per minute) and confidence. It drops music, non-German speech and low-confidence clips.
- `scripts/native_speed/build_clips.py` + `merge_clips.py`, with workflow `.github/workflows/native-speed.yml`. A push
  that touches `scripts/native_speed/run.json` on a `claude/**` branch starts it. It transcribes 4-minute windows of the
  feeds in `sources.json` with faster-whisper `large-v3-turbo` in 7 shards, then commits
  `app/src/main/assets/native_speed/clips.json` to that branch. The audio is never copied: each clip points at the
  publisher's file plus a time window.

## State of the clip build
- First run (49090053698, 13 Dec) produced 0 clips. Every Whisper call failed inside faster-whisper's PyAV decoder
  (`open() got an unexpected keyword argument 'metadata_errors'`). `build_clips.py` now passes samples read from the wav
  (`read_wav`). **That fix has not been run yet.** Next step: bump `rev` in `run.json` and push.
- 12 episodes were skipped as "dynamic ads" (the file size differed between two requests, so timestamps would drift).
  The affected feeds are Doppelpass, Zeigler & Köster, Fest & Flauschig, Gemischtes Hack, Hotel Matze, and some Easy German
  and Kennzeichen E episodes. Keep skipping them.

## Not done (in order of value)
1. **Add the informal feeds that already publish transcripts to `app/src/main/assets/podcasts/feed_registry.json`**
   (`transcriptInFeed: true`, register `umgangssprachlich`). No code is needed: `MainViewModel.harvestPodcastTranscripts`
   puts them into the daily pool, the Podcasts screen and Schnell-Diktat on its own. These candidates come from the report,
   have a 2026 episode and carry transcripts:
   - VfB / Stuttgart: LOCKER ROOM – Der VfB-Spieler-Podcast (`https://locker-room.podigee.io/feed/mp3`),
     PodCannstatt by MeinVfB (`https://podcannstatt-by-meinvfb.podigee.io/feed/mp3`), Hörfehler (Stuttgart,
     `https://xn--hrfehler-n4a.org/feed/mp3/`), Hallo Schwäbisch Hall! (`https://letscast.fm/podcasts/hallo-schwaebisch-hall-4f61e851/feed`).
     Older ones are VfB STR (148 transcript episodes, last 2023) and Bruddelei – Der VfB-Podcast.
   - Football: Hamann & Stankovic (`https://hamann-stankovic.podigee.io/feed/mp3`), Einfach Machen (RTL,
     `https://cdn.audiorella.com/podcasts/1761-einfach-machen/feed.rss`), DWIDSwoch (fan culture), Bosses Bundesliga Blog,
     and older ones: Rasenfunk, Musste Machen! (amateur football), Kleiner Fußball, Phrasenmäher.
   - Work / cars / talk: Elektroautomobil, Die Marshalls – Autopodcast, TEAM WERKSTATT (Autodoktoren, last 2025),
     Kantinengespräche, 3 Männer Podcast, Freak Show (already in the registry).
   - Exclude Swiss/Austrian sources (Swissinfo "Let's Talk", NoGo Rapid/Austria) per the owner.
   Check each feed's transcript type (VTT/JSON/SRT). `PodcastTranscriptRepository` reads text/vtt, srt, json and text/plain.
2. Rerun the clip build, then wire `clips.json` into the app:
   - a domain model + loader;
   - a "Schnell-Hören" list sorted by measured tempo (syllables/s), with a topic tie-break for football, VfB, work and Swabian;
   - playback from `startMs` with speed 0.75–1.15;
   - `FastSpeechDiktatSection` with a provenance-note parameter that says "Maschinell transkribiert (Whisper) – modellgeschätzt";
   - only lines with confidence ≥ 0.8 used for Diktat.
   Note that `StudyMediaText.podcastAttachment` deliberately rejects AI transcripts, so clips need their own path into the
   daily pick and a label.
3. Swabian: the report found almost no podcasts actually spoken in Swabian. Hörfehler, Hallo Schwäbisch Hall and the VfB fan
   podcasts are the closest. dodokay is already in the YouTube registry. Real Swabian dialect audio with text is still a gap.
