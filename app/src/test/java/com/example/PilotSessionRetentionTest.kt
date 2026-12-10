package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.local.RepoUnitProgressEntity
import com.example.data.local.SavedWordSenseEntity
import com.example.domain.engine.AdaptiveRemediationPlanner
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.PilotSessionRetention
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import com.example.domain.model.ErrorArchetype
import com.example.ai.GeminiC1Service
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Retention items 22-23 for the staged pilot unit flow:
 * section progress persists across an app restart, and media-quiz mistakes become
 * skill evidence that drives the selection of future practice.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class PilotSessionRetentionTest {
    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        controller = DiagnosticController(db.diagnosticDao(), C1CurriculumRepository(context), geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() {
        db.close()
    }


    @Test
    fun `fresh install Heute session queue is never empty`() = runTest {
        // Real entry-path regression guard for the owner's "sessions empty" report:
        // a brand-new install (no config, no evidence, no progress) must still get a
        // non-empty daily session queue, or the Heute start button stays disabled and
        // the player would show only the empty-tasks card.
        val freshState = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )

        assertTrue(
            "fresh install must produce a non-empty Heute session queue",
            freshState.dailySessionQueue.isNotEmpty()
        )
        assertTrue(
            "fresh install must offer beats to pick from",
            freshState.availableSessionBeats.isNotEmpty()
        )
    }


    /** Backdates a mistake's lastSeenAt so day-boundary remediation rules can be exercised. */
    private suspend fun backdateMistake(key: String, days: Long) {
        val existing = db.diagnosticDao().getMistakeByKey(key)!!
        db.diagnosticDao().upsertMistake(existing.copy(lastSeenAt = existing.lastSeenAt - days * 86_400_000L))
    }

    @Test
    fun `pilot puzzle first wrong check writes mistake ledger entry`() = runTest {
        controller.recordPilotPuzzleFirstWrong(
            unitId = "s4-argument",
            pillarId = "rhetorik",
            submittedOrder = "Können die Einwände auch überwiegen,",
            targetOrder = "Auch wenn die Einwände überwiegen können,",
            syntaxRule = "Konzessivsatz voran"
        )

        val mistake = db.diagnosticDao().getMistakeByKey("pilot_puzzle_s4-argument")
        assertNotNull("first wrong puzzle check must enter the mistake ledger", mistake)
        mistake!!
        assertEquals("s4-argument", mistake.sourceItemId)
        assertEquals("rhetorik", mistake.pillarId)
        assertEquals(ErrorArchetype.WORD_ORDER_KLAMMER.id, mistake.archetypeId)
        assertEquals("Können die Einwände auch überwiegen,", mistake.wrongChoice)
        assertEquals("Auch wenn die Einwände überwiegen können,", mistake.correctForm)
        assertEquals(1, mistake.occurrences)
        assertFalse(mistake.isResolved)
    }

    @Test
    fun `pilot puzzle same-day solve after revealed answer never erases the wrong evidence`() = runTest {
        controller.recordPilotPuzzleFirstWrong("s4-argument", "rhetorik", "wrong", "right", "rule")
        // Same-day solve: feedback showed the target order, so this is copying, not retrieval.
        controller.recordPilotPuzzleSolved("s4-argument")

        val mistake = db.diagnosticDao().getMistakeByKey("pilot_puzzle_s4-argument")!!
        assertEquals("same-day solve must not count as a pass", 0, mistake.remediationPasses)
        assertFalse(mistake.isResolved)
        assertEquals("wrong evidence must survive", "wrong", mistake.wrongChoice)
    }

    @Test
    fun `pilot puzzle later-day clean solve is a remediation pass and resolves single-occurrence mistake`() = runTest {
        controller.recordPilotPuzzleFirstWrong("s4-argument", "rhetorik", "wrong", "right", "rule")
        backdateMistake("pilot_puzzle_s4-argument", 2)
        controller.recordPilotPuzzleSolved("s4-argument")

        val mistake = db.diagnosticDao().getMistakeByKey("pilot_puzzle_s4-argument")!!
        assertEquals(1, mistake.remediationPasses)
        assertTrue("one later-day clean solve resolves a single-occurrence mistake", mistake.isResolved)
    }

    @Test
    fun `pilot puzzle recurring mistake needs two later-day clean solves and same-day repeats do not inflate occurrences`() = runTest {
        controller.recordPilotPuzzleFirstWrong("s4-argument", "rhetorik", "wrong", "right", "rule")
        // Same-day repeat: no fresh evidence, occurrences stay 1.
        controller.recordPilotPuzzleFirstWrong("s4-argument", "rhetorik", "wrong", "right", "rule")
        assertEquals(1, db.diagnosticDao().getMistakeByKey("pilot_puzzle_s4-argument")!!.occurrences)

        // Wrong again on a later day: occurrences 2.
        backdateMistake("pilot_puzzle_s4-argument", 2)
        controller.recordPilotPuzzleFirstWrong("s4-argument", "rhetorik", "wrong", "right", "rule")
        assertEquals(2, db.diagnosticDao().getMistakeByKey("pilot_puzzle_s4-argument")!!.occurrences)

        // One later-day solve: recurring mistakes demand two clean passes.
        backdateMistake("pilot_puzzle_s4-argument", 2)
        controller.recordPilotPuzzleSolved("s4-argument")
        assertFalse(db.diagnosticDao().getMistakeByKey("pilot_puzzle_s4-argument")!!.isResolved)

        backdateMistake("pilot_puzzle_s4-argument", 2)
        controller.recordPilotPuzzleSolved("s4-argument")
        assertTrue(db.diagnosticDao().getMistakeByKey("pilot_puzzle_s4-argument")!!.isResolved)
    }

    @Test
    fun `pilot recall wrong first choice writes mistake with actual chosen and correct text`() = runTest {
        controller.recordPilotRecallFirstChoice(
            unitId = "s4-argument",
            pillarId = "rhetorik",
            prompt = "Wozu dient ein konzessiver Absatz?",
            chosenText = "Er ersetzt die Begruendung",
            correctText = "Er begrenzt nachvollziehbar, was daraus folgt",
            explanation = "Konzession begrenzt, ersetzt aber nicht",
            isCorrect = false
        )

        val mistake = db.diagnosticDao().getMistakeByKey("pilot_recall_s4-argument")
        assertNotNull("wrong first recall choice must enter the mistake ledger", mistake)
        mistake!!
        assertEquals("Er ersetzt die Begruendung", mistake.wrongChoice)
        assertEquals("Er begrenzt nachvollziehbar, was daraus folgt", mistake.correctForm)
        assertEquals("Wozu dient ein konzessiver Absatz?", mistake.contextSnippet)
        assertEquals(1, mistake.occurrences)
        assertFalse(mistake.isResolved)
    }

    @Test
    fun `pilot recall same-day correct after explanation is not evidence, later-day correct resolves`() = runTest {
        // No open mistake: a correct first choice must not create ledger noise.
        controller.recordPilotRecallFirstChoice("s4-argument", "rhetorik", "p", "c", "c", "e", true)
        assertNull(db.diagnosticDao().getMistakeByKey("pilot_recall_s4-argument"))

        // Open mistake from today: same-day correct (explanation was shown) is not a pass.
        controller.recordPilotRecallFirstChoice("s4-argument", "rhetorik", "p", "wrong", "right", "e", false)
        controller.recordPilotRecallFirstChoice("s4-argument", "rhetorik", "p", "right", "right", "e", true)
        var mistake = db.diagnosticDao().getMistakeByKey("pilot_recall_s4-argument")!!
        assertEquals(0, mistake.remediationPasses)
        assertFalse(mistake.isResolved)

        // Correct first choice on a later day: genuine retrieval, counts as a pass.
        backdateMistake("pilot_recall_s4-argument", 2)
        controller.recordPilotRecallFirstChoice("s4-argument", "rhetorik", "p", "right", "right", "e", true)
        mistake = db.diagnosticDao().getMistakeByKey("pilot_recall_s4-argument")!!
        assertEquals(1, mistake.remediationPasses)
        assertTrue(mistake.isResolved)
    }

    @Test
    fun `pilot register comparison wrong first pick writes mistake, later-day correct resolves`() = runTest {
        controller.recordPilotContextFirstChoice(
            unitId = "s4-argument",
            trackId = "GENERAL",
            pillarId = "rhetorik",
            chosenText = "Das ist halt so.",
            correctText = "Dies laesst sich nicht bestreiten.",
            sceneLabel = "These einfuehren",
            grammarHint = "C1-Register verlangt eine nominalisierte Einleitung",
            isCorrect = false
        )

        val mistake = db.diagnosticDao().getMistakeByKey("pilot_context_s4-argument_GENERAL")
        assertNotNull("wrong register pick must enter the mistake ledger", mistake)
        mistake!!
        assertEquals(ErrorArchetype.REGISTER_COLLOCATION.id, mistake.archetypeId)
        assertEquals("Das ist halt so.", mistake.wrongChoice)
        assertEquals("Dies laesst sich nicht bestreiten.", mistake.correctForm)
        assertEquals(1, mistake.occurrences)
        assertFalse(mistake.isResolved)

        // Same-day correct pick after the feedback: not evidence.
        controller.recordPilotContextFirstChoice("s4-argument", "GENERAL", "rhetorik",
            "Dies laesst sich nicht bestreiten.", "Dies laesst sich nicht bestreiten.", "These einfuehren", "hint", true)
        assertEquals(0, db.diagnosticDao().getMistakeByKey("pilot_context_s4-argument_GENERAL")!!.remediationPasses)

        // Later-day correct pick: genuine retrieval, resolves.
        backdateMistake("pilot_context_s4-argument_GENERAL", 2)
        controller.recordPilotContextFirstChoice("s4-argument", "GENERAL", "rhetorik",
            "Dies laesst sich nicht bestreiten.", "Dies laesst sich nicht bestreiten.", "These einfuehren", "hint", true)
        val resolved = db.diagnosticDao().getMistakeByKey("pilot_context_s4-argument_GENERAL")!!
        assertEquals(1, resolved.remediationPasses)
        assertTrue(resolved.isResolved)
    }

    @Test
    fun `pilot grammar mistake feeds future review planning`() = runTest {
        controller.recordPilotPuzzleFirstWrong("s4-argument", "rhetorik", "wrong", "right", "rule")

        val state = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )

        assertTrue(
            "pilot puzzle mistake must be unresolved in the master state",
            state.unresolvedMistakes.any { it.mistakeKey == "pilot_puzzle_s4-argument" }
        )
        val snap = state.pillarSnapshots.first { it.pillar.id == "rhetorik" }
        assertTrue(
            "the mistake must surface on its pillar for future review planning",
            snap.unresolvedMistakesCount >= 1
        )

        // And after a later-day clean solve resolves it, the pillar is clean again.
        backdateMistake("pilot_puzzle_s4-argument", 2)
        controller.recordPilotPuzzleSolved("s4-argument")
        val resolvedState = controller.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )
        assertTrue(resolvedState.unresolvedMistakes.none { it.mistakeKey == "pilot_puzzle_s4-argument" })
        assertEquals(0, resolvedState.pillarSnapshots.first { it.pillar.id == "rhetorik" }.unresolvedMistakesCount)
    }

    @Test
    fun `section checkpoints persist and resume stage survives a fresh controller`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 1)
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        controller.recordPilotSectionCheckpoint("unit_a", 3)

        // Simulate an app restart: a brand-new controller over the same database.
        val afterRestart = DiagnosticController(
            db.diagnosticDao(),
            C1CurriculumRepository(ApplicationProvider.getApplicationContext()),
            geminiService = GeminiC1Service()
        )
        assertEquals(3, afterRestart.getPilotResumeStage("unit_a"))
        // A unit the learner never started resumes from the default entry point.
        assertNull(afterRestart.getPilotResumeStage("unit_b"))
    }

    @Test
    fun `no checkpoints yields null resume stage`() = runTest {
        assertNull(controller.getPilotResumeStage("unit_never_started"))
    }

    @Test
    fun `finishing recall reports the flow as finished`() = runTest {
        for (stage in 1..PilotSessionRetention.STAGE_FINISHED) {
            controller.recordPilotSectionCheckpoint("unit_a", stage)
        }
        assertEquals(PilotSessionRetention.STAGE_FINISHED, controller.getPilotResumeStage("unit_a"))
    }

    @Test
    fun `re-recording the same stage is idempotent`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        val rows = db.diagnosticDao().getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION)
        assertEquals(1, rows.size)
        assertEquals(2, controller.getPilotResumeStage("unit_a"))
    }

    @Test
    fun `checkpoints never pollute scored skill evidence`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 4)
        val checkpoints = db.diagnosticDao().getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION)
        assertEquals(1, checkpoints.size)
        assertTrue(checkpoints.all { !it.isValid && it.scorePercent == null })
        val evidence = AdaptiveRemediationPlanner.summarize(checkpoints)
        assertTrue(evidence.all { it.assessmentCount == 0 })
    }

    @Test
    fun `media quiz mistakes become listening evidence that drives future practice`() = runTest {
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to true, 1 to false),
            totalQuestions = 2
        )
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_VIDEO,
            firstChoiceCorrect = mapOf(0 to false, 1 to false),
            totalQuestions = 2
        )

        val rows = db.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION")
        assertEquals(2, rows.size)
        assertTrue(rows.all { it.skillId == C1SkillDomain.LISTENING.id })
        // Same-millisecond writes make createdAt ordering unreliable; compare order-insensitively.
        assertEquals(listOf(0, 50), rows.map { it.scorePercent ?: -1 }.sorted())

        // The same planner the session controller already consults must now see the
        // weak listening evidence and select listening practice for a future session.
        val evidence = AdaptiveRemediationPlanner.summarize(rows)
        val listening = evidence.first { it.skill == C1SkillDomain.LISTENING }
        assertEquals(2, listening.assessmentCount)
        assertEquals(25, listening.averageScorePercent)

        val plan = AdaptiveRemediationPlanner.createPlan(evidence)
        assertNotNull(plan)
        assertEquals(C1SkillDomain.LISTENING, plan!!.skill)
    }

    @Test
    fun `partially answered media quiz records nothing`() = runTest {
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to true),
            totalQuestions = 2
        )
        assertTrue(db.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION").isEmpty())
    }

    @Test
    fun `reaching a later section backfills unit progress flags`() = runTest {
        // Stage 2 means the deck and puzzle sections (0-1) were completed.
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        val early = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(early.visualDone)
        assertTrue(early.puzzleDone)
        assertTrue(!early.bookDone)

        // Finishing the flow also marks the reading/book section done.
        controller.recordPilotSectionCheckpoint("unit_a", PilotSessionRetention.STAGE_FINISHED)
        val finished = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(finished.visualDone && finished.puzzleDone && finished.bookDone)
    }

    @Test
    fun `backfill never lowers flags an earlier path already set`() = runTest {
        db.diagnosticDao().upsertRepoUnitProgress(
            RepoUnitProgressEntity(
                unitId = "unit_a",
                masteryScore = 0.5f,
                visualDone = false,
                puzzleDone = false,
                bookDone = false,
                situationDone = true,
                lastPracticedAt = 1L
            )
        )
        controller.recordPilotSectionCheckpoint("unit_a", 2)
        val progress = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(progress.situationDone)
        assertTrue(!progress.bookDone)
        assertEquals(0.5f, progress.masteryScore)
    }

    @Test
    fun `first sections write no progress backfill`() = runTest {
        controller.recordPilotSectionCheckpoint("unit_a", 1)
        assertNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
    }

    // --- Concurrency and repeat-callback invariants (hardening characterizations) ---
    // These pin the INTENDED post-fix behavior. On unfixed code the repeat-media test
    // fails deterministically (ABORT mastery-event insert) and the two launch-based
    // tests are scheduling-sensitive; with the serialized check-then-write in place
    // all three must pass on every run.

    @Test
    fun `same-day media quiz re-record keeps the first result and does not throw`() = runTest {
        // A learner replaying the same unit's episode the same day must not crash on
        // the deterministic observation/event id. First record of the day stands: a
        // same-day replay is not fresh first-choice evidence.
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to true, 1 to false),
            totalQuestions = 2
        )
        controller.recordPilotMediaQuizResult(
            unitId = "unit_a",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to false, 1 to false),
            totalQuestions = 2
        )
        val rows = db.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION")
        assertEquals(1, rows.size)
        assertEquals(50, rows.single().scorePercent)
    }

    @Test
    fun `concurrent duplicate section advances record one checkpoint and do not throw`() = runTest {
        // Fired back-to-back like the UI's fire-and-forget callbacks: both launches
        // must survive, and exactly one checkpoint row may exist for the stage.
        val first = launch { controller.recordPilotSectionCheckpoint("unit_a", 2) }
        val second = launch { controller.recordPilotSectionCheckpoint("unit_a", 2) }
        joinAll(first, second)

        val rows = db.diagnosticDao().getAllObservationsForTask(PilotSessionRetention.TASK_TYPE_PILOT_SECTION)
        assertEquals(1, rows.size)
        assertEquals(2, controller.getPilotResumeStage("unit_a"))
    }

    @Test
    fun `back-to-back section advances never lower progress flags`() = runTest {
        // The stage-5 write must never be overwritten by a stale stage-2
        // read-modify-write: progress flags only ever rise, even under interleaving.
        val advanced = launch { controller.recordPilotSectionCheckpoint("unit_a", 2) }
        val finished = launch { controller.recordPilotSectionCheckpoint("unit_a", 5) }
        joinAll(advanced, finished)

        val progress = requireNotNull(db.diagnosticDao().getRepoUnitProgressById("unit_a"))
        assertTrue(progress.visualDone && progress.puzzleDone && progress.bookDone)
        assertEquals(5, controller.getPilotResumeStage("unit_a"))
    }

    @Test
    fun `file-backed Room persistence survives database close and cold reopen for s4-argument`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File.createTempFile("pilot_cold_restart_", ".db").apply { delete() }
        try {
            val repo = C1CurriculumRepository(context)
            val firstDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val firstController = DiagnosticController(
                firstDb.diagnosticDao(),
                repo,
                savedVocabularyDao = firstDb.savedVocabularyDao(),
                geminiService = GeminiC1Service()
            )
            firstController.recordPilotSectionCheckpoint("s4-argument", 4)
            firstController.recordPilotMediaQuizResult(
                unitId = "s4-argument",
                mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
                firstChoiceCorrect = mapOf(0 to true, 1 to false),
                totalQuestions = 2
            )
            firstController.recordPilotMediaQuizResult(
                unitId = "s4-argument",
                mediaKind = PilotSessionRetention.MEDIA_KIND_VIDEO,
                firstChoiceCorrect = mapOf(0 to false, 1 to false),
                totalQuestions = 2
            )
            firstController.recordReadingCardResult(
                passageId = "unit_reading_s4-argument",
                pillar = C1Pillar.SATZGEFUEGE,
                firstChoiceCorrect = mapOf(0 to true, 1 to false),
                totalQuestions = 2
            )
            val savedWord = SavedWordSenseEntity(
                id = "saved-word:funino-spielintelligenz",
                senseKey = "spielintelligenz|bedeutung|english",
                word = "Spielintelligenz",
                lemma = "Spielintelligenz",
                meaningDe = "Fähigkeit, Spielsituationen schnell und kreativ zu lösen",
                translation = "game intelligence",
                targetLanguage = "English",
                registerDe = "fachsprachlich",
                exampleDe = "FUNino fördert die Spielintelligenz junger Spieler.",
                contextSentence = "Das Modell stärkt Spielintelligenz durch häufige Ballkontakte.",
                sourceTitle = "FUNino-Leitartikel",
                sourceUrl = null,
                provenance = "AI_CONTEXTUAL_GLOSS_V1",
                createdAt = 100L
            )
            firstDb.savedVocabularyDao().insert(savedWord)
            firstDb.close()

            // Reopen a brand-new Room instance and DiagnosticController from the same SQLite file.
            val reopenedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            try {
                val reopenedController = DiagnosticController(
                    reopenedDb.diagnosticDao(),
                    repo,
                    savedVocabularyDao = reopenedDb.savedVocabularyDao(),
                    geminiService = GeminiC1Service()
                )
                assertEquals(4, reopenedController.getPilotResumeStage("s4-argument"))
                val unitProgress = requireNotNull(reopenedDb.diagnosticDao().getRepoUnitProgressById("s4-argument"))
                assertTrue(unitProgress.visualDone && unitProgress.puzzleDone)
                assertEquals(2, reopenedDb.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION").size)
                assertEquals(1, reopenedDb.diagnosticDao().getValidObservationsForTask("READING_CARD").size)

                // Re-recording the same-day media quiz after restart must remain idempotent.
                reopenedController.recordPilotMediaQuizResult(
                    unitId = "s4-argument",
                    mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
                    firstChoiceCorrect = mapOf(0 to false, 1 to false),
                    totalQuestions = 2
                )
                assertEquals(2, reopenedDb.diagnosticDao().getValidObservationsForTask("MEDIA_COMPREHENSION").size)

                val state = reopenedController.buildMasterControlState(
                    pillars = reopenedDb.diagnosticDao().getAllPillarMasteryOnce(),
                    errorPatterns = reopenedDb.diagnosticDao().getErrorPatternsOnce(),
                    srsStates = reopenedDb.diagnosticDao().getAllSrsStatesOnce(),
                    recentLogs = reopenedDb.diagnosticDao().getRecentLogsOnce(),
                    configEntity = reopenedDb.diagnosticDao().getControllerConfigOnce(),
                    mistakes = reopenedDb.diagnosticDao().getMistakeLedgerOnce(),
                    unitProgress = reopenedDb.diagnosticDao().getRepoUnitProgressOnce(),
                    learningObservations = reopenedDb.diagnosticDao().getRecentLearningObservations(100),
                    savedWords = reopenedDb.savedVocabularyDao().getAllOnce()
                )
                assertTrue(state.orderedSrsCards.any { it.card.id == savedWord.id && it.card.expression == "Spielintelligenz" })
            } finally {
                reopenedDb.close()
            }
        } finally {
            dbFile.delete()
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
        }
    }

    @Test
    fun `integrated s4-argument media mistakes and saved FUNino vocabulary surface in remediation and due queue`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = C1CurriculumRepository(context)
        val integratedController = DiagnosticController(
            db.diagnosticDao(),
            repo,
            savedVocabularyDao = db.savedVocabularyDao(),
            geminiService = GeminiC1Service()
        )
        // Simulate FUNino pilot evidence: weak listening/video quizzes, one reading mistake, and a lapsed saved word.
        integratedController.recordPilotSectionCheckpoint("s4-argument", 5)
        integratedController.recordPilotMediaQuizResult(
            unitId = "s4-argument",
            mediaKind = PilotSessionRetention.MEDIA_KIND_LISTENING,
            firstChoiceCorrect = mapOf(0 to false, 1 to true),
            totalQuestions = 2
        )
        integratedController.recordPilotMediaQuizResult(
            unitId = "s4-argument",
            mediaKind = PilotSessionRetention.MEDIA_KIND_VIDEO,
            firstChoiceCorrect = mapOf(0 to false, 1 to false),
            totalQuestions = 2
        )
        integratedController.recordReadingCardResult(
            passageId = "unit_reading_s4-argument",
            pillar = C1Pillar.SATZGEFUEGE,
            firstChoiceCorrect = mapOf(0 to true, 1 to false),
            totalQuestions = 2
        )

        val funinoWord = SavedWordSenseEntity(
            id = "saved-word:funino-ueberzahl",
            senseKey = "ueberzahl|bedeutung|english",
            word = "Überzahl",
            lemma = "Überzahl",
            meaningDe = "Situation mit mehr eigenen Spielerinnen oder Spielern in Ballnähe",
            translation = "numerical superiority",
            targetLanguage = "English",
            registerDe = "allgemeinsprachlich",
            exampleDe = "Auf vier Minitore entstehen ständig Überzahl-Situationen.",
            contextSentence = "Durch Überzahl ergeben sich klare Passoptionen.",
            sourceTitle = "FUNino-Einheit",
            sourceUrl = null,
            provenance = "AI_CONTEXTUAL_GLOSS_V1",
            createdAt = 50L
        )
        db.savedVocabularyDao().insert(funinoWord)
        val card = com.example.domain.engine.SavedWordSessionInjection.practiceCard(funinoWord)
        // Record a lapse (quality = 1), then simulate its nextReviewAt becoming due now.
        integratedController.recordSrsReview(card, 1)
        val lapsedSchedule = requireNotNull(db.diagnosticDao().getSrsState(funinoWord.id))
        assertEquals(1, lapsedSchedule.lapses)
        db.savedVocabularyDao().schedule(
            lapsedSchedule.copy(nextReviewAt = System.currentTimeMillis() - 60_000L)
        )

        val controlState = integratedController.buildMasterControlState(
            pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
            errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
            srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
            recentLogs = db.diagnosticDao().getRecentLogsOnce(),
            configEntity = db.diagnosticDao().getControllerConfigOnce(),
            mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
            unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
            learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
            savedWords = db.savedVocabularyDao().getAllOnce()
        )

        val plan = requireNotNull(controlState.remediationPlan)
        assertEquals(C1SkillDomain.LISTENING, plan.skill)
        assertEquals(2, plan.evidenceCount)
        assertTrue(plan.evidenceSummaryDe.contains("25%"))

        val savedQueueIdx = controlState.orderedSrsCards.indexOfFirst { it.card.id == funinoWord.id }
        val firstNewIdx = controlState.orderedSrsCards.indexOfFirst { it.state == null }
        assertTrue("saved FUNino word must enter orderedSrsCards", savedQueueIdx >= 0)
        assertTrue(
            "lapsed/due saved word must outrank unseen introductions",
            firstNewIdx == -1 || savedQueueIdx < firstNewIdx
        )
    }
}
