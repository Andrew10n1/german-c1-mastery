package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.DialogueTtsController
import com.example.domain.model.C1Pillar
import com.example.domain.model.C1QuizItem
import com.example.domain.model.C1SkillDomain
import com.example.ui.ArenaMode
import com.example.ui.ArenaUiState
import com.example.ui.DrillGenUiState
import com.example.ui.TutorStreamUiState
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsScreen
import com.example.ui.ds.DsScreenHeader
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily
import com.example.ui.theme.VibePalette
import com.example.audio.speedLabel

/**
 * KI-Training (wired 25 Nov 2026): surfaces the previously unreachable
 * ViewModel capabilities — AI custom drills (`generateAdaptiveAiDrills` +
 * the arena answer flow), the Socratic tutor stream (`askSocraticCoach`),
 * and visible recording errors — behind one learner-facing panel.
 *
 * 29 Nov 2026 (lane D): the visual-pass DsScreen change passed
 * `modifier = modifier` to [DsScreen] without declaring a `modifier`
 * parameter, so the file did not compile at HEAD `a7ac5317` (unresolved
 * reference `:50`). The parameter is now declared (defaulted, so the
 * existing call site is unaffected).
 *
 * Redesign 29 Nov 2026 (W6a, directive §3.5): Üben rules — one task, one
 * focus; feedback as a lesson, not a verdict (correct → WHY it works;
 * wrong → the linguistic difference). Sprechen rules where the coach is
 * conversational: the Socratic coach asks ONE question at a time and
 * waits; it does not lecture in a bubble. [TutorStreamUiState] holds a
 * single current turn (no turn history exists), so there is no chat wall
 * to delete — the change is presentational: one focused coach turn as
 * the centrepiece, the answer field beneath it, waiting.
 *
 * Visual-first de-text (29 Nov 2026): the two glass cards are gone — the
 * drills and the tutor are open sections separated by one quiet rule, the
 * way the Dweller/NatGeo references compose (imagery and one focal element
 * lead, no card dashboard). Cut: the header subtitle (it restated the
 * section header), the idle drills intro paragraph, and the "Frag den
 * Coach" paragraph (the header + input + button already say what to do).
 * Kept verbatim: the German prompt, the options, the "WARUM DAS STIMMT"
 * explanation, the coach's question, every button. Error strings are
 * capped at two lines (presentational only — the message itself, and the
 * underlying English-AI-error bug, belong to another lane).
 *
 * Entdecken resources lane (29 Nov 2026): the back control moved from a
 * bare centred word at the bottom to a chevron + "Zurück" at the top
 * (study-card pattern), fixing the device-reported GAP-1 rendering.
 *
 * TRAIN (experience direction §05, move 7, 29 Nov 2026): one template no
 * longer governs all drills. The arena item now renders through a
 * per-type switch on [C1QuizItem.pillar] — grammar shows the linguistic
 * transformation (archetype kicker + gap sentence, context as a quiet
 * source line), vocabulary shows retrieval in context (the context leads
 * large, the prompt follows as the retrieval question), speaking/
 * pragmatics shows the conversation (the turn leads, the situation
 * follows), rhetoric shows the document (the passage in body text, the
 * prompt as the argument decision). Only the shared shell is common
 * chrome: the tally, the options, check/advance, and the feedback block.
 * The feedback block now also renders the item's `trapNote` — the
 * "why the others don't work" note the banks already author per item
 * (bank + AI drills both carry it; `GeminiC1Service` requires it) and
 * that no screen rendered before. No new exercise types, no new data,
 * no new German strings: kickers are `archetype.labelDe` /
 * `pillar.shortLabel`, both repo strings.
 */
