package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.engine.DailySessionBeat
import com.example.audio.HybridC1AudioController
import com.example.ui.components.PodcastPlayerCard
import com.example.ui.components.TappableGermanText
import com.example.ui.components.InteractiveExercise
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsSpace
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

internal fun missionHasAudioSource(mission: AuthenticListeningMission): Boolean =
    com.example.audio.PodcastFeedCatalog.feedForId(mission.podcastFeedId) != null ||
        (mission.transcriptOrigin == "AI_GENERATED" && mission.transcriptDe.isNotBlank())

/** Notes help the learner listen again. They are never sent to an evaluator or written to the evidence ledger. */
@Composable
internal fun ListeningNotebook(note: String, onNoteChange: (String) -> Unit, hasAudioSource: Boolean) {
    val palette = LocalVibePalette.current
    Column(Modifier.fillMaxWidth().testTag("listening_notebook"), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        Text("Deine Notizen", style = com.example.ui.ds.daylightSerif(26.sp), color = palette.textPrimary,
            modifier = Modifier.semantics { heading() })
        Text(if (hasAudioSource) "Was hast du verstanden? Halte Namen, Zahlen und Argumente fest." else "Halte offene Fragen und neue Wörter fest.",
            style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        OutlinedTextField(
            value = note,
            onValueChange = { onNoteChange(it.take(2_000)) },
            modifier = Modifier.fillMaxWidth().testTag("listening_notebook_input"),
            minLines = 3, maxLines = 8,
            label = { Text("Stichpunkte") },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.elevatedSurface, unfocusedContainerColor = palette.elevatedSurface,
                focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary,
                focusedLabelColor = palette.primaryAccent, unfocusedLabelColor = palette.textSecondary
            )
        )
        Text("Für diese Übung · keine Bewertung", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
            modifier = Modifier.testTag("listening_notebook_unscored"))
    }
}

