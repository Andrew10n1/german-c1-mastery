# FUNino Pilot (`s4-argument`): Remediation & Work-Package Reconciliation

> **Last status (27 Nov 2026):** this is a historical reconciliation against head `5315b61` on
> `review/funino-remediation`; it does not describe current `main` (@ `9659fd4`). All work
> packages listed here have since landed on `main`; see `docs/README.md` → Current state for
> the up-to-date engine/UI status.

- **Base Repository & Commit:** `Andrew10n1/german-c1-mastery`, branch `review/funino-remediation`, head `5315b61`
- **Scope Covered:** Pilot unit `s4-argument` subtasks for `#10`, `#13`, `#18`, `#20`, `#25`, `#29`, plus approved cross-unit `clausePuzzle.tiles` pre-shuffle across 27 additional decks (`s0-profile`..`s6-checkpoint`).
- **Hard Boundaries Preserved:** Zero edits to `SessionPlayerScreen.kt`, `VisualSessionBeat.kt`, `domain/engine/*`, `.github/workflows/*`, Gradle/signing files, Room database schema, or `DesignSystem.kt`. All existing `testTag` values preserved; all AI-assisted output remains labeled `"KI-generiert"`.
- **Status Policy:** Integration, CI, and final `VERIFIED` decisions stay on the owner/reviewer side — **no checklist item is marked `VERIFIED` in this document**.

---

## 1. `[#10]` Reusable Lesson Component Roles — Mapping & Multi-Site Proof

All 7 named roles live in `app/src/main/java/com/example/ui/components/LessonRoleComponents.kt` and each role is rendered from **at least two active production call sites**, with automated verification in `app/src/test/java/com/example/ui/components/ReusableLessonRolesTest.kt`.

| Named role | Concrete component(s) | Active production call sites (>= 2 per role) | Test proof |
|---|---|---|---|
| `ConceptVisual` | Delegates to `ImprintMentalModelCanvas` (`ImprintRepoDiagrams.kt:87`) & `VisualConceptInfographic` (`VisualInfographics.kt:253`) | 1. `UnitVisualLearningExperience.kt:112` (Stage 0 concept steps)<br>2. `LessonRoleComponents.kt:448` inside `LessonSummaryVisual` (rendered in `UnitVisualLearningExperience.kt:239` & `VisualSessionBeat.kt:794`)<br>3. `VisualLessonDeck.kt:218` (`SeeStage`) | `ReusableLessonRolesTest.allSevenNamedLessonRolesRenderAndRespond` |
| `SentenceBuilder` | Delegates to `InteractiveClauseSnapCard` (`ImprintRepoDiagrams.kt:183`) | 1. `VisualSessionBeat.kt:639` (`pilotStage == 0` puzzle toggle)<br>2. `UnitVisualLearningExperience.kt:260` (Stage 2 `visual_toggle_inline_puzzle` toggle — gap closed) | `ReusableLessonRolesTest.unitVisualAndSummaryTogglesRenderSentenceBuilderAndSentenceTransformation`, `BeatPilotStageShotTest.pilotPuzzleNonSolvedOrderStableAndWrongIcon` |
| `SentenceTransformation` | Delegates to `SentenceSurgeryVisualCard` (`ImprintRepoDiagrams.kt:407`) | 1. `UnitVisualLearningExperience.kt:181` (Stage 1 `showSurgery` toggle)<br>2. `LessonRoleComponents.kt:481` inside `LessonSummaryVisual` (`summary_toggle_surgery`, rendered in `UnitVisualLearningExperience.kt:239` & `VisualSessionBeat.kt:794` — gap closed) | `ReusableLessonRolesTest.unitVisualAndSummaryTogglesRenderSentenceBuilderAndSentenceTransformation`, `BeatCardScreenshotTest.sentenceSurgeryRoleColors` |
| `GrammarHighlight` (+ `GrammarRoleLegend`) | `roleHighlightedSentence` & inline phrase highlight (`LessonRoleComponents.kt:137,153,180`, `ImprintRepoDiagrams.kt:534`) | 1. `ImprintRepoDiagrams.kt:451,502` (`SentenceSurgeryVisualCard` Before/After spans; + `GrammarRoleLegend` at `:514`)<br>2. `VisualLessonDeck.kt:301` (`ExampleStage` phrase highlight) | `ReusableLessonRolesTest.allSevenNamedLessonRolesRenderAndRespond`, `BeatCardScreenshotTest.sentenceSurgeryRoleColors` |
| `InteractiveExercise` | Shared MC question + feedback renderer (`LessonRoleComponents.kt:214`) | 1. `UnitVisualLearningExperience.kt:211` (Stage 2 active recall check)<br>2. `VisualLessonDeck.kt:344` (`CheckStage`)<br>3. `VisualSessionBeat.kt:821` (reading `questionBlock`), `:1564` (`MediaProbeCard`), `:1957` (`PilotMediaQuizCard`) | `ReusableLessonRolesTest`, `BeatPilotStageShotTest` |
| `ReadingContext` | Shared passage + `TappableGermanText` + `ReadingHighlights` (`LessonRoleComponents.kt:340`) | 1. `VisualSessionBeat.kt:864` (pilot/long reading beat)<br>2. `ArticleReader.kt:154` (`ArticleReaderOverlay`) | `ReusableLessonRolesTest`, `BeatPilotStageShotTest.pilotHighlightedWordTapOpensCuratedGloss` |
| `LessonSummaryVisual` | Shared post-recall `ConceptVisual` + recall takeaways + `SentenceTransformation` toggle (`LessonRoleComponents.kt:413`) | 1. `UnitVisualLearningExperience.kt:239` (post-recall reveal)<br>2. `VisualSessionBeat.kt:794` (`pilotStage == 5` post-recall reveal) | `ReusableLessonRolesTest`, `BeatPilotStageShotTest.readingRetrievalAndRecallCompletion` |

