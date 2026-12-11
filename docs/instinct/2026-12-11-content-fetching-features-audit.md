# Content, fetching and feature audit (11 Dec 2026)

Read-only audit at `1e55c73e4` (branch `claude/content-audit-500479`). No production code or content was changed.
Method: parsed every `app/src/main/assets/*.json`, read the loaders and UI that surface them, read the fetch scripts, and
probed live sources with `curl` / WebFetch on 11 Dec 2026 (WebFetch refuses tagesschau.de and api.ardaudiothek.de, so those
two were read with curl). "Real" = human-made text or audio with a source; "model" = written or selected by a model.
Owner rules in force: no unlabelled AI content, free only, private use (licence gating dropped 8 Dec), exams hidden. Rule 1
was relaxed on 10 Dec for the living catalogue: Gemini-made exercises from transcripts are allowed if labelled
"von Gemini erzeugt, nicht von Menschen geprüft" (`docs/listening_living_catalogue_design.md` section 1).

## Verdict in five lines
1. Reading and Wortschatz examples are mostly real; Hören has real audio but thin real-question coverage; Sprechen has real
   *word* audio and real shadowing audio (Hörbuch) but every speaking *prompt* is model-drafted (labelled in the UI).
2. Provenance is well labelled in the UI. I found **one false claim** and **three labelling gaps** (section 1.4).
3. The biggest unexploited asset: **publishers ship machine-readable transcripts in their RSS** (Forschergeist, CRE,
   Geschichten aus der Geschichte) and the shipped catalogue marks them `ki_moeglich`. Real transcripts remove the ASR step.
4. `feed_registry.json` (8 live feeds) is **not referenced by any Kotlin code**. The "living catalogue" is data only.
5. Fresh free sources exist that need no login: DLF Nachrichten (hourly, 5 min), DW Langsam gesprochene Nachrichten (daily),
   tagesschau JSON API, DLF Nova feeds (several per week). Details in section 2.

## 1. Content inventory per skill

### 1.1 Hören (listening)
| Content | Count | Real or model | Provenance label |
| --- | --- | --- | --- |
| Hörbuch clips (LibriVox audio + Gutenberg text, ASR-aligned) `hoerbuch/hoerbuch_clips.json` | 73 clips, 14 works, 27 MB | Real voice, real text. Alignment by Vosk ASR, "nicht von Menschen angehört" | Yes, in file `labels` |
| Spoken-Wikipedia passages `c1_hoeren_passages_wikipedia.json` + `hoeren_passages/` | 39 passages, 39 MB | Real audio and text (CC BY-SA) | Yes |
| Practice questions for those passages `c1_hoeren_practice_pool.json` | 364 items | **Model-drafted** | Yes: `modelDrafted=true`, chip "Fragen modellgeschätzt, Audio echt" (`HoerenUebungScreen.kt:151,199`) |
| Podcast catalogue `podcasts/podcast_catalogue.json` | 66 entries, 14 shows (35 audio, 31 video); 42 licence-verified, 24 `rss_stream`; transcript field: 35 `ki_moeglich`, 31 `keins`, **0 publisher transcripts** | Real streams, nothing stored | Yes (licence, "KI-generiertes Transkript" on demand, `PodcastsScreen.kt:821`) |
| Umgangssprache clips `c1_hoeren_umgang_clips.json` | **4 clips** (ids `huc_esl_antje_01`, `huc_wtw_bars_01`, `huc_gag_margarete_01`, `huc_bb_digitalegewalt_01`) | Real audio, ASR transcript, exercises machine-generated 10 Dec | Yes: `noticeDe`, `reviewStatus` read by `HoerenUmgangClipsLoader.kt:104` |
| Diktat with recordings `c1_hoeren_diktat_tatoeba_proto.json` + `dictation_audio/` | 33 tasks, 33 mp3 | Real (Tatoeba, CC BY) | Yes |
| Placement listening `c1_placement_hoeren_proto.json` | 10 items | Real (Tatoeba) | Yes |
| Prüfungsformat bank `c1_hoeren_pruefungsformat_bank.json` | 30 episodes | Statements from glossaries, false statements model-written | Yes (`reviewStatus` machine-reviewed), exam-hidden |
| 46 lesson listening episodes `c1_repo_bundle.json` `lessonListeningEpisodes` | 46 | Links to real DLF/DW pieces plus authored tasks. Tasks are model-written. Audio is external stream | Partly (see 1.4 gap C) |
| Goethe Hören mocks `c1_goethe_hoeren_mock_01..06`, `c1_modellsatz_mock_04..06` | 6 + 3 sets | Real Spoken-Wikipedia audio, model questions | Yes, hidden with exams |
| Live feeds `podcasts/feed_registry.json` | 8 feeds (7 active) | Real | Licence noted (`needs_license_check`), **not wired** |
| YouTube channels (Easy German etc.) | branch `claude/youtube-channels`, **not merged** (embed error 150 on CI) | Real | n/a |

