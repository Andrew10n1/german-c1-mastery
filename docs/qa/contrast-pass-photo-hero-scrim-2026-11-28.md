# Computed contrast pass — photo-hero / scrim composites

**Date:** 28 Nov 2026 · **Repo:** `Andrew10n1/german-c1-mastery`, branch `main`, HEAD `a7e9c745`
**Scope:** closes the remaining GAP recorded in `docs/qa/theme-accessibility-audit.md` (28 Nov 2026
correction) and in traceability: "`ThemeContrastTest` covers only the Focus Stage token set, NOT
photo-hero/scrim composites". Read-only work; no code was changed.
**Method:** see §3. All colours are verbatim from the repo files named per row. No colour was invented.

## Headline result

Under the worst-case method (bright photo behind the text), **the bottom line of every hero
title passes, but the top line(s) of multi-line titles and every amber kicker FAIL** — because all
four hero gradients are transparent through the middle of the band and only reach full strength
at the very bottom, while the text block extends up into the transparent zone. Whether a real
screen fails depends on the actual photograph behind that text: the shipped photos' pixel
brightness was **not** measurable from code (drawables are binary resources; see §5), so no
per-photo verdict is claimed here. The failing rows below are worst-case bounds, not
screenshots of a failing screen — and the device step in §5 is what settles them.

Two further fails are independent of title length: the `ImageCredit` chip on a bright photo
(3.10:1 vs 4.5:1) and the top of the `DsTopicInterestCard` label (3.76:1 vs 4.5:1).

## 1. Per-combination table

Text-size classes from `app/src/main/java/com/example/ui/theme/Type.kt`:
`labelSmall` 10.5sp SemiBold, `labelMedium` 11.5sp SemiBold, `labelLarge` 13sp Bold,
`titleLarge` 18sp Bold, `DsArticleTitle` 24sp Bold.
WCAG 2.1 large text = ≥18pt, or ≥14pt Bold. So 13sp Bold and 14sp SemiBold are **normal**
(4.5:1); 18sp Bold and 24sp Bold are **large** (3:1). Thresholds below follow that rule.

"Scrim α" is the effective alpha at the stated vertical fraction `f` of the band
(`f` = distance from the top ÷ band height), after any `graphicsLayer` alpha.
"BG white/black" is the composited background behind the text for a pure-white /
pure-black photo pixel. Ratios are computed against that composite; translucent text
is first composited over it (src-over). "Worst grey" is the lowest ratio over *any*
uniform grey photo pixel (0–100% grey) — relevant for mid-tone foregrounds such as
amber `#E8A33D`, whose worst case is a mid-grey photo, not a white one.

### 1a. `DomainHeroBand` — `app/src/main/java/com/example/ui/components/DomainHeroes.kt`

Gradient: black 0.38 @0, transparent @0.3, transparent @0.45, black 0.82 @1.0, whole
scrim box under `graphicsLayer { alpha = 0.9f }` (effective alphas ×0.9).
Title: `DsArticleTitle` white `#FFFFFF`, 24sp Bold → **large, 3:1**. Column padding 16dp.
Used by: Heute cover (`TodayJourney.kt` `TodayPathHero`, H=264dp with start action,
H=210dp without), Explore featured + list cards (H=210/170dp), ReadingLibrary,
UebenHub — same composable, same scrim, so one computation covers all call sites.
Badge pill (`onPrimaryAccent #0E1116` on opaque `primaryAccent #E8A33D`) and the
`HeroStartAction` pill are opaque surfaces, already covered by `ThemeContrastTest`
(ink on filled buttons) — not photo composites.

| Variant | Text position | Scrim α | BG white | Ratio white | BG black | Ratio black | Verdict (3:1) |
|---|---|---|---|---|---|---|---|
| H=190, 3-line title | top line, f=0.442 | 0.000 | `#FFFFFF` | **1.00:1** | `#000000` | 21.00:1 | **FAIL** |
| H=190, 3-line title | bottom line, f=0.916 | 0.625 | `#606060` | 6.32:1 | `#000000` | 21.00:1 | PASS |
| H=210, 3-line title | top line, f=0.495 | 0.061 | `#F0F0F0` | **1.14:1** | `#000000` | 21.00:1 | **FAIL** |
| H=210, 3-line title | bottom line, f=0.924 | 0.636 | `#5D5D5D` | 6.60:1 | `#000000` | 21.00:1 | PASS |
| H=264 + action, 2-line title | top line, f=0.477 | 0.037 | `#F6F6F6` | **1.08:1** | `#000000` | 21.00:1 | **FAIL** |
| H=264 + action, 2-line title | bottom line, f=0.705 | 0.342 | `#A8A8A8` | **2.38:1** | `#000000` | 21.00:1 | **FAIL** |
| H=190, 1-line title | top (=only) line, f=0.758 | 0.413 | `#969696` | **2.97:1** | `#000000` | 21.00:1 | **FAIL (marginal)** |
| H=190, 1-line title | bottom edge, f=0.916 | 0.625 | `#606060` | 6.32:1 | `#000000` | 21.00:1 | PASS |

