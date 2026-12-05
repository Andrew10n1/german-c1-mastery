# UI and navigation

> **Update (5 Dec 2026 (Berlin), Instinct):** `werkstatt` was removed from code (lane P). Coach and Profil open from the Studio header and from Heute. Statements below about CI not running or a self-hosted runner are historical: CI is on GitHub-hosted runners and green on `40e2a3b`. Current guide: [APP-GUIDE-2026-12-05](../APP-GUIDE-2026-12-05.md).



## Update — 30 Nov 2026 (Sonare first-run introduction)

- `SonareWelcomeScreen` is now the one-time first-run entry for a normal launch. It is a single cinematic brand introduction with one action, not a questionnaire or account setup wizard; pressing it records only a local `welcome_completed` preference.
- A cold-start reminder deep link bypasses the introduction so the requested destination is not hidden behind onboarding.
- After the introduction, the app opens Heute. The previous note that onboarding was deleted is historical and is superseded by this lightweight entry.
- The welcome visual uses the Sonare wordmark and custom sound mark; it does not change placement, curriculum or learner data.
- **Not visually verified yet:** the current first-run screen has a Compose interaction test, but Android CI has not reached Gradle on the self-hosted runner and no current device screenshot has been reviewed.

## Update — 30 Nov 2026 (four-destination shell)

The shell the owner asked for on 30 Nov 2026 retires the five-tab dock: the dock is
**Heute · Entdecken · Studio · Bibliothek**, and Coach/Profil left it.

| Destination | Route | Screen | Role |
|---|---|---|---|
| Heute | `hub` | `CoachHomeScreen` | Daily home; the one loud action is starting today's session. A quiet line above the stage opens Coach and Profil. |
| Entdecken | `explore` | `ExploreScreen` | Authentic sources, filters, in-app reader/player sheets. |
| Studio | `studio` | `StudioScreen` (new) | Four practice rooms — speaking (photo stage), listening (waveform band), reading (curriculum pull-quote), writing (ruled sheet) — plus a tools rail: Wiederholung (live due count), Prüfung, Lehrwerk. |
| Bibliothek | `bibliothek` | `BibliothekScreen` (new) | Saved words with the sentence they were met in and their source, saved sources as a numbered index, Lesesaal entry. |

- `MainActivity.topDestinationsFor` returns these four; `dockRouteFor` keeps
  practice sub-screens on Studio (`uben`, `exam`, `speak`, `lesesaal`, `listening`,
  `writing`, `werkstatt`) and Coach/Profil/Roadmap/Fortschritt/KI-Training on Heute.
- `ROUTE_UBEN` still exists as the curriculum/quiz workshop behind Studio's tools
  rail, so the reminder deep link (`DEST_REVIEWS = "uben"`) is unchanged.
- This deviates from `docs/MASTER-SPEC.md` §05/§47.1 as written (five destinations
  including Üben and Coach). The deviation is an owner order of 30 Nov 2026; the spec text
  itself is not rewritten, and reconciling §05/§47.1 is an open item recorded in
  [`../qa/master-spec-traceability.md`](../qa/master-spec-traceability.md).
- Change note: [`../changes/2026-11-30-four-destination-studio-bibliothek.md`](../changes/2026-11-30-four-destination-studio-bibliothek.md).
- **NOT verified in this pass:** no device pass, no rendered screenshot of the new
  shell at a real size; the Kotlin compile and unit suite were attempted on the
  8 GB workspace and are reported with their real result in the change note.

## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **Native audio sheet** (`PodcastAudioSheet`, `55154ddc`, 28 Nov) and **native video**
  (`VideoLearningPlayer`, `4b8f396`, 28 Nov); the WebView remains only as the provider-embed
  fallback for unresolvable sources (N1, `1d676e71`).
- **`DsStateView`** now carries SUCCESS + ACHIEVEMENT kinds (`d41435a1`) and is the skeleton
  surface for the Üben beat (`DsSkeletonLine`, `373cb4f5`).
- **NavHost motion** (`04ecf9d9`): transitions route through shared duration
  helpers. (Reduced-motion routing removed 2 Dec 2026, Instinct — the feature
  no longer exists; full motion always.)
