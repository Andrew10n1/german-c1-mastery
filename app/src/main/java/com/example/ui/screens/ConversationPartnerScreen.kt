package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ConversationPartner
import com.example.ConversationScenario
import com.example.PartnerBackend
import com.example.PartnerCorrection
import com.example.PartnerFailure
import com.example.PartnerTurn
import com.example.ai.AiOrchestrator
import com.example.ai.AiTask
import com.example.ai.GeminiApiKeyStore
import com.example.coach.CoachMemoryStore
import com.example.coach.CoachPlan
import com.example.coach.CoachPlanner
import com.example.coach.CoachSessionLog
import com.example.data.settings.ErrorJournalStore
import com.example.data.settings.errorJournalDataStore
import com.example.audio.rememberGermanSpeechRecognizerController
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.errorjournal.MistakeSkill
import com.example.ui.MainViewModel
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveTopBar
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
import com.example.ui.journalMistake
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One orchestrator per process for this feature, so its call log and usage report stay in one place. */
private object ConversationPartnerAi { val orchestrator: AiOrchestrator by lazy { AiOrchestrator() } }

private val partnerBody = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp)

/** Production backend: one call through AiOrchestrator, zero provider-level retries (a retry is the learner's explicit tap). */
private val orchestratedBackend = PartnerBackend { prompt ->
    ConversationPartnerAi.orchestrator.run(
        AiTask.COACH_CONVERSATION, prompt,
        promptId = ConversationPartner.PROMPT_ID, temperature = 0.6, maxRetries = 0,
    ).text
}

/**
 * Entry used from the Sprechen area. Wires the learner's Gemini key check, the orchestrated model call and the Fehler-Journal
 * write path; [ConversationPartnerScreen] itself takes these as parameters so the failure states can be tested.
 */
@Composable
fun ConversationPartnerRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val activity = androidx.activity.compose.LocalActivity.current as? ComponentActivity
    val vm: MainViewModel? = activity?.let { viewModel(viewModelStoreOwner = it) }
    val appContext = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    // Memory-aware coach (13 Dec 2026): the plan is built from what the device already stores. Any failure just means no
    // coach card; the partner works as before.
    var coachPlan by remember { mutableStateOf<CoachPlan?>(null) }
    var coachVersion by remember { mutableStateOf(0) }
    LaunchedEffect(coachVersion) {
        coachPlan = try {
            withContext(Dispatchers.IO) {
                val store = appContext.errorJournalDataStore
                CoachPlanner.plan(
                    journal = ErrorJournalStore.load(store),
                    abilities = vm?.let { runCatching { it.diagnosticController.skillAbilities() }.getOrNull() }.orEmpty(),
                    logs = CoachMemoryStore.load(store),
                    profileFields = vm?.contentFields?.value.orEmpty(),
                    nowEpochSec = System.currentTimeMillis() / 1000,
                )
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            null
        }
    }
    ConversationPartnerScreen(
        onBack = onBack,
        backend = orchestratedBackend,
        hasKey = { GeminiApiKeyStore.hasApiKey() },
        onJournal = { category, wrong, correct, context -> vm?.journalMistake(category, MistakeSkill.SPEAKING, wrong, correct, context) },
        modifier = modifier,
        coachPlan = coachPlan,
        onCoachSessionEnd = { log ->
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val store = appContext.errorJournalDataStore
                    CoachMemoryStore.append(store, log)
                    // A focus form used correctly counts toward mastery, like any other correct production.
                    log.focusHits.forEach { ErrorJournalStore.markCorrect(store, it) }
                }
                withContext(Dispatchers.Main) { coachVersion++ }
            }
        },
    )
}

/**
 * "Gesprächspartner (KI)" (8 Dec 2026): pick one of a few fixed situations, write (or dictate) your turn, and the KI answers as
 * the conversation partner. Every KI turn is labelled "KI"; an optional correction of your own sentence is labelled
 * KI-Einschätzung and shows only spans that really occur in your turn. Nothing is saved: the conversation lives in memory
 * until you leave. The end-of-session summary lists repeated errors, which you can send to the Fehler-Journal on tap.
 */
