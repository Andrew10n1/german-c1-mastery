# Theme accessibility audit (§28.6)


## Update — 29 Nov 2026 (docs sweep W8, HEAD `373cb4f5`)

- **Header status is stale.** "Last status (27 Nov 2026)" is the last *verified* status at that date; it is not the current state. What has changed since is recorded below; nothing below is device-verified.
- **SUPERSEDED 29 Nov 2026 — Zinnober `#D64B45` in the Color blindness section:** the token changed to `#F0705F` at `886659c3` (28 Nov 2026, warmer mid-tone, better legibility at small sizes). The `#D64B45` value is kept in the body as the pre-change record.
- **Reduced motion: REMOVED 2 Dec 2026 (Berlin), Instinct, on the owner's directive — the feature, setting, `LocalReducedMotion` and all code paths/tests are deleted; full motion always.** Historical note: the mechanism had been unified, not per-screen: `LocalReducedMotion.current` (`e4723771`, 29 Nov) replaces the one-off `rememberEditorialMotionEnabled()` in `RoadmapPathScreen`; NavHost transitions route through `reducedDuration(LocalReducedMotion.current, N)` (`04ecf9d9`, 12 hardcoded tweens); lane E gated `DsProgressRing`/`DsLinearProgress` (`32806e00`), the Theme accent-swap cross-fade (`3509ffb`, 23 call sites) and press/menu/dock motion (`f6780711`); `DsStateView` gained SUCCESS + ACHIEVEMENT kinds (`d41435a1`). What is still missing is an app-level reduced-motion *preference* (removed by owner decision 26 Nov) — the mechanism exists, the setting does not.
- **Scrims.** The §15/§16 contrast note's scrim fixes landed (`22b1e3c4` hero scrim, `4a6da119` `Stage` caption scrims, `6d5ccb65` image-legibility pass) and the post-fix recomputation (worst case `DomainHeroBand` 4.51:1) is recorded in `docs/qa/contrast-pass-photo-hero-scrim-2026-11-28.md` (af0ecd5a). The scrim-failure rows in this audit are therefore superseded *as code state* by those commits; they are not device-verified.
- **NOT verified:** no device measurement (TalkBack, font scaling, touch targets), no photo-brightness re-measurement, no CI, no compile, no test run in this pass.

> **Last status (27 Nov 2026):** no palette or accent colour has changed since this audit; the
> contrast findings below still apply. New UI since the audit (photo heroes with scrim overlays,
> amber badges on photography) got contrast fixes in the committed batch — credit-chip contrast
> on bright photos and no doubled "Bild: Foto:" prefix — and the visual/UX mission added scrims as
> the default behind cover headlines, but no fresh WCAG pass has been run on those composites. A
> computed contrast check now exists in the pipeline: `ThemeContrastTest`
> (`app/src/test/java/com/example/ui/theme/ThemeContrastTest.kt`, 27 Nov 2026 evening) computes WCAG
> 2.1 ratios for the Focus Stage token set — body text on every base surface, accents/status
> colours, ink on filled buttons — at 4.5:1, failing the build below AA (tightest pair:
> textSecondary on elevatedSurface, 5.53:1). It does **not** cover the new photo-hero/scrim
> composites, so the "no fresh WCAG pass on those composites" part above still stands. See
> `docs/qa/audits/product-visual-ux-audit.md`, Implementation status — 27 Nov 2026 (evening), item
> 10.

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

> **Correction (28 Nov 2026, typography + accent — de facto decisions recorded, not changed):** the code has already decided the type and accent the spec names differently, and audit §7 Q9 ("keep Spectral/platform-sans substitution, or switch to the spec's Literata/Manrope/Inter?") has no recorded owner answer. What ships on `main` @ `d579e15f`, verified in `app/src/main/java/com/example/ui/theme/Type.kt` (blob `1b236b3a`) and `Color.kt` (blob `a85292de`): serif **Spectral** (`SpectralReadingFamily`, 400/500/600; Bold resolves to SemiBold; owner picked Spectral over Playfair Display and Lora in the 22 Nov render comparison); sans **Plus Jakarta Sans** (body/labels) and **Space Grotesk** (display family; the M3 `Typography` object uses Spectral for display/headline/title and Jakarta for body/labels); monospace **JetBrains Mono** (timers/metrics only). The audit's shorthand "platform sans" is stale: neither bundled sans is a platform sans, and neither is Manrope/Inter. Accent is amber **`#E8A33D`** (`primaryAccent`, "Stage amber — the single signal color"), not the spec's acid lime `#D5FF55` (MASTER-SPEC §27.2, §47.2). The uploaded design reference's warm gold matches the app's amber, not the spec's lime. No font or accent changes are made here: Q9 remains the owner's to ratify (keep Spectral/Jakarta/Grotesk + amber) or change (switch to Literata/Manrope/Inter + lime). Note the Contrast table below still lists the spec-era lime `#D5FF55` rows: those describe the spec palette, not the shipped code.

