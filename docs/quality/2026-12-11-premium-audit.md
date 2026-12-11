# Premium pass: accessibility and polish audit (11 Dec 2026)

Scope: whole app, read-only greps first, then fixes in the settings/widget/notification files and the shared kit used by them.
No Android SDK locally: findings come from source greps and computed contrast; nothing here is emulator-verified.
Method notes: greps were scripted (single-line and a few-line windows), so multi-line cases can slip through. Counts are lower bounds.

## 1. Contrast (WCAG 2.x, computed from the token values)

Body and label text pairs on the dark surfaces (ratio, AA body = 4.5):

| Text | Canvas 080B18 | Surface1 0F1426 | Surface2 161C33 | Surface3 1D2440 |
|---|---|---|---|---|
| TextPrimary F2F4FA | 17.8 | 16.6 | 15.3 | 13.9 |
| TextSecondary B8BDD0 | 10.5 | 9.8 | 9.0 | 8.1 |
| TextTertiary 8D94AD | 6.5 | 6.1 | 5.6 | 5.1 |
| AccentText B4A9FA | 9.3 | 8.7 | 8.0 | 7.3 |
| Accent 8B7CF6 (as text) | 5.9 | 5.5 | 5.1 | 4.6 |
| ErrorText FF8FAA | 9.1 | 8.5 | 7.8 | 7.1 |
| SuccessText 5FE0B0 | 11.9 | 11.1 | 10.2 | 9.3 |
| Gold D2A452 | 8.6 | 8.0 | 7.3 | 6.7 |
| White 78 % / 70 % / 60 % | 11.9 / 9.7 / 7.3 | 11.3 / 9.3 / 7.1 | 10.6 / 8.8 / 6.8 | 9.8 / 8.1 / 6.4 |
| White 55 % | ~6.2 | ~6.1 | ~5.9 | ~5.6 |
| White 45 % | 4.5 | 4.5 | 4.4 | 4.2 |
| **Error E5446D (as text)** | 5.0 | 4.7 | **4.3** | **3.9** |

Result: every token pair passes except `SonareColor.Error` / `Immersive.Bad` used as text on Surface2/3 (dialogs, sheets).
Rule: error text uses `SonareColor.ErrorText`, never `Error`.
Placeholder text at 40 to 45 % white sits at 3.7 to 4.4:1 (below 4.5 on Surface2/3).

| # | File:line | Finding | Owner / status |
|---|---|---|---|
| C1 | `ProfileBackupSection.kt` (passphrase errors) | `Immersive.Bad` text on dialog Surface3 = 3.9:1 | **Fixed** (ErrorText) |
| C2 | `AiTrainingScreen.kt:143,170,214` | `Immersive.Bad` text, 4.3 to 4.7:1 | Leave: other owner (Studio/Üben) |
| C3 | `ExamSimulationScreen.kt:621,895` | `Immersive.Bad` text | Leave: exams hidden, other owner |
| C4 | `ConversationPartnerScreen.kt:287` | placeholder white 40 % (3.7:1) | Leave: Sprechen rooms owner |
| C5 | `VisualProductionBeat.kt:265` | placeholder white 45 % (4.4:1 on Surface2) | Leave: Session owner |
| C6 | `HoerbuchScreen.kt:283` | track number white 40 %, decorative index | Leave: Hörbuch owner (decorative, OK if hidden from a11y) |

## 2. Text under 12 sp

Type scale floor is 12 sp (`Type.kt`, `DaylightLabel`). Only hits:

| # | File:line | Finding | Owner |
|---|---|---|---|
| T1 | `ProgressCharts.kt:253,295` | chart axis labels `fontSize = 10.sp` | Fortschritt owner: raise to 12 sp |

## 3. Touch targets under 48 dp and missing contentDescription

- Every `IconButton` found has a description or sits inside a semantics override. `FlashcardScreen.kt:395` (Close, 24 dp icon) is a `clickable` with `contentDescription = "Sitzung beenden"` via semantics: fine.
- No clickable found with a fixed size under 48 dp. `Immersive.kt:241` (44 dp x 5 dp) is the sheet drag handle, not a control.
- Decorative icons use `contentDescription = null` correctly. `PodcastsScreen.kt:969,987` carry "Hinweis"/"Offline" on 20 dp info icons that are not clickable: fine.
- Not found does not mean absent: multi-line modifier chains with a size 5 or more lines from `clickable` are not caught. Recommend the emulator `TouchTargetAuditTest` as the real gate.

