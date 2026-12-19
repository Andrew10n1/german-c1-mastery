package com.example.ui.screens

import com.example.domain.model.userFacingGerman
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.HybridC1AudioController
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.audio.rememberHybridC1AudioController
import com.example.data.curriculum.C1CurriculumRepository
import com.example.data.local.AppDatabase
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.data.resource.LiveResourcePool
import com.example.data.resource.NativeArticleRepository
import com.example.ui.components.WordLookupUiState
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
    if (!bundleReady || scenes.isEmpty()) {
        StoryPendingFrame(if (bundleReady) "Diese Szene ist nicht verfügbar." else "Diese Geschichte wird geladen …",
            if (bundleReady) "story_failed" else "story_loading", onClose)
        return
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
    var retry by remember(resourceId) { mutableIntStateOf(0) }
    var failureMessage by remember(resourceId) { mutableStateOf<String?>(null) }
    LaunchedEffect(resourceId, retry) {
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
            .onFailure {
                if (it is CancellationException) throw it
                failureMessage = it.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
            }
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
        val failure = failureMessage
        StoryPendingFrame(
            if (failure != null) "Das hat gerade nicht geklappt." else if (loading) "Originalquelle wird geladen …" else "Quelle wird vorbereitet.",
            if (failure != null) "story_failed" else "story_loading", onClose,
            note = failure,
            onRetry = if (failure == null) null else ({ retry++ })
        )
    }
}

private data class SourceStoryPayload(val sourceTitle: String, val sourceUrl: String, val scenes: List<StoryScene>)

/** Fake implementations are used by host tests without TTS, network or device audio. */
internal interface StoryVoicePlayback {
    val playing: Boolean
    val loading: Boolean
    val positionMs: Int
    val durationMs: Int
    val error: String?
    fun speak(text: String, voice: String?, onCompleted: () -> Unit)
    fun stop()
}

private class HybridStoryVoice(private val audio: HybridC1AudioController) : StoryVoicePlayback {
    override val playing get() = audio.isPlaying
    override val loading get() = audio.isLoading
    override val positionMs get() = audio.positionMs
    override val durationMs get() = audio.durationMs
    override val error get() = audio.errorMessage
    override fun speak(text: String, voice: String?, onCompleted: () -> Unit) =
        audio.speakPhraseWithCompletion(text, voice = voice, onCompleted = onCompleted)
    override fun stop() = audio.stop()
}

@Composable
internal fun StoryPlaybackHost(
    scenes: List<StoryScene>,
    characters: List<com.example.domain.model.TrackCharacter>,
    wordLookupState: WordLookupUiState,
    onWordTapped: (word: String, sentence: String) -> Unit,
    onSaveTappedWord: () -> Unit,
    onDismissWordSheet: () -> Unit,
    onClose: () -> Unit,
    voiceOverride: StoryVoicePlayback? = null
) {
    val audio = if (voiceOverride == null) rememberHybridC1AudioController() else null
    val voice = remember(audio, voiceOverride) { voiceOverride ?: HybridStoryVoice(checkNotNull(audio)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var currentScene by remember { mutableStateOf<StoryScene?>(null) }
    var savedScene by rememberSaveable { mutableStateOf<String?>(null) }
    var activeLine by rememberSaveable { mutableIntStateOf(0) }
    var generation by remember(voice) { mutableStateOf(0L) }
    var requested by remember(voice) { mutableStateOf(false) }
    var allowingAudio by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    fun stopSilently() { generation++; requested = false; voice.stop() }
    fun speak(scene: StoryScene, lineIndex: Int) {
        if (!allowingAudio || currentScene?.id != scene.id) return
        val line = when (scene) {
            is StoryScene.Narration -> scene.lines.getOrNull(lineIndex)
            is StoryScene.SpeakPrompt -> StoryLine(null, scene.targetSentence)
            is StoryScene.BranchPrompt -> null
        } ?: return
        val ticket = ++generation
        requested = true
        voice.speak(line.text, voiceForSpeaker(line.speakerId, characters)) {
            if (generation == ticket && allowingAudio && currentScene?.id == scene.id && activeLine == lineIndex) {
                if (scene is StoryScene.Narration && lineIndex < scene.lines.lastIndex) {
                    activeLine++
                    speak(scene, activeLine)
                }
            }
        }
    }
    DisposableEffect(voice, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) allowingAudio = true
            else if (event == Lifecycle.Event.ON_STOP) { allowingAudio = false; stopSilently() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); stopSilently() }
    }
    val narration = currentScene as? StoryScene.Narration
    StoryPlayerScreen(
        scenes = scenes, isAudioPlaying = requested && voice.playing, wordLookupState = wordLookupState,
        playbackPositionMs = if (requested) voice.positionMs else 0,
        playbackDurationMs = if (requested) voice.durationMs else 0,
        activeLineIndex = activeLine, audioError = voice.error.takeIf { requested },
        isAudioLoading = requested && voice.loading,
        onPageLeaving = ::stopSilently,
        onAdvanceLine = if (narration != null && activeLine < narration.lines.lastIndex) ({
            stopSilently()
            activeLine++
            speak(narration, activeLine)
        }) else null,
        onSceneActive = { scene ->
            if (currentScene?.id != scene.id) {
                stopSilently()
                currentScene = scene
                val isNewScene = savedScene != scene.id
                savedScene = scene.id
                activeLine = if (isNewScene) 0 else (scene as? StoryScene.Narration)?.lines?.lastIndex
                    ?.coerceAtLeast(0)?.let { activeLine.coerceIn(0, it) } ?: 0
                if (isNewScene) speak(scene, activeLine)
            }
        },
        onToggleAudio = { scene ->
            if (currentScene?.id == scene.id) {
                if (voice.playing || voice.loading) stopSilently() else speak(scene, activeLine)
            }
        },
        onWordTapped = onWordTapped, onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet,
        onClose = { stopSilently(); onClose() }
    )
}
