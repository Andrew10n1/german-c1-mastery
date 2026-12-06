# Design regression matrix


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **SUPERSEDED 29 Nov 2026 — the Standard theme accent.** The shipped Standard accent is amber
  `#E8A33D` (ratified in the redesign directive §1.4, `8e8b955b`); "acid lime `#D5FF55`" is the
  spec palette, not the shipped code. Zinnober is `#F0705F` (was `#D64B45`, `886659c3`). The
  "Standard (acid lime …)" and "acid-lime accent … uses dark ink" mentions in this file were
  corrected in this pass; the old values are kept here as the pre-change record.
- **SUPERSEDED 29 Nov 2026 — "Onboarding, all steps" row.** `OnboardingIntroScreen` was deleted
  at `eb905ae3` (G11 — the screen was never wired as a first-run gate; owner decision 22 Nov,
  traceability §41) and no onboarding exists. The row is N/A until an onboarding flow is built.
- **NOT verified:** no compile, no test run, no CI, no device in this pass.

**Status: PENDING-DEVICE.** This is a test matrix, not a report of visual validation.

> **Last status (27 Nov 2026):** the matrix below is still unexecuted on a device. The visual
> work it should exercise has grown: Focus Stage batches 1–2 (`5ef748c`, `04564c5`), the
> photography batch (DomainHeroes, Heute cover, Üben artwork) and the premium visual/UX mission
> (`a60263c`, `3f8ba4b`, `291f323` — in-cover start action, Üben review opener, typographic
> fallback cover, `DsStateView`, `DsIconAction`), all render-checked only via Robolectric shot
> tests. Releases v1.2.4/v1.2.5 ship a signed APK for exactly this pass.

The app is dark-only (owner decision 23 Nov 2026). Correction (6 Dec 2026, Berlin, Instinct): the four accent themes (Standard/Safran/Zinnober/Lagune) described here were RETIRED by owner decision 2 Dec 2026 — one look governs, violet (palette B: primaryAccent `AccentVioletLight #9D8CFF` on the deep-navy surfaces, paper reader mode deep violet `#4B3FC4`), and a previously saved accent choice never applies (MainActivity pins `AccentStyle.DEFAULT`). There is no per-theme matrix to run. Antique Gold `#D2A452` survives only as a fixed semantic highlight for streaks/mastery/achievements (Main ruling 6 Dec 2026), contrast-pinned in ThemeContrastTest — never a selectable accent. There is no light mode to verify (the article reader's paper mode is a reading surface, not a theme). Run every screen on a phone and a smaller-screen device once. Capture screenshots and note clipping, contrast, state, and accessibility issues.

| Screen / state | Status |
|---|---|
| Onboarding, all steps | PENDING-DEVICE |
| Heute, default and loading | PENDING-DEVICE |
| Session, question and feedback | PENDING-DEVICE |
| Session completion debrief | PENDING-DEVICE |
| Entdecken, loading, results and error | PENDING-DEVICE |
| Profil, populated and empty states, incl. theme selection | PENDING-DEVICE |
| Sprechen, idle, listening and error | PENDING-DEVICE |
| Fortschritt, empty and populated | PENDING-DEVICE |

For each row, verify text and icons remain legible on dark surfaces (`#101214` / `#1A1D20` / `#262A2E`), selected states remain distinguishable without color alone, focus/pressed states are visible, touch targets meet 48dp, content fits at 200% font scale without clipping, and the amber accent `#E8A33D` uses dark ink (`#101214`) with accessible contrast.
