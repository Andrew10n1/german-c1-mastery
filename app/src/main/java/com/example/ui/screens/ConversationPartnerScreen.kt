package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ConversationPartner
import com.example.ConversationScenario
import com.example.PartnerBackend
import com.example.PartnerCorrection
import com.example.PartnerFailure
import com.example.PartnerTurn
import com.example.PartnerSessionResult
import com.example.ScenarioGroup
import com.example.audio.DialogueTtsController
import com.example.domain.engine.SpeechRhythm
import com.example.domain.engine.SpokenForms
import com.example.domain.engine.WordAlignment
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.ImmersiveSheet
import com.example.ui.ds.SheetLine
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.daylightSerif
import com.example.ui.journalMistake
import com.example.ui.recordPartnerSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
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
    // The KI's replies are read aloud by the device's own speech synthesis (free, on-device), so the practice is spoken.
    val context = LocalContext.current
    val tts = remember { DialogueTtsController(context) }
    DisposableEffect(Unit) { onDispose { tts.release() } }
    val appContext = context.applicationContext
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
        speakReply = { tts.speak(it) },
        stopSpeaking = { tts.stop() },
        onSessionEnd = { result -> vm?.recordPartnerSession(result) },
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
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationPartnerScreen(
    onBack: () -> Unit,
    backend: PartnerBackend,
    hasKey: () -> Boolean,
    onJournal: (MistakeCategory, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
    coachPlan: CoachPlan? = null,
    onCoachSessionEnd: (CoachSessionLog) -> Unit = {},
    /** Reads a KI reply aloud (device speech synthesis); null hides the read-aloud switch. */
    speakReply: ((String) -> Unit)? = null,
    stopSpeaking: () -> Unit = {},
    /** Called once when the learner ends a conversation: feeds the SPEAKING estimate. */
    onSessionEnd: (PartnerSessionResult) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val ac = SkillAccent.Sprechen
    val scope = rememberCoroutineScope()
    var scenarioId by remember { mutableStateOf<String?>(null) }
    val scenario = scenarioId?.let { ConversationPartner.scenario(it) }
    val turns = remember { mutableStateListOf<PartnerTurn>() }
    val corrections = remember { mutableStateListOf<PartnerCorrection?>() }
    var input by remember { mutableStateOf("") }
    var wantCorrection by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<PartnerFailure?>(null) }
    var finished by remember { mutableStateOf(false) }
    var coachOn by rememberSaveable { mutableStateOf(true) }
    // The plan used for this conversation is frozen at its start, so a reload after saving cannot change the brief mid-talk.
    var sessionPlan by remember { mutableStateOf<CoachPlan?>(null) }
    val sent = remember { mutableStateListOf<Int>() }
    // Parallel to turns: whether the KI was asked to check that learner turn (KI turns: false).
    val checked = remember { mutableStateListOf<Boolean>() }
    // Measured delivery of spoken learner turns, by turn index ("gesprochen · 2,8 s · 1 Pause").
    val spokenLines = remember { mutableStateMapOf<Int, String>() }
    var pendingSpoken by remember { mutableStateOf<String?>(null) }
    var readAloud by rememberSaveable { mutableStateOf(true) }
    var reported by remember { mutableStateOf(false) }
    var pendingTurn by remember { mutableStateOf<Job?>(null) }
    var requestStopped by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmSummary by remember { mutableStateOf(false) }
    val sentNatural = remember { mutableStateListOf<Int>() }
    val scenarioScroll = rememberScrollState()
    val compact = LocalDensity.current.fontScale > 1.2f

    // The device's speech recognizer puts text in the field for review before any Gemini send.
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
    LaunchedEffect(speech.isListening, speech.awaitingResult, speech.finalTranscription, speech.errorMessage) {
        if (!armed || speech.isListening || speech.awaitingResult) return@LaunchedEffect
        val spoken = speech.finalTranscription
        armed = false
        if (spoken.isNotBlank()) {
            input = listOf(input, spoken.trim()).filter { it.isNotBlank() }.joinToString(" ").take(ConversationPartner.MAX_LEARNER_CHARS)
            pendingSpoken = spokenDeliveryLine(spoken, speech.lastLoudnessTrace)
        }
    }
    // A permission request can return after leaving a scenario. Only start if it still belongs to this visit.
    var micRequestScenario by remember { mutableStateOf<String?>(null) }
    var permissionDenied by remember { mutableStateOf(false) }
    fun startMic() {
        stopSpeaking()
        armed = true
        speech.startListening()
        if (!speech.isListening) armed = false
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        val requestedFor = micRequestScenario
        micRequestScenario = null
        if (requestedFor != null && requestedFor == scenarioId && !finished && !busy && consent == true) {
            permissionDenied = !granted
            if (granted) startMic()
        }
    }
    fun toggleMic() {
        when {
            speech.isListening -> speech.stopListening()
            consent != true || busy || armed -> Unit
            hasPerm -> startMic()
            else -> { micRequestScenario = scenarioId; micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }
    fun cancelVoice() {
        if (armed || speech.isListening || speech.awaitingResult) speech.release()
        armed = false
        stopSpeaking()
    }
    fun cancelPendingTurn(): Boolean {
        val job = pendingTurn ?: return false
        pendingTurn = null
        busy = false
        job.cancel()
        return true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        cancelVoice()
        if (cancelPendingTurn()) requestStopped = true
    }

    fun resetConversation() {
        cancelPendingTurn()
        confirmLeave = false
        confirmSummary = false
        requestStopped = false
        micRequestScenario = null
        permissionDenied = false
        cancelVoice()
        busy = false
        turns.clear(); corrections.clear(); checked.clear(); spokenLines.clear(); sent.clear(); sentNatural.clear()
        input = ""; failure = null; pendingSpoken = null; reported = false; finished = false; sessionPlan = null
    }
    val goBack = {
        when {
            confirmLeave -> confirmLeave = false
            confirmSummary -> confirmSummary = false
            scenario == null -> onBack()
            !finished && (busy || armed || input.isNotBlank() || turns.isNotEmpty()) -> {
                micRequestScenario = null
                cancelVoice()
                confirmLeave = true
            }
            else -> {
                resetConversation()
                scenarioId = null
            }
        }
    }
    BackHandler(enabled = scenario != null, onBack = goBack)

    fun send() {
        val text = ConversationPartner.sanitize(input, ConversationPartner.MAX_LEARNER_CHARS)
        val current = scenario ?: return
        if (busy || armed || speech.isListening || text.isBlank()) return
        if (ConversationPartner.learnerTurnCount(turns) >= ConversationPartner.MAX_LEARNER_TURNS) { failure = PartnerFailure.SESSION_FULL; return }
        val checkTurn = wantCorrection
        val history = turns.toList()
        val brief = sessionPlan?.let { CoachPlanner.brief(it, current) }
        val delivery = pendingSpoken
        failure = null
        requestStopped = false
        busy = true
        pendingTurn = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val outcome: Pair<PartnerFailure?, com.example.PartnerReply?> = try {
                    if (!withContext(Dispatchers.IO) { hasKey() }) PartnerFailure.NO_KEY to null
                    else {
                        val raw = backend.ask(ConversationPartner.buildPrompt(current, history, text, checkTurn, brief))
                        val parsed = ConversationPartner.parse(raw, text)
                        if (parsed == null) PartnerFailure.BAD_REPLY to null else null to parsed
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (e: Exception) {
                    ConversationPartner.classify(e) to null
                }
                // A backend can return after cancellation. It must not write into the next conversation.
                ensureActive()
                val reply = outcome.second
                if (reply == null) {
                    failure = outcome.first
                } else {
                    delivery?.let { spokenLines[turns.size] = it }
                    turns += PartnerTurn(true, text)
                    corrections += reply.correction.takeIf { checkTurn }
                    checked += checkTurn
                    turns += PartnerTurn(false, reply.reply)
                    corrections += null
                    checked += false
                    input = ""
                    pendingSpoken = null
                    if (readAloud && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) speakReply?.invoke(reply.reply)
                }
            } finally {
                if (pendingTurn === coroutineContext[Job]) {
                    pendingTurn = null
                    busy = false
                }
            }
        }
        pendingTurn?.start()
    }

    fun finishConversation() {
        val current = scenario ?: return
        confirmSummary = false
        if (finished || busy || armed) return
        cancelVoice()
        sessionPlan?.let { plan ->
            onCoachSessionEnd(CoachPlanner.log(plan, current, turns.toList(), corrections.toList(), System.currentTimeMillis() / 1000))
        }
        finished = true
    }

    // Ending a conversation (once): every validated KI correction and natural version goes to the Fehler-Journal with the
    // learner's sentence, and the session result feeds the SPEAKING estimate.
    LaunchedEffect(finished) {
        val current = scenario ?: return@LaunchedEffect
        if (!finished || reported) return@LaunchedEffect
        reported = true
        val learnerChecks = turns.indices.filter { turns[it].fromLearner }.map { checked.getOrElse(it) { false } to corrections.getOrNull(it) }
        val result = ConversationPartner.sessionResult(current.id, learnerChecks)
        val summary = ConversationPartner.summarize(result.corrections)
        summary.errors.forEachIndexed { i, e ->
            val source = result.corrections.firstOrNull { c -> c.changes.any { it.original == e.original && it.corrected == e.corrected } }
            onJournal(e.category, e.original, e.corrected, partnerJournalContext(current.titleDe, source))
            if (i !in sent) sent += i
        }
        summary.natural.forEachIndexed { i, n ->
            onJournal(
                MistakeCategory.WORD_CHOICE, n.learnerText.take(200), n.natural.take(200),
                "Gesprächspartner (KI-Einschätzung): ${current.titleDe} · natürlicher gesagt" + (n.whyDe?.let { " · Warum: $it" } ?: "")
            )
            if (i !in sentNatural) sentNatural += i
        }
        onSessionEnd(result)
    }

    FocusVoiceRoomArtwork(when { finished -> .91f; armed -> .8f; busy -> .73f; scenario != null -> .52f; else -> .24f })
    SpeakingRehearsalFrame("kipartner_back", goBack, showPhoto = true) {
        Column(Modifier.fillMaxSize().then(modifier).padding(horizontal = 20.dp).testTag("kipartner")) {
            when {
                scenario == null -> ScenarioList(
                    onPick = { scenarioId = it; sessionPlan = coachPlan?.takeIf { coachOn } },
                    modifier = Modifier.weight(1f),
                    scroll = scenarioScroll,
                    artworkInset = if (compact) 52.dp else 78.dp,
                    coachPlan = coachPlan,
                    coachOn = coachOn,
                    onCoachToggle = { coachOn = !coachOn },
                )
                finished -> SummaryView(
                    corrections = corrections.filterNotNull(),
                    estimatesRequested = checked.any { it },
                    sent = sent,
                    sentNatural = sentNatural,
                    onJournal = { index, e ->
                        onJournal(e.category, e.original, e.corrected, "Gesprächspartner (KI): ${scenario.titleDe}")
                        if (index !in sent) sent += index
                    },
                    onAgain = goBack,
                    modifier = Modifier.weight(1f)
                )
                else -> {
                    val scroll = rememberScrollState()
                    val latestReply = remember { BringIntoViewRequester() }
                    val hasReply = turns.lastOrNull()?.fromLearner == false
                    Column(Modifier.fillMaxSize().verticalScroll(scroll)
                        .padding(top = if (compact) 52.dp else 78.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("GESPRÄCHSPARTNER · KI", style = DaylightLabel, color = AccentText, modifier = Modifier.testTag("kipartner_step"))
                        Text(scenario.titleDe, style = daylightSerif(32.sp).copy(lineHeight = 38.sp), color = Color.White,
                            modifier = Modifier.semantics { heading() })
                        Text(scenario.taskDe, style = partnerBody, color = Color.White.copy(alpha = 0.87f), modifier = Modifier.testTag("kipartner_task"))
                        Text("Dein Gegenüber: ${scenario.partnerRoleDe}. Du fängst an." +
                            if (scenario.casual) " Hier gilt: du und echtes Alltagsdeutsch." else "",
                            style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.74f))
                        VoiceRoomPhotoCredit()
                        turns.forEachIndexed { i, turn ->
                            if (turn.fromLearner) {
                                Column(Modifier.fillMaxWidth().padding(start = 36.dp).clip(RoundedCornerShape(16.dp)).background(Immersive.Surface1).padding(14.dp).testTag("kipartner_turn_$i"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("DU", style = DaylightLabel, color = AccentText)
                                    Text(turn.text, style = partnerBody, color = Color.White)
                                    spokenLines[i]?.let { Text(it, style = partnerBody.copy(fontSize = 12.sp), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("kipartner_spoken_$i")) }
                                    corrections.getOrNull(i)?.let { CorrectionBlock(it, i, scenario.casual) }
                                }
                            } else {
                                val bubble = Modifier.fillMaxWidth().padding(end = 36.dp).clip(RoundedCornerShape(16.dp))
                                    .background(Immersive.Glass).padding(14.dp).testTag("kipartner_turn_$i")
                                Column(if (i == turns.lastIndex) bubble.bringIntoViewRequester(latestReply) else bubble,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("KI", style = DaylightLabel, color = AccentText, modifier = Modifier.testTag("kipartner_ai_label_$i"))
                                    Text(turn.text, style = partnerBody, color = Color.White)
                                }
                            }
                        }
                        if (consent == false) {
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(14.dp).testTag("kipartner_consent_card"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Diktieren nutzt mit deiner Zustimmung Mikrofon und Spracherkennung. Tippen geht ohne. Widerruf: Profil → Datenschutz.",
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

                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (sessionPlan != null) {
                                "Senden überträgt deine Nachricht und bisherigen Gesprächsbeiträge an Gemini (dein Key), dazu den Coach-Hinweis aus dem Fehler-Journal. Beim Beenden speichert die App eine Coach-Kurzbilanz und belegte KI-Hinweise auf dem Gerät."
                            } else {
                                "Senden überträgt deine Nachricht und bisherige Gesprächsbeiträge an Gemini (dein Key). Die App speichert keinen kompletten Chat. Beim Beenden können belegte KI-Hinweise ins Fehler-Journal einfließen."
                            },
                            style = partnerBody.copy(fontSize = 12.sp), color = Color.White.copy(alpha = 0.55f), modifier = Modifier.testTag("kipartner_privacy")
                        )
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(wantCorrection, role = Role.Switch) { wantCorrection = it }.testTag("kipartner_correction_toggle"),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text(
                                if (wantCorrection) "Korrektur und natürlichere Version (KI-Einschätzung): an" else "Korrektur und natürlichere Version (KI-Einschätzung): aus",
                                style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        if (speakReply != null) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(readAloud, role = Role.Switch) { readAloud = it; if (!it) stopSpeaking() }.testTag("kipartner_read_aloud_toggle"),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Text(
                                    if (readAloud) "KI-Antworten vorlesen (Sprachsynthese des Geräts): an" else "KI-Antworten vorlesen (Sprachsynthese des Geräts): aus",
                                    style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (permissionDenied) Text("Die Mikrofon-Berechtigung fehlt. Du kannst weiter tippen.", style = partnerBody,
                            color = Color.White.copy(alpha = .83f), modifier = Modifier.testTag("kipartner_mic_denied"))
                        speech.errorMessage?.takeIf { !speech.isListening }?.let {
                            Text(it, style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("kipartner_speech_error"))
                        }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(14.dp)) {
                            val live = speech.liveTranscription.takeIf { speech.isListening && it.isNotBlank() }
                            BasicTextField(
                                value = input,
                                readOnly = busy || armed,
                                onValueChange = {
                                    input = it.take(ConversationPartner.MAX_LEARNER_CHARS)
                                    pendingSpoken = null
                                    failure = null
                                    requestStopped = false
                                },
                                textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 22.sp),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("kipartner_input").semantics { contentDescription = "Deine Nachricht" },
                                decorationBox = { field ->
                                    Box {
                                        if (input.isEmpty()) Text("Deine Nachricht auf Deutsch …", style = partnerBody,
                                            color = Color.White.copy(alpha = 0.65f))
                                        field()
                                    }
                                },
                            )
                            live?.let { Text(it, style = partnerBody, color = Color.White.copy(alpha = 0.75f)) }
                        }
                        Spacer(Modifier.height(8.dp))
                        val sessionFull = ConversationPartner.learnerTurnCount(turns) >= ConversationPartner.MAX_LEARNER_TURNS
                        val micEnabled = (consent == true && speech.isAvailable && !busy && !armed && !sessionFull) || speech.isListening
                        val sendEnabled = !busy && !armed && !sessionFull && input.isNotBlank()
                        ComposerControls(largeText = compact,
                            mic = { size ->
                                ImmersiveButton(
                                    if (speech.isListening) "Stopp" else "Diktieren", { toggleMic() }, "kipartner_mic", size, primary = false, accent = ac,
                                    enabled = micEnabled, icon = if (speech.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                )
                            },
                            send = { size ->
                                if (busy) ImmersiveButton("Anfrage stoppen", {
                                    if (cancelPendingTurn()) requestStopped = true
                                }, "kipartner_stop_request", size, primary = false, accent = ac)
                                else ImmersiveButton(
                                    if (requestStopped || failure != null && failure != PartnerFailure.NO_KEY) "Erneut senden" else "Senden",
                                    { send() }, "kipartner_send", size, accent = ac, enabled = sendEnabled,
                                )
                            },
                        )
                        if (armed) Text(if (speech.isListening) "Diktat läuft. Gesendet wird erst auf deinen Tipp." else "Diktat wird erkannt …",
                            style = partnerBody, color = AccentText, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        if (busy) Text("Die KI antwortet …", style = partnerBody, color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.testTag("kipartner_busy").semantics { liveRegion = LiveRegionMode.Polite })
                        if (requestStopped) Text("Warten beendet. Dein Text bleibt im Eingabefeld. Bereits gesendete Daten werden nicht zurückgerufen.",
                            style = partnerBody, color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.testTag("kipartner_request_stopped").semantics { liveRegion = LiveRegionMode.Polite })
                        if (sessionFull) Text("Die Runde ist voll. Du kannst jetzt die Zusammenfassung öffnen.", style = partnerBody,
                            color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("kipartner_session_full"))
                        failure?.let { Text(it.messageDe, style = partnerBody, color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.testTag("kipartner_error").semantics { liveRegion = LiveRegionMode.Polite }) }
                        if (!busy && hasReply) ImmersiveButton("Letzte KI-Antwort anzeigen", {
                            scope.launch { latestReply.bringIntoView() }
                        }, "kipartner_latest", primary = false, accent = ac)
                        Spacer(Modifier.height(8.dp))
                        ImmersiveButton(
                            "Beenden und Zusammenfassung",
                            {
                                if (input.isNotBlank()) confirmSummary = true else finishConversation()
                            },
                            "kipartner_finish",
                            primary = false, accent = ac, enabled = !busy && !armed && ConversationPartner.learnerTurnCount(turns) > 0
                        )
                    }
                }
            }
        }
        ImmersiveSheet(confirmSummary, "Zur Zusammenfassung?", { confirmSummary = false }, "kipartner_finish_sheet") {
            SheetLine("Dein ungesendeter Text kommt nicht in die Zusammenfassung.", "kipartner_finish_notice")
            ImmersiveButton("Weiter schreiben", { confirmSummary = false }, "kipartner_finish_stay", accent = ac)
            Spacer(Modifier.height(8.dp))
            ImmersiveButton("Ohne Entwurf zusammenfassen", { finishConversation() }, "kipartner_finish_discard", primary = false, accent = ac)
        }
        ImmersiveSheet(confirmLeave, "Gespräch verlassen?", { confirmLeave = false }, "kipartner_leave_sheet") {
            SheetLine("Der Gesprächsverlauf und dein ungesendeter Text gehen verloren.", "kipartner_leave_notice")
            ImmersiveButton("Weiter üben", { confirmLeave = false }, "kipartner_leave_stay", accent = ac)
            Spacer(Modifier.height(8.dp))
            ImmersiveButton("Gespräch verlassen", {
                resetConversation()
                scenarioId = null
            }, "kipartner_leave_discard", primary = false, accent = ac)
        }
    }
}

@Composable
private fun ComposerControls(largeText: Boolean, mic: @Composable (Modifier) -> Unit, send: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (largeText || maxWidth < 300.dp) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            mic(Modifier.fillMaxWidth())
            send(Modifier.fillMaxWidth())
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            mic(Modifier.weight(1f))
            send(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ScenarioList(
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    scroll: androidx.compose.foundation.ScrollState,
    artworkInset: androidx.compose.ui.unit.Dp,
    coachPlan: CoachPlan? = null,
    coachOn: Boolean = true,
    onCoachToggle: () -> Unit = {},
) {
    Column(modifier.verticalScroll(scroll).padding(top = artworkInset, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("SPRECHEN · STUDIO", style = DaylightLabel, color = AccentText)
        Text("Gesprächspartner", style = daylightSerif(34.sp), color = Color.White, modifier = Modifier.semantics { heading() })
        VoiceRoomPhotoCredit()
        // 11 Dec 2026: one short, honest line instead of a paragraph; the KI label, key need and "nicht geprüft" stay.
        Text(
            "Wähle eine Situation. Die KI spielt dein Gegenüber, ist in jedem Beitrag mit „KI“ gekennzeichnet und kein Mensch. " +
                "Sie braucht deinen Gemini-Key (Profil > Gemini API); Korrekturen sind eine KI-Einschätzung, nicht geprüft.",
            style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.62f), modifier = Modifier.testTag("kipartner_note")
        )
        Spacer(Modifier.height(6.dp))
        if (coachPlan != null) CoachCard(coachPlan, coachOn, onCoachToggle, onPick)
        ScenarioGroup.entries.forEach { group ->
            val inGroup = ConversationPartner.scenarios.filter { it.group == group }
            if (inGroup.isEmpty()) return@forEach
            Text(group.labelDe.uppercase(), style = DaylightLabel, color = AccentText, modifier = Modifier.padding(top = 10.dp).testTag("kipartner_group_${group.name.lowercase()}"))
            inGroup.forEach { s -> ScenarioCard(s, onPick) }
        }
    }
}

@Composable
private fun VoiceRoomPhotoCredit() {
    Text("Foto: Bahnfrend · CC BY-SA\u00A04.0", style = partnerBody.copy(fontSize = 12.sp), color = Color.White.copy(alpha = .68f),
        modifier = Modifier.testTag("kipartner_photo_credit"))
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
private fun CorrectionBlock(c: PartnerCorrection, index: Int, casual: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp).testTag("kipartner_correction_$index"), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (c.changes.isNotEmpty()) {
            Text("KORREKTUR · KI-EINSCHÄTZUNG", style = DaylightLabel, color = AccentText)
            Text(c.correctedText, style = partnerBody, color = Color.White.copy(alpha = 0.95f))
            c.changes.forEach { ch ->
                Text("„${ch.original}“ → „${ch.corrected}“ · ${journalCategoryLabel(ch.category)}", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.7f))
            }
        }
        c.natural?.let { natural ->
            // Kept apart from errors: correct German can still sound stiff or translated.
            Column(Modifier.fillMaxWidth().padding(top = 4.dp).testTag("kipartner_natural_turn_$index"), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("NATÜRLICHER GESAGT · KI-EINSCHÄTZUNG", style = DaylightLabel, color = AccentText)
                Text(natural, style = partnerBody, color = Color.White)
                c.whyDe?.let { Text("Warum: $it", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.7f)) }
                if (casual) {
                    SpokenForms.everydayVersion(natural)?.let {
                        Text("Gesprochen klingt das oft so (Regel, modellgeschätzt): $it", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.testTag("kipartner_everyday_$index"))
                    }
                }
            }
        }
    }
}

/** "gesprochen · 2,8 s · 1 Pause · 110 Wörter/Min" for a dictated turn; null when the take could not be measured. */
internal fun spokenDeliveryLine(spoken: String, trace: List<SpeechRhythm.LoudnessSample>): String? {
    val r = SpeechRhythm.analyze(trace, WordAlignment.words(spoken).size) ?: return null
    val secs = String.format(java.util.Locale.GERMANY, "%.1f s", r.spanMs / 1000.0)
    val pauses = when (r.pauseCount) { 0 -> "ohne Pause"; 1 -> "1 Pause"; else -> "${r.pauseCount} Pausen" }
    return "gesprochen · $secs · $pauses" + (r.speechWpm?.let { " · $it Wörter/Min" } ?: "") + " (aus der Lautstärke geschätzt)"
}

internal fun partnerJournalContext(title: String, source: PartnerCorrection?): String = buildString {
    append("Gesprächspartner (KI-Einschätzung): ").append(title)
    source?.let { c ->
        append(" · Dein Satz: ").append(c.learnerText.take(160))
        c.natural?.let { append(" · Natürlich: ").append(it.take(160)) }
        c.whyDe?.let { append(" · Warum: ").append(it) }
    }
}

@Composable
private fun SummaryView(
    corrections: List<PartnerCorrection>,
    estimatesRequested: Boolean,
    sent: List<Int>,
    sentNatural: List<Int>,
    onJournal: (Int, com.example.RecurringError) -> Unit,
    onAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = remember(corrections) { ConversationPartner.summarize(corrections) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(top = 14.dp).testTag("kipartner_summary"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("GESPRÄCH BEENDET · KI", style = DaylightLabel, color = AccentText)
        Text("Zusammenfassung", style = daylightSerif(32.sp), color = Color.White, modifier = Modifier.semantics { heading() })
        VoiceRoomPhotoCredit()
        if (summary.errors.isEmpty() && summary.natural.isEmpty()) {
            Text(
                if (estimatesRequested) "Die KI hat keine belegbaren Fehler markiert. Das ist keine Garantie, dass alles richtig war."
                else "Du hast keine KI-Korrektur angefragt. Dieses Gespräch wurde nicht bewertet.",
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
        if (summary.natural.isNotEmpty()) {
            Text("So sagt man's natürlicher (KI-Einschätzung):", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.padding(top = 6.dp))
            summary.natural.forEachIndexed { i, n ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1).padding(14.dp).testTag("kipartner_natural_$i"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Du: „${n.learnerText}“", style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f))
                    Text("„${n.natural}“", style = daylightSerif(18.sp), color = Color.White)
                    n.whyDe?.let { Text("Warum: $it", style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.7f)) }
                    if (i in sentNatural) Text("Im Fehler-Journal", style = partnerBody.copy(fontSize = 13.sp), color = AccentText)
                }
            }
        }
        if (summary.errors.isNotEmpty() || summary.natural.isNotEmpty()) {
            Text(
                "Alles hier steht jetzt im Fehler-Journal, als KI-Einschätzung markiert, und kommt in deinen Übungen wieder.",
                style = partnerBody.copy(fontSize = 13.sp), color = Color.White.copy(alpha = 0.6f), modifier = Modifier.testTag("kipartner_journal_note")
            )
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
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(coachOn, role = Role.Switch) { onToggle() }.testTag("kipartner_coach_toggle"),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                if (coachOn) "Coach-Gedächtnis: an" else "Coach-Gedächtnis: aus",
                style = partnerBody.copy(fontSize = 14.sp), color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}