---

## 2. `[#13, #29]` Design Token Audit, Cleanup & Visual Inspection

### Token Audit & Component Fixes
Target design tokens (`appVibePalette()` in `Color.kt`, `Type.kt`): single dark-only "Editorial Intelligence" palette (`canvasBg = #101214`, `cardSurface = #1A1D20`, `elevatedSurface = #262A2E`, `imprintStageBg = #0C0E10`, `imprintStageSurface = #171A1D`, `textPrimary = #F2F0E9`, `textSecondary = #9BA1A5`, single `primaryAccent = #D5FF55` with dark ink `onPrimaryAccent = #101214`, Spectral serif `DsArticleTitle` / `DsReadingBody`, minimum `48.dp` touch targets).

- **Component polish (component files only; all `testTag`s preserved):**
  - Audited `LessonRoleComponents.kt`, `UnitVisualLearningExperience.kt`, `ImprintRepoDiagrams.kt`, `VisualInfographics.kt`, `VisualMemoryCard.kt`, `WordTapComponents.kt`, `VisualStoryModule.kt`, `VisualStoryLearningComponents.kt`, `PodcastTranscriptPlayer.kt`, `LiveVoiceRoleplayDeck.kt`, and `ProfileScreen.kt` (`SavedWordsCard`) against `LocalVibePalette` tokens (`contentColorOnAccent`, surface contrast on `#101214`/`#1A1D20`/`#171A1D`, `heightIn(min = 48.dp)` / `defaultMinSize(minHeight = 48.dp)`, `FlowRow` pill wrapping, `maxLines`/`TextOverflow.Ellipsis` guards, and consistent `"KI-generiert"` labeling).
- **Documentation token cleanup:**
  - `docs/qa/theme-regression-matrix.md`: removed stale `"violet glow"` and light-card phrasing; aligned to `#101214`, `#1A1D20`, `#262A2E`, `#F2F0E9`, `#D5FF55`, Spectral serif, and `48dp` touch targets.
  - `docs/visuals/themes-and-visuals.md`: corrected `"Playfair Display"` to `"Spectral"` (matching `SpectralReadingFamily` in `Type.kt`) and updated the `#10` role call-site inventory.

