package com.example.ui.screens

import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.OwnTextAssessment
import com.example.OwnTextFeedback
import com.example.OwnTextFeedbackCache
import com.example.OwnTextMistake
import com.example.OwnTextTask
import com.example.WeakSpot
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.MainViewModel
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
import com.example.ui.journalMistake
import com.example.ui.journalReject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object OwnTextAi { val orchestrator: AiOrchestrator by lazy { AiOrchestrator() } }

/** Why no KI-Einschätzung is on screen; the first two lines are the same wording as for "Fragen zum Gespräch". */
internal enum class OwnTextFailure(val messageDe: String) {
    NO_KEY("Dafür braucht die App einen Gemini-API-Key (Profil > Gemini API). Ohne Key gibt es hier keine KI-Einschätzung."),
    UNAVAILABLE("Das Modell war nicht erreichbar (offline oder Limit erreicht). Versuch es später noch einmal."),
    NOTHING_USABLE("Das Modell hat keine Einschätzung geliefert, die sich in deinem Text belegen lässt. Versuch es noch einmal."),
}

/**
 * "Eigenen Text prüfen" (8 Dec 2026): the learner types or pastes their own German text. Offline part: rule-based facts
 * ([OwnTextFeedback.metrics], journal hints). On tap only: "KI-Einschätzung" with per-criterion estimates and quotes that
 * are verified verbatim in the learner's text; results are cached per text on the device. A cited slip reaches the
 * Fehler-Journal only after "In Journal übernehmen". [aiCall], [hasKey], [weakSpots] and [onJournal] let tests replace
 * the network, the key store, the journal read and the journal write.
 *
 * 12 Dec 2026 (writing corrections feeding drills): each slip shows in the record format (his sentence, corrected,
 * natural, why) and a fresh model reply sends every slip straight into the Fehler-Drill; "Stimmt nicht" takes a wrong
 * model correction out again ([onReject]). [task] judges the text against a Schreibaufgabe; [onOpenDrill] opens the drill.
 */
