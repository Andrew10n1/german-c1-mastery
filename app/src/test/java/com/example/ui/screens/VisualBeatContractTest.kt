package com.example.ui.screens

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.C1Pillar
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualSceneType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * TRACK B activity contract (build-lane brief, 6 Dec 2026, worker 3):
 *  - resolveVisualBeatType maps every current DailyBeatType explicitly; anything
 *    else (future enum values, raw strings that are not exact enum names) resolves
 *    to UNKNOWN, never to a silently wrong renderer;
 *  - beatHasRenderableContent requires a real scenario/question for TRANSFER;
 *  - unknown beats record Viewed, never Practised (DiagnosticController drops
 *    beat-type names it cannot recognize).
 */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class VisualBeatContractTest {

    private fun beat(type: DailyBeatType) = DailySessionBeat(
        id = "test-${type.name}",
        sectorNumber = 1,
        beatType = type,
        title = "Test",
        controllerReason = "test",
        estimatedMinutes = 3,
        targetPillar = C1Pillar.NOMINALISIERUNG
    )

    // --- every beat type maps explicitly ---

    @Test
    fun `every current DailyBeatType maps to its explicit visual type`() {
        val expected = mapOf(
            DailyBeatType.TEXTBOOK_VISUAL_BLUEPRINT to VisualBeatType.VISUAL_LESSON,
            DailyBeatType.ADAPTIVE_PROBE_BURST to VisualBeatType.VISUAL_LESSON,
            DailyBeatType.BLIND_LISTENING_SCENE to VisualBeatType.VISUAL_STORY,
            DailyBeatType.SRS_VOCAB_BURST to VisualBeatType.VISUAL_MEMORY,
            DailyBeatType.ADAPTIVE_PRODUCTION to VisualBeatType.VISUAL_PRODUCTION,
            DailyBeatType.SPONTANEOUS_SPEAKING to VisualBeatType.VISUAL_PRODUCTION,
            DailyBeatType.LIVE_TACTICAL_TRANSFER to VisualBeatType.VISUAL_SITUATION,
            DailyBeatType.NATIVE_MEDIA_IMMERSION to VisualBeatType.VISUAL_MEDIA,
            DailyBeatType.DELAYED_TRANSFER to VisualBeatType.VISUAL_TRANSFER,
            DailyBeatType.NATIVE_SPEED_ECHO to VisualBeatType.VISUAL_TEMPO
        )
        // The map must cover the whole enum: a new value missing here fails the test.
        assertEquals(DailyBeatType.entries.toSet(), expected.keys)
        expected.forEach { (type, visual) ->
            assertEquals("resolveVisualBeatType(${type.name})", visual, resolveVisualBeatType(beat(type)))
        }
        // None of the current values may resolve to UNKNOWN.
        DailyBeatType.entries.forEach { type ->
            assertTrue("${type.name} must not resolve UNKNOWN", resolveVisualBeatType(beat(type)) != VisualBeatType.UNKNOWN)
        }
    }

    // --- unknown strings never guess a renderer ---

    @Test
    fun `exact enum names resolve like their enum value`() {
        DailyBeatType.entries.forEach { type ->
            assertEquals(resolveVisualBeatType(beat(type)), visualBeatTypeForRawName(type.name))
        }
    }

    @Test
    fun `unknown raw names resolve to UNKNOWN`() {
        assertEquals(VisualBeatType.UNKNOWN, visualBeatTypeForRawName(""))
        assertEquals(VisualBeatType.UNKNOWN, visualBeatTypeForRawName("NOPE"))
        assertEquals(VisualBeatType.UNKNOWN, visualBeatTypeForRawName("blind_listening_scene")) // case must match exactly
        assertEquals(VisualBeatType.UNKNOWN, visualBeatTypeForRawName("BLIND_LISTEN")) // legacy marker is not a type
        assertEquals(VisualBeatType.UNKNOWN, visualBeatTypeForRawName("VISUAL_COMPLETE")) // the viewed marker is not a type
    }

    // --- TRANSFER gate: real scenario/question required ---

    @Test
    fun `transfer beat without a scenario or question is not renderable`() {
        assertFalse(beatHasRenderableContent(beat(DailyBeatType.DELAYED_TRANSFER), moduleAvailable = false))
    }

    @Test
    fun `transfer beat with a real question is renderable`() {
        val withExercise = beat(DailyBeatType.DELAYED_TRANSFER).copy(personalizedExercise = transferExercise())
        assertTrue(beatHasRenderableContent(withExercise, moduleAvailable = false))
    }

    private fun transferExercise() = PersonalizedExercise(
        id = "ex_transfer",
        scenarioFamilyId = "fam_transfer",
        title = "Titel",
        skill = "TRANSFER",
        subskill = "sub",
        context = "EVERYDAY",
        subRegister = "Standard",
        difficulty = "C1.1",
        visualSceneType = VisualSceneType.fromRaw("WAVEFORM_RADAR"),
        learningObjective = "Ziel",
        germanInput = "Standard-Eingabe",
        audioRequirements = AudioDeliverySpec("Stil", 1, "Standard", "synthetisch", ""),
        speakers = emptyList(),
        transcriptTurns = emptyList(),
        transcript = "",
        connectedSpeechReductions = emptyList(),
        vocabulary = emptyList(),
        usefulExpressions = emptyList(),
        grammarPatterns = emptyList(),
        comprehensionTasks = emptyList(),
        speakingTask = "Beschreiben Sie die Situation.",
        interactionTask = "",
        expectedResponseCharacteristics = emptyList(),
        understandableBaseline = UnderstandableBaseline("", ""),
        acceptableAlternatives = emptyList(),
        errorClassifications = emptyList(),
        correctionGuidance = "",
        transferTask = "Transfer",
        delayedRetrievalTarget = "",
        reviewSchedule = ""
    )

    // --- evidence: unknown beat types record Viewed, never Practised ---

    @Test
    fun `recordPersonalizedBeat ignores beat-type names it cannot recognize`() = runTest {
        com.example.TestDns.install()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val freshDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val curriculum = C1CurriculumRepository(context)
        val controller = DiagnosticController(freshDb.diagnosticDao(), curriculum, geminiService = GeminiC1Service())
        controller.ensureInitialized()
        val dao = freshDb.diagnosticDao()
        val sampleEx = curriculum.getPersonalizedLibrary().exercises.first()

        val completionsBefore = dao.getAllPillarMasteryOnce().associate { it.pillarId to it.activityCompletionCount }

        // An unrecognized name writes nothing — the step is Viewed, not Practised.
        controller.recordPersonalizedBeat(sampleEx.id, "SOME_FUTURE_BEAT_TYPE")
        assertNull(dao.getRepoUnitProgressById(sampleEx.id))
        assertEquals(completionsBefore, dao.getAllPillarMasteryOnce().associate { it.pillarId to it.activityCompletionCount })

        // A recognized current DailyBeatType name still records practice evidence.
        controller.recordPersonalizedBeat(sampleEx.id, "TEXTBOOK_VISUAL_BLUEPRINT")
        assertNotNull(dao.getRepoUnitProgressById(sampleEx.id))

        freshDb.close()
    }
}
