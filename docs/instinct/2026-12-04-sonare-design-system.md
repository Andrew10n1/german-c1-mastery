# Sonare design system, 4 Dec 2026 (Instinct)

Status: partly built. Applied so far to Hören üben, Schreibaufgaben, Goethe Modelltest, Prüfungstraining. Not yet applied to the other tabs. Not verified by anyone but Instinct.

## Concept and mood
"Night studio": a calm dark stage where each skill gets its own colour and its own vector scene. One idea per screen, big type, one clear action at the bottom.

## Colour
- Base 0xFF080B18, ink 0xFF0B1020, sheet 0xFF151A33, glass = white 10 percent.
- Skill accents (deep, bright, glow): Hören teal, Schreiben violet, Lesen green, Sprechen rose. Good 0xFF22C58B, bad 0xFFE5446D. No gold, amber, orange.
- Reading text sits on a light paper card (0xFFF3F5FB) with ink text, for contrast.

## Type and spacing
- Titles: serif, black weight, 40 to 44sp. Question 32sp bold. Body 17sp, line height 26 to 28. Labels 14 to 15sp.
- Grid 4dp; screen padding 22dp; tile radius 24 to 28dp; tile gap 12dp; pill buttons 62dp high.

## Illustration
Flat layered vector scenes drawn on a canvas: headphones with waves (Hören), notebook and pen (Schreiben), open book (Lesen), microphone and bubbles (Sprechen). No mascot.

## Motion
Press scale 0.96 on every tap target, animated progress segments, bottom sheets for secondary content, confetti and a score ring on good results.

## States and access
Empty states use the same backdrop with one line. Result screens show a big score ring. Text on glass is white on at least 4.5:1 against the backdrop; paper cards use ink on near white.

## ToolTileGrid (4 Dec 2026, Instinct, compiled in ui-components only)
Tiles are now gradient glass tiles, one skill hue each (rotating), glow circles, a frosted icon disc, press scale. Tags unchanged.

## ImmersiveStates and StartupSkeleton (4 Dec 2026, Instinct, from worker 4; ui-components compiled, StartupSkeleton UNCOMPILED until CI)
Empty/error/loading screens on the immersive system.

## HomeScenes (4 Dec 2026, Instinct, from worker 3, UNCOMPILED until CI)
Dawn arc, studio orbit, constellation and shelf scenes for Heute, Studio, Entdecken, Bibliothek; new SonareWelcome. SkillRingsScene written but not wired.

## ImmersiveHubs (4 Dec 2026, Instinct, from worker 2)
HubScene vector scenes, hub frame and header; LaneHChrome, Üben, Coach, SpeakHome and Flashcard headers moved onto it. ui-components compiled; app screens UNCOMPILED until CI.

## Home batch 3 (4 Dec 2026, Instinct, from worker 3, UNCOMPILED until CI)
SkillRingsScene wired to Fortschritt coverage, Heute hierarchy, HaloScene on Profil, personalisation progress segments.

## Exam/practice scenes (4 Dec 2026, Instinct, from worker 1)
SkillAccent.Pruefung, Pruefung/Kompass/Ki scenes; Placement, AiTraining, ExamSimulation, ExamMock moved onto the immersive system. ui-components compiled; app screens UNCOMPILED until CI.

Compile fixes after CI (4 Dec 2026, Instinct): AiTraining back icon uses the ImageVector arrow, Profil halo scene uses fillMaxSize.

Compile fix 2 (4 Dec 2026, Instinct): AiTraining back icon imports Icons and AutoMirrored ArrowBack.

## Batch 17:10 (4 Dec 2026, Instinct; app screens UNCOMPILED until CI, ui-components compiled)
- Worker 4: ImmersiveDialogs (dialog, modal sheet, menu row); AiContentReportDialog rebuilt on it.
- Worker 2 v2 (replaces v1): ImmersiveHubs, ImmersiveMenus (GlassSegmentedMenu, GlassChoiceChip, GlassTextField, GlassListRow), CoachHub, CoachDebrief, Fortschritt and Roadmap headers, LaneH chrome.
- Worker 3 batch 5 (replaces batch 4): SettingsKit, Settings groups, delete-data dialog, Bibliothek rows, Studio skill bands, Entdecken search.