Hören verdict: real audio hours are plentiful (Hörbuch about 1.6 h, Spoken Wikipedia 39 passages, 66 stream entries) but
**comprehension questions are almost all model-drafted** and the 66 catalogue entries carry no publisher transcript.

### 1.2 Sprechen (speaking)
| Content | Count | Real or model | Label |
| --- | --- | --- | --- |
| Aussprache, Wiktionary native-speaker words `c1_aussprache_wiktionary_proto.json` + `aussprache/` | 21 | Real (CC BY-SA) | Yes, `audioChecked` text shown (`AussprachePracticeScreen.kt:163,255`) |
| Aussprache word cuts from real speech `c1_aussprache_wortschnitte(2)_proto.json` + `aussprache_wm/` | 100 + 80 | Real audio cut by script | Yes |
| Hörbuch shadowing (same 73 clips) | 73 | Real voice, AI scores only | Yes ("Laut-Hinweis (modellgeschätzt)", `ShadowingResultUi.kt:180`) |
| Speaking prompts `c1_speaking_prompts.json` 100, `c1_field_speaking_prompts.json` 62 | 162 | Model-drafted, fictional | In file; also in the human-review queue (`HumanReviewSources.kt:19`). UI label not verified for every surface |
| Year speaking scenarios `c1_year_speaking_scenarios.json` | 33 | Model | In-file only (5 "KI-" hits); UI label not verified |
| Sprechen Teil 1 Vortrag `c1_sprechen_teil1_vortrag.json` | 12 topics | Model | Yes (`SpeakHomeScreen.kt:399`, `Teil2TrainingScreens.kt:258,291,302`) |
| Sprechen Teil 2 Partner `c1_sprechen_teil2_partner.json` | 20 tasks | Model | Yes (`SpeakHomeScreen.kt:416`, `Teil2TrainingScreens.kt:181`) |
| Bundestag speeches `c1_sprechen_bundestag_proto.json` | 20 | Real text (provenance not re-verified) | In file |
| Repair drills (`RepairDrillFactory.kt`) | 8 templates, hard-coded in Kotlin | **Model-written** | **False label, see 1.4 gap A** |

Sprechen verdict: no real **sentence-level** model speech exists apart from the Hörbuch clips (literary register). There is
no real conversational speaking material; all "speak about X" prompts are model-drafted.

