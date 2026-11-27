# Design regression matrix

**Status: PENDING-DEVICE.** This is a test matrix, not a report of visual validation.

> **Last status (27 Nov 2026):** the matrix below is still unexecuted on a device. The visual
> work it should exercise has grown: Focus Stage batches 1–2 (`5ef748c`, `04564c5`), the
> photography batch (DomainHeroes, Heute cover, Üben artwork) and the premium visual/UX mission
> (`a60263c`, `3f8ba4b`, `291f323` — in-cover start action, Üben review opener, typographic
> fallback cover, `DsStateView`, `DsIconAction`), all render-checked only via Robolectric shot
> tests. Releases v1.2.4/v1.2.5 ship a signed APK for exactly this pass.

The app is dark-only (owner decision 23 Nov 2026) with four accent themes — Standard (acid lime `#D5FF55`), Safran (saffron yellow), Zinnober (vermilion) and Lagune (lagoon cyan) — on the shared dark "Editorial Intelligence" design (obsidian canvas `#101214`, graphite cards `#1A1D20`, editorial white `#F2F0E9`, Spectral serif for editorial reading). All four themes share the same layout, typography and component structure; only the accent color changes. There is no light mode to verify. Run every screen on a phone and a smaller-screen device, once per accent theme. Capture screenshots and note clipping, contrast, state, and accessibility issues.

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

For each row, verify text and icons remain legible on dark surfaces (`#101214` / `#1A1D20` / `#262A2E`), selected states remain distinguishable without color alone, focus/pressed states are visible, touch targets meet 48dp, content fits at 200% font scale without clipping, and the acid-lime accent `#D5FF55` uses dark ink (`#101214`) with accessible contrast.
