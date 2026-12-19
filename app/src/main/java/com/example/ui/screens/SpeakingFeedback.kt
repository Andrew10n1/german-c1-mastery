package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.domain.engine.ListeningTime
import com.example.domain.engine.RetellDelivery
import com.example.domain.engine.SpeakingAttemptStore
import com.example.domain.engine.SpeakingProgress
import com.example.domain.engine.WordAlignment
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.MainViewModel
import com.example.ui.ds.AppButton
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.Immersive
import com.example.ui.journalMistake
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Which exercise a word-level feedback belongs to. */
internal enum class SpeakingFeedbackKind(val tagPrefix: String, val labelDe: String) {
    SHADOWING("hoerbuch_shadowing_feedback", "Satz"),
    RETELL("hoerbuch_retell_feedback", "Nacherzählung")
}

/** Why no KI-Einschätzung is on screen. One plain German line each, never a made-up assessment instead. */
internal enum class SpeakingAiFailure(val messageDe: String) {
    NO_KEY("Dafür braucht die App einen Gemini-API-Key (Profil > Gemini API). Das wortgenaue Feedback oben funktioniert auch ohne."),
    UNAVAILABLE("Das Modell war nicht erreichbar (offline oder Limit erreicht). Versuch es später noch einmal."),
    NOTHING_USABLE("Das Modell hat keine brauchbare Einschätzung geliefert. Versuch es noch einmal.")
}

/** One Fehler-Journal entry planned from a word-level report. */
internal data class SpeakingJournalEntry(val category: MistakeCategory, val wrong: String, val correct: String)

/** Pure parts of the word-level speaking feedback: journal plan and the (labelled, optional) AI prompt. No Android imports. */
internal object SpeakingFeedbackLogic {
    const val PROMPT_ID = "speaking_word_feedback_v1"
    const val MAX_JOURNAL_ENTRIES = 3
    const val MAX_AI_CHARS = 480
    const val NOT_USED = "nicht verwendet"

    /** Only retell keyword omissions can seed a vocabulary practice hint. ASR mismatches are not pronunciation errors. */
    fun journalPlan(kind: SpeakingFeedbackKind, r: WordAlignment.Report): List<SpeakingJournalEntry> = when (kind) {
        SpeakingFeedbackKind.SHADOWING -> emptyList()
        SpeakingFeedbackKind.RETELL -> r.missed.take(MAX_JOURNAL_ENTRIES).map {
            SpeakingJournalEntry(MistakeCategory.WORD_CHOICE, NOT_USED, it)
        }
    }

    /** Prompt for the optional KI-Einschätzung. Text only (target + recognised text + the rule-based result), no audio. */
    fun buildPrompt(kind: SpeakingFeedbackKind, target: String, spoken: String, r: WordAlignment.Report): String {
        val task = when (kind) {
            SpeakingFeedbackKind.SHADOWING -> "Eine Lernende hat einen deutschen Satz nachgesprochen (Niveau C1)."
            SpeakingFeedbackKind.RETELL -> "Eine Lernende hat einen deutschen Hörtext in eigenen Worten nacherzählt (Niveau C1)."
        }
        val targetLabel = if (kind == SpeakingFeedbackKind.SHADOWING) "Vorlage" else "Original"
        return buildString {
            appendLine(task)
            appendLine("$targetLabel: ${target.trim().take(1500)}")
            appendLine("Von der Spracherkennung erkannt: ${spoken.trim().take(1500)}")
            appendLine("Nicht erkannt: ${r.missed.joinToString(", ").ifBlank { "-" }}")
            appendLine("Andere Endung: ${r.formDiffers.joinToString(", ") { "${it.heard}->${it.target}" }.ifBlank { "-" }}")
            appendLine("Unklar: ${r.unclear.joinToString(", ").ifBlank { "-" }}")
            appendLine()
            appendLine("Schreib auf Deutsch höchstens drei kurze Sätze: was war gut, und eine konkrete Übung für das nächste Mal.")
            appendLine("Hinweis: Die Erkennung kann sich irren; behaupte keine Aussprachefehler, die du nicht aus den Angaben ableiten kannst.")
            append("Antworte nur mit dem Text, ohne Markdown und ohne Anrede.")
        }
    }

    /** Cleans a model reply to plain text of at most [MAX_AI_CHARS] characters; null when nothing usable is left. */
    fun cleanReply(raw: String): String? {
        val t = raw.replace(Regex("[*_#`>]+"), "").replace(Regex("\\s+"), " ").trim()
        if (t.length < 15) return null
        if (t.length <= MAX_AI_CHARS) return t
        val cut = t.take(MAX_AI_CHARS)
        val end = cut.lastIndexOfAny(charArrayOf('.', '!', '?'))
        return if (end > 40) cut.take(end + 1) else cut.trimEnd() + " …"
    }
}