- **`OnboardingIntroScreen` deleted** (`eb905ae3`, G11 — never wired as a first-run gate; no
  onboarding exists).
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** the five-destination navigation below is unchanged. What is new
> on top of it: the Focus Stage session visuals (scene stages, stage sounds with paired haptics,
> motion tokens (system reduced-motion support removed 2 Dec 2026, Instinct) — `ui/theme/Motion.kt`, `ui/components/SceneStage.kt`);
> the Coach hub now meets §47.7 (Lernprofil four-part rows over ten dimensions, "Nächste 3
> Sessions" plan, "Warum das wichtig ist" priority) via `SessionPriorityPlanner`; and the main
> surfaces lead with photography (Entdecken full-bleed card heroes, Heute visual session cover,
> Üben scenario artwork) through the new `ui/components/DomainHeroes.kt`. The §47.7 and
> photography parts landed on `main` (`a60263c`, `3f8ba4b`).
>
> **Later on 27 Nov (visual/UX mission):** the cover itself is now the start action on Heute
> (`HeroStartAction`, 264 dp hero so the path stays visible at 320 dp); Üben opens with
> "HEUTE IM REVIEW" behind a `DsIconChip` cover and an expander; Entdecken renders a
> `TypographicCover` when a source has no photo; icon-only controls use `DsIconAction` (48 dp);
> the session skip label is "Überspringen". Details and remaining gaps:
> [visual/UX audit](../qa/audits/product-visual-ux-audit.md) and
> [change note](../changes/2026-11-27-premium-visual-ux-mission.md).

## Entry and primary flow

Source paths below are relative to `app/src/main/java/com/example/`.

`MainActivity` hosts `GermanC1AppRoot`, applies the selected theme, collects `MainViewModel` state with lifecycle awareness, and defines the Compose navigation graph.

Four dock destinations (`MainActivity.topDestinationsFor`, since 30 Nov 2026):

- **Heute** (`CoachHomeScreen`, `hub`) — personalized daily home: featured session, adaptive
  focus, due-review preview, weakness, quick-speaking, prominent resume. The quiet masthead
  line opens **Coach** (`CoachHubScreen` — skill evidence, decision feed, post-session
  adaptation, mini-paths, finish-date estimate, Coach Debrief) and **Profil**
  (`ProfileScreen` — appearance "Dein Stil", accent, learner settings, reminders/quiet hours,
  privacy, data controls; daily goal is a rotary `DsGoalKnob`; interests are image cards).
- **Entdecken** (`ExploreScreen`, `explore`) — authentic content, saved resources, in-app
  article reader and audio/video sheets, Thema/Quelle filters (§47.5).
- **Studio** (`StudioScreen`, `studio`) — four practice rooms (speaking, listening, reading,
  writing) and a tools rail into **Üben** (`UebenHubScreen`, `uben`: skill hub with
  spontaneous speaking, listening, Lesesaal, writing, Roadmap, dialogues, curriculum
  modules/quizzes — the Lehrwerk tile opens this too), Prüfung
  (`ExamSimulationScreen`).
- **Bibliothek** (`BibliothekScreen`, `bibliothek`) — saved words with their sentence and
  source, saved sources, Lesesaal entry.

Contextual sub-screens, not tabs: **Sprechen** (`SpeakHomeScreen` — opened from Studio and Coach: roleplay, naturalness coach, discussion/simulation), **Fortschritt** (`FortschrittScreen` — progress detail under Coach, including the LearningInsightEngine pattern card "Was dein Lernmuster zeigt"), **KI-Training** (`AiTrainingScreen` — opened from Coach: AI custom drills played through the arena flow and the Socratic coach Q&A), **Session** (`SessionPlayerScreen` — pause/skip/hint/ETA, activity-owned beats), **Story** (`StoryRoute`), **Roadmap** (`RoadmapPathScreen`), **Placement** (`ROUTE_PLACEMENT`). The mandatory onboarding wizard remains removed by the 22 Nov owner decision. A one-time, skippable Sonare introduction now precedes Heute on a normal first launch; a reminder deep link bypasses it. Check `MainActivity.kt` for the live route wiring; `ui/screens/` contains screen implementations.

## State and actions

`MainViewModel` is the UI boundary for state exposed by the controller, evaluations, resource discovery, and preferences. Composables should render the supplied state and invoke callbacks for user intent. Keep network/database work outside composables and represent loading, success, and error states explicitly.

## Main source locations

- `MainActivity.kt` — navigation and top-level screen composition.
- `ui/MainViewModel.kt` — UI state and action orchestration.
- `ui/screens/` — screen-level flows.
- `ui/components/` — reusable cards, controls, visual lessons, and audio interactions.
- `ui/icons/` — app icon definitions and theme-specific mappings.
- `ui/theme/` — Material theme, palette, typography, and shared design primitives.

## UI change checks

- Verify both entry and return navigation for a screen.
- Cover loading, empty, success, and error states where the feature supports them.
- Keep labels and accessibility semantics attached to controls and theme-independent meaning.
- Check long text and font scaling on a smaller device; visual verification is tracked in the [device checklist](../qa/device-checklist.md).
