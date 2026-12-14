package com.example.ui.components.visuallearning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.data.settings.PodcastSpeedPrefs
import com.example.data.settings.podcastDataStore
import kotlinx.coroutines.launch
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.HybridC1AudioController
import com.example.domain.model.AuthenticListeningMission
import com.example.domain.model.PersonalizedExercise
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsIconChip
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsShape
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.components.formatPlaybackTimeMs
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.contentColorOnAccent

/**
 * Visual listening support (MASTER-SPEC §11.4 / §15).
 *
 * The session player already gates the full transcript behind its own
 * Blindhören → Notizen → Antworten → Transkript phases
 * (VisualSessionBeat.renderVisualMediaBeat); this file adds the visual
 * structure around it and never replaces that gate:
 *
 * - speaker / context identification BEFORE playback,
 * - listening focus cues (what to listen for) BEFORE playback,
 * - selective transcript reveal: every segment stays hidden until the
 *   learner chooses to reveal that segment — nothing here gives away
 *   answers before the activity,
 * - a key-phrase strip that appears only AFTER the listening attempt,
 * - replay controls wired to the existing [HybridC1AudioController]
 *   (pause / resume / ±15 s seek / speed). No new player is invented.
 *
 * All content comes from the caller's data classes. Nothing is hard-coded
 * except generic German UI labels.
 */

/** One identified voice in the audio. Only from data — never invented. */
data class ListeningSpeaker(
    val name: String,
    val roleDe: String
)

/** One thing to listen for, shown BEFORE playback starts. */
data class ListeningFocusCue(
    val labelDe: String,
    val detailDe: String
)

/**
 * One revealable transcript chunk.
 * [speakerLabel] is blank when the source does not attribute the chunk to a
 * named speaker; the UI then labels it "Abschnitt n" instead of inventing
 * a speaker.
 */
data class ListeningTranscriptSegment(
    val id: String,
    val speakerLabel: String,
    val textDe: String,
    val startSec: Int = 0,
    val endSec: Int = 0
)

/**
 * Everything [ListeningSupportCard] renders, built from a mission or an
 * exercise by the factories below. [speakers] is empty when the source does
 * not name its speakers; [speakerCount] / [voiceVarietyDe] still describe
 * the audio honestly in that case.
 */
data class ListeningSupportData(
    val sourceName: String,
    val title: String,
    val contextDe: String,
    val speakers: List<ListeningSpeaker>,
    val speakerCount: Int,
    val voiceVarietyDe: String,
    val listeningConditionsDe: String,
    val spokenFeaturesDe: String,
    val focusCues: List<ListeningFocusCue>,
    val keyPhrases: List<String>,
    val segments: List<ListeningTranscriptSegment>,
    val isAuthenticAudio: Boolean,
    val transcriptOrigin: String
)

/**
 * Split a transcript into revealable chunks of at most [wordsPerSegment]
 * words. Pure: split points are word boundaries only, no sentence is
 * reworded and no text is added.
 */
fun splitTranscriptIntoSegments(transcript: String, wordsPerSegment: Int = 25): List<String> {
    val words = transcript.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty() || wordsPerSegment <= 0) return emptyList()
    return words.chunked(wordsPerSegment).map { it.joinToString(" ") }
}

/** Key phrases are visible only after the listening attempt. Before that, none. */
fun keyPhrasesAfterAttempt(attempted: Boolean, phrases: List<String>): List<String> =
    if (attempted) phrases else emptyList()

/**
 * §04 LISTEN — played/total time. This compatibility entry point delegates
 * M:SS formatting to the shared ui-components helper.
 */
fun listeningFormatMs(ms: Int): String = formatPlaybackTimeMs(ms)

/**
 * Focus cues from an authentic mission: the curated collocations to catch,
 * the spoken-features note, and the comprehension probes as questions to
 * answer from listening (never their answers — probes carry no answer here).
 */
