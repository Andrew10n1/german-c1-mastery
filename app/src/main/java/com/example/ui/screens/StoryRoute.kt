package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.audio.rememberHybridC1AudioController
import com.example.data.curriculum.C1CurriculumRepository
import com.example.ui.WordLookupUiState

/**
 * Route host for the story player: resolves one coaching-track scenario,
 * adapts it to story scenes and wires audio. Shows the player's own empty
 * state when the scenario id is unknown.
 *
 * Audio plays the first dialogue line of a scene with that speaker's voice;
 * there is no multi-line auto-advance yet, so activeLineIndex stays 0.
 * Speak scenes only play the target sentence: no pronunciation verdict is
 * shown because none is computed here.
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
    val scenario = remember(scenarioId) {
        repo.getTrackRoleplayScenarios().firstOrNull { it.id == scenarioId }
    }
    val characters = remember(repo) { repo.getTrackCharacters() }
    val scenes = remember(scenario) {
        scenario?.let { trackScenarioToStoryScenes(it) } ?: emptyList()
    }
    val audio = rememberHybridC1AudioController()

    fun speak(scene: StoryScene) {
        when (scene) {
            is StoryScene.Narration -> scene.lines.firstOrNull()?.let { line ->
                audio.speakPhrase(line.text, voice = voiceForSpeaker(line.speakerId, characters))
            }
            is StoryScene.SpeakPrompt -> audio.speakPhrase(scene.targetSentence)
        }
    }

    StoryPlayerScreen(
        scenes = scenes,
        isAudioPlaying = audio.isPlaying,
        wordLookupState = wordLookupState,
        playbackPositionMs = audio.positionMs,
        playbackDurationMs = audio.durationMs,
        activeLineIndex = 0,
        onSceneActive = { scene ->
            audio.stop()
            speak(scene)
        },
        onToggleAudio = { scene -> speak(scene) },
        onWordTapped = onWordTapped,
        onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet,
        onClose = {
            audio.stop()
            onClose()
        }
    )
}