@Composable
internal fun MediaBeatAudioSection(
    mission: AuthenticListeningMission,
    phase: Int,
    pillarColor: Color,
    audioController: HybridC1AudioController?,
    onWordTapped: (String, String, String, String?) -> Unit,
    savedVocabularyWords: List<String>
) {
    val palette = LocalVibePalette.current
    val publisherFeed = com.example.audio.PodcastFeedCatalog.feedForId(mission.podcastFeedId) != null
    val synthetic = mission.transcriptOrigin == "AI_GENERATED" && mission.transcriptDe.isNotBlank()
    if (audioController != null && publisherFeed) {
        PodcastPlayerCard(
            mission = com.example.domain.model.asLiveMediaMission(mission),
            audioController = audioController,
            onWordTapped = onWordTapped,
            showTranscript = phase >= 3,
            scrollableContent = false,
            highlightedWords = savedVocabularyWords
        )
        Text(
            "Folge und Titel stammen aus dem Feed. Ein Transkript liegt nur vor, wenn der Anbieter eines veröffentlicht. Selbstkontrolle, kein bewerteter Hörtest.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            // 28 Nov 2026 (worker A): bare over the stage backdrop;
            // the opaque pill makes it 5.53:1 instead of 1.60:1 at
            // the top.
            modifier = Modifier
                .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    } else {
        // No real feed: offer AI-generated speech from the (fictional)
        // transcript so the learner can still listen, then tap words in
        // the transcript for translation + vocab saving. Honest label.
        if (audioController != null && synthetic) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(palette.visualStyle.largeRadiusDp.dp),
                color = palette.elevatedSurface,
                border = null
            ) {
                Column(modifier = Modifier.padding(DsSpace.md), verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text("KI-HÖRBEISPIEL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    Text(
                        "Dieses Hörbeispiel ist eine KI-Stimme aus einem fiktiven Übungstext – kein echter Rundfunkbeitrag.",
                        style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
                    )
                    BeatPrimary(
                        text = if (audioController.activeKey?.startsWith("mis_") == true && audioController.isPlaying)
                            "KI-Stimme stoppen" else "KI-Stimme abspielen",
                        onClick = { audioController.speakMissionTranscript(mission.transcriptDe, mission.id) },
                        mood = DsMood.PRIMARY
                    )
                    if (audioController.isLoading && audioController.activeKey?.startsWith("mis_") == true) {
                        Text("KI-Stimme wird erzeugt …", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    audioController.errorMessage?.takeIf { audioController.activeKey?.startsWith("mis_") == true }?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
                    }
                    if (audioController.activeKey?.startsWith("mis_") == true && audioController.durationMs > 0) {
                        LinearProgressIndicator(
                            progress = (audioController.positionMs.toFloat() / audioController.durationMs).coerceIn(0f, 1f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        // 28 Nov 2026 (worker A): these instructions were bare over
        // the stage backdrop; the opaque pill makes them 12.53:1
        // (textPrimary on elevatedSurface) instead of 3.62:1 at the
        // top of the stage (scrim 0.55).
        if (!synthetic && !publisherFeed && phase < 3) {
            Text("Für diese Aufgabe ist keine Aufnahme verfügbar.", style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary, modifier = Modifier.testTag("listening_audio_unavailable"))
            return
        }
        when (phase) {
            0 -> Text("Hör zuerst blind: Thema, Sprecherrolle, drei Belege und Unsicherheiten.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            1 -> Unit // the parent mounts the same notebook for publisher, synthetic, and unavailable sources
            2 -> Text("Antworte jetzt laut – ohne Vorlage. Erst im nächsten Schritt zeigst du dir das Transkript.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            else -> {
                if (mission.transcriptDe.isBlank() || (!synthetic && mission.transcriptOrigin != "PUBLISHER")) {
                    Text("Kein bestätigtes Transkript verfügbar.", style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary, modifier = Modifier.testTag("listening_transcript_unavailable"))
                    return
                }
                TappableGermanText(
                    text = mission.transcriptDe,
                    onWordTapped = { word, sentence -> onWordTapped(word, sentence, mission.title, null) },
                    style = DsReadingBody,
                    color = palette.textPrimary
                )
                // 6 Dec 2026 (Instinct, owner audit): 16 bundled media missions ship with
                // empty comprehensionProbes. Without a label they masquerade as complete
                // listening missions; the caption keeps them honest discovery-only listens.
                emptyProbesMediaLabel(mission.comprehensionProbes.size)?.let { label ->
                    Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                mission.comprehensionProbes.forEach { probe ->
                    MediaProbeCard(probe = probe, pillarColor = pillarColor)
                }
            }
        }
    }
}

@Composable
internal fun renderVisualTransferBeat(
    beat: DailySessionBeat,
    pillarColor: Color,
    onSelfCheck: (Boolean) -> Unit = {},
    onComplete: () -> Unit
) {
    val exercise = beat.personalizedExercise
    // Real authored data only: the retrieval target, else the expected-response notes.
    val model = exercise?.delayedRetrievalTarget?.takeIf { it.isNotBlank() }
        ?: exercise?.expectedResponseCharacteristics?.filter { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }?.joinToString("\n") { "\u2022 $it" }
    VisualTransferRecall(
        key = beat.id,
        promptDe = exercise?.promptDe?.takeIf { it.isNotBlank() } ?: "Wende das Gelernte in einem neuen Kontext an.",
        modelAnswerDe = model,
        onSelfCheck = onSelfCheck,
        onComplete = onComplete
    )
}

/**
 * Recall input (Practised, not Assessed): the learner types from memory, optionally reveals the
 * authored model answer, then marks "Sitzt" or "Noch unsicher". [onComplete] fires only after a
 * non-blank response; the self-check is the learner's own mark, never an evaluation.
 */
@Composable
internal fun VisualTransferRecall(
    key: String,
    promptDe: String,
    modelAnswerDe: String?,
    onSelfCheck: (Boolean) -> Unit,
    onComplete: () -> Unit
) {
    val palette = LocalVibePalette.current
    var response by rememberSaveable(key) { mutableStateOf("") }
    var revealed by rememberSaveable(key) { mutableStateOf(false) }
    val answered = response.isNotBlank()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DsSpace.lg, vertical = DsSpace.xxl),
        verticalArrangement = Arrangement.spacedBy(DsSpace.lg)
    ) {
        Text(
            "ABRUFEN",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
            color = palette.primaryAccent
        )
        Text(promptDe, style = DsArticleTitle, color = palette.textPrimary)
        OutlinedTextField(
            value = response,
            onValueChange = { response = it },
            modifier = Modifier.fillMaxWidth().height(140.dp).testTag("transfer_input"),
            enabled = !revealed,
            placeholder = { Text("Aus dem Gedächtnis …", color = palette.textSecondary) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = com.example.ui.ds.Immersive.Surface1,
                unfocusedContainerColor = com.example.ui.ds.Immersive.Surface1,
                disabledContainerColor = com.example.ui.ds.Immersive.Surface1,
                focusedBorderColor = com.example.ui.ds.Immersive.Violet,
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                disabledBorderColor = Color.White.copy(alpha = 0.08f),
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                disabledTextColor = palette.textPrimary,
                cursorColor = com.example.ui.ds.Immersive.Violet
            )
        )
        if (!revealed) {
            BeatPrimary(
                text = if (modelAnswerDe != null) "Musterantwort zeigen" else "Fertig",
                onClick = {
                    if (modelAnswerDe != null) {
                        revealed = true
                    } else {
                        onComplete()
                    }
                },
                enabled = answered,
                testTag = "transfer_reveal_btn"
            )
        } else if (modelAnswerDe != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(com.example.ui.ds.Immersive.Surface1)
                    .padding(DsSpace.md)
                    .testTag("transfer_model_answer"),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                Text("MUSTERANTWORT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                Text(modelAnswerDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            }
            Text("Wie nah warst du?", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                BeatGhost(
                    text = "Noch unsicher",
                    onClick = { onSelfCheck(false); onComplete() },
                    modifier = Modifier.weight(1f),
                    testTag = "transfer_check_unsure"
                )
                BeatPrimary(
                    text = "Sitzt",
                    onClick = { onSelfCheck(true); onComplete() },
                    modifier = Modifier.weight(1f),
                    testTag = "transfer_check_ok"
                )
            }
        }
    }
}


/** Honest caption for missions without comprehension questions; null when probes exist. */
internal fun emptyProbesMediaLabel(probeCount: Int): String? =
    if (probeCount > 0) null
    else "Hören ohne Quiz: Für diese Folge liegen noch keine Verständnisfragen vor."

@Composable
private fun MediaProbeCard(probe: com.example.domain.model.C1QuizItem, pillarColor: Color) {
    val palette = LocalVibePalette.current
    var selected by rememberSaveable(probe.id) { mutableStateOf<Int?>(null) }
    // Feedback is a lesson, not a verdict (directive §3.5, 29 Nov 2026):
    // correct → the explanation is framed as the WHY; incorrect → the
    // correct form is named and the learner's pick is marked (letter
    // prefixes); difficult → after a wrong pick a first-letter scaffold
    // appears without revealing the answer, and the learner may retry
    // (selection is local only; no evidence is recorded here).
    val wrongPick = selected != null && selected != probe.correctIndex
    val scaffold = if (wrongPick) {
        probe.options.getOrNull(probe.correctIndex)?.firstOrNull()?.let { first ->
            "Tipp: Die richtige Antwort beginnt mit „$first“ — lies den Satz noch einmal und achte auf die Struktur."
        }
    } else null
    Box(modifier = Modifier.fillMaxWidth()) {
        InteractiveExercise(
            prompt = probe.promptDe,
            options = probe.options,
            correctIndex = probe.correctIndex,
            selectedIndex = selected,
            explanation = probe.explanationDe.takeIf { it.isNotBlank() },
            subtitle = scaffold,
            lockAfterSelection = false,
            showOutcomeIcons = true,
            showLetterPrefixes = true,
            correctMessagePrefix = "Warum das stimmt · ",
            wrongMessagePrefix = "Nicht ganz · Richtig ist: „${probe.options.getOrNull(probe.correctIndex) ?: ""}“ · ",
            kickerColor = pillarColor,
            onSelect = { selected = it },
            modifier = Modifier.padding(DsSpace.lg)
        )
    }
}
