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
        assertTrue(controller.beginAuthenticLessonStage(lesson.lessonId, stages[0].stageId))
        val result = controller.assessAuthenticLessonStage(lesson.lessonId, stages[0].stageId,
            "Der Beitrag stellt unterschiedliche Positionen dar. Entscheidend ist, die Begründungen zu vergleichen und die Grenzen der Aussagen zu berücksichtigen.")
        assertTrue(result.exceptionOrNull()?.message, result.isSuccess)
        assertEquals("COMPLETED", owner.stages(lesson.lessonId)[0].status)
        val observation = owner.evidence("lesson-evidence:${stages[0].stageId}")!!
        assertTrue(observation.isValid)
        assertEquals(stages[0].stageId, observation.promptId)
        assertEquals(75, observation.scorePercent)
        assertEquals(1, calls)
        assertTrue(controller.assessAuthenticLessonStage(lesson.lessonId, stages[0].stageId, "Noch einmal").isFailure)
        assertEquals(1, calls)
        assertEquals(1, db.diagnosticDao().getMasteryEvents().count { it.observationId == observation.observationId })
    }
}