fun listeningSupportFromMission(mission: AuthenticListeningMission): ListeningSupportData {
    val cues = buildList {
        mission.keyCollocationsToCatch.filter { it.isNotBlank() }.distinct().forEach { term ->
            add(ListeningFocusCue(labelDe = "Achte auf: $term", detailDe = "Wo taucht der Ausdruck auf, und in welchem Zusammenhang?"))
        }
        if (mission.spokenFeaturesNoteDe.isNotBlank()) {
            add(ListeningFocusCue(labelDe = "Gesprochenes Deutsch", detailDe = mission.spokenFeaturesNoteDe))
        }
        mission.comprehensionProbes.take(3).forEach { probe ->
            add(ListeningFocusCue(labelDe = "Frage zum Hören", detailDe = probe.promptDe))
        }
    }
    val segments = splitTranscriptIntoSegments(mission.transcriptDe).mapIndexed { index, text ->
        ListeningTranscriptSegment(
            id = "seg_${mission.id}_$index",
            speakerLabel = "",
            textDe = text
        )
    }
    return ListeningSupportData(
        sourceName = mission.sourceName,
        title = mission.title,
        contextDe = mission.listeningMissionDe,
        speakers = emptyList(),
        speakerCount = mission.speakerCount,
        voiceVarietyDe = mission.voiceVariety,
        listeningConditionsDe = mission.listeningConditions,
        spokenFeaturesDe = mission.spokenFeaturesNoteDe,
        focusCues = cues,
        keyPhrases = mission.keyCollocationsToCatch.filter { it.isNotBlank() }.distinct(),
        segments = segments,
        isAuthenticAudio = mission.authenticityVerified && mission.audioUrl.isNotBlank(),
        transcriptOrigin = mission.transcriptOrigin
    )
}

/**
 * Focus cues from a personalized exercise: its real speaker turns become
 * the identified speakers and the revealable segments; connected-speech
 * reductions and useful expressions become the focus cues and key phrases.
 */
fun listeningSupportFromExercise(exercise: PersonalizedExercise): ListeningSupportData {
    val speakers = exercise.speakers.map { ListeningSpeaker(name = it.name, roleDe = it.role) }
    val cues = buildList {
        exercise.connectedSpeechReductions.forEach { reduction ->
            add(
                ListeningFocusCue(
                    labelDe = "Verschleifung: „${reduction.spoken}“",
                    detailDe = "Gesprochen „${reduction.spoken}“, geschrieben „${reduction.standard}“. ${reduction.note}"
                )
            )
        }
        exercise.comprehensionTasks.take(3).forEach { task ->
            add(ListeningFocusCue(labelDe = "Frage zum Hören", detailDe = task.question))
        }
    }
    val segments = exercise.transcriptTurns.mapIndexed { index, turn ->
        ListeningTranscriptSegment(
            id = "turn_${exercise.id}_$index",
            speakerLabel = turn.speaker,
            textDe = turn.line
        )
    }
    return ListeningSupportData(
        sourceName = exercise.audioRequirements.deliveryStyle.ifBlank { "Studio-Audio" },
        title = exercise.title,
        contextDe = exercise.learningObjective,
        speakers = speakers,
        speakerCount = speakers.size.coerceAtLeast(1),
        voiceVarietyDe = exercise.audioRequirements.regionalVariety,
        listeningConditionsDe = exercise.audioRequirements.deliveryStyle,
        spokenFeaturesDe = exercise.connectedSpeechReductions.joinToString(" · ") { "${it.spoken} → ${it.standard}" },
        focusCues = cues,
        keyPhrases = (exercise.usefulExpressions + exercise.vocabulary).filter { it.isNotBlank() }.distinct(),
        segments = segments,
        isAuthenticAudio = false,
        transcriptOrigin = "AI_GENERATED"
    )
}