Reading: the scrim is transparent until f=0.45, so any title line above the middle of
the band has no protection at all. Even a 1-line title at H=190 sits at 2.97:1 — a
hair under 3:1 on a white photo (within rounding; do not quote as a clear fail, quote
as marginal). The H=264 action variant is the worst: the action button pushes the
whole title up, so even its *bottom* line fails (2.38:1).

### 1b. `ImageCredit` (on-photo chip) — `DomainHeroes.kt`

White `#FFFFFF` at 0.92 alpha, `labelSmall` 10.5sp → **normal, 4.5:1**, on a
black chip at 0.45 alpha, over the photo. Used top-end on `DomainHeroBand` and on
`VideoFallbackCover` / video poster credit lines (same values).

| Text | Chip | BG white (chip over white photo) | Ratio white | BG black | Ratio black | Verdict (4.5:1) |
|---|---|---|---|---|---|---|
| White @0.92 | Black @0.45 | chip `#8C8C8C` | **3.10:1** | chip `#000000` | 17.55:1 | **FAIL** |

Minimum chip alpha for 4.5:1 over a white photo: **0.562** (current 0.45).

### 1c. `DsTopicInterestCard` label — `app/src/main/java/com/example/ui/components/DsTopicInterestCard.kt`

Gradient: transparent → black 0.65 over an 86dp photo box (no layer alpha).
Label: white `#FFFFFF`, `labelLarge` 13sp Bold → **normal, 4.5:1** (13sp Bold is
below the 14pt-Bold large-text threshold), bottom padding 4dp.

| Text position | Scrim α | BG white | Ratio white | BG black | Ratio black | Verdict (4.5:1) |
|---|---|---|---|---|---|---|
| Top of label, f=0.744 | 0.484 | `#848484` | **3.76:1** | `#000000` | 21.00:1 | **FAIL** |
| Bottom of label, f=0.953 | 0.619 | `#616161` | 6.19:1 | `#000000` | 21.00:1 | PASS |

Minimum black-scrim alpha for 4.5:1 over a white photo: **0.535** at the label's top
(current 0.484 there; the gradient reaches 0.65 only at the very bottom edge).
The selected-check (black check on opaque amber circle) and the "Aktiv/Antippen"
row (below the photo, on `cardSurface`) are not photo composites.

### 1d. `ArticleOpeningStage` (article reader hero) — `app/src/main/java/com/example/ui/screens/ArticleReader.kt`

Gradient: `canvasBg #0E1116` 0.55 @0, transparent @0.28, transparent @0.52,
opaque `canvasBg` @1.0. Stage height 300–440dp (`0.92 × width`, clamped).
Bottom column: 20dp padding, label row, 8dp gap, title (≤3 lines, 30sp lines),
8dp gap, kicker. Title style is `DsArticleTitle` (24sp Bold) × user `textScale`
(default 1.0; larger scales push the top line higher into weaker scrim — §5).
Applies to both the publisher photo and the app-hero fallback (same scrim).

| H | Text | Token / size | Scrim α | BG white | Ratio white | Ratio black | Verdict |
|---|---|---|---|---|---|---|---|
| 300 | Kicker, top, f=0.487 | accent `#E8A33D`, labelSmall Bold, normal | 0.000 | `#FFFFFF` | **2.16:1** | 9.74:1 | **FAIL (4.5:1)** |
| 300 | Kicker, bottom, f=0.533 | accent, normal | 0.028 | `#F8F8F9` | **2.04:1** | 9.71:1 | **FAIL (4.5:1)** |
| 300 | Title, top line, f=0.560 | imprint `#F5F2EA`, 24sp Bold, large | 0.083 | `#EBEBEC` | **1.06:1** | 18.61:1 | **FAIL (3:1)** |
| 300 | Title, bottom line, f=0.860 | imprint, large | 0.708 | `#54565A` | 6.54:1 | 17.50:1 | PASS (3:1) |
| 300 | Label row, top, f=0.887 | imprint @0.78, labelSmall, normal | 0.764 | `#47494D` | 5.66:1 | 10.65:1 | PASS (4.5:1) |
| 300 | Credit row, top, f=0.887 | imprint @0.62, labelSmall, normal | 0.764 | `#47494D` | **4.24:1** | 7.00:1 | **FAIL (4.5:1)** |
| 300 | Credit row, bottom, f=0.933 | imprint @0.62, normal | 0.861 | `#2F3236` | 5.47:1 | 6.97:1 | PASS (4.5:1) |
| 440 | Kicker, top, f=0.650 | accent, normal | 0.271 | `#BEBFC0` | **1.17:1** | 9.48:1 | **FAIL (4.5:1)** |
| 440 | Kicker, bottom, f=0.682 | accent, normal | 0.337 | `#AEAFB0` | **1.02:1** | 9.42:1 | **FAIL (4.5:1)** |
| 440 | Title, top line, f=0.700 | imprint, large | 0.375 | `#A5A6A8` | **2.19:1** | 18.08:1 | **FAIL (3:1)** |
| 440 | Title, bottom line, f=0.905 | imprint, large | 0.801 | `#3E4044` | 9.25:1 | 17.32:1 | PASS (3:1) |
| 440 | Label row, f=0.923–0.955 | imprint @0.78, normal | 0.839–0.905 | `#35373C`–`#25282C` | 7.17–8.66:1 | 10.5:1 | PASS (4.5:1) |
| 440 | Credit row, f=0.923–0.955 | imprint @0.62, normal | 0.839–0.905 | `#35373C`–`#25282C` | 5.18–6.04:1 | 6.96–6.98:1 | PASS (4.5:1) |