### Visual Screenshot Inspection Log (`app/build/screenshots/`)
Inspected rendered Robolectric frames for clipping, overlap, contrast, and token fidelity:
- **Pilot `s4-argument` frames:** `pilot_00_deck_idea1.png`, `pilot_01_deck_context.png`, `pilot_02_deck_recall.png` (re-captured and re-inspected after fixing double `"Richtig. Richtig ist..."` prefix in `microCheck.explanation`), `pilot_03_puzzle.png`, `pilot_03_puzzle_wrong.png`, `pilot_03_puzzle_solved.png`, `pilot_04_vocab.png`, `pilot_05_listening.png`, `pilot_05_quiz_wrong.png`, `pilot_06_video.png`, `pilot_07_reading.png`, `pilot_07_reading_gloss.png`, `pilot_08_recall.png`. All frames render `#101214`/`#1A1D20`/`#171A1D` dark surfaces, `#F2F0E9` editorial white text, single `#D5FF55` accent with `#101214` ink, Spectral serif reading prose, distinct puzzle wrong (`Cancel` + warning red) vs. solved (`CheckCircle` + muted green) feedback, and zero clipping or overlap.
- **Additional component/deck frames:** `surgery_00_role_colors.png`, `surgery_01_step_focus.png`, `deck_00_sehen.png`, `deck_06_check.png`, `deck_07_check_answered.png`, `listen_00_initial.png`, `listen_02_transcript_tab.png`, `read_s0_profile_00_top.png` — clean typography, balanced padding, no overflow.
- **Out-of-scope baseline note:** Pre-existing `BeatPilotStageShotTest.everyFreshQueueBeatRendersContentOrHonestEmptyState` on `5315b61` (plus `heute_fresh_session_player.png`) reflects the empty-session body bug in `SessionPlayerScreen.kt` (explicitly excluded from this package's hard boundaries).

---

## 3. `[#18]` Saved Vocabulary C1 QA & Device Checklist

- Audited saved-word presentation and copy across `VisualMemoryCard.kt`, `ui-components/.../TappableGermanText.kt` (`TappableGermanText`), `ui-visual-learning/.../WordTapComponents.kt` (`WordMeaningSheet`), `ProfileScreen.kt` (`SavedWordsCard`), `PersonalVocabularyRepository.kt`, and `SavedWordSessionInjection.kt`:
  - C1 labels and explanations (`"Bedeutung & Hinweis zeigen"`, `"WORTERKLÄRUNG"`, `"BEISPIELSATZ"`, `"AUS DEINEM TEXT"`, `"Zu meinem Wortschatz"`, `"In deinem Wortschatz ✓"`, `"Mein Wortschatz"`, `"Beispiel & Kontext zeigen"`, SRS quality pills `"Nochmal / Schwer / Gut / Leicht"`, and injected card tag `"Eigenes Wort"`) use accurate idiomatic German and preserve explicit save-only persistence (never auto-saving failed/loading lookups).
  - Provenance clarity preserved: `"KI-generiert"` badge appears when `isAiGenerated == true` (`VisualMemoryCard.kt`) or `provenance.isNotBlank()` (`WordMeaningSheet`, `ProfileScreen.kt`).
- Added an 11-step **In-session vocabulary device-test checklist (#18)** in `docs/qa/device-checklist.md` detailing exact actions and pass criteria (`PENDING-DEVICE`).

---

## 4. `[#20, #25]` Content Fact-Check Ledger (`c1_repo_bundle.json` & `docs/CONTENT_MAP.md`)

| Target | Finding | Fix applied |
|---|---|---|
| `curriculumUnits["s4-argument"].content.writing` | Typo `"Überprüprüfungsbedingung"` | Fixed to `"Überprüfungsbedingung"`. |
| `curriculumUnits["s4-argument"].content.feedback` & `visualLessonDecks["s4-argument"].contextTransforms.SOCIAL.c1Phrase` | Referred to `"sechs"` sessions while the reading passage specifies `"über vier Trainingseinheiten"` (Paragraph 3) | Aligned both strings to `"vier protokollierten Einheiten"`. |
| `curriculumUnits["s4-argument"].content.expressions[4]` & `readingGlosses["Plädoyer"]` | Checked C1 phrasing and precision against passage | Verified / tightened idiomatic C1 collocations and passage-specific gloss (`"Plädoyer"`). |
| `curriculumUnits["s4-argument"].content.explanation` & `readingQuestions[0..3].explanation` | Reading question feedback needed explicit paragraph anchors and refutation of all distractors | Rewrote all 4 explanations to cite exact paragraphs (`Absatz 3`, `Absatz 4`, `Absatz 6`, `Absatz 7`) and refute each distractor against the passage. |
| `visualLessonDecks["s4-argument"].microCheck.explanation` | Rendered double `"Richtig. Richtig ist..."` on screen (`UnitVisualLearningExperience` prefixes `"Richtig. "`) and lacked Option A/B refutations | Rewrote to `"Die Geltungsbegrenzung trifft zu (Option C): ... Option A verwechselt bloßes Nennen mit Widerlegen; Option B unterschlägt die nötigen Belege für die Ausgangsthese."` (visually re-checked in `pilot_02_deck_recall.png`). |
| `lessonListeningEpisodes["s4-argument"]` (Spieltrieb Ep. 96) & `docs/CONTENT_MAP.md` | Wrong-answer feedback lacked explicit transcript citations & distractor refutation; `CONTENT_MAP.md` still noted `metadata_only` for Ep. 96 | Verified both questions/correct answers against Ep. 96 transcript; rewrote both explanations citing Ep. 96 facts (`"Tore zählen nur aus der eigenen Hälfte"`, `"das Passfenster"`) and refuting all distractors; updated `docs/CONTENT_MAP.md` to `reviewed_transcript`. |
| `lessonVideos["s4-argument"]` (Funino explainer) | Video Q2 Option 3 wording cleanup needed + wrong-answer explanations needed explicit transcript citations | Set Q2 Option 3 to `"Auszeiten und feste Spielpositionen"`; verified both questions/answers against the video transcript; rewrote both explanations citing 3-gegen-3 / vier Minitore and Schusszone + Rotation while refuting every distractor. |

---

## 5. `[Cross-Unit Puzzle Content]` 27-Deck `clausePuzzle.tiles` Pre-Shuffle (Subtasks 14–15)

Pre-shuffled `clausePuzzle.tiles` in `app/src/main/assets/c1_repo_bundle.json` using index permutation `[2, 4, 0, 3, 1]` for all 27 specified non-pilot decks while keeping every `targetOrder` untouched (`s4-argument` was already shuffled on `5315b61`). Verified structurally by `UnitSessionContentIntegrityTest.clausePuzzleTilesArePreShuffledAndPreserveMultiset`:

| Deck ID | Stored `tiles != targetOrder` | Tile multiset unchanged (`sorted(tiles) == sorted(targetOrder)`) | Pre-shuffled stored `tiles` order |
|---|---|---|---|
| `s0-profile` | `true` | `true` | `["halte ich", "schriftlich fest.", "Um Missverständnisse", "die Vereinbarung", "zu vermeiden,"]` |
| `s0-diagnose` | `true` | `true` | `["fiel mir die", "spürbar schwer.", "Obwohl ich den Text", "freie Zusammenfassung", "mühelos verstand,"]` |
| `s0-repair` | `true` | `true` | `["den Zeitplan,", "fehlende Freigabe.", "Genauer gesagt", "sondern die", "meinte ich nicht"]` |
| `s0-retrieve` | `true` | `true` | `["abrufen muss,", "wirklich sichtbar.", "Erst wenn man", "werden sprachliche Lücken", "die Struktur ohne Vorlage"]` |
| `s1-explain` | `true` | `true` | `["Blickkontakt aufnimmt,", "weitergespielt.", "Erst wenn", "wird der Ball", "die nächste Station"]` |
| `s1-justify` | `true` | `true` | `["jederzeit verfügbar,", "ohne Fahrten Fixkosten an.", "Zwar wäre ein", "allerdings fallen auch", "eigener Bus"]` |
| `s1-uncertainty` | `true` | `true` | `["verursacht,", "noch nicht ableiten.", "Ob die neue Software", "lässt sich aus diesen Daten", "das Rucken tatsächlich"]` |
| `s1-feedback` | `true` | `true` | `["war die Datengrundlage", "nicht mehr erkennbar.", "Als die Annahmenfolie", "für das Publikum", "ausblieb,"]` |
| `s2-data` | `true` | `true` | `["beschränkt,", "keine allgemeine Regel zu.", "Da sich die Stichprobe", "lässt die Zahl", "auf eine Gruppe"]` |
| `s2-register` | `true` | `true` | `["übermitteln wir Ihnen", "überarbeiteten Messdaten.", "Bezugnehmend auf", "anbei die", "unser gestriges Telefonat"]` |
| `s2-summarise` | `true` | `true` | `["stabil ausfiel,", "offene Nässetests.", "Während die", "verweist die FMEA auf", "Fahrdynamik-Messung"]` |
| `s2-mediate` | `true` | `true` | `["muss das ECU-Team", "zuverlässig einhalten.", "Während das TCU-Team", "die thermischen Grenzen", "weiche Übergänge anstrebt,"]` |
| `s3-negotiate` | `true` | `true` | `["sofern uns die", "am Montag vorliegen.", "Wir könnten den", "Messdaten bereits", "Prüfumfang vorziehen,"]` |
| `s3-disagree` | `true` | `true` | `["ganz überzeugt,", "am Prüfstand fehlt.", "Bei diesem Punkt", "weil die Gegenprobe", "bin ich noch nicht"]` |
| `s3-deescalate` | `true` | `true` | `["nehme ich ernst;", "ursächlich ist, bleibt offen.", "Dass der Stillstand", "ob das Gerät", "Sie belastet,"]` |
| `s3-agree` | `true` | `true` | `["Frau Demir sendet", "morgen um 16 Uhr.", "Ich fasse unsere", "die Daten bis", "Vereinbarung kurz zusammen:"]` |
| `s4-argument` (pilot, already shuffled on `5315b61`) | `true` | `true` | `["chaotisch wirken können,", "Lernvorteile deutlich.", "Obwohl Kleinfeldspiele", "überwiegen die", "ohne Struktur"]` |
| `s4-challenge` | `true` | `true` | `["dass alle anderen", "konstant geblieben sind.", "Diese Schlussfolgerung", "Einflussgrößen", "setzt stillschweigend voraus,"]` |
| `s4-present` | `true` | `true` | `["hat allerdings", "Unsere Überwachung reagiert sofort.", "Dieses Bild hilft", "eine klare Grenze:", "für das Grundprinzip,"]` |
| `s4-ethics` | `true` | `true` | `["ist eine Erprobung", "wenn der Test vorliegt.", "Angesichts des", "erst vertretbar,", "ausstehenden Nachweises"]` |
| `s5-nuance` | `true` | `true` | `["sondern unterstellt meist,", "bereits zustimmen müsste.", "Die Partikel „doch“", "dass das Gegenüber", "ersetzt keinen Beleg,"]` |
| `s5-revise` | `true` | `true` | `["bricht das System", "automatisch ab.", "Sobald die Differenz", "den aktuellen Prüflauf", "den Schwellenwert übersteigt,"]` |
| `s5-spontaneous` | `true` | `true` | `["einen Verzicht,", "schrittweise Umstellung.", "Genauer gesagt", "sondern eine", "meine ich nicht"]` |
| `s5-facilitate` | `true` | `true` | `["einvernehmlich geklärt ist,", "bis Freitag offen.", "Fassen wir zusammen:", "bleibt die Messfrage", "Während Punkt eins"]` |
| `s6-general` | `true` | `true` | `["desto stärker drosselt", "aktuelle Ladeleistung.", "Je voller", "das System die", "der Akku bereits ist,"]` |
| `s6-specialist` | `true` | `true` | `["Fehler- und Risikoanalyse,", "Bedeutung konkrete Maßnahmen.", "Die dreistufige FMEA,", "verlangt bei hoher", "also die systematische"]` |
| `s6-retention` | `true` | `true` | `["mehr Anstrengung erfordert,", "Strukturen dauerhafter.", "Gerade weil", "verankert er die", "der zeitversetzte Abruf"]` |
| `s6-checkpoint` | `true` | `true` | `["gute Belege vor,", "fehlt jedoch noch ein Urteil.", "Zwar liegen für", "über das spontane Sprechen", "das Leseverstehen bereits"]` |

---

## 6. Observed Verification Results (Post-Final-Edit)

> Skipped (`BEAT_SCREENSHOTS`-gated in non-screenshot runs) and `@Ignore`d tests are reported separately and never counted as passed.

| Check | Command | Observed result |
|---|---|---|
| Full JVM + Robolectric unit suite | `gradle :app:testDebugUnitTest` | **BUILD SUCCESSFUL** — **377 total: 343 passed, 34 skipped, 0 failed, 0 errors** across 66 suites (`23` `BEAT_SCREENSHOTS`-gated + `11` pre-existing `@Ignore`: `MigrationChainTest` 7, `VibeIconSetTest` 2, `MainActivityNavigationTest` 1, `CoachHomeScreenTest` 1). Includes `ReusableLessonRolesTest` (2/2), `UnitSessionContentIntegrityTest` (5/5), `PersonalVocabularyTest` (3/3), `PilotSessionRetentionTest` (24/24), `ReadingHighlightsTest` (6/6), `SavedWordSessionInjectionTest` (9/9). |
| Post-edit screenshot & role verification | `BEAT_SCREENSHOTS=1 gradle :app:testDebugUnitTest --tests "com.example.ui.screens.BeatPilotStageShotTest.deckAndVocabStages" --tests "com.example.ui.screens.BeatCardScreenshotTest" --tests "com.example.ui.components.ReusableLessonRolesTest"` | **BUILD SUCCESSFUL** (`deckAndVocabStages` 1/1, `BeatCardScreenshotTest` 9/9, `ReusableLessonRolesTest` 2/2). Earlier full screenshot run before `ReusableLessonRolesTest` & `microCheck` fix had 54/56 passed, with pre-existing baseline `BeatPilotStageShotTest.everyFreshQueueBeatRendersContentOrHonestEmptyState` failing on `5315b61` (dual `setContent` in WIP out-of-scope empty-session test). |
| Android Lint | `gradle :app:lintDebug` | **BUILD SUCCESSFUL** — **0 errors, 112 warnings** (`app/build/reports/lint-results-debug.html`). |

---

## 7. Work-Package Status Summary (Final Sign-Off Held by Owner)

| # | Work-package topic | Current handoff state | Notes |
|---|---|---|---|
| 10 | Reusable components (7 roles + multi-site reuse proof) | **PATCHED · LOCAL-JVM-PASSING · AWAITING-REVIEW** | All 7 roles wired across >= 2 call sites; `ReusableLessonRolesTest` passes (2/2). |
| 13 | UI polish (frame-by-frame audit + dark token alignment) | **PATCHED · LOCAL-JVM-PASSING · PENDING-DEVICE** | Component token & touch-target audit + screenshot pass complete; physical-device check remains `PENDING-DEVICE`. |
| 18 | Vocabulary (saved-word C1 QA + device checklist) | **PATCHED · LOCAL-JVM-PASSING · PENDING-DEVICE** | UI/copy audited; 11-step checklist added in `docs/qa/device-checklist.md`. |
| 20 | Media quizzes (transcript alignment + distractor explanations) | **PATCHED · LOCAL-JVM-PASSING · AWAITING-REVIEW** | Spieltrieb Ep. 96 & Funino YouTube quizzes cited & distractor-refuted; `docs/CONTENT_MAP.md` synced. |
| 25 | Quality checks (content half: reading + grammar hints + log) | **PATCHED · LOCAL-JVM-PASSING · AWAITING-REVIEW** | Reading questions, glosses, `writing`, `feedback`, `SOCIAL`, `microCheck` audited and reconciled above. |
| 29 | Cleanup (visual pass + remaining doc/token defects) | **PATCHED · LOCAL-JVM-PASSING · AWAITING-REVIEW** | Visual pass clean across pilot screenshots; stale docs fixed; out-of-scope `SessionPlayerScreen` baseline note recorded. |
| 14–15 | Cross-unit `clausePuzzle.tiles` pre-shuffle (27 decks) + confirm note | **PATCHED · LOCAL-JVM-PASSING · AWAITING-REVIEW** | All 27 decks pre-shuffled (`[2, 4, 0, 3, 1]`), `targetOrder` untouched, guarded by `UnitSessionContentIntegrityTest`. |