### 1.3 Lesen, Schreiben, Wortschatz, Grammatik
| Skill | Content | Count | Real or model |
| --- | --- | --- | --- |
| Lesen | `c1_real_readings.json` + `c1_real_reading_items.json` (Wikipedia/Wikisource, CC BY-SA, fetched by script) | 46 units, 46 item sets | Real text, items model (labelled) |
| Lesen | `c1_authentic_readings.json` (publisher links with `verifiedAt`) | 46 units | Real, linked |
| Lesen | `lesen/lesetexte.json` (public-domain literature) | 9 texts | Real |
| Lesen | Wikipedia protos: Teil 2 / 3 / 4 | 78 / 30 / 191 tasks | Real text, auto-assembled; Teil 3 questions model-written (labelled) |
| Lesen | `c1_reading_passages*.json` | 16 passages | **Model**, labelled "KI-generierter, fiktiver Lerntext" |
| Lesen | `c1_lesen_lueckentext_bank` 32, `c1_lesen_teile_bank` 43 | 75 | Model ("eigens verfasste, fiktive Lerntexte"), exam-hidden. Wording does not say KI (gap D) |
| Lesen | Cloze banks (Tatoeba, Wikipedia, Wikinews, Wiktionary) | 3,924 items (3,920 unique) | Real sentences, auto gaps, per-item licence |
| Schreiben | `c1_schreiben_tasks_instinct.json` | 45 tasks with model answers | Model, label "written by Instinct, not human-reviewed" in every item; shown via `SchreibenTaskLoader.LABEL_DE` |
| Schreiben | `c1_schreiben_teil2_training.json` | 28 | Model, labelled (`Teil2TrainingScreens.kt:59`) |
| Schreiben | `c1_year_writing_prompts.json` | 73 | Model, in-file label (59 "KI-" hits) |
| Schreiben | `c1_schreiben_modelltexte_real.json` | **5 real model texts** | Real, sourced |
| Schreiben | `c1_schreiben_redemittel.json` | 3 | Model, labelled |
| Wortschatz | `c1_vocab_ext_*` (001-009, B001-B003, C001-C011) | 4,266 cards, 4,146 unique expressions (120 duplicates) | Headword picks from FrequencyWords/Wiktionary; **English glosses and C001-C005 headwords machine-written**; examples real (Tatoeba, per-card licence) |
| Wortschatz | `c1_year_chunks_probes.json`, `de_frequency_ranks.json` | 104 cards + 116 probes, 10,000 ranks | Model probes flagged `isAiGenerated` (`YearExpansionLoader.kt:563,588`) |
| Grammatik | `c1_grammar_bank.json` | 52 topics, 623 items | **Model**, "KI-generiert, pending human review"; review queue exists (`HumanReviewSources.kt`) |
| Grammatik | `c1_precision_tasks.json` | 28 | Model; loader requires `provenance == "KI-generiert"` (`PrecisionTaskLoader.kt:54`) |
| Grammatik | Cloze grammar (passiv, Dativ) | 450 | Real sentences (Wikipedia/Tatoeba) with auto gaps |
| Grammatik | `c1_synonym_antonym_bank.json` | 30 | Model, labelled review-pending |

Net: counted items that are **real source text or audio**: roughly 5,000 (cloze 3,924 plus Lesen protos 299, readings 46+9,
Hörbuch 73, Wikipedia audio 39, diktat 33, aussprache 201, catalogue 66). Roughly 1,700 items are **model-drafted exercises**
(grammar 623, hören questions 364, writing 73+45+28, speaking 162+33+32, passages 16 and so on) plus 4,266 vocab glosses.

### 1.4 Provenance labelling gaps (rule 1)
A. **False claim, must fix.** `app/src/main/java/com/example/ui/screens/SpeakHomeScreen.kt:757` shows "Kuratiertes
   Training, kein KI-Inhalt." for the daily Reparaturübung. The drills are 8 German templates written by the model and
   hard-coded in `domain-engine/src/main/java/com/example/domain/engine/RepairDrillFactory.kt` (templates from about line 17;
   header comment line 10 repeats "no invented content"; line 106 titles them "kuratiert"). They are model-written, so the
   line must read "KI-entworfen (modellgeschätzt)" like the neighbouring Sprechen cards (`SpeakHomeScreen.kt:399,416`).
B. **Vocab glosses unlabelled.** `c1_vocab_ext_C001..C005.json` say "headwords and meanings machine-written, pending
   human German review" and every other batch says glosses are "pending human review", but the loader drops that
   (`YearExpansionLoader.kt:462-483` reads no `review`/`provenance`; `exampleSelection` and `exampleSource` are parsed into
   `C1Models.kt:260-265` and **read by no UI**). A learner sees English glosses and Tatoeba examples with no
   "modellgeschätzt" tag and no Tatoeba attribution. The Anki export (`WortschatzExport.kt:40-47`) only tags saved words
   from AI sources, so exported ext cards carry no label either. Affects 4,266 cards.
