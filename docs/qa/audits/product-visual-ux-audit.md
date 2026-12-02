# Product visual & UX audit — Ä German C1 Mastery

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

Audit date: 27 Nov 2026 · Code: `main` @ `5069b49` (screens rendered on `572a363`; only a
one-line `ExploreScreen.kt` change landed between the two heads) · Rendering evidence:
screen-level Robolectric renders regenerated for this audit at 390 dp, 320 dp and 840 dp
(`BEAT_SCREENSHOTS=1`, `ScreenCoverageShotTest`, `RealContentShotTest`, `ExploreTabsShotTest`,
`HomeAndDockShotTest` — BUILD SUCCESSFUL) plus the persisted component shots.
Full suite on the same tree: 915 tests, 0 failures. Later the same day the premium visual/UX
mission (`a60263c`, `3f8ba4b`, `291f323`) took the suite to 159 classes, 929 tests, 0 failures,
0 errors, 79 skipped (`--rerun-tasks`).

## Verdict — what it feels like now

It reads as a **designed editorial product**, not a generic language app: deep near-black
canvas, one warm amber accent, serif display headlines with wide spacing, uppercase kickers and
hairline section rules carried through every primary screen. The session surface is genuinely
cinematic — stage backdrop, playback-tied waveform, phone-styled coach chrome, labelled option
stack. The gap to "premium, worth paying for" is no longer the shell; it is **consistency of the
immersive behaviour the session already has across the other four screens, plus state and
accessibility polish**.

## What works (keep, do not rebuild)

1. **Editorial identity is real and consistent.** Masthead pattern (kicker → serif headline →
   one supporting line) repeats on Heute, Entdecken, Üben, Coach, Profil, Fortschritt; section
   headers use the same small-caps + rule grammar (`CoachHubScreen.kt:186`, `ProfileScreen.kt`,
   `DesignSystem.kt`). Renders confirm it at all three widths.
2. **Heute now has a photographic focal point.** Full-bleed topic photo, amber badge
   ("45 MIN · 6 SCHRITTE"), credit chip, serif headline over the scrim, then the skill-row
   timeline with glyphs (`TodayJourney.kt`, `DomainHeroes.kt`). This is the composition rhythm
   the rest of the app needs.
3. **The session is the immersive reference.** Session chrome, phase ribbon, waveform hero,
   anchor-morph scopes, labelled stack with numbered options, one primary action
   (`VisualSessionBeat.kt`, `FocusStage.kt`, `SceneStage.kt`); reduced motion honoured in 9 UI
   files; sounds paired with haptics and a mute.
4. **Navigation is disciplined.** Five destinations, always-labelled dock, accent pill only on
   the selected item, `minimumInteractiveComponentSize()` and `contentDescription` on every dock
   item (`UiPolishPrimitives.kt:331-430`); 17 routes, no dead-end topology found.
5. **Typography and spacing tokens hold.** Serif display, sans body, `DsSpace` rhythm; no
   ad-hoc one-off font sizes in the primary screens.
6. **Reader surface is credible**: immersive overlay, word-lookup, drop-cap, save/source/next
   actions (`ArticleReader.kt:68+`).

## Prioritised issues

### P1 — breaks the premium promise

