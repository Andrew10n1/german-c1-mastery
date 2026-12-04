package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import com.example.audio.GermanPhonemeAnalyzer
import com.example.audio.GermanPhonemeCategory
import com.example.audio.PhonemeCategoryScore
import com.example.ui.components.PhonemeFeedbackVisualCard
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Render proof: nine phoneme categories wrap into two rows (4 Dec 2026, Instinct). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class PhonemeCategoryStripShotTest : BeatShotTestBase() {
    @Test
    fun nineCategoriesWrap() {
        val base = GermanPhonemeAnalyzer.analyzeTranscriptAndAudio("Zeit Wein Boot Hund über ich Sport", durationSecOverride = 6f)
        val scores = GermanPhonemeCategory.entries.mapIndexed { i, c ->
            PhonemeCategoryScore(c, if (i % 4 == 3) null else 55 + i * 5, 3)
        }
        val report = base.copy(overallAccuracyPercent = 72, categoryScores = scores)
        compose.setContent { GermanC1Theme { PhonemeFeedbackVisualCard(report = report, onSpeakWord = {}) } }
        settle()
        compose.onNodeWithTag("phoneme_category_strip").assertIsDisplayed()
        shot("phoneme_category_strip_nine")
    }
}