C. **Lesson listening tasks.** `c1_repo_bundle.json` `lessonListeningEpisodes` (46) pairs a real DLF/DW audio link with a
   model-written task text; the file has 113 "KI-" hits but I did not find a per-task label in the listening UI
   (`VisualSessionBeat.kt:717` is the empty state only). Needs one check on a device.
D. **Soft wording.** `c1_lesen_teile_bank.json` and `c1_lesen_lueckentext_bank.json` call their texts "eigens verfasste,
   fiktive Lerntexte" and `reviewStatus` "machine-reviewed". "Eigens verfasst" can read as human-written. Both are
   exam-hidden today, so low priority. Same phrase in `c1_assessment_bank.json` (`provenance`: "eigens verfasste Sprachlernszenarien").
E. **Year speaking scenarios and year writing prompts** (`c1_year_speaking_scenarios.json`, `c1_year_writing_prompts.json`)
   carry the label only inside item text; I did not find a UI chip for them in `YearExpansionLoader` consumers
   (`UebenHubScreen.kt:115`, `FlashcardScreen.kt:147`). Unverified, check on device.
F. `rememberSynonymsFor` (`WordTapComponents.kt:124`) has no caller outside its definition, so the 30 AI-curated pairs are
   dead weight, not a violation.
No unlabelled AI content found in the audio/transcript path: ASR transcripts are labelled "KI-generiertes Transkript"
(`PodcastLocalAsrRepository.NOTICE_DE`) and clip questions "modellgeschätzt" (`TranscriptQuestionsSection.kt:83,126`).

## 2. Free German sources reachable now (probed 11 Dec 2026)
All fetched without login or payment. "Terms" = what the 7 Dec audit (`2026-12-07-listening-speaking-audit.md`) recorded;
rule 7 (8 Dec) makes personal-use streaming and local ASR acceptable for this private app.

