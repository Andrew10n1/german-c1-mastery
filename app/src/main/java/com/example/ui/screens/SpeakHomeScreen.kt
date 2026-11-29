package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.ui.components.GeneratedSceneCanvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.LiveRoleplayPersona
import com.example.audio.rememberGeminiLiveVoiceController
import com.example.domain.engine.MasterControlState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ArgumentMove
import com.example.domain.engine.DiscussionEngine
import com.example.domain.engine.DiscussionProgress
import com.example.domain.engine.DiscussionTurn
import com.example.domain.engine.toDiscussionProgress
import com.example.domain.engine.toTurnEntities
import com.example.domain.engine.ListeningReconstructionEngine
import com.example.data.curriculum.C1CurriculumRepository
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
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsReadingBody
import com.example.ui.components.LiveVoiceRoleplayDeck
import com.example.ui.components.ThemeIcon
import com.example.ui.icons.AppIcon
import com.example.ui.theme.DsReadingBodySmall
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SpeakHomeScreen(
    controlState: MasterControlState,
    naturalnessState: NaturalnessCoachUiState,
    onCoachNaturalness: (String, String) -> Unit,
    onSaveCorrection: (RegisterOption) -> Unit,
    onResetCoach: () -> Unit,
    aiDiscussionTopic: DiscussionTopic? = null,
    aiSimulationTurn: SimulationTurn? = null,
    onGenerateDiscussionTopic: () -> Unit = {},
    onGenerateSimulationTurn: (String, String, String, Int, String) -> Unit = { _, _, _, _, _ -> },
    speakingScenarios: List<GoetheSpeakingScenario> = emptyList(),
    mediationScenarios: List<MediationScenarioItem> = emptyList(),
    onPronunciationResult: (String, Int) -> Unit = { _, _ -> },
    onWordFeedback: (List<com.example.domain.engine.PronunciationDrillEngine.PhonemeWordFeedbackLite>) -> Unit = {},
    pronunciationDrills: List<com.example.domain.engine.PronunciationDrillItem> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val voiceController = rememberGeminiLiveVoiceController()
    val wordAudio = com.example.audio.rememberHybridC1AudioController()
    val task = controlState.remediationPlan
    val objective = task?.takeIf {
        it.skill.id == "SPEAKING" || it.skill.id == "TRANSFER"
    }?.objectiveDe ?: "Sprich frei, reagiere auf Rückfragen und bringe deine Gedanken präzise auf den Punkt."
    val baseHint = task?.takeIf {
        it.skill.id == "SPEAKING" || it.skill.id == "TRANSFER"
    }?.let { "${it.objectiveDe} ${it.taskConstraintDe}" }
        ?: "Führe ein natürliches Gespräch auf C1-Niveau. Greife ein interessantes Thema auf, widersprich respektvoll und stelle Rückfragen."
    // Feature review #3: naturally reuse the learner's saved / failed words.
    val wordReuseHint = com.example.domain.engine.SpeakingWordReuse.buildHint(
        savedWords = controlState.savedVocabularyWords,
        unresolvedMistakes = controlState.unresolvedMistakes
    )
    val contextHint = listOfNotNull(baseHint, wordReuseHint).joinToString(" ")
    val scrollState = rememberScrollState()
    // (Bug scan A-02, 29 Nov 2026.) Mediation / quick-reply answers used to
    // live in remember() calls inside forEach loops: remember slots are
    // positional, so a list change reset or shuffled typed input. The answers
    // now live in these keyed maps owned by the screen. The answer maps are
    // rememberSaveable (A-14: rotation/process death); the feedback and
    // coverage results are re-derivable via their buttons, so they stay
    // plain remember.
    var mediationAnswers by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var mediationFeedbacks by remember { mutableStateOf(mapOf<String, com.example.domain.engine.MediationPracticeEngine.MediationFeedback>()) }
    var drillAnswers by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var drillCoverages by rememberSaveable { mutableStateOf(mapOf<String, Int>()) }
    val drillSummary = remember(pronunciationDrills) {
        com.example.domain.engine.PronunciationDrillEngine.coachingSummary(pronunciationDrills)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = DsSpace.screenX, vertical = DsSpace.lg),
        verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
    ) {
        // Redesign 26 Nov 2026 (Instinct): decorative stage scene removed so action and
        // coaching content start in the first viewport.
        // Phoneme coaching card (item 3): today's weakest word with its tip.
        if (drillSummary != null) {
            DsCard {
                Text(
                    text = drillSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
        }
        // Redesign 26 Nov 2026 (Instinct): the 240dp artwork hero is replaced by a compact
        // header + one primary action, so the action is visible without scrolling.
        com.example.ui.ds.DsScreenHeader(
            kicker = "Sprechen",
            title = "Sag es auf Deutsch.",
            subtitle = "Ein Gesprächspartner, der zuhört, nachfragt und dich nicht aus dem Gespräch reißt."
        )
        // §3.5 (29 Nov 2026, W6a): conversation FIRST, not last. Order is
        // situation (who you talk to + what about, to what end) → what to
        // respond to → speech recording as the primary control. The old
        // "Zum Live-Gespräch" button only scrolled to a deck buried at the
        // bottom of a card stack; it is deleted, and the conversation unit
        // (personas + focus + live deck) moves here, directly under the header.
        Text(
            text = "LIVE-GESPRÄCH",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryAccent
        )

        LiveRoleplayPersona.entries.chunked(2).forEach { personaRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                personaRow.forEach { persona ->
                    CategoryTile(
                        persona = persona,
                        selected = persona == voiceController.activePersona,
                        onClick = { voiceController.selectPersona(persona) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (personaRow.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
            color = palette.imprintStageBg
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Icon(
                    Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = palette.secondaryAccent
                )
                Text(
                    text = "Dein Fokus",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.secondaryAccent
                )
                Text(
                    text = objective,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.imprintStageText
                )
                Text(
                    text = task?.evidenceSummaryDe
                        ?: "Die nächste Übung richtet sich nach deinen bewerteten Ergebnissen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.imprintStageSubtext
                )
            }
        }

        Text(
            text = "Sprich — das Mikrofon ist die Steuerung. Antworte auf das, was dein Gegenüber sagt; der Verlauf baut sich von selbst auf, kein Protokoll zum Lesen.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.borderStroke)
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

        Text(
            text = "Szenarien",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )

        // WS04: echte Prüfungsszenarien (T1/T2) + Mediation – aus dem Bundle, nicht aus Templates.
        var expandedScenarioId by remember { mutableStateOf<String?>(null) }

        speakingScenarios.forEach { scenario ->
            DsCard(modifier = Modifier.testTag("speak_scenario_${scenario.id}"), contentPadding = 0.dp) {
                Column {
                    // The cast: the context track's artwork leads the card so the
                    // scenario index reads as scenes, not a text list (26 Nov 2026).
                    Image(
                        painter = painterResource(scenario.contextTrack.artworkRes),
                        contentDescription = scenario.contextTrack.titleDe,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(96.dp)
                    )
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
                        color = palette.textPrimary
                    )
                    Text(
                        "Erwartete Struktur: ${scenario.expectedStructure.joinToString(" · ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    if (expandedScenarioId == scenario.id) {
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
                            "Musterantwort (nicht auswendig lernen – Struktur und Kollokationen übernehmen):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(scenario.modelResponse, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    DsGhostAction(
                        text = if (expandedScenarioId == scenario.id) "Weniger anzeigen" else "Rückfragen, Kollokationen & Musterantwort",
                        onClick = { expandedScenarioId = if (expandedScenarioId == scenario.id) null else scenario.id }
                    )
                    }
                }
            }
        }

        if (mediationScenarios.isNotEmpty()) {
            Text(
                text = "Mediation: Vermitteln statt übersetzen",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            mediationScenarios.forEach { med ->
                // A-02: reads from the keyed maps above — no remember()
                // inside this loop.
                val mediationAnswer = mediationAnswers[med.id].orEmpty()
                val mediationFeedback = mediationFeedbacks[med.id]
                DsCard(modifier = Modifier.testTag("speak_mediation_${med.id}")) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            med.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(med.sourceMaterial, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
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
                            color = palette.textSecondary
                        )
                        // Mediation depth: free answer instead of only reading the model.
                        OutlinedTextField(
                            value = mediationAnswer,
                            onValueChange = { mediationAnswers = mediationAnswers + (med.id to it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("speak_mediation_input_${med.id}"),
                            placeholder = { Text("Deine Vermittlung für den Adressaten …") },
                            minLines = 3
                        )
                        DsGhostAction(
                            text = "Bewerten",
                            onClick = {
                                mediationFeedbacks = mediationFeedbacks + (med.id to
                                    com.example.domain.engine.MediationPracticeEngine.evaluate(med, mediationAnswers[med.id].orEmpty()))
                            }
                        )
                        mediationFeedback?.let { fb ->
                            Column(Modifier.testTag("speak_mediation_feedback_${med.id}")) {
                                if (fb.descriptorDe.isNotBlank()) {
                                    Text(
                                        fb.descriptorDe,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Text(
                                    "Abdeckung der Kernaussagen: ${fb.coveragePercent} % (Einschätzung, keine CEFR-Note)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (fb.passed) palette.tertiaryAccent else palette.textPrimary
                                )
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
            Text(
                text = "Blitzantworten: kurze Reaktionen im Kollegenalltag",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            com.example.domain.engine.SimulationEngine.quickReplyDrills.forEach { drill ->
                // A-02: reads from the keyed maps above — no remember()
                // inside this loop.
                val drillAnswer = drillAnswers[drill.id].orEmpty()
                val drillCoverage = drillCoverages[drill.id]
                DsCard(modifier = Modifier.testTag("speak_quickreply_${drill.id}")) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(drill.situationDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        OutlinedTextField(
                            value = drillAnswer,
                            onValueChange = { drillAnswers = drillAnswers + (drill.id to it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("speak_quickreply_input_${drill.id}"),
                            placeholder = { Text("Deine spontane Kurzantwort …") },
                            minLines = 2
                        )
                        DsGhostAction(
                            text = "Antwort prüfen",
                            onClick = {
                                drillCoverages = drillCoverages + (drill.id to
                                    com.example.domain.engine.SimulationEngine.checkQuickReply(drill, drillAnswers[drill.id].orEmpty()))
                            }
                        )
                        drillCoverage?.let { cov ->
                            Text(
                                if (cov >= 50) "Passt ($cov % Treffer). ${drill.registerNoteDe}"
                                else "Noch weit von einer natürlichen Antwort entfernt ($cov %). ${drill.registerNoteDe}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                modifier = Modifier.testTag("speak_quickreply_result_${drill.id}")
                            )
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
            onWordFeedback = onWordFeedback
        )

        DiscussionCard(aiTopic = aiDiscussionTopic, onGenerate = onGenerateDiscussionTopic)

        SimulationCard(aiTurn = aiSimulationTurn, onGenerate = onGenerateSimulationTurn)

        NaturalnessCoachCard(
            state = naturalnessState,
            onCoach = onCoachNaturalness,
            onSave = onSaveCorrection,
            onReset = onResetCoach
        )

        // §3.5 (29 Nov 2026, W6a): the live deck used to render last, inside
        // this Surface at the bottom of the screen. It now renders first,
        // directly under the header; this Surface is deleted, not moved.
    }
}

@Composable
private fun CategoryTile(
    persona: LiveRoleplayPersona,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp),
        color = if (selected) palette.imprintStageBg else palette.cardSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.primaryAccent.copy(alpha = 0.78f) else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                ThemeIcon(
                    icon = AppIcon.SPEAK,
                    modifier = Modifier.size(18.dp),
                    tint = palette.primaryAccent
                )
                Text(
                    text = persona.badgeDe,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) palette.primaryAccent else palette.textPrimary
                )
                if (selected) {
                    Surface(
                        shape = DsShape.pill,
                        color = palette.primaryAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "AKTIV",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                    }
                }
            }
            Text(
                text = persona.scenarioHookDe,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 3
            )
            Text(
                text = persona.roleDe,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}


@Composable
private fun RepairDrillCard() {
    val palette = LocalVibePalette.current
    // One curated drill per day, deterministic rotation — no AI generation.
    val drill = remember { RepairDrillFactory.todaysDrill(System.currentTimeMillis() / 86_400_000L) }
    DsCard(modifier = Modifier.testTag("speak_repair_drill")) {
        DsSectionHeader(title = "Reparatur-Drill des Tages")
        Text(
            drill.titleDe,
            // 28 Nov 2026 (worker A): the ad-hoc 20/26 override is exactly
            // MaterialTheme.typography.headlineSmall (Spectral Bold 20/26),
            // so the override is gone and the title is a token.
            style = MaterialTheme.typography.headlineSmall,
            color = palette.imprintStageText
        )
        Text(drill.contextDe, style = DsReadingBodySmall, color = palette.textPrimary)
        Text(drill.instructionDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        if (drill.targetObjectiveDe.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm), verticalAlignment = Alignment.CenterVertically) {
                Text("ZIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                Text(drill.targetObjectiveDe, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            }
        }
        Text(
            "Kuratiertes Training, kein KI-Inhalt. Sag deine Antwort laut — das Live-Gespräch unten ist dein Übungsraum.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}

@Composable
private fun NaturalnessCoachCard(
    state: NaturalnessCoachUiState,
    onCoach: (String, String) -> Unit,
    onSave: (RegisterOption) -> Unit,
    onReset: () -> Unit
) {
    val palette = LocalVibePalette.current
    var utterance by remember { mutableStateOf("") }
    var contextDe by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Int?>(null) }
    var reformulation by remember { mutableStateOf("") }
    var transfer by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(SpeakingReformulationLoop.Stage.FEEDBACK) }
    DsCard(modifier = Modifier.testTag("speak_naturalness_coach")) {
        DsSectionHeader(title = "Natürlichkeits-Coach")
        Text(
            "KI-Einschätzung, kein Muttersprachler-Urteil. Der Coach beurteilt deinen Satz aus vier Blickwinkeln — Grammatik, Natürlichkeit, Präzision, C1-Alternative — getrennt, nicht als eine Note. " +
                "Du formulierst selbst neu und überträgst die Lösung auf eine neue Situation (§16).",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        when (state) {
            is NaturalnessCoachUiState.Success -> {
                val guidance = state.guidance
                LaunchedEffect(guidance) {
                    reformulation = ""
                    transfer = ""
                    stage = SpeakingReformulationLoop.Stage.FEEDBACK
                }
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
                    color = palette.primaryAccent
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
                    color = palette.primaryAccent
                )
                listOf(
                    "1 · Grammatisch richtig" to
                        "Nicht geprüft: Dieser Coach hört, ob der Satz natürlich klingt. Ob er grammatisch richtig ist, sagt er nicht.",
                    "2 · Natürlichkeit" to
                        (guidance.unnaturalFormDe?.let { "„$it“ klingt verständlich, aber unnatürlich. ${guidance.whyDe}" } ?: guidance.whyDe),
                    "3 · Präzision" to
                        if (guidance.understoodIntent) "Deine Aussage war verständlich — die Absicht kam an."
                        else "Deine Aussage war nicht eindeutig verständlich — die Absicht kam nicht an.",
                    "4 · C1-Alternative" to
                        (chosenOption?.let { "„${it.textDe}“ (${it.labelDe}) — die natürlichere Fassung. Wähle unten die Registerstufe, die zur Situation passt." }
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
                        color = if (chosen) palette.primaryAccent.copy(alpha = 0.12f) else palette.elevatedSurface,
                        border = BorderStroke(1.dp, if (chosen) palette.primaryAccent else palette.borderStroke),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp)).clickable { selected = index }
                    ) {
                        Column(modifier = Modifier.padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(option.labelDe, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                            Text(option.textDe, style = DsReadingBodySmall, color = palette.textPrimary)
                        }
                    }
                }
                when (stage) {
                    SpeakingReformulationLoop.Stage.DRAFT,
                    SpeakingReformulationLoop.Stage.FEEDBACK -> {
                        DsGlowButton(
                            text = "Jetzt selbst neu formulieren",
                            onClick = { stage = SpeakingReformulationLoop.Stage.REFORMULATE },
                            modifier = Modifier.testTag("speak_begin_reformulation")
                        )
                    }
                    SpeakingReformulationLoop.Stage.REFORMULATE -> {
                        OutlinedTextField(
                            value = reformulation,
                            onValueChange = { reformulation = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4,
                            label = { Text("Deine eigene neue Fassung") },
                            supportingText = {
                                if (reformulation.isNotBlank() && SpeakingReformulationLoop.isUnchanged(state.utterance, reformulation)) {
                                    Text("Bitte verändere deinen Satz wirklich – eine Kopie zählt nicht.", color = palette.warningRed)
                                }
                            }
                        )
                        DsGlowButton(
                            text = "Reformulierung abschicken",
                            onClick = { stage = SpeakingReformulationLoop.Stage.TRANSFER },
                            enabled = SpeakingReformulationLoop.canSubmit(state.utterance, reformulation),
                            modifier = Modifier.testTag("speak_reformulation_submit")
                        )
                    }
                    SpeakingReformulationLoop.Stage.TRANSFER -> {
                        Text("Transfer in eine neue Situation", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                        Text(guidance.reusePromptDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        OutlinedTextField(
                            value = transfer,
                            onValueChange = { transfer = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 3,
                            label = { Text("Deine Antwort im neuen Kontext") }
                        )
                        if (state.saved) {
                            Text("Gespeichert — die Spaced-Repetition bringt die Formulierung später zurück.", style = MaterialTheme.typography.labelMedium, color = palette.tertiaryAccent)
                        } else {
                            DsGlowButton(
                                text = "Zum Wiederholen speichern",
                                onClick = { selected?.let { onSave(guidance.options[it]) } },
                                enabled = transfer.isNotBlank() && selected != null,
                                modifier = Modifier.testTag("speak_transfer_save")
                            )
                        }
                    }
                    SpeakingReformulationLoop.Stage.DONE -> Unit
                }
                DsGhostAction(
                    text = "Neuer Satz",
                    onClick = {
                        onReset(); utterance = ""; contextDe = ""; reformulation = ""; transfer = ""
                        selected = null; stage = SpeakingReformulationLoop.Stage.FEEDBACK
                    }
                )
            }
            NaturalnessCoachUiState.Loading -> {
                listOf(14, 64, 14).forEach { h ->
                    Surface(shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp), color = palette.elevatedSurface, modifier = Modifier.fillMaxWidth().height(h.dp)) {}
                }
            }
            else -> {
                OutlinedTextField(value = utterance, onValueChange = { utterance = it }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4, label = { Text("Dein Satz auf Deutsch") })
                OutlinedTextField(value = contextDe, onValueChange = { contextDe = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Situation (optional)") })
                if (state is NaturalnessCoachUiState.Error) {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                }
                DsGlowButton(text = "Coach fragen", onClick = { selected = null; onCoach(utterance, contextDe) }, enabled = utterance.isNotBlank())
            }
        }
    }
}

@Composable
private fun DiscussionCard(aiTopic: DiscussionTopic?, onGenerate: () -> Unit) {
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
    DsCard(modifier = Modifier.testTag("speak_discussion_card")) {
        DsSectionHeader(title = "Diskussion (§19)")
        Text(
            "Mehrere Perspektiven, keine vorgegebene Meinung. Wähle ein Thema und vertrete bewusst auch eine Gegenposition.",
            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
        )
        // §3.5 (29 Nov 2026, W6a): the SITUATION leads — the topic itself,
        // large, before the map and the reply. The map (DiscussionMapCard,
        // owned by DiscussionMap.kt) is what to respond to; the % demotion
        // of its feedback head lives in that file, not this one (open, P5).
        topic?.let { situationTopic ->
            Text(
                situationTopic.titleDe,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary
            )
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            DiscussionEngine.topics.forEach { t ->
                Surface(
                    shape = DsShape.pill,
                    color = if (t.id == selectedTopicId && aiTopic == null) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
                    border = BorderStroke(1.dp, if (t.id == selectedTopicId && aiTopic == null) palette.primaryAccent else palette.borderStroke),
                    // (Bug scan A-03, 29 Nov 2026.) The chip was ~26 dp tall;
                    // heightIn(48.dp) + symmetric 16 dp vertical padding make
                    // it a 48 dp touch target with a centred label.
                    modifier = Modifier.padding(end = DsSpace.sm).heightIn(min = 48.dp).clip(DsShape.pill).clickable { selectedTopicId = t.id }
                ) {
                    Text(t.titleDe, style = MaterialTheme.typography.labelSmall,
                        color = if (t.id == selectedTopicId && aiTopic == null) palette.primaryAccent else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp))
                }
            }
        }
        DsGhostAction(text = " KI-Topic generieren", onClick = onGenerate, testTag = "speak_discussion_generate")
        if (aiTopic != null) {
            DsPill(text = "KI-generiert", mood = DsMood.GOLD)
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
        // (Bug scan A-14, 29 Nov 2026.) The reply draft and the selected
        // perspective were remember-only and vanished on rotation/process
        // death. (progress stays remember: DiscussionProgress is not
        // saveable, and it is restored from Room by the effect above.)
        var replyText by rememberSaveable(topic?.id) { mutableStateOf("") }
        var turnPerspectiveId by rememberSaveable(topic?.id) { mutableStateOf<String?>(null) }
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
                        replyText = (replyText.trim() + " " + stem).trim()
                    }
                }
            )
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                label = { Text("Dein Beitrag zur Diskussion") },
                placeholder = { Text("Argumentiere — gern auch gegen die eigene Meinung.") },
                modifier = Modifier.fillMaxWidth().testTag("speak_discussion_reply"),
                minLines = 2
            )
            DsGlowButton(
                text = "Beitrag hinzufügen",
                onClick = {
                    val text = replyText.trim()
                    if (text.isNotEmpty()) {
                        val updated = progress.recordTurn(
                            DiscussionTurn(
                                topicId = currentTopic.id,
                                perspectiveId = turnPerspectiveId,
                                replyText = text
                            )
                        )
                        progress = updated
                        replyText = ""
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
                    }
                },
                modifier = Modifier.testTag("speak_discussion_add_turn")
            )
        }
    }
}

@Composable
private fun SimulationCard(
    aiTurn: SimulationTurn?,
    onGenerate: (String, String, String, Int, String) -> Unit
) {
    val palette = LocalVibePalette.current
    // (Bug scan A-17, 29 Nov 2026.) scenarios.first() crashed if the list
    // were ever empty; the selection is now null-tolerant.
    var selectedId by remember { mutableStateOf(SimulationEngine.scenarios.firstOrNull()?.id) }
    // (Bug scan A-14, 29 Nov 2026.) Turn position and the reply draft were
    // remember-only and vanished on rotation/process death.
    var turnIndex by rememberSaveable(selectedId) { mutableIntStateOf(0) }
    var learnerReply by rememberSaveable { mutableStateOf("") }
    val scenario = remember(selectedId) { selectedId?.let { SimulationEngine.scenario(it) } }
    val scripted = remember(scenario) { scenario?.let { SimulationEngine.turns(it) }.orEmpty() }
    val turn = aiTurn ?: scripted.getOrNull(turnIndex)
    DsCard(modifier = Modifier.testTag("speak_simulation_card")) {
        DsSectionHeader(title = "Szenario-Simulation (§20)")
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            SimulationEngine.scenarios.forEach { s ->
                Surface(
                    shape = DsShape.pill,
                    color = if (s.id == selectedId && aiTurn == null) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
                    border = BorderStroke(1.dp, if (s.id == selectedId && aiTurn == null) palette.primaryAccent else palette.borderStroke),
                    // A-03: 48 dp touch target (see discussion chips above).
                    modifier = Modifier.padding(end = DsSpace.sm).heightIn(min = 48.dp).clip(DsShape.pill).clickable { selectedId = s.id; turnIndex = 0 }
                ) {
                    Text(s.situationDe.take(28), style = MaterialTheme.typography.labelSmall,
                        color = if (s.id == selectedId && aiTurn == null) palette.primaryAccent else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp))
                }
            }
        }
        scenario?.let { s ->
            Text(s.situationDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            Text("Ziel: ${s.goalDe}", style = MaterialTheme.typography.bodySmall, color = palette.secondaryAccent)
            turn?.let { t ->
                Surface(shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp), color = palette.imprintStageSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ZUG ${t.turnNumber}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                        // No type token (28 Nov 2026): 15.sp here keeps DsReadingBody's 28.sp line height, unlike DsReadingBodyCompact (15.sp/24.sp).
                        Text("${s.character.name}: „${t.characterLineDe}“", style = DsReadingBody.copy(fontSize = 15.sp), color = palette.imprintStageText)
                        t.unexpectedDevelopmentDe?.let {
                            Text("Unerwartete Wendung: $it", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.goldAccent)
                        }
                    }
                }
                if (aiTurn != null) DsPill(text = "KI-generiert", mood = DsMood.GOLD)
            }
            OutlinedTextField(
                value = learnerReply,
                onValueChange = { learnerReply = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 3,
                label = { Text("Deine Reaktion auf Deutsch") }
            )
            DsGhostAction(
                text = "KI antwortet als ${s.character.name}",
                onClick = { onGenerate(s.situationDe, s.character.personalityDe, s.character.goalDe, turnIndex + 1, learnerReply) },
                testTag = "speak_simulation_ai"
            )
            DsGhostAction(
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
    onWordFeedback: (List<com.example.domain.engine.PronunciationDrillEngine.PhonemeWordFeedbackLite>) -> Unit = {}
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
    var answer by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<com.example.domain.engine.ReconstructionResult?>(null) }
    DsCard(modifier = Modifier.testTag("speak_listening_card")) {
        DsSectionHeader(title = "Hören (§15)")
        Text(
            "Schattenhören internalisiert die Melodie des Deutschen; Rekonstruktion prüft, ob du connected speech wirklich verstanden hast.",
            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
        )
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            listOf("Schattenhören", "Rekonstruktion", "Native Folge").forEachIndexed { idx, label ->
                Surface(
                    shape = DsShape.pill,
                    color = if (mode == idx) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
                    border = BorderStroke(1.dp, if (mode == idx) palette.primaryAccent else palette.borderStroke),
                    // A-03: 48 dp touch target (see discussion chips above).
                    modifier = Modifier.padding(end = DsSpace.sm).heightIn(min = 48.dp).clip(DsShape.pill).clickable { mode = idx }
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall,
                        color = if (mode == idx) palette.primaryAccent else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp))
                }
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
                Text(
                    "Textabdeckung $coverage% · keine Aussprachebewertung",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primaryAccent
                )
            }
        } else {
            gaps.firstOrNull()?.let { gap ->
                Text("Rekonstruiere die Lücke:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                // No type token (28 Nov 2026): 15.sp here keeps DsReadingBody's 28.sp line height, unlike DsReadingBodyCompact (15.sp/24.sp).
                Text(gap.maskedLine, style = DsReadingBody.copy(fontSize = 15.sp), color = palette.textPrimary)
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Deine Rekonstruktion") },
                    minLines = 2, maxLines = 3
                )
                DsGlowButton(
                    text = "Prüfen",
                    onClick = { result = ListeningReconstructionEngine.score(gap, answer) },
                    enabled = answer.isNotBlank(),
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