@Composable
private fun AiTrainingDrillSection(
    drillGenState: DrillGenUiState,
    arenaState: ArenaUiState,
    onGenerateDrills: () -> Unit,
    onSelectArenaOption: (Int) -> Unit,
    onSubmitArenaAnswer: () -> Unit,
    onAdvanceArena: () -> Unit,
    onOpenApiKeySetup: () -> Unit,
    palette: VibePalette
) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsSectionHeader(title = "KI-DRILLS ZU DEINEN FEHLERN")
            // Generation status drives the section; the quiz itself comes from arenaState
            // (generateAdaptiveAiDrills hands its items to startArenaSession).
            val arena = arenaState
            when {
                // (Bug scan A-09, 29 Nov 2026.) The live quiz is checked
                // FIRST: drillGenState used to be checked before the arena,
                // so a (re-)generation while a quiz was in progress hid the
                // live quiz behind a loading line. Error/Loading/Idle only
                // render when no session is running.
                arena.mode == ArenaMode.AI_CUSTOM_DRILLS && !arena.sessionFinished -> {
                    val item = arena.currentItem
                    if (item == null) {
                        DsGhostAction(text = "Neue Drills generieren", onClick = onGenerateDrills)
                    } else {
                        Text(
                            "Aufgabe ${arena.questionNumber}/${arena.totalQuestions} · ${arena.correctInSession} richtig",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentFor(DsMood.PRIMARY)
                        )
                        // TRAIN (29 Nov 2026, §05 / move 7): the exercise
                        // type decides the layout — one template must not
                        // govern all of them. The switch reads the item's
                        // own pillar; the options, the check/advance
                        // buttons and the feedback block below are the
                        // shared shell, identical for every type.
                        // TRAIN (29 Nov 2026, lane 3a): audio first when the
                        // item carries spoken text — Hörverstehen diagnostic
                        // items bring `spokenAudioText` from the bundle
                        // (RepoBundleLoader); the layout plays it with the
                        // on-device TTS and reveals the transcript only
                        // after the first listen. No invented audio: the
                        // text is authored bundle data, the voice is the
                        // device's own TTS.
                        if (item.spokenAudioText != null) {
                            ListeningTaskBody(item)
                        } else {
                            when (item.pillar) {
                                C1Pillar.NOMINALISIERUNG,
                                C1Pillar.KONJUNKTIV,
                                C1Pillar.SATZGEFUEGE -> GrammarTaskBody(item)
                                // D7 (29 Nov 2026): the two collocation
                                // pillars fell through the switch and
                                // rendered no task body at all — they are
                                // vocabulary, same retrieval-in-context
                                // layout as NOMEN_VERB.
                                C1Pillar.NOMEN_VERB,
                                C1Pillar.ADJEKTIV_NOMEN,
                                C1Pillar.VERB_ADVERB -> VocabularyTaskBody(item)
                                C1Pillar.MODALPARTIKELN -> ConversationTaskBody(item)
                                C1Pillar.RHETORIK -> ArgumentTaskBody(item)
                            }
                        }
                        item.options.forEachIndexed { index, option ->
                            val selected = arena.selectedOptionIndex == index
                            val revealed = arena.isSubmitted
                            val mood = when {
                                revealed && index == item.correctIndex -> DsMood.SUCCESS
                                revealed && selected -> DsMood.DANGER
                                else -> DsMood.NEUTRAL
                            }
                            if (mood == DsMood.NEUTRAL) {
                                DsGhostAction(
                                    text = option,
                                    onClick = { if (!revealed && !arena.isRecording && !arena.isAdvancing) onSelectArenaOption(index) }
                                )
                            } else {
                                Text(
                                    (if (mood == DsMood.SUCCESS) "✓ " else "✗ ") + option,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (mood == DsMood.SUCCESS) palette.tertiaryAccent else palette.warningRed
                                )
                            }
                        }
                        if (arena.isSubmitted) {
                            arena.submissionError?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.warningRed
                                )
                            }
                            // Feedback is a lesson, not a verdict (§3.5): the
                            // explanation says WHY the correct form works, in
                            // the sentence's own terms — the ✓/✗ marking above
                            // already shows the learner's form against the
                            // correct one. The trap note says why the other
                            // options fail here (§05: "warum die anderen
                            // Möglichkeiten hier nicht funktionieren") — it
                            // is authored per item in the banks and required
                            // of AI drills, and was never rendered before.
                            Text(
                                "WARUM DAS STIMMT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentFor(DsMood.PRIMARY)
                            )
                            Text(item.explanationDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            if (item.trapNote.isNotBlank()) {
                                Text(item.trapNote, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            DsGlowButton(
                                text = if (arena.isAdvancing) "Nächste Aufgabe wird geladen …" else "Weiter",
                                onClick = onAdvanceArena,
                                mood = DsMood.PRIMARY,
                                enabled = !arena.isAdvancing
                            )
                        } else if (arena.isRecording) {
                            Text("Antwort wird gespeichert …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        } else if (arena.selectedOptionIndex != null) {
                            DsGlowButton(text = "Antwort prüfen", onClick = onSubmitArenaAnswer, mood = DsMood.PRIMARY, enabled = !arena.isRecording)
                        }
                    }
                }
                drillGenState is DrillGenUiState.Error -> {
                    Text(
                        drillGenState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warningRed,
                        maxLines = adaptiveMaxLines(2),
                        overflow = TextOverflow.Ellipsis
                    )
                    if (drillGenState.needsApiKey) {
                        DsGhostAction(text = "Schlüssel einrichten", onClick = onOpenApiKeySetup)
                    } else {
                        DsGhostAction(text = "Erneut versuchen", onClick = onGenerateDrills)
                    }
                }
                drillGenState is DrillGenUiState.Loading -> Text(
                    "Der Coach stellt deine Übungen zusammen …",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                drillGenState is DrillGenUiState.Idle -> {
                    DsGlowButton(text = "Drills generieren", onClick = onGenerateDrills, mood = DsMood.PRIMARY)
                }
                else -> {
                    Text("Drills abgeschlossen.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    DsGhostAction(text = "Neue Drills generieren", onClick = onGenerateDrills)
                }
            }
        }

        // One quiet rule between the two sections — no second box.
        HorizontalDivider(color = palette.textSecondary.copy(alpha = 0.15f))

        // ---- Socratic tutor ----
        // §3.5 (29 Nov 2026, W6a): one question at a time, and the coach
        // waits. The coach's current turn is the centrepiece — a single
        // question to answer, not a lecture in a bubble — and the input
        // beneath it is the learner's answer, not a chat box. The state
        // holds one turn only, so nothing scrolls away into a history.
}

@Composable
private fun AiTrainingTutorSection(
    tutorState: TutorStreamUiState,
    onAskCoach: (String) -> Unit,
    onOpenApiKeySetup: () -> Unit,
    palette: VibePalette
) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsSectionHeader(title = "FRAG DEN COACH")
            when (val t = tutorState) {
                // No intro paragraph: the header, the input and the button
                // already say what to do. (Visual-first de-text, 29 Nov 2026.)
                is TutorStreamUiState.Idle -> Unit
                is TutorStreamUiState.Loading -> Text("Der Coach denkt …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                is TutorStreamUiState.Streaming -> {
                    Text(
                        "DIE FRAGE DES COACHS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(t.text, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = SpectralReadingFamily), color = palette.textPrimary)
                }
                is TutorStreamUiState.Success -> {
                    Text(
                        "DIE FRAGE DES COACHS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(t.text, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = SpectralReadingFamily), color = palette.textPrimary)
                }
                is TutorStreamUiState.Error -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text(
                        t.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warningRed,
                        maxLines = adaptiveMaxLines(2),
                        overflow = TextOverflow.Ellipsis
                    )
                    if (t.needsApiKey) {
                        DsGhostAction(text = "Schlüssel einrichten", onClick = onOpenApiKeySetup)
                    }
                }
            }
            // (Bug scan A-08, 29 Nov 2026.) The question was plain
            // remember, so rotation discarded a half-typed question.
            var question by rememberSaveable { mutableStateOf("") }
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Deine Antwort …") },
                textStyle = MaterialTheme.typography.bodyMedium
            )
            // (Bug scan A-08, 29 Nov 2026.) The button was always enabled
            // and fired a coach request with a blank question. It is
            // disabled while the question is blank (the guard in onClick
            // is belt-and-braces).
            DsGlowButton(
                text = "Antworten",
                onClick = {
                    if (question.isNotBlank()) {
                        onAskCoach(question.trim())
                        question = ""
                    }
                },
                mood = DsMood.PRIMARY,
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
    onOpenApiKeySetup: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalVibePalette.current
    // 29 Nov 2026 (visual pass, worker E): DsScreen scaffold — capped measure,
    // section rhythm and ambient backdrop like the other hub screens. The
    // kicker keeps the "KI-TRAINING" label the interaction tests assert.
    DsScreen(modifier = modifier) {
        // (KI-Training, 29 Nov 2026 — device feedback.) The back control
        // was a bare centred word at the bottom of the screen
        // (DsGhostAction is text-only). Proper back control: arrow +
        // label, top-left, same pattern as the study card; the bottom
        // ghost is deleted. (Entdecken resources lane; kept by TRAIN.)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DsIconAction(
                icon = AppIcon.CHEVRON_LEFT,
                contentDescription = "Zurück",
                onClick = onExit,
                size = 44.dp
            )
            Text(
                text = "Zurück",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary
            )
        }

        DsScreenHeader(
            kicker = "KI-Training",
            title = "Trainiere deine Fehler."
        )

        // ---- AI drills ----
        // No card: one open section, the German prompt as the focal element.
        AiTrainingDrillSection(
            drillGenState = drillGenState,
            arenaState = arenaState,
            onGenerateDrills = onGenerateDrills,
            onSelectArenaOption = onSelectArenaOption,
            onSubmitArenaAnswer = onSubmitArenaAnswer,
            onAdvanceArena = onAdvanceArena,
            onOpenApiKeySetup = onOpenApiKeySetup,
            palette = palette
        )
        AiTrainingTutorSection(
            tutorState = tutorState,
            onAskCoach = onAskCoach,
            onOpenApiKeySetup = onOpenApiKeySetup,
            palette = palette
        )
    }
}

