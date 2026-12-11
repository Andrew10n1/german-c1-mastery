package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.DialogueTtsController
import com.example.audio.speedLabel
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.ui.ArenaMode
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.ExamInfoRow
import com.example.ui.ds.GlassState
import com.example.ui.ds.GlassTile
import com.example.ui.ds.HeroDecor
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveBackdrop
import com.example.ui.ds.ImmersiveButton
import com.example.ui.ds.SceneKind
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.SkillScene
import com.example.ui.ds.daylightReading
import com.example.ui.ds.daylightSerif
import com.example.ui.ds.pressScale
import com.example.ui.icons.AppIcon

/**
 * KI-Training, rebuilt on the Immersive system (4 Dec 2026, Instinct, redesign worker 1;
 * UNCOMPILED until CI). Signature scene: the spark network — the coach connects your errors. The
 * surface keeps everything the interaction tests assert (kicker "KI-TRAINING", every button text,
 * the tally, the option tags, the tutor placeholder) and every behaviour: one drill at a time with
 * instant right/wrong tile states, the explanation as a lesson (why it works + the trap note), the
 * Socratic coach asking one question and waiting. Ghost/outline actions became glass pills, the
 * drill options became glass tiles, errors read in the Bad hue.
 *
 * Earlier notes that still hold: drillGenState is only rendered when no arena session is running
 * (A-09, 29 Nov 2026); the tutor question survives rotation (A-08); per-pillar task bodies
 * (TRAIN §05, move 7) decide which field leads; listening items play the on-device TTS and reveal
 * the transcript only after the first listen.
 */
@Composable
private fun AiTrainingDrillSection(
    drillGenState: DrillGenUiState,
    arenaState: ArenaUiState,
    onGenerateDrills: () -> Unit,
    onSelectArenaOption: (Int) -> Unit,
    onSubmitArenaAnswer: () -> Unit,
    onAdvanceArena: () -> Unit,
    ac: SkillAccent
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("KI-DRILLS ZU DEINEN FEHLERN", style = DaylightLabel, color = ac.glow)
        val arena = arenaState
        when {
            // (Bug scan A-09, 29 Nov 2026.) The live quiz is checked FIRST.
            arena.mode == ArenaMode.AI_CUSTOM_DRILLS && !arena.sessionFinished -> {
                val item = arena.currentItem
                if (item == null) {
                    ImmersiveButton("Neue Übungen generieren", onGenerateDrills, "ai_training_regen_empty", primary = false, accent = ac)
                } else {
                    Text(
                        "Aufgabe ${arena.questionNumber}/${arena.totalQuestions} · ${arena.correctInSession} richtig",
                        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(2.dp))
                    // TRAIN (29 Nov 2026, §05 / move 7): the exercise type decides the layout.
                    if (item.spokenAudioText != null) {
                        ListeningTaskBody(item, ac)
                    } else {
                        when (item.pillar) {
                            C1Pillar.NOMINALISIERUNG,
                            C1Pillar.KONJUNKTIV,
                            C1Pillar.SATZGEFUEGE -> GrammarTaskBody(item, ac)
                            C1Pillar.NOMEN_VERB,
                            C1Pillar.ADJEKTIV_NOMEN,
                            C1Pillar.VERB_ADVERB -> VocabularyTaskBody(item, ac)
                            C1Pillar.MODALPARTIKELN -> ConversationTaskBody(item, ac)
                            C1Pillar.RHETORIK -> ArgumentTaskBody(item, ac)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item.options.forEachIndexed { index, option ->
                            val selected = arena.selectedOptionIndex == index
                            val revealed = arena.isSubmitted
                            val st = when {
                                revealed && index == item.correctIndex -> GlassState.Right
                                revealed && selected -> GlassState.Wrong
                                revealed -> GlassState.Dim
                                selected -> GlassState.Selected
                                else -> GlassState.Idle
                            }
                            GlassTile(
                                ('A' + index).toString(), option, st, ac,
                                { if (!revealed && !arena.isRecording && !arena.isAdvancing) onSelectArenaOption(index) },
                                "ai_training_option_$index"
                            )
                        }
                    }
                    if (arena.isSubmitted) {
                        arena.submissionError?.let {
                            Text(it, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Immersive.Bad)
                        }
                        // Feedback is a lesson, not a verdict (§3.5): WHY the correct form works,
                        // plus the trap note — why the others fail here.
                        ExamInfoRow(
                            "Warum das stimmt",
                            listOfNotNull(item.explanationDe, item.trapNote.takeIf { it.isNotBlank() }),
                            "ai_training_explanation", initiallyOpen = true
                        )
                        ImmersiveButton(
                            text = if (arena.isAdvancing) "Nächste Aufgabe wird geladen …" else "Weiter",
                            onClick = onAdvanceArena,
                            tag = "ai_training_advance",
                            accent = ac,
                            enabled = !arena.isAdvancing
                        )
                    } else if (arena.isRecording) {
                        Text("Antwort wird gespeichert …", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f))
                    } else if (arena.selectedOptionIndex != null) {
                        ImmersiveButton("Antwort prüfen", onSubmitArenaAnswer, "ai_training_check", accent = ac, enabled = !arena.isRecording)
                    }
                }
            }
            drillGenState is DrillGenUiState.Error -> {
                Text(
                    drillGenState.message,
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                    color = Immersive.Bad,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                ImmersiveButton("Erneut versuchen", onGenerateDrills, "ai_training_retry", primary = false, accent = ac)
            }
            drillGenState is DrillGenUiState.Loading -> Text(
                "Der Coach stellt deine Übungen zusammen …",
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                color = Color.White.copy(alpha = 0.75f)
            )
            drillGenState is DrillGenUiState.Idle -> {
                ImmersiveButton("Übungen generieren", onGenerateDrills, "ai_training_generate", accent = ac)
            }
            else -> {
                Text("Übungen abgeschlossen.", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp), color = Color.White)
                ImmersiveButton("Neue Übungen generieren", onGenerateDrills, "ai_training_regen_done", primary = false, accent = ac)
            }
        }
    }
}