> **Correction (28 Nov 2026, Zinnober accent — design decision needed):** the
> Contrast table below and the Conclusion ("All text/UI contrast passes AA; no
> change required for contrast") describe the default (lime) style only. A
> recomputation for the four `AccentStyle` themes finds **Zinnober fails
> WCAG**: pill ink 4.24:1, accent-as-text 4.46:1 on canvas / 3.99:1 on card.
> No ink colour passes on `#D64B45`, so no one-line token fix exists;
> DEFAULT/Lagune/Safran pass. The accent must be changed, the ink system
> reworked, or Zinnober's use restricted — an owner/design decision, not a
> code fix to guess here. Post-fix recomputation for the default style (28 Nov,
> `af0ecd5a`): all 26 rows pass, worst DomainHeroBand 4.51:1 vs 3:1.

> **Correction (28 Nov 2026, completion run — Zinnober fixed, accessibility items closed in code):** Zinnober was revised `#D64B45` → `#F0705F` (`886659c3`, `AccentStyle.kt`), a lighter vermilion in the same hue family, keeping the unchanged `contentColorOnAccent()` ink system. Recomputed with the `ThemeContrastTest` luminance math (Python, same method): pill ink (dark `#090B0F`) 6.74:1, accent-as-text 6.47:1 canvas / 5.79:1 card / 4.95:1 elevated, tinted DsPill 4.76:1 — all ≥ 4.5:1, and all four accents now pass every checked pairing (tightest: Zinnober tinted DsPill 4.76:1). The fix is pinned by the new test `everyAccentStylePassesAaAsTextAndPillInk()` in the same commit, so any accent dropping below AA fails the build. The "design decision needed" note above is closed by this fix. Accessibility items from the 28 Nov audit-figure correction, closed in code in `a135d823`: story close button 36dp → 48dp (`StoryPlayerScreen.kt:190`); reduced-motion guarded in `VoiceWaveformVisualizer.kt` (mic phase loop and pulse ring follow `LocalReducedMotion`; bars still follow live `rmsLevel` while listening — data, not decoration); `contentDescription = null` re-verified as 0 genuine gaps (the 7 image nulls are decorative — meaning carried by adjacent text or no alt-text source in the model — each now with a dated comment; the 14 icon nulls were already correct). Session-stage/story-dialogue contrast fixed structurally, not by raising the gradient (`a135d823`): bare text now sits on opaque surfaces — `DsGhostAction` gains an optional opaque `background` (used at 4 session-beat sites), bare texts get opaque `elevatedSurface` pills, the writing field gets opaque container colours, and story dialogue sits on one bottom-anchored opaque `canvasBg` panel with an opaque `cardSurface` speaker chip (recomputed: dialogue textPrimary 16.40:1, hint 7.24:1, speaker name 14.68:1 on the chip). The scrim stops themselves are unchanged. Tokenisation in the same commit: 51 radii, colours where a token exists, 1 of 9 font-size overrides; 67 radii literals remain with no token, and the pillar/grammar-role palettes are intentional fixed semantic scales. What remains open: real-photo brightness behind the text zone for the 8 domain heroes / topic-card photos / story-scene images, or screenshots of each hero with a long title on a device; TalkBack order/labels, touch-target verification and large-font device QA (device pass).
>
> **Correction (28 Nov 2026, audit-figure fixes):** `contentDescription = null`
> is 21× repo-wide, not the 30× the Phase 1 audit claimed (7 image nulls are
> genuine gaps, 14 icon nulls are correct decorative use). The story close
> button is 36dp (`StoryPlayerScreen.kt:181`), below the 48dp target.
> Reduced-motion is unguarded in `VoiceWaveformVisualizer.kt:91,176`.
> The dead `AppShapes` token (12/18/24/30dp) was removed in `5f6bd501`;
> live shapes are `VibeVisualStyle` (8/12/16/22dp).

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
- The app-level reduced-motion preference and its setting were removed on 26 Nov 2026; the remaining reduced-motion mechanism was removed app-wide 2 Dec 2026 (Instinct).
  Shared animations use their standard timings; no in-app motion toggle is available.
- TalkBack order/labels, touch targets, and font-scaling device QA remain open.

## Conclusion
No palette change required for the default style. **28 Nov 2026:** the Zinnober
accent does need a design decision (fails WCAG, no one-line token fix — see the
correction above). **28 Nov 2026 completion run:** the Zinnober decision is now made in code (`886659c3`, `#F0705F`, AA-passing, pinned by test) — the 'does need a design decision' sentence above is superseded for Zinnober. The remaining accessibility work is **functional**
(TalkBack order/labels, touch targets, font scaling) and belongs to §40 device QA,
not a palette revision. Accent colors remain distinguishable and are never the sole
carrier of meaning.

## 28 Nov 2026 — Complete-all-10 run

- **Token system complete** (`674153fe`, 52 files): 8 new `VibeVisualStyle` radius fields (track 2, tiny 3, mini 6, tile 10, chip 14, option 18, card 20, stage 24dp), `DsShape.pill` unifying 99/999dp and percent-50 (52 sites), `DsReadingBodySmall` (14/22) and `DsReadingBodyCompact` (15/24). 194 of 202 `RoundedCornerShape` literals tokenised (the full live count is 202, not the 67 quoted in the last report) and 4 of 13 hard-coded font sizes; the rest are dated one-offs (1/4/5/9/26dp radii, 9 font sizes, draw-scope `CornerRadius` geometry, parameter defaults that cannot read the palette). No existing token was renamed or removed. The "17 literal corner radii, 18 hard-coded colours, 9 ad-hoc font-size overrides remain unfixed" note in the §28 row is superseded for radii/fonts; the hard-coded colour count was not re-derived in this run.
- **Hero variety** (`00d64058`): deterministic rotation over the 8 credited heroes at 6 sites; the rotated photo no longer encodes the domain (stated trade-off in code), and the credit travels with the hero (`DomainHero.credit` is rendered wherever the photo is), so attribution stays correct.
- **Credits** (`47bc4ecc`, `00d64058`): `credits.md` (lowercase) recreated from repo evidence only, all licences UNVERIFIED; in-app reader renders it from the Profile "Bildnachweise" entry. **Update 28 Nov 2026 (pre-device pass): the old uppercase `CREDITS.md` was deleted at `a1a4e36c` (user-approved) — this pending sentence is superseded; lowercase `credits.md` is the live file and the AAPT2 build blocker is cleared.**
- **Zinnober** (unchanged since `886659c3`): `#F0705F`, all four accents pass AA, pinned by test. Nothing new in this run.
- **Still open (functional, device QA):** TalkBack order/labels, touch targets, font scaling — unchanged; no rendered screen was inspected in this run.

## 28 Nov 2026 — Pre-device-pass code work

- **Token one-offs complete** (`68a7d9b3`): live recount at HEAD `a1a4e36c` proved every remaining one-off was already justified in code with a dated comment — no new token was warranted. The 2 missing justification comments were added and the consolidated dated note landed in `docs/visuals/themes-and-visuals.md` (8 radii sites, 9 font sites). The token system is now complete with dated justifications for every literal.
- **Credits** (`a1a4e36c`): the old uppercase `CREDITS.md` was deleted (user-approved); lowercase `credits.md` is the live file. The AAPT2 build blocker is cleared.
- **Identity facts re-read live** (coordinator, HEAD `a1a4e36c`): `Color.kt` (blob `5fadc9d6`) `primaryAccent = 0xFFE8A33D` (amber) confirmed; `Type.kt` (blob `af9c5f2b`) Spectral editorial serif confirmed (owner picked it 22 Nov over Playfair/Lora). No palette change.
- **Still open (functional, device QA):** TalkBack order/labels, touch targets, font scaling — unchanged; no rendered screen was inspected in this run.