Worker 3 batch 6 (4 Dec 2026, Instinct, UNCOMPILED): Entdecken cards and ObjektivPicker on top of batch 5 (cumulative, replaces batch 4 and 5).

Worker 2 v3 (4 Dec 2026, Instinct, UNCOMPILED app code): GlassPanel structural cards, Coach, Fortschritt, Roadmap, Debrief and Lane H screens, gold removed. Replaces v1 and v2 (SpeakHome excluded; worker 1 owns it).

Worker 1 batch 2 (4 Dec 2026, Instinct, UNCOMPILED app code): Paywall, SkillRoute, SpeakHome, exam screens. LegalDocumentScreen from this batch was NOT applied (user STOP: no legal screens). Worker 3 batch 7: dialogs and sheets on ImmersiveDialog.

Worker 2 v4 (4 Dec 2026, Instinct, UNCOMPILED app code): Heute below-cover blocks, debrief text field, Üben Grammatik scene tile, Flashcards backdrop. Replaces v1 to v3 (SpeakHome excluded).

Worker 1 batch 3 (4 Dec 2026, Instinct, UNCOMPILED): SpeakHomeScreen replaced (white pill primary, glass secondary).

Compile fixes 3 (4 Dec 2026, Instinct, UNCOMPILED): SpeakHome keeps the onOpenBundestag entry from main, Coach menu uses tagPrefix, SkillRoute picker rows pass the skill accent.

Worker 2 v6 delta applied (4 Dec 2026, Instinct, UNCOMPILED app code): EditorialStoryCard kicker, StreakCalendarCard and ProficiencyTrendCard glass panels.

SpeakHome Color import fix (4 Dec 2026, Instinct, UNCOMPILED).

AiTrainingInteractionTest scrolls to nodes now below the fold (4 Dec 2026, Instinct); texts and tags unchanged.

ExamPassagePanel (4 Dec 2026, Instinct, UNCOMPILED app call sites): dark panel with accent bar replaces the near-white passage card in ExamTraining and ExamSimulation; tag exam_passage kept.

RedesignUnrenderedShotTest (4 Dec 2026, Instinct): render proof for SpeakHome and Coach hub.

Integration 4 Dec 2026 19:05 (Instinct, app code UNCOMPILED): worker 2 v8 (glass panels, header bands, 2-line tool tiles, Coach buttons), worker 1 cumulative 4 (SpeakHome persona panel, compact AiTraining header, SkillPickerRow default accent; ExamPassagePanel kept for the passage), worker 4 delta (ArticleReader opening stage, WordTap sheet shell, cool paper palette in Color.kt). SpeakHome keeps onOpenBundestag; live deck has a 340dp minimum height.

AiTraining back icon switched back to ArrowBack (worker 1 cumulative 4 used a missing AppIcon overload) (4 Dec 2026, Instinct, UNCOMPILED).

Tool tile labels 14sp (4 Dec 2026, Instinct): 18sp broke long German words mid-word in the 2-column grid.

Worker 1 cumulative 5 delta (4 Dec 2026, Instinct, UNCOMPILED): SpeakHome persona chips in a FlowRow, scene 116dp, deck min height 240dp; AiTraining back icon qualified.

Worker 2 v9 delta (4 Dec 2026, Instinct, UNCOMPILED app code): Coach header without scene, tool tiles word-wrap at 14sp, Diktat disabled Prüfen as dark glass.

Worker 4 cumulative 2 delta (4 Dec 2026, Instinct): consent dialog in LiveVoiceRoleplayDeck, PodcastTranscriptPlayer and NativeShadowingCard dialogs, SessionCover. ui-components and ui-media compile locally; app call sites UNCOMPILED.

AiTraining ArrowBack import added after worker 1 cumulative 5 (4 Dec 2026, Instinct).
