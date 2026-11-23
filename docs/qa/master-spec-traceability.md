# Master-spec traceability (23 Nov 2026)

Requirement-level mapping of `docs/MASTER-SPEC.md` against the current code and its
verification state. Statuses:

- **VERIFIED** — implemented and proven by a named check (CI suite, emulator run, inspected artifact).
- **IMPLEMENTED** — exists in code; proof pending or partial.
- **PARTIAL** — exists in part; the note names the gap.
- **GAP** — missing.
- **NOT ASSESSED** — not yet audited; no claim either way.

"Automated checks" = GitHub Actions CI / quality / screenshot / device-smoke workflows on
`review/funino-remediation` (head 1568cdf at writing). Emulator = API 34 emulator smoke,
including inspected frames and accessibility-tree dumps.

## 00–03 Vision, philosophy, learner, outcomes
| Requirement | Status | Evidence / note |
|---|---|---|
| Connected learning system, not disconnected exercises | PARTIAL | Session engine connects beats within a session; cross-activity learner model not assessed. |
| Active over passive; naturalness; context; visual; personalization; evidence; quality | PARTIAL | Principles applied in pilot unit; not yet enforced as a global bar. |
| B2–C1 targeting | IMPLEMENTED | Content authored at C1 in pilot; 35 units not semantically reviewed. |
| Skills tracked independently when evidence exists | PARTIAL | Error patterns and SRS state exist; full skills model NOT ASSESSED. |

## 04 Core learning engine (loop)
| Requirement | Status | Evidence / note |
|---|---|---|
| Discover→…→Adapt loop connects every feature | PARTIAL | Stages exist across beats (discover in media, practice/retrieve in SRS/quiz, adapt in queue); produce/refine/reuse/transfer coverage incomplete. |

## 05 Information architecture
| Requirement | Status | Evidence / note |
|---|---|---|
| Five destinations: Heute, Entdecken, Sprechen, Fortschritt, Profil | PARTIAL | Current navigation differs (home, roadmap, progress exist; dedicated Sprechen/Fortschritt destinations NOT ASSESSED as such). |
| Session survives navigation/interruption | VERIFIED | Force-stop/restart resume verdict PASS in device smoke (persist_verdict). |
| Predictable nav, no duplicates, no interruption | NOT ASSESSED | |

## 06 Heute
| Requirement | Status | Evidence / note |
|---|---|---|
| Answers the 5 questions; featured session; adaptive focus; vocab preview; progress insight; prominent resume; quick speaking | PARTIAL | Personalized home with daily session, streak, due reviews exists. Adaptive focus from evidence, evidence-based insight line, quick speaking: NOT ASSESSED/GAP. |
| Recommendation order (resume > urgent review > weakness > …) | NOT ASSESSED | |
| Visual: one dominant area/CTA, restrained accent, no clutter | PARTIAL | Inspected home frame clean; full rule set unaudited. |

## 07 Unified daily session
| Requirement | Status | Evidence / note |
|---|---|---|
| Multi-format connected journey (story/infographic/real-media) | VERIFIED (pilot) | Pilot session beats render populated on emulator; formats combinable. |
| Flexible durations 10–45 min, adaptive plan | NOT ASSESSED | |
| Full controls: back/continue/pause/resume/skip/hint/exit/progress/ETA | PARTIAL | Continue/back/exit exist; pause/skip/hint/ETA NOT ASSESSED. |
| State persists immediately | VERIFIED | Restart resume verdict PASS. |
| Completion summary (learned/used/next step), not a score screen | NOT ASSESSED | |

## 08 Session player shell
| Requirement | Status | Evidence / note |
|---|---|---|
| Minimal shell; activity-owned layout; accurate progress | VERIFIED (scope: pilot walk) | Beats own their layouts; progress reflects session state in emulator walk. |
| Subtle fast transitions; accessibility-safe animation | NOT ASSESSED | |

## 09 Story scenes
| Requirement | Status | Evidence / note |
|---|---|---|
| Illustrated scene, dialogue, decisions, extraction, natural German | PARTIAL | Story beats exist with dialogue + audio; narrative-quality bar applied during content validation (not started for 35 units). |
| Audio failures must surface, not stall | VERIFIED | Silent-stall fix; error text shown; green in automated checks. |

