# 3 Dec 2026 (Instinct, lane L): premium Palette B button system

One button family for the whole app, owned in `ui-components/src/main/java/com/example/ui/ds/DsButton.kt`.
Every member shares the same look and feel: filled violet/blue gradient primary with a soft
lavender glow, filled elevated secondary (no outline ghost buttons anywhere), quiet text
tertiary, press dim + scale motion, and a real disabled state (elevated-charcoal fill,
50% label, no glow, no click). No decorative arrows.

## Metrics (identical everywhere)

- Heights: 48dp compact button, 56dp full-width hero CTA, 44dp chip, 48dp icon button, 56dp FAB.
- Radius: full pill (height / 2).
- Type: Inter semibold 14sp (chips and segmented segments 13sp, hero CTA 16sp).
- Touch target: >= 46dp on every interactive member.
- Primary gradient: `PaletteB.AccentViolet -> PaletteB.PrimaryFill -> PaletteB.AccentBlue`,
  dimmed 16% toward black while pressed; glow `PaletteB.GlowLavender` (14dp CTA/primary,
  18dp hero, 8dp selected chip/segment).

## API (call-site contract)

```kotlin
// Compact buttons. Existing call sites keep compiling: tone/tag/leadingIcon unchanged,
// enabled is new with default true.
enum class DsButtonTone { Primary, Secondary, Chip, Text }
DsButton(text, onClick, modifier = Modifier, tone = Primary, tag = null,
         leadingIcon = null, enabled = true)

// Full-width hero CTA (at most one per screen). Label may wrap to two lines.
DsCta(text, onClick, modifier = Modifier, tag = null, leadingIcon: AppIcon? = null,
      enabled = true)

// Circular icon action, two icon sources.
DsIconButton(icon: AppIcon, contentDescription, onClick, modifier = Modifier,
             tone = Secondary, enabled = true, tag = null)
DsIconButton(imageVector: ImageVector, contentDescription, onClick, ...) // same

// 56dp gradient FAB.
DsFab(icon: AppIcon, contentDescription, onClick, modifier = Modifier, enabled = true, tag = null)

// Pill toggle with animated knob; optional trailing label.
DsToggle(checked, onCheckedChange, modifier = Modifier, label = null, enabled = true, tag = null)

// Segmented control: elevated track, gradient selected segment.
DsSegmentedControl(options: List<String>, selectedIndex, onSelect, modifier = Modifier,
                   enabled = true, tag = null)

// Selectable chip (DsChip.kt), same press/disabled treatment.
DsChip(text, selected, onClick, modifier = Modifier, tag = null, leadingIcon = null,
       enabled = true)
```

`DsGlowButton(text, onClick, modifier, mood, icon, enabled, testTag)` keeps its signature
and now delegates to `DsCta` — all ~45 existing call sites render the new primary with no
call-site change; `mood` stays accepted (every mood renders the one primary treatment).
`DsGhostAction` stays the bare-text back/cancel idiom.

## Conversions in this change

- Heute cover start CTA (`start_session_btn`) -> `DsCta` (keeps 56dp min height, two-line
  centered fillMaxWidth label; narrow-phone proof unchanged).
- PersonalisationFlow `FlowButton` -> `DsCta` (call-site width modifiers still win).
- SpeakHomeScreen recording play/delete icon buttons -> `DsIconButton` (tags kept).
- Ghost/outline buttons removed app-wide: VisualMemoryCard (4), SentenceShadowingDeck (1),
  plus raw material3 Buttons in LegalDocumentScreen, VocabularyProductionPractice,
  VoiceWaveformVisualizer (`apply_transcription_btn`), VisualStoryModule, and TextButtons in
  ProfileScreen, BibliothekScreen (`library_word_*_source`), AiContentReportDialog,
  PaywallScreen, LiveVoiceRoleplayDeck (`live_mic_retry_btn`, `live_mic_settings_btn`).
  All test tags preserved.
- SentenceShadowingDeck "Nächster Satz →" lost its decorative arrow (now "Nächster Satz").

Deliberately untouched: `DaylightPrimaryButton` (ProfileDaylight.kt) and the Tageslicht
day-mode surfaces — a separate cream/ink day palette owned by the daylight/session work;
restyling it to Palette B would clash with the day theme. Flagged to Main for a decision.

Render proofs (390x844): `LaneLButtonsShotTest` (kit grid, Heute cover, Sprechen, setup
flow), lane-l shard in `screenshots.yml`.
