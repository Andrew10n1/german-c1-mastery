package com.example.ui.screens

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ClipQuestion
import com.example.ClipQuestionCache
import com.example.ClipQuestionGenerator
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.audio.PodcastClipCutter
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private object ClipQuestionAi { val orchestrator: AiOrchestrator by lazy { AiOrchestrator() } }

/** Why a clip shows no questions. Each is one plain German line; none offers made-up questions instead. */
internal enum class ClipQuestionFailure(val messageDe: String) {
    NO_KEY("Dafür braucht die App einen Gemini-API-Key (Profil > Gemini API). Ohne Key gibt es hier keine Fragen."),
    UNAVAILABLE("Das Modell war nicht erreichbar (offline oder Limit erreicht). Versuch es später noch einmal."),
    NOTHING_USABLE("Das Modell hat keine Fragen geliefert, die sich im Text des Clips belegen lassen."),
}

/**
 * "Fragen zum Clip" (14 Dec 2026), shown only behind Feature.CLIP_QUESTIONS and only after the clip was heard. Questions come
 * only from this clip's own transcript, on an explicit tap, through the app's existing Gemini path (the learner's own key;
 * with no key, offline or on any failure nothing is shown but one message). Every question is labelled KI-Entwurf
 * (modellgeschätzt); after answering, the supporting transcript span is shown. A clip with too little text offers nothing.
 *
 * Test seams: [generate] replaces the model call, [hasKey] the key check, [cacheDir] the storage.
 */
@Composable
internal fun ClipQuestionsBlock(
    audioUrl: String,
    clip: PodcastClipCutter.Clip,
    modifier: Modifier = Modifier,
    generate: (suspend (String) -> String)? = null,
    hasKey: suspend () -> Boolean = { withContext(Dispatchers.IO) { GeminiApiKeyStore.hasApiKey() } },
    cacheDir: File? = null
) {
    if (!ClipQuestionGenerator.isUsable(clip.text)) return // no usable transcript for this clip: skipped, no fallback
    val context = LocalContext.current.applicationContext
    val cache = remember(context, cacheDir) { ClipQuestionCache(cacheDir ?: File(context.filesDir, "clip_questions")) }
    val key = remember(audioUrl, clip.startMs, clip.endMs, clip.text) { ClipQuestionGenerator.cacheKey(audioUrl, clip.startMs, clip.endMs, clip.text) }
    val scope = rememberCoroutineScope()
    val questions = remember(key) { mutableStateListOf<ClipQuestion>() }
    val picks = remember(key) { mutableStateListOf<Int>() }
    var loading by remember(key) { mutableStateOf(false) }
    var failure by remember(key) { mutableStateOf<ClipQuestionFailure?>(null) }
    val i = clip.index
    LaunchedEffect(key) {
        val saved = withContext(Dispatchers.IO) { cache.load(key) }
        if (saved != null && questions.isEmpty()) { questions.addAll(saved); picks.addAll(saved.map { -1 }) }
    }
    Column(modifier.fillMaxWidth().testTag("clip_questions_$i"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (questions.isEmpty()) {
            ClipQText(
                "$LABEL_NOTE Nur auf Tipp, braucht beim ersten Mal Netz und deinen Gemini-Key; danach bleiben die Fragen auf dem Gerät.",
                12.sp, SbeColors.TextSecondary, "clip_questions_${i}_note"
            )
            failure?.let { ClipQText(it.messageDe, 13.sp, SbeColors.TextPrimary, "clip_questions_${i}_error") }
            AppButton(
                text = if (loading) "Fragen werden erstellt …" else if (failure != null) "Nochmal versuchen" else "Fragen zum Clip",
                onClick = {
                    if (loading) return@AppButton
                    loading = true; failure = null
                    scope.launch {
                        var parsed: List<ClipQuestion> = emptyList()
                        val fail: ClipQuestionFailure? = try {
                            if (!hasKey()) ClipQuestionFailure.NO_KEY
                            else {
                                val prompt = ClipQuestionGenerator.buildPrompt(clip.text)
                                val raw = generate?.invoke(prompt) ?: ClipQuestionAi.orchestrator.run(
                                    AiTask.COMPREHENSION_QUESTIONS, prompt,
                                    promptId = ClipQuestionGenerator.PROMPT_ID, temperature = 0.3, maxRetries = 0
                                ).text
                                parsed = withContext(Dispatchers.Default) {
                                    ClipQuestionGenerator.parse(raw, clip.text, clip.startMs, clip.endMs, seed = System.nanoTime())
                                }
                                if (parsed.size >= ClipQuestionGenerator.MIN_ACCEPTED) null else ClipQuestionFailure.NOTHING_USABLE
                            }
                        } catch (c: CancellationException) {
                            throw c
                        } catch (_: Exception) {
                            ClipQuestionFailure.UNAVAILABLE
                        }
                        failure = fail
                        if (fail == null) {
                            withContext(Dispatchers.IO) { cache.save(key, parsed) }
                            questions.clear(); questions.addAll(parsed); picks.clear(); picks.addAll(parsed.map { -1 })
                        }
                        loading = false
                    }
                },
                enabled = !loading,
                style = AppButtonStyle.Tertiary,
                tag = "clip_questions_${i}_start"
            )
            return@Column
        }
        questions.forEachIndexed { qi, q ->
            val picked = picks[qi]
            ClipQText("Frage ${qi + 1} von ${questions.size} · ${ClipQuestionGenerator.LABEL_DE}", 12.sp, SbeColors.TextSecondary, "clip_question_${i}_${qi}_label")
            ClipQText(q.question, 15.sp, SbeColors.TextPrimary, "clip_question_${i}_$qi")
            q.options.forEachIndexed { oi, option ->
                val text = when {
                    picked < 0 -> option
                    oi == q.answerIndex -> "✓ $option"
                    oi == picked -> "✗ $option"
                    else -> option
                }
                AppButton(
                    text = text,
                    onClick = { if (picks[qi] < 0) picks[qi] = oi },
                    style = AppButtonStyle.Secondary,
                    enabled = picked < 0,
                    tag = "clip_question_${i}_${qi}_option_$oi"
                )
            }
            if (picked >= 0) {
                ClipQText(
                    "Beleg im Transkript des Clips: „${q.evidence}“ (automatische Mitschrift, kann Fehler enthalten)",
                    13.sp, SbeColors.TextPrimary, "clip_question_${i}_${qi}_evidence"
                )
            }
        }
    }
}

private const val LABEL_NOTE = "Fragen zu diesem Clip sind KI-Entwurf (modellgeschätzt), nicht von Menschen geprüft, und entstehen nur aus dem Transkript des Clips."

@Composable
private fun ClipQText(text: String, size: androidx.compose.ui.unit.TextUnit, color: androidx.compose.ui.graphics.Color, tag: String) {
    Text(
        text,
        style = DaylightLabel.copy(fontSize = size, lineHeight = (size.value * 1.4f).sp, letterSpacing = 0.sp),
        color = color,
        modifier = Modifier.testTag(tag)
    )
}
