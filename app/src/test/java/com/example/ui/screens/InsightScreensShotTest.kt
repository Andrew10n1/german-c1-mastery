package com.example.ui.screens

import com.example.SonareRobolectricTestRunner
import com.example.data.curriculum.GrammarClozeLoader
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.FsrsPersonalizationStore
import com.example.domain.engine.HumanReviewQueue
import com.example.domain.engine.LevelHistoryStore
import com.example.domain.engine.ListeningTimeStore
import com.example.domain.engine.ProgressSeries
import com.example.domain.engine.ReviewBank
import com.example.domain.engine.ReviewItem
import com.example.domain.engine.ReviewLine
import com.example.domain.engine.SpeakingProgress
import com.example.domain.engine.SpeakingProgress.Dimension
import com.example.domain.engine.SpeakingProgress.Kind
import com.example.domain.errorjournal.ErrorJournalEngine
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeRecord
import com.example.domain.errorjournal.MistakeSkill
import com.example.domain.errorjournal.WeakSpotQueue
import com.example.domain.model.PrioritizedRepoUnit
import com.example.domain.model.RoadmapStageGroup
import com.example.domain.reviewforecast.ReviewForecastEngine
import com.example.domain.weeklyletter.WeeklyLetterComposer
import com.example.domain.weeklyletter.WeeklyLetterContext
import com.example.ui.theme.GermanC1Theme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.TimeZone
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render evidence for the learner-insight screens (11 Dec 2026, premium redesign): Schwachstellen, Fehler-Journal, Grammatik
 * fällig, Wiederhol-Prognose, Wochen-Brief, Roadmap, Problemwörter, Inhalte prüfen, Verlauf (charts + Sprechen) and the
 * Fortschritt rhythm and trend sections, each with its empty / loading states where they exist. Fixtures are test data only.
 * Tall viewport on purpose (the screens scroll); the "fold" tests use a phone-height viewport. Runs with BEAT_SCREENSHOTS.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1500dp-xxhdpi")
class InsightScreensShotTest : BeatShotTestBase() {

    private val now = 1_764_700_000L
    private val day = ProgressSeries.DAY_MS
    private val nowMs = 20_795L * day + 12 * 3_600_000L

    private fun records(): List<MistakeRecord> {
        var r = emptyList<MistakeRecord>()
        fun add(c: MistakeCategory, s: MistakeSkill, w: String, ok: String, times: Int) = repeat(times) { i ->
            r = ErrorJournalEngine.record(r, MistakeObservation(c, s, w, ok, if (i == 0) "Ich habe mit dem Freundin gesprochen." else "", 1_000_000L - 100L + i))
        }
        add(MistakeCategory.CASE_ENDING, MistakeSkill.WRITING, "mit dem Freundin", "mit der Freundin", 5)
        add(MistakeCategory.GENDER_ARTICLE, MistakeSkill.SPEAKING, "die Termin", "der Termin", 3)
        add(MistakeCategory.GENDER_ARTICLE, MistakeSkill.WRITING, "die Termin", "der Termin", 1)
        add(MistakeCategory.WORD_ORDER, MistakeSkill.QUIZ, "weil ich bin müde", "weil ich müde bin", 2)
        add(MistakeCategory.SPELLING, MistakeSkill.WRITING, "Rhytmus", "Rhythmus", 2)
        return r
    }

    @Test fun schwachstellen() {
        val groups = WeakSpotQueue.build(records(), emptyList(), 1_000_000L)
        compose.setContent { GermanC1Theme { SchwachstellenScreen(groups = groups, onBack = {}) } }
        shot("insight_schwachstellen")
    }

    @Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
    @Test fun schwachstellenFold() {
        val groups = WeakSpotQueue.build(records(), emptyList(), 1_000_000L)
        compose.setContent { GermanC1Theme { SchwachstellenScreen(groups = groups, onBack = {}) } }
        shot("insight_schwachstellen_fold")
    }

    @Test fun schwachstellenEmpty() {
        compose.setContent { GermanC1Theme { SchwachstellenScreen(groups = emptyList(), onBack = {}) } }
        shot("insight_schwachstellen_empty")
    }

    @Test fun fehlerJournal() {
        val rec = records()
        compose.setContent {
            GermanC1Theme { FehlerJournalScreen(ErrorJournalEngine.digest(rec, 1_000_000L), ErrorJournalEngine.stats(rec), onBack = {}) }
        }
        shot("insight_fehler_journal")
    }

    @Test fun fehlerJournalEmpty() {
        compose.setContent {
            GermanC1Theme { FehlerJournalScreen(ErrorJournalEngine.digest(emptyList(), 0L), ErrorJournalEngine.stats(emptyList()), onBack = {}) }
        }
        shot("insight_fehler_journal_empty")
    }

    @Test fun grammarDue() {
        val items = GrammarClozeLoader.load(context)
        val data = GrammarFaelligData(items, emptyMap(), setOf("konjunktiv2"), 1_800_000_000_000L)
        compose.setContent { GermanC1Theme { GrammarFaelligScreen(data = data, onBack = {}, onRoundFinished = {}) } }
        shot("insight_grammar_faellig")
    }

