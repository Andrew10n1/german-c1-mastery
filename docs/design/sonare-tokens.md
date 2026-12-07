# Sonare tokens v1

Status: foundation slice A1, 7 Dec 2026. This is the design spec behind
`ui-components/src/main/java/com/example/ui/ds/SonareTokens.kt` and the one place the "reference spec"
cited in code comments now lives. It was derived from the values that already ship (so adopting it
changes no pixels), plus the corrections from the UX audit (section 4 of the audit). Binding rules
come from `CLAUDE.md` and `AGENTS.md`; this file only adds the visual vocabulary.

Principles

1. One accent. Violet carries identity, selection and primary actions. Skills are told apart by icon,
   scene shape and label, never by hue.
2. Gold `#D2A452` is a semantic highlight only: streak, goal reached, mastery chip, level-up. Never a
   theme, never a button, never body text colour.
3. Elevation is tonal. Depth is a lighter surface plus a hairline, not a shadow.
4. Honest labels stay. Nothing in this system changes copy that states provenance (for example
   "modellgeschätzt").
5. Motion is for orientation and reward. At most one ambient loop per screen; every entering element
   animates once.

## 1. Colour (`SonareColor`)

| Token | Value | Use |
|---|---|---|
| `Canvas` | `#080B18` | App background |
| `Top` | `#171238` | Wash at the top of a screen, behind photos and covers only |
| `Surface1` | `#0F1426` | Tiles, rows, cards |
| `Surface2` | `#161C33` | Inputs, secondary buttons, chips, dock |
| `Surface3` | `#1D2440` | Sheets, dialogs, menus |
| `Hairline` | white 8 % | Default 1 dp rule |
| `HairlineStrong` | white 20 % | Rule on controls and inputs |
| `Scrim` | `Canvas` 60 % | Dim behind sheets |
| `ChipOnPhoto` | `Canvas` 88 % | Solid chip over a photo |
| `TextPrimary` | `#F2F4FA` | Titles, body |
| `TextSecondary` | `#B8BDD0` | Supporting text (solid, never alpha white) |
| `TextTertiary` | `#8D94AD` | Captions, metadata. The floor: no text is dimmer |
| `Accent` | `#8B7CF6` | Fill: primary button, active indicator |
| `AccentPressed` | `#7A6BE6` | Pressed fill |
| `OnAccent` | `#0B0F1E` | Ink on an accent fill |
| `AccentText` | `#B4A9FA` | Accent used as text: kicker, link, selected label |
| `AccentWash` | accent 16 % | Selected row or chip fill |
| `Success` / `Error` | `#22C58B` / `#E5446D` | Semantic fills; always with icon and word |
| `SuccessText` / `ErrorText` | `#5FE0B0` / `#FF8FAA` | Semantic text |
| `Gold` | `#D2A452` | Highlight only (see principle 2) |

### Contrast (WCAG 2.1, computed; asserted in `ThemeContrastTest`)

| Foreground | Canvas | Surface1 | Surface2 | Surface3 |
|---|---|---|---|---|
| `TextPrimary` | 17.8 | 16.6 | 15.3 | 13.9 |
| `TextSecondary` | 10.5 | 9.8 | 9.0 | 8.1 |
| `TextTertiary` | 6.5 | 6.1 | 5.6 | 5.1 |
| `AccentText` | 9.3 | 8.7 | 8.0 | 7.3 |
| `SuccessText` | 11.9 | 11.1 | 10.2 | 9.3 |
| `ErrorText` | 9.1 | 8.5 | 7.8 | 7.1 |
| `Gold` | 8.6 | 8.0 | 7.4 | 6.7 |
| `Accent` (fill, non-text, 3:1 bar) | 5.9 | 5.5 | 5.1 | 4.6 |

`OnAccent` on `Accent` is 5.7, on `AccentPressed` 4.6. The unit test fails if an edit drops any text
pair below 4.5:1 or the accent fill below 3:1. Contrast over photos cannot be computed from tokens;
use `EditorialHeroCover`'s scrim, and check on a device.

## 2. Type (`SonareType`)

