package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.TranscriptExercise
import com.example.TranscriptExerciseCache
import com.example.TranscriptExerciseGenerator
import com.example.TranscriptExerciseKind
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.audio.PodcastVerification
import com.example.audio.PublishedTranscript
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val exerciseOrchestrator by lazy { AiOrchestrator() }

/** This is attached only from the podcast catalogue detail, never saved/imported sources or Explore. */
internal fun livingPodcastTranscriptExtras(
    verification: PodcastVerification,
    /** The episode's own audio, for the fast-speech dictation; null hides it. */
    audioUrl: String? = null
): (@Composable (PublishedTranscript) -> Unit)? {
    if (verification != PodcastVerification.RSS_STREAM) return null
    return { transcript ->
        val text = remember(transcript) { transcript.text }
        val machine = transcript.provenance == "AI_GENERATED"
        // 12 Dec 2026 (engine wave 2): rule-made exercises from the transcript's own sentences come first, no AI and no
        // key needed; cues are joined so sentences broken across cues are whole again.
        val paragraphs = remember(transcript) { listOf(transcript.cues.joinToString(" ") { it.text.trim() }) }
        key(transcript.sourceUrl, text) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ArticleExercisesSection(
                    paragraphs = paragraphs,
                    seedKey = "transcript:" + transcript.sourceUrl,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    title = "Übungen aus dem Transkript",
                    sourceNote = if (machine) "Sätze aus der automatischen Mitschrift, sie kann Fehler enthalten."
                        else "Originalsätze aus dem veröffentlichten Transkript.",
                    onAnswered = LocalTranscriptExerciseAnswered.current
                )
                // 12 Dec 2026: the episode's fastest lines as dictation with speed control (owner focus: fast speech).
                if (audioUrl != null && audioUrl.startsWith("https://")) {
                    val onMiss = LocalTranscriptDictationMiss.current
                    FastSpeechDiktatSection(audioUrl, transcript.cues, seedKey = "fast:" + transcript.sourceUrl, onMiss = onMiss,
                        publisherEvidence = transcript.provenance == "PUBLISHER_SUPPLIED_UNVERIFIED_TRANSCRIPT",
                        noteDe = if (machine) "Text: automatische Mitschrift, modellgeschätzt. Der Vergleich zählt nicht als Hörergebnis." else null)
                }
                LivingTranscriptExercises(text, machineTranscript = machine)
            }
        }
    }
}

/** Live registry lessons use only the publisher's transcript and never call a model or require a key. */
internal fun liveFeedLearningExtras(
    audioUrl: String,
    onLookup: (String, String) -> Unit,
): @Composable (PublishedTranscript) -> Unit = { transcript ->
    if (transcript.provenance == "PUBLISHER_SUPPLIED_UNVERIFIED_TRANSCRIPT") {
        val paragraphs = remember(transcript) { listOf(transcript.cues.joinToString(" ") { it.text.trim() }) }
        key(transcript.sourceUrl, transcript.text) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ArticleExercisesSection(
                    paragraphs = paragraphs,
                    seedKey = "live-transcript:" + transcript.sourceUrl,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    title = "Übungen aus dieser Folge",
                    sourceNote = "Sätze aus dem Transkript des Anbieters. Das Transkript kann Fehler enthalten.",
                    onAnswered = LocalTranscriptExerciseAnswered.current,
                )
                if (audioUrl.startsWith("https://")) {
                    FastSpeechDiktatSection(audioUrl, transcript.cues, seedKey = "live-fast:" + transcript.sourceUrl,
                        onMiss = LocalTranscriptDictationMiss.current)
                }
                ArticleWordsSection(
                    paragraphs = paragraphs,
                    seedKey = "live-transcript-words:" + transcript.sourceUrl,
                    onLookup = onLookup,
                    modifier = Modifier.testTag("podcast_transcript_words"),
                )
            }
        }
    }
}

/**
 * Host hook for the rule-made transcript exercises (12 Dec 2026): MainActivity journals the answers as listening evidence.
 * A composition local so the podcast screen's call chain does not change; null = answers are only counted per kind.
 */
/** Host hook for fast-speech dictation misses (12 Dec 2026): journalled as listening mistakes. */
internal val LocalTranscriptDictationMiss =
    staticCompositionLocalOf<(String, String) -> Unit> { { _, _ -> } }

internal val LocalTranscriptExerciseAnswered =
    staticCompositionLocalOf<((com.example.domain.engine.ArticleExercise, String, Boolean) -> Unit)?> { null }

private sealed interface ExercisesState {
    data object CheckingCache : ExercisesState
    data object ReadyToRequest : ExercisesState
    data object Loading : ExercisesState
    data class Error(val reason: String) : ExercisesState
    data class Done(val exercises: List<TranscriptExercise>) : ExercisesState
}

