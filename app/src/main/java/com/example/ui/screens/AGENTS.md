# UI Agent Instructions

Read root `AGENTS.md`, the applicable master specification, and relevant UI/domain code first.

- A visible button/control must perform the advertised action. No dead, misleading, or placeholder interactions.
- Trace user action → state → domain result → visible feedback → navigation/progression. Verify callback wiring, not merely composable rendering.
- Keep domain/business decisions out of UI composables. Preserve established state ownership and lifecycle patterns.
- Handle loading, error, empty, disabled, and success states where applicable; avoid unhandled repeated taps or stale state.
- Preserve accessibility: labels, semantics, keyboard/focus where relevant, contrast, touch targets, and meaningful feedback.
- UI tests should interact and assert outcomes. Screenshot/preview tests alone do not prove functionality.
- Do not change product requirements, remove controls/features, or replace behavior with a simpler placeholder without explicit authorization.