@Composable
private fun AiTrainingTutorSection(
    tutorState: TutorStreamUiState,
    onAskCoach: (String) -> Unit,
    ac: SkillAccent
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("FRAG DEN COACH", style = DaylightLabel, color = ac.glow)
        when (val t = tutorState) {
            is TutorStreamUiState.Idle -> Unit
            is TutorStreamUiState.Loading -> Text("Der Coach denkt …", style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.75f))
            is TutorStreamUiState.Streaming -> {
                Text("DIE FRAGE DES COACHS", style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = ac.glow)
                Text(t.text, style = daylightReading(17.sp, 1.5f), color = Color.White)
            }
            is TutorStreamUiState.Success -> {
                Text("DIE FRAGE DES COACHS", style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = ac.glow)
                Text(t.text, style = daylightReading(17.sp, 1.5f), color = Color.White)
            }
            is TutorStreamUiState.Error -> Text(
                t.message,
                style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp),
                color = Immersive.Bad,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        // (Bug scan A-08, 29 Nov 2026.) The question survives rotation; the button is disabled
        // while the question is blank. The field stays an OutlinedTextField so the interaction
        // tests keep a single editable node with the placeholder as its hint.
        var question by rememberSaveable { mutableStateOf("") }
        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            modifier = Modifier.fillMaxWidth().testTag("ai_training_question"),
            placeholder = { Text("Deine Antwort …") },
            textStyle = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Immersive.Glass,
                unfocusedContainerColor = Immersive.Glass,
                focusedBorderColor = Color.White.copy(alpha = 0.35f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = ac.glow,
                focusedPlaceholderColor = Color.White.copy(alpha = 0.55f),
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.55f)
            )
        )
        ImmersiveButton(
            text = "Antworten",
            onClick = {
                if (question.isNotBlank()) {
                    onAskCoach(question.trim())
                    question = ""
                }
            },
            tag = "ai_training_answer",
            primary = false, // one primary per screen: the drill generator (11 Dec 2026)
            accent = ac,
            enabled = question.isNotBlank()
        )
    }
}