/**
 * TRAIN per-type task bodies (29 Nov 2026, experience direction §05,
 * move 7). Each renders the SAME item fields in a different composition —
 * the field that leads, and the role the context plays, is what makes the
 * type. No new data, no new strings: kickers are the item's own
 * `archetype.labelDe` / `pillar.shortLabel`.
 *
 * The discriminator is [C1QuizItem.pillar], the exercise-type data the
 * engine already carries (bank items and AI drills alike — AI drills are
 * generated per target pillar + archetype). Listening is the exception:
 * items that carry [C1QuizItem.spokenAudioText] (Hörverstehen diagnostic
 * items, from the bundle) render the audio-first [ListeningTaskBody]
 * instead of their pillar layout — the spoken text is played with the
 * on-device TTS and shown as a transcript only after the first listen.
 * 29 Nov 2026 (lane 3a) SUPERSEDES the earlier "no listening layout"
 * note: the field did exist in the bundle (`spokenAudioText`) and the
 * loader flattened it into the context snippet; it is now preserved as
 * its own field. The shared shell (tally, options, check/advance,
 * feedback) stays in [AiTrainingScreen] and is identical for every type.
 */
@Composable
private fun GrammarTaskBody(item: C1QuizItem) {
    val palette = LocalVibePalette.current
    // The linguistic transformation: the archetype names what is trained
    // ("Kasus & Rektion"), the gap sentence is the focal element, the
    // context is only a quiet source line above it.
    Text(
        item.archetype.labelDe,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.accentFor(DsMood.PRIMARY)
    )
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
    // One task, one focus (§3.5): the German prompt is the centrepiece.
    Text(
        item.promptDe,
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily),
        color = palette.textPrimary
    )
}