Worst-grey note: for the amber kicker the white-photo ratio is *not* the worst
case — a mid-grey photo matches amber's luminance and drops the ratio to
**≈1.01:1** (H=300, no scrim; H=440, α=0.271). The kicker fails at every height.

### 1e. `VideoFallbackCover` — `app/src/main/java/com/example/ui/components/VideoLearningPlayer.kt`

Gradient: black 0.06 @0, transparent @0.35, black 0.86 @1.0 (no layer alpha).
Box 232dp; column padding 18dp, gap 4dp; kicker `labelSmall` accent, title
`DsArticleTitle` white 24sp Bold (≤2 lines).

| Text | Scrim α | BG white | Ratio white | Ratio black | Verdict |
|---|---|---|---|---|---|
| Kicker accent `#E8A33D`, top, f=0.491, normal | 0.187 | `#CFCFCF` | **1.39:1** | 9.74:1 | **FAIL (4.5:1)** |
| Kicker accent, bottom, f=0.560, normal | 0.278 | `#B8B8B8` | **1.09:1** | 9.74:1 | **FAIL (4.5:1)** |
| Title white, top line, f=0.578, large | 0.301 | `#B2B2B2` | **2.12:1** | 21.00:1 | **FAIL (3:1)** |
| Title white, bottom line, f=0.922, large | 0.757 | `#3E3E3E` | 10.72:1 | 21.00:1 | PASS (3:1) |

Worst-grey for the kicker: ≈**1.00:1** at photo grey 0.85.
No-photo variant (dark `linearGradient(#17191E → #29231B)` instead of a photo):
all four rows PASS (kicker 7.80–8.08:1, title 17.57–19.95:1 against the lighter
end `#29231B`). The decorative "VIDEO" watermark (`displayLarge`, accent @0.28)
is decorative text and is excluded from the verdicts.

### 1f. `VideoPosterFrame` — `VideoLearningPlayer.kt`

Gradient: black 0.20 @0, transparent @0.55, black 0.80 @1.0 (no layer alpha).
Frame 240dp (520dp fullscreen — stronger scrim there, so 240dp is the binding
case). Column padding 14dp, gap 2dp. Poster fades out over 280ms once playback
starts (`posterAlpha`); ratios below are the steady state at alpha 1.

| Text | Scrim α | BG white | Ratio white | Ratio black | Verdict (4.5:1) |
|---|---|---|---|---|---|
| "THEMENBILD" accent `#E8A33D`, top, f=0.817, labelSmall normal | 0.474 | `#868686` | **1.69:1** | 9.74:1 | **FAIL** |
| "THEMENBILD" accent, bottom, f=0.875, normal | 0.578 | `#6C6C6C` | **2.45:1** | 9.74:1 | **FAIL** |
| Credit white @0.78, top, f=0.883, labelSmall normal | 0.593 | `#686868` | **4.14:1** | 12.41:1 | **FAIL** |
| Credit white @0.78, bottom, f=0.942, normal | 0.696 | `#4D4D4D` | 5.89:1 | 12.41:1 | **PASS** |