@Composable
fun AiTrainingScreen(
    drillGenState: DrillGenUiState,
    tutorState: TutorStreamUiState,
    arenaState: ArenaUiState,
    onGenerateDrills: () -> Unit,
    onAskCoach: (String) -> Unit,
    onSelectArenaOption: (Int) -> Unit,
    onSubmitArenaAnswer: () -> Unit,
    onAdvanceArena: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ac = SkillAccent.Schreiben
    Box(modifier.fillMaxSize().testTag("ai_training")) {
        ImmersiveBackdrop(ac, decor = HeroDecor.Dots) {
            Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Immersive.Glass).pressScale(onExit).testTag("ai_training_back"), contentAlignment = Alignment.Center) {
                        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Text("Zurück", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = Color.White.copy(alpha = 0.85f))
                }
                Spacer(Modifier.height(8.dp))
                // Compact header so the drill answers and the tutor field start in the first screen.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("KI-TRAINING", style = DaylightLabel, color = ac.glow)
                        Spacer(Modifier.height(4.dp))
                        Text("Trainiere deine Fehler.", style = daylightSerif(30.sp).copy(lineHeight = 33.sp), color = Color.White)
                    }
                    SkillScene(SceneKind.Ki, ac, Modifier.size(92.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Die KI schreibt Übungen zu deinen Fehlern und beantwortet deine Fragen. Alles hier ist KI-erzeugt und nicht von Menschen geprüft.",
                    style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
                    color = Color.White.copy(alpha = 0.62f), modifier = Modifier.testTag("ai_training_note")
                )
                Spacer(Modifier.height(16.dp))
                AiTrainingDrillSection(
                    drillGenState = drillGenState,
                    arenaState = arenaState,
                    onGenerateDrills = onGenerateDrills,
                    onSelectArenaOption = onSelectArenaOption,
                    onSubmitArenaAnswer = onSubmitArenaAnswer,
                    onAdvanceArena = onAdvanceArena,
                    ac = ac
                )
                Spacer(Modifier.height(20.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.15f)))
                Spacer(Modifier.height(20.dp))
                AiTrainingTutorSection(
                    tutorState = tutorState,
                    onAskCoach = onAskCoach,
                    ac = ac
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

/**
 * TRAIN per-type task bodies (29 Nov 2026, experience direction §05, move 7), restyled on the
 * Immersive palette (4 Dec 2026): kickers in the skill glow, focal text in white serif.
 */
@Composable
private fun GrammarTaskBody(item: C1QuizItem, ac: SkillAccent) {
    Text(item.archetype.labelDe, style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = ac.glow)
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.7f))
    }
    Text(item.promptDe, style = daylightSerif(24.sp, lineHeightEm = 1.25f), color = Color.White)
}

@Composable
private fun VocabularyTaskBody(item: C1QuizItem, ac: SkillAccent) {
    Text(item.pillar.shortLabel, style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = ac.glow)
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = daylightSerif(24.sp, lineHeightEm = 1.25f), color = Color.White)
        Text(item.promptDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp), color = Color.White.copy(alpha = 0.8f))
    } else {
        Text(item.promptDe, style = daylightSerif(24.sp, lineHeightEm = 1.25f), color = Color.White)
    }
}

@Composable
private fun ConversationTaskBody(item: C1QuizItem, ac: SkillAccent) {
    Text(item.pillar.shortLabel, style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = ac.glow)
    Text(item.promptDe, style = daylightSerif(24.sp, lineHeightEm = 1.25f), color = Color.White)
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = daylightReading(17.sp, 1.5f), color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
private fun ArgumentTaskBody(item: C1QuizItem, ac: SkillAccent) {
    Text(item.pillar.shortLabel, style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = ac.glow)
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp), color = Color.White)
    }
    Text(item.promptDe, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp), color = Color.White)
}

@Composable
private fun ListeningTaskBody(item: C1QuizItem, ac: SkillAccent) {
    // Same on-device TTS pattern as the session's unit dialogue: local German voice, labelled as
    // synthetic, replay + speed steps, released on dispose.
    val context = LocalContext.current
    val dialogueTts = remember(context) { DialogueTtsController(context) }
    DisposableEffect(dialogueTts) {
        onDispose { dialogueTts.release() }
    }
    // The transcript stays hidden until the learner has listened once.
    var heard by rememberSaveable { mutableStateOf(false) }
    val spoken = item.spokenAudioText.orEmpty()
    Text(C1SkillDomain.LISTENING.labelDe, style = DaylightLabel.copy(fontWeight = FontWeight.Bold), color = ac.glow)
    Text(
        "Synthetische Stimme · lokale Sprachausgabe, offline und kostenlos",
        style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp),
        color = Color.White.copy(alpha = 0.7f)
    )
    Spacer(Modifier.height(4.dp))
    ImmersiveButton(
        text = if (dialogueTts.isSpeaking) "Vorlesen … (Stoppen)" else "Anhören",
        onClick = {
            if (dialogueTts.isSpeaking) dialogueTts.stop()
            else {
                dialogueTts.speak(spoken)
                heard = true
            }
        },
        tag = "listening_play",
        primary = false,
        accent = ac
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ImmersiveButton("Wiederholen", { dialogueTts.replay() }, "listening_replay", Modifier.weight(1f), primary = false, accent = ac)
        ImmersiveButton("Tempo: ${speedLabel(dialogueTts.speed)}", { dialogueTts.cycleSpeed() }, "listening_speed", Modifier.weight(1f), primary = false, accent = ac)
    }
    dialogueTts.errorMessage?.let { message ->
        Text(message, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 14.sp), color = Color.White.copy(alpha = 0.8f))
    }
    if (heard) {
        Text(spoken, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp), color = Color.White)
    }
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = DaylightLabel.copy(letterSpacing = 0.sp, fontWeight = FontWeight.Normal, fontSize = 13.sp), color = Color.White.copy(alpha = 0.7f))
    }
    Text(item.promptDe, style = daylightSerif(24.sp, lineHeightEm = 1.25f), color = Color.White)
}
