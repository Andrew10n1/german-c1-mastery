package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.curriculum.C1CurriculumRepository
import com.example.domain.engine.AuthenticLessonGenerator
import com.example.domain.engine.AuthenticLessonEngine
import com.example.domain.engine.AuthenticLessonStore
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AuthenticLessonPersistenceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val dao get() = db.authenticLessonDao()
    private val store get() = AuthenticLessonStore(dao)
    private val missions get() = AuthenticLessonEngine.eligibleMissions(
        C1CurriculumRepository(context).getAuthenticListeningMissions()
    )

    @After fun close() = db.close()

    private suspend fun lesson() = requireNotNull(store.ensureDay(missions, emptySet(), emptySet(), 20780L, "baseline", 10L))

    @Test fun sameDayKeepsResourceAndFingerprintAfterLearnerChanges() = runBlocking {
        val first = lesson()
        val second = requireNotNull(store.ensureDay(missions.reversed(), emptySet(), emptySet(), 20780L, "changed", 20L))
        assertEquals(first, second)
        assertEquals(7, dao.stages(first.lessonId).size)
        assertEquals((0..6).toList(), dao.stages(first.lessonId).map { it.ordinal })
        assertEquals("SPEAKING", dao.stages(first.lessonId).first().skillId.uppercase())
        assertTrue(dao.stages(first.lessonId)[1].payloadJson.contains("keine unabhängig verifizierte Medienabschrift"))
        val retainPayload = JSONObject(dao.stages(first.lessonId).last().payloadJson)
        assertEquals("", retainPayload.getString("contextDe"))
        assertTrue(retainPayload.getString("instructionDe").contains("frühere Antworten"))
    }

    @Test fun failureIsTerminalAndKeepsFallbackPayload() = runBlocking {
        val first = lesson()
        val fallback = dao.stages(first.lessonId)
        var calls = 0
        val generator = AuthenticLessonGenerator { _, _ ->
            calls++
            Result.failure(IllegalStateException("unavailable"))
        }
        val mission = missions.first { it.id == first.resourceId }
        store.generateOnce(first.lessonId, mission, "baseline", generator) { 30L }
        store.generateOnce(first.lessonId, mission, "baseline", generator) { 40L }
        assertEquals(1, calls)
        assertEquals("FAILED", dao.get(first.lessonId)!!.generationState)
        assertEquals(fallback, dao.stages(first.lessonId))
    }

    @Test fun onlyOneCallerCanClaimGeneration() = runBlocking {
        val first = lesson()
        assertEquals(1, dao.claimGeneration(first.lessonId, 20L))
        assertEquals(0, dao.claimGeneration(first.lessonId, 21L))
        assertEquals("RUNNING", dao.get(first.lessonId)!!.generationState)
    }

    @Test fun successfulAssemblyPublishesAllStagesTogether() = runBlocking {
        val first = lesson()
        val stages = dao.stages(first.lessonId)
        val generator = AuthenticLessonGenerator { _, _ ->
            Result.success(stages.associate { stage -> stage.ordinal.toString() to JSONObject()
                .put("titleDe", "Aufgabe ${stage.ordinal}")
                .put("contextDe", "Kontext der Lernaufgabe")
                .put("instructionDe", "Begründen Sie Ihre Antwort.")
                .put("objectiveDe", "Begründet Stellung nehmen.").toString() })
        }
        store.generateOnce(first.lessonId, missions.first { it.id == first.resourceId }, "baseline", generator) { 30L }
        assertEquals("READY", dao.get(first.lessonId)!!.generationState)
        assertTrue(dao.stages(first.lessonId).all { it.payloadJson.contains("AI_GENERATED_REVIEWED_TASK") })
    }

    @Test fun missingOrOutOfOrderEvidenceCannotCompleteStage() = runBlocking {
        val first = lesson()
        val stages = dao.stages(first.lessonId)
        assertFalse(dao.completeNext(first.lessonId, stages[1].stageId, "missing", 20L))
        assertFalse(dao.completeNext(first.lessonId, stages[0].stageId, "missing", 20L))
        assertEquals(stages[0], store.nextStage(first.lessonId))
    }
    @Test fun startedTaskCannotBeReplacedByLateGeneration() = runBlocking {
        val first = lesson()
        val stages = dao.stages(first.lessonId)
        assertEquals(1, dao.claimGeneration(first.lessonId, 20L))
        assertNotNull(dao.activateNext(first.lessonId, stages.first().stageId))
        dao.publishGenerated(first.lessonId, "{}", stages.associate { it.stageId to "{}" }, 30L)
        assertEquals("FAILED", dao.get(first.lessonId)!!.generationState)
        assertEquals(stages.map { it.payloadJson }, dao.stages(first.lessonId).map { it.payloadJson })
    }

    @Test fun killedJobExpiresToFallbackWithoutRetry() = runBlocking {
        val first = lesson()
        dao.claimGeneration(first.lessonId, 20L)
        dao.expireAbandonedGeneration(21L)
        assertEquals("FAILED", dao.get(first.lessonId)!!.generationState)
        assertEquals(0, dao.claimGeneration(first.lessonId, 30L))
    }
    @Test fun generationUsesFrozenLearnerBrief() = runBlocking {
        val first = lesson()
        var supplied = ""
        store.generateOnce(first.lessonId, missions.first { it.id == first.resourceId }, "changed", AuthenticLessonGenerator { _, brief ->
            supplied = brief
            Result.failure(IllegalStateException("test failure"))
        }) { 30L }
        assertEquals("baseline", supplied)
    }
}
