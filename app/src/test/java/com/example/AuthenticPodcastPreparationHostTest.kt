package com.example

import com.example.data.curriculum.YearExpansionLoader
import com.example.data.local.AuthenticLessonDao
import com.example.data.local.AuthenticLessonEntity
import com.example.data.local.AuthenticLessonStageEntity
import com.example.data.local.DiagnosticDao
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.AuthenticLessonEngine
import com.example.domain.engine.CurriculumGateway
import com.example.domain.engine.DiagnosticController
import com.example.domain.engine.GeminiCoachingPort
import com.example.domain.engine.SessionPhase
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.C1SkillDomain
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy

/** Real composer/controller and DAO default logic with a synthetic in-memory backing port. */
class AuthenticPodcastPreparationHostTest {
    @Suppress("UNCHECKED_CAST")
    private fun bundled(): List<AuthenticListeningMission> {
        val path = "app/src/main/assets/c1_year_authentic_missions.json"
        val file = listOf(File(path), File("..", path)).first { it.isFile }
        val data = JSONObject(file.readText()).getJSONArray("authenticMissions")
        val reader = YearExpansionLoader::class.java.getDeclaredMethod("parseAuthenticMissions", JSONArray::class.java)
        reader.isAccessible = true
        return reader.invoke(YearExpansionLoader, data) as List<AuthenticListeningMission>
    }

    @Test fun allBundledPodcastLessonsKeepTheSameRealSourceAndListeningBecomesSelfCheck() {
        val missions = bundled()
        assertEquals(10, missions.size)
        missions.forEach { mission ->
            val plan = AuthenticLessonEngine.assembleFromMission(mission, 20_001L, 35)
            assertEquals(listOf(0, 1, 2, 3, 6), plan.beats.filter { it.authenticPracticeOnly }.map { it.authenticLessonStageOrdinal })
            val selfCheck = plan.beats[SessionPhase.LISTEN.ordinal]
            assertEquals(mission, selfCheck.authenticListeningMission)
            assertTrue(selfCheck.quizProbes.isEmpty())
            for (phase in listOf(SessionPhase.PRODUCE, SessionPhase.REFINE)) {
                assertFalse(plan.beats[phase.ordinal].authenticPracticeOnly)
            }
            assertEquals((0..6).toList(), plan.beats.map { it.authenticLessonStageOrdinal })
        }
    }

