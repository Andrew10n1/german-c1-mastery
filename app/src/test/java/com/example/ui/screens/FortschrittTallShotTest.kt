package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.SonareRobolectricTestRunner
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.DemonstratedCompetency
import com.example.domain.engine.ProficiencyProfileSnapshot
import com.example.domain.model.C1SkillDomain
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for Fortschritt (12 Dec 2026): tall frames (4800dp) so the part below the fold is seen,
 * with and without practice evidence. Fixtures are test-only. PNGs: fortschritt_tall_empty_390,
 * fortschritt_tall_data_390.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h4800dp-xxhdpi")
class FortschrittTallShotTest : BeatShotTestBase() {

    private fun show(withData: Boolean) {
        val today = currentLocalEpochDay()
        val dayMs = 86_400_000L
        val now = System.currentTimeMillis()
        val types = listOf("READING_CARD", "LISTENING_CLIP", "SPEAKING_DRILL", "WRITING_TASK")
        val obs = if (!withData) emptyList() else (0 until 14).map { i ->
            LearningObservationEntity(
                observationId = "o$i", sessionId = null, taskType = types[if (i % 5 == 0) 1 else if (i % 7 == 0) 2 else 0],
                itemVersion = "v1", pillarId = null, scorePercent = 60 + i, dimensionsJson = "{}", rawEvidenceJson = "{}",
                evaluatorVersion = "t", confidence = 1f, isValid = true, validityReason = null, promptId = null,
                recordingUri = null, createdAt = now - i * 2 * dayMs
            )
        }
        val profile = if (!withData) ProficiencyProfileSnapshot(
            demonstratedCompetencies = emptyList(), retiredErrorPatterns = emptyList(),
            remainingWeaknesses = emptyList(), validScoredSkillCount = 0, generatedAt = 0L
        ) else ProficiencyProfileSnapshot(
            demonstratedCompetencies = listOf(
                DemonstratedCompetency(C1SkillDomain.READING, "Texte erschließen", 91, 9, null),
                DemonstratedCompetency(C1SkillDomain.LISTENING, "Gesprochenes verstehen", 76, 6, null),
                DemonstratedCompetency(C1SkillDomain.WRITING, "Argumentieren", 72, 2, null)
            ),
            retiredErrorPatterns = emptyList(), remainingWeaknesses = emptyList(),
            validScoredSkillCount = 3, generatedAt = 0L
        )
        val activity = if (!withData) emptyList() else listOf(
            DailyActivityEntity(today, 3, 0L), DailyActivityEntity(today - 1, 5, 0L),
            DailyActivityEntity(today - 2, 2, 0L), DailyActivityEntity(today - 4, 4, 0L)
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    FortschrittScreen(
                        proficiencyProfile = profile,
                        streakDays = if (withData) 3 else 0,
                        dailyActivity = activity,
                        learningObservations = obs,
                        minutesToday = if (withData) 12 else 0,
                        dailyGoalMinutes = 20
                    )
                }
            }
        }
        settle()
    }

    @Test fun tallEmpty() { show(false); shot("fortschritt_tall_empty_390") }

    @Test fun tallData() { show(true); shot("fortschritt_tall_data_390") }
}
