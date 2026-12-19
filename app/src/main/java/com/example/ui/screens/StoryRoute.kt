package com.example.ui.screens

import com.example.domain.model.TrackCharacter
import com.example.domain.model.userFacingGerman
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import android.os.Bundle
import androidx.compose.runtime.key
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
    var payload by remember(repo, scenarioId) { mutableStateOf<AuthoredStoryPayload?>(null) }
    var loading by remember(repo, scenarioId) { mutableStateOf(true) }
    LaunchedEffect(repo, scenarioId) {
        payload = try {
            withContext(Dispatchers.IO) {
                val scenario = repo.getTrackRoleplayScenarios().firstOrNull { it.id == scenarioId }
                    ?: return@withContext null
                val arc = repo.getTrackStoryArc(scenario.contextTrack)
                AuthoredStoryPayload(trackScenarioToStoryScenes(scenario, arc = arc), repo.getTrackCharacters())
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        loading = false
    }
    val ready = payload
    if (ready == null || ready.scenes.isEmpty()) {
        StoryPendingFrame(if (loading) "Diese Geschichte wird geladen …" else "Diese Szene ist nicht verfügbar.",
            if (loading) "story_loading" else "story_failed", onClose)
        return
    }
    key(scenarioId) {
        StoryPlaybackHost(
            scenes = ready.scenes, characters = ready.characters, wordLookupState = wordLookupState,
            onWordTapped = onWordTapped, onSaveTappedWord = onSaveTappedWord,
            onDismissWordSheet = onDismissWordSheet, onClose = onClose
        )
    }
}

private data class AuthoredStoryPayload(val scenes: List<StoryScene>, val characters: List<TrackCharacter>)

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
        key(resourceId) {
            StoryPlaybackHost(
                scenes = ready.scenes, characters = emptyList(), wordLookupState = wordLookupState,
                onWordTapped = { word, sentence -> onWordTapped(word, sentence, ready.sourceTitle, ready.sourceUrl) },
                onSaveTappedWord = onSaveTappedWord, onDismissWordSheet = onDismissWordSheet, onClose = onClose
            )
        }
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
    characters: List<TrackCharacter>,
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
    // Presence means visited, independent of whether narration ever played or ended.
    // Store only cursors for this story, not playback or learning evidence.
    var sceneCursors by rememberSaveable { mutableStateOf(Bundle()) }
    var generation by remember(voice) { mutableStateOf(0L) }
    var requested by remember(voice) { mutableStateOf(false) }
    var allowingAudio by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    val activeLine = currentScene?.let { sceneCursors.getInt(it.id) } ?: 0
    fun storeLine(scene: StoryScene, lineIndex: Int) {
        sceneCursors = Bundle(sceneCursors).apply { putInt(scene.id, lineIndex) }
    }
    fun stopSilently() { generation++; requested = false; voice.stop() }
    fun speak(scene: StoryScene, lineIndex: Int) {
        if (!allowingAudio || currentScene != scene) return
        val line = when (scene) {
            is StoryScene.Narration -> scene.lines.getOrNull(lineIndex)
            is StoryScene.SpeakPrompt -> StoryLine(null, scene.targetSentence)
            is StoryScene.BranchPrompt -> null
        } ?: return
        val ticket = ++generation
        requested = true
        voice.speak(line.text, voiceForSpeaker(line.speakerId, characters)) {
            if (generation == ticket && requested && allowingAudio && currentScene == scene &&
                sceneCursors.getInt(scene.id) == lineIndex) {
                // Consume the end once, even at the last line and if the decoder reports an error.
                generation++
                if (voice.error == null) {
                    requested = false
                    if (scene is StoryScene.Narration && lineIndex < scene.lines.lastIndex) {
                        storeLine(scene, lineIndex + 1)
                        speak(scene, lineIndex + 1)
                    }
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
            if (currentScene == narration && allowingAudio && sceneCursors.getInt(narration.id) == activeLine) {
                stopSilently()
                storeLine(narration, activeLine + 1)
                speak(narration, activeLine + 1)
            }
        }) else null,
        onSceneActive = { scene ->
            if (currentScene != scene) {
                stopSilently()
                val firstVisit = !sceneCursors.containsKey(scene.id)
                val lastLine = (scene as? StoryScene.Narration)?.lines?.lastIndex?.coerceAtLeast(0) ?: 0
                val lineIndex = sceneCursors.getInt(scene.id).coerceIn(0, lastLine)
                storeLine(scene, lineIndex)
                currentScene = scene
                if (firstVisit) speak(scene, lineIndex)
            }
        },
        onToggleAudio = { scene ->
            if (currentScene == scene) {
                if (requested && (voice.playing || voice.loading)) stopSilently()
                else speak(scene, sceneCursors.getInt(scene.id))
            }
        },
        onWordTapped = onWordTapped, onSaveTappedWord = onSaveTappedWord,
        onDismissWordSheet = onDismissWordSheet,
        onClose = { stopSilently(); onClose() }
    )
}
