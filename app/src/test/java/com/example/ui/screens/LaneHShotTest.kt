package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.domain.registerladder.RegisterLadder
import com.example.domain.reviewforecast.ReviewForecastEngine
import com.example.domain.weeklyletter.WeeklyLetterComposer
import com.example.domain.weeklyletter.WeeklyLetterContext
import com.example.ui.theme.GermanC1Theme
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render proof for the five Lane H tools (3 Dec 2026, Instinct, Lane O finding 59):
 * Diktat, Fehler-Journal, Register-Leiter, Wiederhol-Prognose, Wochen-Brief.
 * Runs in the Beat card screenshots workflow (BEAT_SCREENSHOTS); PNGs land in
 * build/screenshots as lane_h_*.png.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class LaneHShotTest : BeatShotTestBase() {

    private val now = 1_764_700_000L

    @Test
    fun diktat() {
        compose.setContent {
            GermanC1Theme {
                DiktatScreen(reference = "Die Besprechung wurde auf Donnerstag verschoben.", onBack = {})
            }
        }
        shot("lane_h_diktat")
    }

    @Test
    fun fehlerJournal() {
        var records = ErrorJournalEngine.record(
            emptyList(),
            MistakeObservation(MistakeCategory.GENDER_ARTICLE, MistakeSkill.WRITING, "die Termin", "der Termin", "Kontext", 1_000L),
        )
        records = ErrorJournalEngine.record(
            records,
            MistakeObservation(MistakeCategory.GENDER_ARTICLE, MistakeSkill.SPEAKING, "die Termin", "der Termin", "", 2_000L),
        )
        compose.setContent {
            GermanC1Theme {
                FehlerJournalScreen(
                    digest = ErrorJournalEngine.digest(records, 2_000L),
                    stats = ErrorJournalEngine.stats(records),
                    onBack = {},
                )
            }
        }
        shot("lane_h_fehler_journal")
    }

    @Test
    fun registerLeiter() {
        compose.setContent { GermanC1Theme { RegisterLeiterScreen(onBack = {}) } }
        shot("lane_h_register_leiter")
    }

    @Test
    fun reviewForecast() {
        val forecast = ReviewForecastEngine.forecast(
            dueEpochSecs = List(4) { now } + List(6) { now + 86_400 * 3 },
            nowEpochSec = now,
        )
        compose.setContent { GermanC1Theme { ReviewForecastScreen(forecast = forecast, onBack = {}) } }
        shot("lane_h_review_forecast")
    }

    @Test
    fun wochenBrief() {
        val letter = WeeklyLetterComposer.compose(
            WeeklyLetterContext(
                learnerName = "Andrew",
                weekLabel = "KW 49",
                sessionsCompleted = 5,
                minutesLearned = 140,
                wordsSaved = 23,
                mistakesNew = 4,
                mistakesMastered = 2,
                topMistakeThemes = listOf("Genus"),
                nextWeekFocus = "Hörverstehen: Nachrichten",
            ),
        )
        compose.setContent { GermanC1Theme { WochenBriefScreen(letter = letter, onBack = {}) } }
        shot("lane_h_wochen_brief")
    }

    @Test
    fun werkzeugeList() {
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.padding(16.dp),
                ) { FortschrittWerkzeugeCard(onOpenTool = {}) }
            }
        }
        shot("lane_h_werkzeuge")
    }
}