@Composable
fun OwnTextFeedbackScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialText: String = "",
    aiCall: (suspend (String) -> String)? = null,
    hasKey: (() -> Boolean)? = null,
    weakSpots: List<WeakSpot>? = null,
    onJournal: ((OwnTextMistake) -> Unit)? = null,
    cacheDir: java.io.File? = null,
    task: OwnTextTask? = null,
    onReject: ((OwnTextMistake) -> Unit)? = null,
    onOpenDrill: (() -> Unit)? = null,
    title: String = "Eigenen Text prüfen",
) {
    val activity = androidx.activity.compose.LocalActivity.current as? ComponentActivity
    val vm: MainViewModel? = if (onJournal == null) activity?.let { viewModel(viewModelStoreOwner = it) } else null
    val scope = rememberCoroutineScope()
    val ac = SkillAccent.Schreiben
    val white = Color.White.copy(alpha = 0.9f)
    val body = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp, lineHeight = 22.sp)
    var text by rememberSaveable { mutableStateOf(initialText) }
    // Everything derived from the text is dropped as soon as the text changes.
    var checkedText by rememberSaveable { mutableStateOf<String?>(null) }
    var assessment by remember { mutableStateOf<OwnTextAssessment?>(null) }
    var fromDevice by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<OwnTextFailure?>(null) }
    val taken = remember { mutableStateListOf<Int>() }
    val rejected = remember { mutableStateListOf<Int>() }
    val scopeKey = task?.key.orEmpty()
    fun journal(m: OwnTextMistake) {
        if (onJournal != null) onJournal(m)
        else vm?.journalMistake(m.category, MistakeSkill.WRITING, m.quote, m.correction, m.sentence, m.toCorrection())
    }
    var spots by remember { mutableStateOf(weakSpots ?: emptyList()) }
    val cache = remember(cacheDir) {
        OwnTextFeedbackCache(cacheDir ?: java.io.File(activity?.filesDir ?: java.io.File(System.getProperty("java.io.tmpdir") ?: "."), "own_text_feedback"))
    }
    LaunchedEffect(Unit) {
        if (weakSpots == null && activity != null) {
            spots = withContext(Dispatchers.IO) {
                runCatching {
                    ErrorJournalStore.load(activity.applicationContext.errorJournalDataStore)
                        .filter { !it.mastered }.map { WeakSpot(it.wrongForm, it.correctForm, it.category) }
                }.getOrDefault(emptyList())
            }
        }
    }
    val words = OwnTextFeedback.wordCount(text)
    val checked = checkedText == text
    val metrics = remember(checkedText) { checkedText?.let { OwnTextFeedback.metrics(it) } }

    Box(modifier.fillMaxSize().testTag("own_text")) {
        ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp)) {
                ImmersiveTopBar(title, 1, 1, onBack, "own_text", accent = ac, showProgress = false)
                Spacer(Modifier.height(14.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(task?.topicDe ?: "Dein Text, deine Rückmeldung", style = daylightSerif(28.sp), color = Color.White, modifier = Modifier.testTag("own_text_title"))
                    Text(
                        (if (task != null) "${task.formatDe}, ${task.register}. Die Korrektur prüft deinen Text gegen diese Aufgabe. "
                        else "Füge einen deutschen Text ein, den du selbst geschrieben hast, oder schreib hier. ") +
                            "Die Regelprüfung läuft auf dem Gerät. " +
                            "Die KI-Korrektur gibt es nur auf Tipp, mit deinem Gemini-Key; sie korrigiert nur deinen Text und schreibt keinen eigenen. " +
                            "Jeder Fehler kommt in deinen Fehler-Drill.",
                        style = body, color = white, modifier = Modifier.testTag("own_text_note")
                    )
                    BasicTextField(
                        value = text, onValueChange = { text = it.take(OwnTextFeedback.MAX_CHARS) },
                        textStyle = body.copy(color = Color.White, fontSize = 17.sp, lineHeight = 26.sp), cursorBrush = SolidColor(ac.glow),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0B1020).copy(alpha = 0.74f)).padding(18.dp)
                            .semantics { contentDescription = "Dein eigener Text" }.testTag("own_text_input"),
                        decorationBox = { inner ->
                            Box {
                                if (text.isEmpty()) Text("Füge deinen Text ein oder schreibe hier …", style = body.copy(fontSize = 17.sp), color = Color.White.copy(alpha = 0.55f), modifier = Modifier.testTag("own_text_placeholder"))
                                inner()
                            }
                        }
                    )
                    Text(
                        if (words < OwnTextFeedback.MIN_WORDS) "$words Wörter. Ab ${OwnTextFeedback.MIN_WORDS} Wörtern kann ich den Text prüfen."
                        else "$words Wörter, höchstens ${OwnTextFeedback.MAX_CHARS} Zeichen.",
                        style = body.copy(fontSize = 13.sp), color = white, modifier = Modifier.testTag("own_text_count")
                    )
                    AppButton(
                        "Regeln prüfen",
                        {
                            checkedText = text; assessment = null; failure = null; fromDevice = false; taken.clear(); rejected.clear()
                            val snapshot = text
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) { cache.load(snapshot, scopeKey) }
                                if (saved != null && checkedText == snapshot) { assessment = saved; fromDevice = true }
                            }
                        },
                        enabled = OwnTextFeedback.isLongEnough(text), tag = "own_text_check"
                    )
                    if (checked && metrics != null) {
                        Text("Regelprüfung (auf dem Gerät)", style = daylightSerif(20.sp), color = Color.White, modifier = Modifier.testTag("own_text_rules_title"))
                        (OwnTextFeedback.observations(metrics) + OwnTextFeedback.weakSpotHints(text, spots)).forEachIndexed { i, line ->
                            Text("• $line", style = body, color = white, modifier = Modifier.testTag("own_text_rule_$i"))
                        }
                        Text("KI-Einschätzung", style = daylightSerif(20.sp), color = Color.White, modifier = Modifier.testTag("own_text_ai_title"))
                        val current = assessment
                        if (current == null) {
                            failure?.let { Text(it.messageDe, style = body, color = white, modifier = Modifier.testTag("own_text_error")) }
                            AppButton(
                                if (loading) "Einschätzung wird erstellt …" else if (failure != null) "Nochmal versuchen" else "KI-Einschätzung",
                                {
                                    if (loading) return@AppButton
                                    loading = true; failure = null
                                    val snapshot = text
                                    scope.launch {
                                        val result: Pair<OwnTextFailure?, OwnTextAssessment?> = try {
                                            val key = withContext(Dispatchers.IO) { hasKey?.invoke() ?: GeminiApiKeyStore.hasApiKey() }
                                            if (!key) OwnTextFailure.NO_KEY to null
                                            else {
                                                val prompt = OwnTextFeedback.buildPrompt(snapshot, task)
                                                val raw = aiCall?.invoke(prompt) ?: OwnTextAi.orchestrator.run(
                                                    AiTask.WRITING_EVALUATION, prompt, promptId = OwnTextFeedback.PROMPT_ID, temperature = 0.2,
                                                ).text
                                                val parsed = OwnTextFeedback.parse(raw, snapshot)
                                                if (parsed != null) { withContext(Dispatchers.IO) { cache.save(snapshot, raw, scopeKey) }; null to parsed }
                                                else OwnTextFailure.NOTHING_USABLE to null
                                            }
                                        } catch (c: CancellationException) {
                                            throw c
                                        } catch (_: Exception) {
                                            OwnTextFailure.UNAVAILABLE to null
                                        }
                                        loading = false
                                        if (text == snapshot) {
                                            failure = result.first; assessment = result.second; fromDevice = false
                                            // A fresh correction feeds the drill at once; a cached one was fed when it was made.
                                            result.second?.mistakes?.forEachIndexed { mi, m -> if (mi !in taken) { taken.add(mi); journal(m) } }
                                        }
                                    }
                                },
                                enabled = !loading, tag = "own_text_ai_start"
                            )
                        } else {
                            Text(
                                (if (fromDevice) "Auf dem Gerät gespeichert. " else "") + "KI-Einschätzung, modellgeschätzt und nicht von Menschen geprüft. Keine Note.",
                                style = body.copy(fontSize = 13.sp), color = white, modifier = Modifier.testTag("own_text_ai_label")
                            )
                            current.criteria.forEach { c ->
                                val k = c.criterion.key
                                Text("${c.criterion.labelDe}: ${c.estimate} (KI-Einschätzung)", style = body.copy(fontSize = 16.sp), color = Color.White, modifier = Modifier.testTag("own_text_criterion_$k"))
                                Text(c.comment, style = body, color = white, modifier = Modifier.testTag("own_text_comment_$k"))
                                c.quotes.forEachIndexed { qi, q -> Text("„$q“", style = body.copy(fontSize = 14.sp), color = ac.glow, modifier = Modifier.testTag("own_text_quote_${k}_$qi")) }
                            }
                            if (current.mistakes.isNotEmpty()) {
                                Text("Deine Korrekturen", style = daylightSerif(20.sp), color = Color.White, modifier = Modifier.testTag("own_text_mistakes_title"))
                            }
                            current.mistakes.forEachIndexed { mi, m ->
                                val gone = mi in rejected
                                if (gone) {
                                    Text("Korrektur entfernt: „${m.quote}“ bleibt, wie du es geschrieben hast.", style = body, color = white, modifier = Modifier.testTag("own_text_rejected_$mi"))
                                    return@forEachIndexed
                                }
                                WritingCorrectionCard(
                                    CorrectionView(
                                        sentence = m.sentence, wrongSpan = m.quote, correctSentence = m.correctSentence, rightSpan = m.correction,
                                        naturalSentence = m.naturalSentence, whyDe = m.explanation, kind = m.kind, category = m.category, aiMade = true,
                                    ),
                                    tag = "own_text_mistake_$mi",
                                ) {
                                    val done = mi in taken
                                    AppButton(
                                        if (done) "Im Fehler-Drill" else "In den Fehler-Drill",
                                        { if (!done) { taken.add(mi); journal(m) } },
                                        style = AppButtonStyle.Secondary, enabled = !done, tag = "own_text_journal_$mi"
                                    )
                                    AppButton(
                                        "Stimmt nicht, entfernen",
                                        {
                                            rejected.add(mi)
                                            if (mi in taken) {
                                                if (onReject != null) onReject(m) else vm?.journalReject(m.category, m.quote, m.correction)
                                            }
                                        },
                                        style = AppButtonStyle.Tertiary, tag = "own_text_reject_$mi"
                                    )
                                }
                            }
                            if (onOpenDrill != null && taken.any { it !in rejected }) {
                                AppButton("Jetzt im Fehler-Drill üben", onOpenDrill, tag = "own_text_open_drill")
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}
