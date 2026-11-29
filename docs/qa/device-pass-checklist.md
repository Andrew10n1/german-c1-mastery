# Device-pass checklist — German C1 Mastery (v1.2.6, completion run)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **Prepared against `c2851069` (28 Nov 2026, 18:05 UTC)** — the finish-lane redesigns that
  landed after that head (12 commits since `e1b7023f`: `9af42af7`/`dc6a3b9f`/`0e3227c1`/
  `887a70a0`/`74ddf89a`/`12639652`/`373cb4f5`, photos `eaca91c0`) are **not** reflected in the
  checklist below. The device steps remain the plan to run; re-check screen-specific steps
  against the redesigned screens (notably the ArticleReader contextual drawer — tests must open
  `article_context_btn` first — and the Heute editorial composition).
- **NOT verified in this pass:** no compile, no test run, no CI, no device.

**Status: PREPARATION ONLY — the pass has NOT been run.** This file is the complete
plan, ready to execute when the user provides the phone. Nothing below is marked
done; every row is `PENDING-DEVICE` until a tester records an observed result
against a real build on a real phone.

**Base HEAD this plan was prepared against:** `c2851069` (28 Nov 2026, 18:05 UTC),
"Wire orphan hero_editorial_focus into the empty-queue Heute cover" — the
completion run's push 5. (Draft first written against `d84940df`, 28 Nov 2026
15:48 UTC, and re-anchored here after the completion run landed pushes 1–5:
curated content sources + Discussion `960cffb5`, Zinnober fix `886659c3`,
accessibility batch `a135d823`, discussion stamp `a8f380f2`, TodayJourney hero
wiring `c2851069`.)
**Build under test (to be filled in at run time):** versionName `1.2.6`,
versionCode `8` (bumped `96da441`). **If further commits land before the pass,
re-anchor the build identity in §0 and re-check §1 baselines before starting.**

**What changed since the last device evidence (25 Nov 2026, build 1.2.3, one
Samsung Galaxy S23 Ultra, 9/9 instrumented tests):** everything below is
unverified on hardware — the v1.2.5 session-start crash fix, the ultra-precision
engine, Focus Stage, Coach hub, photography surfaces, premium visual/UX mission,
native video/audio/article surfaces, the design-standard work (hero/poster scrims,
video overlay, audio square artwork, article section headings), the
visual-learning library + session-generator stamping, Phase 2 accessibility
fixes, Phase 3 engine work, Phase 4 modernization (Compose BOM 2024.10.01,
KSP 2.3.6, Java 17, Whisper fail-soft), and the Phase 5 `is_physical` fix —
plus, since the draft was written, the completion run itself: curated
visual-learning content sources + Discussion track visual/progression/feedback
(`960cffb5`), the Zinnober accent fix (`886659c3`), the accessibility batch
(`a135d823`), the discussion stamp (`a8f380f2`), and the TodayJourney hero
wiring (`c2851069`).
The 25 Nov run is a baseline for the instrumented tests only; it proves nothing
about any of the above.

**Scope note:** teacher review is out of scope for this pass and for this file.
No editorial/teacher-review row is exercised here; the 46 units and the 110 + 12
AI-evaluation cases stay as they are (see `docs/qa/teacher-review-package.md` —
do not edit that file as part of this pass).

---

## 0. Preconditions and setup (do first, record everything)

| # | Item | Record here at run time |
|---|---|---|
| 0.1 | Device model, Android version / API level, screen size (dp), font-scale and display-size settings at start | _fill in_ |
| 0.2 | Build installed: versionName / versionCode / commit SHA / build type (debug or release) / install source | _fill in_ |
| 0.3 | Install method (fresh install vs upgrade over an existing install — run the pass on a FRESH install first, then repeat §6.7 as an upgrade check if time allows) | _fill in_ |
| 0.4 | Network: Wi-Fi network name; mobile data on/off; airplane-mode steps per §5 | _fill in_ |
| 0.5 | Gemini API key state: user key installed / not installed (record which; never paste the key into this record) | _fill in_ |
| 0.6 | Microphone permission state at start (not yet granted) | _fill in_ |
| 0.7 | Tester name, date, start/end time | _fill in_ |