Minimum black-scrim alpha for the 0.78-white credit at 4.5:1 over a white photo:
**0.618** (current 0.593 at the credit's top edge).

### 1g. `SceneStageBackdrop` + `StageBackdrop` — session stages (bound, not per-element)

`ui/ds/SceneStage.kt`: `#0E1116` 0.55 @0 → 0.72 @0.45 → 0.97 @1.0 over full-screen
key art. `ui/ds/FocusImmersion.kt` `StageBackdrop`: blur path 0.55 → 0.86,
no-blur path 0.82 → opaque, over blurred backdrop art. Most session text sits on
opaque cards/surfaces (not directly on the art) and the top bar sits on
`imprintStageSurface @0.92`; this table is therefore a **bound for any bare text
directly over the backdrop**, at each scrim strength, over a white photo.
(Black photo: textPrimary 17.24:1, textSecondary 7.61:1 at α=0.55 — always PASS.)

| Scrim α | textPrimary `#ECEFF3` (4.5:1) | imprintText `#F5F2EA` (4.5:1) | textSecondary `#9BA1A5` (4.5:1) | accent `#E8A33D` (4.5:1) |
|---|---|---|---|---|
| 0.55 (top) | 3.62:1 **FAIL** | 3.73:1 **FAIL** | 1.60:1 **FAIL** | 1.94:1 **FAIL** |
| 0.72 (mid) | 6.62:1 PASS | 6.83:1 PASS | 2.92:1 **FAIL** | 3.54:1 **FAIL** |
| 0.86 (blur-path bottom) | 11.10:1 PASS | 11.44:1 PASS | 4.90:1 PASS | 5.94:1 PASS |
| 0.97 (bottom) | 15.40:1 PASS | 15.88:1 PASS | 6.80:1 PASS | 8.24:1 PASS |
| 1.00 (opaque) | 16.40:1 PASS | 16.90:1 PASS | 7.24:1 PASS | 8.77:1 PASS |

Consequence: bare `textPrimary`/`imprintText` body text is only AA-safe where the
scrim is ≥≈0.61–0.62; bare `textSecondary` needs ≥0.836 and bare amber accent
≥0.784. Any bare secondary/accent label in the top half of a session stage fails
on a bright artwork. Which session elements are actually bare over the backdrop
was not enumerated element-by-element (see §5).

### 1h. `FullBleedSceneView` (story dialogue) — `app/src/main/java/com/example/ui/screens/StorySceneView.kt`

Gradient: transparent @0 → transparent @0.45 → `canvasBg #0E1116` 0.92 @1.0 over
the scene image (or `cardSurface` when there is no image). Dialogue column is
bottom-anchored with 72dp bottom padding; the **top line's fraction depends on
line count and screen height, so it cannot be fixed from code** — the table gives
the ratio at each fraction instead. Hint row at bottom 12dp.
Dialogue: `TappableStoryText`, `titleLarge` 18sp Bold, `textPrimary #ECEFF3`
(large, 3:1); karaoke-active words switch to accent `#E8A33D` (large, 3:1).
Speaker name: `labelMedium` Bold, one of six pool colours (normal, 4.5:1).
Hint: `labelMedium`, `textSecondary #9BA1A5` (normal, 4.5:1).

| Fraction f / scrim α | Dialogue textPrimary (3:1) | Karaoke accent (3:1) | Hint textSecondary (4.5:1) | Speaker names, all 6 (4.5:1) |
|---|---|---|---|---|
| f=1.00, α=0.920 | 13.49:1 PASS | 7.21:1 PASS | 5.95:1 PASS | 7.03–8.38:1 PASS |
| f=0.80, α=0.585 | 4.08:1 PASS | 2.18:1 **FAIL** | 1.80:1 **FAIL** | 2.13–2.54:1 **FAIL** |
| f=0.60, α=0.251 | 1.52:1 **FAIL** | 1.23:1 **FAIL** | 1.49:1 **FAIL** | 1.06–1.26:1 **FAIL** |
| f=0.45, α=0.000 | 1.15:1 **FAIL** | 2.16:1 **FAIL** | 2.61:1 **FAIL** | 1.86–2.21:1 **FAIL** |

Speaker-name pool (all fail above f≈0.8 on a bright image, pass at the bottom):
amber `#E8A33D`, blue `#7FB8C9`, lilac `#C9A0DC`, tan `#E0B084`, sage `#9BC9A8`,
rose `#D9A0A0`. Inactive (not-yet-active) dialogue lines render at 0.4 alpha:
at the bottom of the screen that is 3.37:1 vs the 3:1 large-text threshold — a
pass, but only just, and only at the bottom; it is deliberate dimming of
not-yet-spoken lines, recorded here as a judgement call, not a hard fail.
The pause overlay (`SessionPlayerScreen.kt`: `canvasBg @0.94` over the beat)
has its text inside an opaque `DsCard`, so it is not a photo composite.

### 1i. Checked, no photo composite (no computation needed)

| Surface | Why no text-over-photo computation applies |
|---|---|
| `DsPhotoThumb` (`DomainHeroes.kt`) | No scrim, no text over the photo; the credit sits *below* the image (`onPhoto = false`, `textSecondary` on card surface — covered by `ThemeContrastTest`). |
| Roadmap stage header (`RoadmapPathScreen.kt` `StageHeaderCard`) | The 120dp image strip sits *above* the title text; credit is `onPhoto = false`. No text over the photo. Roadmap nodes are circular images/icons with no text over them (locked state adds a `canvasBg @0.55` veil with no text on it). |
| `GlowHero` (`ui/components/GlowHero.kt`) | Title/subtitle sit *below* the image box on `canvasBg`; the `heroTintTop/Bottom` gradient (0x30 / 0xEC `0E1116`) is over the drawable only. No text over it. |
| `DsHeroCard` top-art band (`ui/ds/DesignSystem.kt`) | 120dp art band (optionally duotone-graded via `duotoneMatrix(anchorKey)`) with **no text over it**; text is in the column below. The duotone is therefore not a contrast factor. |
| `TopicImageWithCredit` (`ui/components/TopicImage.kt`) | Image only; credit line below it (`textSecondary` on card surface). No scrim, no text over the photo. |
| `TypographicCover` (`ExploreScreen.kt`) | No photo: `textPrimary @0.92`, 30sp (large, 3:1) over a dark `linearGradient(elevatedSurface #262A2E → accent @0.16)` — computed 10.83:1 vs `#262A2E` and 12.57:1 vs `#1A1D20`: **PASS**. |
| `HeroStartAction` + `DomainHeroBand` badge | Opaque `primaryAccent` pills; ink `onPrimaryAccent #0E1116` — covered by `ThemeContrastTest` (`inkOnFilledButtonsPassesAa`). |
| Heute queue nodes, session cards, top bar | Text on opaque `cardSurface` / `elevatedSurface` / `imprintStageSurface @0.92` — covered by the `ThemeContrastTest` token set, not by this pass. |

## 2. Dated-correction blockquote for `docs/qa/theme-accessibility-audit.md`

Add after the existing "Last status (27 Nov 2026)" blockquote, following that file's
dated-correction pattern:

> **Correction (28 Nov 2026):** a computed WCAG 2.1 pass on the photo-hero/scrim
> composites now exists (see `docs/qa/contrast-pass-photo-hero-scrim-2026-11-28.md` (this record);
> script reproduced there). Method: each scrim gradient was composited in sRGB
> channel space over a worst-case pure-white and pure-black photo pixel, translucent
> text composited over that, then the WCAG 2.1 relative-luminance ratio — the same
> luminance math as `ThemeContrastTest`, extended with src-over. Text sizes are from
> `ui/theme/Type.kt`; large text is 18sp Bold / 24sp Bold (3:1), 13sp Bold and
> 14sp SemiBold are normal text (4.5:1).
>
> Result: the bottom line of every hero title passes, but the top line(s) of
> multi-line titles and every amber kicker **fail on a bright photo**, because all
> four hero gradients are transparent through the middle of the band and only reach
> full strength at the very bottom, while the text block extends up into the
> transparent zone. Worst cases (white photo): `DomainHeroBand` 3-line title top
> line 1.00:1 (H=190, no scrim at all there) and 1.14:1 (H=210); H=264 with start
> action even its bottom title line is 2.38:1; 1-line title 2.97:1 (marginal).
> `ArticleOpeningStage` kicker 2.16:1 (H=300) and 1.02–1.17:1 (H=440; a mid-grey
> photo is worse than white for amber, ≈1.01:1), title top line 1.06:1 (H=300)
> and 2.19:1 (H=440); credit row at 0.62 alpha 4.24:1 at H=300 (top edge).
> `VideoFallbackCover` kicker 1.09–1.39:1, title top line 2.12:1.
> `VideoPosterFrame` "THEMENBILD" 1.69–2.45:1, credit 4.14:1 at its top edge.
> `ImageCredit` chip (black @0.45) 3.10:1 on a bright photo. `DsTopicInterestCard`
> label top 3.76:1. Session-stage backdrops (`SceneStageBackdrop` /
> `StageBackdrop`): bare text is AA-safe only where the `#0E1116` scrim is
> ≥≈0.62 for primary text, ≥0.84 for secondary text, ≥0.78 for amber — the top
> of the stage (α=0.55) fails for all four tokens. Story dialogue
> (`FullBleedSceneView`): passes only near the bottom (α=0.92); at f=0.80 the
> karaoke accent, hint and all six speaker-name colours already fail.
>
> These are worst-case bounds, not screenshots of failing screens: every row
> passes on a dark photo, and the shipped photographs' actual brightness was not
> measurable from code (drawables are binary resources). What remains open: (1)
> measure the real brightness behind the text zone for each of the 8 domain
> heroes, the topic-card photos and the story-scene images, or screenshot each
> hero with a long title on a device; (2) fix the scrims (candidate: raise the
> gradient so it reaches ≥0.42 black scrim where white large titles sit and
> ≥0.73–0.78 where amber kickers sit, or move kickers onto opaque pills —
> recorded as a recommendation in `contrast-pass.md`, no code changed here);
> (3) enumerate bare text directly over the session-stage backdrop
> element-by-element. `ThemeContrastTest` itself is unaffected: it still covers
> the Focus Stage token set on solid surfaces only.

## 3. Reproducible script

Saved as used (run with `python3 contrast.py`; the extra worst-grey scan and the
minimum-alpha numbers in §1/§2 were produced by the same helpers — see the
`need_alpha` / worst-grey scan in the follow-up commands, which reuse
`hex_rgb` / `over` / `ratio` from this file):

```python
#!/usr/bin/env python3
"""Computed WCAG 2.1 contrast for photo-hero / scrim composites.

Repo: Andrew10n1/german-c1-mastery @ a7e9c745 (main, 28 Nov 2026).
Method (matches ThemeContrastTest's luminance math, extended with src-over):
  - All colours are sRGB hex taken verbatim from the repo files named per row.
  - A scrim of colour C at alpha a over a photo pixel P composites in sRGB
    channel space: comp = a*C + (1-a)*P  (Android/Compose src-over).
  - A vertical gradient's alpha at fraction f is piecewise-linear between its
    stops (Compose Brush.verticalGradient interpolates stops linearly).
  - Translucent text at alpha t over the composite: fg = t*fg + (1-t)*comp.
  - Relative luminance and contrast ratio use the WCAG 2.1 sRGB formula,
    exactly as ThemeContrastTest.channel()/luminance()/ratio() do.
  - Worst case photo pixel: pure white (1,1,1) and pure black (0,0,0).
    White is the binding case for light text; black is shown for completeness.
  - Text size classes from app/.../ui/theme/Type.kt: labelSmall 10.5sp,
    labelMedium 11.5sp, labelLarge 13sp Bold, titleLarge 18sp Bold,
    DsArticleTitle 24sp Bold. WCAG large text = >=18pt, or >=14pt Bold.
    13sp Bold and 14sp SemiBold are therefore NORMAL text (4.5:1);
    18sp Bold and 24sp Bold are LARGE text (3:1).
"""

def hex_rgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4))

def over(fg, a, bg):
    """src-over fg (rgb tuple) at alpha a onto bg; returns rgb tuple."""
    return tuple(a * f + (1 - a) * b for f, b in zip(fg, bg))

def grad_alpha(stops, f):
    """Piecewise-linear alpha at fraction f. stops = [(frac, alpha), ...]."""
    if f <= stops[0][0]:
        return stops[0][1]
    for (f0, a0), (f1, a1) in zip(stops, stops[1:]):
        if f <= f1:
            t = (f - f0) / (f1 - f0) if f1 > f0 else 0.0
            return a0 + t * (a1 - a0)
    return stops[-1][1]

def channel(c):
    return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4

def luminance(rgb):
    r, g, b = rgb
    return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)

def ratio(fg_rgb, bg_rgb):
    a, b = luminance(fg_rgb), luminance(bg_rgb)
    return (max(a, b) + 0.05) / (min(a, b) + 0.05)

WHITE = (1.0, 1.0, 1.0)
BLACK = (0.0, 0.0, 0.0)
CANVAS = hex_rgb('#0E1116')   # palette.canvasBg
TEXT_PRIMARY = hex_rgb('#ECEFF3')
IMPRINT_TEXT = hex_rgb('#F5F2EA')
TEXT_SECONDARY = hex_rgb('#9BA1A5')
ACCENT = hex_rgb('#E8A33D')   # palette.primaryAccent

def show(label, fg_hex, fg_alpha, scrim_hex, scrim_alpha, threshold):
    """One combination, worst-case white and black photo."""
    fg = hex_rgb(fg_hex)
    scrim = hex_rgb(scrim_hex)
    for name, photo in (('white', WHITE), ('black', BLACK)):
        comp = over(scrim, scrim_alpha, photo)
        eff_fg = over(fg, fg_alpha, comp) if fg_alpha < 1.0 else fg
        r = ratio(eff_fg, comp)
        print(f"{label} | photo={name:5s} scrim_a={scrim_alpha:.3f} "
              f"bg=#{''.join(f'{round(c*255):02X}' for c in comp)} "
              f"ratio={r:5.2f}:1 vs {threshold}:1 -> "
              f"{'PASS' if r >= threshold else 'FAIL'}")

def need_alpha(fg_hex, scrim_hex, threshold, photo=WHITE, fg_alpha=1.0):
    """Minimum scrim alpha for fg to reach threshold over `photo` (bisection)."""
    fg, scrim = hex_rgb(fg_hex), hex_rgb(scrim_hex)
    lo, hi = 0.0, 1.0
    for _ in range(60):
        mid = (lo + hi) / 2
        comp = over(scrim, mid, photo)
        eff = over(fg, fg_alpha, comp) if fg_alpha < 1.0 else fg
        if ratio(eff, comp) >= threshold:
            hi = mid
        else:
            lo = mid
    return hi
```

(The per-surface calls that print §§1a–1h are the `show(...)` invocations with the
fractions documented in the table rows above — e.g. `DomainHeroBand` stops
`[(0, 0.38), (0.3, 0.0), (0.45, 0.0), (1.0, 0.82)]` × layer alpha 0.9, title
fractions `(H-16-90)/H` / `(H-16)/H`, etc. The worst-grey scan loops the photo
grey 0.00–1.00 in steps of 0.01 through the same `over`/`ratio` helpers.)

## 4. Candidate fixes (recommendations only — no code changed)

All are token/gradient changes; each needs a design decision, not just an alpha bump:

1. **Raise the hero gradients so the scrim is strong where the text actually sits.**
   Minimum black-scrim alpha over a white photo: white large title (3:1) **0.416**;
   white normal text (4.5:1) **0.535**; amber kicker (4.5:1) **0.732** vs black,
   **0.784** vs `canvasBg`; imprint title (3:1) vs `canvasBg` **0.482**; credit
   row at 0.62 text alpha (4.5:1) vs `canvasBg` **0.786**. Concretely: move the
   transparent stop up (e.g. `DomainHeroBand`'s 0.45 → ≈0.15–0.20, and likewise
   `ArticleOpeningStage`'s 0.52 and `VideoFallbackCover`'s 0.35), or add a
   uniform base scrim under the text zone. The amber kickers are the hardest
   constraint — if the gradient cannot reach ~0.75 where kickers sit, put the
   kicker on an opaque pill instead.
2. **`ImageCredit` chip:** black alpha 0.45 → **≥0.562** for 4.5:1 on a bright photo.
3. **`DsTopicInterestCard`:** steepen the gradient (or add a base) so the scrim
   is ≥0.535 at the label's top edge (currently 0.484 there).
4. **`VideoPosterFrame` credit:** needs black scrim ≥0.618 at the credit's top
   edge (currently 0.593); the "THEMENBILD" amber label needs the same treatment
   as the other kickers (≥0.73).
5. **Session stages:** keep bare secondary/accent text out of the top half of
   the backdrop, or raise the top scrim stop from 0.55 (bare secondary needs
   0.836, bare amber 0.784, bare primary 0.614).
6. **Story dialogue:** the dialogue block climbs as lines are added; either
   start the scrim ramp higher (transparent only above f≈0.45 is not enough —
   the top line of a long dialogue can sit above f=0.8) or cap the visible
   lines / put the speaker name on a chip. The 0.4-alpha inactive lines are a
   judgement call (3.37:1 at the bottom, deliberate dimming).

## 5. What could not be verified (open items + exact step to settle each)

1. **Actual brightness of the shipped photographs behind each text zone.**
   The 8 domain heroes (`img_reader_hero_*` in `drawable-nodpi`), the 8+ topic
   photos (`topic_*`), the story-scene images (remote URLs) and publisher
   photos (remote URLs) are binary/remote pixels — `get_file_contents` is
   text-only, so no pixel values could be read from the repo, and the code
   defines no duotone/grading for them except `DsHeroCard`'s art band (no text
   over it). The FAILs above are therefore worst-case bounds: a dark photo
   passes, a bright one fails.
   *Step:* on the user's phone, open Heute, Explore (featured + list), the
   article reader (one publisher photo + one app-hero fallback), a video
   poster, a topic-interest card row and a story scene with the longest
   dialogue; screenshot each with a 2–3-line title; check the top title line
   and the amber kicker by eye, or sample the photo pixel under the text in
   the screenshot. Alternatively decode the 8 `drawable-nodpi` heroes and
   measure mean luminance in the bottom text band per hero.
