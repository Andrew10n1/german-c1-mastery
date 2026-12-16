package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import com.example.SonareRobolectricTestRunner
import com.example.ai.GeminiC1Service
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.DiagnosticController
import com.example.domain.model.C1Pillar
import com.example.domain.model.WritingDiagnosticResult
import com.example.ui.AdaptiveProductionEvalUiState
import com.example.ui.WritingEvalUiState
import com.example.ui.WritingSubmissionRequest
import com.example.ui.theme.GermanC1Theme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Prod screens and local Room. Feedback in these tests is deterministic, not a language assessment. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class WritingRevisionFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
    private fun edit(text: String) {
        compose.onNodeWithTag("writing-draft-editor").performScrollTo().performTextReplacement(text)
        compose.onNodeWithTag("writing-draft-editor").assertTextContains(text)
    }

    private fun diagnostic(score: Int, text: String) = WritingDiagnosticResult(
        "Fixture", score, "", text, emptyList(), emptyList(), emptyMap(), .8f
    )

    @Test fun standaloneCannotFinishWithAnotherDraftsFeedbackAndRetriesTheExactRevision() {
        val context = compose.activity.applicationContext
        val repo = C1CurriculumRepository.getInstance(context)
        val prompt = repo.getWritingPrompts().first()
        val original = List(prompt.minWords + 5) { "Beispiel" }.joinToString(" ")
        val revised = original.replaceFirst("Beispiel", "Alternative")
        val editedAgain = revised.replaceFirst("Alternative", "Präzisierung")
        val state = mutableStateOf<WritingEvalUiState>(WritingEvalUiState.Idle)
        val evaluated = mutableListOf<WritingSubmissionRequest>()
        val retried = mutableListOf<WritingSubmissionRequest>()
        val saved = mutableListOf<String?>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.diagnosticDao()
        val controller = DiagnosticController(dao, repo, GeminiC1Service())
        try {
            runBlocking { controller.ensureInitialized() }
            compose.setContent { GermanC1Theme {
                WritingRouteScreen(
                    evalState = AdaptiveProductionEvalUiState.Idle,
                    writingEvalState = state.value,
                    onEvaluate = { _, _, _ -> },
                    onReset = {},
                    onEvaluateWriting = { request ->
                        evaluated.add(request)
                        state.value = when (request.draft) {
                            original -> WritingEvalUiState.Success(request, diagnostic(65, "Fixture first"), 1)
                            revised -> WritingEvalUiState.Error(request, "Fixture revision failure", canRetry = true)
                            else -> WritingEvalUiState.Success(request, diagnostic(86, "Fixture edited"), 3, 3)
                        }
                    },
                    onRetryWriting = { request ->
                        retried.add(request)
                        state.value = WritingEvalUiState.Success(request, diagnostic(83, "Fixture revision"), 2, 18)
                    },
                    // Keep the old host result simulated on edits; the real UI must still hide it immediately.
                    onInvalidateWriting = {},
                    onSaveWritingSubmission = { id, type, draft, rewrite, result ->
                        controller.saveWritingSubmission(id, type, draft, rewrite, result)
                        saved.add(rewrite)
                        true
                    },
                    onResetWritingEval = { state.value = WritingEvalUiState.Idle },
                    onBack = {}
                )
            } }
            compose.waitUntil(15_000) { compose.onAllNodes(hasText(prompt.topic)).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(prompt.topic).performScrollTo().performClick()
            edit(original)
            click("writing-evaluate")
            click("writing-enter-revision")
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasText("Überarbeitete Fassung (eigenständige Korrektur)")).fetchSemanticsNodes().isNotEmpty()
            }
            edit(revised)
            compose.onNodeWithText("Fixture first").assertDoesNotExist()
            compose.onNodeWithTag("writing-finish").assertDoesNotExist()
            assertEquals(listOf<String?>(null), saved)

            click("writing-evaluate")
            compose.onNodeWithText("Fixture revision failure").assertExists()
            compose.onNodeWithTag("writing-finish").assertDoesNotExist()
            click("writing-retry")
            assertEquals(evaluated.last(), retried.single())
            assertEquals(original, retried.single().originalDraft)
            assertEquals(revised, retried.single().draft)
            assertTrue(retried.single().isRevision)
            compose.onNodeWithText("Bewertung (modellgeschätzt, kein Prüfungsurteil): 83/100 (+18 Pkt.)").assertExists()

            edit(editedAgain)
            compose.onNodeWithText("Fixture revision").assertDoesNotExist()
            compose.onNodeWithTag("writing-finish").assertDoesNotExist()
            click("writing-evaluate")
            click("writing-finish")
            // Finish is deliberately after the asynchronous real Room write.
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("writing_prompt_list").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithTag("writing-finish").assertDoesNotExist()
            val rows = runBlocking { dao.getWritingSubmissionsForPrompt(prompt.id) }
            assertEquals(listOf(null, editedAgain), saved)
            assertEquals(2, rows.size)
            assertEquals(original, rows.single { it.rewrittenText == null }.draftText)
            val revision = rows.single { it.rewrittenText != null }
            assertEquals(original, revision.draftText)
            assertEquals(editedAgain, revision.rewrittenText)
            assertEquals(86, revision.scorePercent)
            assertEquals("Fixture edited", org.json.JSONObject(revision.feedbackJson).getString("feedback"))
        } finally {
            compose.activityRule.scenario.close()
            db.close()
        }
    }

    @Test fun sharedDailyRendererPreservesRevisionWhileTheFirstDraftIsReassessed() {
        val source = C1CurriculumRepository.getInstance(compose.activity.applicationContext).getWritingPrompts().first()
        val prompt = source.copy(id = "fixture-daily-writing", minWords = 3)
        val beat = DailySessionBeat(
            id = "fixture-daily", sectorNumber = 1, beatType = DailyBeatType.ADAPTIVE_PRODUCTION,
            title = prompt.topic, controllerReason = "Fixture", estimatedMinutes = 5,
            targetPillar = C1Pillar.RHETORIK, writingPrompt = prompt
        )
        val draft = "Dieser erste Text bleibt erhalten."
        val rewrite = "Dieser präzisere zweite Text bleibt erhalten."
        val state = mutableStateOf<WritingEvalUiState>(WritingEvalUiState.Idle)
        val requests = mutableListOf<WritingSubmissionRequest>()
        var completions = 0
        compose.setContent { GermanC1Theme {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                renderVisualProductionBeat(
                    beat, AdaptiveProductionEvalUiState.Idle, Color.White, { _, _, _ -> }, {}, { completions++ },
                    writingEvalState = state.value,
                    onEvaluateWriting = { request ->
                        requests.add(request)
                        state.value = if (request.isRevision) WritingEvalUiState.Error(request, "Keine passende Erstbewertung.")
                            else WritingEvalUiState.Success(request, diagnostic(65, "Fixture first"), 1)
                    },
                    onInvalidateWriting = { state.value = WritingEvalUiState.Idle },
                    onSaveWritingSubmission = { _, _, _, _, _ -> true }
                )
            }
        } }
        edit(draft)
        click("writing-evaluate")
        click("writing-enter-revision")
        edit(rewrite)
        click("writing-evaluate")
        compose.onNodeWithText("Keine passende Erstbewertung.").assertExists()
        compose.onNodeWithTag("writing-retry").assertDoesNotExist()
        compose.onNodeWithTag("writing-finish").assertDoesNotExist()
        compose.onNodeWithText("Zurück zu Entwurf").performScrollTo().performClick()
        compose.onNodeWithTag("writing-draft-editor").assertTextContains(draft)
        click("writing-evaluate")
        click("writing-enter-revision")
        compose.onNodeWithTag("writing-draft-editor").assertTextContains(rewrite)
        assertEquals(draft, requests.last().draft)
        assertEquals(0, completions)
    }
}
