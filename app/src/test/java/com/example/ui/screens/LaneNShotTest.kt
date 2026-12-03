package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DaylightEmptyVisual
import com.example.ui.ds.DaylightRadar
import com.example.ui.ds.DsActionTile
import com.example.ui.icons.AppIcon
import com.example.ui.ds.DaylightSplitBar
import com.example.ui.ds.EmptyVisualKind
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import com.example.domain.engine.ExamSimulationEngine
import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof for lane N, text diet (3 Dec 2026, Instinct): Fortschritt, Profil, Üben and Coach after copy cuts. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneNShotTest : ScreenCoverageBase() {
    @Test fun fortschritt() = checkFortschritt("lane_n_390")
    @Test fun profile() = checkProfile("lane_n_390")
    @Test fun ueben() = checkUeben("lane_n_390")
    @Test fun coach() = checkCoach("lane_n_390")

    @Test fun emptyVisualsAndSplitBar() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    DaylightEmptyVisual(EmptyVisualKind.WORDS)
                    DaylightEmptyVisual(EmptyVisualKind.EAR)
                    DaylightEmptyVisual(EmptyVisualKind.CURVE)
                    DaylightSplitBar(listOf(70f, 40f, 80f, 15f))
                    DaylightRadar(listOf(0.8f, 0.45f, 0.6f, 0.25f, 0.7f, 0.5f))
                    DsActionTile(text = "KI-Training öffnen", icon = AppIcon.ADAPTATION, onClick = {})
                }
            }
        }
        settle()
        shot("lane_n_empty_visuals_390")
    }

    @Test fun readerDrawerInSitu() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                    ArticleContextDrawer(
                        open = true,
                        wordLookupState = com.example.ui.components.WordLookupUiState.Idle,
                        lastWord = null,
                        lastSentence = null,
                        textScale = 1f,
                        onTextScaleChange = {},
                        bookmarked = false,
                        onBookmarkToggle = {},
                        showNotes = false,
                        onToggleNotes = {},
                        notes = "",
                        onNotesChange = {},
                        immersive = false,
                        onToggleImmersive = {},
                        paperMode = false,
                        onTogglePaperMode = {},
                        sentenceTranslationState = null,
                        onTranslateSentence = null,
                        onSpeakWord = null,
                        onSaveTappedWord = {},
                        onWordTapped = { _, _ -> },
                        onClose = {}
                    )
                }
            }
        }
        settle()
        shot("lane_n_reader_drawer_390")
    }

    @Test fun examIntroInSitu() = runTestBlock {
        // 3 Dec 2026 (Instinct): the real app assembles the paper from the curriculum and never
        // emits an empty section, so the old fixture (four sections with no tasks) showed
        // "0 Aufgaben" that no real learner sees. Assemble from realistic input instead.
        val paper = ExamSimulationEngine.assemble(
            com.example.ExamSimulationEngineTest().fullInput(), nowMs = 0L
        )
        compose.setContent { GermanC1Theme { ExamIntro(paper = paper, onStart = {}, onBack = {}) } }
        settle()
        shot("lane_n_exam_intro_390")
    }

    @Test fun placementResultInSitu() = runTestBlock {
        val scores = listOf(78f, 42f, 61f, 30f, 70f, 55f)
        val r = PlacementEngine.PlacementResult(
            placedPillars = C1Pillar.values().take(6).mapIndexed { i, p ->
                PlacementEngine.PlacedPillar(pillar = p, masteryScore = scores[i], confidenceSigma = 0.5f, targetDifficultyTier = 2)
            },
            overallGrammarMastery = scores.average().toFloat(),
            calibrated = true
        )
        compose.setContent {
            GermanC1Theme { PlacementResultScreen(r = r, palette = LocalVibePalette.current, onFinished = {}) }
        }
        settle()
        shot("lane_n_placement_result_390")
    }

    @Test fun bibliothekEmptyInSitu() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                BibliothekScreen(
                    savedWords = emptyList(), savedResources = emptyList(), dueReviewCount = 0,
                    onOpenWord = { _, _, _, _ -> }, onReviewWords = {}, onOpenResource = {},
                    onOpenReadingRoom = {}, onExploreMore = {}
                )
            }
        }
        settle()
        shot("lane_n_bibliothek_empty_390")
    }

    @Test fun studioInSitu() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                StudioScreen(
                    dueReviews = 7, savedWords = 24,
                    readingPassageTitle = "Mietpreise in Berlin", readingPassageWordCount = 320,
                    onStartSpeaking = {}, onStartListening = {}, onStartReading = {}, onStartWriting = {},
                    onReviewDue = {}, onOpenExam = {}, onOpenCurriculum = {}
                )
            }
        }
        settle()
        shot("lane_n_studio_390")
    }

    @Test fun lesesaalInSitu() = runTestBlock {
        compose.setContent {
            GermanC1Theme {
                ReadingLibraryScreen(
                    wordLookupState = com.example.ui.components.WordLookupUiState.Idle,
                    onSaveTappedWord = {}, onDismissWordSheet = {},
                    onWordTapped = { _, _, _, _ -> }
                )
            }
        }
        settle()
        shot("lane_n_lesesaal_390")
    }

    // Heute streak/progress/focus redesign (3 Dec 2026, Instinct, lane N): the new
    // pieces as CoachHomeScreen wires them now, as the after frame. The matching
    // before frames (lane_n_heute_progress_before / lane_n_heute_home_before) were
    // shot on commit 14382a2.
    @Test fun heuteProgressAfter() = runTestBlock {
        val mix = com.example.data.resource.PersonalisationProfile(
            fields = mapOf("ENGINEERING_AUTOMOTIVE" to 50, "FOOTBALL_COACHING" to 50)
        ).mixLabel()
        compose.setContent {
            GermanC1Theme {
                Column(
                    Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    HeuteStreakRing(
                        streakDays = 12, minutesToday = 12, dailyGoalMinutes = 30,
                        skillsDoneToday = setOf(com.example.ui.ds.DaylightSkill.LESEN, com.example.ui.ds.DaylightSkill.HOEREN)
                    )
                    HeuteFocusPanel(focusLine = "Kasus & Rektion", mixLabel = mix)
                    MeinMixChip(label = "Mein Mix", onClick = {})
                    HeuteNextStepBlock(
                        step = heuteNextStep(
                            resumeAvailable = false, dueReviewCount = 5,
                            openMistakeCount = 0, leadMinutes = 15
                        ),
                        streakLine = null,
                        minutesLine = null
                    )
                    heuteCoachNote("Kasus & Rektion", "3 offene Fehler")?.let { note ->
                        HeuteCoachCard(note = note, onOpenCoach = {})
                    }
                }
            }
        }
        settle()
        shot("lane_n_heute_progress_after")
    }

    @Test fun heuteHomeAfter() = runTestBlock {
        val mix = com.example.data.resource.PersonalisationProfile(
            fields = mapOf("ENGINEERING_AUTOMOTIVE" to 50, "FOOTBALL_COACHING" to 50)
        ).mixLabel()
        val state = realState(returning = true)
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    CoachHomeScreen(
                        controlState = state,
                        learningObservations = emptyList(),
                        onStartSession = {},
                        personalisationMix = mix
                    )
                }
            }
        }
        settle()
        shot("lane_n_heute_home_after")
    }
}
