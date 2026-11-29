# UI and navigation


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **Native audio sheet** (`PodcastAudioSheet`, `55154ddc`, 28 Nov) and **native video**
  (`VideoLearningPlayer`, `4b8f396`, 28 Nov); the WebView remains only as the provider-embed
  fallback for unresolvable sources (N1, `1d676e71`).
- **`DsStateView`** now carries SUCCESS + ACHIEVEMENT kinds (`d41435a1`) and is the skeleton
  surface for the Üben beat (`DsSkeletonLine`, `373cb4f5`).
- **NavHost reduced-motion** (`04ecf9d9`): transitions route through
  `reducedDuration(LocalReducedMotion.current, N)`.
- **`OnboardingIntroScreen` deleted** (`eb905ae3`, G11 — never wired as a first-run gate; no
  onboarding exists).
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

> **Last status (27 Nov 2026):** the five-destination navigation below is unchanged. What is new
> on top of it: the Focus Stage session visuals (scene stages, stage sounds with paired haptics,
> motion tokens with system reduced-motion support — `ui/theme/Motion.kt`, `ui/components/SceneStage.kt`);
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

Five primary destinations (`MainActivity.topDestinationsFor`):

- **Heute** (`CoachHomeScreen`) — personalized daily home: featured session, adaptive focus, due-review preview, weakness, quick-speaking, prominent resume.
- **Entdecken** (`ExploreScreen`) — authentic content, saved resources, native article reader, Thema/Quelle filters (§47.5).
- **Üben** (`UebenHubScreen`) — skill hub: spontaneous speaking, listening, reading (Lesesaal), writing, grammar (Roadmap), dialogues, and embedded curriculum modules/quizzes.
- **Coach** (`CoachHubScreen`) — adaptive intelligence center: skill evidence, decision feed, post-session adaptation, mini-paths, finish-date estimate; opens the Coach Debrief.
- **Profil** (`ProfileScreen`) — appearance ("Dein Stil", accent), learner settings, reminders/quiet hours, privacy, and data controls. Daily goal is a rotary `DsGoalKnob` (drag/tap/±, screen-reader custom actions); content interests are selectable image cards (`DsTopicInterestCard` gallery, accent check chip, count line).

Contextual sub-screens, not tabs: **Sprechen** (`SpeakHomeScreen` — opened from Üben and Coach: roleplay, naturalness coach, discussion/simulation), **Fortschritt** (`FortschrittScreen` — progress detail under Coach, including the LearningInsightEngine pattern card "Was dein Lernmuster zeigt"), **KI-Training** (`AiTrainingScreen` — opened from Coach: AI custom drills played through the arena flow and the Socratic coach Q&A), **Session** (`SessionPlayerScreen` — pause/skip/hint/ETA, activity-owned beats), **Story** (`StoryRoute`), **Roadmap** (`RoadmapPathScreen`). Onboarding was removed by owner decision (22 Nov 2026); the app opens straight into Heute. Check `MainActivity.kt` for the live route wiring; `ui/screens/` contains screen implementations.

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
