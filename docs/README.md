# Project documentation

This folder is organized by the app's major product and engineering areas. Start here, then use the focused guide for the area you are changing.

## Baseline and status

- [Master specification](MASTER-SPEC.md) — the REQUIREMENTS BASELINE (desired state per the §47 redesign). Note: §47's latest revision still requires a Dark/Light/System light mode, but the owner instruction of 25 Nov 2026 removed light mode from the product again — the app is dark-only, and the earlier dark-only sections (§27.3, §28, §44) apply. Where it conflicts with older requirements, the later owner instruction wins.
- [Master-spec traceability](qa/master-spec-traceability.md) — requirement-by-requirement implementation status with evidence; the authoritative "what is actually done" record.

## Guides

- [App architecture](architecture/app-architecture.md) — app entry point, layers, and how UI, controller, repository, and persistence fit together.
- [Content pipeline](content/content-pipeline.md) — curriculum assets, loaders, merging, and content authoring touchpoints.
- [Content audit](content/content-audit.md) — baseline inventory, findings, and limitations of the learning material (21 Nov 2026).
- [Content overhaul audit](content/content-overhaul-audit.md) — Workstream 01: source-read audit of all 36 units, domain skew, 16 grammar topics, speaking/writing/reading/listening, integration and prioritized remediation (23 Nov 2026). Authoritative for the overhaul.
- [Adaptive engine and controller](engine/adaptive-engine.md) — how learner evidence, decisions, practice, and adaptation are coordinated.
- [Visual + daily session spec](design/visual-and-daily-session-spec.md) — consolidated «Ä» visual-design and daily-session specification with a requirement-by-requirement traceability map to the code, genuine gaps and waived items (added 25 Nov 2026).
- [UI and navigation](ui/ui-and-navigation.md) — top-level navigation and the purpose of the main screens.
- [Themes, visuals, and motion](visuals/themes-and-visuals.md) — theme identities, design tokens, and visual-learning components.
- [Learner data flow](data/data-flow.md) — local storage, external services, backup, and deletion behavior.
- [FUNino pilot reconciliation](qa/pilot-reconciliation.md) — `pilot/funino-remediation` changes, JVM/screenshot/lint evidence, and honest 30-item status.
- [Device QA checklist](qa/device-checklist.md) — manual device and accessibility checks; results remain pending until run.
- [Theme regression matrix](qa/theme-regression-matrix.md) — per-theme visual checks; this is a test plan, not a validation report.
- [Theme accessibility audit](qa/theme-accessibility-audit.md) — WCAG contrast ratios, color-blindness review, reduced-motion status.
- [Offline capability map](qa/offline-capability-map.md) — what works offline, what fails honestly, and remaining gaps.
- [Performance measurement](qa/performance-measurement.md) — cold-start timing, frame stats caveats, permission checks.
- [23 Nov device smoke](qa/lessons-2026-11-23-device-smoke.md) — emulator walk evidence.
- [24 Nov integration & controllers](changes/2026-11-24-integration-and-controllers.md) — controller split, writing-loop wiring, grammar-module reachability, media honesty, TTS fallback; 500 tests green.
- [24 Nov feature review](changes/2026-11-24-feature-review.md) — 20-feature status inventory and the owner's accepted work order (teaching visuals → native shadowing → word reuse → controller transparency → themed paths), with guardrails.
- [25 Nov wiring audit](changes/2026-11-25-wiring-unreachable-features.md) — wired the unreachable AI drills/Socratic tutor (new KI-Training screen), recording-error banner, LearningInsightEngine into Fortschritt, and declared interests into daily sessions; removed two dead controller stubs; 609 tests green.
- [Human speaking-rating template](qa/human-rating-template.csv) — CSV fields for recording independent ratings.

## Maintenance

Keep guides aligned with the implementation and label unverified behavior as unverified. When a change crosses a product area, update the relevant guide and this index. The content audit is an evidence-based snapshot and should be revisited when curriculum assets, loaders, or rendered learning flows change.
