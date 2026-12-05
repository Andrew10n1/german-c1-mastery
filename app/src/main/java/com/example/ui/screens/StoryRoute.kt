package com.example.ui.screens

import com.example.domain.model.userFacingGerman
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audio.rememberHybridC1AudioController
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.LiveResourcePool
import com.example.data.resource.NativeArticleRepository
import com.example.ui.components.WordLookupUiState
import com.example.ui.ds.DsGhostAction
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Existing authored coaching-track stories, kept distinct from real reporting. */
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
    val arc = remember(scenario) { scenario?.let { repo.getTrackStoryArc(it.contextTrack) } }
    val scenes = remember(scenario) {
        scenario?.let { trackScenarioToStoryScenes(it, arc = arc) } ?: emptyList()
    }
    StoryPlaybackHost(
        scenes = scenes, characters = characters, wordLookupState = wordLookupState,
        onWordTapped = onWordTapped, onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet, onClose = onClose
    )
}

/** Loads the same publisher item opened in Article Reader; never fabricates a replacement story. */
@Composable
fun PublisherSourceStoryRoute(
    resourceId: String,
    wordLookupState: WordLookupUiState,
    onWordTapped: (word: String, sentence: String, sourceTitle: String, sourceUrl: String) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onClose: () -> Unit,
    interestTopics: Set<String> = emptySet()
) {
    val context = LocalContext.current.applicationContext
    var source by remember(resourceId) { mutableStateOf<SourceStoryPayload?>(null) }
    var loading by remember(resourceId) { mutableStateOf(true) }
    var failureMessage by remember(resourceId) { mutableStateOf<String?>(null) }
    LaunchedEffect(resourceId) {
        loading = true
        failureMessage = null
        source = null
        val result = runCatching {
            withContext(Dispatchers.IO) {
                val resource = GermanLearningResourceDiscovery.curatedForExplore(context).firstOrNull { it.id == resourceId }
                    ?: LiveResourcePool.find(resourceId)
                    ?: GermanLearningResourceDiscovery.discoverForExplore(
                        context = context, skillFocus = null, interestTopics = interestTopics, forceRefresh = false
                    ).getOrThrow().resources.also(LiveResourcePool::update).firstOrNull { it.id == resourceId }
                    ?: error("Die ausgewählte Publisher-Quelle ist nicht mehr verfügbar.")
                val article = NativeArticleRepository.loadWithCache(
                    resource, AppDatabase.getInstance(context).cachedArticleDao()
                ).getOrThrow().first
                val scenes = publisherArticleToStoryScenes(resource, article)
                require(scenes.isNotEmpty()) { "Der veröffentlichte Artikel enthält keinen ausreichend langen Textauszug für diese Story." }
                SourceStoryPayload(article.title, article.sourceUrl, scenes)
            }
        }
        result.onSuccess { source = it }
            .onFailure { failureMessage = it.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.") }
        loading = false
    }
    val ready = source
    if (ready != null) {
        StoryPlaybackHost(
            scenes = ready.scenes, characters = emptyList(), wordLookupState = wordLookupState,
            onWordTapped = { word, sentence -> onWordTapped(word, sentence, ready.sourceTitle, ready.sourceUrl) },
            onSaveTappedWord = onSaveTappedWord, onDismissWordSheet = onDismissWordSheet, onClose = onClose
        )
    } else {
        // 5 Dec 2026 (worker 4, UNCOMPILED): shared Immersive loading and error scenes.
        if (failureMessage != null) {
            com.example.ui.ds.ImmersiveStateScreen(
                scene = com.example.ui.ds.SceneKind.Lesen,
                accent = com.example.ui.ds.SkillAccent.Lesen,
                title = "Das hat gerade nicht geklappt.",
                body = failureMessage ?: "Versuch es gleich nochmal.",
                tag = "story_failed",
                actionText = "Zurück",
                onAction = onClose
            )
        } else {
            Box(Modifier.fillMaxSize()) {
                com.example.ui.ds.ImmersiveLoading(
                    accent = com.example.ui.ds.SkillAccent.Lesen,
                    tag = "story_loading",
                    label = if (loading) "Originalquelle wird geladen …" else "Quelle wird vorbereitet."
                )
                com.example.ui.ds.AppButton(
                    text = "Zurück",
                    onClick = onClose,
                    style = com.example.ui.ds.AppButtonStyle.Tertiary,
                    tag = "story_loading_back",
                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
                    fullWidth = false
                )
            }
        }
    }
}

private data class SourceStoryPayload(val sourceTitle: String, val sourceUrl: String, val scenes: List<StoryScene>)

@Composable
private fun StoryPlaybackHost(
    scenes: List<StoryScene>,
    characters: List<com.example.domain.model.TrackCharacter>,
    wordLookupState: WordLookupUiState,
    onWordTapped: (word: String, sentence: String) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onClose: () -> Unit
) {
    val audio = rememberHybridC1AudioController()
    var currentScene by remember { mutableStateOf<StoryScene?>(null) }
    var activeLine by remember { mutableIntStateOf(0) }
    var suppressedStops by remember { mutableIntStateOf(0) }
    var wasPlaying by remember { mutableStateOf(false) }
    fun stopSilently() { if (audio.isPlaying) suppressedStops++; audio.stop() }
    fun speak(scene: StoryScene, lineIndex: Int) {
        when (scene) {
            is StoryScene.Narration -> scene.lines.getOrNull(lineIndex)?.let { line ->
                audio.speakPhrase(line.text, voice = voiceForSpeaker(line.speakerId, characters))
            }
            is StoryScene.SpeakPrompt -> audio.speakPhrase(scene.targetSentence)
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
            canAdvance = scene != null && activeLine < scene.lines.lastIndex
        )
        wasPlaying = audio.isPlaying
        suppressedStops = decision.remainingSuppressedStops
        if (decision.shouldAdvance) advanceLine(autoSpeak = true)
    }
    StoryPlayerScreen(
        scenes = scenes, isAudioPlaying = audio.isPlaying, wordLookupState = wordLookupState,
        playbackPositionMs = audio.positionMs, playbackDurationMs = audio.durationMs,
        activeLineIndex = activeLine, audioError = audio.errorMessage,
        onAdvanceLine = { advanceLine(autoSpeak = true) },
        onSceneActive = { scene -> stopSilently(); currentScene = scene; activeLine = 0; speak(scene, 0) },
        onToggleAudio = { scene -> if (audio.isPlaying) stopSilently() else speak(scene, activeLine) },
        onWordTapped = onWordTapped, onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet,
        onClose = { stopSilently(); onClose() }
    )
}