2. **Top line position of story dialogue** (`FullBleedSceneView`): depends on
   line count and screen height, not fixed in code.
   *Step:* on the phone, open the story scene with the most dialogue lines
   and check the topmost line and its speaker name against the image.
3. **Bare text directly over the session-stage backdrop, element by element**
   (`VisualSessionBeat.kt`, 2547 lines): this pass computed the scrim bound
   (§1g); most session text sits on opaque cards, but no per-element inventory
   of bare text over the backdrop was made.
   *Step:* on the phone, scroll a full session beat (including the top bar
   area) and note any bare secondary/accent label over bright artwork; or a
   follow-up read of `VisualSessionBeat.kt` tagging each bare `Text` with its
   backdrop fraction.
4. **Reader text-size scaling:** `ArticleOpeningStage` scales the title by the
   user's persisted `textScale`; all computations used scale 1.0. Larger
   scales push the top line higher into weaker scrim.
   *Step:* on the phone, set the reader text size to maximum and re-check the
   article hero top line.
5. **Font scaling / display size:** all line-count and fraction arithmetic
   assumes default font/display scaling; user scaling changes title line
   counts and therefore which fraction the top line sits at.
   *Step:* repeat step 1 with the phone's font size at maximum.
6. **Video poster fade transient:** `VideoPosterFrame` fades out over 280ms
   once playback starts; ratios are the steady state at alpha 1. Contrast
   during the crossfade was not computed (the text fades with the poster).
   *Step:* visual check during video start; no action unless the fade is
   perceived as unreadable.
