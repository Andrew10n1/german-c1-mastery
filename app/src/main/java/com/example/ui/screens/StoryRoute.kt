package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.audio.rememberHybridC1AudioController
import com.example.data.curriculum.C1CurriculumRepository
import com.example.ui.WordLookupUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Route host for the story player: resolves one coaching-track scenario,
 * adapts it to story scenes and wires audio. Shows the player's own empty
 * state when the scenario id is unknown.
 *
 * Dialogue scenes step through their lines: each line is spoken in its
 * speaker's voice, the next line starts when the audio ends, and a tap on
 * the scene jumps to the next line. Pausing, tapping or changing scene never
 * triggers the auto-advance. Speak scenes only play the target sentence: no
 * pronunciation verdict is shown because none is computed here.
 */
@Composable
fun StoryRoute(
    scenarioId: String,
    wordLookupState: WordLookupUiState,
    onWordTapped: (word: String, sentence: String) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val repo = remember(context) { C1CurriculumRepository(context) }
    // (Bug scan A-01, 29 Nov 2026.) The repository reads used to run in
    // remember() during composition — the first call triggers the lazy
    // bundle load (full asset parse) on the main thread. The bundle is now
    // warmed on Dispatchers.IO and the reads are gated on it: until then the
    // player shows its "wird gerade vorbereitet" empty state. The warm-up
    // failure is swallowed on purpose so a broken bundle still fails exactly
    // as before (in the reads below), never as a silent empty story.
    var bundleReady by remember { mutableStateOf(false) }
    LaunchedEffect(repo) {
        runCatching { withContext(Dispatchers.IO) { repo.getTrackRoleplayScenarios() } }
        bundleReady = true
    }
    val scenario = remember(scenarioId, bundleReady) {
        if (!bundleReady) null else repo.getTrackRoleplayScenarios().firstOrNull { it.id == scenarioId }
    }
    val characters = remember(repo, bundleReady) {
        if (!bundleReady) emptyList() else repo.getTrackCharacters()
    }
    val arc = remember(scenario) {
        scenario?.let { repo.getTrackStoryArc(it.contextTrack) }
    }
    val scenes = remember(scenario) {
        scenario?.let { trackScenarioToStoryScenes(it, arc = arc) } ?: emptyList()
    }
    val audio = rememberHybridC1AudioController()

    var currentScene by remember { mutableStateOf<StoryScene?>(null) }
    var activeLine by remember { mutableIntStateOf(0) }
    // Number of audio stops caused by us (pause, tap, scene change). The
    // playing->stopped edge only auto-advances when no such stop is pending.
    var suppressedStops by remember { mutableIntStateOf(0) }
    var wasPlaying by remember { mutableStateOf(false) }

    fun stopSilently() {
        if (audio.isPlaying) suppressedStops++
        audio.stop()
    }

    fun speak(scene: StoryScene, lineIndex: Int) {
        when (scene) {
            is StoryScene.Narration -> scene.lines.getOrNull(lineIndex)?.let { line ->
                audio.speakPhrase(line.text, voice = voiceForSpeaker(line.speakerId, characters))
            }
            is StoryScene.SpeakPrompt -> audio.speakPhrase(scene.targetSentence)
            // Interaction scene: the learner composes the reply, nothing to
            // auto-speak here.
            is StoryScene.BranchPrompt -> Unit
        }
    }

    fun advanceLine(autoSpeak: Boolean) {
        val scene = currentScene as? StoryScene.Narration ?: return
        if (activeLine >= scene.lines.lastIndex) return
        stopSilently()
        activeLine += 1
        if (autoSpeak) speak(scene, activeLine)
    }

    LaunchedEffect(audio.isPlaying) {
        val scene = currentScene as? StoryScene.Narration
        val decision = com.example.domain.engine.StoryAdvancePolicy.onPlayingStateChanged(
            wasPlaying = wasPlaying,
            isPlayingNow = audio.isPlaying,
            suppressedStops = suppressedStops,
            canAdvance = scene != null && activeLine < scene.lines.lastIndex,
        )
        wasPlaying = audio.isPlaying
        suppressedStops = decision.remainingSuppressedStops
        if (decision.shouldAdvance) advanceLine(autoSpeak = true)
    }

    StoryPlayerScreen(
        scenes = scenes,
        isAudioPlaying = audio.isPlaying,
        wordLookupState = wordLookupState,
        playbackPositionMs = audio.positionMs,
        playbackDurationMs = audio.durationMs,
        activeLineIndex = activeLine,
        audioError = audio.errorMessage,
        onAdvanceLine = { advanceLine(autoSpeak = true) },
        onSceneActive = { scene ->
            stopSilently()
            currentScene = scene
            activeLine = 0
            speak(scene, 0)
        },
        onToggleAudio = { scene ->
            if (audio.isPlaying) stopSilently() else speak(scene, activeLine)
        },
        onWordTapped = onWordTapped,
        onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet,
        onClose = {
            stopSilently()
            onClose()
        }
    )
}
