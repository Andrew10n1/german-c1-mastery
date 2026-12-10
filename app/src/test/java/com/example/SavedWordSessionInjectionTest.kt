package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.SavedWordSenseEntity
import com.example.data.local.SrsCardStateEntity
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.SavedWordSessionInjection
import com.example.domain.model.C1Pillar
import com.example.domain.model.VisualDiagramType
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Item 23 follow-up: vocabulary the learner explicitly saved must enter the shared
 * session SRS queue, so future practice actually resurfaces it. Before this hook,
 * saved words were reviewed only on the Profile screen and never reached the
 * adaptive queue.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class SavedWordSessionInjectionTest {
    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        controller = DiagnosticController(
            db.diagnosticDao(),
            C1CurriculumRepository(context),
            savedVocabularyDao = db.savedVocabularyDao(),
            geminiService = GeminiC1Service()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun savedWord(
        id: String = "saved-word:test-erhalt",
        word: String = "Erhalt"
    ) = SavedWordSenseEntity(
        id = id,
        senseKey = "erhalt|bedeutung|english",
        word = word,
        lemma = word,
        meaningDe = "das Bewahren",
        translation = "preservation",
        targetLanguage = "English",
        registerDe = "gehoben",
        exampleDe = "Der Erhalt der Waelder ist wichtig.",
        contextSentence = "Der Erhalt der Waelder ist wichtig.",
        sourceTitle = "Deutschlandfunk",
        sourceUrl = "https://www.deutschlandfunk.de/article",
        provenance = "AI_CONTEXTUAL_GLOSS_V1",
        createdAt = 1L
    )

    @Test
    fun `mapping keeps saved-word identity and honest provenance`() {
        val card = SavedWordSessionInjection.practiceCard(savedWord())
        // The saved-word id is preserved so the queue card shares the SRS state the
        // Profile self-review path already writes under the same key.
        assertEquals("saved-word:test-erhalt", card.id)
        assertEquals("Erhalt", card.expression)
        assertEquals("preservation", card.meaningEn)
        // Saved by the learner, never AI-generated: no AI priority boost.
        assertFalse(card.isAiGenerated)
        // Closest vocabulary pillar; an attribution approximation, documented in the mapper.
        assertEquals(C1Pillar.NOMEN_VERB, card.pillar)
        assertEquals(VisualDiagramType.COLLOCATION_NETWORK, card.diagramType)
    }

    @Test
    fun `saved words join the session SRS queue as due new cards`() = runTest {
        val word = savedWord()
        db.savedVocabularyDao().insert(word)
        // Seeds config and pillar mastery on a fresh database.
        controller.recordPilotSectionCheckpoint("unit_seed", 1)

        val state = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )

        val queued = state.orderedSrsCards.firstOrNull { it.card.id == word.id }
        assertNotNull("saved word must appear in the session SRS queue", queued)
        val card = requireNotNull(queued)
        assertNull(card.state)
        assertTrue("a never-reviewed saved word is due for introduction", card.isDue)
    }

    @Test
    fun `queue card shares the SRS state written by the profile review path`() = runTest {
        val word = savedWord()
        db.savedVocabularyDao().insert(word)
        // The Profile self-review persists its schedule under the saved-word id.
        db.savedVocabularyDao().schedule(
            SrsCardStateEntity(
                cardId = word.id,
                stabilityDays = 6f,
                difficulty = 4f,
                repetitions = 2,
                lapses = 0,
                nextReviewAt = System.currentTimeMillis() + 86_400_000L,
                lastQuality = 4,
                lastReviewedAt = System.currentTimeMillis()
            )
        )
        controller.recordPilotSectionCheckpoint("unit_seed", 1)

        val state = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )

        val queued = state.orderedSrsCards.firstOrNull { it.card.id == word.id }
        assertNotNull(queued)
        val card = requireNotNull(queued)
        assertNotNull("one schedule per saved sense, never a forked one", card.state)
        assertEquals(2, card.state!!.repetitions)
    }

    @Test
    fun `empty saved vocabulary leaves the queue unchanged`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_seed", 1)
        val state = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            savedWords = emptyList()
        )
        assertTrue(state.orderedSrsCards.none { it.card.id.startsWith("saved-word:") })
    }

    @Test
    fun `saved-word review keeps shared scheduling but stays out of pillar metrics`() = runTest {
        val word = savedWord()
        db.savedVocabularyDao().insert(word)
        controller.recordPilotSectionCheckpoint("unit_seed", 1)
        val masteryBefore = db.diagnosticDao().getAllPillarMasteryOnce()
            .map { it.pillarId to it.masteryScore }.sortedBy { it.first }

        val card = SavedWordSessionInjection.practiceCard(word)
        controller.recordSrsReview(card, 1) // a lapse is the worst case for attribution

        // Shared SRS scheduling stays intact under the saved-word id.
        val schedule = db.diagnosticDao().getSrsState(word.id)
        assertNotNull(schedule)
        assertEquals(1, schedule!!.repetitions)

        // The lapse stays a repair signal, but in the neutral taxonomy bucket.
        val mistake = db.diagnosticDao().getMistakeByKey("vocab_${word.id}")
        assertNotNull(mistake)
        assertEquals(SavedWordSessionInjection.PERSONAL_VOCABULARY_PILLAR_ID, mistake!!.pillarId)

        // No pillar mastery moved: persistLearningObservation's pillar == null lane
        // records evidence without a mastery update.
        val masteryAfter = db.diagnosticDao().getAllPillarMasteryOnce()
            .map { it.pillarId to it.masteryScore }.sortedBy { it.first }
        assertEquals(masteryBefore, masteryAfter)

        // Real vocabulary evidence is preserved: valid scored observation, VOCABULARY
        // skill, null pillar, explicit provenance marker.
        val observation = db.diagnosticDao().getValidObservationsForTask("SRS_RECALL").single()
        assertNull(observation.pillarId)
        assertEquals("VOCABULARY", observation.skillId)
        assertTrue(observation.dimensionsJson.contains("personalVocabulary"))

        // Per-pillar aggregation sees nothing: NOMEN_VERB keeps zero unresolved mistakes,
        // so its ROI/urgency cannot be inflated, while the global repair list keeps the lapse.
        val controlState = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )
        assertEquals(
            0,
            controlState.pillarSnapshots.first { it.pillar == C1Pillar.NOMEN_VERB }.unresolvedMistakesCount
        )
        assertTrue(controlState.unresolvedMistakes.any { it.sourceItemId == word.id })
    }

    @Test
    fun `curriculum cards keep their pillar attribution`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_seed", 1)
        val card = C1CurriculumRepository(ApplicationProvider.getApplicationContext<Context>())
            .getAllVocabCards().first()
        controller.recordSrsReview(card, 1)

        val mistake = db.diagnosticDao().getMistakeByKey("vocab_${card.id}")
        assertNotNull(mistake)
        assertEquals(card.pillar.id, mistake!!.pillarId)

        val observation = db.diagnosticDao().getValidObservationsForTask("SRS_RECALL").single()
        assertEquals(card.pillar.id, observation.pillarId)
        assertTrue(!observation.dimensionsJson.contains("personalVocabulary"))
    }

    private suspend fun buildStateForModuleOffer() = controller.buildMasterControlState(
        pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
        errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
        srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
        recentLogs = db.diagnosticDao().getRecentLogsOnce(),
        configEntity = db.diagnosticDao().getControllerConfigOnce(),
        mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
        savedWords = db.savedVocabularyDao().getAllOnce()
    )

    @Test
    fun `slice driven only by due saved words offers no curriculum module`() = runTest {
        // Due saved words outrank every new curriculum card and fill the whole slice.
        val words = (0 until 3).map { i ->
            savedWord(id = "saved-word:due-$i", word = "Erhalt$i").copy(senseKey = "due-$i")
        }
        val past = System.currentTimeMillis() - 86_400_000L
        words.forEach { word ->
            db.savedVocabularyDao().insert(word)
            db.savedVocabularyDao().schedule(
                SrsCardStateEntity(word.id, 2f, 4f, 1, 0, past, 3, past)
            )
        }
        controller.recordPilotSectionCheckpoint("unit_seed", 1)

        val beat = buildStateForModuleOffer().availableSessionBeats.first { it.id == "beat_srs_0" }
        assertTrue(beat.srsCards.isNotEmpty())
        assertTrue(beat.srsCards.all { it.card.id.startsWith("saved-word:") })
        // Placeholder taxonomy still labels the beat (display unchanged, "Eigenes Wort"
        // stays the truthful card label), but it must not offer the unrelated module.
        assertEquals(C1Pillar.NOMEN_VERB, beat.targetPillar)
        assertTrue(!beat.offersCurriculumModule)
    }

    @Test
    fun `slice with a genuine curriculum card of the target pillar keeps the module offer`() = runTest {
        val curriculum = C1CurriculumRepository(ApplicationProvider.getApplicationContext<Context>())
        val genuine = curriculum.getAllVocabCards().first { it.pillar == C1Pillar.NOMEN_VERB }
        val words = (0 until 2).map { i ->
            savedWord(id = "saved-word:mix-$i", word = "Gemisch$i").copy(senseKey = "mix-$i")
        }
        val past = System.currentTimeMillis() - 86_400_000L
        words.forEach { word ->
            db.savedVocabularyDao().insert(word)
            db.savedVocabularyDao().schedule(
                SrsCardStateEntity(word.id, 2f, 4f, 1, 0, past, 3, past)
            )
        }
        // Identical due state: all three cards tie on priority, the stable sort keeps
        // them in the slice together, and the genuine card justifies the offer.
        db.diagnosticDao().upsertSrsState(
            SrsCardStateEntity(genuine.id, 2f, 4f, 1, 0, past, 3, past)
        )
        controller.recordPilotSectionCheckpoint("unit_seed", 1)

        val beat = buildStateForModuleOffer().availableSessionBeats.first { it.id == "beat_srs_0" }
        assertTrue(beat.srsCards.any { it.card.id == genuine.id })
        assertTrue(beat.offersCurriculumModule)
    }

    @Test
    fun `due scheduled cards always rank above every new introduction`() = runTest {
        // Structural invariant, not a numeric coincidence: a scheduled card due NOW
        // (weakest due case: retrievability at the 90 percent edge, no lapses) must
        // precede every unseen introduction, however strong its frequency boost.
        // A max-boost introduction ties a forgetting-edge review at exactly 48 when
        // the invariant is only a numeric cap; the tiered comparator removes that.
        val word = savedWord(id = "saved-word:due-order", word = "Reihenfolge").copy(senseKey = "due-order")
        val past = System.currentTimeMillis() - 86_400_000L
        db.savedVocabularyDao().insert(word)
        db.savedVocabularyDao().schedule(SrsCardStateEntity(word.id, 2f, 4f, 1, 0, past, 3, past))

        val ordered = buildStateForModuleOffer().orderedSrsCards
        val dueIndex = ordered.indexOfFirst { it.card.id == word.id }
        val firstNewIndex = ordered.indexOfFirst { it.state == null }
        assertTrue(dueIndex >= 0)
        assertTrue("due card must precede all introductions", firstNewIndex == -1 || dueIndex < firstNewIndex)
    }
}