1. **Üben opens on a text wall with no primary action.** The first card ("Kollokationen im
   Review") is a dense block of questions, usage notes and example sentences with no CTA in the
   first viewport; the only strong action is the smaller "Spotlight" tile below
   (`redesign_ueben_390.png`, `UebenHubScreen.kt:146`). `UebenHubScreen.kt` carries no imagery at
   all (0 `Image`/`painterResource`); only `SpeakHomeScreen.kt` has 3 drawing uses and none in
   its first viewport. Why it matters: this
   is the "practice" tab users open daily; it currently looks like a document, not a training
   floor.
2. **Primary CTA on Heute sits below the fold.** "Session beginnen · N Min" exists
   (`CoachHomeScreen.kt:345`) but in the returning-learner render the first viewport ends inside
   the path timeline; the hero band itself has no action. Why it matters: the app's main job is
   one tap to start; the screen's most important button is not in the first screenful.
3. **Audio and video playback are structurally not reference quality.** Video is a raw
   `WebView` inside a 260 dp card (`PublisherMediaPage.kt:52-120`) — no native controls,
   theatre mode, scrubber or transcript sync. Audio lives in `PodcastTranscriptPlayer.kt:90`
   with a real player, but podcasts are not reachable from the primary tabs' first viewport.
   Why it matters: the brief's reference products are defined by their players.
4. **Empty/loading states are uneven.** `DsStateView` exists but is used in exactly three
   places (Explore, Reading library); the Coach Lernprofil empty state is one card with a text
   link and roughly 60 % of the screen blank (`redesign_coach_lernprofil_390.png`); skeletons
   exist only for Explore (`DsSkeleton`). Why it matters: first-run and low-data states are the
   first impression for every new learner.

### P2 — visible quality defects

5. **Explore card fallback looks unfinished.** When a resource has no hero, the card shows a
   bordered icon block, an all-caps "Top-Thema" pill, and one-line placeholder copy
   (`explore_tabs_artikel.png`: "Testquelle", "Offener Artikel", "Kurzbeschreibung zum Inhalt.")
   — the fallback needs a designed cover (pattern, typographic cover) rather than an icon
   placeholder (`ExploreScreen.kt:591+`, `:867+`).
6. **Accessibility gaps.** 30 `contentDescription = null` occurrences across UI; hero images on
   Explore cards and the Profile tiles carry no description. Icon-only controls default to
   40 dp (`DsIconChip`, `DesignSystem.kt:425`) and several are 32–44 dp without a minimum
   interactive size (Explore card pin, reader back chip). The dock gets this right — the
   pattern simply did not spread.
7. **Reduced motion is partial.** Infinite decorative animations in
   `VisualInfographics.kt:382`, `LiveVoiceRoleplayDeck.kt:129` and
   `VisualStoryLearningComponents` ignore `LocalReducedMotion`, while the session components
   honour it.
8. **Truncation is frequent.** Fortschritt chips read "Schätzung 52% · St…" and can-do
   sentences ellipsize mid-word ("…überprüfbares…", "sO-diagnose · konjunktiv-I-indirect");
   Heute review chips cut ("kurzfristig Ab…"). `redesign_fortschritt_real_390.png`.
9. **Session density.** Two stacked headers (session chrome, then step-card header) plus a meta
   bar, a phase ribbon and a labelled option stack compete in the top half
   (`redesign_session_player_fresh_390.png`). One meta line would preserve the cinema and
   reduce noise.
10. **Language mixing.** "Skip" (`SessionPlayerScreen.kt:339`) and "SPOTLIGHT"
    (`UebenHubScreen.kt:146`) are the only untranslated actions; "LIVE" and "Top-Thema" read as
    natural borrowings and can stay.

### P3 — polish and longevity

11. **Eight hero photos are reused across domains** (`DomainHeroes.kt`). Captions and credits
    are correct, but repetition will show with daily use; plan a second art-direction set and a
    rule for user-added/feed resources.
12. **Movie/photo credit line style** is good on heroes but absent everywhere else an image
    appears (Profile, roadmap nodes) — one credit component, used everywhere.
13. **No measurable contrast check** exists in the pipeline; muted secondary text on the
    near-black canvas is aesthetic but unverified against WCAG AA for body sizes.
14. **Feedback/celebration is quiet** (deliberate amber-only). Worth one more "earned moment"
    on session completion and streak milestones in the debrief (`CoachDebriefScreen.kt`).

## Screen-by-screen

| Screen | Visual standard | What holds it back |
|---|---|---|
| Heute | Close: masthead, ring, photographic cover, skill timeline | CTA below fold; "Neue Ausdrücke" chip overflow; no action on the cover itself |
| Entdecken | Editorial and distinctive when a hero resolves | Icon-placeholder fallback; source/licence prose occupies half the first screen; feed articles and podcasts lack a first-class player entry |
| Üben | Clear headline and segmented "Spotlight" tile | First card is prose with no CTA; no imagery; scenario cast only appears further down |
| Coach | Segment control + cards read cleanly; §47.7 rows now carry evidence/confidence | Empty state sparse; section area blank without data |
| Profil | Strong editorial structure; library tiles consistent | Settings list is long prose; icon-only affordances small; one image in the whole screen |
| Fortschritt | Honest, well-labelled evidence | Chip truncation; long can-do sentences clipped; no coverage visualisation |
| Session | The product's best surface — cinematic, focused, one primary action | Density in the chrome (improved 27 Nov: exit on the eyebrow row, title on its own row); small uppercase links |
| Reader overlay | Excellent: word lookup, drop cap, save | Next/back affordance small; no progress within article visible in render |

## Visual-language review

- **Colour:** one accent used with discipline; tonal layering works; night-only enforced
  (`ThemeMode` = SYSTEM/DARK only). No change requested.
- **Type:** serif display + sans body is the identity; keep. Body text is sometimes set at the
  same visual weight as meta text in dense cards (Üben, Fortschritt) — hierarchy needs a step.
- **Photography:** present and well-graded on Heute/Entdecken when a hero exists; absent on
  Üben/Profil. The brief's "photo-first cards with source/caption treatment" is currently
  true for one tab only.
- **Composition rhythm:** Heute alternates full-bleed and dense blocks; other tabs are uniform
  card stacks — the exact pattern the earlier review flagged, now fixed on Heute only.

## Motion, accessibility and states

- Motion tokens (120–400 ms) and reduced-motion plumbing exist and are used in session
  components; decorative infographics bypass them.
- Dock: fully labelled, 48 dp+, selected state by pill + icon + label — this is the model to
  copy into icon chips.
- Focus order and semantics: text-first screens read correctly; image-heavy cards do not
  announce their imagery.
- States: loading = skeleton (Explore only), empty = three different bespoke patterns, error =
  three phrasings ("Erneut versuchen", "Erneut laden", "Erneut bewerten"). One
  `DsStateView` contract is needed.

## Language and credibility

- German microcopy is warm and adult ("Dein nächster Schritt.", "Wo du gerade stehst.",
  "Noch keine belastbaren Daten … Die Werte sind Startannahmen, kein Nachweis.") — keep.
- Credibility markers are unusually good: estimation labels, "kein Nachweis", photo credits,
  publisher/source names, Quellen & Lizenzen on-screen.
- Fix "Skip" → "Überspringen"; keep LIVE, Top-Thema, Spotlight as natural borrowings.

## Requested change list (execution-ready)

1. **Üben opener:** convert the first block into a visual "today's drill" cover (context photo
   + one CTA "Drill starten · N Min") and push the reference text behind an expander.
2. **One-tap Heute:** add the primary start action to the hero band; keep the existing button
   as secondary below the path.
3. **Player programme:** native audio player sheet accessible from Entdecken and Üben; native
   video surface (controls, scrub, transcript) replacing the raw WebView card; theatre layout.
4. **State system:** adopt `DsStateView` + skeletons for every data-backed module (Coach,
   Heute, Fortschritt, Üben, Session error/retry).
5. **Explore fallback cover:** designed typographic/pattern cover for hero-less resources
   instead of the icon block.
6. **A11y sweep:** descriptions for hero and library imagery; 48 dp minimum on all icon-only
   controls; reduced-motion guard on decorative infinite animations.
7. **Truncation pass:** Fortschritt chips/sentences, Heute review chips, session meta.
8. **Session chrome simplification:** one meta line; keep the stage, waveform and option stack.
9. **Credits + art direction:** one credit component everywhere; second hero set for domain
   rotation.
10. **Contrast measurement:** add a computed WCAG check for token pairs used for body text.

## Evidence and limitations

- **Inspected:** code paths cited above; full-screen renders at 390/320/840 dp regenerated for
  this audit (Heute returning, Entdecken, Üben, Coach Lernprofil, Profil, Fortschritt, Session,
  dock); component renders (hero band, phase ribbon/skeleton/empty state, scene backdrop);
  Robolectric render tests pass.
- **Not verified:** physical-device rendering and performance (no device or emulator in this
  workspace); TalkBack/VoiceOver traversal; measured contrast ratios; WebView video behaviour
  and network playback; motion timing on real hardware; iOS.
- Claims about visual quality are based on the rendered PNGs listed above, not on source alone;
  where a state was not rendered (e.g. Coach with data, article reader in-flow), the report
  says so instead of assuming.

## Implementation status — 27 Nov 2026 (evening)

Batches `a60263c` and `3f8ba4b`, follow-up `291f323`. Code references are to the current tree.
"Done" means the change exists in code and was seen in a render; where a state was not
rendered it is marked partial.

| # | Item | Status | What exists now |
|---|---|---|---|
| 1 | Üben opener | Done | Photo cover (`DomainHeroBand`, meeting photo) with "Kollokationen" over the scrim and a full-width "Drill starten · N Min" `DsGlowButton` (`testTag "uben_drill_start"`) opening the AI drills; collocations and transfer stay behind "Alle Wendungen & Transferaufgabe". |
| 2 | One-tap Heute | Done | `HeroStartAction` inside the cover (`testTag "start_session_btn"`), existing button kept as secondary below the timeline; hero 264 dp when the CTA is present so the path stays in the first viewport at 320 dp. |
| 3 | Player programme | Done | Superseded 28 Nov by the native theatre (`4b8f396` + this run): `VideoLearningPlayer` decides a direct stream through `VideoSourcePolicy` and plays it in an ExoPlayer `PlayerView` — seek, elapsed, play/pause, speed, fullscreen, caption ribbon, transcript strip; external-host fallback only when policy refuses. See "Implementation status — 28 Nov 2026 (media surfaces)" below. |
| 4 | State system | Partial | `DsStateView` in Coach Lernprofil, Explore, the reader (2 sites) and the session player. First paint is covered app-wide by `AppStartupSkeleton` (any screen while `controlState` is null); per-screen skeletons exist in Explore only. Heute, Fortschritt and Üben keep their own empty/error patterns. The skeleton's pulse now holds still under reduced motion (`StartupSkeletonMotionTest`). |
| 5 | Explore fallback cover | Done | `TypographicCover` for hero-less sources (`ExploreScreen.kt:774`, used at 876–878) — format-led cover instead of the icon block. |
| 6 | A11y sweep | Partial | `DsIconAction` 48 dp on Explore back/save; descriptions on hero bands, topic imagery and the media page; reduced-motion guards on stage glow and anchor morphs. Profil library tiles and several icon-only controls are unchanged. |
| 7 | Truncation pass | Done | Fortschritt tier moves to a caption line with uncut values; Heute review chips and session meta no longer clip. |
| 8 | Session chrome | Partial | "Überspringen" instead of "Skip", designed empty/retry state, glow honours reduced motion. Done 27 Nov: a named 40 dp "Sitzung verlassen" `DsIconAction` (48 dp target) sits on the eyebrow row and the phase title moved to its own row, so the eyebrow, exit, title and `nn / 07` counter no longer compete for one line (`SessionExitControlTest`, 390 dp and 320 dp). Small uppercase links unchanged. |
| 9 | Credits + second hero set | Partial | One `ImageCredit` component (compact variant) plus a section credit line on the profile; no second photo set was added. |
| 10 | Contrast measurement | Done | `ThemeContrastTest` checks WCAG 2.1 ratios for body text on every surface, accents, status colours and ink on buttons. |

Open from the findings above that were not in the change list: Coach/Heute/Fortschritt skeletons,
coverage visualisation on Fortschritt, a first-class podcast entry, and one earned celebration
moment in the debrief.

## Implementation status — 28 Nov 2026 (media surfaces)

Work: `4b8f396` (native video + premium media surfaces), `4672d69` (three reference gaps),
`ab830de` (poster, waveform states, cover glow) and this run (video gutter and header wrap,
article pixels rendered). Verified by rendering, not by reading source.

| Surface | Status | Evidence |
|---|---|---|
| Video | Done, device playback unverified | `VideoNativeFrameRenderTest` renders the native theatre at 390 dp and 1280 dp with a policy-approved `.m3u8` stream, asserts seek/elapsed/play/speed/fullscreen, asserts the external fallback is absent, and asserts the header pill and control column keep a 12 dp gutter. The stage opens on the credited topic photograph (`video_poster`, "THEMENBILD") and hands over to the player once playback starts. Decoded video pixels cannot exist in this container. |
| Audio | Done | `ListeningTimelineRenderTest` proves both states of the timeline: with real RMS samples it draws and announces a live level; detached from the meter it is a plain scrubber with chapter ticks and claims no level. The bars are centred on the playhead and capped at 42% of the height each way, so rounded caps stay inside the 32 dp canvas — the earlier 62% baseline drew the lower half past the bottom edge of the captured shot. `waveformBarSpan` is the tested geometry behind it. No waveform is invented where no amplitude data exists. `PodcastCoverArtworkRenderTest` renders the episode cover without publisher artwork: the app's own warm artwork (`podcast_cover_artwork`), not bare typography, while a feed-supplied image still renders under its published label. |
| Article | Done | `ArticleHeroPhoneRenderTest` / `ArticleHeroDesktopRenderTest` render an article whose source supplies no image at 390 dp and 1280 dp: credited app photograph, "APP-GRAFIK · NICHT VOM ANBIETER" label, one headline that sits inside the photo's bounds, a hero at least 300 dp tall that runs edge to edge of the screen (`hero.left ≥ 0`, `hero.right ≥ width − 1`), and no overflow. `ArticleReaderInteractionTest` keeps the behavioural coverage. |

Known gaps after this pass: no native audio *sheet* (podcasts open on their own page), the video
poster never shows a decoded frame in tests, and the device checklist still lists playback as
`PENDING-DEVICE`.