/** State of the optional KI-Einschätzung. */
internal sealed interface SpeakingAiState {
    data object Idle : SpeakingAiState
    data object Loading : SpeakingAiState
    data object Stopped : SpeakingAiState
    data class Done(val text: String) : SpeakingAiState
    data class Failed(val failure: SpeakingAiFailure) : SpeakingAiState
}

private object SpeakingFeedbackAi { val orchestrator: AiOrchestrator by lazy { AiOrchestrator() } }

/**
 * Word-level feedback under a Nachsprechen / Nacherzählen result: what was missed, what was heard with another ending, what
 * was spoken but unclear, ONE next step, and (on explicit tap only) a labelled KI-Einschätzung. The word-level part is rule
 * based and needs no key or network. Only the retell hints can go to the Fehler-Journal.
 */
@Composable
internal fun SpeakingFeedbackSection(
    kind: SpeakingFeedbackKind,
    report: WordAlignment.Report,
    nextStepDe: String,
    target: String,
    spoken: String,
    attemptKey: String,
    unclearIsAcoustic: Boolean,
    modifier: Modifier = Modifier,
    /** Retell only: measured delivery, so the attempt can enter "Sprechen im Verlauf". */
    delivery: RetellDelivery.Result? = null
) {
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val activity = androidx.activity.compose.LocalActivity.current as? ComponentActivity
    // Same activity-scoped instance MainActivity uses (as in TranscriptQuestionsSection); null in isolated previews.
    // A recognizer mismatch is not an observed pronunciation mistake. Keep it out of the error journal.
    val vm: MainViewModel? = activity?.takeIf { kind == SpeakingFeedbackKind.RETELL }?.let { viewModel(viewModelStoreOwner = it) }
    var ai by remember(attemptKey) { mutableStateOf<SpeakingAiState>(SpeakingAiState.Idle) }
    var requestId by remember(attemptKey) { mutableStateOf<Int?>(null) }
    var requestSequence by remember(attemptKey) { mutableStateOf(0) }
    LaunchedEffect(attemptKey) {
        SpeakingFeedbackLogic.journalPlan(kind, report).forEach {
            vm?.journalMistake(it.category, MistakeSkill.SPEAKING, it.wrong, it.correct, "${kind.labelDe}: ${target.trim().take(160)}")
        }
    }
    // 9 Dec 2026 (Sprechen im Verlauf): one append-only measured record per attempt; deduplicated by attemptKey.
    LaunchedEffect(attemptKey) {
        withContext(Dispatchers.IO) {
            runCatching {
                val now = System.currentTimeMillis()
                val attempt = when (kind) {
                    SpeakingFeedbackKind.SHADOWING -> SpeakingProgress.fromShadowing(now, attemptKey, report)
                    SpeakingFeedbackKind.RETELL -> delivery?.let { SpeakingProgress.fromRetell(now, attemptKey, report, it, spoken) }
                }
                attempt?.let { SpeakingAttemptStore(ListeningTime.progressDir(appContext.filesDir)).append(it) }
            }
        }
    }
    LaunchedEffect(attemptKey, requestId) {
        val request = requestId ?: return@LaunchedEffect
        val result = try {
            if (!withContext(Dispatchers.IO) { GeminiApiKeyStore.hasApiKey() }) SpeakingAiState.Failed(SpeakingAiFailure.NO_KEY)
            else {
                val raw = SpeakingFeedbackAi.orchestrator.run(
                    AiTask.SPEAKING_EVALUATION,
                    SpeakingFeedbackLogic.buildPrompt(kind, target, spoken, report),
                    promptId = SpeakingFeedbackLogic.PROMPT_ID,
                    temperature = 0.3
                ).text
                SpeakingFeedbackLogic.cleanReply(raw)?.let { SpeakingAiState.Done(it) }
                    ?: SpeakingAiState.Failed(SpeakingAiFailure.NOTHING_USABLE)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            SpeakingAiState.Failed(SpeakingAiFailure.UNAVAILABLE)
        }
        coroutineContext.ensureActive()
        if (requestId == request) {
            ai = result
            requestId = null
        }
    }
    SpeakingFeedbackCard(
        kind = kind, report = report, nextStepDe = nextStepDe, ai = ai, unclearIsAcoustic = unclearIsAcoustic,
        onAiTap = {
            if (requestId == null) {
                requestSequence++
                requestId = requestSequence
                ai = SpeakingAiState.Loading
            }
        },
        onAiStop = { requestId = null; ai = SpeakingAiState.Stopped },
        modifier = modifier
    )
}

private val bodyStyle = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)

