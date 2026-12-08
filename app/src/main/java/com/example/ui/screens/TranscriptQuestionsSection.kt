package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.TranscriptQuestion
import com.example.TranscriptQuestionCache
import com.example.TranscriptQuestionGenerator
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.domain.engine.AiReportKind
import com.example.domain.engine.AiReportReason
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.MainViewModel
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.journalMistake
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One orchestrator per process, shared with nothing else here, so the call log and usage report stay in one place. */
private object TranscriptQuestionAi { val orchestrator: AiOrchestrator by lazy { AiOrchestrator() } }

/** Why no questions are on screen. Each maps to one plain German line; none of them offers made-up questions instead. */
internal enum class TranscriptQuestionFailure(val messageDe: String) {
    NO_KEY("Dafür braucht die App einen Gemini-API-Key (Profil > Gemini API). Ohne Key gibt es hier keine Fragen."),
    UNAVAILABLE("Das Modell war nicht erreichbar (offline oder Limit erreicht). Versuch es später noch einmal."),
    NOTHING_USABLE("Das Modell hat keine Fragen geliefert, die sich im Transkript belegen lassen. Versuch es noch einmal."),
    TOO_SHORT("Das Transkript ist zu kurz für sinnvolle Fragen."),
}

/**
 * "Fragen zum Gespräch" (8 Dec 2026): three multiple-choice questions drafted by the model from a publisher transcript, on an
 * explicit tap only. Every question carries "modellgeschätzt"; only questions whose quoted evidence is verbatim in the transcript
 * are shown ([TranscriptQuestionGenerator.parse]). Needs the learner's own Gemini key; without it, offline or on any failure the
 * section shows one message and nothing else. Wrong answers go to the Fehler-Journal like in Hören üben.
 */
