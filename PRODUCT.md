# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
Several German learners preparing for the C1 level, using the app on their own Android phone. Typical situation: short daily sessions (a few minutes) on the go, sometimes longer study sessions. Their job: practise listening, reading, speaking, writing and vocabulary to reach C1.

## Product Purpose
Sonare is a German C1 mastery app. It exists to build the skills a C1 exam tests, through real sourced material rather than generated filler. Success for a learner: steady daily practice that shows measurable progress toward C1.

## Positioning
Real, sourced German content with provenance (who wrote it, where it came from, under what licence), and spaced repetition built on what the learner actually reads, hears and saves. Model-drafted items are only allowed when clearly labelled as model-estimated.

## Operating Context
Daily use on an Android phone (minSdk 24). Study happens in short sessions from the Heute tab, with longer sessions in practice rooms (Lesen, Hören, Sprechen, Schreiben). Vocabulary cards and saved words feed spaced review. Learners also use readers, audio and video from Entdecken.

## Capabilities and Constraints
- Four main tabs: Heute, Entdecken, Studio, Bibliothek. Navigation is a bottom dock.
- All learner-facing copy is German. Keep the existing German labels and copy unless a change is requested.
- Hidden exam flow exists behind a feature flag (ExamFeature.enabled = false). Do not expose it.
- Free services only; no paid APIs.
- Undecided: whether distribution stays private or opens to several learners (the owner has said both; treat as open).

## Brand Commitments
- Name: Sonare.
- Learner content is never presented as human-authored when it is model-drafted.
- No licence or legal screens are required while the app is for personal use.

## Evidence on Hand
Real content and source metadata live in the repository (example sentences with source attribution, reading and listening material). Do not invent testimonials, learner counts or benchmark claims.

## Product Principles
- Real sourced content first; honest labels over polish.
- Daily practice must take little effort to start (the first action on Heute should be obvious).
- Calm, focused study surfaces; decoration serves the learner, never the other way round.

## Accessibility & Inclusion
Text must meet WCAG AA contrast; touch targets and focus states must be clear; reduced-motion settings are respected.
