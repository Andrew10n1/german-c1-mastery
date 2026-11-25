# 2026-11-25 — Unique debrief session id, stale-doc cleanup, real media curation (Instinct)

Follow-up to Andrew's review request and his "solve all that and push" instruction.
Changes by Instinct, verified against the repo state at 11d11c7. No transcripts
were fabricated (WS07); every reviewed source was actually fetched and read.

## Debrief answers now key on a unique session id, not the title

The earlier fix (aed4157) keyed saved answers on `sessionTitleDe`, which is
generated as "Session · <pillar shortLabel>" from the 6-value `C1Pillar` enum
(`DiagnosticController.kt`), so consecutive sessions on the same pillar shared
a key and the stale-answer bug persisted in the common case.

- `CoachDebrief` carries a new `sessionId` (default `""` for legacy records).
- `DiagnosticController` builds it as `session-<sessionStartedAtMs>`.
- `CoachFeedbackRequest.debriefKey` renamed to `sessionId`; `recordCoachPlanResponse`
  stamps `debrief?.sessionId?.ifBlank { null }`.
- `CoachDebriefCodec` round-trips the id as a 12th field; legacy 11-field records
  decode with blank id and never match a new debrief (safe direction).
- `MainViewModel.lastCoachResponseFor(sessionId)` and the `MainActivity` lookup
  use the id. Old answers saved without an id are simply not shown again.
- Tests updated/added in `CoachFeedbackPolicyTest`: sessionId encode/decode
  round-trip, legacy null fallback, same-title sessions distinguishable by id,
  codec legacy decode.

## Stale s2-data references removed

- `MainActivity.kt`: dead art-map entry `"s2-data" to artUri("unit_s2_data")`
  (no such drawable, unit replaced by s2-psy-attention on 23 Nov).
- `docs/CONTENT_MAP.md`: removed the obsolete s2-data defect line and the
  s2-data mention in the manually-read list, with a dated note.

## Explore videos: 3 caption-less clips replaced with reviewed captioned videos

The pinned ZDFheute short clips (USA-Zölle, China-Raumfahrt, Geiselnahme
Kolumbien) have no caption tracks at all — verified via the ZDF ptmd API
(captions arrays empty / no video stream link), so they could never become
study content. Replaced with 3 ZDF Global-Politix explainers whose German
caption tracks exist, were downloaded and validated (monotonic cues, German
language check, < 1.5 MB) and were read and reviewed:

- "Zölle, Zölle, Zölle!" (tariffs) — keeps the original topic.
- "China 2049 – Mission Weltmacht" (China) — replaces the China space clip.
- "Argentiniens Kettensägenmassaker" (Latin America) — replaces the Colombia clip.

All three entries in `assets/c1_video_transcripts.json` are now
`reviewed_transcript` with embedded `transcriptVtt` and `captionTrackUrl`, so
`VideoTranscriptIngestion.serveForStudy` serves them for tap-to-practice.
Caveat: the tracks are reviewed auto-captions; minor name-spelling noise
remains (e.g. "Millet" for Milei).

## c1x podcasts: 8 show landing pages replaced with specific reviewed episodes

Each c1x unit now links to a specific episode whose content was fetched and
read, with `review: reviewed_transcript`, 5 transcript-derived `keyTerms` and
2 transcript-cited quiz items each:

- c1x-data-evidence: DW Top-Thema · Zukunftsangst bei der Gen Z
- c1x-explain-passive: DW Top-Thema · Warum Audi jetzt in die USA geht
- c1x-summarise-attribution: DLF Kultur · Geisteswissenschaften werden geschwächt (Interview)
- c1x-argument-concession: DLF Kultur · Urheberrecht vs. KI
- c1x-data-percent: DLF Kultur · Sinn und Unsinn von Statistik
- c1x-revise-cohesion: DLF Kultur · Wenn Schriftsteller KI einsetzen
- c1x-explain-participles: SWR2 Wissen · Neue Prüfungskultur (manuscript PDF)
- c1x-mediate-health: SWR2 Wissen · Wer arm ist, stirbt früher (manuscript PDF)

DLF "Der Tag" publishes no transcripts, so its two units were re-curated with
DLF Kultur episodes from the same house (documented in
`docs/content/media-linked-vocabulary-audit.md`). The bundle stores no
manuscript text (license-friendly): only URL, task, short extracted keyTerms
and factual quiz items — same pattern as the s4-argument pilot.

## Verification

- JSON assets validated with `json.load` (bundle + video JSON).
- Caption tracks validated with the tier-1 script's rules (timed, monotonic, German).
- Every episode/manuscript above was fetched and read during curation; quiz
  answers cite the reviewed text.
- Not run locally: Android compile/unit tests (no SDK on this machine, known
  OOM). CI on GitHub is the compile/test gate for this commit.

## Nachschlag (2026-11-25, Instinct): 6 weitere Hoer-Lektionen kuratiert
Zusaetzlich zu den 4 Start-Units wurden weitere 6 Lektionen mit konkreten,
transkriptgeprueften DW-Top-Thema-Episoden versehen (Manuskript vollstaendig
gelesen, keyTerms aus dem DW-Glossar, quiz mit Antworten aus dem Text):
- s0-diagnose → „Deutschland und seine Kolonialverbrechen"
- s0-profile → „Wie Kathrin Marchand Sportgeschichte schrieb"
- s2-psy-attention → „Die schwierige Suche nach einem Endlager"
- s6-checkpoint → „Erinnern an den Holocaust"
- s6-general → „Was der Dackel ueber deutsche Geschichte erzaehlt"
- s6-retention → „Ehrenamtliche Buergermeister am Limit"
Stand: 15 von 36 Lektionen haben gepruefte Episoden (Instinct).

## Abschluss (2026-11-25, Instinct): Alle 36 Hoer-Lektionen kuratiert
Die verbliebenen 21 Units wurden mit konkreten, transkriptgeprueften Episoden
versehen (DLF Kultur x12, SWR/SWR2 Wissen x4, DW Top-Thema x1, weitere 4 DLF):
jede Episode wurde gelesen, keyTerms stammen aus dem Text bzw. dem DW-Glossar,
quiz-Antworten sind im Transkript belegt. Ersetzungen dokumentiert: s4-ethics
und s5-nuance (Easy German 701/702, Transkripte paywall-geschuetzt) durch
themagleiche DLF-Kultur-Episoden; SWR-Eintraege verlinken Manuskript-Seiten.
Audit-Dokument: docs/content/media-linked-vocabulary-audit.md (36/36).

## Playback-Verfügbarkeit (25.11.2026, Abgleich mit aktuellem Bundle)

Die 36 kuratierten Einträge sind nicht automatisch 36 direkt abspielbare Audios:
Das aktuelle Bundle enthält bei **21/36** einen direkten `audioUrl`; **15/36**
bleiben mit einer Quell- oder Manuskriptseite verknüpft. Diese 15 Einträge dürfen
nicht als In-App-Audio dargestellt oder durch einen generischen Stream ersetzt werden,
solange keine exakte Mediendatei verifiziert ist.

Die Podcast-Karte spielt direkte Audios in der App ab und kann bei fehlendem
Anbieter-Transkript ein lokales Whisper-Transkript erzeugen, wenn das Modell installiert
ist. Der einmalige Modelldownload bleibt bestätigungspflichtig; die lokale
Transkription ist auf Folgen bis 10 Minuten begrenzt. Ohne direkten Audio-URL hat
Whisper keine Audiodatei zum Verarbeiten. Die drei geprüften Explore-Video-Captions
ermöglichen antippbare Transkripte, ersetzen aber keinen In-App-Video-Player.