@Composable
internal fun TranscriptQuestionsSection(transcriptText: String, seedKey: String, modifier: Modifier = Modifier) {
    val activity = LocalContext.current as? ComponentActivity
    // The slot has no view model parameter; the activity-scoped instance is the one MainActivity uses.
    val vm: MainViewModel? = activity?.let { viewModel(viewModelStoreOwner = it) }
    val scope = rememberCoroutineScope()
    val questions = remember(seedKey) { mutableStateListOf<TranscriptQuestion>() }
    val picks = remember(seedKey) { mutableStateListOf<Int>() }
    var loading by remember(seedKey) { mutableStateOf(false) }
    var failure by remember(seedKey) { mutableStateOf<TranscriptQuestionFailure?>(null) }
    var reportIndex by remember(seedKey) { mutableStateOf(-1) }
    val white = Color.White.copy(alpha = 0.9f)
    val cache = remember { TranscriptQuestionCache(java.io.File(activity?.filesDir ?: java.io.File(System.getProperty("java.io.tmpdir") ?: "."), "transcript_questions")) }
    // Saved questions need no key and no network: a transcript is asked about once, then served from the device.
    LaunchedEffect(seedKey, transcriptText) {
        if (questions.isEmpty()) {
            val saved = withContext(Dispatchers.IO) { cache.load(transcriptText) }
            if (saved != null && questions.isEmpty()) { questions.addAll(saved); picks.clear(); picks.addAll(saved.map { -1 }) }
        }
    }

    Column(modifier.fillMaxWidth().testTag("transcript_questions"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Fragen zum Gespräch", fontSize = 20.sp, color = white, modifier = Modifier.testTag("transcript_questions_title"))
        Text(
            "Vom Modell aus dem Transkript des Anbieters formuliert, modellgeschätzt und nicht von Menschen geprüft. " +
                "Nur auf Tipp, braucht beim ersten Mal Netz und deinen Gemini-Key; danach bleiben die Fragen auf dem Gerät.",
            fontSize = 13.sp, color = white, modifier = Modifier.testTag("transcript_questions_note")
        )
        if (questions.isEmpty()) {
            failure?.let { Text(it.messageDe, fontSize = 14.sp, color = white, modifier = Modifier.testTag("transcript_questions_error")) }
            AppButton(
                text = if (loading) "Fragen werden erstellt …" else if (failure != null) "Nochmal versuchen" else "Fragen zum Gespräch",
                onClick = {
                    if (loading) return@AppButton
                    if (!TranscriptQuestionGenerator.isLongEnough(transcriptText)) { failure = TranscriptQuestionFailure.TOO_SHORT; return@AppButton }
                    loading = true; failure = null
                    scope.launch {
                        val result = try {
                            if (!withContext(Dispatchers.IO) { GeminiApiKeyStore.hasApiKey() }) TranscriptQuestionFailure.NO_KEY to emptyList()
                            else {
                                val raw = TranscriptQuestionAi.orchestrator.run(
                                    AiTask.COMPREHENSION_QUESTIONS,
                                    TranscriptQuestionGenerator.buildPrompt(transcriptText),
                                    promptId = TranscriptQuestionGenerator.PROMPT_ID,
                                    temperature = 0.3,
                                ).text
                                val parsed = TranscriptQuestionGenerator.parse(raw, transcriptText, seed = System.nanoTime())
                                if (parsed.size >= TranscriptQuestionGenerator.MIN_ACCEPTED) { withContext(Dispatchers.IO) { cache.save(transcriptText, parsed) }; null to parsed }
                                else TranscriptQuestionFailure.NOTHING_USABLE to emptyList()
                            }
                        } catch (c: CancellationException) {
                            throw c
                        } catch (_: Exception) {
                            TranscriptQuestionFailure.UNAVAILABLE to emptyList()
                        }
                        failure = result.first
                        if (result.first == null) { questions.clear(); questions.addAll(result.second); picks.clear(); picks.addAll(result.second.map { -1 }) }
                        loading = false
                    }
                },
                enabled = !loading,
                tag = "transcript_questions_start"
            )
            return@Column
        }
        questions.forEachIndexed { qi, q ->
            val picked = picks[qi]
            Text("Frage ${qi + 1} von ${questions.size} · modellgeschätzt", fontSize = 12.sp, color = white, modifier = Modifier.testTag("transcript_question_label_$qi"))
            Text(q.question, fontSize = 17.sp, color = white, modifier = Modifier.testTag("transcript_question_$qi"))
            q.options.forEachIndexed { oi, option ->
                val text = when {
                    picked < 0 -> option
                    oi == q.answerIndex -> "✓ $option"
                    oi == picked -> "✗ $option"
                    else -> option
                }
                AppButton(
                    text = text,
                    onClick = {
                        if (picks[qi] < 0) {
                            picks[qi] = oi
                            if (oi != q.answerIndex) vm?.journalMistake(MistakeCategory.WORD_CHOICE, MistakeSkill.LISTENING, option, q.answer, q.question)
                        }
                    },
                    style = AppButtonStyle.Secondary,
                    enabled = picked < 0,
                    tag = "transcript_question_${qi}_option_$oi"
                )
            }
            if (picked >= 0) {
                Text("Beleg im Transkript: „${q.evidence}“", fontSize = 14.sp, color = white, modifier = Modifier.testTag("transcript_question_evidence_$qi"))
            }
            AppButton(text = "Frage melden", onClick = { reportIndex = qi }, style = AppButtonStyle.Tertiary, tag = "transcript_question_report_$qi")
        }
        val answered = picks.count { it >= 0 }
        if (answered == questions.size) {
            val right = questions.indices.count { picks[it] == questions[it].answerIndex }
            Text("$right von ${questions.size} richtig. Die Fragen sind modellgeschätzt.", fontSize = 15.sp, color = white, modifier = Modifier.testTag("transcript_questions_done"))
        }
    }
    if (reportIndex in questions.indices) {
        AiContentReportDialog(
            onDismiss = { reportIndex = -1 },
            initialKind = AiReportKind.OTHER,
            initialReason = AiReportReason.MISLEADING,
            initialNote = "Fragen zum Gespräch, Frage ${reportIndex + 1} ($seedKey): ${questions[reportIndex].question}"
        )
    }
}
