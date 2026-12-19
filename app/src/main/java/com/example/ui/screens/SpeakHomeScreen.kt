package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.ui.ds.pressScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.LiveRoleplayPersona
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.domain.engine.MasterControlState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DiscussionEngine
import com.example.domain.engine.DiscussionProgress
import com.example.domain.engine.DiscussionTurn
import com.example.domain.engine.toDiscussionProgress
import com.example.domain.engine.toTurnEntities
import com.example.domain.engine.ListeningReconstructionEngine
import com.example.data.local.AppDatabase
import com.example.domain.model.GoetheSpeakingScenario
import com.example.domain.model.MediationScenarioItem
import com.example.domain.model.TranscriptTurn
import com.example.domain.engine.DiscussionTopic
import com.example.domain.engine.RegisterOption
import com.example.domain.engine.RepairDrillFactory
import com.example.domain.engine.SimulationEngine
import com.example.domain.engine.SimulationTurn
import com.example.domain.engine.SpeakingReformulationLoop
import com.example.ui.NaturalnessCoachUiState
import com.example.ui.components.visuallearning.DiscussionMapCard
import com.example.ui.components.visuallearning.discussionMapFromTopic
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.accentFor
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsReadingBody
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.theme.DsReadingBodySmall
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.guardedAnimateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.alpha
import com.example.ui.ds.sonareReveal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SpeakHomeScreen(
    controlState: MasterControlState,
    naturalnessState: NaturalnessCoachUiState,
    onCoachNaturalness: (String, String) -> Unit,
    onSaveCorrection: (RegisterOption, String) -> Unit,
    onResetCoach: () -> Unit,
    aiDiscussionTopic: DiscussionTopic? = null,
    aiSimulationTurn: SimulationTurn? = null,
    onGenerateDiscussionTopic: () -> Unit = {},
    onGenerateSimulationTurn: (String, String, String, Int, String) -> Unit = { _, _, _, _, _ -> },
    speakingScenarios: List<GoetheSpeakingScenario> = emptyList(),
    mediationScenarios: List<MediationScenarioItem> = emptyList(),
    onPronunciationResult: (String, Int) -> Unit = { _, _ -> },
    onWordFeedback: (List<com.example.audio.PhonemeWordFeedback>) -> Unit = {},
    pronunciationDrills: List<com.example.domain.engine.PronunciationDrillItem> = emptyList(),
    // §4 Speaking review (30 Nov 2026, Instinct): consented recordings
    // listed with playback + delete below the live deck. Defaults keep
    // other call sites and tests compiling.
    speakingRecordings: List<com.example.data.local.SpeakingRecordingEntity> = emptyList(),
    playingRecordingId: String? = null,
    onToggleRecordingPlayback: (com.example.data.local.SpeakingRecordingEntity) -> Unit = {},
    onDeleteRecording: (String) -> Unit = {},
    onStopRecordingPlayback: () -> Unit = {},
    // §06 / nav-design handoff (29 Nov 2026): the dock hides on ROUTE_SPEAK,
    // so the speaking experience needs its own quiet way back. The nav lane
    // wires this to popOrGoHome() at the ROUTE_SPEAK call site in
    // MainActivity; the default is a no-op so existing call sites and
    // tests compile until that one line lands.
    onOpenBundestag: (() -> Unit)? = null,
    // 13 Dec 2026: Lebenstage, story-style days from the learner's own week (shift, training, match day, Stuttgart).
    onOpenLebenstage: (() -> Unit)? = null,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val voiceController = rememberGeminiLiveVoiceController()
    val wordAudio = com.example.audio.rememberHybridC1AudioController()
    val task = controlState.remediationPlan
    val objective = task?.takeIf {
        it.skill.id == "SPEAKING" || it.skill.id == "TRANSFER"
    }?.objectiveDe ?: "Sprich frei und bringe deine Gedanken auf den Punkt."
    val baseHint = task?.takeIf {
        it.skill.id == "SPEAKING" || it.skill.id == "TRANSFER"
    }?.let { "${it.objectiveDe} ${it.taskConstraintDe}" }
        ?: "Ein freies Gespräch auf C1-Niveau. Widersprich, frag nach."
    // Feature review #3: naturally reuse the learner's saved / failed words.
    val wordReuseHint = com.example.domain.engine.SpeakingWordReuse.buildHint(
        savedWords = controlState.savedVocabularyWords,
        unresolvedMistakes = controlState.unresolvedMistakes
    )
    val contextHint = listOfNotNull(baseHint, wordReuseHint).joinToString(" ")
    val scrollState = rememberScrollState()
    // §06 (29 Nov 2026): the live conversation is the screen's only input.
    // The learner speaks in the deck above; every exercise below consumes
    // the last completed user turn as its answer — there is no text field
    // anywhere on this screen. The deck streams the live partial transcript
    // itself; this is the completed turn the cards act on.
    val spokenUtterance = voiceController.conversationTurns.lastOrNull { it.isUser }?.textDe.orEmpty()
    // (Bug scan A-02, 29 Nov 2026, retired by §06.) Mediation / quick-reply
    // answers used to live in keyed rememberSaveable maps because typed
    // input in forEach loops reset on list changes. The text fields are
    // gone, so the answer maps are gone with them — the bug class cannot
    // recur with no typed input. What remains is per-item "already
    // evaluated" text (so a spoken turn is consumed once) plus the
    // re-derivable feedback/coverage results, which stay plain remember.
    var mediationEvaluated by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var mediationFeedbacks by remember { mutableStateOf(mapOf<String, com.example.domain.engine.MediationPracticeEngine.MediationFeedback>()) }
    var drillEvaluated by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var drillCoverages by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    val drillSummary = remember(pronunciationDrills) {
        com.example.domain.engine.PronunciationDrillEngine.coachingSummary(pronunciationDrills)
    }

    var vortragOpen by rememberSaveable { mutableStateOf(false) }
    var partnerOpen by rememberSaveable { mutableStateOf(false) }
    var kiPartnerOpen by rememberSaveable { mutableStateOf(false) }
    var showMoreSpeak by rememberSaveable { mutableStateOf(false) }
    val practiceTarget = remember { BringIntoViewRequester() }
    val hubScope = rememberCoroutineScope()
    val compact = LocalDensity.current.fontScale > 1.2f
    val chapter = when {
        vortragOpen -> VoiceRoomChapter.PRESENTATION
        partnerOpen -> VoiceRoomChapter.PARTNER
        kiPartnerOpen -> VoiceRoomChapter.CONVERSATION
        else -> VoiceRoomChapter.HOME
    }
    fun stopLive() = voiceController.stopSession()
    val closeChapter = { vortragOpen = false; partnerOpen = false; kiPartnerOpen = false }
    fun enterPractice(action: () -> Unit) {
        stopLive()
        action()
    }
    // Nested offline topic/turn Back takes the first step; the hub closes only a room's picker.
    BackHandler(enabled = chapter != VoiceRoomChapter.HOME, onBack = closeChapter)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stopLive() }
    EditorialVoiceRoom(chapter, homeScrollPx = { scrollState.value }) {
        when (chapter) {
            VoiceRoomChapter.PRESENTATION -> Sprechen1VortragRoute(onBack = closeChapter)
            VoiceRoomChapter.PARTNER -> Sprechen2PartnerRoute(onBack = closeChapter)
            VoiceRoomChapter.CONVERSATION -> ConversationPartnerRoute(onBack = closeChapter)
            VoiceRoomChapter.HOME -> {
    SpeakingRehearsalFrame("speak_back_btn", { stopLive(); onBack() }, showPhoto = true) {
    Column(
        modifier = Modifier.fillMaxSize().then(modifier).verticalScroll(scrollState)
            .padding(horizontal = DsSpace.screenX).padding(top = if (compact) 47.dp else 74.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "SPRECHEN",
                style = com.example.ui.ds.DaylightLabel,
                color = com.example.ui.ds.SonareRooms.Sprechen.ink
            )
            Text(
                text = "Sag es auf Deutsch.",
                style = com.example.ui.ds.daylightSerif(if (compact) 32.sp else 50.sp, lineHeightEm = 1.09f),
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Sprich mit Gemini Live oder übe mit vorbereiteten Szenarien ohne Mikrofon.",
                style = MaterialTheme.typography.bodyMedium,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
                modifier = Modifier.padding(top = 4.dp).testTag("speak_hero_subtitle")
            )
        }
        Text("Foto: Bahnfrend · CC BY-SA\u00A04.0", style = MaterialTheme.typography.bodySmall,
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = .68f), modifier = Modifier.testTag("speak_room_photo_credit"))
        AppButton("Zu den Übungen", { hubScope.launch { practiceTarget.bringIntoView() } },
            style = AppButtonStyle.Secondary, tag = "speak_practice_jump")
        // Chips sit straight on the canvas under their kicker: one box less above the voice deck.
        Column(modifier = Modifier.fillMaxWidth().testTag("speak_persona_panel"), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text("GESPRÄCHSPARTNER", style = com.example.ui.ds.DaylightLabel, color = SpeakAccent.glow)
            // Chips wrap into rows instead of scrolling sideways, so none is cut at the edge.
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                LiveRoleplayPersona.entries.forEach { persona ->
                    val on = persona == voiceController.activePersona
                    SpeakChip(
                        text = persona.badgeDe,
                        selected = on,
                        onClick = { voiceController.selectPersona(persona) },
                        tag = "live_persona_${persona.id}"
                    )
                }
            }
        }
        // Lane P (3 Dec 2026, Instinct): the coach's current speaking objective was fed to the
        // exercises as a hint but never shown (hidden since the 30 Nov voice-stage rebuild).
        // Show it as one quiet line, only while a SPEAKING/TRANSFER remediation task is active.
        task?.takeIf { it.skill.id == "SPEAKING" || it.skill.id == "TRANSFER" }?.let { active ->
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("speak_coach_focus"),
                shape = RoundedCornerShape(24.dp),
                color = com.example.ui.ds.Immersive.Surface1,
                border = null
            ) {
                Column(
                    modifier = Modifier.padding(DsSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "COACH-FOKUS",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primaryAccent
                    )
                    Text(
                        text = active.objectiveDe,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )
                }
            }
        }
        SpeakStageCaption()
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
            shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
            // Lane N: no card around the deck; it sits on the canvas (no box in a box).
            color = androidx.compose.ui.graphics.Color.Transparent,
            border = null
        ) {
            androidx.compose.foundation.layout.Column {
            LiveVoiceRoleplayDeck(
                liveController = voiceController,
                scenarioContextHint = contextHint,
                onSpeakWord = { word -> wordAudio.speakPhrase(word, speed = 0.85f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DsSpace.sm)
            )
                wordAudio.errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.warningRed,
                        modifier = Modifier.padding(horizontal = DsSpace.md, vertical = 6.dp))
                }
            }
        }

        // §4 Speaking review/playback (30 Nov 2026, Instinct): the learner's
        // own consented recordings with play/stop + delete. Only recordings
        // with an audio file are playable; entries without one (consent was
        // off) still show for deletion.
        if (speakingRecordings.isNotEmpty()) {
            // Recording playback stops when the learner leaves the screen
            // (§4 lifecycle, 30 Nov 2026, Instinct).
            DisposableEffect(Unit) {
                onDispose { onStopRecordingPlayback() }
            }
            val context = LocalContext.current
            val dateFormat = remember { android.text.format.DateFormat.getDateFormat(context) }
            Column(modifier = Modifier.fillMaxWidth().testTag("speak_recordings_section")) {
                Text(
                    text = "Deine Aufnahmen",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(DsSpace.sm))
                speakingRecordings.take(10).forEach { recording ->
                    val isPlayingThis = playingRecordingId == recording.recordingId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dateFormat.format(java.util.Date(recording.createdAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            if (recording.transcript.isNotBlank()) {
                                Text(
                                    text = recording.transcript.take(120),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (recording.audioUri != null) {
                            IconButton(
                                onClick = { onToggleRecordingPlayback(recording) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("speak_recording_play_${recording.recordingId}")
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlayingThis) "Wiedergabe stoppen" else "Aufnahme abspielen",
                                    tint = com.example.ui.ds.SkillAccent.Sprechen.glow
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteRecording(recording.recordingId) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("speak_recording_delete_${recording.recordingId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Aufnahme löschen",
                                tint = palette.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(DsSpace.xs))
                }
            }
        }

        SpeakModesHeader(Modifier.bringIntoViewRequester(practiceTarget))

        var tileIndex = 0
        if (onOpenLebenstage != null) {
            SpeakModeTile(
                icon = com.example.ui.icons.AppIcon.CONVERSATION,
                title = "Lebenstage",
                subtitle = "Schicht, Training, Spieltag, Stuttgart: hören und antworten",
                badge = "Szenen KI-geschrieben · Wendungen echt",
                tag = "speak_lebenstage_btn",
                index = tileIndex++,
                onClick = { enterPractice(onOpenLebenstage) }
            )
        }
        if (onOpenBundestag != null) {
            SpeakModeTile(
                icon = com.example.ui.icons.AppIcon.COMMANDER,
                title = "Bundestagsreden",
                subtitle = "Echte Reden hören und nachsprechen",
                tag = "speak_bundestag_btn",
                index = tileIndex++,
                onClick = { enterPractice(onOpenBundestag) }
            )
        }
        SpeakModeTile(
            icon = com.example.ui.icons.AppIcon.SPEAK,
            title = "Teil 1: Vortrag",
            subtitle = "12 Vortragsthemen mit Redemitteln",
            badge = "KI-entworfen · ungeprüft",
            tag = "speak_vortrag_btn",
            index = tileIndex++,
            onClick = { enterPractice { vortragOpen = true } }
        )
        SpeakModeTile(
            icon = com.example.ui.icons.AppIcon.CONVERSATION,
            title = "Teil 2: Partnergespräch",
            subtitle = "Gesprächsszenarien mit Partner",
            badge = "KI-entworfen · ungeprüft",
            tag = "speak_partner_btn",
            index = tileIndex++,
            onClick = { enterPractice { partnerOpen = true } }
        )
        SpeakModeTile(
            icon = com.example.ui.icons.AppIcon.ADAPTATION,
            title = "Gesprächspartner (KI)",
            subtitle = "Schreib oder diktier, die KI antwortet",
            badge = "Korrektur als KI-Einschätzung",
            tag = "speak_ki_partner_btn",
            index = tileIndex++,
            onClick = { enterPractice { kiPartnerOpen = true } }
        )

        if (speakingRecordings.isEmpty()) {
            Text(
                "Noch keine Aufnahmen. Wenn du Aufnahmen im Gespräch erlaubst, kannst du sie hier anhören und löschen.",
                style = MaterialTheme.typography.bodySmall,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth().testTag("speak_recordings_empty")
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(com.example.ui.ds.Immersive.Surface1)
                .border(1.dp, com.example.ui.ds.Immersive.Hairline, RoundedCornerShape(20.dp))
                .pressScale { showMoreSpeak = !showMoreSpeak }
                .testTag("speak_more_btn")
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            com.example.ui.ds.DsIconChip(
                icon = if (showMoreSpeak) com.example.ui.icons.AppIcon.CHEVRON_UP else com.example.ui.icons.AppIcon.CHEVRON_DOWN,
                mood = com.example.ui.ds.DsMood.PRIMARY,
                size = 32.dp
            )
            Text(
                text = if (showMoreSpeak) "Weniger" else "Mehr Übungen",
                style = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                color = androidx.compose.ui.graphics.Color.White
            )
        }
        if (showMoreSpeak) {
        SpeakSectionHeader("Szenarien", com.example.ui.icons.AppIcon.CONVERSATION)
        if (speakingScenarios.isEmpty()) {
            Text(
                "Keine Szenarien geladen. Sie erscheinen hier, sobald Material vorliegt.",
                style = MaterialTheme.typography.bodySmall,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
                modifier = Modifier.testTag("speak_scenarios_empty")
            )
        }

        // WS04: echte Prüfungsszenarien (T1/T2) + Mediation – aus dem Bundle, nicht aus Templates.
        var expandedScenarioId by remember { mutableStateOf<String?>(null) }

        speakingScenarios.forEach { scenario ->
            SpeakCard(modifier = Modifier.testTag("speak_scenario_${scenario.id}"), contentPadding = 0.dp) {
                Column {
                    // The cast: the context track's artwork leads the card so the
                    // scenario index reads as scenes, not a text list (26 Nov 2026).
                    Image(
                        painter = painterResource(scenario.contextTrack.artworkRes),
                        contentDescription = scenario.contextTrack.titleDe,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(96.dp)
                    )
                    // 3 Dec 2026 (lane I): ctx_hero_studio is CC BY-SA 2.0 (credits.md 1b), credit must show.
                    if (scenario.contextTrack.artworkRes == com.example.domain.model.R.drawable.ctx_hero_studio) {
                        Text(
                            "Foto: Will Fisher · CC BY-SA 2.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(start = 14.dp, top = 6.dp).testTag("speak_credit_studio")
                        )
                    }
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            scenario.topic,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(scenario.format.name, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Text(
                        scenario.promptDe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        maxLines = if (expandedScenarioId == scenario.id) Int.MAX_VALUE else 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    if (expandedScenarioId == scenario.id) {
                        Text(
                            "Erwartete Struktur: ${scenario.expectedStructure.joinToString(" · ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            "Rückfragen der Prüfer:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        scenario.followUpQuestions.forEach { q ->
                            Text("· $q", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        Text(
                            "Leitkollokationen:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        scenario.keyCollocations.forEach { c ->
                            Text("· $c", style = MaterialTheme.typography.bodySmall, color = palette.tertiaryAccent)
                        }
                        Text(
                            "Musterantwort",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(scenario.modelResponse, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    SpeakSecondary(
                        text = if (expandedScenarioId == scenario.id) "Weniger" else "Musterantwort",
                        onClick = { expandedScenarioId = if (expandedScenarioId == scenario.id) null else scenario.id }
                    )
                    }
                }
            }
        }

        if (mediationScenarios.isNotEmpty()) {
            SpeakSectionHeader("Mediation", com.example.ui.icons.AppIcon.TRANSFER)
            mediationScenarios.forEach { med ->
                // §06 (29 Nov 2026): no typed mediation. The learner speaks
                // the mediation in the live conversation above; the last
                // spoken turn is the draft. A turn already evaluated for
                // this scenario is consumed — a new turn is needed.
                val mediationDraft = spokenUtterance.takeIf { it.isNotBlank() && mediationEvaluated[med.id] != it }
                val mediationFeedback = mediationFeedbacks[med.id]
                SpeakCard(modifier = Modifier.testTag("speak_mediation_${med.id}"), contentPadding = 0.dp) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            med.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            med.sourceMaterial,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 3,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            "Adressat: ${med.recipientContext}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.tertiaryAccent
                        )
                        if (med.criticalPitfallsToAvoid.isNotEmpty()) {
                            Text(
                                "Typische Fallstricke:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            med.criticalPitfallsToAvoid.forEach { pit ->
                                Text("· $pit", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                        Text(
                            med.targetReformulationModel,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 3,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        // Mediation depth: free answer instead of only reading the model.
                        // Spoken, not typed: the draft is the last spoken turn.
                        mediationDraft?.let { draft ->
                            Text(
                                "Deine Vermittlung für den Adressaten …",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Text(
                                draft,
                                style = DsReadingBody,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("speak_mediation_spoken_${med.id}")
                            )
                            SpeakSecondary(
                                text = "Bewerten",
                                onClick = {
                                    mediationFeedbacks = mediationFeedbacks + (med.id to
                                        com.example.domain.engine.MediationPracticeEngine.evaluate(med, draft))
                                    mediationEvaluated = mediationEvaluated + (med.id to draft)
                                }
                            )
                        }
                        mediationFeedback?.let { fb ->
                            Column(Modifier.testTag("speak_mediation_feedback_${med.id}")) {
                                if (fb.descriptorDe.isNotBlank()) {
                                    Text(
                                        fb.descriptorDe,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                // §06 (29 Nov 2026): no percentage. The six
                                // checklist rows below ARE the verdict — which
                                // points hold and which do not — plus the
                                // engine's note. (The old line showed
                                // fb.coveragePercent % here.)
                                fb.checklist.forEach { (label, ok) ->
                                    Text(
                                        (if (ok) "✓ " else "✗ ") + label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (ok) palette.tertiaryAccent else palette.textSecondary
                                    )
                                }
                                Text(fb.noteDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Quick-reply drills (§17): spontaneous, idiomatic short replies for the
        // coworker everyday — ask to repeat, quick yes/no with a reason, small talk.
        if (com.example.domain.engine.SimulationEngine.quickReplyDrills.isNotEmpty()) {
            SpeakSectionHeader("Blitzantworten", com.example.ui.icons.AppIcon.TIMER)
            Text(
                "Sprich deine Antwort im Gespräch oben; danach kannst du sie hier prüfen.",
                style = MaterialTheme.typography.bodySmall,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
                modifier = Modifier.testTag("speak_quickreply_hint")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            com.example.domain.engine.SimulationEngine.quickReplyDrills.forEach { drill ->
                // §06 (29 Nov 2026): no typed quick reply. The learner speaks
                // the reply in the live conversation above; the last spoken
                // turn is the draft. A turn already checked for this drill
                // is consumed — a new turn is needed.
                val drillDraft = spokenUtterance.takeIf { it.isNotBlank() && drillEvaluated[drill.id] != it }
                val drillCoverage = drillCoverages[drill.id]
                SpeakCard(modifier = Modifier.testTag("speak_quickreply_${drill.id}"), contentPadding = 0.dp) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(drill.situationDe, style = MaterialTheme.typography.bodyMedium, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f))
                        drillDraft?.let { draft ->
                            Text(
                                "Deine spontane Kurzantwort …",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Text(
                                draft,
                                style = DsReadingBody,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("speak_quickreply_spoken_${drill.id}")
                            )
                            SpeakSecondary(
                                text = "Antwort prüfen",
                                onClick = {
                                    drillCoverages = drillCoverages + (drill.id to
                                        com.example.domain.engine.SimulationEngine.checkQuickReply(drill, draft))
                                    drillEvaluated = drillEvaluated + (drill.id to draft)
                                }
                            )
                        }
                        drillCoverage?.let { cov ->
                            // §06: no percentage — the qualitative verdict
                            // plus the register note carry the feedback.
                            // (The old line showed "($cov % Treffer)".)
                            Text(
                                if (cov >= 50) "Passt. ${drill.registerNoteDe}"
                                else "Noch weit von einer natürlichen Antwort entfernt. ${drill.registerNoteDe}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.testTag("speak_quickreply_result_${drill.id}")
                            )
                        }
                    }
                }
            }
            }
        }

        // §3.5 (29 Nov 2026, W6a): the conversation unit (personas + focus +
        // live deck) now renders FIRST, directly under the header — it used
        // to sit here, below every other card.
        RepairDrillCard()

        ListeningCard(
            onPronunciationResult = onPronunciationResult,
            onWordFeedback = onWordFeedback,
            spokenUtterance = spokenUtterance
        )

        DiscussionCard(
            aiTopic = aiDiscussionTopic,
            onGenerate = onGenerateDiscussionTopic,
            spokenUtterance = spokenUtterance
        )

        SimulationCard(
            aiTurn = aiSimulationTurn,
            onGenerate = onGenerateSimulationTurn,
            spokenUtterance = spokenUtterance
        )

        NaturalnessCoachCard(
            state = naturalnessState,
            onCoach = onCoachNaturalness,
            onSave = onSaveCorrection,
            onReset = onResetCoach,
            spokenUtterance = spokenUtterance,
            // The speaking focus is the situation the learner spoke about.
            contextDe = objective
        )
        }

        // §3.5 (29 Nov 2026, W6a): the live deck used to render last, inside
        // this Surface at the bottom of the screen. It now renders first,
        // directly under the header; this Surface is deleted, not moved.
    }
    }
            }
        }
    }
}

@Composable
private fun RepairDrillCard() {
    val palette = LocalVibePalette.current
    // One curated drill per day, deterministic rotation — no AI generation.
    val drill = remember { RepairDrillFactory.todaysDrill(System.currentTimeMillis() / 86_400_000L) }
    SpeakCard(modifier = Modifier.testTag("speak_repair_drill")) {
        SpeakCardHeader("Reparaturübung des Tages", com.example.ui.icons.AppIcon.TACTICAL)
        Text(
            drill.titleDe,
            // 28 Nov 2026 (worker A): the ad-hoc 20/26 override is exactly
            // MaterialTheme.typography.headlineSmall (Spectral Bold 20/26),
            // so the override is gone and the title is a token.
            style = MaterialTheme.typography.titleLarge,
            color = androidx.compose.ui.graphics.Color.White
        )
        Text(drill.contextDe, style = DsReadingBodySmall, color = palette.textPrimary)
        Text(drill.instructionDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        if (drill.targetObjectiveDe.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm), verticalAlignment = Alignment.CenterVertically) {
                Text("ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.SkillAccent.Sprechen.glow)
                Text(drill.targetObjectiveDe, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            }
        }
        Text(
            // Owner rule 1: these drills are model-drafted templates (RepairDrillFactory), so say so.
            "Übungsvorlage, modellgeschätzt – nicht von Menschen verfasst.",
            style = MaterialTheme.typography.labelSmall,
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f),
            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                .background(com.example.ui.ds.Immersive.Violet.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun NaturalnessCoachCard(
    state: NaturalnessCoachUiState,
    onCoach: (String, String) -> Unit,
    onSave: (RegisterOption, String) -> Unit,
    onReset: () -> Unit,
    // §06 (29 Nov 2026): the coach's input is spoken, not typed — the last
    // completed user turn from the live conversation above, with the
    // screen's speaking focus as the situation. Reformulation and transfer
    // are spoken turns too; there is no text field in this card.
    spokenUtterance: String = "",
    contextDe: String = ""
) {
    val palette = LocalVibePalette.current
    var selected by remember { mutableStateOf<Int?>(null) }
    var stage by remember { mutableStateOf(SpeakingReformulationLoop.Stage.FEEDBACK) }
    // A spoken turn already used as a reformulation / transfer is consumed.
    var consumedReformulation by remember { mutableStateOf<String?>(null) }
    var consumedTransfer by remember { mutableStateOf<String?>(null) }
    var pendingTransferToSave by remember { mutableStateOf<String?>(null) }
    SpeakCard(modifier = Modifier.testTag("speak_naturalness_coach")) {
        // 2 Dec 2026, Instinct (lane E): no mascot beside the feedback header.
        DsSectionHeader(title = "Natürlichkeits-Coach")
        Text(
            // 6 Dec 2026 (worker 3, text cut): one honesty sentence plus the method; the old
            // concatenation also joined "Note." and "Du" without a space.
            "KI-Einschätzung, kein Muttersprachler-Urteil. " +
                "Du formulierst selbst neu und überträgst die Lösung auf eine neue Situation.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        when (state) {
            is NaturalnessCoachUiState.Success -> {
                val guidance = state.guidance
                LaunchedEffect(guidance) {
                    consumedReformulation = null
                    consumedTransfer = null
                    pendingTransferToSave = null
                    stage = SpeakingReformulationLoop.Stage.FEEDBACK
                }
                LaunchedEffect(state.saved) {
                    if (state.saved) {
                        pendingTransferToSave?.let { consumedTransfer = it }
                        pendingTransferToSave = null
                    }
                }
                // §06 five-part feedback, built from the existing evaluation
                // data (NaturalnessGuidance) — only parts with real data
                // behind them render:
                // (1) strongest sentence — guidance.strongestSentenceDe (G7, 2 Dec 2026):
                //     a phrase quoted from the learner's own turn, shown only when present.
                // (2) unnatural expression — guidance.unnaturalFormDe
                // (3) idiomatic alternative — guidance.options[].textDe
                // (4) reasoning — guidance.whyDe
                // (5) follow-up challenge — guidance.reusePromptDe
                // No score, no percentage, ever.
                // §3.5 (29 Nov 2026, W6a): focused correction + four separate
                // concepts, never collapsed into one score. The learner's
                // sentence sits beside the more natural formulation, with the
                // differing element quoted. What the coach's data actually
                // carries (NaturalnessGuidance): naturalness (unnaturalFormDe
                // + whyDe) and register alternatives (options). Grammar is
                // NOT assessed by this coach and precision only as
                // understood / not understood — each row says so in its own
                // words instead of inventing a verdict. Feedback comes AFTER
                // the response: this card only renders once the learner has
                // submitted a sentence.
                val chosenOption = selected?.let { guidance.options.getOrNull(it) }
                    ?: guidance.options.firstOrNull()
                guidance.strongestSentenceDe?.let { strongest ->
                    Text(
                        "DAS GELINGT DIR SCHON",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.SUCCESS)
                    )
                    Text("„$strongest“", style = DsReadingBody, color = palette.textPrimary)
                }
                Text(
                    "DEIN SATZ",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                Text(
                    state.utterance,
                    style = DsReadingBody,
                    color = palette.textPrimary
                )
                Text(
                    "NATÜRLICHERE FASSUNG" + (chosenOption?.let { " · ${it.labelDe}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = com.example.ui.ds.SkillAccent.Sprechen.glow
                )
                Text(
                    chosenOption?.textDe ?: "Wähle unten eine Fassung.",
                    style = DsReadingBody,
                    color = palette.textPrimary
                )
                if (guidance.unnaturalFormDe != null) {
                    Text(
                        "Der Unterschied: „${guidance.unnaturalFormDe}“ — genau diese Formulierung klingt unnatürlich.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Text(
                    "VIER BLICKWINKEL — KEINE NOTE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = com.example.ui.ds.SkillAccent.Sprechen.glow
                )
                listOf(
                    "1 · Grammatisch richtig" to
                        "Nicht geprüft: Grammatik. Der Coach hört nur, ob es natürlich klingt.",
                    "2 · Natürlichkeit" to
                        (guidance.unnaturalFormDe?.let { "„$it“ klingt verständlich, aber unnatürlich. ${guidance.whyDe}" } ?: guidance.whyDe),
                    "3 · Präzision" to
                        if (guidance.understoodIntent) "Deine Aussage war verständlich — die Absicht kam an."
                        else "Deine Aussage war nicht eindeutig verständlich — die Absicht kam nicht an.",
                    "4 · C1-Alternative" to
                        (chosenOption?.let { "„${it.textDe}“ (${it.labelDe}). Wähle unten die passende Registerstufe." }
                            ?: "Wähle unten eine Fassung — jede ist eine natürlichere Alternative zu deinem Satz.")
                ).forEach { (label, body) ->
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        body,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                guidance.options.forEachIndexed { index, option ->
                    val chosen = selected == index
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                        color = if (chosen) com.example.ui.ds.SkillAccent.Sprechen.bright.copy(alpha = 0.6f) else com.example.ui.ds.Immersive.Glass,
                        border = null,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp)).clickable { selected = index }
                    ) {
                        Column(modifier = Modifier.padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(option.labelDe, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.SkillAccent.Sprechen.glow)
                            Text(option.textDe, style = DsReadingBodySmall, color = palette.textPrimary)
                        }
                    }
                }
                guidance.followUpChallengeDe?.let { challenge ->
                    Text(
                        "DEINE NÄCHSTE AUFGABE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = com.example.ui.ds.SkillAccent.Sprechen.glow
                    )
                    Text(challenge, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
                when (stage) {
                    SpeakingReformulationLoop.Stage.DRAFT,
                    SpeakingReformulationLoop.Stage.FEEDBACK -> {
                        SpeakPrimary(
                            text = "Jetzt selbst neu formulieren",
                            onClick = { stage = SpeakingReformulationLoop.Stage.REFORMULATE },
                            modifier = Modifier.testTag("speak_begin_reformulation")
                        )
                    }
                    SpeakingReformulationLoop.Stage.REFORMULATE -> {
                        // Spoken reformulation: the fresh turn since the
                        // coached sentence — not the coached sentence itself,
                        // not a turn already submitted here. Speak it in the
                        // live conversation above; it appears here.
                        val draft = spokenUtterance.takeIf {
                            it.isNotBlank() && it != state.utterance && it != consumedReformulation
                        }
                        draft?.let {
                            Text(
                                "Deine eigene neue Fassung",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Text(
                                it,
                                style = DsReadingBody,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("speak_reformulation_spoken")
                            )
                            if (SpeakingReformulationLoop.isUnchanged(state.utterance, it)) {
                                Text("Bitte verändere deinen Satz wirklich – eine Kopie zählt nicht.", color = palette.warningRed)
                            }
                        }
                        SpeakPrimary(
                            text = "Reformulierung abschicken",
                            onClick = { consumedReformulation = draft; stage = SpeakingReformulationLoop.Stage.TRANSFER },
                            enabled = draft != null && SpeakingReformulationLoop.canSubmit(state.utterance, draft),
                            modifier = Modifier.testTag("speak_reformulation_submit")
                        )
                    }
                    SpeakingReformulationLoop.Stage.TRANSFER -> {
                        Text("Transfer in eine neue Situation", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.SkillAccent.Sprechen.glow)
                        Text(guidance.reusePromptDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        // Spoken transfer: a fresh turn for the new situation
                        // — not the coached sentence, not the reformulation,
                        // not a turn already saved here.
                        val draft = spokenUtterance.takeIf {
                            it.isNotBlank() && it != state.utterance && it != consumedReformulation && it != consumedTransfer
                        }
                        draft?.let {
                            Text(
                                "Deine Antwort im neuen Kontext",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Text(
                                it,
                                style = DsReadingBody,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("speak_transfer_spoken")
                            )
                        }
                        if (state.saved) {
                            Text("Gespeichert — die Spaced-Repetition bringt die Formulierung später zurück.", style = MaterialTheme.typography.labelMedium, color = palette.tertiaryAccent)
                        } else {
                            state.saveError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                            }
                            SpeakPrimary(
                                text = if (state.saving) "Wird gespeichert …" else "Zum Wiederholen speichern",
                                onClick = {
                                    val source = draft
                                    val option = selected?.let { guidance.options.getOrNull(it) }
                                    if (source != null && option != null && !state.saving) {
                                        pendingTransferToSave = source
                                        // The original utterance is the review cue. The new
                                        // transfer sentence only proves application in context.
                                        onSave(option, state.utterance)
                                    }
                                },
                                enabled = draft != null && selected != null && !state.saving,
                                modifier = Modifier.testTag("speak_transfer_save")
                            )
                        }
                    }
                    SpeakingReformulationLoop.Stage.DONE -> Unit
                }
                SpeakSecondary(
                    text = "Neuer Satz",
                    onClick = {
                        onReset()
                        selected = null; stage = SpeakingReformulationLoop.Stage.FEEDBACK
                        consumedReformulation = null; consumedTransfer = null; pendingTransferToSave = null
                    }
                )
            }
            NaturalnessCoachUiState.Loading -> {
                listOf(14, 64, 14).forEach { h ->
                    Surface(shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp), color = com.example.ui.ds.Immersive.Glass, modifier = Modifier.fillMaxWidth().height(h.dp)) {}
                }
            }
            else -> {
                // Voice-first entry: the spoken transcript is the input.
                // Nothing spoken yet → the intro above and the live
                // conversation are the prompt; there is no field to type
                // into. "Coach fragen" sends the spoken sentence.
                if (spokenUtterance.isNotBlank()) {
                    Text(
                        "DEIN SATZ",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary
                    )
                    Text(
                        spokenUtterance,
                        style = DsReadingBody,
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("speak_coach_spoken")
                    )
                }
                if (state is NaturalnessCoachUiState.Error) {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                }
                if (spokenUtterance.isNotBlank()) {
                    SpeakPrimary(text = "Coach fragen", onClick = { selected = null; onCoach(spokenUtterance, contextDe) })
                }
            }
        }
    }
}

@Composable
private fun DiscussionCard(
    aiTopic: DiscussionTopic?,
    onGenerate: () -> Unit,
    // §06 (29 Nov 2026): the contribution is spoken — the last completed
    // user turn from the live conversation above. No text field.
    spokenUtterance: String = ""
) {
    val palette = LocalVibePalette.current
    // Durable discussion progression (completion run; MASTER-SPEC §19):
    // the DAO behind the stored discussion turns (Room v25).
    val context = LocalContext.current
    // (Bug scan A-01, 29 Nov 2026.) The Room database handle was built during
    // composition. It is now obtained off the main thread; the restore effect
    // below keys on it, so it runs once the handle is ready, and the save
    // paths no-op until then (early turns are re-applied by the restore
    // effect's beforeLoad merge).
    var discussionDao by remember { mutableStateOf<com.example.data.local.DiagnosticDao?>(null) }
    LaunchedEffect(context) {
        discussionDao = withContext(Dispatchers.IO) { AppDatabase.getInstance(context).diagnosticDao() }
    }
    val discussionScope = rememberCoroutineScope()
    // (Bug scan A-17, 29 Nov 2026.) topics.first() crashed if the list were
    // ever empty; the selection is now null-tolerant (an empty list renders
    // no chips and no topic card).
    var selectedTopicId by remember { mutableStateOf(DiscussionEngine.topics.firstOrNull()?.id) }
    val curated = remember(selectedTopicId) { selectedTopicId?.let { DiscussionEngine.topic(it) } }
    val topic = aiTopic ?: curated
    SpeakCard(modifier = Modifier.testTag("speak_discussion_card")) {
        SpeakCardHeader("Diskussion", com.example.ui.icons.AppIcon.CONVERSATION)
        Text(
            "Mehrere Perspektiven. Vertritt auch mal die Gegenposition.",
            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
        )
        // §3.5 (29 Nov 2026, W6a): the SITUATION leads — the topic itself,
        // large, before the map and the reply. The map (DiscussionMapCard,
        // owned by DiscussionMap.kt) is what to respond to; the % demotion
        // of its feedback head lives in that file, not this one (open, P5).
        // The map card below carries the topic title; it is not repeated here.
        // (Bug scan A-03.) 48 dp touch targets; the row scrolls and fades at the end edge.
        SpeakChipRow {
            DiscussionEngine.topics.forEach { t ->
                SpeakPickChip(t.titleDe, t.id == selectedTopicId && aiTopic == null) { selectedTopicId = t.id }
            }
        }
        SpeakSecondary(text = " KI-Topic generieren", onClick = onGenerate, testTag = "speak_discussion_generate")
        if (aiTopic != null) {
            SpeakPill("KI-generiert")
        }
        // Discussion visual, progression and feedback (28 Nov 2026,
        // completion run): the multi-perspective argument map for the
        // selected topic, with the learner's own turns, detected-move
        // feedback and per-topic completion (DiscussionFeedback). Turns are
        // durable now (Room v25 `discussion_turns`, via
        // DiscussionProgressPersistence): stored turns load when the topic
        // opens and every added turn is saved, so progress survives
        // interruptions; a failed load/save keeps the session-scoped
        // progress rather than breaking the card. Tapping a perspective
        // chooses which side a turn argues; tapping a move inserts its
        // starter into the reply.
        var progress by remember(topic?.id) { mutableStateOf(DiscussionProgress.EMPTY) }
        var discussionLoaded by remember(topic?.id) { mutableStateOf(false) }
        // Restores stored turns when the topic opens (all topics are
        // restored together — the map only shows this topic's turns).
        // Turns recorded before the load finishes are re-applied on top
        // and saved, so a fast tap cannot lose them.
        LaunchedEffect(topic?.id, discussionDao) {
            val dao = discussionDao ?: return@LaunchedEffect
            val topicId = topic?.id ?: return@LaunchedEffect
            val beforeLoad = progress
            val restored = runCatching { dao.getDiscussionTurnsOnce().toDiscussionProgress() }
                .getOrDefault(DiscussionProgress.EMPTY)
            var merged = restored
            beforeLoad.turnsFor(topicId).forEach { turn -> merged = merged.recordTurn(turn) }
            progress = merged
            discussionLoaded = true
            if (beforeLoad.turnsFor(topicId).isNotEmpty()) {
                discussionScope.launch {
                    runCatching {
                        dao.replaceDiscussionTurnsForTopic(
                            topicId,
                            merged.toTurnEntities().filter { it.topicId == topicId }
                        )
                    }
                }
            }
        }
        // (Bug scan A-14, 29 Nov 2026, as amended by §06.) The selected
        // perspective was remember-only and vanished on rotation/process
        // death; it stays rememberSaveable. The reply draft used to be a
        // typed field (same fix); there is no draft state any more — the
        // spoken turn arrives as a parameter and is consumed once
        // (progress stays remember: DiscussionProgress is not saveable,
        // and it is restored from Room by the effect above.)
        var turnPerspectiveId by rememberSaveable(topic?.id) { mutableStateOf<String?>(null) }
        // Tapped move starter, offered as the opening to speak — the learner
        // says it aloud; it is never pasted into the recorded turn.
        var moveOpener by rememberSaveable(topic?.id) { mutableStateOf("") }
        var consumedSpoken by rememberSaveable(topic?.id) { mutableStateOf<String?>(null) }
        val draft = spokenUtterance.takeIf { it.isNotBlank() && it != consumedSpoken }
        topic?.let { currentTopic ->
            DiscussionMapCard(
                data = discussionMapFromTopic(
                    topic = currentTopic,
                    turns = progress.turnsFor(currentTopic.id),
                    progress = progress,
                    selectedPerspectiveId = turnPerspectiveId
                ),
                onPerspectiveClick = { perspective -> turnPerspectiveId = perspective.id },
                onMoveClick = { move ->
                    val stem = DiscussionEngine.moveStems[move].orEmpty()
                        .substringBefore("\u2026").trim()
                    if (stem.isNotEmpty()) {
                        moveOpener = stem
                    }
                }
            )
            // §06: the tapped starter is a prompt to speak, not text to
            // submit — it clears once the spoken turn is recorded below.
            if (moveOpener.isNotBlank()) {
                Text(
                    "„$moveOpener …“",
                    style = DsReadingBody,
                    color = palette.textSecondary
                )
            }
            draft?.let { spoken ->
                Text(
                    "Dein Beitrag zur Diskussion",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                Text(
                    spoken,
                    style = DsReadingBody,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("speak_discussion_spoken")
                )
                SpeakPrimary(
                    text = "Beitrag hinzufügen",
                    onClick = {
                        val updated = progress.recordTurn(
                            DiscussionTurn(
                                topicId = currentTopic.id,
                                perspectiveId = turnPerspectiveId,
                                replyText = spoken
                            )
                        )
                        progress = updated
                        consumedSpoken = spoken
                        moveOpener = ""
                        // Persist this topic's turns (only once the stored
                        // turns have loaded — before that, the load effect
                        // above saves any turns recorded early, so an early
                        // save here could not overwrite stored turns).
                        if (discussionLoaded) {
                            discussionScope.launch {
                                val dao = discussionDao ?: return@launch
                                runCatching {
                                    dao.replaceDiscussionTurnsForTopic(
                                        currentTopic.id,
                                        updated.toTurnEntities().filter { it.topicId == currentTopic.id }
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("speak_discussion_add_turn")
                )
            }
        }
    }
}

@Composable
private fun SimulationCard(
    aiTurn: SimulationTurn?,
    onGenerate: (String, String, String, Int, String) -> Unit,
    // §06 (29 Nov 2026): the reaction is spoken — the last completed user
    // turn from the live conversation above. No text field.
    spokenUtterance: String = ""
) {
    val palette = LocalVibePalette.current
    // (Bug scan A-17, 29 Nov 2026.) scenarios.first() crashed if the list
    // were ever empty; the selection is now null-tolerant.
    var selectedId by remember { mutableStateOf(SimulationEngine.scenarios.firstOrNull()?.id) }
    // (Bug scan A-14, 29 Nov 2026, as amended by §06.) Turn position was
    // remember-only and vanished on rotation/process death; it stays
    // rememberSaveable. The reply draft used to be a typed field (same
    // fix); there is no draft state any more — the spoken turn arrives
    // as a parameter and is consumed once.
    var turnIndex by rememberSaveable(selectedId) { mutableIntStateOf(0) }
    var consumedSpoken by rememberSaveable { mutableStateOf<String?>(null) }
    val draft = spokenUtterance.takeIf { it.isNotBlank() && it != consumedSpoken }
    val scenario = remember(selectedId) { selectedId?.let { SimulationEngine.scenario(it) } }
    val scripted = remember(scenario) { scenario?.let { SimulationEngine.turns(it) }.orEmpty() }
    val turn = aiTurn ?: scripted.getOrNull(turnIndex)
    SpeakCard(modifier = Modifier.testTag("speak_simulation_card")) {
        SpeakCardHeader("Szenario-Rollenspiel", com.example.ui.icons.AppIcon.TRANSFER)
        SpeakChipRow {
            SimulationEngine.scenarios.forEach { s ->
                SpeakPickChip(s.situationDe.take(28), s.id == selectedId && aiTurn == null) { selectedId = s.id; turnIndex = 0 }
            }
        }
        scenario?.let { s ->
            Text(s.situationDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            Text("Ziel: ${s.goalDe}", style = MaterialTheme.typography.bodySmall, color = com.example.ui.ds.SkillAccent.Sprechen.glow)
            turn?.let { t ->
                Surface(shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp), color = androidx.compose.ui.graphics.Color.Transparent, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ZUG ${t.turnNumber}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.SkillAccent.Sprechen.glow)
                        // No type token (28 Nov 2026): 15.sp here keeps DsReadingBody's 28.sp line height, unlike DsReadingBodyCompact (15.sp/24.sp).
                        Text("${s.character.name}: „${t.characterLineDe}“", style = DsReadingBody.copy(fontSize = 15.sp), color = palette.imprintStageText)
                        t.unexpectedDevelopmentDe?.let {
                            Text("Unerwartete Wendung: $it", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.SkillAccent.Sprechen.glow)
                        }
                    }
                }
                if (aiTurn != null) SpeakPill("KI-generiert")
            }
            draft?.let { spoken ->
                Text(
                    "Deine Reaktion auf Deutsch",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                Text(
                    spoken,
                    style = DsReadingBody,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("speak_simulation_spoken")
                )
                SpeakSecondary(
                    text = "KI antwortet als ${s.character.name}",
                    onClick = {
                        consumedSpoken = spoken
                        onGenerate(s.situationDe, s.character.personalityDe, s.character.goalDe, turnIndex + 1, spoken)
                    },
                    testTag = "speak_simulation_ai"
                )
            }
            SpeakSecondary(
                text = "Skript-Zug weiter",
                onClick = {
                    turnIndex = if (turnIndex < scripted.lastIndex) turnIndex + 1 else 0
                },
                testTag = "speak_simulation_next"
            )
        }
    }
}

/** §15 listening: shadowing (existing deck) + new reconstruction mode, using
 *  authentic transcript turns supplied by the curriculum, never fabricated text. */
@Composable
private fun ListeningCard(
    onPronunciationResult: (String, Int) -> Unit = { _, _ -> },
    onWordFeedback: (List<com.example.audio.PhonemeWordFeedback>) -> Unit = {},
    // §06 (29 Nov 2026): the reconstruction is spoken — the last completed
    // user turn from the live conversation above. No text field.
    spokenUtterance: String = ""
) {
    val palette = LocalVibePalette.current
    var mode by remember { mutableStateOf(0) } // 0 = shadowing, 1 = reconstruction, 2 = native podcast
    var nativeCoverage by remember { mutableStateOf<Int?>(null) }
    // Authentic short dialogue from the existing curriculum (no invented media).
    val turns = remember {
        listOf(
            TranscriptTurn("Sprecherin A", "Guten Tag, ich hätte eine Frage zu meinem Vertrag.", "Begrüßung"),
            TranscriptTurn("Sprecherin B", "Sehr gerne, worum geht es denn genau?", "Rückfrage"),
            TranscriptTurn("Sprecherin A", "Ich möchte wissen, wie die Kündigungsfrist geregelt ist.", "Anliegen"),
            TranscriptTurn("Sprecherin B", "Die Frist beträgt vier Wochen zum Monatsende, wenn nichts anderes vereinbart wurde.", "Auskunft"),
        )
    }
    val gaps = remember(turns) { ListeningReconstructionEngine.buildGaps(turns) }
    var consumedSpoken by remember { mutableStateOf<String?>(null) }
    val draft = spokenUtterance.takeIf { it.isNotBlank() && it != consumedSpoken }
    var result by remember { mutableStateOf<com.example.domain.engine.ReconstructionResult?>(null) }
    SpeakCard(modifier = Modifier.testTag("speak_listening_card")) {
        SpeakCardHeader("Hören", com.example.ui.icons.AppIcon.LISTENING)
        Text(
            "Schattenhören trainiert die Melodie, Rekonstruktion das Verstehen.",
            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
        )
        SpeakChipRow {
            listOf("Schattenhören", "Rekonstruktion", "Native Folge").forEachIndexed { idx, label ->
                SpeakPickChip(label, mode == idx) { mode = idx }
            }
        }
        if (mode == 0) {
            com.example.ui.components.SentenceShadowingDeck(
                turns = turns,
                onPronunciationResult = { line, accuracy ->
                    onPronunciationResult(line, accuracy)
                },
                onWordFeedback = onWordFeedback,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (mode == 2) {
            // Feature review #2: compare against a REAL podcast segment.
            com.example.ui.components.NativeShadowingCard(
                feedId = "tagesschau_100s",
                titleDe = "Native Folge: Tagesschau in 100 Sekunden",
                onCoverageResult = { coverage -> nativeCoverage = coverage },
                modifier = Modifier.fillMaxWidth()
            )
            nativeCoverage?.let { coverage ->
                // §06 note (29 Nov 2026): this is the ONE percentage left on
                // this screen, and it stays deliberately — it is a measured
                // transcript coverage from the shadowing engine, not an
                // invented proficiency score, and the count behind it lives
                // inside NativeShadowingCard (not this lane's file). The
                // move-1 numbers lane owns converting it to a count.
                // 6 Dec 2026 (Instinct, H3 UI): the "keine Aussprachebewertung"
                // suffix was stale since H2 — the card shows a labelled,
                // model-estimated pronunciation check when alignment exists.
                Text(
                    "Textabdeckung $coverage%",
                    style = MaterialTheme.typography.labelSmall,
                    color = com.example.ui.ds.SkillAccent.Sprechen.glow
                )
            }
        } else {
            gaps.firstOrNull()?.let { gap ->
                Text("Rekonstruiere die Lücke:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = com.example.ui.ds.SkillAccent.Sprechen.glow)
                // No type token (28 Nov 2026): 15.sp here keeps DsReadingBody's 28.sp line height, unlike DsReadingBodyCompact (15.sp/24.sp).
                Text(gap.maskedLine, style = DsReadingBody.copy(fontSize = 15.sp), color = palette.textPrimary)
                // §06: the reconstruction is spoken aloud, not typed —
                // the learner says the missing line in the live
                // conversation; the spoken turn is scored as-is.
                draft?.let { spoken ->
                    Text(
                        "Deine Rekonstruktion",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary
                    )
                    Text(
                        spoken,
                        style = DsReadingBody,
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("speak_reconstruction_spoken")
                    )
                }
                SpeakPrimary(
                    text = "Prüfen",
                    onClick = {
                        draft?.let {
                            result = ListeningReconstructionEngine.score(gap, it)
                            consumedSpoken = it
                        }
                    },
                    enabled = draft != null,
                    modifier = Modifier.testTag("speak_reconstruction_check")
                )
                result?.let { r ->
                    Text(
                        if (r.correct) "Treffer – du hast die Reduktionen erkannt." else "Noch nicht ganz: ${r.matchedWords.joinToString(", ").ifBlank { "keine Treffer" }} von ${r.gap.hiddenWords.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (r.correct) palette.tertiaryAccent else palette.warningRed
                    )
                }
            }
        }
    }
}

/** Lane N: a drawn glyph plus a two-word title replaces the long section sentences. */
@Composable
private fun SpeakSectionHeader(title: String, icon: com.example.ui.icons.AppIcon) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        com.example.ui.ds.DsIconChip(icon = icon, mood = com.example.ui.ds.DsMood.PRIMARY, size = 32.dp)
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = androidx.compose.ui.graphics.Color.White
        )
    }
}

/** Flat glass card for the Sprechen page (4 Dec 2026, redesign worker 1). Same signature as the old DsCard use. */
@Composable
private fun SpeakCard(
    modifier: Modifier = Modifier,
    contentPadding: androidx.compose.ui.unit.Dp = DsSpace.lg,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(com.example.ui.ds.Immersive.Surface1)
            .border(1.dp, com.example.ui.ds.Immersive.Hairline, RoundedCornerShape(20.dp))
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md),
        content = content
    )
}

/** Card header shared by every lower-hub card: violet icon plate + title, one hierarchy level. */
@Composable
private fun SpeakCardHeader(title: String, icon: com.example.ui.icons.AppIcon) {
    Row(
        Modifier.fillMaxWidth().semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        com.example.ui.ds.DsIconChip(icon = icon, mood = DsMood.PRIMARY, size = 32.dp)
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = androidx.compose.ui.graphics.Color.White,
            maxLines = 2
        )
    }
}

/** Horizontally scrolling chip row whose end edge fades out, so a cut-off chip reads as "more". */
@Composable
private fun SpeakChipRow(content: @Composable () -> Unit) {
    val fade = androidx.compose.ui.graphics.Brush.horizontalGradient(
        0.88f to androidx.compose.ui.graphics.Color.Black,
        1f to androidx.compose.ui.graphics.Color.Transparent
    )
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(fade, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
            }
            .horizontalScroll(rememberScrollState())
            .padding(end = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) { content() }
}

/** Single-select pill: violet fill when selected, quiet surface otherwise. 48 dp target. */
@Composable
private fun SpeakPickChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp)
            .clip(DsShape.pill)
            .background(if (selected) com.example.ui.ds.Immersive.Violet.copy(alpha = 0.28f) else com.example.ui.ds.Immersive.Surface2)
            .border(1.dp, if (selected) com.example.ui.ds.Immersive.Violet.copy(alpha = 0.7f) else com.example.ui.ds.Immersive.Hairline, DsShape.pill)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f),
            maxLines = 1
        )
    }
}

private val SpeakAccent get() = com.example.ui.ds.SkillAccent.Sprechen

/** Solid white pill, accent-deep label. Tag comes in through [modifier] like the old DsGlowButton. */
@Composable
private fun SpeakPrimary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mood: DsMood = DsMood.PRIMARY,
    icon: com.example.ui.icons.AppIcon? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    com.example.ui.ds.AppButton(text, onClick, modifier, com.example.ui.ds.AppButtonStyle.Primary, enabled = enabled, tag = testTag, accent = SpeakAccent)
}

/** Glass pill for secondary actions. No outline. */
@Composable
private fun SpeakSecondary(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    com.example.ui.ds.AppButton(text.trim(), onClick, modifier, com.example.ui.ds.AppButtonStyle.Secondary, tag = testTag)
}

/** Small status chip, replaces the old gold pill. */
@Composable
private fun SpeakPill(text: String) {
    Text(
        text,
        style = com.example.ui.ds.DaylightLabel,
        color = SpeakAccent.glow,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(com.example.ui.ds.Immersive.Glass).padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

/** Glass selection chip: white fill with rose-deep label when selected. 48dp target. */
@Composable
private fun SpeakChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, tag: String? = null) {
    Box(
        modifier.heightIn(min = 48.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) androidx.compose.ui.graphics.Color.White else com.example.ui.ds.Immersive.Surface2)
            .pressScale(onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold), color = if (selected) SpeakAccent.deep else androidx.compose.ui.graphics.Color.White)
    }
}

/** Quiet caption above the live deck: the one primary action on the page, said plainly. */
@Composable
private fun SpeakStageCaption() {
    val pulse = rememberInfiniteTransition(label = "speak_ready")
    val a by pulse.guardedAnimateFloat(
        0.45f, 1f,
        infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "speak_ready_dot"
    )
    Column(Modifier.fillMaxWidth().testTag("speak_stage_caption"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).alpha(a).clip(CircleShape).background(com.example.ui.ds.Immersive.Violet))
            Text("FREIES GESPRÄCH", style = com.example.ui.ds.DaylightLabel, color = SpeakAccent.glow)
        }
        Text(
            "Sprich frei. Die Rückmeldung ist eine KI-Einschätzung.",
            style = MaterialTheme.typography.bodyMedium,
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun SpeakModesHeader(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = DsSpace.sm).testTag("speak_practice_header"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("ÜBUNGSARTEN", style = com.example.ui.ds.DaylightLabel, color = SpeakAccent.glow)
        Text(
            "Vortrag und vorgegebenes Gespräch kannst du ohne Aufnahme üben.",
            style = MaterialTheme.typography.bodyMedium,
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
        )
    }
}

/** One practice mode: violet-washed icon plate, short title, one honest line, optional provenance label. */
@Composable
private fun SpeakModeTile(
    icon: com.example.ui.icons.AppIcon,
    title: String,
    subtitle: String,
    tag: String,
    index: Int,
    onClick: () -> Unit,
    badge: String? = null
) {
    val shape = RoundedCornerShape(20.dp)
    val compact = LocalDensity.current.fontScale > 1.2f
    Row(
        Modifier
            .fillMaxWidth()
            .sonareReveal(index)
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(com.example.ui.ds.Immersive.Surface1)
            .border(1.dp, com.example.ui.ds.Immersive.Hairline, shape)
            .pressScale(onClick)
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!compact) Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                .background(com.example.ui.ds.Immersive.Violet.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            com.example.ui.ds.DsIconChip(icon = icon, mood = DsMood.PRIMARY, size = 30.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = androidx.compose.ui.graphics.Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f))
            if (badge != null) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = SpeakAccent.glow,
                    modifier = Modifier.padding(top = 3.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(com.example.ui.ds.Immersive.Violet.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        if (!compact) Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )
    }
}