| Source | URL | Format | Update rate (observed) | Caveats |
| --- | --- | --- | --- | --- |
| **DLF Nachrichten** (fresh audio, 5 min, formal register) | `https://www.deutschlandfunk.de/podcast-nachrichten.1257.de.podcast.xml` | RSS, mp3, 10 items | **Hourly** (11 Dec 22:00, 21:00, 20:00 ...) | Only the last 10 hours stay in the feed. No transcript. News register, read slowly and clearly: good C1 Hören baseline |
| **DW Langsam gesprochene Nachrichten** | `https://rss.dw.com/xml/DKpodcast_lgn_de` | RSS, mp3 via akamai, 99 items back to 19 Aug 2026 | **Daily** (7-10 min) | Slowed, closer to B2. DW page has the text, feed has none. DW terms: personal use, no redistribution |
| **DW Top-Thema mit Vokabeln** | `https://rss.dw.com/xml/DKpodcast_topthemamitvokabeln_de` | RSS, mp3, 30 items | About 2 per week (11 Dec, 8 Dec, 4 Dec) | 2-3 min, B1-B2; too easy for C1 but has vocabulary lists on the site |
| **DLF Nova: Eine Stunde Liebe / What the Wirtschaft / Hielscher oder Haase** | `https://www.deutschlandfunknova.de/podcast/eine-stunde-liebe` (also `what-the-wirtschaft`, `hielscher-oder-haase`) | RSS, mp3 (podcast-mp3.dradio.de) | Liebe weekly (11 Dec), WTW fortnightly (10 Dec), Hielscher/Haase daily 4-6 min | Registered already. WTW has 42 `podcast:chapters`. No transcript tags. Eine Stunde Liebe has adult topics (warning exists) |
| **Forschergeist** | `https://feeds.metaebene.me/forschergeist/mp3` | RSS, mp3, 101 items | Effectively dormant (FG100 Jan 2026, FG099 Feb 2023) | **Every episode has `podcast:transcript` as WebVTT and JSON** (202 tags), speaker-tagged `<v Name>`. Whether the transcripts are human-edited is not stated: label "Transkript des Anbieters". Catalogue has 6 Forschergeist entries marked `ki_moeglich` that could be upgraded |
| **CRE** (long technical talks) | `https://feeds.metaebene.me/cre/mp3` (redirect from `cre.fm/feed/mp3`) | RSS, 226 items | **Stopped May 2022** (CRE225) | 44 transcript tags (WebVTT + JSON). 2-3 h episodes: use as clip source only |
| **Geschichten aus der Geschichte** | `https://geschichten-aus-der-geschichte.podigee.io/feed/mp3` | RSS, 619 items | **Weekly** (GAG585, 9 Dec) | 100 transcript tags (WebVTT/JSON, Podigee), start-time cues. Very colloquial. Transcript quality unverified (first cue was an empty string). Probably auto-generated, so label as machine |
| **tagesschau JSON API** | `https://www.tagesschau.de/api2u/news/?ressort=inland` (also `homepage/`, `channels/`) | JSON, 54 stories, each with `details` link giving full article text blocks | **Minutes** (item at 19:55 on 11 Dec) | Article text for Lesen, no video or audio in the `news` payload I read. ARD terms restrict copying: use as private reading/Lesen import, link back (`shareURL`). The old `...podcast-video-sd.xml` URL returns 404, so the 7 Dec "tagesschau in 100 Sekunden" lead needs a new feed address |
| **LibriVox German** | `https://librivox.org/api/feed/audiobooks/?language=German&format=json&extended=1` | JSON with `url_rss`, zip, `url_text_source` (Gutenberg) | Continuous | API works with no key. Already used for Hörbuch (14 works). Room for more works without new tooling |
| **Wikimedia Commons** audio/video | already in catalogue | CC BY-SA | n/a | Licence per file, 42 entries verified 7 Dec |
| **Tatoeba, Wiktionary audio** | already in use | CC BY, CC BY-SA | n/a | Expandable |
| ARD Audiothek | `https://api.ardaudiothek.de/...` | JSON/GraphQL | n/a | Endpoint answers (200) but the program-set id I tried returned `null`; needs a real id from the site. **Not verified as usable** |
| Common Voice DE (CC0 speech) | commonvoice.mozilla.org/de/datasets | Large dataset download | n/a | WebFetch returned only a title; licence and download route **not verified**. Do not rely on it until checked in a browser |

Not usable / dead: DLF Nova "Netzbasteln" (TLS error, 10 Dec design doc), "Eine Stunde was mit Medien" (403 to scripts),
Wikinews de feed URL I tried (`feedrecentchanges`) returned 0 items, `podcast.dw.com/...` (DNS failure), `feeds.megaphone.fm/easygerman` (404).
Easy German's own page answered 200 but gave no RSS items; the app uses YouTube channels for it (unmerged branch).

## 3. Fetching pipeline robustness

What exists:
- Offline pipeline scripts: `fetch_real_readings.py` (MediaWiki API; 3 retries, 30 s timeout, 1.5 s pause between units; licence read live and checked against an allowlist; all-or-nothing unless `--allow-partial`), `build_lesetexte.py`, `build_hoerbuch_clips.py` + `hoerbuch_align.py`, `fetch_video_captions.py` (ARTE captions), `discover_podcast_feeds.py` / `discover_video_feeds.py`, `check_feed_health.py` (retries on 429/5xx, monthly workflow `feed-health.yml`, opens one issue), `verify_content_sources.py` (weekly, Monday 05:17 UTC; checks only 3 JSON files and `verifiedAt` older than 90 days).
- App runtime: `PodcastRssClient.kt` (10 s connect / 12 s read, 2 MB cap, disk cache with TTL, atomic temp+rename write, stale cache fallback at line 174), `GermanLearningResourceDiscovery.kt` (8 s / 10 s, cache TTL, host allow-list, "älterer Cache wird angezeigt" message), `MySourceImporter.kt` + `PublicLearningSourceFetch` (https only, private addresses blocked, size cap, German error text per failure), `TranscriptCache.kt` (atomic, engine-versioned, LRU bounded), `PodcastOfflineStore`.