| Role | Face | Size / line |
|---|---|---|
| `title1` / `title2` / `title3` | Instrument Serif, Regular only | 34/38, 26/30, 22/28 |
| `readingLg` / `Md` / `Sm` | Spectral, automatic German hyphenation | 19/30, 17/27, 15/23 |
| `uiHeading` | Inter SemiBold | 17/24 |
| `uiBody` | Inter Regular | 16/24 |
| `uiLabel` | Inter SemiBold | 14/20 |
| `kicker` | Inter SemiBold, uppercase, +0.8 sp (callers upper-case the string) | 12/16 |
| `caption` | Inter Regular | 12/16 (never smaller) |

Never apply a bold weight to Instrument Serif: the family ships Regular and Italic only. Bodoni
italic (`daylightHero`) is reserved for the Heute cover and Welcome.

## 3. Space, radius, size, elevation

- Grid 4 dp: `SonareSpace.xs..huge` = 4, 8, 12, 16, 20, 24, 32, 48.
- Screen margin 20 dp (24 dp from 600 dp width), section gap 24, card gap 12, card inner 16. Content
  column caps at 560 dp, reading column at 640 dp.
- Radii (`SonareRadius`): 8 segment, 12 control, 16 card, 24 sheet and hero, pill. Retired: 3, 13, 14,
  20, 22, 26, 28.
- Sizes (`SonareSize`): touch target 48, primary button 52, input 56, row 64, tile 104, dock 64; icons
  20 inline, 24 controls, 28 tiles.
- Elevation (`SonareElevationLevel`): `Canvas` -> `Raised` (Surface1) -> `Inset` (Surface2) ->
  `Overlay` (Surface3). A higher level is a lighter surface, always with a hairline. No shadows.

## 4. Motion (`SonareMotion`)

| Token | Value |
|---|---|
| `PRESS_MS` / `PRESS_SCALE` | 100 ms, 0.98 (one value for buttons, tiles, rows, cards) |
| `FEEDBACK_MS` | 160 ms, colour and state changes |
| `ENTER_MS` | 240 ms, `EaseEnter` = cubic-bezier(0.05, 0.7, 0.1, 1) |
| `LAYOUT_MS` | 320 ms, `EaseLayout` = FastOutSlowIn |
| `REVEAL_MS` | 400 ms ceiling, once per screen |
| `EXIT_MS` | 200 ms, `EaseExit` = cubic-bezier(0.3, 0, 0.8, 0.15) |
| Page transitions | Top-level: crossfade 160 ms. Push: slide up 8 % + fade, 240 ms. Pop mirrors, 200 ms |
| Ambient loops | At most one per screen, period 12 s or more, none on reading or writing screens |

There is no reduced-motion switch (owner decision, 2 Dec 2026); Compose animators still follow the
system animator scale. Never let an animation be the only carrier of state.

Migration notes: `Immersive`, `PaletteB`, `DsSpace` (xs..xxxl), `AppButton`, `ImmersiveMenus` and
`Motion.ENTER_MS` / `Motion.DRAMATIC_MS` now alias the tokens. Values that differ on purpose
(`Motion.FEEDBACK_MS` 180, `Motion.LAYOUT_MS` 340, `DsSpace.screenX` 18, `PaletteB` base colours) keep
their historic numbers until the screens that use them migrate; do that per screen, with a screenshot.

## 5. One accent, skill dots (owner decision, 7 Dec 2026)

There is exactly one main accent app-wide. `SkillAccent` and `HubAccent` keep their names and fields so
screens compile unchanged, but every instance now resolves to the same values:

| Field | Value | Role |
|---|---|---|
| `deep` | `SonareColor.AccentDeep` `#4A32C8` | Ink on a light pill, wash behind a hub, gradient base |
| `bright` | `SonareColor.Accent` `#8B7CF6` | Fills, rules |
| `glow` | `SonareColor.AccentText` `#B4A9FA` | Accent used as text |
| `dot` (new) | per skill | The only skill identity colour |

Skill dots (violet family, non-text, 3:1 or better on `Canvas`): Hören `#6F72F5`, Schreiben `#8B5CF6`,
Lesen `#A27BF5`, Sprechen `#B86BF0` (the hidden exam group `#4C7DF0`). `SkillDot(skill, size = 8.dp)` draws one;
always put the skill name next to it, the dot has no accessibility node. Never use a dot for text or a large
fill. `SkillAccent.flat(dot)` builds a set from a dot. Gold stays semantic only.