    @Test fun unscoredNavigationIsOrderedIdempotentAndNeverInvokesTheEvaluator() = runBlocking {
        val f = Scenario(bundled().first())
        assertFalse(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, f.rows[1].stageId))
        for (i in 0..3) {
            val stageId = f.rows[i].stageId
            assertTrue(f.controller.assessAuthenticLessonStage(f.lesson.lessonId, stageId, "Keine Wertung").isFailure)
            assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, stageId))
            assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, stageId))
            assertNull(f.rows[i].evidenceObservationId)
        }
        assertEquals(4, f.noScoreWrites)
        assertEquals(0, f.scoredWriteLinks)
        assertEquals(0, f.evaluations)
        assertFalse(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, f.rows[4].stageId))
    }

    @Test fun missingTextDoesNotBecomeReadingEvidenceOutsideThePreparationUi() = runBlocking {
        val f = Scenario(bundled().first())
        f.rows[0] = f.rows[0].copy(ordinal = SessionPhase.PRODUCE.ordinal, skillId = "READING")
        val r = f.controller.assessAuthenticLessonStage(f.lesson.lessonId, f.rows[0].stageId, "Keine Originalquelle")
        assertTrue(r.isFailure)
        assertTrue(r.exceptionOrNull()?.message.orEmpty().contains("keine Lesebewertung"))
        assertEquals(0, f.evaluations)
        assertEquals(0, f.scoredWriteLinks)
    }

    @Test fun coldListeningReceiptIsRecoveredWithoutAnotherScore() = runBlocking {
        val f = Scenario(bundled().first())
        for (i in 0..2) assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, f.rows[i].stageId))
        val listen = f.rows[SessionPhase.LISTEN.ordinal]
        val receipt = LearningObservationEntity("lesson-evidence:${listen.stageId}", null, "AUTHENTIC_LESSON_STAGE",
            "old-listen", null, 71, "{}", "{}", "existing", 0.8f, true, null, listen.stageId, null, 15L, "LISTENING")
        f.receipt = receipt
        assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, listen.stageId))
        assertEquals(receipt.observationId, f.rows[3].evidenceObservationId)
        assertEquals(receipt, f.receipt)
        assertEquals(3, f.noScoreWrites)
        assertEquals(1, f.scoredWriteLinks)
        assertEquals(0, f.evaluations)
    }

    @Test fun closedRecallCannotScoreClaimsAboutAnUnboundEpisodeAndDoesNotRevealTheSource() = runBlocking {
        val f = Scenario(bundled().first())
        val recallOrdinal = SessionPhase.RETAIN.ordinal
        for (i in 0 until recallOrdinal) f.rows[i] = f.rows[i].copy(status = "COMPLETED")
        val recall = f.rows[recallOrdinal].copy(skillId = "RETENTION")
        f.rows[recallOrdinal] = recall
        assertTrue(f.controller.assessAuthenticLessonStage(f.lesson.lessonId, recall.stageId, "Zwei angebliche Details").isFailure)
        assertEquals(0, f.evaluations)
        assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, recall.stageId))
        assertNull(f.rows[recallOrdinal].evidenceObservationId)
        assertEquals(1, f.noScoreWrites)
        assertEquals(0, f.scoredWriteLinks)
        val plan = AuthenticLessonEngine.assembleFromMission(bundled().first(), f.lesson.epochDay, 35)
        val prompt = plan.beats[recallOrdinal].adaptiveProductionPrompts.single()
        assertEquals("", prompt.contextDe)
        assertNull(prompt.sourceResourceTitle)
        assertNull(prompt.sourceResourceUrl)
    }

    @Test fun publisherReadingUsesTheActualTextRatherThanStoredSummary() = runBlocking {
        val base = bundled().first()
        val targets = base.keyCollocationsToCatch.take(2).joinToString(" und ")
        val sentence = "Ein vollständig bereitgestelltes Testtranskript verwendet $targets als Beispiel."
        val mission = base.copy(transcriptOrigin = "PUBLISHER", transcriptDe = List(25) { sentence }.joinToString(" "))
        val f = Scenario(mission)
        fun payload(context: String) = JSONObject().put("titleDe", "Testaufgabe").put("contextDe", context)
            .put("instructionDe", "Unterscheide These und Beispiel.").put("objectiveDe", "Belege verstehen").toString()
        val phase = SessionPhase.INPUT.ordinal
        f.rows[0] = f.rows[0].copy(ordinal = phase, skillId = "READING", payloadJson = payload("Nur der Titel"))
        assertTrue(f.controller.assessAuthenticLessonStage(f.lesson.lessonId, f.rows[0].stageId, "Eine Antwort").isFailure)
        assertEquals(0, f.evaluations)
        val anchoredContext = AuthenticLessonEngine.assembleFromMission(mission, f.lesson.epochDay, 35)
            .beats[phase].adaptiveProductionPrompts.single().contextDe
        f.rows[0] = f.rows[0].copy(payloadJson = payload(anchoredContext))
        val error = runCatching { f.controller.assessAuthenticLessonStage(f.lesson.lessonId, f.rows[0].stageId, "Eine Antwort") }.exceptionOrNull()
        assertTrue(error?.message.orEmpty().startsWith("Evaluator must remain offline: evaluateProductionPrompt"))
        assertEquals(1, f.evaluations)
        assertEquals(anchoredContext, f.attemptedAssessment?.contextDe)
        assertTrue(f.attemptedAssessment?.contextDe.orEmpty().contains(sentence))
    }

    @Test fun frozenResponseAfterACrashIsLinkedNotOverwrittenOrRegraded() = runBlocking {
        val f = Scenario(bundled().first())
        val stage = f.rows[0].copy(skillId = "READING")
        f.rows[0] = stage
        val receipt = LearningObservationEntity("lesson-evidence:${stage.stageId}", null, "AUTHENTIC_LESSON_STAGE",
            "old", null, 73, "{}", "{}", "existing", 0.8f, true, null, stage.stageId, null, 15L, "READING")
        f.receipt = receipt
        assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, stage.stageId))
        assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, stage.stageId))
        assertEquals(receipt.observationId, f.rows[0].evidenceObservationId)
        assertEquals(receipt, f.receipt)
        assertEquals(0, f.noScoreWrites)
        assertEquals(1, f.scoredWriteLinks)
        assertEquals(0, f.evaluations)
    }

    @Test fun speakingCannotBeScoredFromTypedPartialEditedOrWrongStageInput() = runBlocking {
        val f = Scenario(bundled().first())
        (0..3).forEach { assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, f.rows[it].stageId)) }
        val stage = f.rows[4].copy(skillId = "SPEAKING", payloadJson = JSONObject()
            .put("titleDe", "Eigenständige Stellungnahme").put("contextDe", "")
            .put("instructionDe", "Begründe deine Position.").put("objectiveDe", "Zusammenhängend sprechen").toString())
        f.rows[4] = stage
        val line = "Ich habe zwei gegensätzliche Argumente gehört und möchte sie kurz einordnen."
        assertTrue(f.controller.assessAuthenticLessonStage(f.lesson.lessonId, stage.stageId, line).isFailure)
        val take = com.example.domain.engine.AuthenticSpeechTake(stage.stageId)
        val old = requireNotNull(take.begin(allowed = true))
        take.invalidate()
        val current = requireNotNull(take.begin(allowed = true))
        assertFalse(take.final(old, line))
        assertTrue(take.awaitFinal(current))
        assertNull(take.accept(current, stage.stageId))
        assertTrue(take.final(current, line))
        assertNull(take.accept(current, f.rows[5].stageId))
        val accepted = requireNotNull(take.accept(current, stage.stageId))
        assertNull(take.accept(current, stage.stageId))
        assertTrue(f.controller.assessAuthenticLessonStage(f.lesson.lessonId, stage.stageId, "$line Nachtrag", accepted).isFailure)
        assertEquals(0, f.evaluations)
        assertEquals("PENDING", f.rows[4].status)
        assertEquals(0, f.scoredWriteLinks)
        val terminal = runCatching {
            f.controller.assessAuthenticLessonStage(f.lesson.lessonId, stage.stageId, line, accepted)
        }.exceptionOrNull()
        assertTrue(terminal?.message.orEmpty().startsWith("Evaluator must remain offline: evaluateProductionPrompt"))
        assertEquals(C1SkillDomain.SPEAKING, f.attemptedAssessment?.skill)
        assertEquals(1, f.evaluations)
    }

    @Test fun interruptedSpeakingReceiptRecoversOnceWithoutMicOrRegrading() = runBlocking {
        val f = Scenario(bundled().first())
        (0..3).forEach { assertTrue(f.controller.completeAuthenticLessonPreparation(f.lesson.lessonId, f.rows[it].stageId)) }
        val stage = f.rows[4].copy(skillId = "SPEAKING")
        f.rows[4] = stage
        val evidence = LearningObservationEntity("lesson-evidence:${stage.stageId}", null, "AUTHENTIC_LESSON_STAGE",
            "speech-test", null, 73, "{}", JSONObject().put("lessonId", f.lesson.lessonId)
                .put("stageId", stage.stageId).put("responseModality", "CONFIRMED_MIC_TRANSCRIPT")
                .put("response", "Eine getestete eigene Stellungnahme.").put("feedbackDe", "Weiter zum Beleg.").toString(),
            "test", 0.8f, true, null, stage.stageId, null, 25L, "SPEAKING")
        f.receipt = evidence.copy(rawEvidenceJson = "{}")
        assertNull(f.controller.recoverAuthenticSpeakingReceipt(f.lesson.lessonId))
        assertNull(f.rows[4].evidenceObservationId)
        f.receipt = evidence
        assertNull(f.controller.recoverAuthenticSpeakingReceipt(f.lesson.lessonId, f.rows[5].stageId))
        val recovered = requireNotNull(f.controller.recoverAuthenticSpeakingReceipt(f.lesson.lessonId))
        assertEquals(73, recovered.scorePercent)
        assertEquals(evidence.observationId, f.rows[4].evidenceObservationId)
        assertEquals("PENDING", f.rows[5].status)
        assertNull(f.controller.recoverAuthenticSpeakingReceipt(f.lesson.lessonId))
        assertEquals(1, f.scoredWriteLinks)
        assertEquals(0, f.evaluations)
        assertEquals(evidence, f.receipt)
    }

    private class Scenario(mission: AuthenticListeningMission) {
        val lesson = AuthenticLessonEntity("lesson", mission.id, 20_001L, "fixture", mission.title,
            mission.externalUrl, "Original repository task", "NOT_REQUESTED", null, "{}", 10L, 10L)
        val rows = (0..6).map { stage ->
            AuthenticLessonStageEntity("s$stage", lesson.lessonId, stage, "LISTENING", 1, "PENDING", "{}", null, null)
        }.toMutableList()
        var receipt: LearningObservationEntity? = null
        var noScoreWrites = 0
        var scoredWriteLinks = 0
        var evaluations = 0
        var attemptedAssessment: AdaptiveProductionPrompt? = null
        private val owner = stub(AuthenticLessonDao::class.java) { n, args ->
            when (n) {
                "observeLessons" -> flowOf(listOf(lesson))
                "observeStages" -> flowOf(rows.toList())
                "get" -> if (args[0] == lesson.lessonId) lesson else null
                "stages" -> if (args[0] == lesson.lessonId) rows.toList() else emptyList<AuthenticLessonStageEntity>()
                "evidence" -> receipt?.takeIf { it.observationId == args[0] }
                "activate" -> {
                    val i = rows.indexOfFirst { it.stageId == args[0] }
                    rows[i] = rows[i].copy(status = "ACTIVE")
                    Unit
                }
                "markUnscoredComplete" -> {
                    val i = rows.indexOfFirst { it.stageId == args[0] }
                    rows[i] = rows[i].copy(status = "COMPLETED", completedAt = args[1] as Long)
                    noScoreWrites++
                    1
                }
                "markCompleted" -> {
                    val i = rows.indexOfFirst { it.stageId == args[0] }
                    rows[i] = rows[i].copy(status = "COMPLETED", evidenceObservationId = args[1] as String, completedAt = args[2] as Long)
                    scoredWriteLinks++
                    1
                }
                else -> error("Unexpected DAO call: $n")
            }
        }
        val controller = DiagnosticController(
            stub(DiagnosticDao::class.java) { n, _ -> error("Unexpected learning write/read: $n") },
            stub(CurriculumGateway::class.java) { n, _ ->
                if (n == "getAuthenticListeningMissions") listOf(mission) else error("Unexpected curriculum call: $n")
            },
            stub(GeminiCoachingPort::class.java) { n, args ->
                evaluations++
                attemptedAssessment = args.firstOrNull() as? AdaptiveProductionPrompt
                error("Evaluator must remain offline: $n")
            },
            lessonDao = owner
        )
    }
}

private fun <T : Any> stub(type: Class<T>, dispatch: (String, Array<out Any?>) -> Any?): T = requireNotNull(type.cast(
    Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { proxy, method, incoming ->
        val args = incoming ?: emptyArray<Any?>()
        // The test runs on the host JDK; Android's compile stubs omit this JDK API.
        if (method.isDefault) InvocationHandler::class.java.getMethod(
            "invokeDefault", Any::class.java, Method::class.java, Array<Any?>::class.java
        ).invoke(null, proxy, method, args) else dispatch(method.name, args)
    }
))