    @Test fun grammarLoading() {
        compose.setContent { GermanC1Theme { GrammarFaelligScreen(data = null, onBack = {}, onRoundFinished = {}) } }
        shot("insight_grammar_loading")
    }

    @Test fun grammarUnavailable() {
        val data = GrammarFaelligData(emptyList(), emptyMap(), emptySet(), 1_800_000_000_000L)
        compose.setContent { GermanC1Theme { GrammarFaelligScreen(data = data, onBack = {}, onRoundFinished = {}) } }
        shot("insight_grammar_unavailable")
    }

    @Test fun forecast() {
        val forecast = ReviewForecastEngine.forecast(
            dueEpochSecs = List(14) { now } + List(9) { now + 86_400 } + List(40) { now + 86_400 * 2 } + List(6) { now + 86_400 * 4 },
            nowEpochSec = now,
        )
        compose.setContent { GermanC1Theme { ReviewForecastScreen(forecast = forecast, onBack = {}) } }
        shot("insight_forecast")
    }

    @Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
    @Test fun forecastFold() {
        val forecast = ReviewForecastEngine.forecast(
            dueEpochSecs = List(14) { now } + List(9) { now + 86_400 } + List(40) { now + 86_400 * 2 } + List(6) { now + 86_400 * 4 },
            nowEpochSec = now,
        )
        compose.setContent { GermanC1Theme { ReviewForecastScreen(forecast = forecast, onBack = {}) } }
        shot("insight_forecast_fold")
    }

    @Test fun forecastEmpty() {
        val forecast = ReviewForecastEngine.forecast(dueEpochSecs = emptyList(), nowEpochSec = now)
        compose.setContent { GermanC1Theme { ReviewForecastScreen(forecast = forecast, onBack = {}) } }
        shot("insight_forecast_empty")
    }

    @Test fun wochenBrief() {
        val letter = WeeklyLetterComposer.compose(
            WeeklyLetterContext(
                learnerName = "Andrew", weekLabel = "KW 49", sessionsCompleted = 5, minutesLearned = 140, wordsSaved = 23,
                mistakesNew = 4, mistakesMastered = 2, topMistakeThemes = listOf("Genus"), nextWeekFocus = "Hörverstehen: Nachrichten",
            ),
        )
        compose.setContent { GermanC1Theme { WochenBriefScreen(letter = letter, onBack = {}) } }
        shot("insight_wochen_brief")
    }

    @Test fun roadmap() {
        val units = repo.getAllRepoUnits().take(8)
        val prioritized = units.mapIndexed { i, u ->
            PrioritizedRepoUnit(u, 50, 0f, false, 1, false, false, false, false, if (i < 3) 4 else if (i == 3) 2 else 0, "")
        }
        val stages = prioritized.groupBy { it.unit.stage }.entries.sortedBy { it.key }.map { (idx, list) ->
            RoadmapStageGroup(idx, list.first().unit.stageTitle, 50, false, list)
        }
        val state = ExamStageTestState.controlState(listOf(ExamStageTestState.leadBeat()), minutesToday = 5, goalMinutes = 20)
            .copy(stagesRoadmap = stages)
        compose.setContent { GermanC1Theme { RoadmapPathScreen(controlState = state, onStartCurrentUnit = {}) } }
        shot("insight_roadmap")
    }

    @Test fun roadmapEmpty() {
        val state = ExamStageTestState.controlState(listOf(ExamStageTestState.leadBeat()), minutesToday = 0, goalMinutes = 20)
        compose.setContent { GermanC1Theme { RoadmapPathScreen(controlState = state, onStartCurrentUnit = {}) } }
        shot("insight_roadmap_empty")
    }

    @Test fun leech() {
        val cards = listOf(
            LeechCardUi("c1", "nachvollziehen", "to comprehend", "Das kann ich gut nachvollziehen.", "Trennbar.", 6, 1),
            LeechCardUi("c2", "beanspruchen", "to claim, to demand", "Er beansprucht viel Platz.", "", 4, 2),
            LeechCardUi("c3", "veranlassen", "to cause, to arrange", "Sie veranlasste die Prüfung.", "Nicht mit „veranstalten“ verwechseln.", 5, 0),
        )
        compose.setContent { GermanC1Theme { LeechRemediationScreen(cards, { _, _ -> }, {}, {}) } }
        shot("insight_leech")
    }

    @Test fun leechEmpty() {
        compose.setContent { GermanC1Theme { LeechRemediationScreen(emptyList(), { _, _ -> }, {}, {}) } }
        shot("insight_leech_empty")
    }

    @Test fun leechLoading() {
        compose.setContent { GermanC1Theme { LeechRemediationScreen(null, { _, _ -> }, {}, {}) } }
        shot("insight_leech_loading")
    }

    private fun reviewUi(today: List<ReviewItem>, done: Int) =
        HumanReviewUi(today, done, 5, HumanReviewQueue.Progress(623, 12, 1), HumanReviewQueue.Progress(162, 3, 0), null, 1)

