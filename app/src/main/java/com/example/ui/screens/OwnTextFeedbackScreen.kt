package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.OwnTextAssessment
import com.example.OwnTextFeedback
import com.example.OwnTextFeedbackCache
import com.example.OwnTextMistake
import com.example.WeakSpot
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.errorjournal.MistakeObservation
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.GlassChip
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.SheetLine
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object OwnTextAi { val orchestrator: AiOrchestrator by lazy { AiOrchestrator() } }

internal enum class OwnTextFailure(val messageDe: String) {
    NO_KEY("Ohne Gemini-API-Key gibt es keine KI-Einschätzung. Die Regelprüfung bleibt verfügbar. Den Key findest du unter Profil > Gemini API."),
    UNAVAILABLE("Gemini war nicht erreichbar. Die Regelprüfung bleibt verfügbar."),
    NOTHING_USABLE("Die Antwort ließ sich nicht mit deinem Text belegen. Es wird keine KI-Einschätzung angezeigt."),
}

private data class OwnTextModelResult(val assessment: OwnTextAssessment, val saved: Boolean, val fromDevice: Boolean)
private enum class OwnTextJournalStatus { SAVING, SAVED, EXISTING, FAILED }

/** The local editor, local rules and explicitly confirmed model review share one writing desk. */
@Composable
fun OwnTextFeedbackScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialText: String = "",
    aiCall: (suspend (String) -> String)? = null,
    hasKey: (() -> Boolean)? = null,
    weakSpots: List<WeakSpot>? = null,
    onJournal: (suspend (OwnTextMistake) -> Boolean)? = null,
    cacheDir: File? = null,
) {
    val app = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val compact = LocalDensity.current.fontScale > 1.20f
    val ac = SkillAccent.Schreiben
    val white = Color.White.copy(alpha = .87f)
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)
    var text by rememberSaveable { mutableStateOf(initialText.take(OwnTextFeedback.MAX_CHARS)) }
    var overLimit by rememberSaveable { mutableStateOf(initialText.length > OwnTextFeedback.MAX_CHARS) }
    var reviewed by rememberSaveable { mutableStateOf<String?>(null) }
    var model by remember { mutableStateOf<OwnTextModelResult?>(null) }
    var loadingCache by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<OwnTextFailure?>(null) }
    var confirmSend by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var journalSelection by remember { mutableStateOf<OwnTextMistake?>(null) }
    val journalStates = remember { mutableStateMapOf<OwnTextMistake, OwnTextJournalStatus>() }
    var request by remember { mutableStateOf<Job?>(null) }
    var revision by remember { mutableStateOf(0L) }
    var spots by remember { mutableStateOf(weakSpots ?: emptyList()) }
    val cache = remember(app, cacheDir) { OwnTextFeedbackCache(cacheDir ?: File(app.filesDir, "own_text_feedback")) }
    val draftScroll = rememberScrollState()
    val reviewScroll = rememberScrollState()
    val words = remember(text) { OwnTextFeedback.wordCount(text) }
    val snapshot = reviewed?.takeIf { it == text }
    val metrics = remember(snapshot) { snapshot?.let(OwnTextFeedback::metrics) }

    LaunchedEffect(app, weakSpots) {
        spots = weakSpots ?: withContext(Dispatchers.IO) {
            ErrorJournalStore.load(app.errorJournalDataStore).filter { !it.mastered }
                .map { WeakSpot(it.wrongForm, it.correctForm, it.category) }
        }
    }
    LaunchedEffect(snapshot, cache) {
        if (snapshot != null) {
            loadingCache = true
            try {
                val saved = withContext(Dispatchers.IO) { cache.load(snapshot) }
                if (snapshot == reviewed && text == snapshot && saved != null) model = OwnTextModelResult(saved, saved = true, fromDevice = true)
            } finally {
                loadingCache = false
            }
        }
    }
    fun stopRequest() {
        revision++
        request?.cancel()
        request = null
        checking = false
    }
    fun edit() {
        stopRequest()
        reviewed = null
        model = null
        failure = null
        confirmSend = false
        journalSelection = null
    }
    fun back() {
        if (reviewed != null) edit()
        else if (text.isBlank()) onBack()
        else { focus.clearFocus(); confirmLeave = true }
    }
    fun send(exact: String) {
        if (checking || loadingCache || exact != reviewed || exact != text || !OwnTextFeedback.isLongEnough(exact)) return
        confirmSend = false
        checking = true
        failure = null
        val ticket = ++revision
        request = scope.launch {
            try {
                val key = withContext(Dispatchers.IO) { hasKey?.invoke() ?: GeminiApiKeyStore.hasApiKey() }
                if (ticket != revision || exact != reviewed) return@launch
                if (!key) { failure = OwnTextFailure.NO_KEY; return@launch }
                val prompt = OwnTextFeedback.buildPrompt(exact)
                val raw = aiCall?.invoke(prompt) ?: OwnTextAi.orchestrator.run(AiTask.WRITING_EVALUATION, prompt,
                    promptId = OwnTextFeedback.PROMPT_ID, temperature = .2).text
                if (ticket != revision || exact != reviewed) return@launch
                val parsed = OwnTextFeedback.parse(raw, exact)
                if (parsed == null) { failure = OwnTextFailure.NOTHING_USABLE; return@launch }
                val saved = withContext(Dispatchers.IO) { cache.save(exact, raw) }
                if (ticket == revision && exact == reviewed && text == exact) model = OwnTextModelResult(parsed, saved, fromDevice = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (ticket == revision && exact == reviewed) failure = OwnTextFailure.UNAVAILABLE
            } finally {
                if (ticket == revision) { checking = false; request = null }
            }
        }
    }
    fun saveSuggestion(candidate: OwnTextMistake) {
        val state = journalStates[candidate]
        if (journalSelection != candidate || candidate !in model?.assessment?.mistakes.orEmpty() ||
            state == OwnTextJournalStatus.SAVED || state == OwnTextJournalStatus.EXISTING || state == OwnTextJournalStatus.SAVING) return
        journalSelection = null
        journalStates[candidate] = OwnTextJournalStatus.SAVING
        scope.launch {
            journalStates[candidate] = try {
                val outcome = if (onJournal != null) {
                    if (onJournal(candidate)) ErrorJournalStore.SuggestionReceipt.Saved else ErrorJournalStore.SuggestionReceipt.Unavailable
                } else withContext(Dispatchers.IO) {
                    ErrorJournalStore.saveOwnTextSuggestion(app.errorJournalDataStore, MistakeObservation(candidate.category,
                        MistakeSkill.WRITING, candidate.quote, candidate.correction, "KI-Vorschlag: ${candidate.explanation}", System.currentTimeMillis() / 1000))
                }
                when (outcome) {
                    ErrorJournalStore.SuggestionReceipt.Saved -> OwnTextJournalStatus.SAVED
                    ErrorJournalStore.SuggestionReceipt.AlreadyThere -> OwnTextJournalStatus.EXISTING
                    ErrorJournalStore.SuggestionReceipt.Unavailable -> OwnTextJournalStatus.FAILED
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                OwnTextJournalStatus.FAILED
            }
        }
    }

    BackHandler(onBack = ::back)
    Box(modifier.fillMaxSize().testTag("own_text")) {
        val phase = when {
            snapshot == null -> .36f
            checking -> .69f
            model != null -> .94f
            else -> .60f
        }
        EditorialWritingRoom(phase, ::back, "own_text_back") {
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                Column(Modifier.weight(1f).verticalScroll(if (snapshot == null) draftScroll else reviewScroll),
                    verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Spacer(Modifier.height(8.dp))
                    GlassChip(if (snapshot == null) "Eigenen Text prüfen" else "Regelprüfung · auf diesem Gerät")
                    Text(if (snapshot == null) "Dein Entwurf" else if (model != null) "Deine Rückmeldung" else "Dein Text im Blick",
                        style = daylightSerif(35.sp, lineHeightEm = 1.10f), color = Color.White, modifier = Modifier.testTag("own_text_title"))
                    if (snapshot == null) {
                        Text("Schreib oder füge deinen Text ein. Die Regelprüfung läuft offline und gibt keine Note.",
                            style = body, color = white, modifier = Modifier.testTag("own_text_note"))
                        BasicTextField(value = text, onValueChange = {
                            overLimit = it.length > OwnTextFeedback.MAX_CHARS
                            text = it.take(OwnTextFeedback.MAX_CHARS)
                        },
                            textStyle = body.copy(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp), cursorBrush = SolidColor(ac.glow),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.fillMaxWidth().heightIn(min = if (compact) 148.dp else 238.dp).clip(RoundedCornerShape(20.dp))
                                .background(Immersive.Surface1.copy(alpha = .96f)).padding(16.dp)
                                .semantics { contentDescription = "Dein eigener Text" }.testTag("own_text_input"),
                            decorationBox = { inner -> Box {
                                if (text.isEmpty()) Text("Hier schreiben oder Text einfügen", style = body, color = white, modifier = Modifier.testTag("own_text_placeholder"))
                                inner()
                            } })
                        if (overLimit) Text("Dein Text wurde nach ${OwnTextFeedback.MAX_CHARS} Zeichen gekürzt. Prüfe den Entwurf vor der Rückmeldung.",
                            style = body, color = Color(0xFFFFB4A8), modifier = Modifier.testTag("own_text_length_notice"))
                    }
                    Text(if (words < OwnTextFeedback.MIN_WORDS) "$words Wörter. Die Regelprüfung startet ab ${OwnTextFeedback.MIN_WORDS} Wörtern."
                        else "$words Wörter · ${text.length}/${OwnTextFeedback.MAX_CHARS} Zeichen", style = body,
                        color = white, modifier = Modifier.testTag("own_text_count"))
                    if (snapshot != null && metrics != null) {
                        Text("Was die Regeln sehen", style = daylightSerif(24.sp), color = Color.White, modifier = Modifier.testTag("own_text_rules_title"))
                        (OwnTextFeedback.observations(metrics) + OwnTextFeedback.weakSpotHints(snapshot, spots)).forEachIndexed { i, line ->
                            Text(line, style = body, color = white, modifier = Modifier.testTag("own_text_rule_$i"))
                        }
                        Text("KI-Einschätzung", style = daylightSerif(24.sp), color = Color.White, modifier = Modifier.testTag("own_text_ai_title"))
                        failure?.let { Text(it.messageDe, style = body, color = Color(0xFFFFB4A8), modifier = Modifier.testTag("own_text_error")) }
                        if (checking) Text("Der bestätigte Entwurf wird geprüft. Du kannst zur Regelprüfung zurückkehren.", style = body, color = white)
                        val current = model
                        if (current == null && !checking && failure == null) {
                            Text("Optional: Sende diesen Entwurf nach Bestätigung an Gemini. Ohne KI kannst du direkt weiterschreiben.", style = body, color = white)
                        }
                        if (current != null) {
                            val receipt = when {
                                current.fromDevice -> "Vom Gerät geladen. "
                                !current.saved -> "Nur hier angezeigt, nicht auf dem Gerät gespeichert. "
                                else -> "Auf diesem Gerät gespeichert. "
                            }
                            Text(receipt + "KI-Vorschläge, nicht von Menschen geprüft. Keine Note.", style = body, color = white, modifier = Modifier.testTag("own_text_ai_label"))
                            current.assessment.criteria.forEach { c ->
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Immersive.Surface1).padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    val k = c.criterion.key
                                    Text("${c.criterion.labelDe}: ${c.estimate}", style = body.copy(fontWeight = FontWeight.SemiBold), color = Color.White, modifier = Modifier.testTag("own_text_criterion_$k"))
                                    Text(c.comment, style = body, color = white, modifier = Modifier.testTag("own_text_comment_$k"))
                                    c.quotes.forEachIndexed { i, q -> Text("„$q“", style = body, color = ac.glow, modifier = Modifier.testTag("own_text_quote_${k}_$i")) }
                                }
                            }
                            if (current.assessment.mistakes.isNotEmpty()) Text("Stellen zum Üben", style = daylightSerif(23.sp), color = Color.White, modifier = Modifier.testTag("own_text_mistakes_title"))
                            current.assessment.mistakes.forEachIndexed { i, mistake ->
                                Text("„${mistake.quote}“ → „${mistake.correction}“", style = body, color = Color.White, modifier = Modifier.testTag("own_text_mistake_$i"))
                                Text(mistake.explanation, style = body, color = white)
                                val state = journalStates[mistake]
                                if (state == OwnTextJournalStatus.FAILED) Text("Nicht gespeichert. Versuch es noch einmal.", style = body, color = Color(0xFFFFB4A8), modifier = Modifier.testTag("own_text_journal_error_$i"))
                                if (state == OwnTextJournalStatus.SAVED || state == OwnTextJournalStatus.EXISTING) {
                                    GlassChip(if (state == OwnTextJournalStatus.SAVED) "Im Journal" else "Schon im Journal",
                                        modifier = Modifier.testTag("own_text_journal_receipt_$i"))
                                } else AppButton(if (state == OwnTextJournalStatus.SAVING) "Wird gespeichert …" else "In Journal übernehmen",
                                    { journalSelection = mistake }, style = AppButtonStyle.Secondary,
                                    enabled = state == null || state == OwnTextJournalStatus.FAILED, tag = "own_text_journal_$i")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (snapshot == null) {
                        ImmersiveButton("Regeln prüfen", {
                            if (OwnTextFeedback.isLongEnough(text)) {
                                focus.clearFocus(); reviewed = text; loadingCache = true
                                scope.launch { reviewScroll.scrollTo(0) }
                            }
                        }, "own_text_check", accent = ac, enabled = words >= OwnTextFeedback.MIN_WORDS)
                    } else {
                        if (model == null) {
                            ImmersiveButton(when {
                                loadingCache -> "Suche lokale Rückmeldung …"
                                checking -> "Prüfung abbrechen"
                                failure != null -> "Erneut mit KI prüfen"
                                else -> "Mit KI prüfen"
                            }, { if (checking) stopRequest() else confirmSend = true }, "own_text_ai_start", accent = ac, enabled = !loadingCache)
                        }
                        ImmersiveButton("Text bearbeiten", ::edit, "own_text_edit", accent = ac, primary = model != null)
                    }
                }
            }
        }
        ImmersiveSheet(confirmSend && snapshot != null, "Entwurf an Gemini senden?", { confirmSend = false }, "own_text_send_review") {
            if (snapshot != null) {
                SheetLine("Gemini erhält diesen vollständigen Entwurf. Die Regelprüfung bleibt auch ohne Versand verfügbar.", "own_text_send_disclosure")
                SheetLine(snapshot.trim(), "own_text_send_preview")
                ImmersiveButton("Entwurf senden", { send(snapshot) }, "own_text_send_confirm", accent = ac)
            }
        }
        val candidate = journalSelection
        ImmersiveSheet(candidate != null, "Textstelle ins Journal?", { journalSelection = null }, "own_text_journal_review") {
            if (candidate != null) {
                SheetLine("Gespeichert werden diese Stelle und der KI-Vorschlag, nicht der ganze Entwurf. Sie können in der Sicherung deiner Lerndaten enthalten sein.", "own_text_journal_disclosure")
                SheetLine("„${candidate.quote}“ → „${candidate.correction}“", "own_text_journal_preview")
                ImmersiveButton("Textstelle speichern", { saveSuggestion(candidate) }, "own_text_journal_confirm", accent = ac)
            }
        }
        ImmersiveSheet(confirmLeave, "Entwurf verwerfen?", { confirmLeave = false }, "own_text_leave_review") {
            SheetLine("Der Entwurf ist nicht gespeichert. Du kannst hier weiterschreiben.", "own_text_leave_notice")
            ImmersiveButton("Weiterschreiben", { confirmLeave = false }, "own_text_leave_stay", accent = ac)
            ImmersiveButton("Entwurf verwerfen", { confirmLeave = false; onBack() }, "own_text_leave_discard", accent = ac, primary = false)
        }
    }
}
