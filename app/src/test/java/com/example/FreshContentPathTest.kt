package com.example

import android.content.Context
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.CachedArticleBodyEntity
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.LiveTextPool
import com.example.data.resource.ResourceOrigin
import com.example.domain.engine.ArticleExerciseKind
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.GrammarPatternStore
import com.example.domain.engine.LearnerTextSignals
import com.example.domain.engine.ResourceHarvestPlanner
import com.example.domain.engine.ResourceRoiRanker
import com.example.domain.engine.SessionExercisePicker
import com.example.domain.engine.StintSequenceOptimizer
import com.example.domain.model.C1Pillar
import com.example.ui.screens.FreshContentWiring
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

/**
 * Fresh-content path (14 Dec 2026): a harvested article body (stored the way ResourceHarvestWorker stores it) reaches the
 * daily text slot, ranked by the learner's need, and can be turned into exercises. No network: the fetch step is replaced by a
 * fixture row written through the same DAO. The two bodies below are TEST FIXTURES (plain prose for the rule-based extractor),
 * not learner content; nothing here is shipped in the app.
 */
@RunWith(SonareRobolectricTestRunner::class)
class FreshContentPathTest {

    private val prepFixture = listOf(
        "Der Verein arbeitet seit dem Frühjahr mit einem neuen Konzept an der Entwicklung des gesamten Quartiers.",
        "Die Bewohner sprachen bei einem Treffen im Rathaus offen über ihre Sorgen und Wünsche für die Zukunft.",
        "Viele Familien kamen aus dem Umland, um sich über die geplanten Veränderungen in der Nachbarschaft zu informieren.",
        "Die Stadtverwaltung stellte das Projekt nach einer langen Diskussion in einer öffentlichen Sitzung des Rates vor.",
        "Der Bürgermeister kämpft gegen den Widerstand einiger Anwohner, die den Lärm der Baustellen fürchten und klagen wollen.",
        "Am Ende stimmten die meisten Mitglieder ohne einen einzigen Einwand für den neuen Plan der Verwaltung.",
        "Mit dem Geld des Landes sollen zunächst die Spielplätze und später auch die Radwege erneuert werden.",
        "Die Arbeiten beginnen voraussichtlich zu einem Zeitpunkt, an dem die meisten Schulen bereits Ferien haben."
    ).joinToString("\n")

    private val connectorFixture = listOf(
        "Die Stadt investiert weiter in den Ausbau der Radwege, obwohl die Haushaltslage seit Jahren angespannt bleibt.",
        "Trotzdem entschied sich die Mehrheit der Bürger am Ende für den Bau der neuen Brücke über den Fluss.",
        "Viele Pendler fahren inzwischen lieber Fahrrad, weil die Busse in den Morgenstunden häufig überfüllt sind.",
        "Deshalb fordern die Verbände nun schnellere Entscheidungen und klare Zuständigkeiten in der Verwaltung.",
        "Die Planung dauerte lange, nachdem die ersten Gutachten erhebliche Mängel an den alten Brücken festgestellt hatten.",
        "Allerdings warnen Fachleute davor, die Kosten für die Pflege der neuen Wege zu unterschätzen.",
        "Die Politik will handeln, sobald die neuen Zahlen des Landesamtes vorliegen und geprüft worden sind.",
        "Außerdem sollen die Anwohner künftig früher erfahren, wann und wo gebaut wird."
    ).joinToString("\n")

    private lateinit var db: AppDatabase
    private val ranks = mapOf("dummy" to 1)

    @Before fun setUp() {
        LiveTextPool.clear()
        FeatureFlags.resetOverrides()
        val context = RuntimeEnvironment.getApplication() as Context
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .setTransactionExecutor(Executors.newSingleThreadExecutor())
            .allowMainThreadQueries()
            .build()
    }

    @After fun tearDown() {
        db.close()
        LiveTextPool.clear()
        FeatureFlags.resetOverrides()
    }

    private fun store(url: String, source: String, body: String) = runBlocking {
        db.cachedArticleDao().save(CachedArticleBodyEntity(url = url, title = "Fixture $url", sourceName = source, body = body, noticeDe = ""))
    }

    /** What MainViewModel.warmLiveTextPool does with the cache, minus the level estimate: DAO -> candidates. */
    private fun candidatesFromCache() = runBlocking {
        val dao = db.cachedArticleDao()
        dao.getMany(dao.cachedUrls()).map { FreshContentWiring.candidateFor(it, band = null) }
    }

    @Test fun harvestedBodyReachesTheDailyTextSlotAndYieldsExercises() {
        store("https://example.org/fresh", "Quelle A", prepFixture)
        val candidates = candidatesFromCache()
        assertEquals("artikel:https://example.org/fresh", candidates.single().id)

        val signals = LearnerTextSignals(dueGrammarKinds = mapOf(ArticleExerciseKind.PREPOSITION to 3))
        LiveTextPool.updateRanked(candidates, ranks, signals)
        val today = LiveTextPool.attachmentFor(20_100L)
        assertNotNull("the harvested text must be offered as today's text", today)
        assertEquals("artikel:https://example.org/fresh", today!!.id)

        val exercises = LiveTextPool.exercisesFor(
            today.text, SessionExercisePicker.default(ranks, setOf(ArticleExerciseKind.PREPOSITION)), 3
        )
        assertTrue("a harvested text must produce rule-made exercises", exercises.isNotEmpty())
        assertTrue(exercises.all { it.kind == ArticleExerciseKind.PREPOSITION })

        // The plan stamps the card on the reading beat, else the first beat (the last hop is covered in LiveTextPoolTest).
        val beat = DailySessionBeat(
            id = "b", sectorNumber = 0, beatType = DailyBeatType.ADAPTIVE_PROBE_BURST, title = "b",
            controllerReason = "r", estimatedMinutes = 5, targetPillar = C1Pillar.RHETORIK
        )
        assertEquals(0, StintSequenceOptimizer.chooseTextBeatIndex(listOf(beat), hasText = today != null))
    }

