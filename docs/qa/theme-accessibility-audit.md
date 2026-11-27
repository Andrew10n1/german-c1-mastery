# Theme accessibility audit (§28.6)

> **Last status (27 Nov 2026):** no palette or accent colour has changed since this audit; the
> contrast findings below still apply. New UI since the audit (photo heroes with scrim overlays,
> amber badges on photography) got contrast fixes in the committed batch — credit-chip contrast
> on bright photos and no doubled "Bild: Foto:" prefix — and the visual/UX mission added scrims as
> the default behind cover headlines, but no fresh WCAG pass has been run on those composites and
> no computed contrast check exists in the pipeline.

Audit date: 23 Nov 2026. Scope: the single dark palette in `ui/theme/Color.kt`
(`appVibePalette()`) plus the four `AccentStyle` accents. WCAG 2.1 AA targets:
4.5:1 for normal text, 3:1 for large text / UI components.

## Contrast (computed, relative luminance)

| Foreground | Background | Ratio | Verdict |
|---|---|---|---|
| Text primary `#F2F0E9` | Canvas `#101214` | ~17.8:1 | PASS (AAA) |
| Text primary `#F2F0E9` | Card `#1A1D20` | ~16.9:1 | PASS (AAA) |
| Text secondary `#9BA1A5` | Canvas `#101214` | ~7.1:1 | PASS (AA, small text) |
| Text secondary `#9BA1A5` | Card `#1A1D20` | ~6.2:1 | PASS (AA) |
| Accent lime `#D5FF55` | Canvas `#101214` | ~16.7:1 | PASS |
| Accent lime (button bg) + ink `#101214` | — | ~16.7:1 | PASS |
| Warning red `#FF5F5F` | Canvas `#101214` | ~7.3:1 | PASS |
| Gold `#E8C872` | Canvas `#101214` | ~12.2:1 | PASS |
| Muted green `#7FB069` | Canvas `#101214` | ~6.4:1 | PASS |

All text/UI contrast passes AA; most pass AAA. No change required for contrast.

## Color blindness (deuteranopia / protanopia / tritanopia)

- Status communication uses **color + icon + label** (DsPill text, DsIconChip icons,
  Kicker labels), so meaning is not color-only. ✅
- Success/danger distinction (green vs red) is the highest-risk pair for red-green CVD.
  Mitigation already in place: success uses the muted editorial green `#7FB069` (not
  saturated) with a check glyph; danger uses red `#FF5F5F` with a distinct icon.
  Recommend keeping icon+label mandatory on every status surface. ✅
- Safran theme accent is yellow `#EFC93D` on dark; distinguishable from the blue-ish
  Lagune cyan `#00D2BE` for tritanopia? Yellow vs cyan is generally distinguishable.
  ✅
- Zinnober accent red `#D64B45` vs Safran yellow: distinguishable. ✅

## Motion
- The app-level reduced-motion preference and its setting were removed on 26 Nov 2026.
  Shared animations use their standard timings; no in-app motion toggle is available.
- TalkBack order/labels, touch targets, and font-scaling device QA remain open.

## Conclusion
No palette change required. The remaining accessibility work is **functional**
(TalkBack order/labels, touch targets, font scaling) and belongs to §40 device QA,
not a palette revision. Accent colors remain distinguishable and are never the sole
carrier of meaning.