**Build-type warning:** the R8 gate (`:macrobenchmark:assembleBenchmark`) still
fails, and `android-release` requires a successful `ci.yml` run on the release
SHA. Until that gate is fixed, a signed release APK may not be buildable; the
pass will most likely run on a **debug APK**. Record the build type honestly in
0.2 — a debug pass does not prove release behaviour (minification, startup time,
ProGuard/R8 effects). If a release build becomes available, repeat §§1–2 on it
and record the second build identity separately.

**Before starting:** force-stop the app, clear storage, and confirm the first-run
state (§2.1) is genuinely first-run. Keep the phone's system font scale at 100%
and display size default for §§1–3; the 200% font pass is §4.2. Turn off
battery-saver / adaptive-brightness changes mid-pass; note the brightness used
for photo-contrast checks (§4.4).

---

## 1. Screenshot-baseline capture + human approval

No reviewed reference PNGs are committed yet (`docs/qa/visual-baselines/`
contains only `README.md`); the visual-regression gate fails closed until a
first capture is reviewed and approved (verified 28 Nov 2026:
`scripts/visual_regression.py` with an empty baseline dir reports
`{"passed": false, "error": "No reviewed PNG baselines found..."}` and exits 1).
This section creates that first baseline set. **No baseline is approved by
being captured — capture and approval are separate steps, by a human.**

### 1.1 Capture procedure

1. Run the pass on the build recorded in §0.2. For each screen in §1.2,
   navigate to the exact state named, wait for loading to settle (skeletons
   gone, images loaded), then capture.
2. Capture at the phone's native resolution. Name files
   `<screen>-<state>-<width>dp.png` (e.g. `heute-default-390dp.png`).
   If a second, smaller-screen device is available, repeat the starred rows
   (§1.2) at 320 dp and suffix `-320dp`.