@Composable
internal fun LivingTranscriptExercises(
    text: String,
    machineTranscript: Boolean,
    readSaved: (suspend (String) -> List<TranscriptExercise>?)? = null,
    generate: (suspend (String) -> String)? = null,
    hasKey: suspend () -> Boolean = { withContext(Dispatchers.IO) { GeminiApiKeyStore.hasApiKey() } }
) {
    val context = LocalContext.current.applicationContext
    val cache = remember(context) { TranscriptExerciseCache(File(context.filesDir, "living_transcript_exercises")) }
    val scope = rememberCoroutineScope()
    var state by remember(text) { mutableStateOf<ExercisesState>(ExercisesState.CheckingCache) }
    val longEnough = remember(text) { TranscriptExerciseGenerator.isLongEnough(text) }
    LaunchedEffect(text) {
        val saved = if (readSaved != null) readSaved(text) else withContext(Dispatchers.IO) { cache.load(text) }
        state = if (saved == null) ExercisesState.ReadyToRequest else ExercisesState.Done(saved)
    }
    // The podcast host can paint its dark canvas without providing a Material content color.
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.fillMaxWidth().testTag("living_transcript_exercises"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Wortschatz und Sprachregister", style = MaterialTheme.typography.titleMedium)
            Text(
                "Die Übungen sind modellgeschätzt und nicht von Menschen geprüft." +
                    if (machineTranscript) " Das automatisch erzeugte Transkript kann Fehler enthalten." else "",
                style = MaterialTheme.typography.bodySmall
            )
            when (val current = state) {
                ExercisesState.CheckingCache -> Text("Prüfe gespeicherte Übungen …")
                ExercisesState.Loading -> Text("Übungen werden erstellt …")
                is ExercisesState.Done -> current.exercises.forEachIndexed { index, exercise ->
                    ExerciseItem(exercise, index)
                }
                else -> if (!longEnough) {
                    Text("Das Transkript ist zu kurz für diese Übungen.")
                } else {
                    Text("Beim Tippen sendet die App einen Transkriptausschnitt an Google Gemini. Dazu braucht sie Internet und deinen Gemini-Key. Je nach Tarif können Kosten entstehen. Gespeicherte Übungen bleiben auf dem Gerät verfügbar.", style = MaterialTheme.typography.bodySmall)
                    if (current is ExercisesState.Error) Text(current.reason, modifier = Modifier.testTag("living_exercise_error"))
                    AppButton(
                        text = if (current is ExercisesState.Error) "Nochmal versuchen" else "KI-Übungen erstellen",
                        tag = "living_exercise_generate",
                        onClick = {
                            if (state == ExercisesState.Loading || state is ExercisesState.Done) return@AppButton
                            state = ExercisesState.Loading
                            scope.launch {
                                state = try {
                                    if (!hasKey()) {
                                        ExercisesState.Error("Kein Gemini-Key hinterlegt. Du findest die Einstellung unter Profil > Gemini API.")
                                    } else {
                                        val prompt = TranscriptExerciseGenerator.buildPrompt(text)
                                        val raw = generate?.invoke(prompt) ?: exerciseOrchestrator.run(
                                            AiTask.COMPREHENSION_QUESTIONS, prompt,
                                            promptId = TranscriptExerciseGenerator.PROMPT_ID,
                                            temperature = 0.3, maxRetries = 0
                                        ).text
                                        val parsed = withContext(Dispatchers.Default) {
                                            TranscriptExerciseGenerator.parse(raw, text, seed = System.nanoTime())
                                        }
                                        if (parsed.size < TranscriptExerciseGenerator.MIN_ACCEPTED_TOTAL) {
                                            ExercisesState.Error("Gemini hat zu wenige Übungen mit Belegen im Transkript geliefert.")
                                        } else {
                                            withContext(Dispatchers.IO) { cache.save(text, parsed) }
                                            ExercisesState.Done(parsed)
                                        }
                                    }
                                } catch (c: CancellationException) {
                                    throw c
                                } catch (_: Exception) {
                                    ExercisesState.Error("Gemini ist gerade nicht erreichbar. Versuch es später noch einmal.")
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseItem(exercise: TranscriptExercise, index: Int) {
    var chosen by remember(exercise) { mutableStateOf<Int?>(null) }
    val label = if (exercise.kind == TranscriptExerciseKind.REGISTER) "Sprachregister" else "Wortschatz"
    Text("$label · modellgeschätzt", style = MaterialTheme.typography.labelMedium)
    Text(exercise.question, modifier = Modifier.testTag("living_exercise_question_$index"))
    if (exercise.kind == TranscriptExerciseKind.REGISTER) {
        Text("Ausschnitt: „${exercise.evidence}“", style = MaterialTheme.typography.bodySmall)
    }
    exercise.options.forEachIndexed { option, text ->
        AppButton(
            text = text,
            style = AppButtonStyle.Secondary,
            enabled = chosen == null,
            onClick = { chosen = option },
            tag = "living_exercise_${index}_option_$option"
        )
    }
    chosen?.let { pick ->
        val result = if (pick == exercise.answerIndex) "Richtig." else "Die Modellantwort lautet: ${exercise.answer}."
        Text("$result Beleg im Transkript: „${exercise.evidence}“", modifier = Modifier.testTag("living_exercise_result_$index"))
    }
}
