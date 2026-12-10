package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.domain.engine.PlacementCat
import com.example.domain.engine.PlacementEngine
import com.example.domain.model.C1Pillar
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.SkillAccent
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Preview renders of the adaptive placement (8 Dec 2026): an open question with a real-source cloze
 * item, the feedback state after a wrong answer on a model-drafted item, and the result with an
 * honest band. Like PremiumPreviewShotTest it only writes PNGs (build/screenshots); not a gate.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PlacementPreviewShotTest : BeatShotTestBase() {

    private val clozeItem = PlacementEngine.PlacementItem(
        id = "wp-preview-1", pillar = C1Pillar.NOMINALISIERUNG, difficultyTier = 3,
        promptDe = "Diesen ersten Angriff konnten die Japaner aber ____ der verbesserten Verteidigung zurückschlagen.",
        options = listOf("anlässlich", "hinsichtlich", "mittels", "aufgrund"), correctIndex = 3,
        explanationDe = "Im Originalsatz steht „aufgrund“.",
        instructionDe = "Welches Wort stand im Originalsatz?", modelDrafted = false,
        sourceLabel = "de.wikipedia.org, „Mongoleninvasionen in Japan“ (CC BY-SA 4.0, Wikipedia-Autoren)",
        sourceUrl = "https://de.wikipedia.org/w/index.php?oldid=271948272"
    )

    private val draftedItem = PlacementEngine.PlacementItem(
        id = "gr_preview_1", pillar = C1Pillar.KONJUNKTIV, difficultyTier = 3,
        promptDe = "Welche Variante gibt „Sie sagt: Ich bin müde.“ als indirekte Rede wieder?",
        options = listOf("Sie sagt, sie sei müde.", "Sie sagt, sie ist müde.", "Sie sagt, sie war müde.", "Sie sagt, sie würde müde."),
        correctIndex = 0,
        explanationDe = "Konjunktiv I (sei) kennzeichnet die indirekte Rede.",
        modelDrafted = true
    )

    @Test
    fun questionOpen() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    ImmersiveBackdrop(SkillAccent.Schreiben, decor = HeroDecor.Dots) {
                        PlacementQuestionContent(
                            item = clozeItem, number = 7, progress = 0.42f, chosenOption = null, nextLabel = "Weiter",
                            onPrevious = {}, onLater = {}, onOptionChosen = {}, onNext = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        shot("placement_question_open")
    }

    @Test
    fun questionFeedbackWrong() {
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    ImmersiveBackdrop(SkillAccent.Schreiben, decor = HeroDecor.Dots) {
                        PlacementQuestionContent(
                            item = draftedItem, number = 8, progress = 0.5f, chosenOption = 1, nextLabel = "Weiter",
                            onPrevious = {}, onLater = {}, onOptionChosen = {}, onNext = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        shot("placement_question_feedback")
    }

    @Test
    fun resultAdaptive() {
        val thetas = listOf(1.1f, 0.2f, -0.1f, 0.6f, -0.7f, 0.3f, -0.4f, 0.0f)
        val pillars = C1Pillar.entries.mapIndexed { i, p ->
            val t = thetas[i]
            PlacementEngine.PlacedPillar(
                pillar = p, masteryScore = (50f + 22f * t).coerceIn(25f, 95f), confidenceSigma = 9f,
                targetDifficultyTier = 3, theta = t, standardError = 0.45f,
                band = PlacementCat.Band.forTheta(t.toDouble()),
                answered = if (i == 7) 1 else 3, correct = 2, limitedByBank = i == 0
            )
        }
        val result = PlacementEngine.PlacementResult(
            placedPillars = pillars,
            overallGrammarMastery = pillars.map { it.masteryScore }.average().toFloat(),
            calibrated = true,
            cat = PlacementCat.Summary(
                theta = 0.1f, standardError = 0.36f, band = PlacementCat.Band.B2_2, bandProbability = 0.48f,
                neighbourBand = PlacementCat.Band.C1_1,
                bandProbabilities = listOf(0.01f, 0.18f, 0.48f, 0.30f, 0.03f),
                answered = 26, realItems = 11, modelDraftedItems = 15, stopReason = PlacementCat.StopReason.BUDGET
            )
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize()) {
                    ImmersiveBackdrop(SkillAccent.Schreiben, decor = HeroDecor.Dots) {
                        PlacementResultScreen(r = result, palette = LocalVibePalette.current, onFinished = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        shot("placement_result_adaptive")
    }
}