## 6. Editorial primitives (additive; adopt screen by screen)

All live in `ui-components/.../ds/` and take colours, radii and type from the tokens above.

- `EditorialSectionHeader(kicker, title, modifier, action = null, showRule = true)`: violet uppercase
  kicker over a serif `title2`, optional right-hand action, hairline rule below. Title is a heading. Pair
  with `EditorialHeaderAction(text, onClick, onClickLabel = null)` (48 dp target). `SonareHairlineRule()`
  is the bare rule.
- `EditorialHeroCover(title, modifier, kicker, meta, imageRes, minHeight = 320.dp, shape, onClick,
  onClickLabel, content)`: photo under `sonareHeroScrim()` or the violet wash (`sonareHeroWash()`) when
  `imageRes` is null; kicker, `title1`, meta line, optional slot. Pass `shape = RectangleShape` for full
  bleed. With `onClick` the whole cover is one pressable target. Legibility over a photo comes only from
  the scrim; verify photos on a device.
- `SonareCard(modifier, onClick, onClickLabel, level = Raised, contentPadding = 16.dp, isSelected, content)`:
  tonal surface, 1 dp hairline, 16 dp radius, no shadow. Selected = accent wash + accent border +
  `selected` semantics.
- `Modifier.sonareReveal(index)`: staggered entrance, 12 dp rise + fade, 240 ms decelerate, 40 ms per index
  (capped at 8), once per composition, no loop, layout never moves. Switch off for a subtree with
  `CompositionLocalProvider(LocalSonareReveal provides false)` (tests, hand-stepped clocks).
- `Modifier.sonarePressScale(interactionSource, enabled)` and `Modifier.sonarePressable(onClick, enabled,
  onClickLabel, role, haptics)`: the one press feedback (0.98, 100 ms). Replaces `pressScale` (0.96) and
  `tactilePressScale` (0.972) in new code.
- `SonareDropCapText(text, modifier, style = SonareType.readingMd, color, initialColor)` and the pure
  `sonareDropCapText(text, SpanStyle)` / `dropCapIndex(text)`: a raised initial (2.1x, Instrument Serif),
  not a wrapped multi-line drop cap (that needs custom layout and a device to verify).

## 7. Shared states: `StateBlock`

`StateBlock(variant, modifier, title, body, icon, label = "Lädt …", skeleton = false, actionText, onAction,
onRetry, retryText = "Erneut versuchen", tag = "state_block")` with `StateBlockVariant { Loading, Empty,
Error }`. Fills its parent, centres, and scrolls (large fonts, landscape). Loading = spinner + label, or
`skeleton = true` for three skeleton cards (the whole block is announced as `label`). Empty = icon, title
("Noch nichts hier"), optional body and one secondary action. Error = icon, title ("Das hat nicht
geklappt"), body ("Prüfe deine Verbindung und versuche es noch einmal.") and a primary retry button when
`onRetry` is set. Rule: Error for a failed load (always offer retry), Empty for a load that succeeded with
nothing in it; never show one as the other. Tags: `tag`, `${tag}_title|_body|_label|_retry|_action|_progress|_skeleton`.
`ImmersiveStateScreen` and `ImmersiveLoading` stay as they are for the story screens.

## 8. Page transitions: `SonareTransitions`

The NavHost in `MainActivity` reads its four transitions from `SonareTransitions`: top-level to top-level
crossfade 160 ms (`topLevelEnter` / `topLevelExit`); push = slide up 8 % + fade, 240 ms decelerate
(`pushEnter`), the screen below fades out in 200 ms (`pushExit`); pop mirrors (`popEnter` fade 240 ms,
`popExit` sinks 8 % + fades, 200 ms accelerate). The old scale-in on top-level and pop was removed. Routes
and test tags are unchanged.

## 9. Feedback: `SonareFeedback`

`val feedback = rememberSonareFeedback()` then `feedback.correct()`, `feedback.wrong()`, `feedback.goal()`
(each returns whether a haptic was requested; none throws). API 30+: `CONFIRM` / `REJECT`; below 30 correct and
wrong are silent; goal is one `LONG_PRESS` on every level. Taps keep the light `TextHandleMove` tick. Haptics
only, no sound. Pair the haptic with a visible state (icon plus word); never let the haptic carry the result.
Gold is for the goal moment only.