Findings, ranked:
1. **Registry not wired.** `feed_registry.json` has no Kotlin reader (`git grep feed_registry` finds nothing in code). New episodes of the 7 active feeds never reach the Tagesplan. Only the older `PodcastFeedCatalog` / `PodcastFeedLibrary` lists are fetched.
2. **Episode cap.** `PodcastRssClient.kt:316` returns `items.take(8)`. For daily feeds (DLF Nachrichten, DW LGN, Hielscher/Haase) that is 8 of up to 99, and nothing is persisted across fetches, so a learner who skips two weeks loses the older items. No `guid` seen-set found, so "new since last time" cannot be shown.
3. **No conditional GET.** No ETag or If-Modified-Since in `PodcastRssClient`; DLF Nova feeds are 190-550 KB, GAG is 4 MB. The reader stops after eight `</item>` (`PodcastRssClient.kt:136-147`, 2 MB cap), so GAG loads as long as its first eight items fit in 2 MB (I did not test this on a device). The item-count regex is re-run over the whole buffer after every 8 KB chunk (quadratic, harmless at 8 items).
4. **Publisher transcripts are ignored in the catalogue.** `PodcastRssClient.kt:201` parses `podcast:transcript`, but the bundled catalogue was built with 0 publisher transcripts (`transcript: ki_moeglich/keins`), so on-device Whisper (about 190 MB prefetch, consent missing, BA-13) is used where a WebVTT exists.
5. **Stale bundled catalogue.** 66 entries, newest 9 Dec 2026, 36 entries older than 2022. There is no refresh script that regenerates `podcast_catalogue.json` from the registry (`gen_podcast_feed_library.py` builds a Kotlin library, not the catalogue). `check_feed_health.py` reports dead feeds but nothing re-verifies the 42 Commons licence records or the audio URLs.
6. **Wikipedia pipeline.** All-or-nothing means one 429 at CI IP discards a whole run; there is no on-disk raw response cache and no resume. Retries use fixed 1.5 s, 3 s, 4.5 s steps and ignore `Retry-After`. `gutenberg` and `cc_video` kinds are reserved but unimplemented (documented in `track-a2-pipeline.md`). Wikipedia texts drift: `retrievedAt` + revision id pin them, but nothing re-fetches.
7. **Source check scope.** `verify_content_sources.py` only probes `c1_repo_bundle.json`, `c1_authentic_readings.json`, `c1_content_sources.json`. The 227 feeds in `c1_content_sources.json` and the 66 catalogue `audioUrl`s are covered by a separate monthly job; the Hörbuch/Spoken-Wikipedia audio URLs are bundled so cannot rot. A red run only opens an issue; the CI note says it is not a PR gate.
8. **Duplicates.** 4 duplicate cloze prompts and 3 duplicate cloze ids across 3,924 items; 120 duplicate vocab expressions across 4,266 cards (e.g. same headword in B and C batches). Low harm, cheap to dedupe in a script.
9. **Offline.** Bundled content works offline (about 87 MB of assets, 27 MB Hörbuch + 39 MB passages). Podcast streams need network; `PodcastOfflineStore` + `PodcastEpisodeDownloadWorker` give per-episode offline copies. Background Whisper needs a foreground service (BA-07, open).
10. **Open size gate.** The Hörbuch growth (31 to 73 clips, +15 MB) has no size baseline (handover note).

## 4. Top 10 missing or weak features, ranked by learner value over effort
Each slice is sized so the owner can approve it on its own. "Rule" = owner rule affected.