7. **`ThemeContrastTest` scope is unchanged** — it still covers only the Focus
   Stage token set on solid surfaces. This pass does not add test coverage;
   turning §1 into a test (e.g. a `HeroContrastTest` asserting the §4
   minimum alphas) is a follow-up code task, not done here.

## Sources (all read live from `main` @ `a7e9c745` via GitHub MCP `get_file_contents` / repo-scoped `search_code`)

- `docs/qa/theme-accessibility-audit.md` (SHA `d8cecb17`)
- `app/src/test/java/com/example/ui/theme/ThemeContrastTest.kt` (SHA `d1cfab4b`)
- `app/src/main/java/com/example/ui/theme/Color.kt` (SHA `a85292de`) — all token hex
- `app/src/main/java/com/example/ui/theme/Type.kt` — all text sizes
- `app/src/main/java/com/example/ui/theme/Theme.kt` — `heroTintTop/Bottom` use
- `app/src/main/java/com/example/ui/components/DomainHeroes.kt` — `DomainHeroBand`, `DsPhotoThumb`, `ImageCredit`
- `app/src/main/java/com/example/ui/components/DsTopicInterestCard.kt`
- `app/src/main/java/com/example/ui/components/GlowHero.kt`
- `app/src/main/java/com/example/ui/components/TopicImage.kt`
- `app/src/main/java/com/example/ui/components/VideoLearningPlayer.kt` — `VideoFallbackCover`, `VideoPosterFrame`, `VideoStage`
- `app/src/main/java/com/example/ui/screens/TodayJourney.kt` — Heute cover (`TodayPathHero`, `HeroStartAction`)
- `app/src/main/java/com/example/ui/screens/ArticleReader.kt` — `ArticleOpeningStage`
- `app/src/main/java/com/example/ui/screens/ExploreScreen.kt` — `DomainHeroBand` call sites, `TypographicCover`
- `app/src/main/java/com/example/ui/screens/RoadmapPathScreen.kt` — `StageHeaderCard`
- `app/src/main/java/com/example/ui/screens/StorySceneView.kt` — `FullBleedSceneView`, `TappableStoryText`, speaker pool
- `app/src/main/java/com/example/ui/screens/SessionPlayerScreen.kt` — pause scrim
- `app/src/main/java/com/example/ui/screens/VisualSessionBeat.kt` — `SceneStageBackdrop` use (grep + top-bar/empty-card sections)
- `app/src/main/java/com/example/ui/ds/SceneStage.kt`, `app/src/main/java/com/example/ui/ds/FocusImmersion.kt`, `app/src/main/java/com/example/ui/ds/DesignSystem.kt` (`DsSpace`, `accentFor`, `DsHeroCard`, `DsPill`)
- No HTTP 429 was hit; all reads succeeded. No GitHub writes were made.

