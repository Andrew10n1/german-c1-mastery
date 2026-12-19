package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.datastore.preferences.core.edit
import com.example.SonareRobolectricTestRunner
import com.example.data.settings.DraftPrefs
import com.example.data.settings.draftsDataStore
import com.example.domain.engine.WritingRevisionAssessment
import com.example.domain.engine.WritingRevisionLoop
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.model.ContextTrack
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingPromptSpec
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.WritingAssessmentTarget
import com.example.ui.WritingAttemptLifecycle
import com.example.ui.WritingEvalUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.theme.forceAnimationsUnderRobolectric
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h820dp-xxhdpi")
class WritingRetryHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun sameRevisionAfterFailureAndFixedBackAcrossTheRoomAt200Percent() {
        val restore = forceAnimationsUnderRobolectric
        forceAnimationsUnderRobolectric = true
        val prompt = WritingPromptSpec("host-revision-proof", "1", topic = "Stadt ohne Autos?",
            promptDe = "Erklären Sie Ihre Position und nennen Sie ein konkretes Beispiel.", requiredRegister = "formell", minWords = 5,
            targetCollocations = emptyList(), trapCollocations = emptyList(), modelResponse = "Ein möglicher Aufbau: These, Beleg, Fazit.",
            rubricVersion = "fixture", contextTrack = ContextTrack.GENERAL, difficulty = "Test")
        val phase = mutableStateOf<WritingEvalUiState>(WritingEvalUiState.Idle)
        val attempts = WritingAttemptLifecycle()
        val loop = WritingRevisionLoop()
        var pending: WritingAttemptLifecycle.Attempt? = null
        var left = 0
        val saved = mutableListOf<Pair<String, String?>>()
        fun feed(attempt: WritingAttemptLifecycle.Attempt) {
            pending = attempt
            phase.value = WritingEvalUiState.Loading(attempt.target)
        }
        fun finish(grade: Int) {
            val request = requireNotNull(pending)
            val assessment = AdaptiveProductionAssessment(grade, mapOf("structure" to grade),
                "Die Begründung braucht ein konkretes Beispiel.", "Füge einen Beleg ein.", .7f, "host-fixture")
            val previous = request.previous
            val step = if (previous == null) loop.firstRound(request.target.draft, assessment)
                else loop.revisionRound(previous, request.target.draft, WritingRevisionAssessment(assessment, true))
            check(attempts.succeed(request, step.round))
            phase.value = WritingEvalUiState.Success(WritingDiagnosticResult("Test", grade, request.target.draft,
                assessment.feedbackDe, emptyList(), emptyList(), assessment.dimensionScores, assessment.confidence), step.round.roundNumber, request.target.isRevision,
                request.target, step.round.overallDelta)
        }
        fun node(tag: String) = compose.onNodeWithTag(tag)
        val original = "In unserer Stadt fahren viele Menschen täglich mit dem Auto."
        val revised = "Ein autofreier Marktplatz könnte mehr Raum für öffentliche Veranstaltungen schaffen."
        try {
            compose.setContent {
                GermanC1Theme {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                        WritingRouteScreen(AdaptiveProductionEvalUiState.Idle, phase.value, onEvaluate = { _, _, _ -> }, onReset = {},
                            onEvaluateWriting = { text, topic, revision, baseline ->
                                val started = attempts.start(WritingAssessmentTarget(topic, text.trim(), revision, baseline?.trim()))
                                feed((started as WritingAttemptLifecycle.Start.Ready).attempt)
                            }, onRetryWriting = { feed(requireNotNull(attempts.retry(it))) },
                            onSaveWritingSubmission = { _, _, a, b, _ -> saved += a to b },
                            onResetWritingEval = { attempts.reset(); phase.value = WritingEvalUiState.Idle },
                            onBack = { left++ }, suppliedPrompts = listOf(prompt))
                    }
                }
            }
            val back = node("writing_back_btn").assertIsDisplayed()
            val pinned = back.fetchSemanticsNode().boundsInRoot
            compose.onNodeWithText(prompt.topic).performScrollTo().performClick()
            node("writing_document_input").performScrollTo().performTextReplacement(original)
            node("writing_submit").performScrollTo().performClick().assertIsNotEnabled()
            compose.runOnIdle { finish(55) }
            node("writing_begin_revision").performScrollTo().performClick()
            node("writing_original_toggle").performScrollTo().performClick()
            node("writing_original_reference").performScrollTo().assertIsDisplayed()
            node("writing_original_toggle").performScrollTo().performClick()
            node("writing_model_toggle").performScrollTo().performClick()
            node("writing_model_panel").performScrollTo().assertIsDisplayed()
            node("writing_model_toggle").performScrollTo().performClick()
            node("writing_document_input").performScrollTo().performTextReplacement(revised)
            node("writing_submit").performScrollTo().performClick().assertIsNotEnabled()
            val expired = requireNotNull(pending)
            compose.runOnIdle {
                check(attempts.fail(expired))
                phase.value = WritingEvalUiState.Error("Die Bewertung ist gerade nicht erreichbar.", true, expired.target)
            }
            assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
            node("writing_retry").performScrollTo().assertIsDisplayed()
            snap("01-writing-revision-retry-200")
            node("writing_retry").performClick()
            compose.runOnIdle {
                val retry = requireNotNull(pending)
                assertNotEquals(expired.id, retry.id)
                assertEquals(expired.target, retry.target)
                assertSame(expired.previous, retry.previous)
                finish(72)
            }
            compose.onNodeWithText("ÜBERARBEITUNG · RUNDE 2").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("+17 Pkt. zur Vorrunde", substring = true).performScrollTo().assertIsDisplayed()
            assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
            snap("02-writing-revision-feedback-200")
            node("writing_document_input").performScrollTo().performTextReplacement("Dieser andere Text wurde nicht bewertet.")
            node("writing_complete_revision").assertDoesNotExist()
            node("writing_document_input").performTextReplacement(revised)
            node("writing_complete_revision").performScrollTo().performClick()
            compose.onNodeWithText(prompt.topic).assertIsDisplayed()
            compose.runOnIdle { assertEquals(listOf(original to null, original to revised), saved); assertEquals(0, left) }
            println("SONARE_WRITING_HOST_OK real-editor retry=exact-revision scoreDelta=from-previous back=fixed provider=not-called")
        } finally {
            forceAnimationsUnderRobolectric = restore
        }
    }

    @Test fun originalCatalogueOpensWithPhotoAndKeepsPromptAndBackDuringTheTransition() {
        val promptTitle = "Tempolimit 130 auf Autobahnen"
        var submissions = 0
        var left = 0
        val restore = forceAnimationsUnderRobolectric
        forceAnimationsUnderRobolectric = true
        try {
            compose.setContent {
                GermanC1Theme {
                    CompositionLocalProvider(LocalSonareReveal provides true) {
                        WritingRouteScreen(AdaptiveProductionEvalUiState.Idle, WritingEvalUiState.Idle,
                            onEvaluate = { _, _, _ -> }, onReset = {},
                            onEvaluateWriting = { _, _, _, _ -> submissions++ }, onRetryWriting = null,
                            onSaveWritingSubmission = { _, _, _, _, _ -> }, onResetWritingEval = {},
                            onBack = { left++ })
                    }
                }
            }
            compose.waitUntil(timeoutMillis = 14_000) { compose.onAllNodesWithText(promptTitle).fetchSemanticsNodes().isNotEmpty() }
            val back = compose.onNodeWithTag("writing_back_btn").assertIsDisplayed()
            val anchor = back.fetchSemanticsNode().boundsInRoot
            val card = compose.onNodeWithText(promptTitle).performScrollTo().assertIsDisplayed()
            snap("03-writing-real-picker")
            compose.mainClock.autoAdvance = false
            card.performClick()
            compose.mainClock.advanceTimeBy(145)
            assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
            snap("04-writing-real-open-mid")
            compose.mainClock.advanceTimeBy(620)
            compose.onNodeWithTag("writing_prompt_title").assertIsDisplayed()
            compose.onNodeWithContentDescription("0 Wörter. Mindestens 230 nötig.").assertExists()
            assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
            snap("05-writing-real-open-settled")
            back.performClick()
            compose.mainClock.advanceTimeBy(650)
            card.assertIsDisplayed()
            compose.runOnIdle { assertEquals(0, submissions); assertEquals(0, left) }
        } finally {
            compose.mainClock.autoAdvance = true
            forceAnimationsUnderRobolectric = restore
        }
    }

    @Test fun promptReturnKeepsTheLastEditEvenWhenBackPrecedesDiskWrite() {
        val suffix = UUID.randomUUID().toString()
        fun fixture(letter: String) = WritingPromptSpec("host-draft-$letter-$suffix", "1", topic = "Schreibprobe $letter",
            promptDe = "Schreiben Sie einen Prüftext.", requiredRegister = "formell", minWords = 5,
            targetCollocations = emptyList(), trapCollocations = emptyList(), modelResponse = "",
            rubricVersion = "fixture", contextTrack = ContextTrack.GENERAL, difficulty = "Test")
        val a = fixture("A")
        val b = fixture("B")
        val store = compose.activity.applicationContext.draftsDataStore
        val enteredWriteGate = CompletableDeferred<Unit>()
        val releaseWriteGate = CompletableDeferred<Unit>()
        val aKey = "writing:${a.id}:original"
        val bKey = "writing:${b.id}:original"
        val aBefore = "Der bisherige Inhalt von A."
        val aAfter = "Der letzte noch nicht geschriebene Inhalt von A."
        val bBefore = "Der unabhängige Text von B."
        runBlocking {
            withTimeout(5_000) {
                DraftPrefs.writeDraft(store, aKey, aBefore)
                DraftPrefs.writeDraft(store, bKey, bBefore)
            }
        }
        var assessments = 0
        compose.setContent {
            GermanC1Theme {
                WritingRouteScreen(AdaptiveProductionEvalUiState.Idle, WritingEvalUiState.Idle,
                    onEvaluate = { _, _, _ -> }, onReset = {},
                    onEvaluateWriting = { _, _, _, _ -> assessments++ }, onRetryWriting = null,
                    onSaveWritingSubmission = { _, _, _, _, _ -> }, onResetWritingEval = {},
                    onBack = {}, suppliedPrompts = listOf(a, b))
            }
        }
        val input = compose.onNodeWithTag("writing_document_input")
        val back = compose.onNodeWithTag("writing_back_btn")
        fun open(prompt: WritingPromptSpec) {
            compose.onNodeWithText(prompt.topic).performScrollTo().performClick()
        }
        fun waitForDraft(expected: String) {
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithTag("writing_document_input").fetchSemanticsNodes().singleOrNull()
                    ?.config?.get(SemanticsProperties.EditableText)?.text == expected
            }
        }
        open(a)
        waitForDraft(aBefore)
        // Hold the real preferences writer; do not rely on a sleep or race the executor.
        val writeGate = CoroutineScope(Dispatchers.IO).launch {
            store.edit {
                enteredWriteGate.complete(Unit)
                releaseWriteGate.await()
            }
        }
        try {
            runBlocking { withTimeout(5_000) { enteredWriteGate.await() } }
            input.performScrollTo().performTextReplacement(aAfter)
            waitForDraft(aAfter)
            back.performClick()
            input.assertDoesNotExist()
        } finally {
            releaseWriteGate.complete(Unit)
            runBlocking { withTimeout(5_000) { writeGate.join() } }
        }
        open(b)
        waitForDraft(bBefore)
        back.performClick()
        open(a)
        waitForDraft(aAfter)
        assertEquals(0, assessments)
    }

    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.writingFrames") ?: return
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
}