| # | Feature | Why it matters | Slice to approve | Effort |
| --- | --- | --- | --- | --- |
| 1 | **Fix the false "kein KI-Inhalt" label and label vocab glosses** | Rule 1 violation visible daily; 4,266 cards unlabelled | (a) change `SpeakHomeScreen.kt:757` to "KI-entworfen (modellgeschätzt)"; (b) pass `exampleSource`/`exampleLicence` from `C1VocabCard` to the card UI and add a "Bedeutung modellgeschätzt" chip for ext batches; (c) add the same tag to the Anki export | S (1 slice, about 4 files) |
| 2 | **DLF Nachrichten + DW Langsam "Heute hören" (daily real listening)** | Fresh real audio every day, 5-10 min, no login. Today only 4 colloquial clips exist | Wire two feeds into a "Nachrichten des Tages" card in Hören: newest episode, local Whisper transcript on tap (labelled), 3 modellgeschätzte questions behind a tap (existing `TranscriptQuestionsSection`). No storage of audio | M |
| 3 | **Use publisher transcripts (VTT) instead of Whisper where the feed has them** | Real text beats ASR; removes the 190 MB download for Forschergeist/CRE/GAG | Parse `podcast:transcript` (code at `PodcastRssClient.kt:201`), fetch WebVTT, show as "Transkript des Anbieters" (Podigee ones as "maschinell, vom Anbieter"); upgrade the 6 Forschergeist catalogue entries; check that GAG's head fits the 2 MB cap | M |
| 4 | **Wire `feed_registry.json` into the Tagesplan ("living catalogue")** | Design exists (10 Dec), data exists, no code | Reader for registry + guid seen-set + persisted episode list (replace `take(8)`), one Tagesplan card per active feed. Use ETag and a head-only size limit | M-L |
| 5 | **Real speaking model: sentence-level shadowing from news and podcast clips** | Sprechen has no real sentence audio except literary Hörbuch | Reuse the Hörbuch shadowing screen for DLF Nachrichten and DW LGN sentences (cut from the local transcript, 10-20 s). AI only scores. No new content | M |
| 6 | **Tagesschau reading import (Lesen of the day)** | Free daily real articles; `MySourceImporter` already reads URLs | Add "Aktuelle Texte" using `api2u/news` list (title, `firstSentence`, link), open the story through the existing article reader and word-lookup; keep link-out + source credit. Cache the list for offline | S-M |
| 7 | **More Hörbuch and a listening check** | Only 14 works; roadmap item "Hörbuch listen-check" not started | Add 4 to 6 LibriVox works via the existing `build_hoerbuch_clips.py`, plus a 3-question "Hast du es gehört?" using the real text (cloze of the sentence just heard, no model text) | M |
| 8 | **Human-review queue for grammar and speaking prompts** | 623 grammar items and 162 prompts are AI-only; queue exists | Surface a "von dir geprüft" filter and weekly "10 prüfen" prompt so reviewed items replace unreviewed ones (decisions in `HumanReviewStore` already) | S |
| 9 | **Catalogue refresh job** | Catalogue is a snapshot; licences/URLs rot | Script `refresh_podcast_catalogue.py` that rebuilds entries from the registry (title, date, enclosure, transcript URL, duration), re-checks audio URLs with HEAD, and opens an issue; run in the existing `feed-health.yml` | M |
| 10 | **Real-phone verification pass and a failure report in-app** | Many listening features are CI/emulator-only; the Whisper download, SAF export and the YouTube embed error 150 are unverified | A checklist run on the phone (handover item 3) and a small "Quellenstatus" screen in Profil showing last fetch time, items per feed, last error per feed from the existing cache | S-M |

Suggested order: 1, 3, 2, 4, then 5-6 in parallel. Items 1, 8, 10 need no new sources. Items 2-4 need the owner's yes to
"fresh news audio counts as real listening" (it does under rule 6) and to the Gemini-question label from 10 Dec.

## 5. Open questions for the owner
- DLF Nova adult-topic feeds (Eine Stunde Liebe): keep with the existing warning or drop?
- Podigee (GAG) transcripts: show as machine transcript unless the owner confirms they are edited.
- tagesschau in-app text: link-out only, or in-app reader for personal use (rule 7 says allowed)?
- Common Voice and ARD Audiothek were not verified in this audit; confirm in a browser before planning on them.

## 6. Not checked
- No device run: UI labels were read from source, not seen on screen (gaps C and E are therefore unverified).
- ZDF, ARTE, SRF, ORF feeds, Wikinews, YouTube RSS freshness were not probed.
- Licence texts were not re-read; terms come from the 7 Dec audit and the catalogue's own records.
- The DW LGN and Top-Thema feed terms were not re-fetched.
