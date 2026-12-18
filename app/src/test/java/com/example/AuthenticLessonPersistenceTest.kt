package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.domain.model.C1SkillDomain
import com.example.domain.engine.AuthenticLessonGenerator
import com.example.domain.engine.AuthenticLessonEngine
import com.example.domain.engine.AuthenticLessonStore
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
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

    @Test fun articleJourneyPersistsItsActualPhaseOrdinalsAndSurvivesAudioPreparation() = runBlocking {
        val article = GermanLearningResource(
            id = "publisher-article-test",
            title = "Arbeit und Gesellschaft",
            sourceName = "Deutschlandfunk",
            url = "https://www.deutschlandfunk.de/arbeit-gesellschaft-100.html",
            format = GermanResourceFormat.ARTICLE,
            summaryDe = "Ein authentischer Beitrag über Arbeit und Gesellschaft.",
            publishedAt = null,
            relatedSkills = setOf(C1SkillDomain.READING, C1SkillDomain.VOCABULARY),
            accessNoteDe = "Öffentlicher Publisher-Artikel",
            roleDe = "Hintergrundbericht"
        )
        val publisherBody = "Dies ist ein veröffentlichter Artikeltext über die Veränderungen der Arbeitswelt. Unternehmen und Beschäftigte müssen neue technische Möglichkeiten bewerten und unterschiedliche Interessen berücksichtigen. Der Beitrag beschreibt konkrete Entwicklungen, ordnet ihre Folgen ein und stellt verschiedene Perspektiven gegenüber. Außerdem werden die Auswirkungen auf den Alltag und auf zukünftige Entscheidungen ausführlich erläutert."
        val first = requireNotNull(
            store.ensureArticleDay(
                article = article,
                weakPillars = emptySet(),
                epochDay = 20787L,
                learnerBrief = "reading:baseline",
                now = 100L,
                publisherArticleBody = publisherBody,
                sourceWasCached = true,
                requestedMinutes = 35
            )
        )
        assertEquals("AUTHENTIC_ARTICLE", first.provenance)
        assertEquals(article.id, first.resourceId)
        assertEquals(article.url, first.sourceUrl)
        val stages = dao.stages(first.lessonId)
        // 2 Dec 2026 (content branch): the article journey now carries six
        // phases — LANGUAGE (2) and RETAIN (6) landed; LISTEN (3) only
        // appears for audio missions. 35 requested minutes distribute over
        // the six base beats (5/8/6/10/5/4) as 5/7/5/9/5/4.
        assertEquals(listOf(0, 1, 2, 4, 5, 6), stages.map { it.ordinal })
        assertEquals(35, stages.sumOf { it.estimatedMinutes })
        val config = JSONObject(first.validatedPayloadJson)
        assertEquals("PUBLISHER_BODY_EXCERPT", config.getString("sourceEvidenceType"))
        assertTrue(config.getString("sourceExcerptDe").length >= 180)
        assertTrue(publisherBody.contains(config.getString("sourceExcerptDe")))
        assertTrue(config.getBoolean("sourceExcerptWasCached"))
        assertTrue(stages.all { it.status == "PENDING" })
        stages.forEach { stage ->
            val payload = JSONObject(stage.payloadJson)
            assertEquals(article.id, payload.getString("sourceResourceId"))
            assertEquals("APP_AUTHORED_TASK_ON_AUTHENTIC_ARTICLE", payload.getString("provenance"))
            assertEquals("PUBLISHER_BODY_EXCERPT", payload.getString("sourceEvidenceType"))
            assertTrue(payload.getString("instructionDe").isNotBlank())
        }
        val laterAudioPreparation = store.ensureDay(
            missions, emptySet(), emptySet(), 20787L, "changed", 200L, 35
        )
        assertEquals(first, laterAudioPreparation)
        assertEquals(listOf(0, 1, 2, 4, 5, 6), dao.stages(first.lessonId).map { it.ordinal })

        val shorter = requireNotNull(
            store.ensureArticleDay(
                article = article.copy(
                    id = "publisher-article-short-goal",
                    url = "https://www.deutschlandfunk.de/short.html"
                ),
                weakPillars = emptySet(),
                epochDay = 20788L,
                learnerBrief = "reading:short-goal",
                now = 200L,
                publisherArticleBody = publisherBody,
                requestedMinutes = 23
            )
        )
        assertEquals(23, dao.stages(shorter.lessonId).sumOf { it.estimatedMinutes })
    }

    @Test fun sameDayKeepsResourceAndFingerprintAfterLearnerChanges() = runBlocking {
        val first = lesson()
        val firstStages = dao.stages(first.lessonId)
        val second = requireNotNull(store.ensureDay(missions.reversed(), emptySet(), emptySet(), 20780L, "changed", 20L))
        assertEquals(first, second)
        val persisted = dao.stages(first.lessonId)
        assertEquals(firstStages, persisted)
        assertEquals((0..6).toList(), persisted.map { it.ordinal })
        assertEquals(listOf("LISTENING", "LISTENING", "LISTENING"), persisted.take(3).map { it.skillId.uppercase() })
        assertEquals("SPEAKING", persisted[4].skillId.uppercase())
        assertTrue(persisted.take(3).all { it.evidenceObservationId == null && it.status == "PENDING" })
        val inputPayload = JSONObject(persisted[1].payloadJson)
        assertTrue(
            "Input stage must say that no transcript is available",
            inputPayload.getString("instructionDe").contains("Ein Transkript steht für diesen Schritt nicht zur Verfügung")
        )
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


    @Test fun legacyCompletedEvidenceMapsToEquivalentSevenStageActivities() = runBlocking {
        val mission = missions.first()
        val lessonId = AuthenticLessonStore.lessonKey(20781L, mission.id)
        val legacy = com.example.data.local.AuthenticLessonEntity(
            lessonId = lessonId,
            resourceId = mission.id,
            epochDay = 20781L,
            learnerFingerprint = "legacy",
            sourceTitle = mission.title,
            sourceUrl = mission.externalUrl,
            provenance = "legacy three-stage lesson",
            generationState = "FAILED",
            generationError = null,
            validatedPayloadJson = JSONObject()
                .put("learnerBrief", "legacy brief")
                .put("requestedMinutes", 35).toString(),
            createdAt = 10L,
            updatedAt = 10L
        )
        val oldStages = listOf(
            com.example.data.local.AuthenticLessonStageEntity(
                stageId = lessonId + "_stage_0", lessonId = lessonId, ordinal = 0,
                skillId = "READING", estimatedMinutes = 6, status = "COMPLETED",
                payloadJson = "{}", evidenceObservationId = "evidence-reading", completedAt = 100L
            ),
            com.example.data.local.AuthenticLessonStageEntity(
                stageId = lessonId + "_stage_1", lessonId = lessonId, ordinal = 1,
                skillId = "SPEAKING", estimatedMinutes = 7, status = "COMPLETED",
                payloadJson = "{}", evidenceObservationId = "evidence-production", completedAt = 200L
            ),
            com.example.data.local.AuthenticLessonStageEntity(
                stageId = lessonId + "_stage_2", lessonId = lessonId, ordinal = 2,
                skillId = "VOCABULARY", estimatedMinutes = 5, status = "PENDING",
                payloadJson = "{}", evidenceObservationId = null, completedAt = null
            )
        )
        dao.ensureLesson(legacy, oldStages)

        val upgraded = requireNotNull(
            store.ensureDay(missions, emptySet(), emptySet(), 20781L, "new brief", 300L, 45)
        )
        val upgradedStages = dao.stages(lessonId)
        assertEquals(7, upgradedStages.size)
        assertEquals("FAILED", upgraded.generationState)
        val input = upgradedStages[1]
        val produce = upgradedStages[4]
        assertEquals("COMPLETED", input.status)
        assertEquals(lessonId + "_stage_0", input.stageId)
        assertEquals("evidence-reading", input.evidenceObservationId)
        assertEquals(100L, input.completedAt)
        assertEquals("COMPLETED", produce.status)
        assertEquals(lessonId + "_stage_1", produce.stageId)
        assertEquals("evidence-production", produce.evidenceObservationId)
        assertEquals(200L, produce.completedAt)
        assertTrue(upgradedStages[0].stageId.contains("_v2_stage_0"))
        assertEquals((0..6).toList(), upgradedStages.map { it.ordinal })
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