@Composable
private fun VocabularyTaskBody(item: C1QuizItem) {
    val palette = LocalVibePalette.current
    // Retrieval in context: the context is the cue and leads large — the
    // learner retrieves the expression FROM it — and the prompt follows
    // as the retrieval question. If an item carries no context, the
    // prompt itself leads at the same scale.
    Text(
        item.pillar.shortLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.accentFor(DsMood.PRIMARY)
    )
    if (item.contextSnippet.isNotBlank()) {
        Text(
            item.contextSnippet,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily),
            color = palette.textPrimary
        )
        Text(item.promptDe, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    } else {
        Text(
            item.promptDe,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily),
            color = palette.textPrimary
        )
    }
}

@Composable
private fun ConversationTaskBody(item: C1QuizItem) {
    val palette = LocalVibePalette.current
    // Expression and conversation: the turn to say leads, and the
    // situation it lands in follows as a full line beneath it — the
    // screen reads as an exchange, turn first, situation second.
    Text(
        item.pillar.shortLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.accentFor(DsMood.PRIMARY)
    )
    Text(
        item.promptDe,
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily),
        color = palette.textPrimary
    )
    if (item.contextSnippet.isNotBlank()) {
        Text(
            item.contextSnippet,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = SpectralReadingFamily),
            color = palette.textSecondary
        )
    }
}