3. Record the capture in the §8 approval record: file name, screen, build SHA,
   capture time, and any transient state (e.g. "coach insight card showing
   X").
4. Do NOT commit captures during the pass. Keep them in a local folder and
   hand them to the reviewer with the §8 record.

### 1.2 Screens to capture (in run order)

| # | Screen / state | Route / how to reach it | What must be visible in the shot |
|---|---|---|---|
| 1.1 | Heute — default | Fresh launch, first session not started | Greeting, featured session card (hero ≈40%, one CTA), resume, "Dein Coach" insight, Wiederholen, Entdecke Neues, Diese Woche |
| 1.2 | Heute — cover CTA at 320 dp ★ | Same, on the smaller-screen device if available | In-cover start action reachable next to the path; no clipping/overlap |
| 1.3 | Entdecken — library | Bottom nav Entdecken | Magazine library, category chips, 3 formats, 7 filters, hero images with credits |
| 1.4 | Entdecken — typographic fallback cover | A resource with no photograph | `TypographicCover` fallback, readable title, no broken-image state |
| 1.5 | Article reader — top | Open any reading unit | Hero image + title + kicker, in-article section headings, drop cap, tap-word affordance |
| 1.6 | Article reader — immersive mode | Same reader, immersive toggle | Chrome hidden, text legible, exit affordance visible |
| 1.7 | Üben — hub | Bottom nav Üben | Practice hub, "Drill starten" opener, module-check expander collapsed |
| 1.8 | Üben — module-check expanded | Expand the Modul-Check | Expanded content, `DsStateView` empty state if no data, no clipped text |
| 1.9 | Coach — hub | Bottom nav Coach | Rückblick, Lernprofil (10 dimensions), Lernplan (next 3 sessions), Gespräch |
| 1.10 | Coach — debrief | Finish a session | Debrief with evidence, "Mein Plan für dich", celebration moment |
| 1.11 | Session — visual beats | Start a daily session, advance through beats | One shot per visual stamp reached: GRAMMAR_DIAGRAM, SEMANTIC_MAP, ARGUMENT_MAP, LISTENING_FOCUS, SPEAKING_SCAFFOLD (see §6.1); honest empty states where a content source is missing |
| 1.12 | Listening — media beat | Listening beat in a session | Phased UI (Blindhören → Notizen → Antworten → Transkript), waveform hero, focus cues |
| 1.13 | Video player — overlay shown | Open a video lesson | Controls ON the frame (auto-hiding overlay), title, poster frame |
| 1.14 | Video player — overlay hidden | Same, after the auto-hide timeout | Clean frame, no controls, tap-to-reveal works |
| 1.15 | Audio player — square artwork | Open a podcast episode | Dominant square artwork, Explore / Save Moment actions, pre-rendered waveform |
| 1.16 | Podcast audio sheet | Podcast resource from Explore | Native bottom sheet (not full-screen page), dismiss releases playback |
| 1.17 | Speaking — scaffold | Speaking beat / spontaneous speaking | Conversation structure (opening / argument / response / closing), turn-taking indicator, stage phrases |
| 1.18 | Writing — structure | Writing beat, after an evaluation | Argument planner, cohesion strip, register compare, rubric checklist |
| 1.19 | Vocabulary — SRS burst | SRS due review | `VisualMemoryCard` / sentence frames, stability bar, rating buttons |
| 1.20 | Profil — library + settings | Bottom nav Profil | Library (Wortschatz, Lesezeichen, Verlauf, Notizen, Wiederholung), settings incl. 4 style presets |
| 1.21 | Fortschritt | Fortschritt sub-screen | Skills dashboard, weekly per-skill bars, `CurriculumCoverageMeter` |
| 1.22 | Zinnober theme | Switch accent to Zinnober (Profil → style) | Repeat shots 1.1, 1.3, 1.9 under Zinnober — see §4.4; this theme is a KNOWN WCAG failure, capture it, do not approve it as passing |

### 1.3 Human approval steps

1. The reviewer opens each capture next to the design standard (editorial /
   cinematic reference: magazine cover hierarchy, scarce accent, no gradients
   by default) and the per-screen checks in §2.
2. For each capture the reviewer records **APPROVE** or **REJECT + reason**
   in the §8 record. A rejection names the defect (e.g. "hero title top line
   unreadable on bright photo", "CTA clipped at 320 dp") and the fix owner.
3. Only APPROVED captures become baselines: they are committed to
   `docs/qa/visual-baselines/` (one commit, with the §8 record referenced),
   after which `scripts/visual_regression.py` can gate against them.
4. If any capture is rejected, the pass does NOT produce a baseline for that
   screen; the screen stays `PENDING-DEVICE` and the defect goes on the
   fix list. Do not approve a capture "for now" to unblock the gate.

---

## 2. Screen-by-screen checks (do while capturing §1.2)

Apply to every screen; the per-screen column names the extra check.

| Screen | Extra check | Pass criteria |
|---|---|---|
| Heute (1.1, 1.2) | Order + CTA | Order is greeting → featured card → resume → Coach insight → Wiederholen → Entdecke Neues → Diese Woche; one CTA on the featured card; CTA reachable at 320 dp with no overlap |
| Entdecken (1.3, 1.4) | Filters + credits | All 7 filters present; difficulty/duration filters show honest state (fields do not exist yet — must not present fabricated values); every photo carries its credit |
| Article reader (1.5, 1.6) | Headings + provenance | Section headings inside the article; hero credit visible; tap-word panel opens; bookmarks/notes work |
| Üben (1.7, 1.8) | Expander + TalkBack | Expander opens/closes cleanly; TalkBack announces the expander state; empty state is `DsStateView`, not a blank screen |
| Coach (1.9, 1.10) | Evidence honesty | Lernprofil shows all 10 dimensions with evidence → confidence → what is being trained; no score is described as certification; debrief never auto-forces another session |
| Session beats (1.11) | Stamps + empty states | Each stamped beat renders its visual; beats without a content source show an honest empty state (never a faked diagram) |
| Listening (1.12) | Phases + transcript | Phase order holds; transcript reveal is per-segment; replay/seek/speed work; no fabricated transcript (provenance label present) |
| Video (1.13, 1.14) | Overlay feel | Controls sit on the frame and auto-hide; tap reveals them; poster shows a decoded frame or an honest static cover — never a broken frame; unresolvable sources fall back to the embed/cover honestly (no fake "playing" state) |
| Audio (1.15, 1.16) | Artwork + sheet | Square artwork dominates; Explore/Save Moment work; waveform is pre-rendered (no jank on open); sheet dismiss releases the controller (no audio continues after dismiss) |
| Speaking (1.17) | Scaffold | Turn structure visible; stage phrases/sentence starters present; single-response feedback is labelled as provisional (one response cannot establish a stable weakness) |
| Writing (1.18) | Cycle | DRAFT → ANALYZE → FEEDBACK → REFINE → REWRITE → REASSESS reachable; model response gated until after an attempt |
| Vocabulary (1.19) | SRS honesty | Completion alone does not mark mastery; 3-answer tier gate visible on promotion; saved words do not auto-become mastered |
| Profil (1.20) | Persistence | Style preset change persists after relaunch; library sections show real counts |
| Fortschritt (1.21) | Coverage | Coverage meter renders; only observed skills appear; hypotheses labelled as hypotheses |

---

## 3. Flows to exercise (end to end, in this order)

### 3.1 First run → session → interrupt → resume

1. Fresh install → launch. **Expect:** no wizard/questionnaire (§41);
   first session starts directly; theme/settings persist after relaunch.
2. Start a session at each offered duration (15 / 30 / 45 / 60 min as offered).
   **Expect:** primary action starts a non-empty controller-selected session;
   rationale readable; session estimate shown honestly.
3. Complete a scored quiz and a production task. **Expect:** only validated
   scores update evidence; completion alone does not update mastery.
4. Mid-session: background the app, then return. **Expect:** session resumes
   where left off, no lost progress, no duplicate evidence.
5. Mid-session: rotate the device (§4.3) and lock/unlock the screen.
   **Expect:** no crash, no lost state, no duplicated playback.

### 3.2 In-session vocabulary walk (#18, FUNino pilot `s4-argument`)

Carried over verbatim from `docs/qa/device-checklist.md` — the 11 steps below
are the pass criteria; record pass/fail per step in the §8 record.

| Step | Action | Pass criteria |
|---|---|---|
| 1 | Start an `s4-argument` session, advance to the `VisualMemoryCard` vocabulary card | C1 expression, German `exampleDe` with crisp contrast on `#171A1D` surface, 5-segment stability bar, `"KI-generiert"` pill if `isAiGenerated == true`; `"Bedeutung & Hinweis zeigen"` starts collapsed |
| 2 | Tap `"Anhören"` | TTS speaks the German expression cleanly, no crash/freeze; touch target ≥ 48 dp |
| 3 | Tap `"Bedeutung & Hinweis zeigen"` | Expands inline: C1 meaning, `visualHint`, `Hinweis:` trap warning, no clipping/overlap; tap again collapses |
| 4 | Tap `"Nochmal"` or `"Gewusst"` | SRS review recorded (`quality` 1 or 3), stability state updates, advances cleanly |
| 5 | Advance to the reading passage, tap a highlighted term (e.g. `Geltungsbedingung`, `Plädoyer`) | Inline curated gloss expands below the passage with accurate C1 definition; `WordMeaningSheet` opens cleanly when triggered |
| 6 | Single-tap an unmarked word (e.g. `Trainingspläne`); close; long-press a multi-word phrase (e.g. `Kleinfeldspiele ohne Struktur`) | Single tap resolves the word; long press resolves the collocation phrase; `WordMeaningSheet` (`"WORTERKLÄRUNG"`, lemma, register pill, `"KI-generiert"` gold pill when provenance set, `meaningDe`, `"BEISPIELSATZ"`, `"AUS DEINEM TEXT"` pull-quote + `sourceTitle`, `"Zu meinem Wortschatz"`) scrolls cleanly without clipping even at 200% font scale |
| 7 | Wait for AI lookup while offline (airplane mode) | Clear German error message, word shown, no placeholder entry saved, no crash |
| 8 | Reconnect, look up a word, tap `"Zu meinem Wortschatz"`; force-stop in Android Settings; relaunch | Pill changes immediately to `"In deinem Wortschatz ✓"`; word was NOT auto-saved before tap; after cold relaunch the word remains in Profil → Mein Wortschatz and counts toward `dueCount` (`"1 fällig"`) |
| 9 | In Mein Wortschatz, inspect the saved card, tap `"Beispiel & Kontext zeigen"` | Lemma, C1 translation, `registerDe` + `"KI-generiert"` (if provenance non-blank), `meaningDe`; expands `Beispiel:`, `Fundstelle: „…"`, `Quelle:`; touch target ≥ 48 dp |
| 10 | Tap an SRS rating button (`Nochmal` / `Schwer` / `Gut` / `Leicht`) or complete a later session where the due word resurfaces as `"Eigenes Wort"` | Buttons wrap cleanly in `FlowRow` (≥ 48 dp each), zero overlap; rating persists to shared `srs_card_state`, updates `dueCount` |
| 11 | Tap `"Entfernen"` on the saved word | Entry disappears immediately and stays absent after cold relaunch; touch target ≥ 48 dp |

### 3.3 Explore, offline, and AI-unavailable behaviour

1. Explore on Wi-Fi, then offline: refresh. **Expect:** live-feed loading,
   honest empty/error states, source title/attribution, source links open the
   intended publisher (never a fabricated page).
2. Submit a response while AI evaluation is unavailable (airplane mode mid
   session, or key removed). **Expect:** response queued, mastery NOT updated,
   item retries and disappears only after a valid scored result is saved.
3. Airplane mode mid phrase-generation (TTS). **Expect:** honest German
   timeout error appears (Phase 3 §2.1 fix); `stop()` mid-generation shows
   NO error.
4. Start an RSS fetch, then disconnect mid-fetch. **Expect:** fetch cancels
   cleanly, no silent stall, honest error state.

### 3.4 Speaking, permissions, and live voice

1. Deny microphone permission, then try a speaking task. **Expect:** honest
   explanation, no crash, task remains completable by text or skippable.
2. Grant permission: live voice start/stop, interruption, reconnect, timing.
   **Expect:** start/stop responsive; interruption handled; reconnect after
   dropout works; graceful offline/error handling.
3. Speaking surfaces render discussion, simulation, and naturalness-coach
   surfaces (previously rendered only, never exercised live).
4. Speaking back button: from the speaking screen, use the back button/action.
   **Expect:** returns to the previous screen, no crash, and no live session is
   left running (microphone stops).
5. Revoke Live voice consent mid-session: start a Live conversation, switch
   to Profil, turn the voice-consent toggle off, return to the speaking
   screen. **Expect:** the running session stops promptly (microphone stops,
   WebSocket closes), the consent dialog is shown, and no further audio is
   sent; re-consenting and starting again works.

### 3.5 Data deletion, backup, and settings

1. Delete learner data (Profil → data deletion). **Expect:** progress, queued
   responses, recordings, caches, profile, interests, reader bookmarks/notes
   removed after relaunch.
2. Change settings + optional learner context. **Expect:** persistence after
   relaunch; visible disclosure that context is sent with AI evaluations.
3. Backup/restore: `android:allowBackup` is still `true` and the owner
   decision is pending — record the observed backup behaviour and do NOT
   decide the policy during the pass; flag it as `PENDING-HUMAN` in the §8
   record.
4. Find the Gemini API-key setting in Profil now that settings are collapsed.
   **Expect:** reachable without hunting — record the path taken and taps needed;
   the key entry and the voice-consent toggle are both findable.

### 3.6 Upgrade check (only if a v23 database exists to upgrade)

The Room migration 23→24 (FK on lesson stages, orphan purge) cannot be proven
by a fresh install. If a device/profile with a shipped v23 database is
available: install the new build over it, launch, and confirm the app opens,
existing lessons survive, and no crash occurs. If no v23 database is
available, record §3.6 as `NOT APPLICABLE — no v23 DB available` (not as a
pass). The generated `24.json` schema export is a build artifact, not a
device check.

---

## 4. Accessibility pass (dedicated block, after §§1–3)

### 4.1 TalkBack

- Enable TalkBack. Navigate Heute → Entdecken → Üben → Coach → Profil by
  swipe order. **Expect:** logical order, no focus traps, every icon-only
  control announces a label; decorative icons stay silent.
- Üben expander, Coach Lernprofil dimensions, session beats, video/audio
  controls, SRS rating buttons: each announces its name + state.
- Known defect to verify fixed: story close button was 36 dp
  (`StoryPlayerScreen.kt:181`) — measure it; 48 dp is the bar.
- Known gap to check: 7 genuine `contentDescription` gaps recorded 28 Nov
  (image nulls) — confirm each image now announces something or is
  deliberately decorative.

### 4.2 200% font scale

- Set system font scale to 200% (and display size to largest). Revisit
  §§1.2 shots 1.1, 1.5, 1.7, 1.9, 1.20 and walk §3.2 step 6.
  **Expect:** no clipped text, no overlapping buttons, no cut-off CTAs;
  scrollable content scrolls; `WordMeaningSheet` and SRS `FlowRow` wrap
  cleanly.

### 4.3 Rotation

- Rotate on Heute, reader, session beat, video player, audio player.
  **Expect:** no crash, no lost playback/state, layout reflows (video goes
  full-width; reader keeps reading position).

### 4.4 Contrast on real photos (the check code cannot do)

- On a bright photo (lightest hero in the library), check with the naked eye
  at normal indoor brightness: hero title top lines, amber kicker, `ImageCredit`
  chip, `DsTopicInterestCard` label top.
- **Known failures to re-check, not assume fixed:** Zinnober accent fails
  WCAG (pill ink 4.24:1, accent-as-text 4.46:1 canvas / 3.99:1 card; no ink
  passes on `#D64B45` — needs a design decision). Record Zinnober shots
  (1.22) as `FAIL — known, awaiting design decision` unless the decision has
  landed and the build contains it.
- Session-stage backdrops + story dialogue contrast are open design items —
  record observed legibility per backdrop, do not approve by default.

### 4.5 Reduced motion

- Enable "Remove animations" / animator scale off in Developer options.
  **Expect:** decorative infinite animations (ambient drift, pulsing dots,
  loading pulses, waveform animation) stop or reduce; no animation blocks
  interaction. Known unguarded site: `VoiceWaveformVisualizer` — verify on
  device.

---

## 5. Media pass (feel, not just function)

- **Video overlay feel:** open/close timing of the auto-hiding overlay;
  controls reachable with one thumb; no flicker on show/hide; overlay does
  not cover subtitles/captions.
- **Audio artwork feel:** square artwork dominant on first glance; Explore /
  Save Moment discoverable without hunting; waveform renders before playback
  starts.
- **Article headings feel:** section headings aid scanning; kicker pill
  readable; immersive mode feels calm, not empty.
- **Hero/scrim feel on real photos:** titles readable on the brightest and
  darkest heroes without squinting; scrim does not muddy the photo.

---

## 6. Visual-learning pass (new components — first device sighting)

### 6.1 The five stamps

For each stamp, reach a beat that carries it (via a daily session or the
relevant track) and record: renders / honest empty state / broken.

| Stamp | Where to find it | What to check |
|---|---|---|
| `GRAMMAR_DIAGRAM` | Grammar deck beat (unit with a `visualDeck`) | Diagram renders from the deck; a blueprint beat WITHOUT a deck shows honest null (no faked diagram) |
| `SEMANTIC_MAP` | SRS burst with `srsCards` non-empty | Map renders; if the relation source is missing, honest empty state (do not mark complete on the component alone) |
| `ARGUMENT_MAP` | Writing beat / lesson REFINE stage | Argument planner renders above the draft field |
| `LISTENING_FOCUS` | Listening beat (mission or blind-listening) | Speaker/context card, focus cues before playback, per-segment transcript reveal, key-phrase strip after attempt |
| `SPEAKING_SCAFFOLD` | Speaking beat with a SPEAKING prompt | Opening / argument / response / closing, turn-taking indicator, stage phrases |

### 6.2 Known wiring gaps (do not paper over)

- `SemanticMap` needs a relation source, `WordFormation` a morpheme source,
  `ArgumentMap`/`TextStructure` an argument/discourse-marker source. If those
  sources have not landed by pass time, the components render honest empty
  states — record that as `EMPTY STATE (source missing)`, not as a failure of
  the component and not as a pass of the track.
- Discussion is the thinnest track (no own visual, progression, or feedback
  beyond the reused speaking scaffold). Record what a discussion turn
  actually shows; do not upgrade its verdict by relabelling speaking beats.
- No track meets its spec outright on code evidence alone; the device pass
  cannot close a track without teacher review of its content (out of scope
  here) — record device findings as device findings only.

---

## 7. Performance and macrobenchmark baselines (mostly blocked — record honestly)

- Cold start: time from tap to interactive Heute on the pass device (3 runs,
  median). Target < 2 s. Record the observed numbers; the 3.5 s emulator
  figure is not a baseline.
- Scroll/theme/frame stats: note any visible jank; no formal measurement is
  expected in this pass.
- **Macrobenchmark baselines — BLOCKED, do not fake:** 3 stable
  physical-device baselines are still owed, and `:macrobenchmark:assembleBenchmark`
  still fails at R8. Until the R8 gate is fixed (and the §1.3 CI step-split
  workflow lands — currently staged unpushed, 403 on workflow files), no
  baseline can be collected. Record §7 as `BLOCKED — R8 gate` in the §8
  record. Do not substitute debug-build timings for release baselines.

---

## 8. Approval record (fill in at run time — this is the pass's only verdict)

Copy this block once per run (one block per build/device combination). A row
is complete only when its `Result` and `Evidence` cells are filled.

```text
DEVICE PASS RECORD — German C1 Mastery
Date:            YYYY-MM-DD
Tester:          <name>
Device:          <model> / Android <version> (API <n>) / <width>dp
Build:           versionName <x> / versionCode <n> / commit <sha> / <debug|release>
Install:         <fresh install | upgrade from <version>>
Network:         <Wi-Fi name / mobile / airplane steps>
Gemini key:      <installed | not installed>
Font scale at start: <100%>
---
Row results (one line per checklist row, e.g. "2.1 first-run: PASS — <note>"
or "1.22 Zinnober: FAIL — known, awaiting design decision"):
  §1 screenshots captured: <list of file names>
  §1 baselines APPROVED: <file names + reviewer + date> / REJECTED: <file names + reason>
  §2 screen checks: <per-screen PASS/FAIL>
  §3.1 first-run/session/interrupt/resume: <...>
  §3.2 vocab walk steps 1–11: <per-step PASS/FAIL>
  §3.3 explore/offline/AI-unavailable: <...>
  §3.4 speaking/permissions/live voice: <...>
  §3.5 deletion/backup/settings: <...> (backup: PENDING-HUMAN)
  §3.6 upgrade 23→24: <PASS | NOT APPLICABLE — no v23 DB available>
  §4.1 TalkBack: <...> (story close button: <measured dp>)
  §4.2 200% font: <...>
  §4.3 rotation: <...>
  §4.4 contrast on real photos: <...> (Zinnober: <...>)
  §4.5 reduced motion: <...>
  §5 media feel: <...>
  §6.1 stamps: <per-stamp renders / empty state / broken>
  §6.2 wiring gaps: <...>
  §7 performance/baselines: <cold-start median: <s>; macrobenchmark: BLOCKED — R8 gate>
---
Defects found (numbered, with screen + repro steps):
  D1. <...>
  ...
Open decisions surfaced (not decided in this pass):
  - Zinnober accent design decision
  - Backup behaviour (allowBackup)
  - Any other owner decision encountered: <...>
---
Verdict: <PASS | PASS WITH DEFECTS | FAIL>
  (PASS requires: all §2 screens without FAIL, §3.1–3.5 without FAIL,
   §4 without FAIL except the named known Zinnober/backup items, and §1
   baselines approved or explicitly rejected with reasons. A single FAIL
   in §3.1/§3.2/§3.3 is a FAIL overall.)
Reviewer (baselines): <name + date>
```

---

## 9. Sign-off

| Role | Name | Date | Signature / note |
|---|---|---|---|
| Tester (ran the pass) | | | |
| Reviewer (approved baselines) | | | |
| Owner (accepted the verdict) | | | |

**After the pass:** file the completed §8 record (with the §1 captures) as
`docs/qa/device-pass-YYYY-MM-DD.md` (new file, one commit) and update this
checklist's header status from `PREPARATION ONLY` to the recorded verdict with
a dated line. Do not edit the historical `docs/qa/device-checklist.md` rows —
that file is the 25 Nov record; this file is the new pass.
