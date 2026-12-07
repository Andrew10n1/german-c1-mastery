# Listening & speaking content audit (7 Dec 2026, Instinct)

Owner order (7 Dec 2026, 06:57): "Fuck exam prep. Fix the real listening and speaking
content." Plus: "There are a lot of free resources on the internet" — find them, prefer
link/embed/stream over copying where terms are unclear, build a sourced catalogue, wire
the best in. Rule stands: no AI-written learner content; AI only for assessment/feedback.

## Listening — what exists now
| Surface | Source | Verdict |
| --- | --- | --- |
| Hören üben (Fortschritt > Werkzeuge) | `c1_hoeren_clips_bank.json`, 44 tasks | FAKE/THIN: self-written fictional transcripts read aloud by the TTS voice, Goethe-format simulation (its own `noticeDe` says so). Replace with real audio. |
| Diktat | `c1_hoeren_diktat_tatoeba_proto.json` | Sentence dictation; thin coverage. |
| Diktat mit Aufnahmen | `dictation_audio/dikt_tatoeba_*.mp3` | REAL: Tatoeba sentence recordings by native speakers, CC-BY. Keep and expand. |
| Goethe Hören mocks | `c1_goethe_hoeren_mock_0{1-6}.json` | Exam format, fictional; now hidden with exams. |
| Video transcripts | `c1_video_transcripts.json` | Curated real videos; only `reviewed_transcript` tracks are used for learning (auto tracks never served). ZDF heute items were removed (no caption tracks). Real but limited stock. |
| Placement listening | `placement_hoeren/` | Exists; provenance not re-verified in this audit. |

## Speaking — what exists now
| Surface | Source | Verdict |
| --- | --- | --- |
| Aussprache | `c1_aussprache_*_proto.json` + `aussprache/mp3/De-*.mp3` | REAL audio: Wiktionary native-speaker word recordings (CC BY-SA). Word-level only; no sentence-level shadowing material. |
| Speaking prompts | `c1_field_speaking_prompts.json`, 62 prompts | Model-drafted (Lane O, 3 Dec; no real names). Prompts for AI-assessed practice; there is no real-audio model to shadow behind them. |
| Sprechen hub | `c1_sprechen_bundestag_proto.json`, `c1_sprechen_teil2_partner.json`, `c1_year_speaking_scenarios.json` | Exam-shaped (T1/T2); provenance of Bundestag items not re-verified here. Feedback itself is AI assessment, which is allowed. |

## Sourced catalogue — free German audio/video, C1-usable
Terms verified 7 Dec 2026 (quotes on file in search results). Three tiers.

### Tier 1 — copy into the app is legitimate
- **LibriVox (German) + Project Gutenberg DE**: human-read public-domain audiobooks
  with the exact public-domain text as transcript. Best fit for C1 listening +
  shadowing with real voice + real transcript. LibriVox recordings are public domain.
- **Tatoeba audio (CC-BY)**: already in use (dictation); expandable with attribution.
- **Wiktionary audio (CC BY-SA)**: already in use (Aussprache); expandable to more words.
- **CC-licensed German podcasts** (e.g. CRE, Chaosradio, WRINT — per-show licence must be
  verified episode by episode): real C1-level speech; full transcripts are rare
  (shownotes only) — transcript gap is the blocker, marked needs source per show.

### Tier 2 — link / official embed / stream only (terms forbid copying)
- **DW Learn German** (incl. Langsam gesprochene Nachrichten — daily, slower news, more
  B-level than C1; Sprachbar; Top-Thema): DW terms allow personal on-demand use, not
  redistribution. Link out / open in DW context. dw.com/learngerman.
- **Deutschlandfunk / DLF Kultur / DLF Nova**: full transcripts for many shows, but the
  Nutzungsbedingungen require prior written consent for any copying or storage; the
  "Teilen" share-links are explicitly allowed. Link only.
  (deutschlandfunk.de/nutzungsbedingungen-102.html)
- **tagesschau (in 100 Sekunden etc.)**: official API exists (tagesschau.api.bund.dev),
  videos carry subtitles on tagesschau.de; ARD terms restrict copying. Link/embed only.
- **YouTube channels via official embed** (e.g. Easy German — C1-suitable street
  interviews with burned-in subtitles): embedding via the official player is allowed by
  YouTube ToS; downloading is not.

### Tier 3 — needs the owner's decision
- Real licensed text read by the in-app TTS voice for listening drills (e.g. Wikinews
  CC-BY articles read aloud at runtime). This is real sourced text but a synthetic
  voice. Decision: does "real listening" allow TTS narration of real text, or must the
  voice be human? (Owner wording points to human audio.)
- Buying/licensing podcast transcripts where shows offer them (conflicts with free-only
  for now).

## Recommended wiring order (not started)
1. LibriVox + Gutenberg pilot: one story, chunked to 60-90 s clips, aligned transcript,
   tasks derived from the text (comprehension + dictation + shadowing). Fully legal to
   ship inside the APK.
2. Tatoeba audio expansion for dictation (more sentences, difficulty-ranked).
3. Sentence-level Aussprache shadowing from the same LibriVox clips (real voice to
   imitate, AI only scores).
4. Tier-2 sources as link/embed cards in Entdecken/Bibliothek with provenance labels.
Each step labels provenance in-app. Nothing here is wired yet (7 Dec 2026).
