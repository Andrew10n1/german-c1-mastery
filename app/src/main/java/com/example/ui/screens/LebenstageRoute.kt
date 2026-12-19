package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.rememberHybridC1AudioController
import com.example.domain.errorjournal.MistakeCategory
import com.example.domain.lebenstag.LifeScene
import com.example.domain.model.AudioDeliverySpec
import com.example.domain.model.PersonalizedExercise
import com.example.domain.model.SpeakerPersona
import com.example.domain.model.TranscriptTurn
import com.example.domain.model.UnderstandableBaseline
import com.example.domain.model.VisualSceneType

/**
 * Lebenstage entry (13 Dec 2026): wires the KI voice (Gemini multi-speaker TTS, the learner's free key, same player as the
 * dialogue scenes) and the journal hooks. The voice reads the KI-written scene lines only; the screen labels them.
 */
@Composable
fun LebenstageRoute(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onMissedPhrase: (String, String, String) -> Unit,
    onUsedPhrase: (String) -> Unit,
    onDictationMiss: (String, String) -> Unit,
    onJournal: (suspend (MistakeCategory, String, String, String) -> Boolean)? = null
) {
    val audio = rememberHybridC1AudioController()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var requested by remember(audio) { mutableStateOf<String?>(null) }
    fun stop() { requested = null; audio.stop() }
    DisposableEffect(lifecycle, audio) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_STOP || e == Lifecycle.Event.ON_DESTROY) stop()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); stop() }
    }
    LebenstageScreen(
        onBack = { stop(); onBack() },
        onPlayScene = { scene, speed -> requested = scene.id; audio.playDialogueScene(sceneVoiceExercise(scene), speed) },
        onStopScene = ::stop,
        isScenePlaying = { scene -> requested == scene.id && (audio.isPlaying || audio.isLoading) && audio.activeKey == "dlg_${sceneVoiceId(scene)}" },
        sceneAudioError = { scene -> audio.errorMessage.takeIf { requested == scene.id && audio.activeKey == "dlg_${sceneVoiceId(scene)}" } },
        onSpeak = onSpeak,
        onMissedPhrase = onMissedPhrase,
        onUsedPhrase = onUsedPhrase,
        onDictationMiss = onDictationMiss,
        onJournal = onJournal
    )
}

internal fun sceneVoiceId(scene: LifeScene): String = "lebenstag_${scene.id}"

/** The scene's lines as a TTS script for the existing multi-speaker player. Only the fields the player reads are filled. */
internal fun sceneVoiceExercise(scene: LifeScene): PersonalizedExercise {
    val speakers = scene.lines.map { it.who }.distinct()
    val transcript = scene.lines.joinToString("\n") { "${it.who}: ${it.text}" }
    return PersonalizedExercise(
        id = sceneVoiceId(scene),
        scenarioFamilyId = "lebenstag",
        title = scene.place,
        skill = "NATURAL_LISTENING",
        subskill = "",
        context = when (scene.pack) {
            "arbeit" -> "AUTOMOTIVE_ENGINEERING"
            "fussball" -> "FOOTBALL_COACHING"
            else -> "EVERYDAY_UMGANGSSPRACHE"
        },
        subRegister = if (scene.hasDialect) "Schwäbisch gefärbt" else "Umgangssprache",
        difficulty = "C1",
        visualSceneType = VisualSceneType.MULTI_SPEAKER_TABLE,
        learningObjective = scene.task,
        germanInput = scene.setup,
        audioRequirements = AudioDeliverySpec(
            deliveryStyle = "schnell, locker, spontan, wie im echten Gespräch, mit Verschleifungen",
            speakerCount = speakers.size,
            regionalVariety = if (scene.hasDialect) "schwäbisch gefärbtes Alltagsdeutsch aus Stuttgart" else "süddeutsch gefärbtes gesprochenes Alltagsdeutsch",
            ttsDisclosure = "KI-Stimme",
            nativeAudioAsset = ""
        ),
        speakers = speakers.map { SpeakerPersona(it, "", "", "") },
        transcriptTurns = scene.lines.map { TranscriptTurn(it.who, it.text, "") },
        transcript = transcript,
        connectedSpeechReductions = emptyList(),
        vocabulary = emptyList(),
        usefulExpressions = emptyList(),
        grammarPatterns = emptyList(),
        comprehensionTasks = emptyList(),
        speakingTask = scene.task,
        interactionTask = "",
        expectedResponseCharacteristics = emptyList(),
        understandableBaseline = UnderstandableBaseline("", ""),
        acceptableAlternatives = emptyList(),
        errorClassifications = emptyList(),
        correctionGuidance = "",
        transferTask = "",
        delayedRetrievalTarget = "",
        reviewSchedule = ""
    )
}
