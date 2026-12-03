package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.C1Pillar
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Random

/**
 * Ten independent synthetic learners answer real, shipped Sonare quiz items through
 * DiagnosticController and isolated Room databases. This is a deterministic engine
 * integration experiment, not a claim about real learner outcomes or remote AI quality.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TenLearnerSimulationTest {

    private data class LearnerProfile(
        val id: String,
        val abilityTier: Int,
        val seed: Long,
        val latencyOffsetMs: Long
    )

    private data class LearnerResult(
        val learnerId: String,
        val abilityTier: Int,
        val answers: Int,
        val correct: Int,
        val meanMastery: Float,
        val masteryByPillar: Map<String, Float>,
        val validEvidenceCount: Int,
        val unresolvedMistakeCount: Int,
        val recommendedSkill: String?
    )

    @Test
    fun tenLearnersCompleteRealQuizLoopAndProduceDistinctPersistedProfiles() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculum = C1CurriculumRepository(context)
        val quizItems = curriculum.getAllQuizItems()
            .distinctBy { it.id }
            .sortedWith(compareBy({ it.difficulty }, { it.id }))
            .take(24)

        assertTrue("The shipped curriculum must provide at least 24 distinct quiz items", quizItems.size >= 24)
        assertTrue("Simulation items must have valid answer keys", quizItems.all {
            it.options.size >= 2 && it.correctIndex in it.options.indices
        })

        val profiles = listOf(
            LearnerProfile("learner-01", 1, 101L, 2_500L),
            LearnerProfile("learner-02", 1, 202L, 4_000L),
            LearnerProfile("learner-03", 2, 303L, 1_800L),
            LearnerProfile("learner-04", 2, 404L, 3_200L),
            LearnerProfile("learner-05", 2, 505L, 5_000L),
            LearnerProfile("learner-06", 3, 606L, 1_500L),
            LearnerProfile("learner-07", 3, 707L, 2_800L),
            LearnerProfile("learner-08", 3, 808L, 4_200L),
            LearnerProfile("learner-09", 4, 909L, 1_200L),
            LearnerProfile("learner-10", 4, 1010L, 2_000L)
        )

        val results = profiles.map { profile ->
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val dao = db.diagnosticDao()
                val controller = DiagnosticController(
                    dao,
                    curriculum,
                    geminiService = GeminiC1Service()
                )
                controller.ensureInitialized()

                val random = Random(profile.seed)
                var correct = 0
                quizItems.forEach { item ->
                    val probability = when {
                        item.difficulty <= profile.abilityTier -> 0.92f
                        item.difficulty == profile.abilityTier + 1 -> 0.58f
                        else -> 0.22f
                    }
                    val isCorrect = random.nextFloat() < probability
                    if (isCorrect) correct++
                    val selectedIndex = if (isCorrect) {
                        item.correctIndex
                    } else {
                        (item.correctIndex + 1 + random.nextInt(item.options.size - 1)) % item.options.size
                    }
                    val responseTimeMs = profile.latencyOffsetMs +
                        if (isCorrect) 2_800L else 5_800L +
                        item.difficulty * 450L + random.nextInt(2_200)
                    controller.recordQuizAnswer(
                        item = item,
                        selectedIndex = selectedIndex,
                        isCorrect = isCorrect,
                        responseTimeMs = responseTimeMs
                    )
                }

                val observations = dao.getRecentLearningObservations(1_000).filter { it.isValid }
                assertEquals("${profile.id}: every answer must persist as valid evidence", quizItems.size, observations.size)

                val masteryRows = dao.getAllPillarMasteryOnce()
                val masteryByPillar = masteryRows.associate { it.pillarId to it.masteryScore }
                val meanMastery = masteryRows.map { it.masteryScore }.average().toFloat()
                val state = controller.buildMasterControlState(
                    pillars = masteryRows,
                    errorPatterns = dao.getErrorPatternsOnce(),
                    srsStates = dao.getAllSrsStatesOnce(),
                    recentLogs = dao.getRecentLogsOnce(),
                    configEntity = dao.getControllerConfigOnce(),
                    mistakes = dao.getMistakeLedgerOnce(),
                    unitProgress = dao.getRepoUnitProgressOnce(),
                    learningObservations = observations,
                    savedWords = db.savedVocabularyDao().getAllOnce()
                )
                val result = LearnerResult(
                    learnerId = profile.id,
                    abilityTier = profile.abilityTier,
                    answers = quizItems.size,
                    correct = correct,
                    meanMastery = meanMastery,
                    masteryByPillar = masteryByPillar,
                    validEvidenceCount = observations.size,
                    unresolvedMistakeCount = dao.getMistakeLedgerOnce().count { !it.isResolved },
                    recommendedSkill = state.remediationPlan?.skill?.id
                )
                assertTrue("${profile.id}: mastery must remain finite", result.meanMastery.isFinite())
                assertTrue("${profile.id}: mastery must remain on the supported scale",
                    result.masteryByPillar.values.all { it.isFinite() && it in 0f..100f })
                result
            } finally {
                db.close()
            }
        }

        assertEquals("All ten independent learner profiles must complete", 10, results.size)
        assertTrue("Every learner must finish the same real curriculum sample",
            results.all { it.answers == 24 && it.validEvidenceCount == 24 })
        val accuracyRange = results.maxOf { it.correct.toFloat() / it.answers } -
            results.minOf { it.correct.toFloat() / it.answers }
        val masteryRange = results.maxOf { it.meanMastery } - results.minOf { it.meanMastery }
        assertTrue("Different ability profiles must produce distinguishable observed accuracy", accuracyRange >= 0.20f)
        assertTrue("The production psychometric controller must produce distinguishable mastery states", masteryRange >= 2f)

        val report = buildString {
            appendLine("SONARE TEN-LEARNER SIMULATION")
            appendLine("curriculum_items=${quizItems.size}; learners=${results.size}")
            appendLine("accuracy_range=${"%.3f".format(java.util.Locale.ROOT, accuracyRange)}")
            appendLine("mastery_range=${"%.2f".format(java.util.Locale.ROOT, masteryRange)}")
            results.forEach { learner ->
                appendLine(
                    "${learner.learnerId},ability=${learner.abilityTier},correct=${learner.correct}/${learner.answers}," +
                        "mean_mastery=${"%.2f".format(java.util.Locale.ROOT, learner.meanMastery)}," +
                        "evidence=${learner.validEvidenceCount},unresolved_mistakes=${learner.unresolvedMistakeCount}," +
                        "recommended_skill=${learner.recommendedSkill ?: "insufficient-evidence"}"
                )
            }
        }
        println(report)
    }
}
