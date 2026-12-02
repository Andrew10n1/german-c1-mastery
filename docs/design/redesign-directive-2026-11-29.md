# Redesign directive — German C1 Mastery (29 Nov 2026)

> **Update 2 Dec 2026 (Berlin), Instinct:** the reduced-motion feature (setting, `LocalReducedMotion`, all code paths and tests) was removed app-wide on the owner's directive. Mentions below are historical. See `docs/changes/2026-12-02-reduced-motion-removal.md`.

**Status: BINDING.** This document is the governing art direction for the
full UI/UX, visual-design, immersion and learning-experience transformation of
the app. It replaces any generic design philosophy previously in force
(including the design-standard spec's type/colour defaults where they conflict
— see §1.4). Implementation lanes work from this document, not from the
reference screenshots alone and not from the pre-existing audit language.

**Date:** 29 Nov 2026 · **Repo:** `Andrew10n1/german-c1-mastery`, branch `main`
**Base HEAD for the evidence in this document:** `2776b282`
("Design system KDoc: correct stale lime/Playfair references to the shipped
amber/Spectral system (29 Nov 2026, lane E)", 2026-11-29T00:02:49Z) —
verified live via `list_commits` at writing time. The screen inventory in §3
was taken from `docs/qa/transformation-inventory-2026-11-29.md`, itself based
at HEAD `37a7a6f7` (96 commits since audit HEAD `3ce0aa4`); HEAD has moved
since, so **every file:line below must be re-verified live before editing**
(the inventory's G21 rule — HEAD moves under parallel work; fetch live first,
never edit from a stale copy).

**Sources read for this directive:**

- User-supplied reference screenshots (viewed 29 Nov 2026, 01:0x CET):
  `~/workspace/user/files/1000398713_0_pnf1.jpg` ("Help Request / The
  experience we want"), `~/workspace/user/files/1000399246_0_wktq.jpg`
  (Dweller editorial article reader), `~/workspace/user/files/1000399244_1_fqx3.jpg`
  (National Geographic adaptive app board). See §2.
- `docs/qa/transformation-inventory-2026-11-29.md` (live, base HEAD
  `37a7a6f7`) — the 30-surface inventory, design-system check, dead-code /
  placeholder sweep, media inventory, exclusions and build/test status. All
  file:line evidence in §3 comes from that inventory unless stated otherwise.
- Local implementation log
  `~/workspace/goals/german-c1-mastery-audit/files/implementation-progress.md`
  (LOCAL ONLY — not in the repo): visual-pass pushes 1–5, lane E reduced-motion
  work, and the state recorded in §7. Progress-log claims are carried, not
  re-proven here, and are labelled as such where they matter.

**Owner decisions already in force (do not re-litigate):**

- Work on `main`, push after each phase (blanket authorisation, 28 Nov 2026).
- Teacher-review work is left alone entirely (§7.1).
- No mandatory onboarding wizard (§41 of the master spec;
  `MainActivity.kt:225–227` — "Onboarding gate removed (owner, 22.11.)").
  See §4.3 for what follows from this.
- Target: 15/15 in every completion area; 10 is the floor, not the ceiling
  (owner, 28 Nov 2026, 20:20 CET). Scores are earned with evidence, never
  inflated.

---

## 1. The governing art direction (binding rules)

### 1.1 The app is three things at once

1. **An editorial language publication.** Sophisticated typography, composed
   layouts, German content beautifully presented. The app should read like
   something a reader picks up, not something a user configures.
2. **A modern learning instrument.** Information is visualised so that
   language patterns become understandable: timelines, sentence structures,
   maps, diagrams. A visual that does not teach is decoration and does not
   belong.
3. **An immersive media product.** Audio, video, articles and photography are
   the content — not thumbnails in generic cards. Each medium is presented in
   the form its medium demands.

A screen that is only one of the three has failed. A reading screen that is
beautiful but teaches nothing fails. A grammar screen that teaches but looks
like a form fails. A media screen that treats a podcast like a list row fails.

### 1.2 Design characteristics (non-negotiable)

- **Deep ink background, not flat black.** The shipped dark-only palette
  (`ui/theme/Color.kt`) is the base; ink has depth. Never ship a pure-black
  void with floating white cards.
- **Asymmetric editorial composition, not equal-sized card grids.** Lead with
  one dominant element (a headline, a photograph, a sentence, a waveform);
  subordinate the rest. If a screen can be described as "a grid of N equal
  cards", it is wrong.
- **Large expressive serif headlines + precise sans-serif UI.** German is the
  visual centrepiece: the German sentence, headline or quotation is the
  largest, most carefully set thing on the screen. UI chrome (labels, buttons,
  metadata) is small, precise sans-serif and gets out of the way.
- **Large cinematic crops, not tiny thumbnails.** Photography and artwork are
  shown at a size where they can be looked at. A 48dp thumbnail next to a
  title is a catalogue, not a publication.
- **Restrained accent colour, used to convey meaning.** Accent marks the
  thing that matters (the verb that moved, the word that changed meaning,
  the current sentence, the weak pillar) — it is not a brand wash. One accent
  doing one job per screen.
- **Information visualised.** Timelines, sentence structures, maps,
  diagrams, argument maps, word webs — wherever a pattern can be *shown*
  instead of *described*, show it. See §3.3 for the grammar set.
- **Quiet, unobtrusive navigation.** The five destinations
  (Heute / Entdecken / Üben / Coach / Profil) are a quiet dock, not a
  competing visual system. Navigation never shouts over content.
- **Cards ONLY when content genuinely requires separation.** A card is a
  container for a thing that needs a boundary (a player, a self-contained
  exercise, a quoted passage). It is not the default layout primitive. The
  default is composed space: headline, image, text, rhythm.
- **Interaction-driven motion that demonstrates a transformation or a state.**
  Motion shows something changing: a verb moving to the end of a clause, a
  hypothetical replacing a reality, a waveform advancing, a state resolving.
  Motion that merely decorates (entrance flourishes, glow pulses) is removed.
  All motion honours reduced motion (see §5.4).
- **Variable density.** Spacious for reading; information-rich for exercises.
  Density follows the task, not a global template.

### 1.3 Consistency WITHOUT uniformity

The design system has **FIXED rules** and **FLEXIBLE rules**. Fixed rules are
the same everywhere: typography scale, spacing system, surface elevation,
interaction states, iconography, accessibility behaviour. Flexible rules vary
by content: hero height, image placement, content density, section
composition, number of visual elements, layout direction, media treatment.

Consequence, stated plainly: **an article, a grammar lesson, a podcast and a
speaking session must NOT have identical layouts because they share
components.** Sharing tokens is consistency. Sharing a layout is uniformity,
and uniformity is the failure this directive exists to remove. If two
different content types end up with the same screen shape, one of them is
wrong.

### 1.4 The shipped system is the system (ratified here)

The inventory (§3 of the transformation inventory) found the code's de facto
system and the old spec disagreeing. This directive **ratifies the shipped
system** and closes the open ratification question (inventory G10) for the
purposes of the redesign:

- **Type:** Spectral (serif — headlines, German centrepieces, reading body)
  + Plus Jakarta Sans (sans UI) + Space Grotesk + JetBrains Mono, as shipped
  in `app/src/main/res/font/` (6 files) and `ui/theme/Type.kt`. The spec's
  Literata / Manrope / Inter do **not** apply.
- **Accent:** amber `#E8A33D`, as shipped. The spec's lime `#D5FF55` does
  **not** apply. (The KDoc correction at HEAD `2776b282` already records this
  in code; lanes must not reintroduce lime or Playfair references.)
- **Correction already landed, do not regress:** Zinnober `#D64B45` →
  `#F0705F` for WCAG (`886659c3` + pinning test).

Any design doc, mock or lane instruction that still cites Literata, lime or
Playfair is stale and must be corrected on sight, not followed.

### 1.5 The five tests — every redesigned screen must pass all five

1. **Art direction.** Could this belong to a premium product, not a template
   Android app? If it could be mistaken for a generated starter template,
   it fails — even if it is dark, well-typed and rounded.
2. **Learning purpose.** Does the composition help the learner understand,
   remember or practise something? A beautiful screen that teaches nothing
   fails; a didactic screen whose layout fights the lesson fails.
3. **Hierarchy.** The most important thing on the screen is identifiable
   without reading everything. There is one dominant element; everything else
   is visibly subordinate.
4. **Originality.** The composition is appropriate to its content, not
   another card stack. An article looks like an article; a podcast looks
   like an audio product; a grammar pattern looks like a diagram.
5. **Execution.** Typography, spacing, images, motion, alignment and states
   are polished at real mobile resolution — on the device, not only in a
   preview. Ragged alignment, clipped type, dead space, or a state that was
   never designed (empty / error / offline / loading) fails the screen.

**A screen with dark backgrounds, nice type and rounded containers does NOT
pass.** That combination is the floor. The five tests are the bar, and §6
defines the evidence required before any screen may be called complete.

### 1.6 What is REMOVED from the current visual approach

Remove — not restyle, remove — the following wherever they appear (§4 gives
the concrete deletions):

- Generic card-based dashboards (a heading followed by a grid of equal
  rounded boxes is the defining failure).
- Every section with the same layout (identical section headers + identical
  card rows repeated down a screen).
- Large headings followed by multiple identical rounded boxes.
- Decorative gradients / glow without a purpose (including the `auroraWash`
  on the paywall and any equivalent wash elsewhere — if a gradient does not
  carry information or legibility, delete it).
- Generic AI chat screens (a wall of assistant text in chat bubbles is not a
  speaking product — see §3.5).
- Statistics that do not inform the learner's next action (a number that
  does not change what the learner does next is decoration; delete it or
  connect it to a decision).
- Gamification elements competing with educational content (streaks, rings
  and badges are subordinate instruments, never the hero of a screen).

---

## 2. Reference standards — what the three screenshots teach

These are standards, not mockups to copy pixel for pixel. Each teaches a
different part of §1. Lanes must be able to say, for any screen, which
reference it is following and why.

### 2.1 The original standard — `1000398713_0_pnf1.jpg`
("Help Request / The experience we want")

Three panels, one standard applied to three media:

- **Article reader** — "Editorial typography, immersive reading." The
  article is the screen: serif headline, narrow body column, section
  subheads, no chrome competing with the text.
- **Audio player** — "Expressive artwork, waveform, elegant." Square
  artwork ("The Architecture of Focused Silence"), a visible waveform,
  "Explore this" / "Save Moment" actions. The player is an audio product,
  not a list row with a play button.
- **Video player** — "Immersive viewing, unobtrusive…" The video fills the
  frame; controls are on-frame and get out of the way.

Lesson: **one standard, three different layouts.** The standard is the
quality bar (typography, artwork, restraint); the layout follows the medium.
This is the origin of §1.3.

### 2.2 Dweller editorial reader — `1000399246_0_wktq.jpg`

- **Cover screen:** full-bleed 3D-catacomb photograph, `DWELLER` masthead,
  date (`DEC 5, 2024`), large serif headline ("Exploring the Depths: A dive
  into 3D models of ancient catacombs."), a short standfirst, a `READ ARTICLE`
  pill, a quiet repost chip. The photograph does the work; the type sits on
  it with confidence; nothing else competes.
- **Article body:** date, the same serif headline, a narrow body column with
  generous line-height, a "Key Discoveries and Methodological Advances"
  subhead with bullets. Deep blue/ink background throughout — ink, not black.

Lesson for Lesen and Entdecken: **the cover is an editorial object** (image
+ masthead + date + headline + one action), and **the body is a serious
reading column**. Both halves are designed; neither is a card.

### 2.3 National Geographic adaptive board — `1000399244_1_fqx3.jpg`

- "Explore Today" hero over full-bleed portrait photography.
- Category screens as **lists over portrait photos** (Science / Travel /
  Adventure / Animals / Environment / History / Culture; Mammals / Reptiles /
  Birds / Fish / Amphibians / Invertebrates with counts) — the list *is* the
  photography, not a menu beside it.
- Dated story lists ("24 August — Vintage Photos of Royalty Around the
  World"; "22 August — Death of a Dynasty: How the Romanovs Met Their End";
  "16 August — How People Make Only a Jar of Trash a Year").
- A feature ("Death of a Dynasty"), a "Photo of the Day" ("At Night Gray Reef
  Sharks Hunt"), a travel guide with a map ("Florida Travel Guide"), a video
  tile ("Category 5 Hurricane").

Lesson for Entdecken and Heute: **a different layout per content type.**
Hero, dated list, category-over-photo, feature, photo-of-the-day, guide-with-
map, video tile — seven treatments on one board, one quiet navigation, no
two alike. This is the model for §3.2 and the proof that variety is
achievable without chaos, provided the type scale, spacing and navigation
stay fixed (§1.3).

---

## 3. Screen-by-screen redesign instructions

Status words (from the inventory): ALIGNED = meets the reference standard on
code evidence (device/screenshot verification still pending unless stated);
PARTIAL = standard work landed on part of the surface; NOT STARTED = no
transformation evidence in code or log; VISUAL PASS = owned by the running
visual pass — verify in place, do **not** re-implement.

All paths are under `app/src/main/java/com/example/` unless stated otherwise.
`MainActivity.kt` route numbers are from the inventory (base HEAD
`37a7a6f7`); re-verify live.

### 3.1 HEUTE — a personal learning editorial, not a dashboard

**Screen:** Heute — `ui/screens/CoachHomeScreen.kt:64`, route `hub`
(`MainActivity.kt:430`). Inventory status: **PARTIAL**. Related surfaces:
`ui/screens/TodayJourney.kt:63` (`HomeMasthead`, `:188` `TodayPathHero`,
`:334` `HomeActionTile` — PARTIAL), `ui/screens/DuInsights.kt:57`
(`StreakCalendarCard`), `:202` (`ProficiencyTrendCard` — PARTIAL),
`ui/screens/DailyBeatTransferCards.kt:118`, `:509` (PARTIAL).

**What is there now (do not defend it):** a radar chart now wired in
(`C1RadarChart`, import `:33`, usage `:465`, commit `03e2a88f` — VISUAL PASS,
verify, do not move it), `DsSkeletonLines` `:434`, `DsStateView` `:439`,
`HomeStatRow` `:480`, deterministic hero variety + accessibility descriptions
landed earlier. That is component work, not a redesign: there is no evidence
of a full Heute redesign beyond it.

**Redesign — model composition (binding):**

```
SONNTAG · 29 NOVEMBER
"Dein Deutsch. Eine Stufe höher."
[today's focus — one line, specific, e.g. the weakest pillar in words]
01  Sprachgefühl
TODAY'S ROUTE — 3 timed items
```

- Heute is **an issue prepared for today's learner**. It has a date line, a
  headline, a focus, and a route — the way a newspaper has an edition. It is
  NOT "good morning → 5 cards → streak → stats → lessons".
- **Composition must be DYNAMIC based on actual weaknesses.** If listening
  is the priority, listening dominates the screen — larger, first, with the
  strongest imagery. If there is a review backlog, the screen reflects it
  (the backlog is the story, not a badge on a card). If grammar is the gap,
  the grammar pattern leads. **No static dashboard for every user.** Two
  learners with different weaknesses must not see the same screen.
- The route is **three timed items**, not an open-ended list. Each item says
  what it is, how long it takes, and why it is there today (tied to the
  focus). `TodayPathHero`, `DurationSegments` (`TodayJourney.kt:294`) and
  `QueueTail` (`:277`) are the raw material — recompose them into the
  editorial issue, do not just restyle them in place.
- `HomeStatRow` (`CoachHomeScreen.kt:480`) and the `DuInsights` streak /
  proficiency visuals: keep **only** what informs the next action. A stat
  that does not change what the learner does next is deleted (§1.6). The
  streak calendar is never the hero. The radar chart stays where the visual
  pass put it ("Dein Stand", gated on `pillarSnapshots.isNotEmpty()` so an
  empty grid never renders as a false profile) — it is a diagnostic
  instrument, and it must read as one, not as a dashboard widget.
- `hero_editorial_focus` (orphan, wired as empty-queue cover in
  `TodayJourney.kt:229`, commit `c2851069`) — the empty-queue state is an
  editorial moment too: an empty route still gets a composed cover and a
  next step, not a blank card.

**Five-test notes for Heute:** hierarchy = the focus + the first route item
must be identifiable without reading everything; learning purpose = the
screen must answer "what do I do next and why" in one glance; originality =
no two learners' issues look alike.

### 3.2 ENTDECKEN — an editorial publication, not a content catalogue

**Screen:** Entdecken — `ui/screens/ExploreScreen.kt:124`, route `explore`
(`MainActivity.kt:456`). Inventory status: **PARTIAL (audio ALIGNED)**.
Related: article reader (§3.4), audio sheet (§3.4), video player (§3.4),
reading library (§3.4).

**What is there now:** native `PodcastAudioSheet` (`:1229`,
`ModalBottomSheet` `:1240`) + `PodcastPlayerCard`; square artwork,
"Moment speichern" (`PodcastTranscriptPlayer.kt:763`), `onExploreThis`
(`:237`, `:754–757`); `WordMeaningSheet` `:785`; `DsStateView` `:569`;
legacy `CircularProgressIndicator` `:245` still present alongside
`DsStateView`. Open defects: word-tap defect G1, device failures G2, card
fallback G20.

**Redesign — binding:**

- Entdecken is a **publication with a front page**: a featured article with
  a **large photograph** (Dweller cover treatment, §2.2), a podcast story
  with **its own editorial identity** (artwork, title, voice — not a
  thumbnail + title row), a topic-based stream, and German expressions
  **extracted from the content** (an expression is shown in its sentence,
  with its source — it is evidence of the language, not a vocabulary list).
- **Difficulty is shown subtly, not as a giant badge.** A quiet marker in
  the metadata line. A learner should discover the difficulty; it should
  never shout louder than the headline.
- **DIFFERENT layouts for articles / video / audio / interactive.** Articles
  look like articles (headline, standfirst, photograph, byline/date).
  Podcasts look like audio products (artwork, waveform hint, duration,
  "Explore this"). Videos look like video experiences (full-bleed still,
  duration, on-frame play). Interactive pieces look like invitations, not
  list items. **Never force all media into the same reusable card.** The
  shared card is the failure; the per-medium treatment is the fix.
  (National Geographic board, §2.3, is the reference for how this variety
  stays coherent.)
- The Explore card fallback (icon-block + placeholder copy,
  `ExploreScreen.kt:591+`, `:867+` — inventory G20) is deleted as a design:
  a piece of content without artwork gets an editorial treatment (type-led
  cover, pull-quote, diagram), never a grey icon block. See §4.2.
- The legacy spinner (`:245`) goes: loading states use the standard
  skeleton / `DsStateView` only (§5.3).

### 3.3 GRAMMAR — visualise the language itself

**Screens / components:** no single grammar screen; the grammar surface is
the visual-learning library plus its hosts:

- `ui/components/visuallearning/GrammarDiagrams.kt`,
  `SentenceBuilder.kt`, `VocabularyMaps.kt`, `VocabularySources.kt`,
  `WordFormationTable.kt` (inventory Lane B ownership);
- `ui/components/VocabularyProductionPractice.kt`,
  `ui/components/VisualMemoryCard.kt`;
- `ui/screens/VisualLessonDeck.kt:93` (`SeeStage` `:219`, `CompressStage`
  `:233`, `WordTile` `:277`, `ExampleStage` `:294`, `TrapStage` `:318`,
  `CheckStage` `:346` — PARTIAL);
- `ui/screens/VisualSessionBeat.kt:191` (PARTIAL — renders
  `LISTENING_FOCUS` / `ARGUMENT_MAP` / `SPEAKING_SCAFFOLD` cards +
  grammar/semantic via deck / `VisualMemoryCard`, commit `9e1eaeb9`);
- Roadmap / skill path: `ui/screens/RoadmapPathScreen.kt:68` — **VISUAL PASS
  — DONE** (reduced motion unified on shared helper, `e4723771`; verify in
  place, excluded from lanes).

**Redesign — binding. Grammar is a diagram, not a page of rules.** Each
pattern below is a concrete, interactive visualisation. Interactive and
pedagogically useful, never decorative animation — every motion must show a
linguistic transformation (see §1.2, §5.4):

- **Konjunktiv II** — the reality-vs-hypothetical split, revealed
  structurally. REALITÄT: "Ich habe keine Zeit." vs HYPOTHETISCHE SITUATION:
  "Wenn ich Zeit hätte, würde ich mitkommen." The visualisation separates
  the **condition** ("Wenn ich Zeit hätte") from the **hypothetical
  consequence** ("würde ich mitkommen") and shows the hypothetical branch
  diverging from the real one — two tracks, one fork. The learner must be
  able to see *which part is the condition* and *which part is the
  consequence* without reading an explanation first.
- **Nebensatz word order** — verb-to-end **animation**: the verb visibly
  travels to the end of the clause when the subordinating conjunction
  appears. The motion *is* the lesson; a static "verb goes last" note is
  not a substitute.
- **Präpositionen** — spatial / temporal / causal visualisation: prepositions
  placed on a space–time–cause map so that *an / in / auf / bei* (and their
  temporal and causal uses) are positions, not a list.
- **Passiv** — focus shift: the same event re-framed so the learner sees
  what moves into focus (the patient) and what drops out (the agent).
- **Nominalisierung** — transformation: verb/adjective → noun, shown as a
  morphing form, with the register shift (spoken → written/formal) made
  visible.
- **Konnektoren** — argument connection: connectors as links between
  argument blocks (claim ↔ reason ↔ concession), so the learner sees the
  argument's structure, not a connector table.
- **Wortbildung** — word-building: prefixes, stems and suffixes as
  combinable parts; the learner assembles a word and sees its meaning
  compose.

**Rules for all grammar visuals:** the German sentence is the centrepiece
(large, serif, set with care); the diagram serves the sentence, never the
reverse; the learner interacts with the structure (tap a part to isolate it,
drag the verb, toggle reality/hypothetical) — a diagram the learner cannot
touch is a picture, and a picture is not an instrument.

### 3.4 LESEN / HÖREN / VIDEO — the media surfaces

**Lesesaal / reading library** — `ui/screens/ReadingLibraryScreen.kt:135`,
route `lesesaal` (`MainActivity.kt:482`). PARTIAL. `LibraryLoadingFrame`
`:665` (`DsSkeletonLines` `:673`), `LibraryEmptyFrame` `:688`,
`LibraryErrorFrame` `:699` (`DsStateView` `:690` / `:701`); `PassageReader`
`:424`, `MarginQuestionCard` `:562`, `DomainRail` `:290`, `LibraryMasthead`
`:251`.

**Article reader** — `ui/screens/ArticleReader.kt:251`
(`ArticleReaderOverlay`), `ArticleOpeningStage` `:109`. **ALIGNED** on code
evidence (section headings live: `isSectionHeading` `:827`,
`isMarkedHeading` `:813`, `looksLikeHeading` `:815`, commit `d579e15f`;
hero scrims raised `22b1e3c4`; drop cap + immersive mode + tappable words
(`WordMeaningSheet` `:790`); `DsStateView` `:541` / `:553`). Residual: real-photo
brightness unmeasured (inventory G17). Not a NavHost route — rendered from
Explore's `articleReaderState`. **Do not rebuild it; verify it in place and
bring the rest of Lesen up to its standard.**

**LESEN redesign (library + reader) — serious digital publishing:**

- Comfortable text width, reading typography, strong line-height and
  paragraph spacing. The reading column is narrow on purpose; the screen
  does not stretch text to the edges.
- Tappable inline vocabulary: a word tap opens meaning/usage **without
  destroying flow** — the reader returns to the same line, same scroll
  position. (Word-tap is currently defective — inventory G1, open and under
  investigation; the reading experience is not complete until the tap works
  on device. See §7.3.)
- Contextual explanations that do not destroy flow; subtle progress (a
  quiet indicator, not a bar shouting across the top); **no persistent
  toolbar competing with the text**.
- A **contextual drawer** for vocabulary / grammar / sentence analysis: the
  reader pulls analysis out of the text when wanted and dismisses it when
  not. Analysis lives beside the text, not instead of it.
- The library (`ReadingLibraryScreen`) is a publication's back catalogue,
  not a file browser: `LibraryMasthead` leads, `DomainRail` organises by
  domain, and each passage is presented with its identity (domain, length,
  difficulty — subtle). The three frames (loading / empty / error) already
  exist — keep them, and make the empty frame an invitation, not a dead end.

**Audio sheet + player card** — `ExploreScreen.kt:1229`
(`PodcastAudioSheet`); `ui/components/PodcastTranscriptPlayer.kt`
(`PodcastPlayerCard`). **ALIGNED except G1/G2.** Square artwork +
Explore/Save Moment + cue waveform (commit `6d5ccb65`); scrollable root
`verticalScroll(rememberScrollState())` `:473` + bounded nested transcript
`LazyColumn` `:1207` (commit `2396fd8f`); scroll regression test
(`37a7a6f7`). **VISUAL PASS file — do not re-implement; G1/G2 fixes are
lane C.** The player card is the closest thing in the app to the reference
standard — new audio work is measured against it, not against the old list
rows.

**HÖREN redesign — audio-first:**

- Large artwork / editorial imagery, title, source, context — the episode
  has an identity before playback starts.
- **Prominent waveform** (the waveform is the episode's shape; it is not a
  progress bar with decoration).
- Transcript **SYNCHRONISED to playback**: the current sentence is
  highlighted — **one sentence, not a paragraph**. The highlight moves with
  the audio; the learner always knows exactly where they are.
- Tap-a-word for meaning/usage, inline in the transcript.
- Controls accessible without overpowering content: play/pause, speed and
  skip are reachable and quiet; they never compete with the artwork or the
  transcript.
- **The transcript is a learning instrument, not a static subtitle box.**
  If the transcript cannot be tapped, searched by sentence, and followed in
  sync, the player is not done.

**Video player** — `ui/components/VideoLearningPlayer.kt` (`VideoStage`,
`VideoOverlayControls` `:769`). PARTIAL (overlay ALIGNED). On-frame
auto-hiding overlay live: `controlsVisible` `:611`, auto-hide
`LaunchedEffect` `:617–621`, `VideoOverlayControls` `:686`; F0 title fix +
N1 Failed → provider embed (`1d676e71`). Native NOT universal:
`PublisherMediaPage` WebView / static cover remain for unresolvable sources
(inventory G8); 2 device failures (G2).

**VIDEO redesign:** immersive viewing, unobtrusive controls (the reference
panel, §2.1). Full-bleed stage; controls on-frame and auto-hiding; the
title and source are present but quiet; theatre mode (`VideoLearningPlayer.kt`
fullscreen `Dialog`, 520dp stage) follows the same rules at large size.
Where native playback is not possible, the fallback is an honest provider
embed — never a fake player chrome over a static image.

### 3.5 ÜBEN & SPRECHEN — practice and conversation

**Üben hub** — `ui/screens/UebenHubScreen.kt:45`, route `uben`
(`MainActivity.kt:497`). PARTIAL. Hero/category accessibility descriptions
(Phase 2, `0a965402`); `DsStateView` empty `:297`; SRS deck wiring
(SemanticMap / CollocationWeb / WordFormation into deck). No full Üben
redesign evidenced.

**ÜBEN redesign — one task, one focus:**

- Exercise screens **stop looking like forms**. One problem, one large
  readable sentence, answers designed as part of the learning — not a list
  of radio rows under a small prompt.
- **Feedback is a lesson, not a verdict:**
  - Correct → reveal **WHY it works** (the rule, the pattern, the
    distinction — in the sentence, with the relevant words emphasised).
    Not a green check. A green check teaches nothing.
  - Incorrect → expose the **linguistic difference**: the learner's form
    against the correct form, with the differing element marked. The
    learner must see *what* is different, not just *that* it is wrong.
  - Difficult → **scaffold without revealing the answer**: a hint that
    narrows the space (a clue about the structure, a first letter, a
    related example) — never the answer itself.
  - Repeated error → the **next exercise targets the misconception**: the
    system remembers the error pattern and serves the exercise that
    addresses it, and says so.
- Explanation is **visually integrated into the sentence**, with the
  relevant words emphasised. Explanation text that sits in a separate box
  below a form is the old design.
- Density is information-rich here (§1.2): Üben is the one place where a
  dense screen is correct — but dense with *the task*, not with chrome.

**Session player** — `ui/screens/SessionPlayerScreen.kt:85`, route
`session?startIndex={startIndex}` (`MainActivity.kt:616`). PARTIAL.
`DsStateView` `:318`, `DsSkeletonLine` `:420–422`; visual-support rendering
via `VisualSessionBeat`; controller-split minimal slice
(`SessionPlayerTransitions.kt`, `f3636695`); TTS timeouts (`7390b9a5`). Open:
session-stage backdrop contrast (inventory G9).
**Themed session wrapper** — `ui/screens/ThemedSessionWrapper.kt:48`
(PARTIAL): `SessionAmbientBackdrop` `:130`, `EnergyFlowBackdrop` `:154`,
`SessionHeader` `:209`; two-column stage ≥600dp. Backdrop contrast open
(G9). **Redesign rule:** backdrops are atmosphere, not competition — if a
backdrop reduces the legibility of the sentence or the task by any amount,
the backdrop loses. Fix G9 before calling any session screen complete.

**Session beats (visual)** — `ui/screens/VisualSessionBeat.kt:191`
(PARTIAL): renders `LISTENING_FOCUS` / `ARGUMENT_MAP` / `SPEAKING_SCAFFOLD`
cards + grammar/semantic via deck / `VisualMemoryCard` (`9e1eaeb9`);
`VisualBeatEmptyCard` `:494`, `VisualBeatTopBar` `:538`,
`AdaptiveProductionPracticeCard` `:1584`, `MediaProbeCard` `:2191`;
legacy `CircularProgressIndicator` `:1549` (writing-eval loading `:1825`)
— replace with the standard state (§5.3). The beat cards are the mechanism
by which sessions become visual; each beat type gets its own composition
(§1.3), not the same card with a different label.

**Lesson deck** — `ui/screens/VisualLessonDeck.kt:93` (PARTIAL): `SeeStage`
`:219`, `CompressStage` `:233`, `WordTile` `:277`, `ExampleStage` `:294`,
`TrapStage` `:318`, `CheckStage` `:346`. The six stages are a learning
sequence — each stage's layout follows its job (see → compress → word →
example → trap → check), and the trap stage in particular must feel like a
trap being sprung (the misconception revealed), not like another quiz card.

**Speak / speaking home** — `ui/screens/SpeakHomeScreen.kt:84`, route
`speak` (`MainActivity.kt:571`). PARTIAL. `DiscussionCard` `:686` +
`DiscussionMap` wiring, `DiscussionTopic` producer + guaranteed slot
(`1c913d41`); `CategoryTile` `:453`, `RepairDrillCard` `:524`,
`NaturalnessCoachCard` `:555`, `SimulationCard` `:821`, `ListeningCard`
`:891`; input placeholders are real text fields
(`speak_mediation_input`, `speak_quickreply_input`), not stub content.
Rich-session effect unmeasured (inventory G15).

**SPRECHEN redesign — a conversation, not a chatbot:**

- **No large chat bubbles. No wall of AI text.** The screen prioritises,
  in order: the **situation** (who you are talking to, about what, to what
  end), **what to respond to** (the prompt, the last turn, the question in
  front of you), **speech recording** (the microphone is the primary
  control, not an accessory), and **natural progression** (the conversation
  moves forward; the learner is never staring at a transcript of everything
  that was said).
- Feedback comes **AFTER the response**, never during it. Interrupting a
  learner mid-sentence to correct them is the old design.
- The correction view is **focused**: the learner's sentence beside a more
  natural formulation, with the difference visible. One correction, fully
  understood, beats five corrections skimmed.
- Feedback distinguishes **four separate concepts, never collapsed into one
  score**: (1) Grammatically correct, (2) Naturalness, (3) Precision,
  (4) C1 alternative. A single score (or a single colour, or a single
  "well done") that merges them is a defect. Each gets its own reading, in
  its own words.
- `DiscussionCard` / `DiscussionMap` and the `NaturalnessCoachCard` are the
  raw material for this — recompose them into the conversation shape above;
  do not restyle the chat.

**AI training** — `ui/screens/AiTrainingScreen.kt:42`, route `ai_training`
(`MainActivity.kt:554`). **NOT STARTED.** Drills + Socratic coach as
shipped. Redesign to the Üben rules above (one task, one focus; feedback as
a lesson) and the Sprechen rules where the coach is conversational: the
Socratic coach asks one question at a time and waits; it does not lecture in
a bubble.

**Exam simulation** — `ui/screens/ExamSimulationScreen.kt:65`, route `exam`
(`MainActivity.kt:868`). **NOT STARTED.** `ExamIntro` `:165`,
`ExamSectionRunner` `:236`, `ReadingProbesTask` `:360`,
`ListeningGapsTask` `:444`, `WritingExamTask` `:535`, `SpeakingExamTask`
`:610`, `ExamReportScreen` `:659` — as shipped. Redesign: the exam is a
formal instrument — quiet, precise, timed, with no gamification and no
editorial flourishes. Each task type follows its medium's rules (reading
task = Lesen rules; listening task = Hören rules; speaking task = Sprechen
rules). The report (`ExamReportScreen`) follows the four-concept feedback
split (§3.5 Sprechen), not a single percentage.

**Placement** — `ui/screens/PlacementScreen.kt:21`, route `placement`
(`MainActivity.kt:929`). **NOT STARTED.** `DsSkeletonLines` `:76` only; quiz
as shipped. Redesign to the Üben rules: one question, one focus, no
dashboard around it. The placement result is a starting point for Heute's
dynamic composition (§3.1), not a trophy screen.

### 3.6 COACH, FORTSCHRITT & PROFIL — the reflective surfaces

**Coach hub** — `ui/screens/CoachHubScreen.kt:51`, route `coach`
(`MainActivity.kt:517`). PARTIAL. Rückblick empty → `DsStateView(EMPTY)`
`:195`, loading/error `DsStateView` `:129` (Phase 2, `87f76359`). No full
Coach redesign evidenced.
**Coach debrief** — `ui/screens/CoachDebriefScreen.kt:58`, route `debrief`
(`MainActivity.kt:763`). PARTIAL. `FeedbackRow` `:241`, `PlanRow` `:264`,
`DebriefSkillBars` `:278`; `FocusCelebration` base exists (Phase 2).
**Fortschritt / progress** — `ui/screens/FortschrittScreen.kt:66`, route
`fortschritt` (`MainActivity.kt:598`). PARTIAL. `CurriculumCoverageMeter`
`:590`, `WeeklyProgressCard` `:459`, `MiniRing` `:411`; `DsStateView`
insufficient-data `:135`. Skeleton deliberately NOT done (no loading signal
— Phase 2 record).
**Profil** — `ui/screens/ProfileScreen.kt:110`, route `profile`
(`MainActivity.kt:936`). PARTIAL. Credits reader wired: "Bildnachweise"
`DsGhostAction` `:804` → `onOpenLegal("credits")` (legal text `:797`);
`SavedWordsCard` `:966`, `ProgressionCard` `:1234`, `StylePill` `:1166`;
`AlertDialog` `:930` (the only `AlertDialog` found in the screen files
fetched). No full Profil redesign evidenced.

**Redesign — binding for all four:**

- These are **reflective surfaces, not dashboards**. They answer three
  questions and nothing else: *where am I, what changed, what do I do
  next?* Anything that does not answer one of those three is deleted.
- **Coach** is a person-shaped surface: the Rückblick is a short editorial
  summary of the period (what improved, in words, with one example), not a
  table of numbers. The debrief's `FeedbackRow` / `PlanRow` / skill bars
  become the four-concept feedback split (§3.5) applied to the session just
  finished, plus the plan — the next three actions, specific and dated.
- **Fortschritt** shows coverage and trajectory as instruments
  (`CurriculumCoverageMeter`, weekly progress) — and every number on it
  must connect to a next action (§1.6). A ring that does not change what the
  learner does is decoration. The insufficient-data state (`DsStateView`
  `:135`) is a designed state: it says what is missing and how to get it.
- **Profil** is settings + identity + saved words + credits. It is the
  quietest screen in the app. `SavedWordsCard` is a personal lexicon, not a
  trophy case; `ProgressionCard` follows the same next-action rule. The
  credits reader ("Bildnachweise") stays — attribution is a legal
  requirement, not a design choice (see §7.2).
- **Success / achievement** (`SuccessReward.kt`, `CoachDebriefScreen` +
  `FocusCelebration`, `DsStateView` SUCCESS and ACHIEVEMENT states —
  `d41435a1`): celebration is quiet and specific (what was achieved, in
  words). It never competes with the learning content that earned it.

**Story player / scenes** — `ui/screens/StoryPlayerScreen.kt:41`;
`StorySceneView.kt:274` (`FullBleedSceneView`), `:401`
(`SpeakSceneContent`), `:507` (`BranchSceneContent`), `:181`
(`TappableStoryText`). PARTIAL. Full-bleed scenes + tappable story text
live; `StoryRoute` `:27`,
`StoryAdapter.trackScenarioToStoryScenes` `:18`. Story dialogue contrast
open (inventory G9). **Redesign:** the story is immersive media — full-bleed
scenes stay; dialogue contrast (G9) is fixed before the screen is called
complete; tappable story text follows the Lesen word-tap rules (§3.4);
branch scenes make the choice visible as a fork in the story, not as two
buttons in a card.

### 3.7 System screens — the same bar, quieter treatment

- **Paywall** — `billing/PaywallScreen.kt`, route `paywall`
  (`MainActivity.kt:906`). NOT STARTED. Uses token radii
  (`cardRadiusDp` / `largeRadiusDp` clips) + `auroraWash`. **Redesign:**
  delete `auroraWash` (§1.6, §4.2); the paywall is a single clear offer,
  set like an editorial subscription page — headline, what you get, price,
  one action. No glow, no urgency theatre.
- **Legal / credits reader** — `legal/LegalDocumentScreen.kt`, route
  `legal/{document}` (`MainActivity.kt:919`). PARTIAL. Renders
  `legal/credits` (wired from Profile `:804`); licence wording gap open
  (inventory G7 — see §7.2). **Redesign:** a serious document reader
  (Lesen rules, §3.4, at document density). Do not "improve" the legal
  wording in code — the wording gap is a content/legal matter, not a
  design task.
- **Startup skeleton** — `ui/screens/StartupSkeleton.kt:34`
  (`AppStartupSkeleton`). **ALIGNED (skeleton).** Rendered by
  `MainActivity.kt:267` while `controlState` is null; 20/16dp one-offs
  justified with dated note (`68a7d9b3`). **Do not touch.**
- **Onboarding intro** — `ui/screens/OnboardingIntroScreen.kt:67`.
  NOT STARTED / UNWIRED. No call site (see §4.3).

---

## 4. What to DELETE

Deletions are work, not neglect. Each item below is a concrete deletion or
removal task for the implementation lanes. A lane that restyles a listed item
instead of deleting it has not done the task.

### 4.1 Dead code (proven by the inventory)

- **`BenchmarkKeepRules.java` — already absent** (verified: repo-scoped
  search returns 0 hits; removed rather than pushed as dead code). Nothing
  to do; do not recreate it.
- **`AppShapes` — already removed** (`5f6bd501`). Do not recreate.
- **`C1RadarChart` is NOT dead** (wired into `CoachHomeScreen.kt:465`,
  `03e2a88f`). Do not delete; verify in place.
- **Full zero-call-site sweep NOT performed** by the inventory. Lane E owns
  the follow-up sweep of every composable: any composable proven to have
  zero call sites is deleted (not commented out, not left "for later"),
  with the sweep and its result recorded. The inventory checked and found
  LIVE: `RoadmapPathScreen` motion helper (replaced by shared `Motion.kt`,
  `e4723771`).
- **TODO / FIXME sweep result (inventory §4):** genuine `"TODO:"` = 1 hit
  (a test-fixture string in `scripts/test_ai_evaluation_golden.py` —
  intentional, leave it); `FIXME` = 0; `NotImplemented` = 0. No code TODOs
  to delete.

### 4.2 Compositions and treatments to delete

- **Generic card-based dashboards.** Wherever a screen is a heading
  followed by a grid of equal rounded boxes (Heute as shipped, Üben hub as
  shipped, Coach hub as shipped), the composition is deleted and replaced
  per §3. Deleting the grid is the task; re-skinning the cards is not.
- **Identical section layouts repeated down a screen.** Each section gets
  the composition its content demands (§1.3). If two sections on one screen
  end up identical, one is wrong.
- **The Explore card fallback** (icon-block + placeholder copy,
  `ExploreScreen.kt:591+`, `:867+` — inventory G20): deleted as a design.
  Content without artwork gets a type-led editorial treatment (§3.2), never
  a grey icon block.
- **Placeholder artwork** (`RepoModels.kt` — `artworkRes =
  R.drawable.ctx_hero_studio` with the comment "Placeholder artwork until
  the screens lane ships a teaching visual", 2 sites — inventory G19):
  deleted when the teaching visual ships. Until then it is a known,
  labelled placeholder — it is never presented as finished, and no new
  placeholder artwork is introduced.
- **Decorative gradients / glow without purpose**, including `auroraWash`
  on the paywall and any equivalent wash elsewhere. If a gradient does not
  carry information or legibility (e.g. a scrim that makes headline type
  readable over a photograph — the ArticleReader hero scrims, raised in
  `22b1e3c4`, are a legitimate legibility scrim and stay), delete it.
- **Legacy spinners:** `CircularProgressIndicator` at `ExploreScreen.kt:245`,
  `ReadingLibraryScreen.kt` (import `:34`), `VisualSessionBeat.kt:1549`
  and `:1825`. Replace with the standard skeleton / `DsStateView` (§5.3).
- **Generic AI chat screens:** the chat-bubble wall in Sprechen (and
  anywhere else it appears) is deleted and replaced per §3.5. The
  Socratic coach in AI training is restructured per §3.5 (one question at a
  time), not re-skinned as a nicer chat.
- **Statistics that don't inform the next action** (§1.6): audit every
  number on Heute, Coach, Fortschritt and Profil against the question "does
  this change what the learner does next?" — no → delete; yes → keep and
  connect it visibly to the action it informs.
- **Gamification competing with content:** streaks, rings and badges are
  subordinate. The streak calendar (`DuInsights.kt:57`) and `MiniRing`
  (`FortschrittScreen.kt:411`) never lead a screen and never outrank the
  learning content. If a gamification element is the largest thing on a
  screen, it is deleted from that position (not from the app — demoted,
  not necessarily removed).

### 4.3 Onboarding — record of the owner decision, and the default

- **Record (already in code):** `MainActivity.kt:225–227` — "Onboarding gate
  removed (owner, 22.11.)", and master-spec §41 — no mandatory wizard.
  There is **no mandatory onboarding** in this app, by owner decision.
- **`OnboardingIntroScreen.kt:67` is unwired:** repo-scoped search returns
  3 hits (the definition + 2 doc mentions); `MainActivity.kt` has no
  import/reference. It is NOT STARTED / UNWIRED (inventory G11).
- **Default: DELETE it.** The screen serves no route, no user reaches it,
  and the owner has decided against a mandatory wizard. Delete the file and
  its references.
- **Only exception:** if an owner preference exists for an *optional*,
  re-openable introduction (from Profile only, never gated, never on first
  launch), the screen may be kept and reworked to that preference — but
  only on an explicit owner instruction recorded in the implementing commit.
  Absent such an instruction, deletion is the task. Do not wire it into the
  launch flow under any circumstances without a new owner decision.

---

## 5. How to implement it in Compose

Concrete guidance grounded in the actual codebase. Do not invent new
infrastructure where a shipped mechanism already exists; do not bypass the
design system to achieve a look.

### 5.1 Tokens — the fixed rules live here, use them

- **Colour:** `ui/theme/Color.kt` — dark-only palette. Deep ink is the
  shipped palette; do not introduce a new background colour per screen.
  Accent amber `#E8A33D` (§1.4). Zinnober `#F0705F` (corrected, `886659c3`).
- **Type:** `ui/theme/Type.kt` — Spectral / Plus Jakarta Sans / Space
  Grotesk / JetBrains Mono. German centrepieces and headlines are Spectral;
  UI chrome is Plus Jakarta Sans. Do not introduce a new font for a screen.
- **Shape / spacing:** `ui/ds/DesignSystem.kt` — `DsSpace` (`:105`),
  `DsShape.pill = RoundedCornerShape(99.dp)` (`:137–138`, KDoc `:124–128`
  records 99dp as canonical), `VibeVisualStyle` radius tokens
  (`mini/small/medium/large/hero/card/chip/track/optionRadiusDp`).
  Radii: **194/202 literals tokenised** at `674153fe` (carried from the
  progress log, not re-proven in the inventory — the inventory's 20-file
  fetch found zero new literal `RoundedCornerShape(N.dp)` sites; all sites
  use palette tokens or a parameter). New work uses tokens only. The
  documented one-offs (inventory §3: `UiPolishPrimitives.kt:163` 26dp;
  `DuInsights.kt` 9dp/5dp; `FocusStage.kt:157` 1dp;
  `SourceInsightVisual.kt:84` 4dp; `VisualStoryLearningComponents.kt:414–419`
  4dp dialogue-bubble asymmetry; `DesignSystem.kt:138` pill definition;
  `68a7d9b3` parameter defaults) are justified and stay justified — do not
  "fix" them, and do not cite them as precedent for new literals.
- **Scaffolds:** `DsScreen` scaffolds (landed `b2ebd339`, Üben/Coach visual
  pass) are the screen scaffold. New screens build on them; do not build a
  parallel scaffold per screen.
- **States:** `DsStateView` (empty / error / offline, plus SUCCESS and
  ACHIEVEMENT states, `d41435a1`) is the standard state component, in use
  on 8 screens (inventory §2.3). Every redesigned screen designs all of its
  states (loading / empty / error / offline / success) — an un-designed
  state fails test 5 (§1.5). Skeletons: `DsSkeletonLines` /
  `DsSkeletonLine` / `AppStartupSkeleton` (`MainActivity.kt:267`). Fortschritt
  deliberately has no skeleton (no loading signal — Phase 2 record); do not
  add one without a real loading signal.

### 5.2 The visual-learning library is the grammar instrument

- `ui/components/visuallearning/` (`GrammarDiagrams.kt`,
  `SentenceBuilder.kt`, `VocabularyMaps.kt`, `VocabularySources.kt`,
  `WordFormationTable.kt`) plus `VisualMemoryCard.kt` and
  `VocabularyProductionPractice.kt` are the existing library for §3.3.
  Extend it; do not build a second grammar-visual system. New pattern
  visualisations (Konjunktiv II fork, verb-to-end, preposition map, Passiv
  focus shift, Nominalisierung morph, Konnektoren argument links,
  Wortbildung builder) are added as library components with the same
  conventions, and hosted from the lesson deck / session beats / roadmap.
- **Session-beat `VisualSupportKind` stamping** (the mechanism by which a
  session beat declares what visual support it carries) is the wiring
  between content and visuals. A beat that needs a diagram declares it;
  a beat with no declared support renders no visual — never a generic
  placeholder visual.
- **Do not touch FSRS.** `domain/engine/VocabularySrsRollout.kt` +
  `VocabularySrsRolloutTest.kt` (rollout 0%, OFF) are excluded from all
  lanes. SRS scheduling is not part of this redesign.

### 5.3 Motion — interaction-driven, and gated

- **Motion demonstrates a transformation or a state** (§1.2): the verb
  moving, the hypothetical branching, the waveform advancing, a state
  resolving. Decorative entrance motion and glow pulses are deleted (§4.2).
- **Reduced motion is mandatory, not optional.** The shared mechanism is
  `ui/theme/Motion.kt`: `rememberReducedMotion()` (exactly one call site,
  `Theme.kt:120`) provides `LocalReducedMotion`; every consumer reads the
  CompositionLocal. Do not call `rememberReducedMotion()` again in a screen
  (the visual pass already removed the one-shot
  `rememberEditorialMotionEnabled()` from `RoadmapPathScreen.kt`,
  `e4723771` — that is the pattern to follow). Lane E's work is the
  reference: accent-swap colour animation collapses to a jump under
  reduced motion (`3509ffbc`), press scale / segmented menu / dock motion
  gated in `UiPolishPrimitives.kt` (`f6780711`), progress-ring sweep gated
  (`32806e00`). New motion follows the same gating, with the flag read once
  per function from `LocalReducedMotion`.

### 5.4 Media — use what is licensed and present; do not invent imagery

- **Do NOT download or commit imagery for this redesign.** No new photos,
  no new artwork, no generated images committed as assets. The redesign is
  a composition and typography task over the media the app already has.
- What exists (inventory §5, verified live): `drawable/` 19 files
  (8 photographs); `drawable-nodpi/` 72 files (8 domain heroes
  `img_reader_hero_*.jpg`, 3 topic photos, `hero_editorial_focus.png`,
  7 `chapter_stage*.webp`, 6 `char_*.webp`, 46 `unit_*.webp` + `c1x-*`
  covers); `raw/` 10 files (incl. `credits.md`, 4 ambience + 4 SFX `.ogg`);
  `assets/` 25 JSON content banks; `font/` 6 files.
- **No second hero set exists** (inventory G6). Hero variety uses the
  deterministic rotation already landed (`variedHero` / `variedDomainHero` /
  `variedPillarHero`, `00d64058`). A second hero set needs owner-licensed
  photos (see §7.2) — it is not a lane task to source them.
- **Cinematic crops** (§1.2) are achieved by composing the existing
  photographs large (full-bleed covers, large editorial crops), not by
  acquiring new ones. Where a screen has no suitable photograph, the
  treatment is type-led (headline, pull-quote, diagram) — never a grey
  icon block (§4.2).

### 5.5 Composition rules for implementation

- **One dominant element per screen.** Decide it before writing the
  composable, name it in the commit message or a code comment, and build
  the screen around it. If you cannot name the dominant element, the screen
  is not designed yet.
- **Asymmetry is deliberate.** Offset the hero, break the grid, let a
  headline span and a metadata line sit small beneath it. Asymmetry without
  a reason is clutter; asymmetry that serves hierarchy is the editorial
  look (§2.2, §2.3).
- **Density follows the task** (§1.2): reading = spacious; exercises =
  information-rich; conversation = minimal. Do not apply one density
  everywhere.
- **German first.** The German sentence/headline/quotation is set largest
  and with the most care. Translations, glosses and UI labels are
  subordinate in size, weight or colour — never competing.
- **Do not bypass the system to get a look.** If a design needs a token
  that does not exist, extend the token system in the open (with the
  rationale recorded) rather than hard-coding a literal in the screen.
  The 194/202 tokenisation is a property of the codebase to protect.
- **Re-verify live before editing (G21).** HEAD moves under parallel work.
  Fetch the live file, compare byte-for-byte with the staged base, and
  reconcile — never blindly overwrite a file another lane has touched.
  (The inventory itself records HEAD moving twice during its own writing,
  `cfe3b3e4` → `03e2a88f` → `37a7a6f7`.)

---

## 6. Screenshots + QA evidence required before calling the work complete

No screen is complete on code alone. "Complete" requires the evidence below,
per screen. Anything less is "implemented, unverified".

### 6.1 The five tests, evidenced per screen

For every redesigned screen, the implementing lane records — in the commit
message or a QA note linked from it — a verdict on each of the five tests
(§1.5), with the evidence for each:

1. Art direction — a screenshot of the screen at real mobile resolution,
   judged against §2 (not against the old app).
2. Learning purpose — one sentence: what does this composition help the
   learner understand / remember / practise, that the old composition did
   not?
3. Hierarchy — the dominant element named, and the screenshot showing it
   is identifiable without reading everything.
4. Originality — which content type this layout belongs to, and why it
   could not be swapped with another screen's layout.
5. Execution — the screenshot at real resolution, plus the states: loading,
   empty, error, offline (where applicable) each shown or explicitly
   recorded as not applicable with a reason.

A screen with dark backgrounds, nice type and rounded containers does NOT
pass — the five-test record is what prevents that sentence from ever being
the evidence.

### 6.2 Approved baselines — the gate fails closed

- `docs/qa/visual-baselines/` currently contains **only `README.md`**. There
  are **no approved baselines**.
- **The gate fails closed:** a screen without an approved baseline is
  unverified, full stop. No baseline may be fabricated, back-filled from a
  screenshot taken after the fact and labelled "approved", or copied from
  another screen.
- The approved-baselines process (baseline creation, review, approval,
  storage) is owned by the QA/device lane, not by implementation lanes.
  Implementation lanes produce candidate screenshots; approval is a
  separate, recorded act. Until a baseline exists and is approved, the
  screen's visual status is "no baseline — unverified".
- The inventory's warning stands: the device-pass summary
  (`docs/qa/device-pass-summary-2026-11-28.md`, 1,492 bytes) is **STALE**
  (inventory G5) — it still shows the old open-finding text for the now-fixed
  podcast scroll issue and does not record the word-tap defect. **Do not
  treat that summary as current.** The verification lane must update it;
  implementation lanes must not cite it as evidence.

### 6.3 The device lane's job

- **Devices:** physical **SM-S918B** (the user's S23 Ultra) + emulator
  **`german-c1-api35`**.
- **Checklist:** `docs/qa/device-pass-checklist.md` — the device pass is
  user-driven (the user taps through the app following the checklist; there
  is no remote screen control; screenshots come from the user). The device
  lane guides and records; it does not claim screenshots it did not receive.
- **What the device lane verifies:** the five tests at real mobile
  resolution (§6.1.5); the word-tap defect (G1) on device; the instrumented
  failures (see §7.3); backdrop/dialogue contrast (G9); real-photo
  brightness (G17, ArticleReader); the rich-session effect (G15,
  SpeakHomeScreen).
- **Build for the device pass:** CI minutes are used up (§7.3), so there is
  no CI-built APK. The device-pass build is a **local debug build** (the
  user has Android Studio set up on their desktop). The local build
  verification is recorded in
  `docs/qa/device-build-verification-2026-11-29.md` (`1e65fe74`).

### 6.4 What counts as verified vs not-verified-here

- **Verified here:** this document's evidence — the three screenshots
  viewed, the live inventory fetched at base HEAD `37a7a6f7`, the live HEAD
  `2776b282` confirmed via `list_commits`, the local progress log read.
  Nothing else in this document is claimed as verified by its author.
- **NOT verified here (and not claimed):** compilation of any change in
  this directive (no code is changed by this document); unit-test results;
  CI results (no CI run exists for any recent commit); screenshots of the
  redesigned screens (none exist yet); device rendering of any redesign;
  licences (see §7.2); mastery / learning-outcome data. Any lane that
  claims one of these without the evidence in §6.1–§6.3 has not verified
  it.
- **Carried, not re-proven:** the progress log's claims (push SHAs, test
  counts, the 194/202 tokenisation count) and the inventory's §7 build/test
  status are carried from their sources, with their sources named. If a
  lane needs one of those claims as a premise, it re-verifies it live.

---

## 7. Out of scope / still blocked

### 7.1 Teacher review — LEFT ALONE, entirely

Teacher-review work is out of scope for this redesign and for every lane:
no `humanReviewStatus` changes, no edits to
`docs/qa/teacher-review-package.md`, no touching the units' human review or
contested cases. (Owner instruction, 28 Nov 2026, 16:58 CET. The user has no
teacher; the review package is ready to hand to a hired/freelance DaF
reviewer. Automated content checks were chosen first and are a separate
run.) A redesign commit that touches teacher-review files is out of scope
and must be reverted.

### 7.2 Licences and imagery — UNVERIFIED, do not fabricate

- **Every bundled photo/font licence is UNVERIFIED** per the live credits
  file (`app/src/main/res/raw/credits.md`, 12,025 bytes): the eight domain
  heroes are credited in-app but have no Pixabay page URL, photo ID or
  licence recorded; the three `topic_*` photos have no photographer, source
  URL or licence recorded, and `DsTopicInterestCard.kt` renders them with
  **no credit line at all** (inventory G7); the eight `drawable/*.jpg`
  photos have **no credit anywhere in the repo**; `char_*` provenance is
  not recorded anywhere; **no font licence is recorded** for any of the six
  font files (inventory G7).
- **Legal wording gap (G7):** `docs/legal-pages/privacy.html` §5 says
  sources are "frei lizenziert" while `LegalDocumentScreen.kt` says
  "CC0/Open Source" — neither backed by a per-photo record. Do not "fix"
  this wording in a redesign commit; it is a legal/content matter.
- **No second hero set** (G6): owner-licensed photos are needed. Lanes do
  not source, download or commit photos.
- **Stale note (for the credits owner, not a lane task):** `credits.md` §7
  still says "At HEAD `d5b6f78b` no code in the repo reads this file" — that
  was superseded by the in-app credits reader (`00d64058`,
  `LegalDocumentScreen` + Profile "Bildnachweise", verified live
  `ProfileScreen.kt:797`, `:804`). The credits file has not been updated to
  record that.
- **Rule for every lane: do not fabricate a licence, a credit, a photo ID
  or a source URL.** An unverified credit stays visibly unverified until
  real evidence exists. No baseline, licence, test result, CI result,
  device evidence or mastery data may be fabricated anywhere in this work.

### 7.3 Blocked / open — the redesign does not wait for these, and does not claim them

> **Dated correction — 29 Nov 2026 (G1, G3).** Two lines below are superseded;
> the original text is left intact as the record of what was known at the
> base HEAD `2776b282`:
> - The "Word-tap defect open, under investigation" line is superseded — the
>   fix landed at `b33b785d` in `WordTapComponents.kt` on 29 Nov 2026; the
>   unchanged `TappableGermanText` component moved to `ui-components/.../TappableGermanText.kt` on 2 Dec; device
>   verification is pending — the unchanged
>   `PodcastTranscriptPlayerDeviceTest` re-run decides it.
> - The "Unit tests DO NOT COMPILE — 11 pre-existing test-source errors" line
>   is superseded — lane F fixed 269/270 sites at `a7ac5317` (32 files);
>   exactly 1 error remains (`VocabularySourcesTest.kt:48/53`, `col_ges_095`),
>   whose fix is a `C1Pillar` taxonomy change (add `ADJEKTIV_NOMEN` +
>   `VERB_ADVERB`) needing owner approval + a JDK/compile check. No Kotlin
>   test result may be claimed until the suite compiles and runs.

- **CI minutes used up** (free-tier minutes exhausted; user-reported
  22:59 CET, confirmed 23:00 CET). CI is not running at all — blocked by
  GitHub billing, not by code. No CI run exists for any recent commit; CI
  green cannot be confirmed for anything in this directive. CI resumes at
  the monthly reset, or sooner if the user buys extra minutes/upgrades.
  Until then **CI is the arbiter that is absent**: local verification
  (§6) is the only verification, and it must be labelled as such.
- **Unit tests DO NOT COMPILE at HEAD — 11 pre-existing test-source errors**
  (inventory §7, lane F, G3): `assertExists`, `assertDoesNotExist`,
  `assertCountEquals`, `compositeOver`, `ADJEKTIV_NOMEN`/`VERB_ADVERB`
  used as `C1Pillar` values. The new `chipsExposeButtonRoleAndSpokenLabel`
  test in `SentenceBuilderTest` is therefore **unrun / unverified**. No
  Kotlin test result may be claimed until the suite compiles and runs.
  Fixing this is lane F's job, not a redesign lane's.
- **Word-tap defect open, under investigation** (inventory G1): the tap
  entry point is `WordMeaningSheet` (defined in
  `ui-visual-learning/src/main/java/com/example/ui/components/WordTapComponents.kt`; invoked `ExploreScreen.kt:785`,
  `ArticleReader.kt:790`). Lesen and Hören both depend on word-tap working;
  neither is complete until it does on device.
- **Instrumented suite, physical S23 Ultra (Run A, 13 tests, 3 failures,
  43.5 s)** (inventory §7): `PodcastTranscriptPlayerDeviceTest`
  `localTranscriptProvenanceAndWordLookupRenderOnDevice` —
  `assertIsDisplayed` failed at `PodcastTranscriptPlayerDeviceTest.kt:137`;
  two `VideoNativePlaybackDeviceTest` tests — no node with test tag
  `video_play_pause`. **Run B crashed** during `PodcastPlaybackProbeTest`
  (`INSTRUMENTATION_CODE: 0`, no stack retained) after parallel edits to
  `PodcastTranscriptPlayer*` — **unverified, no fix assigned (G18)**.
- **Macrobenchmark baselines REJECTED — no baselines** (inventory §7, G4):
  both benchmarks executed but rejected — `LOW-BATTERY (7%)` and
  `NOT-SELF-INSTRUMENTING`. Self-targeting `<instrumentation>` added to
  `macrobenchmark/src/main/AndroidManifest.xml`, **not yet re-run**.
  Benchmark variants are **unshrunk**; `docs/qa/performance-measurement.md`
  records "no physical-device baseline collected … benchmark variants are
  currently unshrunk so any future numbers must be labelled unminified".
  **No baseline exists; no benchmark result may be claimed.**
- **`.github/workflows/` excluded** (5 Phase 5 workflow diffs still blocked
  on the GitHub App 403 "Resource not accessible by integration", inventory
  G12). Redesign lanes do not touch workflows.
- **README.md excluded from all lanes.**
- **Content banks excluded** (`app/src/main/assets/*.json`) — the redesign
  changes presentation, not content.
- **FSRS excluded** (§5.2).
- **Open gaps carried from the inventory** (for lane assignment, see
  inventory §8–§9 in full): G2 device failures (audio/video), G5 stale
  device-pass summary, G8 native video not universal, G9 backdrop/story
  dialogue contrast, G15 rich-session effect unmeasured, G17 real-photo
  brightness unmeasured, G18 Run B crash unverified, G19 placeholder
  artwork, G20 Explore card fallback, G21 re-verify-live-first.
  (G1, G3, G4, G6, G7, G10, G11, G12 are covered above in their own
  sections.)

### 7.4 What this document does NOT do

- It changes no code. It is a directive, not an implementation.
- It does not approve any baseline, licence, test result or device result.
- It does not reassign the inventory's lane ownership (§8 of the inventory:
  Lane A core shell; Lane B grammar + vocabulary; further lanes in the
  inventory's §8 — read it in full before starting lane work). Where this
  directive and the inventory's lane map disagree on a file, the inventory's
  map governs ownership and this directive governs design.
- It does not override the master transformation / execution directives'
  §16 final-report requirement: the completed transformation still ends
  with a §16 final report (verdict, implemented work, visual learning,
  eight-track audit, verification, blockers, exact commits, evidence-based
  scores).

---

## 8. Execution order (recommended, not binding on sequencing)

1. **Heute (§3.1) and Entdecken (§3.2)** first — they are the two front
   pages, and they set the editorial language every other screen follows.
   If Heute and Entdecken do not pass the five tests, nothing downstream
   can be judged against them.
2. **Lesen + Hören + Video (§3.4)** next — the media surfaces, where the
   reference standard is most directly applicable and where the ALIGNED
   surfaces (article reader, audio sheet) already show the bar.
3. **Grammar visualisations (§3.3)** alongside — the library work is
   independent of the front pages and is the largest pedagogical lift.
4. **Üben + Sprechen (§3.5)**, then **AI training / Exam / Placement**.
5. **Coach / Fortschritt / Profil (§3.6)** and the system screens (§3.7)
   last — they are the quietest surfaces and they depend on the language
   established in steps 1–4.
6. **Deletions (§4)** happen with the screen they belong to, not as a
   separate sweep at the end — except the OnboardingIntroScreen deletion
   (§4.3) and the legacy-spinner removal (§4.2), which may land at any
   time.
7. **Evidence (§6) is produced with each screen**, not after all screens.
   A screen without its five-test record and its screenshots is not done,
   however good the code looks.

**Per-screen completion checklist** (copy into the implementing commit or
its QA note): screen + file; dominant element named; five-test verdicts with
evidence (§6.1); screenshots attached (real mobile resolution); states
shown (loading / empty / error / offline / success as applicable); baseline
status (`docs/qa/visual-baselines/` — approved / candidate / none);
device result (SM-S918B / `german-c1-api35` / not yet run); deletions from
§4 landed with this screen; files re-verified live before editing (G21);
nothing in §7 touched.

---

*End of directive. Implementation continues through the existing lanes.
Questions of interpretation go to the master coordinator; questions of
licence, teacher review or CI billing go to the owner — they are not lane
decisions.*