/** Stateless card (testable): every line carries a tag under [SpeakingFeedbackKind.tagPrefix]. */
@Composable
internal fun SpeakingFeedbackCard(
    kind: SpeakingFeedbackKind,
    report: WordAlignment.Report,
    nextStepDe: String,
    ai: SpeakingAiState,
    onAiTap: () -> Unit,
    unclearIsAcoustic: Boolean = false,
    modifier: Modifier = Modifier,
    onAiStop: (() -> Unit)? = null,
) {
    val p = kind.tagPrefix
    val white = Color.White
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(16.dp).testTag(p),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("WORT FÜR WORT", style = DaylightLabel, color = AccentText)
        if (report.missed.isEmpty() && report.formDiffers.isEmpty() && report.unclear.isEmpty()) {
            Text(
                if (kind == SpeakingFeedbackKind.SHADOWING) "Alle Wörter erkannt." else "Alle Schlüsselwörter kamen vor.",
                style = bodyStyle, color = white, modifier = Modifier.testTag("${p}_allclear")
            )
        }
        if (report.missed.isNotEmpty()) {
            Text(
                (if (kind == SpeakingFeedbackKind.SHADOWING) "Nicht erkannt: " else "Nicht vorgekommen: ") + report.missed.joinToString(", "),
                style = bodyStyle, color = white, modifier = Modifier.testTag("${p}_missed")
            )
        }
        if (report.formDiffers.isNotEmpty()) {
            Text(
                "Andere Endung: " + report.formDiffers.joinToString(", ") { "„${it.heard}“ statt „${it.target}“" },
                style = bodyStyle, color = white.copy(alpha = 0.9f), modifier = Modifier.testTag("${p}_form")
            )
        }
        if (report.unclear.isNotEmpty()) {
            Text(
                "Gesprochen, aber unklar" + (if (unclearIsAcoustic) " (modellgeschätzt)" else "") + ": " + report.unclear.joinToString(", "),
                style = bodyStyle, color = white.copy(alpha = 0.9f), modifier = Modifier.testTag("${p}_unclear")
            )
        }
        Text("NÄCHSTER SCHRITT", style = DaylightLabel, color = AccentText, modifier = Modifier.padding(top = 4.dp))
        Text(nextStepDe, style = bodyStyle, color = white, modifier = Modifier.testTag("${p}_next"))
        Text(
            "Regelbasiert aus dem, was die Spracherkennung verstanden hat. Sie kann sich irren: Ein „nicht erkannt“ heißt nicht sicher, dass du es falsch gesagt hast.",
            style = bodyStyle.copy(fontSize = 13.sp), color = white.copy(alpha = 0.6f), modifier = Modifier.testTag("${p}_note")
        )
        when (ai) {
            is SpeakingAiState.Done -> {
                Text("KI-EINSCHÄTZUNG · MODELLGESCHÄTZT", style = DaylightLabel, color = AccentText, modifier = Modifier.testTag("${p}_ai_label"))
                Text(ai.text, style = bodyStyle, color = white, modifier = Modifier.testTag("${p}_ai_text"))
            }
            is SpeakingAiState.Failed -> Text(ai.failure.messageDe, style = bodyStyle.copy(fontSize = 14.sp), color = white.copy(alpha = 0.85f),
                modifier = Modifier.testTag("${p}_ai_error").semantics { liveRegion = LiveRegionMode.Polite })
            SpeakingAiState.Stopped -> Text("Warten beendet. Gesendete Daten werden nicht zurückgerufen.", style = bodyStyle,
                color = white.copy(alpha = .85f), modifier = Modifier.testTag("${p}_ai_stopped").semantics { liveRegion = LiveRegionMode.Polite })
            SpeakingAiState.Loading -> Text("Die KI erstellt eine Einschätzung …", style = bodyStyle, color = white.copy(alpha = .85f),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            else -> Unit
        }
        if (ai !is SpeakingAiState.Done) {
            if (kind == SpeakingFeedbackKind.SHADOWING) Text(
                "Nur auf Wunsch: Vorbild und erkannter Text gehen an Gemini. Kein Audio.",
                style = bodyStyle.copy(fontSize = 13.sp), color = white.copy(alpha = 0.75f), modifier = Modifier.testTag("${p}_ai_disclosure")
            )
            if (ai == SpeakingAiState.Loading && onAiStop != null) {
                AppButton("Anfrage stoppen", onClick = onAiStop,
                    style = com.example.ui.ds.AppButtonStyle.Secondary, tag = "${p}_ai_stop")
            } else AppButton(
                text = when (ai) {
                    SpeakingAiState.Loading -> "KI-Einschätzung läuft …"
                    is SpeakingAiState.Failed, SpeakingAiState.Stopped -> "Erneut versuchen"
                    else -> "KI-Einschätzung (optional)"
                },
                onClick = onAiTap, style = com.example.ui.ds.AppButtonStyle.Secondary, enabled = ai != SpeakingAiState.Loading, tag = "${p}_ai_start"
            )
        }
    }
}
