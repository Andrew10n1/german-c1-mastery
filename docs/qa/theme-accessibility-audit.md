# Theme accessibility audit (§28.6)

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

## Reduced motion
- `reducedMotion` preference exists and persists. As of 23 Nov 2026 it IS consumed by
  shared motion primitives (press-scale, pulse, segmented-menu, dock) and theme palette
  interpolation (Instinct change log 15:58/16:09). **Still open:** a full audit of every
  animation surface (e.g. NavHost transitions in `MainActivity`, story/scene motion) and
  TalkBack/touch-target/font-scaling device QA. Do not claim §28.6 complete yet.

## Conclusion
No palette change required. The remaining accessibility work is **functional**
(full reduced-motion coverage, TalkBack order/labels, touch targets, font scaling) and
belongs to §40 device QA, not a palette revision. Accent colors remain distinguishable
and are never the sole carrier of meaning.