    @Test fun dueGrammarPatternsDecideWhichHarvestedTextWinsToday() {
        store("https://example.org/prep", "Quelle A", prepFixture)
        store("https://example.org/conn", "Quelle B", connectorFixture)
        val candidates = candidatesFromCache()

        LiveTextPool.updateRanked(candidates, ranks, LearnerTextSignals(dueGrammarKinds = mapOf(ArticleExerciseKind.CONNECTOR to 6)))
        assertEquals("artikel:https://example.org/conn", LiveTextPool.attachmentFor(20_100L)!!.id)

        LiveTextPool.clear()
        LiveTextPool.updateRanked(candidates, ranks, LearnerTextSignals(dueGrammarKinds = mapOf(ArticleExerciseKind.PREPOSITION to 6)))
        assertEquals("artikel:https://example.org/prep", LiveTextPool.attachmentFor(20_100L)!!.id)
    }

    @Test fun errorJournalAndDueGrammarAddUpInTheNeed() {
        val journalOnly = ResourceRoiRanker.need(
            LearnerTextSignals(errorCategoryCounts = mapOf(com.example.domain.errorjournal.MistakeCategory.GRAMMAR to 2))
        )
        val both = ResourceRoiRanker.need(
            LearnerTextSignals(
                errorCategoryCounts = mapOf(com.example.domain.errorjournal.MistakeCategory.GRAMMAR to 2),
                dueGrammarKinds = mapOf(ArticleExerciseKind.CONNECTOR to 3)
            )
        )
        assertEquals(2.0, journalOnly.getValue(ArticleExerciseKind.CONNECTOR), 1e-9)
        assertEquals(2.0 + 3 * ResourceRoiRanker.DUE_GRAMMAR_WEIGHT, both.getValue(ArticleExerciseKind.CONNECTOR), 1e-9)
        assertEquals(journalOnly.getValue(ArticleExerciseKind.PREPOSITION), both.getValue(ArticleExerciseKind.PREPOSITION), 1e-9)
        // Without the new evidence the need is exactly what it was.
        assertEquals(ResourceRoiRanker.need(LearnerTextSignals()), ResourceRoiRanker.need(LearnerTextSignals(dueGrammarKinds = emptyMap())))
    }

    @Test fun grammarPatternIdsMapToTheKindThatPractisesThem() {
        assertEquals(ArticleExerciseKind.CONNECTOR, ResourceRoiRanker.kindForPattern("konnektor_konzessiv"))
        assertEquals(ArticleExerciseKind.PREPOSITION, ResourceRoiRanker.kindForPattern("praep_dativ"))
        assertEquals(ArticleExerciseKind.GAP, ResourceRoiRanker.kindForPattern("konjunktiv2"))
        assertEquals(
            mapOf(ArticleExerciseKind.CONNECTOR to 2, ArticleExerciseKind.PREPOSITION to 1),
            ResourceRoiRanker.dueGrammarKinds(listOf("konnektor_kausal", "konnektor_temporal", "praep_genitiv"))
        )
    }

    @Test fun switchOffMeansNoNewEvidence() {
        val context = RuntimeEnvironment.getApplication() as Context
        val dir = File(context.filesDir, "fsrs").also { it.mkdirs() }
        // A pattern reviewed (all wrong) 60 days ago is due today.
        val now = System.currentTimeMillis()
        GrammarPatternStore(dir).recordRound("konnektor_konzessiv", 0, 4, now - 60L * 86_400_000L)

        FeatureFlags.override(Feature.NEED_BASED_CONTENT, false)
        assertTrue(FreshContentWiring.dueGrammarKinds(context, now).isEmpty())
        assertTrue(FreshContentWiring.harvestSourceAccuracy(context).isEmpty())

        FeatureFlags.override(Feature.NEED_BASED_CONTENT, true)
        assertEquals(1, FreshContentWiring.dueGrammarKinds(context, now)[ArticleExerciseKind.CONNECTOR])
    }

    @Test fun backgroundHarvestFetchesProductiveSourcesFirstAndSkipsCachedUrls() {
        fun res(id: String, source: String) = GermanLearningResource(
            id = id, title = "T $id", sourceName = source, url = "https://example.org/$id", format = GermanResourceFormat.ARTICLE,
            summaryDe = "", publishedAt = null, relatedSkills = emptySet(), accessNoteDe = "",
            origin = ResourceOrigin.LIVE_FEED, preferOriginal = false
        )
        val live = listOf(res("e1", "Easy"), res("h1", "Hard"), res("n1", "New"), res("p1", "Good"), res("p2", "Good"))
        val accuracy = mapOf("Easy" to 0.97, "Hard" to 0.2, "Good" to 0.7)
        val picks = ResourceHarvestPlanner.select(live, setOf("https://example.org/p2"), max = 4, sourceAccuracy = accuracy).map { it.id }
        assertEquals(listOf("p1", "n1", "e1", "h1"), picks)
        // No evidence: the order is exactly the feed round-robin as before.
        assertEquals(
            ResourceHarvestPlanner.select(live, emptySet(), max = 5).map { it.id },
            ResourceHarvestPlanner.select(live, emptySet(), max = 5, sourceAccuracy = emptyMap()).map { it.id }
        )
        assertFalse(picks.contains("p2"))
    }
}
