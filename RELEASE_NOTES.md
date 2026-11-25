# German C1 Mastery — Release Notes

## v1.2.3 (25 Nov 2026)
- Accent themes renamed to neutral German color names: Safran (saffron yellow), Zinnober (vermilion red), Lagune (lagoon cyan); launcher icons, drawables and hero photography renamed to match.
- UI logic moved out of composables into domain controllers; traceability report reconciled with the code.
- Shot-test fix: blank context so genre-card fallback renders.
- Build: 579 unit tests pass (0 failures).

## v1.2.2 (25 Nov 2026)
- Connected seven-phase daily session (`DailySessionPlanner`) around one topic and one authentic anchor.
- Dedicated AI Coach Debrief with six evidence-based feedback elements and a visible adaptation plan.
- Redesigned navigation (Heute · Entdecken · Üben · Coach · Profil) and a designed light mode (Dark/Light/System).
- Source-grounded teaching visuals, native podcast shadowing, saved/failed word reuse in speaking.
- Two 5-day workplace mini-paths, honest finish-date estimate, saved-word collections, short module checks.
- Premium visuals: theme-aware photography, particles, icon chips, progress graphics; reduced-motion respected.
- Build: 537 unit tests pass (0 failures). APK built by GitHub Actions with the stable project key.

## v1.1.0

> **Integration pass (24 Nov 2026, Instinct):** controller split (`SessionController`/`FlowController`/`ActivityController`) with session state machine removed from `SessionPlayerScreen`; writing revision loop wired through `WritingRevisionLoop`; `mod_relativsatz`/`mod_passiv` made reachable; honest media labeling and safe feed-id handling; TTS model fallback. Build green, 500 unit tests pass (0 failures). See [change log](docs/changes/2026-11-24-integration-and-controllers.md).

> **Corrections (23 Nov 2026, superseded by 24 Nov):** The navigation described below is superseded — the app had five primary destinations (Heute, Entdecken, Sprechen, Fortschritt, Profil) per the master spec, and Roadmap is contextual, not a tab. Themes are four dark accent themes (Standard acid lime, Safran saffron, Zinnober vermilion, Lagune cyan) sharing one layout, typography and component structure, not per-theme visual identities; the product was dark-only per the 23 Nov owner decision.

> **UX redesign (24 Nov 2026, owner):** the definitive navigation is now **Heute · Entdecken · Üben · Coach · Profil** (Sprechen/Fortschritt replaced by Üben/Coach), and a genuinely designed **light mode** with Dark/Light/System preference is required again. See MASTER-SPEC §47.

## What's New

### Navigation Restructured
- Reduced from 7 navigation targets to 2 primary tabs: **Session** and **Profil**
- Removed standalone Controller ("Warum?"), Explore, Speak, Outcomes, Library tabs
- Speaking integrated as beats within sessions instead of separate tab
- Profile is now the only settings destination (themes, goals, context tracks)

### Controller-Driven Sessions
- Controller auto-selects the best next session based on diagnostic state
- One-tap "Session starten" button — no menu choices required
- Inline "Warum?" toggle expands rationale without leaving screen
- Quick status chips show C1 Index, Readiness, Exam score, Streak at a glance

### Visual-First Learning Experience
Each session now wrapped in theme-specific visual identity:

| Theme | Session Metaphor | Visual Language |
|-------|-----------------|-----------------|
| Zinnober | Track Session | Telemetry grid, sector markers, lap timing |
| Zinnober | Performance Run | Dyno curves, performance metrics |
| Lagune | Electric Sprint | Energy flow lines, regeneration indicators |
| Safran | Training Drill | Pitch zones, tactical formation view |

New visual components:
- `VisualLessonModuleScreen` — full-screen immersive lessons with animated diagrams
- `VisualMemoryCard` — Imprint-style SRS cards with visual memory battery
- `VisualStoryModule` — scene-based visual metaphors (transform flow, spectrum, matrix, pipeline)
- `VisualGrammarDiagrams` — 8 interactive diagram types for grammar rules
- `VisualSessionBeat` — unified beat renderer replacing disconnected individual screens

### Engine Upgrades

**Diagnostic Controller:**
- 3-point calibration sweep (Goethe/Telc L1–L3 aligned)
- Bayesian posterior mastery updates
- Learner confidence sigma tracking
- Response-time automaticity classification (FAST_CORRECT, MODERATE, LONG, RAPID_INCORRECT)

**Adaptive Remediation Planner:**
- 5-step scaffolded paths: Diagnostic Probe → Core Theory → Visual Application → Speaking Transfer → Delayed Probe
- Per-step visual diagram hints mapped to pillar type

**Gemini AI Content Generation:**
- Dynamic domain-specific content for 8 domains: Politics, Culture, Environment, Science, Economy, Law, Health, Education
- Context-track adaptation (Engineering, Coaching, Social, General)
- Cache-aware retrieval with content gate validation

**Error Pattern Engine:**
- Persona-aware remediation strategies per archetype × context track
- 5 error archetypes (Case Government, Word Order/Klammer, Register/Collocation, Mood/Modality, Participle Agreement) × 4 tracks = 20 tailored strategies

**Learning Evidence Rules:**
- Non-binary evidence: response time, hesitation markers, self-correction count/types, automaticity index
- Dynamic evidence weight calculation
- Translation risk detection from long RT + low automaticity

## Version
- **Version Code:** 3
- **Version Name:** 1.1.0
- **Application ID:** com.aistudio.germanc1.vxmqpl
- **Min SDK:** 24
- **Target SDK:** 36

## Known Content Gaps (Planned)
The engine pipeline is ready; content assets to add:
1. Mediation speaking module (Goethe T2 format) — Critical P0
2. Formal writing templates (Stellungnahme, Brief, E-Mail) — P0
3. Long-form authentic reading texts (600–1000 words) — P0
4. Goethe mock exam audio sets — P0
5. Relativsatz visual module — P1
6. Passiv/Partizipialkonstruktionen module — P1
7. 500+ general C1 collocations across 10 domains — P2
