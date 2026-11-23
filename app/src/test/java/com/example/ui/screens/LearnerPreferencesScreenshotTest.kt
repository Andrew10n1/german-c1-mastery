package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlinx.coroutines.runBlocking
import com.example.data.settings.draftsDataStore
import androidx.datastore.preferences.core.edit
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Instinct, 2026-11-23: shared reduced-motion surfaces, actual rendered evidence. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LearnerPreferencesScreenshotTest : BeatShotTestBase() {
    @Test fun reducedMotionSharedSurfaces() {
        compose.setContent {
            GermanC1Theme(reducedMotion = true) {
                AmbientVibeBackdrop {
                    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text("Ä · Lerneinstellungen", color = LocalVibePalette.current.textPrimary)
                        LuxuryGlassSurface {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text("Bewegung reduzieren", color = LocalVibePalette.current.textPrimary)
                                Text("Statische Statusanzeige", color = LocalVibePalette.current.textSecondary)
                                PulsingStatusDot(color = LocalVibePalette.current.primaryAccent)
                            }
                        }
                        SegmentedPillMenu(options = listOf("Kompakt", "Ausgewogen", "Rigoros"), selectedIndex = 1, onSelect = {})
                    }
                }
            }
        }
        shot("instinct_reduced_motion_shared_surfaces")
    }

    @Test fun vocabularyIndependentProductionSurface() {
        val card = com.example.domain.model.C1VocabCard(
            "test-word", com.example.domain.model.C1Pillar.NOMEN_VERB, "in Betracht ziehen",
            "Kollokation", "neutral", "consider", "Wir ziehen eine Alternative in Betracht.",
            "", "", com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
        )
        compose.setContent {
            GermanC1Theme(reducedMotion = true) {
                AmbientVibeBackdrop {
                    com.example.ui.components.VocabularyProductionPractice(
                        card, com.example.domain.vocabulary.VocabularyMasteryStage.NEW,
                        onAssess = { _, _, _, done -> done(kotlin.Result.failure(IllegalStateException("Offline"))) },
                        onClose = {}
                    )
                }
            }
        }
        shot("instinct_vocabulary_production")
    }

    @Test fun vocabularyDraftRestoresAndCuedRecallHidesTarget() {
        val card = com.example.domain.model.C1VocabCard(
            "draft-word", com.example.domain.model.C1Pillar.NOMEN_VERB, "in Betracht ziehen",
            "Kollokation", "neutral", "consider", "", "", "",
            com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
        )
        runBlocking {
            context.draftsDataStore.edit {
                it[androidx.datastore.preferences.core.stringPreferencesKey("draft-word:context-0")] =
                    "Mein gespeicherter eigener Entwurf bleibt erhalten."
            }
        }
        compose.setContent {
            GermanC1Theme(reducedMotion = true) {
                AmbientVibeBackdrop {
                    com.example.ui.components.VocabularyProductionPractice(
                        card, com.example.domain.vocabulary.VocabularyMasteryStage.NEW,
                        onAssess = { _, _, _, done -> done(kotlin.Result.failure(IllegalStateException("Offline"))) }, onClose = {}
                    )
                }
            }
        }
        compose.onNodeWithText("Mein gespeicherter eigener Entwurf bleibt erhalten.").assertExists()
        compose.onNodeWithText("Ohne Vorlage abrufen").performClick()
        settle()
        compose.onNodeWithText("Ausdruck: in Betracht ziehen").assertDoesNotExist()
        compose.onNodeWithText("Bedeutung: consider").assertExists()
        shot("instinct_vocabulary_cued_recall")
    }

    @Test fun delayedRecallStartsWithoutTargetOrOldAnswer() {
        val card = com.example.domain.model.C1VocabCard(
            "delayed-word", com.example.domain.model.C1Pillar.NOMEN_VERB, "in Betracht ziehen",
            "Kollokation", "neutral", "consider", "", "", "",
            com.example.domain.model.VisualDiagramType.COLLOCATION_NETWORK
        )
        runBlocking {
            context.draftsDataStore.edit {
                it[androidx.datastore.preferences.core.stringPreferencesKey("delayed-word:recall")] =
                    "in Betracht ziehen"
            }
        }
        compose.setContent {
            GermanC1Theme(reducedMotion = true) {
                AmbientVibeBackdrop {
                    com.example.ui.components.VocabularyProductionPractice(
                        card, com.example.domain.vocabulary.VocabularyMasteryStage.RECOGNIZED,
                        onAssess = { _, _, _, done -> done(kotlin.Result.failure(IllegalStateException("Offline"))) },
                        onClose = {}, independentRecall = true
                    )
                }
            }
        }
        compose.onNodeWithText("Ausdruck: in Betracht ziehen").assertDoesNotExist()
        compose.onNodeWithText("in Betracht ziehen").assertDoesNotExist()
        compose.onNodeWithText("Bedeutung: consider").assertExists()
        shot("instinct_vocabulary_delayed_recall")
    }
}
