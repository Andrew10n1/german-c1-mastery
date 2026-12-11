# Sonare whole-app visual review

Baseline: `ed1d16544`. This is a coverage register, not a release claim.

## Direction

- Scene: licensed photo or a task-specific visual, a single headline and primary action. On speaking and listening, the task or Play must be reachable without reading an intro.
- Library: real cover or thumbnail where available; compact typographic rows when it is not. Never reserve an empty hero box. Keep original sources and credits accessible.
- Quiet utility: no forced photography on settings or legal pages. Use the same type, spacing and surfaces, with clear sections and no decorative filler.
- Use shared scene/scrim, color and control primitives; preserve drill, playback, scoring and saved-state behavior. Keep one accent, four dock destinations and a separate full-screen session.
- Keep need-to-act text visible. Move summaries, estimates, provenance details and optional context behind a clear tap; never hide a material warning.

## Verification

For each route and associated sheet: baseline and after pixels, one full action/Back path, loading/empty/error/disabled states where applicable, phone and narrow/large-text. Include playing/paused/offline on media and answer/feedback/retry on practice. No release when the walkthrough is incomplete. A unit test, mockup or the first settled capture alone does not close a route.

### Start and core session

- [ ] `hub`
- [ ] `session?startIndex={startIndex}`
- [ ] `debrief`
- [ ] `roadmap`
- [ ] `story/{scenarioId}`
- [ ] `story/source/{resourceId}`

### Discovery, readers and players

- [ ] `explore`
- [ ] `lesesaal`
- [ ] `hoerbuch`
- [ ] `lesetexte`
- [ ] `meine_quellen`
- [ ] `podcasts`
- [ ] `video_catalogue`

### Studio and saved material

- [ ] `studio`
- [ ] `bibliothek`
- [ ] `lesen_uebung`
- [ ] `listening`
- [ ] `writing`
- [ ] `flashcards`
- [ ] `uben`
- [ ] `speak`
- [ ] `aussprache`
- [ ] `nachsprechen`
- [ ] `schreiben_aufgaben`
- [ ] `hoeren_uebung`
- [ ] `diktat_bank`
- [ ] `satzordnung`
- [ ] `bundestag_sprechen`

### Progress and coaching

- [ ] `coach`
- [ ] `ai_training`
- [ ] `fortschritt`
- [ ] `fehler_journal`
- [ ] `schwachstellen`
- [ ] `wort_sichtungen`
- [ ] `diktat`
- [ ] `register_leiter`
- [ ] `srs_prognose`
- [ ] `wochen_brief`
- [ ] `grammatik_faellig`
- [ ] `inhalte_pruefen`
- [ ] `problemwoerter`

### Setup, settings and reference

- [ ] `profile`
- [ ] `personalisation`
- [ ] `placement`
- [ ] `checkin`
- [ ] `legal/{document}`

### Exam routes: test availability rules as well as the UI

- [ ] `exam`
- [ ] `exam_training`
- [ ] `exam_mock`
- [ ] `exam_mock_goethe`

### In-place states not represented as routes

- [ ] Welcome and first-run skip/restore
- [ ] Session cover, resume/pause, hint and exit; each lesson type; assessed/partial/offline feedback
- [ ] Entdecken search, filters, save/completed, article reader, translation, word sheet and externally opened source
- [ ] Video source list, player, captions and empty/error/offline
- [ ] Podcast list, Now Playing, seek, transcript, download and offline
- [ ] Hörbuch catalogue, player, transcript, shadowing and retell
- [ ] Bibliothek words/texts, no results, saved-word source and word detail
- [ ] Profile backups, data removal, keyboard/dialogs and theme/font controls