/** Speaker / context identification card — rendered before any playback. */
@Composable
fun ListeningSpeakerCard(data: ListeningSupportData, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("listening_speaker_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                DsIconChip(icon = AppIcon.LISTENING, mood = DsMood.PRIMARY, contentDescription = "Hören")
                Column {
                    Text(
                        text = "WER SPRICHT · WORUM GEHT ES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                    Text(
                        text = data.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
            }
            Text(text = data.sourceName, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            if (data.contextDe.isNotBlank()) {
                Text(text = data.contextDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            }
            if (data.speakers.isNotEmpty()) {
                data.speakers.forEach { speaker ->
                    Text(
                        text = "• ${speaker.name} — ${speaker.roleDe}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            } else {
                Text(
                    text = if (data.speakerCount > 1) "Mehrere Sprecher (${data.speakerCount})" else "Eine Stimme",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                if (data.voiceVarietyDe.isNotBlank()) {
                    Text(text = data.voiceVarietyDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            if (data.listeningConditionsDe.isNotBlank()) {
                Text(text = data.listeningConditionsDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            DsPill(
                text = if (data.isAuthenticAudio) "Echtes Audio" else "KI-Stimme / Studio-Audio",
                mood = if (data.isAuthenticAudio) DsMood.SUCCESS else DsMood.NEUTRAL
            )
        }
    }
}

/** Listening focus indicators — what to listen for, shown BEFORE playback. */
@Composable
fun ListeningFocusCard(data: ListeningSupportData, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("listening_focus")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "WORAUF HÖREN — VOR DEM ABSPIELEN LESEN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(DsMood.PRIMARY)
            )
            if (data.focusCues.isEmpty()) {
                Text(
                    text = "Höre zuerst auf die Hauptaussage, dann auf zwei Belege und die Haltung der Sprecher.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            } else {
                data.focusCues.forEach { cue ->
                    Column {
                        Text(text = cue.labelDe, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        if (cue.detailDe.isNotBlank()) {
                            Text(text = cue.detailDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Replay controls wired to the existing audio controller. No new player:
 * pause/resume, ±15 s seek and speed all call [HybridC1AudioController]
 * methods directly; every call is a no-op in the controller when no player
 * is prepared, so this card is safe before playback starts.
 */
@Composable
fun ListeningReplayControls(
    audioController: HybridC1AudioController?,
    modifier: Modifier = Modifier,
    readInitialSpeed: (suspend () -> Float)? = null,
) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("listening_replay")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "WIEDERGABE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(DsMood.PRIMARY)
            )
            // One speed for every audio player (shared persisted steps); applied once when the card appears.
            val context = LocalContext.current.applicationContext
            val scope = rememberCoroutineScope()
            // A tap made while DataStore loads wins over the restored value.
            var changedHere by remember(audioController) { mutableStateOf(false) }
            LaunchedEffect(audioController) {
                if (audioController != null) {
                    val savedSpeed = readInitialSpeed?.invoke() ?: PodcastSpeedPrefs.read(context.podcastDataStore)
                    if (!changedHere) audioController.updateSpeed(savedSpeed)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                PodcastSpeedPrefs.STEPS.forEach { speed ->
                    val label = PodcastSpeedPrefs.label(speed)
                    val selected = audioController?.let { kotlin.math.abs(it.playbackSpeed - speed) < 0.01f } == true
                    Surface(
                        shape = DsShape.pill,
                        color = if (selected) palette.primaryAccent else palette.elevatedSurface,
                        border = BorderStroke(1.dp, if (selected) palette.primaryAccent else palette.borderStroke),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(DsShape.pill)
                            .testTag("listening_replay_speed_${label.removeSuffix("×").replace(',', '_')}")
                            .clickable {
                                changedHere = true
                                audioController?.updateSpeed(speed)
                                scope.launch { PodcastSpeedPrefs.write(context.podcastDataStore, speed) }
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) contentColorOnAccent(palette.primaryAccent) else palette.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(Alignment.CenterVertically)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                DsGlowButton(
                    text = if (audioController?.isPlaying == true) "Pause" else "Abspielen / Fortsetzen",
                    onClick = {
                        if (audioController?.isPlaying == true) audioController.pause() else audioController?.resume()
                    },
                    modifier = Modifier.weight(1f),
                    mood = DsMood.PRIMARY
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                DsGhostAction(text = "−15 s zurück", onClick = { audioController?.seekByMs(-15_000) }, modifier = Modifier.weight(1f))
                DsGhostAction(text = "+15 s vor", onClick = { audioController?.seekByMs(15_000) }, modifier = Modifier.weight(1f))
            }
            // Honest disabled state: the session audio is not cut into timed sentences, so no sentence loop.
            Text(
                text = "Satz-Schleife nicht verfügbar: für diese Wiedergabe gibt es keine Satzzeiten.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.testTag("listening_replay_loop_unavailable")
            )
            if (audioController != null && audioController.durationMs > 0) {
                LinearProgressIndicator(
                    progress = (audioController.positionMs.toFloat() / audioController.durationMs).coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // §04 LISTEN — time as played / total (29 Nov 2026). Shown only
            // when the duration is known; no total is invented.
            if (audioController != null && audioController.durationMs > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().testTag("listening_replay_time"),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = listeningFormatMs(audioController.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = listeningFormatMs(audioController.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
            audioController?.errorMessage?.let { error ->
                Text(text = error, style = MaterialTheme.typography.bodySmall, color = palette.warningRed)
            }
        }
    }
}

/**
 * Selective transcript reveal: each segment stays hidden until the learner
 * taps "Abschnitt zeigen" for that segment. No segment is revealed by
 * opening the card, and no answers are shown here at all.
 */
@Composable
fun ListeningTranscriptReveal(
    segments: List<ListeningTranscriptSegment>,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    // Saved as a list (Set has no default saver); survives process death
    // so revealed transcript sections stay revealed (P2-4).
    // The saver is typed for the MutableState itself: rememberSaveable's
    // init returns MutableState<Set<String>>, so the saver must be a
    // Saver<MutableState<Set<String>>, List<String>> — without the explicit
    // type arguments the compiler inferred Saver<Set<String>, ...> from the
    // lambdas and the delegate no longer type-checked (compile errors 14-19,
    // 29 Nov 2026).
    var revealedIds by rememberSaveable(
        saver = listSaver<MutableState<Set<String>>, String>(
            save = { it.value.toList() },
            restore = { mutableStateOf(it.toSet()) }
        )
    ) { mutableStateOf(emptySet<String>()) }
    DsCard(modifier = modifier.testTag("listening_transcript")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "TRANSKRIPT — ABSCHNITT FÜR ABSCHNITT",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(DsMood.PRIMARY)
            )
            Text(
                text = "Jeder Abschnitt bleibt verdeckt, bis du ihn selbst öffnest. Erst hören, dann prüfen.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            if (segments.isEmpty()) {
                Text(
                    text = "Für diesen Beitrag liegt kein Transkript vor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            } else {
                segments.forEachIndexed { index, segment ->
                    val label = segment.speakerLabel.ifBlank { "Abschnitt ${index + 1}" }
                    val revealed = segment.id in revealedIds
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textSecondary)
                        if (revealed) {
                            Text(text = segment.textDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        } else {
                            DsGhostAction(
                                text = "Abschnitt zeigen",
                                onClick = { revealedIds = revealedIds + segment.id }
                            )
                        }
                    }
                    if (index < segments.lastIndex) Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

/**
 * Key-phrase strip: appears only after the learner confirms the listening
 * attempt. Before that the strip shows only the attempt button — the
 * phrases themselves are never visible pre-attempt.
 */
@Composable
fun ListeningKeyPhraseStrip(
    keyPhrases: List<String>,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var attempted by rememberSaveable { mutableStateOf(false) }
    val visible = keyPhrasesAfterAttempt(attempted, keyPhrases)
    DsCard(modifier = modifier.testTag("listening_key_phrases")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "SCHLÜSSELSTELLEN — ERST NACH DEM HÖREN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(DsMood.PRIMARY)
            )
            if (!attempted) {
                Text(
                    text = "Die wichtigsten Ausdrücke erscheinen erst, wenn du den Beitrag gehört hast.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                DsGlowButton(
                    text = "Gehört — Schlüsselstellen zeigen",
                    onClick = { attempted = true },
                    mood = DsMood.PRIMARY
                )
            } else if (visible.isEmpty()) {
                Text(text = "Keine Schlüsselstellen hinterlegt.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            } else {
                visible.forEach { phrase ->
                    Text(text = "• $phrase", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }
        }
    }
}

/** Full listening support: speaker card, focus cues, replay, selective transcript, key phrases. */
@Composable
fun ListeningSupportCard(
    data: ListeningSupportData,
    audioController: HybridC1AudioController? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.testTag("listening_support"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        ListeningSpeakerCard(data = data)
        ListeningFocusCard(data = data)
        ListeningReplayControls(audioController = audioController)
        ListeningTranscriptReveal(segments = data.segments)
        ListeningKeyPhraseStrip(keyPhrases = data.keyPhrases)
    }
}