    @Test fun humanReview() {
        val item = ReviewItem(
            "fixture_gr_1", ReviewBank.GRAMMAR, "Verben mit festen Präpositionen",
            listOf(
                ReviewLine("Aufgabe", "Er hat sich ___ das Stipendium beworben."), ReviewLine("Richtig", "um", emphasis = true),
                ReviewLine("Falsch", "auf · zu · an"), ReviewLine("Erklärung", "Bewerben verlangt um + Akkusativ.")
            )
        )
        compose.setContent { GermanC1Theme { HumanReviewScreen(reviewUi(listOf(item), 2), { _, _ -> }, {}, {}) } }
        shot("insight_human_review")
    }

    @Test fun humanReviewDone() {
        compose.setContent { GermanC1Theme { HumanReviewScreen(reviewUi(emptyList(), 5), { _, _ -> }, {}, {}) } }
        shot("insight_human_review_done")
    }

    private fun tmpDir() = File.createTempFile("verlauf", "dir").let { it.delete(); it.mkdirs(); it }

    @Test fun verlauf() {
        val files = tmpDir()
        val fsrs = FsrsPersonalizationStore(File(files, "fsrs"))
        for (c in 1..12) {
            fsrs.appendReview("c$c", nowMs - 20 * day, 3)
            fsrs.appendReview("c$c", nowMs - 9 * day, 3)
            fsrs.appendReview("c$c", nowMs - 1 * day, if (c % 4 == 0) 1 else 3)
        }
        val prog = File(files, "progress")
        ListeningTimeStore(prog).apply { add(20_794, 1200); add(20_788, 900); add(20_780, 600); add(20_773, 1500) }
        LevelHistoryStore(prog).apply {
            append(nowMs - 14 * day, -0.2, 0.3, "B2.2", true)
            append(nowMs, 0.4, 0.3, "C1.1", true)
        }
        fun a(daysAgo: Int, acc: Double, wpm: Double? = null) = SpeakingProgress.Attempt(
            nowMs - daysAgo * day, Kind.RETELL, "k$daysAgo", listOfNotNull(Dimension.ACCURACY to acc, wpm?.let { Dimension.TEMPO to it }).toMap()
        )
        val speaking = SpeakingProgress.summarize(listOf(a(1, 80.0, 120.0), a(9, 70.0), a(16, 60.0), a(23, 55.0)), nowMs, TimeZone.getTimeZone("UTC"))
        val data = VerlaufData.load(files, nowMs, TimeZone.getTimeZone("UTC")).copy(speaking = speaking)
        compose.setContent { GermanC1Theme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding20()) { VerlaufContent(data) } } }
        shot("insight_verlauf")
    }

    @Test fun verlaufEmpty() {
        val data = VerlaufData.load(tmpDir(), nowMs, TimeZone.getTimeZone("UTC"))
        compose.setContent { GermanC1Theme { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding20()) { VerlaufContent(data) } } }
        shot("insight_verlauf_empty")
    }

    @Test fun verlaufLoading() {
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding20()) {
                    InsightLoading(label = "Verlauf wird geladen.", tag = "verlauf_loading")
                }
            }
        }
        shot("insight_loading")
    }

    @Test fun verlaufError() {
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding20()) {
                    InsightError(
                        title = "Der Verlauf lässt sich nicht laden.",
                        body = "Die gespeicherten Lernspuren konnten nicht gelesen werden. Deine Daten sind unverändert.",
                        onRetry = {},
                    )
                }
            }
        }
        shot("insight_error")
    }

    @Test fun rhythmAndTrend() {
        val today = currentLocalEpochDay()
        val activity = listOf(
            DailyActivityEntity(today, 3, 0L), DailyActivityEntity(today - 1, 5, 0L), DailyActivityEntity(today - 2, 2, 0L),
            DailyActivityEntity(today - 3, 4, 0L), DailyActivityEntity(today - 5, 1, 0L),
        )
        val weekMs = 7 * 86_400_000L
        val t = System.currentTimeMillis()
        val obs = listOf(58, 62, 61, 66, 71, 69, 74, 78).mapIndexed { i, score ->
            LearningObservationEntity(
                observationId = "o$i", sessionId = null, taskType = "READING_CARD", itemVersion = "v1", pillarId = null,
                scorePercent = score, dimensionsJson = "{}", rawEvidenceJson = "{}", evaluatorVersion = "t", confidence = 1f,
                isValid = true, validityReason = null, promptId = null, recordingUri = null, createdAt = t - (7 - i) * weekMs,
            )
        }
        compose.setContent {
            GermanC1Theme {
                androidx.compose.foundation.layout.Column(
                    androidx.compose.ui.Modifier.padding20(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(24.dp),
                ) {
                    StreakCalendarCard(streakDays = 4, dailyActivity = activity)
                    ProficiencyTrendCard(obs)
                }
            }
        }
        shot("insight_rhythm_trend")
    }
}

private fun androidx.compose.ui.Modifier.padding20() = this.then(
    androidx.compose.ui.Modifier
        .background(com.example.ui.ds.SonareColor.Canvas)
        .padding(20.dp)
)