@Composable
fun ConversationPartnerScreen(
    onBack: () -> Unit,
    backend: PartnerBackend,
    hasKey: () -> Boolean,
    onJournal: (MistakeCategory, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
    coachPlan: CoachPlan? = null,
    onCoachSessionEnd: (CoachSessionLog) -> Unit = {},
) {
    val context = LocalContext.current
    val ac = SkillAccent.Sprechen
    val scope = rememberCoroutineScope()
    var scenarioId by rememberSaveable { mutableStateOf<String?>(null) }
    val scenario = scenarioId?.let { ConversationPartner.scenario(it) }
    val turns = remember { mutableStateListOf<PartnerTurn>() }
    val corrections = remember { mutableStateListOf<PartnerCorrection?>() }
    var input by rememberSaveable { mutableStateOf("") }
    var wantCorrection by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<PartnerFailure?>(null) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var coachOn by rememberSaveable { mutableStateOf(true) }
    // The plan used for this conversation is frozen at its start, so a reload after saving cannot change the brief mid-talk.
    var sessionPlan by remember { mutableStateOf<CoachPlan?>(null) }
    val sent = remember { mutableStateListOf<Int>() }
    val scroll = rememberScrollState()

    // Dictation (on-device ASR as in Nachsprechen); the text lands in the input field so it can be corrected before sending.
    var consent by remember { mutableStateOf<Boolean?>(null) }
    var hasPerm by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var armed by remember { mutableStateOf(false) }
    val speech = rememberGermanSpeechRecognizerController()
    LaunchedEffect(Unit) {
        consent = try {
            context.applicationContext.contentDataStore.data.first()[ContentPrefs.VOICE_RECORDING_CONSENT] ?: false
        } catch (error: java.io.IOException) {
            false
        }
    }
    LaunchedEffect(speech.isListening, speech.finalTranscription) {
        val spoken = speech.finalTranscription
        if (armed && !speech.isListening && spoken.isNotBlank()) {
            input = listOf(input, spoken.trim()).filter { it.isNotBlank() }.joinToString(" ").take(ConversationPartner.MAX_LEARNER_CHARS)
            armed = false
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        if (granted) { armed = true; speech.startListening() }
    }
    fun toggleMic() {
        when {
            speech.isListening -> speech.stopListening()
            consent != true -> Unit
            hasPerm -> { armed = true; speech.startListening() }
            else -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun send() {
        val text = ConversationPartner.sanitize(input, ConversationPartner.MAX_LEARNER_CHARS)
        val current = scenario ?: return
        if (busy || text.isBlank()) return
        if (ConversationPartner.learnerTurnCount(turns) >= ConversationPartner.MAX_LEARNER_TURNS) { failure = PartnerFailure.SESSION_FULL; return }
        if (speech.isListening) speech.stopListening()
        failure = null
        busy = true
        scope.launch {
            val history = turns.toList()
            val outcome: Pair<PartnerFailure?, com.example.PartnerReply?> = try {
                if (!withContext(Dispatchers.IO) { hasKey() }) PartnerFailure.NO_KEY to null
                else {
                    val brief = sessionPlan?.let { CoachPlanner.brief(it, current) }
                    val raw = backend.ask(ConversationPartner.buildPrompt(current, history, text, wantCorrection, brief))
                    val parsed = ConversationPartner.parse(raw, text)
                    if (parsed == null) PartnerFailure.BAD_REPLY to null else null to parsed
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                ConversationPartner.classify(e) to null
            }
            val reply = outcome.second
            if (reply == null) {
                failure = outcome.first
            } else {
                turns += PartnerTurn(true, text)
                corrections += reply.correction.takeIf { wantCorrection }
                turns += PartnerTurn(false, reply.reply)
                corrections += null
                input = ""
            }
            busy = false
        }
    }

    ImmersiveBackdrop(ac, modifier, decor = HeroDecor.Dots) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp).testTag("kipartner")) {
            ImmersiveTopBar(
                "Gesprächspartner (KI)", 0, 1,
                { if (speech.isListening) speech.stopListening(); if (scenario != null && !finished) { scenarioId = null; turns.clear(); corrections.clear(); sent.clear(); input = ""; failure = null } else onBack() },
                "kipartner", accent = ac, showProgress = false
            )
            when {
                scenario == null -> ScenarioList(
                    onPick = { scenarioId = it; sessionPlan = coachPlan?.takeIf { coachOn } },
                    onBack = onBack,
                    modifier = Modifier.weight(1f),
                    coachPlan = coachPlan,
                    coachOn = coachOn,
                    onCoachToggle = { coachOn = !coachOn },
                )
                finished -> SummaryView(
                    corrections = corrections.filterNotNull(),
                    sent = sent,
                    onJournal = { index, e ->
                        onJournal(e.category, e.original, e.corrected, "Gesprächspartner (KI): ${scenario.titleDe}")
                        if (index !in sent) sent += index
                    },
                    onAgain = { turns.clear(); corrections.clear(); sent.clear(); input = ""; failure = null; finished = false; scenarioId = null; sessionPlan = null },
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    Column(Modifier.weight(1f).verticalScroll(scroll).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(scenario.titleDe, style = daylightSerif(26.sp), color = Color.White)
                        Text(scenario.taskDe, style = partnerBody, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.testTag("kipartner_task"))
                        Text(
                            "Du schreibst zuerst. Die KI antwortet in der Rolle: ${scenario.partnerRoleDe}.",
                            style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f)
                        )
                        turns.forEachIndexed { i, turn ->
                            if (turn.fromLearner) {
                                Column(Modifier.fillMaxWidth().padding(start = 36.dp).clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(14.dp).testTag("kipartner_turn_$i"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("DU", style = DaylightLabel, color = AccentText)
                                    Text(turn.text, style = partnerBody, color = Color.White)
                                    corrections.getOrNull(i)?.let { CorrectionBlock(it, i) }
                                }
                            } else {
                                Column(Modifier.fillMaxWidth().padding(end = 36.dp).clip(RoundedCornerShape(16.dp)).background(Immersive.Glass).padding(14.dp).testTag("kipartner_turn_$i"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("KI", style = DaylightLabel, color = AccentText, modifier = Modifier.testTag("kipartner_ai_label_$i"))
                                    Text(turn.text, style = partnerBody, color = Color.White)
                                }
                            }
                        }
                        if (busy) Text("Die KI antwortet …", style = partnerBody, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("kipartner_busy"))
                        failure?.let { Text(it.messageDe, style = partnerBody, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("kipartner_error")) }
                        speech.errorMessage?.takeIf { !speech.isListening }?.let {
                            Text(it, style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("kipartner_speech_error"))
                        }
                        if (consent == false) {
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(14.dp).testTag("kipartner_consent_card"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Diktieren ist optional. Dafür nimmt die App über das Mikrofon auf und lässt deine Sprache erkennen, nur mit deiner Zustimmung (widerrufbar in Profil → Datenschutz). Tippen geht ohne.",
                                    style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f)
                                )
                                ImmersiveButton(
                                    "Sprachaufnahme erlauben",
                                    {
                                        consent = true
                                        scope.launch { context.applicationContext.contentDataStore.edit { it[ContentPrefs.VOICE_RECORDING_CONSENT] = true } }
                                    },
                                    "kipartner_consent", primary = false, accent = ac
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (sessionPlan != null) {
                            "Alles, was du sendest, geht an Gemini (dein Key), dazu die Coach-Notizen aus deinem Fehler-Journal. Gespeichert wird nur eine Kurzbilanz auf dem Gerät."
                        } else {
                            "Alles, was du sendest, geht an Gemini (dein Key). Das Gespräch wird nicht gespeichert."
                        },
                        style = partnerBody.copy(fontSize = 12.sp), color = Color.White.copy(alpha = 0.55f), modifier = Modifier.testTag("kipartner_privacy")
                    )
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { wantCorrection = !wantCorrection }.testTag("kipartner_correction_toggle"),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            if (wantCorrection) "Korrektur (KI-Einschätzung): an" else "Korrektur (KI-Einschätzung): aus",
                            style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(14.dp)) {
                        val live = speech.liveTranscription.takeIf { speech.isListening && it.isNotBlank() }
                        if (input.isEmpty() && live == null) Text("Deine Nachricht auf Deutsch …", style = partnerBody, color = Color.White.copy(alpha = 0.4f))
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it.take(ConversationPartner.MAX_LEARNER_CHARS) },
                            textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 22.sp),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("kipartner_input")
                        )
                        live?.let { Text(it, style = partnerBody, color = Color.White.copy(alpha = 0.6f)) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ImmersiveButton(
                            if (speech.isListening) "Stopp" else "Diktieren", { toggleMic() }, "kipartner_mic", Modifier.weight(1f), primary = false, accent = ac,
                            enabled = (consent == true && speech.isAvailable && !busy) || speech.isListening,
                            icon = if (speech.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic
                        )
                        ImmersiveButton("Senden", { send() }, "kipartner_send", Modifier.weight(1f), accent = ac, enabled = !busy && input.isNotBlank())
                    }
                    Spacer(Modifier.height(8.dp))
                    ImmersiveButton(
                        "Beenden und Zusammenfassung",
                        {
                            if (speech.isListening) speech.stopListening()
                            sessionPlan?.let { plan ->
                                onCoachSessionEnd(CoachPlanner.log(plan, scenario, turns.toList(), corrections.toList(), System.currentTimeMillis() / 1000))
                            }
                            finished = true
                        },
                        "kipartner_finish",
                        primary = false, accent = ac, enabled = !busy && ConversationPartner.learnerTurnCount(turns) > 0
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenarioList(
    onPick: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    coachPlan: CoachPlan? = null,
    coachOn: Boolean = true,
    onCoachToggle: () -> Unit = {},
) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Übe ein Gespräch mit einer KI.", style = daylightSerif(28.sp), color = Color.White)
        // 11 Dec 2026: one short, honest line instead of a paragraph; the KI label, key need and "nicht geprüft" stay.
        Text(
            "Wähle eine Situation. Die KI spielt dein Gegenüber, ist in jedem Beitrag mit „KI“ gekennzeichnet und kein Mensch. " +
                "Sie braucht deinen Gemini-Key (Profil > Gemini API); Korrekturen sind eine KI-Einschätzung, nicht geprüft.",
            style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.62f), modifier = Modifier.testTag("kipartner_note")
        )
        Spacer(Modifier.height(6.dp))
        if (coachPlan != null) CoachCard(coachPlan, coachOn, onCoachToggle, onPick)
        ConversationPartner.scenarios.forEach { s -> ScenarioCard(s, onPick) }
        ImmersiveButton("Zurück", onBack, "kipartner_back", primary = false, accent = SkillAccent.Sprechen)
    }
}

@Composable
private fun ScenarioCard(s: ConversationScenario, onPick: (String) -> Unit) {
    // Bare row with a hairline (no box): title, task, a quiet arrow as the affordance.
    Column(Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button) { onPick(s.id) }.testTag("kipartner_scenario_${s.id}")) {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(s.titleDe, style = daylightSerif(22.sp), color = Color.White)
                Text(s.taskDe, style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f))
            }
            Spacer(Modifier.width(12.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = AccentText, modifier = Modifier.size(22.dp))
        }
        androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
    }
}

@Composable
private fun CorrectionBlock(c: PartnerCorrection, index: Int) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp).testTag("kipartner_correction_$index"), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("KORREKTUR · KI-EINSCHÄTZUNG", style = DaylightLabel, color = AccentText)
        Text(c.correctedText, style = partnerBody, color = Color.White.copy(alpha = 0.95f))
        c.changes.forEach { ch ->
            Text("„${ch.original}“ → „${ch.corrected}“ · ${journalCategoryLabel(ch.category)}", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun SummaryView(
    corrections: List<PartnerCorrection>,
    sent: List<Int>,
    onJournal: (Int, com.example.RecurringError) -> Unit,
    onAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = remember(corrections) { ConversationPartner.summarize(corrections) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(top = 14.dp).testTag("kipartner_summary"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Zusammenfassung", style = daylightSerif(28.sp), color = Color.White)
        if (summary.errors.isEmpty()) {
            Text(
                "Die KI hat in diesem Gespräch keine belegbaren Fehler markiert. Das ist keine Garantie, dass alles richtig war.",
                style = partnerBody, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.testTag("kipartner_summary_empty")
            )
        } else {
            Text(
                summary.categoryCounts.joinToString(" · ") { "${journalCategoryLabel(it.first)} ${it.second}×" },
                style = partnerBody, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("kipartner_summary_categories")
            )
            Text("Wiederkehrende Fehler (KI-Einschätzung, nicht geprüft):", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f))
            summary.errors.forEachIndexed { i, e ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(14.dp).testTag("kipartner_error_$i"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("„${e.original}“ → „${e.corrected}“", style = daylightSerif(18.sp), color = Color.White)
                    Text("${journalCategoryLabel(e.category)} · ${e.count}× im Gespräch", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.7f))
                    ImmersiveButton(
                        if (i in sent) "Im Fehler-Journal" else "Ins Fehler-Journal", { if (i !in sent) onJournal(i, e) }, "kipartner_journal_$i",
                        primary = false, accent = SkillAccent.Sprechen, enabled = i !in sent
                    )
                }
            }
        }
        ImmersiveButton("Neues Gespräch", onAgain, "kipartner_again", accent = SkillAccent.Sprechen)
    }
}

/**
 * "Coach erinnert sich (KI)" (13 Dec 2026): what the coach remembers and today's suggestion. Every line comes from stored data
 * (journal, skill estimates, earlier coach sessions); the switch turns the memory off for the next conversation.
 */
@Composable
private fun CoachCard(plan: CoachPlan, coachOn: Boolean, onToggle: () -> Unit, onPick: (String) -> Unit) {
    val suggestion = remember(plan) { CoachPlanner.recommend(ConversationPartner.scenarios, plan) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(16.dp).testTag("kipartner_coach"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("COACH ERINNERT SICH · KI", style = DaylightLabel, color = AccentText, modifier = Modifier.testTag("kipartner_coach_label"))
        if (coachOn) {
            plan.memoryLinesDe.forEachIndexed { i, line ->
                Text(line, style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.testTag("kipartner_coach_line_$i"))
            }
            suggestion?.let { s ->
                val register = CoachPlanner.registerFor(s, plan)
                Text(
                    "Vorschlag: ${s.titleDe} · ${register.labelDe} · ${CoachPlanner.topicOf(s).labelDe}",
                    style = daylightSerif(18.sp), color = Color.White, modifier = Modifier.testTag("kipartner_coach_suggestion")
                )
                ImmersiveButton("Mit Coach starten", { onPick(s.id) }, "kipartner_coach_start", accent = SkillAccent.Sprechen)
            }
        } else {
            Text(
                "Coach-Gedächtnis ist aus. Die KI bekommt nichts aus deinem Fehler-Journal und nichts wird gespeichert.",
                style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f)
            )
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = androidx.compose.ui.semantics.Role.Switch) { onToggle() }.testTag("kipartner_coach_toggle"),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                if (coachOn) "Coach-Gedächtnis: an" else "Coach-Gedächtnis: aus",
                style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}