> **Correction (28 Nov 2026):** the hero/poster scrims are fixed. `DomainHeroBand`
> gradient is now black 0.38 @0, 0.48 @0.15, 0.58 @0.45, 0.88 @1.0 (layer alpha
> 0.9 retained) — effective scrim ≥0.52 across the title zone, worst row
> (H=264 with start action, top line) 4.51:1 vs 3:1; the 1-line title that was
> marginal at 2.97:1 is now 7.65:1. `ImageCredit` chip black alpha 0.45 → 0.60
> (5.16:1 vs 4.5:1). `DsTopicInterestCard` gradient end 0.65 → 0.78, label top
> 5.33:1 vs 4.5:1. `ArticleOpeningStage` gradient is now `canvasBg` 0.55 @0,
> 0.55 @0.30, 0.70 @0.55, opaque @1.0, and the amber kicker moved onto an
> opaque `primaryAccent` pill (ink `onPrimaryAccent`, 8.77:1, same pattern as
> the `DomainHeroBand` badge) — title top lines 6.02:1 (H=300) and 8.70:1
> (H=440) vs 3:1, credit row top 6.27:1 vs 4.5:1 at H=300. `VideoFallbackCover`
> gradient is now black 0.06 @0, 0.30 @0.25, 0.55 @0.50, 0.90 @1.0 with its
> "VIDEO · BEIM ANBIETER" kicker on the same opaque pill (8.77:1); title top
> 5.21:1 vs 3:1. `VideoPosterFrame` gradient is now black 0.20 @0, 0.30 @0.40,
> 0.75 @0.70, 0.88 @1.0 — "THEMENBILD" 5.87:1 and credit top 9.16:1 vs 4.5:1
> (fullscreen 520dp: 6.84:1 / 9.89:1). All ratios recomputed with the §3 script
> method (worst-case white + black photo, worst-grey scan for amber); every
> previously failing row in §§1a–1f now passes, including at reader `textScale`
> 1.6 (article title top 4.10:1 at H=300). Rule going forward: amber kickers
> over photos are either in the bottom scrim zone (f ≥ ~0.8, gradient ≥0.80)
> or on an opaque pill, never bare amber on a photo above the bottom zone.
> Still open: session-stage backdrops (`SceneStageBackdrop` / `StageBackdrop`)
> and story dialogue (`FullBleedSceneView`) — see the dated note below; and
> the real-photo brightness check on device (§5 of the original pass), which
> no computation can replace.
>
> **Dated note (28 Nov 2026) — session stages / story dialogue left open
> deliberately:** no scrim change was made to `SceneStageBackdrop`,
> `StageBackdrop` or `FullBleedSceneView` in this fix, because no minimal
> gradient change closes their rows. Checked and rejected: raising the
> `SceneStageBackdrop` top stop 0.55 → 0.62 makes bare `textPrimary` /
> `imprintText` pass at the top (4.60:1 / 4.74:1) but bare `textSecondary`
> (2.03:1) and bare amber (2.46:1) still fail there — and at f=0.45 secondary
> (2.92:1) and amber (3.54:1) still fail too — while whether any bare
> secondary/amber text even exists in the top half was never enumerated
> element-by-element (`VisualSessionBeat.kt` inventory still open). Closing
> it for all four tokens would need a top scrim of ~0.84, which darkens the
> key art across the whole stage — a design decision, not a safe tweak.
> Likewise a raised `FullBleedSceneView` ramp (transparent to f=0.30,
> `canvasBg` 0.60 @0.60, 0.92 @1.0) fixes dialogue (7.69:1) and karaoke
> (4.11:1) at f=0.80 but 4 of 6 speaker-name colours still fail there (worst
> 4.01:1 vs 4.5:1; needs α ≥ ~0.74–0.79 per colour) and at f=0.60 (long
> dialogue) karaoke (2.29:1) and all six speaker colours (worst 2.24:1)
> still fail — the top line climbs with line count, so no fixed gradient
> can guarantee it. Real fixes need a design decision: cap the visible
> lines, put speaker names on chips, or put the dialogue on an opaque
> panel. `ThemeContrastTest` scope is unchanged (solid surfaces only);
> turning §1 into a `HeroContrastTest` asserting the §4 minima is still a
> follow-up code task.