## 10 Infographic lessons
| Requirement | Status | Evidence / note |
|---|---|---|
| ~5-min swipeable visual-first editorial lessons; reusable engine | VERIFIED (pilot) | Pilot deck frames inspected clean; screenshot suite green. Reuse across library: PLANNED. |
| Card purposes, minimal text density, no generic quiz cards | PARTIAL | Holds for pilot; global bar not enforced. |

## 11 Real-media engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Authentic podcasts/articles/videos | PARTIAL | 5 podcast feeds verified live 22 Nov; article/video sessions NOT ASSESSED. |
| Player: title/source/duration/seek/speed/segments | PARTIAL | Player card exists with progress + speed; seek/segments NOT ASSESSED. |
| Podcast stream actually plays | IMPLEMENTED | Playback probe (real fetch/decode/play, position must advance) wired into device smoke; first run failed on a harness ABI issue, re-run pending at writing. |
| Transcript readable, tappable words | VERIFIED (pilot) | Cue-synced tappable transcript; tap precision test green. |
| Listening workflow steps | PARTIAL | Blind/notes/transcript phases exist; full workflow flexible, NOT ASSESSED. |
| No fabricated sources/transcripts | VERIFIED (scope: podcast facts) | Quiz facts checked against own transcription of the actual episode. |

## 12 Entdecken
| Requirement | Status | Evidence / note |
|---|---|---|
| Categories, filters, rich cards, actions (save/resume/discuss) | PARTIAL | Podcast discovery exists; full library GAP/NOT ASSESSED. |
| Verification states DISCOVERED→VERIFIED→AVAILABLE→EXPIRED | PARTIAL | Feeds carry verified-live notes; formal state model GAP. |

## 13 Reading engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Editorial reader (serif, hierarchy, progress, text size) | PARTIAL | Reader exists; full control set NOT ASSESSED. |
| Tap-word contextual panel (collocations/register/synonyms/mistakes) | PARTIAL | Tap lookup exists (precision verified); panel depth NOT ASSESSED. |
| Comprehension question types (11 listed) | PARTIAL | Subset exists in beats. |

## 14 Vocabulary engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Rich item structure (14 fields) | IMPLEMENTED | Model carries meaning/context/example/etc.; full field depth NOT ASSESSED. |
| Mastery ladder NEW→…→RETAINED | PARTIAL | SRS states exist; naturalness/usage-based states NOT ASSESSED. |
| Adaptive SRS with priority rules | VERIFIED (scope: persistence + queue) | SRS beat renders; persistence verified; priority-rule audit pending. |
| Don't overwhelm; saved ≠ mastered | IMPLEMENTED | Burst sizing exists; rule audit pending. |

## 15 Listening engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Content variety incl. colloquial/regional | PARTIAL | Podcast feeds (5) span categories; colloquial/regional coverage NOT ASSESSED. |
| Modes: pure/transcript/replay/segments/shadowing/reconstruction | PARTIAL | Transcript support + replay exist; shadowing/reconstruction GAP. |
| Activities: summarize/arguments/reconstruct/infer/respond | PARTIAL | Comprehension probes exist; full set GAP. |

## 16 Speaking engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Modes (conversation/discussion/professional/roleplay/…) | PARTIAL | Spontaneous-speaking beats exist; full mode set NOT ASSESSED. |
| Workflow: context→speak→analyze→prioritize→reformulate→transfer | PARTIAL | ASR (on-device whisper) + AI evaluation exist; prioritized 1–2 issue feedback and reformulation loop NOT ASSESSED. |
| Generated voice playback (TTS) | BLOCKED | Request-shape contract risk fixed (instructions moved to style field; doc-verified). Runtime verification needs a Gemini key; none available in test install. Awaiting authorized route. |

## 17 Writing engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Formats; DRAFT→ANALYZE→FEEDBACK→REFINE→REWRITE→REASSESS | NOT ASSESSED | Writing surfaces not yet audited; no claim. |

