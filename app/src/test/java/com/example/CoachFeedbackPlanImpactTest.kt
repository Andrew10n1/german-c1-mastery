package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.CoachAdjustments
import com.example.domain.engine.CoachFeedbackPolicy
import com.example.domain.engine.CoachFeedbackRequest
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.primarySkill
import com.example.ai.GeminiC1Service
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The promise of the debrief answer must hold: choosing "mehr Sprechen" or
 * "kürzere Sessions" after a session visibly reshapes the NEXT session — same
 * learner model, only the persisted coach request differs. Guarded here at the
 * engine level, so a UI that merely rotates content fails this test.
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class CoachFeedbackPlanImpactTest {
    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController
    private lateinit var repo: C1CurriculumRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = C1CurriculumRepository(context)
        controller = DiagnosticController(db.diagnosticDao(), repo, geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun buildState(requests: List<CoachFeedbackRequest>) = controller.buildMasterControlState(
        pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
        errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
        srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
        recentLogs = db.diagnosticDao().getRecentLogsOnce(),
        configEntity = db.diagnosticDao().getControllerConfigOnce(),
        mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
        unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
        learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
        savedWords = db.savedVocabularyDao().getAllOnce(),
        coachFeedbackRequests = requests
    )

    private suspend fun buildStateWithPillars(
        requests: List<CoachFeedbackRequest>,
        lastSessionPillars: Set<com.example.domain.model.C1Pillar>
    ) = controller.buildMasterControlState(
        pillars = db.diagnosticDao().getAllPillarMasteryOnce(),
        errorPatterns = db.diagnosticDao().getErrorPatternsOnce(),
        srsStates = db.diagnosticDao().getAllSrsStatesOnce(),
        recentLogs = db.diagnosticDao().getRecentLogsOnce(),
        configEntity = db.diagnosticDao().getControllerConfigOnce(),
        mistakes = db.diagnosticDao().getMistakeLedgerOnce(),
        unitProgress = db.diagnosticDao().getRepoUnitProgressOnce(),
        learningObservations = db.diagnosticDao().getRecentLearningObservations(100),
        savedWords = db.savedVocabularyDao().getAllOnce(),
        coachFeedbackRequests = requests,
        lastSessionPillars = lastSessionPillars
    )

    @Test
    fun `mehr Sprechen promotes speaking beats to the front of the next session`() = runTest {
        val none = buildState(emptyList()).dailySessionQueue
        val withSpeak = buildState(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("mehr Sprechen")))
        ).dailySessionQueue

        assertTrue("baseline plan must have beats", none.isNotEmpty())
        val firstSpeakingPos = { beats: List<DailySessionBeat> ->
            beats.indexOfFirst { it.primarySkill() == com.example.domain.model.C1SkillDomain.SPEAKING }
        }
        val baselinePos = firstSpeakingPos(none).let { if (it < 0) Int.MAX_VALUE else it }
        val afterFeedbackPos = firstSpeakingPos(withSpeak)
        // MASTER-SPEC §7.3: the engine must not force every pillar into a baseline
        // session, so the baseline may legitimately have no speaking beat. The
        // debrief promise is still testable: after "mehr Sprechen" a speaking beat
        // must exist and sit no later than in the baseline (absent counts as last).
        assertTrue(
            "'mehr Sprechen' must introduce or promote a speaking beat " +
                "(baseline=$baselinePos, after=$afterFeedbackPos)",
            afterFeedbackPos in 0..baselinePos
        )
    }

    @Test
    fun `weniger Grammatik demotes grammar beats in the next session`() = runTest {
        val none = buildState(emptyList()).dailySessionQueue
        val withLessGrammar = buildState(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("weniger Grammatik")))
        ).dailySessionQueue

        val grammarShare = { beats: List<DailySessionBeat> ->
            beats.count { it.primarySkill() == com.example.domain.model.C1SkillDomain.GRAMMAR }.toFloat() / beats.size
        }
        assertTrue(
            "grammar share must not increase after 'weniger Grammatik' " +
                "(baseline=${grammarShare(none)}, after=${grammarShare(withLessGrammar)})",
            grammarShare(withLessGrammar) <= grammarShare(none) + 0.01f
        )
    }

    @Test
    fun `kürzere Sessions shrinks the planned sector count`() = runTest {
        val config = db.diagnosticDao().getControllerConfigOnce()
val baseline = buildState(emptyList()).dailySessionQueue
        val shorter = buildState(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("kürzere Sessions")))
        ).dailySessionQueue
        assertTrue(
            "shorter session must plan fewer or equal beats " +
                "(baseline=${baseline.size}, shorter=${shorter.size})",
            shorter.size < baseline.size || ((config?.dailyGoalMinutes ?: 15) <= 8 && shorter.size == baseline.size)
        )
    }

    @Test
    fun `policy maps every adjust option the debrief screen offers`() = runTest {
        // The exact labels from CoachDebriefScreen must each produce a real change —
        // an unmapped option would silently do nothing, the original bug.
        val screenOptions = listOf(
            "mehr Sprechen", "weniger Grammatik", "mehr Schreiben",
            "leichteres Hören", "schwerere Inhalte", "kürzere Sessions", "anderes Thema"
        )
        val requests = screenOptions.map { label ->
            CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf(label))
        }
        val combined = CoachFeedbackPolicy.adjustments(requests, nowMs = now())
        val summary = combined.summaryDe(20)
        assertEquals(
            "every offered option must map to a visible change",
            listOf("mehr Sprechen", "mehr Schreiben", "weniger Grammatik", "mehr Hörverstehen", "leichtere Inhalte", "anspruchsvollere Inhalte", "neues Thema", "15 Min statt 20 Min"),
            summary.removePrefix("Nächste Session: ").removeSuffix(".").split(", ")
        )
    }

    @Test
    fun `difficulty and topic requests are carried into adjustments`() = runTest {
        val a = CoachFeedbackPolicy.adjustments(
            listOf(
                CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("leichteres Hören", "anderes Thema"))
            ),
            nowMs = now()
        )
        assertTrue(a.easierDifficulty)
        assertTrue(a.topicChange)
        assertEquals(CoachAdjustments(a.skillBonuses, a.goalMinutesDelta, easierDifficulty = true, topicChange = true), a)
    }

    @Test
    fun `leichteres Hören and schwerere Inhalte change the adapted beats`() = runTest {
        // Same "mehr Sprechen" base in all three builds so selection is comparable;
        // assertions match beats by id, because the flags may also re-rank selection.
        val baseChanges = listOf("mehr Sprechen")
        val baseline = buildState(
            listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = baseChanges))
        ).dailySessionQueue
        assertTrue("baseline must have beats", baseline.isNotEmpty())

        val easier = buildState(
            listOf(
                CoachFeedbackRequest(now(), accepted = false, requestedChanges = baseChanges + "leichteres Hören")
            )
        ).dailySessionQueue
        val harder = buildState(
            listOf(
                CoachFeedbackRequest(now(), accepted = false, requestedChanges = baseChanges + "schwerere Inhalte")
            )
        ).dailySessionQueue

        val byId = { beats: List<DailySessionBeat> -> beats.associateBy { it.id } }
        val baseById = byId(baseline)
        val matchedEasier = byId(easier).filter { (id, beat) -> beat.adaptation != null && baseById[id]?.adaptation != null }
        val matchedHarder = byId(harder).filter { (id, beat) -> beat.adaptation != null && baseById[id]?.adaptation != null }
        assertTrue(
            "at least one adapted beat must survive selection in both builds (easier=${matchedEasier.size}, harder=${matchedHarder.size})",
            matchedEasier.isNotEmpty() && matchedHarder.isNotEmpty()
        )

        val scaffoldDelta = { matched: Map<String, DailySessionBeat> ->
            matched.entries.map { (id, beat) ->
                beat.adaptation!!.scaffoldingLevel - baseById[id]!!.adaptation!!.scaffoldingLevel
            }.average()
        }
        val rateDelta = { matched: Map<String, DailySessionBeat> ->
            matched.entries.map { (id, beat) ->
                beat.adaptation!!.recommendedAudioRate - baseById[id]!!.adaptation!!.recommendedAudioRate
            }.average()
        }
        assertTrue(
            "'leichteres Hören' must add scaffolding (delta=${scaffoldDelta(matchedEasier)})",
            scaffoldDelta(matchedEasier) > 0
        )
        assertTrue(
            "'leichteres Hören' must slow the audio rate (delta=${rateDelta(matchedEasier)})",
            rateDelta(matchedEasier) < 0
        )
        assertTrue(
            "'schwerere Inhalte' must reduce scaffolding (delta=${scaffoldDelta(matchedHarder)})",
            scaffoldDelta(matchedHarder) < 0
        )
        assertTrue(
            "'schwerere Inhalte' must raise the audio rate (delta=${rateDelta(matchedHarder)})",
            rateDelta(matchedHarder) > 0
        )
    }

    @Test
    fun `anderes Thema demotes the pillars the last session drilled`() = runTest {
        val baseline = buildState(emptyList()).dailySessionQueue
        assertTrue("baseline must have beats", baseline.isNotEmpty())
        val repeatedPillars = baseline.take(2).map { it.targetPillar }.toSet()

        val withTopicChange = buildStateWithPillars(
            requests = listOf(CoachFeedbackRequest(now(), accepted = false, requestedChanges = listOf("anderes Thema"))),
            lastSessionPillars = repeatedPillars
        ).dailySessionQueue

        // Match by id: a repeated-pillar beat that survives selection must be priced
        // lower than before, because "anderes Thema" subtracts TOPIC_CHANGE_DEMOTE.
        val baseById = baseline.associateBy { it.id }
        val demoted = withTopicChange.mapNotNull { beat ->
            baseById[beat.id]?.takeIf {
                beat.targetPillar in repeatedPillars && beat.evPerMinute < it.evPerMinute
            }
        }
        assertTrue(
            "'anderes Thema' must price repeated-pillar beats lower (demoted=${demoted.size})",
            demoted.isNotEmpty()
        )
    }

    private fun now(): Long = System.currentTimeMillis()
}
