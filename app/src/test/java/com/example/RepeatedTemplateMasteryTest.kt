package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.C1Pillar
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane K (3 Dec 2026, Instinct; owner decision, option a): repeated correct
 * answers on an already-seen quiz template count a little toward mastery.
 *
 * Lane G measured the bug this fixes: a strong learner whose true level is ~90
 * reads as ~86, because once every template was seen, further correct answers
 * moved mastery not at all. These tests pin the new behavior: the estimate
 * keeps converging upward (dampened) on repeated correct answers, and weak
 * learners see no regression (repeated wrong answers still do not move mastery
 * a second time - their signal flows through the mistake ledger).
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class RepeatedTemplateMasteryTest {

    private lateinit var db: AppDatabase
    private lateinit var controller: DiagnosticController
    private lateinit var curriculum: C1CurriculumRepository

    @Before
    fun setUp() {
        TestDns.install()
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        curriculum = C1CurriculumRepository(context)
        controller = DiagnosticController(db.diagnosticDao(), curriculum, geminiService = GeminiC1Service())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun mastery(pillar: C1Pillar): Float =
        db.diagnosticDao().getAllPillarMasteryOnce()
            .first { it.pillarId == pillar.id }.masteryScore

    @Test
    fun repeatedCorrectAnswers_keepConvergingUpwardButDampened() = runBlocking {
        controller.ensureInitialized()
        val item = curriculum.getAllQuizItems()
            .filter { it.pillar == C1Pillar.KONJUNKTIV && it.options.size > 1 }
            .minByOrNull { kotlin.math.abs(it.difficulty - 3) }
            ?: error("no KONJUNKTIV quiz item in the bank")
        val start = mastery(C1Pillar.KONJUNKTIV)

        controller.recordQuizAnswer(item, item.correctIndex, isCorrect = true, responseTimeMs = 4_000L)
        val afterFirst = mastery(C1Pillar.KONJUNKTIV)
        controller.recordQuizAnswer(item, item.correctIndex, isCorrect = true, responseTimeMs = 4_000L)
        val afterSecond = mastery(C1Pillar.KONJUNKTIV)
        controller.recordQuizAnswer(item, item.correctIndex, isCorrect = true, responseTimeMs = 4_000L)
        val afterThird = mastery(C1Pillar.KONJUNKTIV)

        assertTrue("first (new-template) correct answer must move mastery up", afterFirst > start)
        assertTrue(
            "second (repeated) correct answer must still move mastery up " +
                "(lane G bug: true 90 read as 86), $afterFirst -> $afterSecond",
            afterSecond > afterFirst
        )
        assertTrue(
            "third (repeated) correct answer must keep converging upward, $afterSecond -> $afterThird",
            afterThird > afterSecond
        )
        val fullCredit = afterFirst - start
        val dampenedCredit = afterSecond - afterFirst
        assertTrue(
            "repeated correct must count LESS than a new-template correct " +
                "(full=$fullCredit, dampened=$dampenedCredit)",
            dampenedCredit < fullCredit
        )
    }

    @Test
    fun repeatedWrongAnswers_doNotMoveMasteryAgain_noWeakLearnerRegression() = runBlocking {
        controller.ensureInitialized()
        val item = curriculum.getAllQuizItems()
            .filter { it.pillar == C1Pillar.KONJUNKTIV && it.options.size > 1 }
            .minByOrNull { kotlin.math.abs(it.difficulty - 3) }
            ?: error("no KONJUNKTIV quiz item in the bank")
        val wrongIndex = (item.correctIndex + 1) % item.options.size
        val start = mastery(C1Pillar.KONJUNKTIV)

        controller.recordQuizAnswer(item, wrongIndex, isCorrect = false, responseTimeMs = 4_000L)
        val afterFirst = mastery(C1Pillar.KONJUNKTIV)
        controller.recordQuizAnswer(item, wrongIndex, isCorrect = false, responseTimeMs = 4_000L)
        val afterSecond = mastery(C1Pillar.KONJUNKTIV)
        controller.recordQuizAnswer(item, wrongIndex, isCorrect = false, responseTimeMs = 4_000L)
        val afterThird = mastery(C1Pillar.KONJUNKTIV)

        assertTrue("the first wrong answer moves mastery down", afterFirst < start)
        assertEquals(
            "repeated wrong answers on a known template must not double-punish (unchanged behavior)",
            afterFirst, afterSecond, 0.0001f
        )
        assertEquals(
            "repeated wrong answers on a known template must not double-punish (unchanged behavior)",
            afterFirst, afterThird, 0.0001f
        )
    }
}