## 18 Grammar engine
| Requirement | Status | Evidence / note |
|---|---|---|
| Topic coverage (16 listed) | PARTIAL | Pilot covers Nominalstil/argumentation grammar; topic breadth GAP. |
| Visual learning cycle RECOGNIZE→…→RETRIEVE | VERIFIED (pilot) | Diagrams, transformations, color roles green in screenshots/frames. |

## 19 Discussion engine / 20 Situational simulation
| Requirement | Status | Evidence / note |
|---|---|---|
| Argumentation competence set; multi-perspective topics | NOT ASSESSED | |
| Scenario structure with dynamic characters | NOT ASSESSED | |

## 21 Visual learning system
| Requirement | Status | Evidence / note |
|---|---|---|
| Visual formats incl. diagrams/transformations | VERIFIED (pilot) | See §18. |
| One concept per visual, editorial quality | PARTIAL | Holds for pilot; global bar not enforced. |

## 22 AI coach
| Requirement | Status | Evidence / note |
|---|---|---|
| Feedback hierarchy; no artificial praise; errors vs preferences; follow-ups | NOT ASSESSED | Prompt/output review pending. |
| German output, labeled AI content | IMPLEMENTED | "KI-generiert" badge preserved; German strings audit fixed remaining English errors. |

## 23 Adaptive learner model
| Requirement | Status | Evidence / note |
|---|---|---|
| Profile + skills + evidence tracking; adaptation of content/difficulty/review | PARTIAL | Adaptive session queue exists and behaved correctly tonight; full model NOT ASSESSED. |
| Mastery requires repeated evidence across contexts | NOT ASSESSED | |

## 24 Progress system
| Requirement | Status | Evidence / note |
|---|---|---|
| Skills dashboard (10 dimensions) | NOT ASSESSED | |
| Insights: strengths/weaknesses/trends/recommendations | NOT ASSESSED | |
| Never invent proficiency percentages | PLANNED AUDIT | Current progress displays not yet audited against this rule. |

## 25 Profile / 26 Brand
| Requirement | Status | Evidence / note |
|---|---|---|
| Learning profile + full settings list | NOT ASSESSED | Profile/settings exist in some form; mapping pending. |
| Ä logo rules; theme-accent umlaut; consistent body | NOT ASSESSED | |

## 27 Visual design system
| Requirement | Status | Evidence / note |
|---|---|---|
| Dark palette #101214 / #D5FF55 etc. | VERIFIED | Obsidian/editorial-white/lime system in use; frames inspected. |
| Light palette | GAP | Dark-only today. |
| Typography Manrope/Inter + serif | PARTIAL | Spectral serif in use; UI family mapping NOT ASSESSED. |
| Spacing/radius/shadow/icon/button/card/animation tokens | PARTIAL | Design system exists; token audit not done. |

## 28 Theme system
| Requirement | Status | Evidence / note |
|---|---|---|
| 4 themes (Standard lime, BVB, 911, AMG EQ), instant, persistent | GAP | Fixed lime today; supersedes the older fixed-lime rule per owner decision 23 Nov. |
| Token-driven accent everywhere; semantic colors distinct | PARTIAL | Accent tokens exist; audit pending. |
| Theme accessibility checks | GAP | |

## 29 Screen-by-screen visuals
| Requirement | Status | Evidence / note |
|---|---|---|
| Per-screen visual requirements (10 screens) | PARTIAL | Home/player/infographic/media inspected on emulator; remaining screens NOT ASSESSED. |

## 30 Content quality
| Requirement | Status | Evidence / note |
|---|---|---|
| Linguistic validation of all content | PARTIAL | Pilot explanations spot-checked against sources (sample); 35 units NOT STARTED. |
| Exercise validation (clear instructions, valid answers, difficulty) | PARTIAL | Pilot media quiz answers fact-checked; global audit pending. |
| No fake links/transcripts/B1-as-C1/filler | PARTIAL | Podcast facts verified; global audit pending. |

## 31 Notifications
| Requirement | Status | Evidence / note |
|---|---|---|
| User-controlled notifications, quiet hours, no manipulation | NOT ASSESSED | |

