# State-of-the-art audit + ranked gap list (6 Dec 2026, Berlin, Instinct)

Owner order 22:33 (via Main): audit content, features, engine, AI features,
usability, UI/UX immersion, functional robustness and any further relevant
dimension against state of the art; ranked gaps with evidence; implement the
highest-value gaps as slices through the gate. Constraints: no AI-written
learner content, free only, private distribution, strict honest labelling.
Scope/priorities are Instinct's call (owner 22:33).

## External benchmark evidence (fetched 6 Dec 2026)
- Goethe-Zertifikat C1, modular ab 2024 (deutschpruefungstraining.de/pruefung/goethe/c1,
  per the official Durchfuehrungsbestimmungen): Lesen 4 Teile / 30 Aufgaben / 65 min
  (Textrekonstruktion MC 8; Haupt-/Detailinformation Zeitschriftenartikel 7;
  Satzrekonstruktion Kommentar/Reportage 8; Meinungen verorten 7). Hoeren 4 Teile /
  30 / 40 min. Schreiben 2 (Diskussionsbeitrag ~230 W + (halb-)formelle E-Mail ~120 W)
  / 75 min. Sprechen 2 (Vortrag + Diskussion) / 20 min. 100 Punkte je Modul, 60 = bestanden.
- telc Deutsch C1 (deutsch-pruefung.de/de/telc/c1/lesen): Lesen + Sprachbausteine
  gemeinsam 90 min; Lesen 48 Punkte (Textrekonstruktion 6 Zuordnung; selektives
  Verstehen; Detail/Global 11x richtig/falsch/nicht im Text); Sprachbausteine 22
  Luecken MC a-d (Grammatik + Lexik).
- Duolingo Max (blog.duolingo.com/ai-and-video-call/, 22 Apr 2025): Video Call with
  Lily - LLM conversation with CEFR-levelling, per-call purpose, persona instructions
  and a fixed conversation blueprint (opener, first question, free conversation).
- FSRS (github.com/open-spaced-repetition/srs-benchmark, ankitects/fsrs-benchmark):
  public benchmarks over hundreds of millions of reviews show FSRS-6 beating SM-2
  and earlier FSRS on log-loss/RMSE.
- IRT/CAT placement and GOP-style ASR pronunciation assessment: standard published
  approaches (ERIC EJ617264; ACL 2023.findings-emnlp.557; Cambridge ASR-and-
  pronunciation-learning survey).

## Ranked gaps (evidence in-repo unless noted)

P0-1 EXAM FIDELITY, Lesen: the in-app Goethe Modelltest renders "Lesen 3 Aufgaben"
(GoetheModelltestScreen.kt:196) but the real 2024 format has 4 Lesen-Teile
(30 items). Gap: Teil 4 (Meinungen/Aussagen verorten, 7 items) missing; Teil-2
item mix unverified. Slice: add Teil 4 + rebalance mock structure label.
P0-2 SPRACHBAUSTEINE: no telc-style grammar/lexis cloze bank (22-gap MC on a
compact C1 text) exists anywhere in the banks. High exam value, fits the real-text
rule (cloze on real texts, model-drafted gaps labelled). Slice: new bank +
Ueben tile, provenance like the lift.
P0-3 FSRS SCHEDULING DORMANT: SrsSchedulingConfig(useFsrs=false) default and
AppModule never overrides -> production still schedules on the legacy model while
the repo carries FSRS code and the public benchmark advantage. Interacts with the
standing stop "no on-device FSRS fitting": enabling FSRS *scheduling* with fixed
default weights is not fitting. Decision recorded below; slice: enable scheduling
with default weights behind the existing config, document honestly.
P0-4 LIFT COMPLETION: 46-unit item lift in flight (6/46 at writing) - the single
largest content-quality gap (template items -> real-text items, repo QA bars).
P1-5 WRITING FEEDBACK DEPTH: 40 Schreiben tasks exist; feedback is rubric-based
AI assessment (in scope per owner), but no official-format scoring against the
Goethe 4-function Diskussionsbeitrag/E-Mail briefs. Slice: format-faithful rubric
profiles (4 Sprachfunktionen) labelled modellgeschaetzt.
P1-6 SPEAKING: whisper alignment feedback is honest but single-utterance;
no blueprint-structured roleplay at C1 with Nachfragen (Duolingo blueprint
evidence above). LiveVoiceRoleplayDeck exists; gap: levelled blueprint + turns.
P1-7 PLACEMENT: proto bank only, no IRT/CAT calibration (audit item d); the
placement cannot claim more than an estimate. Keep labelled; calibration = P2.
P1-8 HOERN EXAM PARTS: mock Hoeren structure vs the 4-Teil real format unverified
(hoerenNotes gate suggests partial). Verify + fill.
P2-9 MASTERY-DRIVEN SESSION SELECTION (audit c): partially done; finish.
P2-10 PERF PASS (audit e): R8/arm64/startup/recomposition - queued.
P2-11 UI/UX IMMERSION: motion/depth/audio-visual polish vs best-in-class;
screenshot-verified pass after functional gaps.
P3-12 ROBUSTNESS/EDGE: offline states, migration safety, battery - sweep with
the hidden-bug list; rc_walk + RC smoke now gate the basics (emulator PASS on
c4d8859b, 6 Dec).

## Decisions taken (owner-delegated, 6 Dec 2026, Berlin, Instinct)
D1: FSRS scheduling ON with fixed published default weights, no on-device fitting
(standing stop kept). Reason: legacy scheduling is measurably worse in public
benchmarks; the no-fitting stop protects compute/privacy, not the algorithm swap.
Implemented as config default change + docs; revert = one-line config.
D2: Exam fidelity targets the 2024 modular Goethe format (4 Teile Lesen/Hoeren),
labelled "Goethe-Aufbau, modular ab 2024"; telc Sprachbausteine added as a
separate labelled bank. No fake "official" claims anywhere - mocks stay
self-created practice (mirrors the benchmark site's honest wording).
D3: P0 order is exam fidelity + lift + FSRS, because they change what the
learner is actually trained and measured on; polish follows function.