@Composable
private fun ArgumentTaskBody(item: C1QuizItem) {
    val palette = LocalVibePalette.current
    // The document: the passage reads in body text (a document is read,
    // not displayed), and the prompt follows as the argument decision in
    // a bold line beneath it.
    Text(
        item.pillar.shortLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.accentFor(DsMood.PRIMARY)
    )
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }
    Text(
        item.promptDe,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.textPrimary
    )
}

@Composable
private fun ListeningTaskBody(item: C1QuizItem) {
    val palette = LocalVibePalette.current
    // Same on-device TTS pattern as the session's unit dialogue
    // (VisualSessionBeat): local German voice, labelled as synthetic,
    // replay + three speed steps, released on dispose.
    val context = LocalContext.current
    val dialogueTts = remember(context) { DialogueTtsController(context) }
    DisposableEffect(dialogueTts) {
        onDispose { dialogueTts.release() }
    }
    // The transcript stays hidden until the learner has listened once —
    // the exercise is comprehension from audio, not reading.
    var heard by rememberSaveable { mutableStateOf(false) }
    val spoken = item.spokenAudioText.orEmpty()
    Text(
        C1SkillDomain.LISTENING.labelDe,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.accentFor(DsMood.PRIMARY)
    )
    Text(
        "Synthetische Stimme · lokale Sprachausgabe, offline und kostenlos",
        style = MaterialTheme.typography.labelSmall,
        color = palette.textSecondary
    )
    DsGhostAction(
        text = if (dialogueTts.isSpeaking) "Vorlesen … (Stoppen)" else "Anhören",
        onClick = {
            if (dialogueTts.isSpeaking) dialogueTts.stop()
            else {
                dialogueTts.speak(spoken)
                heard = true
            }
        },
        testTag = "listening_play"
    )
    DsGhostAction(
        text = "Wiederholen",
        onClick = { dialogueTts.replay() },
        testTag = "listening_replay"
    )
    DsGhostAction(
        text = "Tempo: ${speedLabel(dialogueTts.speed)}",
        onClick = { dialogueTts.cycleSpeed() },
        testTag = "listening_speed"
    )
    dialogueTts.errorMessage?.let { message ->
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
    if (heard) {
        Text(
            spoken,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary
        )
    }
    if (item.contextSnippet.isNotBlank()) {
        Text(item.contextSnippet, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }
    // One task, one focus (§3.5): the prompt is the question to answer
    // from what was heard.
    Text(
        item.promptDe,
        style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily),
        color = palette.textPrimary
    )
}
