# Visual Learning and Premium UX Acceptance

19 December 2026 (Instinct). This is the current visual bar. Historic results below are not an assessment of current main.

This is a mandatory acceptance gate for every user-facing learning screen, activity, and significant UI change. It supplements—not replaces—behavioral acceptance and test evidence.

## Product requirement

Sonare is a **premium, visual-first German learning experience**. Visual teaching, distinctive art direction, graphics, interaction, motion, and feel are product capabilities, not decorative polish. The visual quality must be sustained in actual use, not limited to showcase screenshots.

## Visual learning

- Use visual representations when they materially improve understanding, recall, comparison, pattern recognition, or application.
- Select the right graphic for the learning objective: grammar diagrams, sentence architecture, transformations, timelines, comparison layouts, semantic maps, concept relationships, illustrated situations, infographics, charts, audio-linked graphics, or interactive models.
- Every graphic has a clear learning purpose, is accurate and readable, and is integrated into the lesson. Decorative filler does not count.
- Visuals complement authentic context, retrieval, independent production, feedback, and transfer; they do not replace them.

## Art direction and UI

- Use Sonare's current dark design system and scoped accents consistently.
- Material 3 is a technical component foundation, not the final art direction.
- Screen composition, hierarchy, typography, spacing, density, imagery, contrast, iconography, and color must be deliberate and recognizable.
- Each activity has its own interface and interaction model. Do not force reading, listening, speaking, writing, grammar, vocabulary, story, retrieval, and feedback into a single generic template.
- Avoid repetitive card grids, nested cards, dashboard overload, arbitrary gradients, meaningless stats, filler graphics, generic AI-app layouts, and unnecessary decoration.
- One dominant focus and at most one primary action per screen, unless the task's interaction model genuinely requires otherwise.
- Motion is purposeful, restrained, responsive, and non-obstructive. Verify it with actual interaction where material; still images alone do not prove it. Respect reduced motion and avoid motion during focused reading unless it has a real purpose.
- Include and inspect relevant states: default, selection, reveal, correct/incorrect, hint, loading, processing, success, empty, error, disabled, resume, and interruption.

## Acceptance checklist

- [ ] Clear purpose and visual hierarchy; dominant focus is obvious.
- [ ] Design is distinctive, intentional, and aligned with Sonare's identity, not generic.
- [ ] Layout is designed for this activity, not copied without justification.
- [ ] Meaningful, accurate, high-quality visual teaching is used where it adds value.
- [ ] Typography, spacing, alignment, contrast, density, and readability are reviewed.
- [ ] Interaction states and feedback are complete and coherent.
- [ ] Transitions and motion feel polished and purposeful.
- [ ] Supported screen sizes, font scaling, dark surfaces, and accessibility are considered.
- [ ] No clipping, overflow, awkward whitespace, or visual clutter.
- [ ] Rendered screenshots/visual evidence at realistic dimensions have been inspected where feasible.
- [ ] The complete user journey is cohesive, not just isolated screens.

## Status reporting

Report visual acceptance independently of functional acceptance:

- **Visual verified:** rendered evidence inspected and checklist passed.
- **Implemented, not visually verified:** code exists but realistic rendered evidence was not inspected.
- **Visual issues found:** list concrete defects and remediation.
- **Blocked:** state the blocker and what remains unverified.

A screen that works but fails visual acceptance is not product-complete. Never mark it done based only on compilation, tests, source inspection, or the existence of UI components.

## Immersive Media Player and Reader Acceptance
- [ ] Article, audio/podcast, video, and transcript experiences each have distinct, purpose-built UX rather than one generic player shell.
- [ ] Media/content is the visual hero; controls and learning tools are unobtrusive but discoverable.
- [ ] Typography, artwork, motion, hierarchy, spacing, states, and responsive behavior are visually reviewed at realistic sizes.
- [ ] Contextual learning tools preserve playback/reading position, selection context, and continuity.
- [ ] Audio/video controls, captions/transcripts, synchronization (when supported), buffering, interruption, recovery, and fallback behaviors are tested.
- [ ] Accessibility behavior is reviewed, including reduced motion and controls that remain usable through transitions.
- [ ] Rendered evidence is inspected. A default web view/player or static mock does not pass.
 
