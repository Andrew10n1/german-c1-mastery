# Master spec status per section (2 Dec 2026, Instinct)

Source: `docs/qa/master-spec-traceability.md` (rows keep their own evidence dates) against `docs/MASTER-SPEC.md` (sections 0 to 47). Counts below were computed from that table on 2 Dec 2026; this is NOT a fresh audit. Status words follow the traceability doc: IMPLEMENTED = code complete by read; VERIFIED = device or test proof; PARTIAL = a named gap remains; ADOPTED / DESCOPED / PLANNED as recorded there.

| Section | IMPL | VERIF | PARTIAL | other |
|---|---|---|---|---|
| 00–03 Vision, philosophy, learner, outcomes | 3 | 0 | 1 |  |
| 04 Core learning engine (loop) | 0 | 0 | 1 |  |
| 05 Information architecture | 2 | 1 | 0 |  |
| 06 Heute | 1 | 0 | 2 |  |
| 07 Unified daily session | 12 | 2 | 1 | ADOPTED 1 |
| 08 Session player shell | 1 | 1 | 0 |  |
| 09 Story scenes | 0 | 1 | 1 |  |
| 10 Infographic lessons | 0 | 1 | 1 |  |
| 11 Real-media engine | 1 | 3 | 2 |  |
| 12 Entdecken | 0 | 0 | 2 |  |
| 13 Reading engine | 1 | 0 | 2 |  |
| 14 Vocabulary engine | 4 | 0 | 0 |  |
| 15 Listening engine | 1 | 0 | 2 |  |
| 16 Speaking engine | 0 | 1 | 2 |  |
| 17 Writing engine | 0 | 0 | 1 |  |
| 18 Grammar engine | 0 | 1 | 1 |  |
| 19 Discussion engine / 20 Situational simulation | 0 | 0 | 2 |  |
| 21 Visual learning system | 0 | 1 | 1 |  |
| 22 AI coach | 1 | 0 | 1 |  |
| 23 Adaptive learner model | 1 | 0 | 1 |  |
| 24 Progress system | 2 | 0 | 0 | PLANNED 1 |
| 25 Profile / 26 Brand | 1 | 0 | 1 |  |
| 27 Visual design system | 3 | 0 | 0 | DESCOPED 1 |
| 28 Theme system | 2 | 0 | 1 |  |
| 29 Screen-by-screen visuals | 0 | 0 | 1 |  |
| 30 Content quality | 0 | 0 | 3 |  |
| 31 Notifications | 1 | 0 | 0 |  |
| 32–35 Technology, architecture, session engine, data model | 1 | 1 | 3 |  |
| 36 AI architecture | 1 | 2 | 3 |  |
| 37 Offline | 1 | 0 | 1 |  |
| 38 Privacy | 1 | 0 | 0 |  |
| 39 Performance | 0 | 0 | 1 |  |
| 40 Testing strategy | 0 | 1 | 3 |  |
| 41 Progressive personalization & diagnostic system (revise | 2 | 0 | 1 |  |
| 42 Gamification | 1 | 0 | 0 |  |
| 43–44 Roadmap, MVP priorities | 0 | 0 | 0 | ADOPTED 1 |
| 45 Definition of Done | 0 | 0 | 0 | ADOPTED 2 |
| 48 Feature review work order (owner 24 Nov 2026 — see docs | 8 | 0 | 0 | Status 1 |
| 47 UX & Visual Redesign (owner 24 Nov 2026) | 8 | 0 | 1 | DESCOPED 1, ADOPTED 1 |

## Open (PARTIAL) rows by section

### 00–03 Vision, philosophy, learner, outcomes
- Active over passive; naturalness; context; visual; personalization; evidence; qu
### 04 Core learning engine (loop)
- Discover→…→Adapt loop connects every feature
### 06 Heute
- Answers the 5 questions; featured session; adaptive focus; vocab preview; progre
- Recommendation order (resume > urgent review > weakness > …)
### 07 Unified daily session
- §7.13 Authenticity + no fabricated transcripts
### 09 Story scenes
- Illustrated scene, dialogue, decisions, extraction, natural German
### 10 Infographic lessons
- Card purposes, minimal text density, no generic quiz cards
### 11 Real-media engine
- Authentic podcasts/articles/videos
- Listening workflow steps
### 12 Entdecken
- Categories, filters, rich cards, actions (save/resume/discuss)
- Verification states DISCOVERED→VERIFIED→AVAILABLE→EXPIRED
### 13 Reading engine
- Tap-word contextual panel (collocations/register/synonyms/mistakes)
- Comprehension question types (11 listed)
### 15 Listening engine
- Content variety incl. colloquial/regional
- Activities: summarize/arguments/reconstruct/infer/respond
### 16 Speaking engine
- Modes (conversation/discussion/professional/roleplay/…)
- Workflow: context→speak→analyze→prioritize→reformulate→transfer
### 17 Writing engine
- Formats; DRAFT→ANALYZE→FEEDBACK→REFINE→REWRITE→REASSESS
### 18 Grammar engine
- Topic coverage (16 listed)
### 19 Discussion engine / 20 Situational simulation
- Argumentation competence set; multi-perspective topics
- Scenario structure with dynamic characters
### 21 Visual learning system
- One concept per visual, editorial quality
### 22 AI coach
- Feedback hierarchy; no artificial praise; errors vs preferences; follow-ups
### 23 Adaptive learner model
- Mastery requires repeated evidence across contexts
### 25 Profile / 26 Brand
- Ä logo rules; theme-accent umlaut; consistent body
### 28 Theme system
- Theme accessibility checks
### 29 Screen-by-screen visuals
- Per-screen visual requirements (10 screens)
### 30 Content quality
- Linguistic validation of all content
- Exercise validation (clear instructions, valid answers, difficulty)
- No fake links/transcripts/B1-as-C1/filler
### 32–35 Technology, architecture, session engine, data model
- Session/Flow/Activity controller split; idempotent completion; validated transit
- Data model entities as specified
- UI renders state, no business logic in UI
### 36 AI architecture
- AI evaluation dataset reviewed (QA plan §5.1–5.3)
- Validation of AI outputs
- No secret keys in APK; secure backend for keys
### 37 Offline
- Recovery/persistence/migrations/cancellation/retry/no silent failures
### 39 Performance
- Cold start <2s, smooth scroll, instant theme switch, low memory
### 40 Testing strategy
- Integration tests (DB, repo, AI, session, audio, nav, persistence)
- UI/E2E (first-run→session→interrupt→resume→review→recover)
- Real-device testing (audio, voice, media, performance, permissions)
### 41 Progressive personalization & diagnostic system (revise
- Profile built progressively from evidence; manual adjust via Settings
### 47 UX & Visual Redesign (owner 24 Nov 2026)
- §47.5 Entdecken editorial library (categories, 3 content formats, 7 filters, sav

## Where the daylight redesign deviates from the spec (owner decisions needed or recorded)

| Topic | Spec text | Current code / redesign | Record |
|---|---|---|---|
| Navigation | §5 five tabs Heute, Entdecken, Sprechen, Fortschritt, Profil; §47.1 changed to Heute, Entdecken, Üben, Coach, Profil | Four dock items Heute, Entdecken, Studio, Bibliothek. Coach and Profil via Studio header; Fortschritt, Roadmap under Heute | Owner order 30 Nov 2026 (traceability dated note); Studio header placement 2 Dec 2026 relayed from owner |
| Dark only | §27.3 dark-only, light mode descoped | Daylight look is dark/night photo based, no light mode | Owner decision 23 and 25 Nov 2026: consistent |
| Accent lime #D5FF55 | §28.1 Standard accent acid lime | Daylight palette: ivory, brass and skill lights; lime not used | Owner decision 29 Nov 2026 (traceability): lime out, Antique Gold accent; the Tageslicht palette goes further. Needs owner confirmation that the spec text is superseded |
| Four accent themes | §28 Standard, Safran, Zinnober, Lagune | The redesign screens use fixed daylight colours; theme accents still exist in older screens (ProfileScreen accent selection) | Needs owner decision: keep, retire, or map themes onto daylight |
| Tab name Sprechen / Üben | §5 / §47.1 | Studio replaces them | see Navigation |
| Levels in UI | spec mentions B2-C1 targeting | Owner rule 2 Dec 2026: C1 only, no level labels | consistent with owner rule |

Date and author: 2 Dec 2026 (Berlin), Instinct.

## Owner decisions of 2 Dec 2026 (Berlin), recorded by Instinct
1. Accent themes (spec section 28, "Dein Stil": Standard, Safran, Zinnober, Lagune) are RETIRED. One daylight look. Accent selection and the themed app icon toggle are removed from Profil on branch `feat/editorial-local`; a saved accent is ignored. Spec sections 27.2 accent and 28 are superseded by `docs/design/DAYLIGHT-DESIGN-SYSTEM.md`. The lime #D5FF55 accent is out.
2. Navigation: the four-item dock Heute, Entdecken, Studio, Bibliothek stays. Spec section 5 (five tabs) and section 47.1 (Heute, Entdecken, Uben, Coach, Profil) are superseded by `docs/ui/NAVIGATION-MAP.md`. Coach and Profil open from the Studio header.
3. The product name is Sonare. The Ae logo rules (spec sections 25 and 26, row L772) are dropped and that row is closed.
4. Row L639 and L640 (Heute recommendation order): superseded by the Heute redesign, closed (owner relay 2 Dec 2026).
5. Row L823 (backend key holding): stays open, owner decision later.
Code state: `59a0949c` on `feat/editorial-local`, UNCOMPILED until CI is green; not merged to main.

## Substitute for teacher review (owner decision 2 Dec 2026, recorded by Instinct)
The owner has no German teacher. Rows that name a teacher or human reviewer (L672, L747, L752, L797 to L799, L734 review part) are now tracked as MACHINE-REVIEWED, NO HUMAN SIGN-OFF, never as verified by a teacher. Free tools only.
- 46 units and 110 coach cases: `docs/qa/machine-review-2026-12-02.md` (script `tools/qa/machine_review.py` on branch `feat/editorial-local`). Result: 1 unit finding (c1x-exp-02 reads easier than the rest), 0 case findings after 12 resolutions (3 PASS verdicts normalised to ACCEPT, 9 watch-for notes moved to `expectedNotes`).
- Key terms against the free DWDS API: `docs/qa/dwds-check-2026-12-02.md`. 139 terms, 109 known, 30 not found as lemma. Five ae/ue transliteration typos were found and fixed on the branch (Arbeitsgedächtnis, Fachkräftemangel, Rückendeckung, Selbstüberwachung, befördern).
- Not done: Duden lookups (not scripted), sentence-level grammar and naturalness review, factual checks of source claims. These remain open and honest.
- Status words in this table: "machine-reviewed" means heuristics ran and findings were resolved or listed; it does not mean a human found the content fit for C1.

## Update 3 Dec 2026 (Instinct)
Lanes A to G and editorial-local are on main (see `docs/changes/2026-12-03-integration-log.md`). The row counts above were computed before these merges and are not recomputed here. Rows moved since by merged work: word panel with synonyms and traps, grammar topic modules, learning-loop tests (lane B), session cover, coach debrief and session controls (lane A), Heute / Entdecken / Bibliothek screens (lane C), mascot removal and calm wording (lanes E and F), psychometric unit tests (lane G). Evidence for each is CI on the commit listed in the log, not a device run. Foreign keys on old tables stay deferred: `docs/changes/2026-12-03-foreign-keys-deferred.md`.