## 32–35 Technology, architecture, session engine, data model
| Requirement | Status | Evidence / note |
|---|---|---|
| Kotlin/Compose/M3/MVVM/Coroutines/Flow/Room | VERIFIED | Codebase stack; builds green. |
| Hilt, Navigation Compose, DataStore, Media3, WorkManager, Retrofit/OkHttp | NOT ASSESSED | Dependency audit pending. |
| Session/Flow/Activity controller split; idempotent completion; validated transitions | PARTIAL | Session engine + beat orchestration exist; formal split NOT ASSESSED. |
| Data model entities as specified | PARTIAL | Room schema exists; entity mapping pending. |
| UI renders state, no business logic in UI | NOT ASSESSED | |

## 36 AI architecture
| Requirement | Status | Evidence / note |
|---|---|---|
| Provider abstraction, model-per-task, retries, rate limits, cost tracking, timeouts | NOT ASSESSED | |
| TTS request/response contract | VERIFIED (static) | Matches current Google speech-generation docs; runtime blocked (see §16). |
| Validation of AI outputs | PARTIAL | Structured parsing + error surfacing exist; systematic validation NOT ASSESSED. |
| Failure handling preserves progress | VERIFIED (one instance) | Story silent-stall fixed; systematic audit pending. |
| No secret keys in APK; secure backend for keys | PARTIAL / OWNER DECISION | Test install carries no key; user's key encrypted on device only. Backend key holding needs research + owner approval; not started. |

## 37 Offline
| Requirement | Status | Evidence / note |
|---|---|---|
| Offline reading/vocab/reviews/history/settings | NOT ASSESSED | RSS cache exists; full offline map pending. |
| Recovery/persistence/migrations/cancellation/retry/no silent failures | PARTIAL | Persistence verified; migrations exist; silent-failure audit found+fixed one instance. |

## 38 Privacy
| Requirement | Status | Evidence / note |
|---|---|---|
| Recording consent, data deletion, transparency, no undisclosed tracking | NOT ASSESSED | |

## 39 Performance
| Requirement | Status | Evidence / note |
|---|---|---|
| Cold start <2s, smooth scroll, instant theme switch, low memory | NOT ASSESSED | Requires device measurement. |

## 40 Testing strategy
| Requirement | Status | Evidence / note |
|---|---|---|
| Unit tests (engine, SRS, state, validation, theme) | VERIFIED (scope: current suites) | Unit + lint green on head 1568cdf. |
| Integration tests (DB, repo, AI, session, audio, nav, persistence) | PARTIAL | Room instrumented test + session tests; breadth pending. |
| UI/E2E (onboarding→session→interrupt→resume→review→recover) | PARTIAL | Emulator smoke walks route + restart; seeded full E2E route GAP. |
| Real-device testing (audio, voice, media, performance, permissions) | BLOCKED | Needs an authorized device route (owner's phone pass or approved alternative). Emulator insufficient per spec. |

## 41 Onboarding
| Requirement | Status | Evidence / note |
|---|---|---|
| Level/goals/topics/time/preferences; short adaptive diagnostic | NOT ASSESSED | |

## 42 Gamification
| Requirement | Status | Evidence / note |
|---|---|---|
| Minimal learning-focused only; no XP/coins/leaderboards/guilt | NOT ASSESSED | Streak display exists; rule audit pending. |

## 43–44 Roadmap, MVP priorities
| Requirement | Status | Evidence / note |
|---|---|---|
| Build vertically; complete experiences over many shallow screens | ADOPTED | Work order follows this; see the owner-facing checklist File. |

## 45 Definition of Done
| Requirement | Status | Evidence / note |
|---|---|---|
| Feature complete = interaction+nav+state+persistence+loading+error+empty+content+AI validation+theme+a11y+tests+no regressions+device where relevant | ADOPTED | Applied to statuses from 23 Nov onward; retrofit across features pending. |
| Placeholders never reported as complete | ADOPTED | Reporting rule in force (evidence-bounded statuses). |

## 46 Final product experience
Vision statement; realized through the sections above. No separate implementation claim.

---
Prepared 23 November 2026. This document rates only what it names; "NOT ASSESSED" means
exactly that. Update rule: a status changes only with the proof named in the row.
