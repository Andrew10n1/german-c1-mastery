package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AdaptiveGeminiJsonClient
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.AuthenticLessonStore
import com.example.domain.engine.DiagnosticController
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class AuthenticLessonAssessmentTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val curriculum = C1CurriculumRepository(context)
    private var calls = 0
    private val service = GeminiC1Service(AdaptiveGeminiJsonClient {
        calls++
        """{"assessmentStatus":"complete","scorePercent":75,
        "dimensionScores":{"grammar":75,"lexicalRange":75,"coherence":75,"communication":75,"naturalness":75},
        "assessmentConfidence":80,"feedbackDe":"Die Antwort ist klar strukturiert.","nextStepDe":"Begründen Sie genauer."}"""
    })
    private val controller = DiagnosticController(db.diagnosticDao(), curriculum, service, lessonDao = db.authenticLessonDao())
    @After fun close() = db.close()

    @Test fun stageOwnsScoredEvidenceAndCannotBeCountedTwice() = runBlocking {
        val owner = db.authenticLessonDao()
        val lesson = requireNotNull(AuthenticLessonStore(owner).ensureDay(
            curriculum.getAuthenticListeningMissions(), emptySet(), emptySet(), 20780L, "test", 10L))
        val stages = owner.stages(lesson.lessonId)
        assertFalse(controller.beginAuthenticLessonStage(lesson.lessonId, stages[1].stageId))
        assertFalse(controller.completeAuthenticLessonPreparation(lesson.lessonId, stages[2].stageId))
        for (stage in stages.take(4)) {
            assertTrue(controller.beginAuthenticLessonStage(lesson.lessonId, stage.stageId))
            assertTrue(controller.assessAuthenticLessonStage(lesson.lessonId, stage.stageId, "Nicht bewertete Hörarbeit.").isFailure)
            assertEquals(0, calls)
            assertTrue(controller.completeAuthenticLessonPreparation(lesson.lessonId, stage.stageId))
            assertTrue(controller.completeAuthenticLessonPreparation(lesson.lessonId, stage.stageId))
            assertNull(owner.evidence("lesson-evidence:${stage.stageId}"))
            assertNull(owner.stages(lesson.lessonId)[stage.ordinal].evidenceObservationId)
        }
        val production = stages[4]
        assertEquals("SPEAKING", production.skillId)
        assertFalse(controller.completeAuthenticLessonPreparation(lesson.lessonId, production.stageId))
        assertTrue(controller.beginAuthenticLessonStage(lesson.lessonId, production.stageId))
        val spoken = "Der Beitrag stellt unterschiedliche Positionen dar. Entscheidend ist, die Begründungen zu vergleichen und die Grenzen der Aussagen zu berücksichtigen."
        assertTrue(controller.assessAuthenticLessonStage(lesson.lessonId, production.stageId, spoken).isFailure)
        assertNull(owner.evidence("lesson-evidence:${production.stageId}"))
        assertEquals(0, calls)
        val take = com.example.domain.engine.AuthenticSpeechTake(production.stageId)
        val attempt = requireNotNull(take.begin(allowed = true))
        assertTrue(take.final(attempt, spoken))
        assertNull(take.accept(attempt, "other-stage"))
        val accepted = requireNotNull(take.accept(attempt, production.stageId))
        assertTrue(controller.assessAuthenticLessonStage(lesson.lessonId, production.stageId, spoken + " edit", accepted).isFailure)
        assertEquals(0, calls)
        val result = controller.assessAuthenticLessonStage(lesson.lessonId, production.stageId, spoken, accepted)
        assertTrue(result.exceptionOrNull()?.message, result.isSuccess)
        assertEquals("COMPLETED", owner.stages(lesson.lessonId)[4].status)
        val observation = owner.evidence("lesson-evidence:${production.stageId}")!!
        assertTrue(observation.isValid)
        assertEquals(production.stageId, observation.promptId)
        assertEquals("SPEAKING", observation.skillId)
        assertEquals("CONFIRMED_MIC_TRANSCRIPT", org.json.JSONObject(observation.rawEvidenceJson).getString("responseModality"))
        assertEquals(75, observation.scorePercent)
        assertEquals(1, calls)
        assertTrue(controller.assessAuthenticLessonStage(lesson.lessonId, production.stageId, spoken, accepted).isFailure)
        assertEquals(1, calls)
        assertEquals(1, db.diagnosticDao().getMasteryEvents().count { it.observationId == observation.observationId })
    }
    @Test fun coldUnlinkedFrozenReceiptIsLinkedWithoutRegradingOrReplacingIt() = runBlocking {
        val owner = db.authenticLessonDao()
        val lesson = requireNotNull(AuthenticLessonStore(owner).ensureDay(
            curriculum.getAuthenticListeningMissions(), emptySet(), emptySet(), 20780L, "test", 10L))
        val stage = owner.stages(lesson.lessonId)[1]
        val oldReadingStage = stage.copy(skillId = "READING")
        owner.replaceStagesForJourneyVersion(lesson.lessonId,
            owner.stages(lesson.lessonId).map { if (it.stageId == stage.stageId) oldReadingStage else it },
            "NOT_REQUESTED", null, lesson.validatedPayloadJson, 15L)
        val first = owner.stages(lesson.lessonId)[0]
        assertTrue(controller.completeAuthenticLessonPreparation(lesson.lessonId, first.stageId))
        val frozen = com.example.data.local.LearningObservationEntity(
            observationId = "lesson-evidence:${stage.stageId}", sessionId = null, taskType = "AUTHENTIC_LESSON_STAGE",
            itemVersion = "frozen", pillarId = null, scorePercent = 73, dimensionsJson = "{}",
            rawEvidenceJson = "{}", evaluatorVersion = "old", confidence = 0.8f, isValid = true,
            validityReason = null, promptId = stage.stageId, recordingUri = null, createdAt = 20L, skillId = "READING")
        db.diagnosticDao().upsertLearningObservation(frozen)
        assertTrue(controller.completeAuthenticLessonPreparation(lesson.lessonId, stage.stageId))
        assertTrue(controller.completeAuthenticLessonPreparation(lesson.lessonId, stage.stageId))
        val after = owner.stages(lesson.lessonId)[1]
        assertEquals(stage.stageId, after.stageId)
        assertEquals("READING", after.skillId)
        assertEquals(frozen.observationId, after.evidenceObservationId)
        assertEquals(frozen, owner.evidence(frozen.observationId))
        assertEquals(0, calls)
    }

}