## 4. Colours outside Palette B

| # | File:line | Literal | Finding | Owner / status |
|---|---|---|---|---|
| H1 | `AiContentReportDialog.kt` | FF8FAA, B4A9FA | same values as ErrorText/AccentText, now tokens | **Fixed** |
| H2 | `WortschatzExport.kt:145` | FFB4A8 (salmon) | off-palette error colour | **Fixed** (ErrorText) |
| H3 | `res/layout/widget_today.xml` | C8FF4D lime title, E8A33D amber track | off-palette, widget had no surface | **Fixed** (violet, dark card) |
| H4 | `TodayWidgetProvider.kt` | 8B5CF6 | not the token violet | **Fixed** (8B7CF6) |
| H5 | `MeineQuellenScreen.kt:216,276` | FFB4A8 | salmon error/delete | Other owner (Bibliothek) |
| H6 | `ReadingLibraryScreen.kt:612,613,661` | 7BE0A4 green, FF9A9A red | correct/wrong feedback colours | Other owner: use SuccessText/ErrorText |
| H7 | `ui-components/.../Immersive.kt:283` | FF6FA5 pink, 7FD6FF cyan | confetti colours | ds owner: confetti only, make violet/gold/white |
| H8 | `ui-components/.../theme/Color.kt:164,211,213` | F47D6D, 0B6B52, A02C22 | legacy palettes (warningRed, print green) | ds owner: check whether any palette is still reachable |
| H9 | `ui-visual-learning/.../ImprintRepoDiagrams.kt:567,568` | FFB4A2, 8FE3B0 | grammar-role colours (salmon, mint) | Visual-learning owner: role colours are semantic; needs a palette decision |
| H10 | `LessonRoleComponents.kt:269,270` | 22C58B, E5446D @34 % | same values as Success/Error tokens as raw literals | Route through `SonareColor` |
| H11 | `SkillAccent` (teal/green/rose glows) | accent themes retired | `SettingsGroup`/`ProfileHubRow` no longer use them. Other `SkillAccent` call sites (tiles, dialogs) still do | Owners of those screens |

## 5. Headlines and hyphenation

German compounds break mid-word unless `hyphens = Hyphens.Auto`. `daylightSerif`, `daylightReading`, `DaylightLabel` and `Type.kt` styles set it already (verified in source). Gaps: text set with a bare `fontSize` and no style, e.g. `ArticleExercisesSection.kt:133,136`, `ArticleWordsSection.kt:61,64` (titles at 20 sp). Owner: Entdecken/Bibliothek. Fix: use `daylightSerif(20.sp)`.

## 6. What changed in this pass

- `SettingsKit.kt`: `SettingsGroup` is one lit Surface1 panel (top-lit rim, faint violet glow), serif heading with heading semantics, optional one-line `subtitle`. The 5 dp coloured bar and the box inside the box are gone; `accent` is kept in the signature (no caller changes) but no longer tints. `ProfileHubRow` is one panel, no accent bar. `settingsFieldColors`: tokens, violet focus ring, 6:1 field border (was 28 % white).
- `RetentionSettingGroup`, `FsrsPersonalizerStatusGroup`, `ProfileBackupSection`: one-line explanation in the header; long paragraphs cut to one line; error text token.
- `AiContentReportDialog`, `WortschatzExport`: tokens instead of literals.
- `FehlerMeldenSection`: the full-screen preview now uses canvas, `AppButton`s (48 dp+, wrap in a `FlowRow`), serif heading. Tags unchanged.
- Widget: dark rounded card (new `widget_background.xml`), violet kicker, 16 sp body, 72 dp minimum height, violet progress. Notification: `setColor` violet (small icon tint). Channel and copy unchanged.
- Shared ds: no safe cross-cutting change was needed; the ds token pairs all pass (only usage of `Error` as text fails, listed above).

## 7. Not verified

Compose and widget changes are not emulator-verified. Widget is a RemoteViews layout: only a device or launcher shows it. The notification title still begins with "Ä ·" (brand mark, unchanged, owner decision).