## Product-Wide Premium Experience Review
- [ ] Sonare has a distinctive recognizable visual/interaction identity; this does not look like a generic Android/Material template or clone.
- [ ] Premium craft: typography, hierarchy, composition, spacing, color, imagery, motion, micro-interactions, control feedback, and state transitions are intentional and refined.
- [ ] Visuals teach when used: diagrams, sentence architecture, grammar transformations, maps, comparisons, illustrations, and interactive models improve comprehension rather than decorate.
- [ ] Immersive learning: reading, audio, video, transcripts, conversation, and practice flow together without fragmented feature feel.
- [ ] UX is intuitive, low-friction, accessible, responsive, and resilient; unnecessary taps, clutter, repetition, dead ends, interruptions, and state loss are eliminated.
- [ ] Adaptation is visibly relevant and grounded in learner evidence, not a generic claim of AI personalization.
- [ ] Whole-app review covers all navigation hubs and core learning journeys; the weakest experience is identified and improved.
- [ ] Actual rendered evidence is inspected. Code review or static mockups alone are insufficient.

## Owner Reference: Premium Cinematic Editorial Direction Across Sonare
- [ ] The reference's visual principles are applied app-wide: premium cinematic editorial composition, dark foundations, sophisticated typography, atmospheric but purposeful imagery, controlled accents, depth, polished motion and intentional spacing.
- [ ] Coverage includes Heute, Entdecken, Studio, Bibliothek, contextual Coach and Profil, activities, navigation, onboarding, dialogs, supporting flows and all meaningful states, not only article/audio/video players.
- [ ] Each surface has its own purpose-built layout and personality while remaining unmistakably part of Sonare. No one-size-fits-all layout, generic Material/card stack or copied reference screen.
- [ ] Visuals are instructional and accurate where they teach; visual decoration, fake data and meaningless charts are rejected.
- [ ] Whole-app journey review identifies and fixes the weakest visual/UX surface; evidence includes realistic rendered states, not code-only inspection.

## Historical status — 27 Nov 2026 (evening)

The matrix above is the gate, not a record of passing it. Current state by the status vocabulary
in "Status reporting":

- **Visual verified (rendered and inspected at 320/390/840 dp):** Heute cover with in-cover start
  action and the 264 dp fold, Entdecken hero cards and the typographic fallback cover, Üben
  opener and scenario photo bands, Coach Lernprofil rows and its empty state, Fortschritt
  values without clipping, the session stage and the session empty/retry state.
- **Implemented, not visually verified:** the video card's provider header / external-open /
  rights caption (WebView surface not rendered), Profil settings hierarchy, reduced-motion
  variants (source-guarded, not captured frame by frame).
- **Visual issues found:** none open from this pass at the three widths; the earlier list is in
  [the audit](../qa/audits/product-visual-ux-audit.md) with a per-item implementation status.
- **Blocked:** device rendering, performance, TalkBack traversal, measured contrast and real
  video playback — no emulator or phone in this workspace, so those rows stay unchecked on
  purpose.

Rows still unchecked by design: immersive player distinctness, second hero set, and a device
pass. Do not mark the product-wide premium review complete until those and a device pass are in.

> **SUPERSEDED 29 Nov 2026 (old sentence kept as the pre-change record):** the "video path is
> still a WebView" clause is stale — native video landed 28 Nov 2026 (`VideoLearningPlayer`,
> `4b8f396`); the WebView remains only as the provider-embed fallback for unresolvable sources
> (N1, `1d676e71`). "One credit component" is closed as Phase 2 (`f2cd27c4`) — the component is
> now used in several surfaces (`DsPhotoThumb`, `DsHeroCard` art band, `SceneStage`,
> `PassageCard`). "A computed contrast check" now exists — `ThemeContrastTest` plus the
> photo-hero scrim contrast pass (`docs/qa/contrast-pass-photo-hero-scrim-2026-11-28.md`,
> 28 Nov 2026; worst case `DomainHeroBand` 4.51:1 after the scrim fixes `22b1e3c4`/`4a6da119`/
> `6d5ccb65`). All three are UNVERIFIED on device.
