package com.example.ui.components

import com.example.domain.model.userFacingGerman
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.audio.HybridC1AudioController
import com.example.audio.PodcastEpisodeItem
import com.example.audio.PodcastLocalAsrRepository
import com.example.audio.PodcastRssClient
import com.example.audio.PublishedTranscript
import com.example.audio.PublishedTranscriptCue
import com.example.audio.WhisperRecognizer
import com.example.data.resource.ConnectivityMonitor
import com.example.data.settings.PodcastMomentPrefs
import com.example.data.settings.PodcastPlaybackPrefs
import com.example.data.settings.PodcastSavedMoment
import com.example.data.settings.podcastDataStore
import com.example.domain.model.MediaImmersionMission
import com.example.domain.model.MediaQuizQuestion
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsLinearProgress
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.auroraWash
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt

private sealed interface TranscriptUi {
    data object Loading : TranscriptUi
    data class Ready(val transcript: PublishedTranscript) : TranscriptUi
    data class Unavailable(val messageDe: String) : TranscriptUi
}

/** Sleep-timer choices are real playback deadlines, not decorative countdowns. */
enum class SleepTimerOption(val minutes: Int, val labelDe: String) {
    FIVE(5, "5 Minuten"),
    TEN(10, "10 Minuten"),
    TWENTY(20, "20 Minuten"),
    THIRTY(30, "30 Minuten")
}

data class SleepTimerState(
    val option: SleepTimerOption,
    val deadlineMs: Long
)

/**
 * P2-4 (29 Nov 2026): the sleep timer survives process death. The deadline
 * is absolute wall-clock time, so saving (option name, deadlineMs) and
 * restoring it resumes the countdown with the time that is actually left —
 * it is never restarted. A deadline that already passed while the process
 * was dead fires immediately on restore (the wait effect checks due-ness
 * first). An unknown option name or a missing value restores to null
 * (no timer) rather than inventing one.
 */
val sleepTimerSaver: Saver<SleepTimerState?, List<Any>> = Saver(
    save = { state -> state?.let { listOf(it.option.name, it.deadlineMs) } },
    restore = { saved ->
        val option = (saved.getOrNull(0) as? String)
            ?.let { name -> runCatching { SleepTimerOption.valueOf(name) }.getOrNull() }
        val deadline = saved.getOrNull(1) as? Long
        if (option != null && deadline != null) SleepTimerState(option, deadline) else null
    }
)

/** Pure deadline math, kept separate so the pause contract is directly testable. */
fun sleepTimerDeadline(startedAtMs: Long, option: SleepTimerOption): Long =
    startedAtMs + option.minutes * 60_000L

fun sleepTimerRemainingMs(nowMs: Long, deadlineMs: Long): Long =
    (deadlineMs - nowMs).coerceAtLeast(0L)

fun sleepTimerIsDue(nowMs: Long, deadlineMs: Long): Boolean =
    nowMs >= deadlineMs

/** A due timer never pauses somebody else's audio. */
fun sleepTimerShouldPause(due: Boolean, isThisEpisodeActive: Boolean, isPlaying: Boolean): Boolean =
    due && isThisEpisodeActive && isPlaying

/** Position of a cue/playhead on a 0..1 timeline; safe for unknown duration. */
fun timelineFraction(positionMs: Int, durationMs: Int): Float =
    if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

/** Relative seek target used by the ±10 s controls. */
fun seekTargetMs(positionMs: Int, deltaMs: Int, durationMs: Int): Int =
    if (durationMs <= 0) positionMs.coerceAtLeast(0)
    else (positionMs + deltaMs).coerceIn(0, durationMs)

/**
 * Resolve a seek target against the known duration: null when the duration
 * is still unknown — the seek must be queued, not clamped (D-45: clamping
 * to 0 restarted the episode from the beginning). A resolved target is
 * clamped to [0, durationMs].
 */
fun resolveSeekTarget(targetMs: Int, durationMs: Int): Int? =
    if (durationMs <= 0) null else targetMs.coerceIn(0, durationMs)

/**
 * §04 LISTEN — first transcript cue containing [phrase] (29 Nov 2026):
 * the expression-discovery mode seeks to where an expression is actually
 * spoken. Case-insensitive, trims the phrase; -1 when the phrase is blank
 * or no cue contains it, so the caller renders a plain row instead of a
 * seek that goes nowhere.
 */
fun firstCueIndexForPhrase(cues: List<PublishedTranscriptCue>, phrase: String): Int {
    val needle = phrase.trim()
    if (needle.isEmpty()) return -1
    return cues.indexOfFirst { cue -> cue.text.contains(needle, ignoreCase = true) }
}

/**
 * Total length in ms from an RSS `itunes:duration` label, which the feed
 * supplies raw: "360" (seconds), "6:00" or "1:06:00". Returns 0 when the
 * label is not a duration ("Live-MP3" fallback) so callers fall back to
 * cue markers only instead of inventing a length.
 */
fun parseDurationLabelMs(label: String): Int {
    val trimmed = label.trim()
    if (trimmed.isEmpty()) return 0
    val parts = trimmed.split(":")
    val numbers = parts.map { it.toIntOrNull() ?: return 0 }
    if (numbers.any { it < 0 }) return 0
    val totalSeconds = when (numbers.size) {
        1 -> numbers[0]
        2 -> numbers[0] * 60 + numbers[1]
        3 -> numbers[0] * 3600 + numbers[1] * 60 + numbers[2]
        else -> return 0
    }
    return (totalSeconds * 1000).coerceAtLeast(0)
}

/**
 * Pre-rendered waveform strip, derived only from the transcript that is
 * already loaded: one bar per time slice; a bar's height is the duration
 * of the cue spoken in that slice, normalised by the longest cue. A slice
 * with no cue draws no bar (honest silence, not a fabricated quiet level).
 * This is NOT audio amplitude — the timeline semantics say
 * "Transkript-Abschnitte", never "Pegel". Live Visualizer bars overlay it
 * in gold while playing.
 */
fun cueWaveformAmplitudes(
    cues: List<PublishedTranscriptCue>,
    durationMs: Int,
    barCount: Int = 48
): List<Float> {
    if (durationMs <= 0 || cues.isEmpty() || barCount <= 0) return emptyList()
    val durations = cues.mapNotNull { cue ->
        val start = cue.startMs
        val end = cue.endMs
        if (start != null && end != null && end > start) end - start else null
    }
    val maxCueMs = durations.maxOrNull() ?: return emptyList()
    if (maxCueMs <= 0) return emptyList()
    return List(barCount) { index ->
        val midMs = ((index + 0.5) * durationMs / barCount).toLong()
        val cue = cues.firstOrNull { candidate ->
            val start = candidate.startMs
            val end = candidate.endMs
            start != null && end != null && midMs >= start && midMs < end
        } ?: return@List 0f
        val start = cue.startMs ?: return@List 0f
        val end = cue.endMs ?: return@List 0f
        ((end - start).toFloat() / maxCueMs).coerceIn(0.15f, 1f)
    }
}

/**
 * Podcast player with a cue-synced, tappable transcript (the owner's core loop).
 * Contract with the content backend:
 * - Transcript comes publisher-first, then the durable AI cache; when neither
 *   exists, an installed Whisper model creates a local transcript automatically.
 * - Downloading the large model still requires explicit confirmation.
 * - noticeDe is always rendered (mandatory for AI_GENERATED).
 * - Seek is only offered on real cue timestamps; local transcription runs in
 *   bounded chunks and can be cancelled.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun PodcastPlayerCard(
    mission: MediaImmersionMission,
    audioController: HybridC1AudioController,
    onWordTapped: (String, String, String, String?) -> Unit,
    modifier: Modifier = Modifier,
    showTranscript: Boolean = true,
    segmentStartSec: Int = -1,
    segmentEndSec: Int = -1,
    highlightedWords: List<String> = emptyList(),
    episodeOverride: PodcastEpisodeItem? = null,
    workflowQuestions: List<MediaQuizQuestion> = emptyList(),
    onWorkflowQuizResult: (Map<Int, Boolean>) -> Unit = {},
    showWorkflowControls: Boolean = episodeOverride != null,
    /**
     * Bounded standalone hosts (the saved-podcast bottom sheet) need the card's
     * own scroll. Hosts that already scroll (session/beat columns, the Explore
     * study card) pass false: a scroll root inside their unbounded measure
     * crashes, and content beyond an inner scroll is unreachable for the outer
     * scroller (2 Dec 2026, Instinct).
     */
    scrollableContent: Boolean = true,
    // 3 Dec 2026 (Instinct, Lane J): player card stays pinned, the rest scrolls below it. Needs a bounded height.
    pinnedLayout: Boolean = false,
    /** 3 Dec 2026 Berlin (Instinct, Lane J): immersive family layout (lens, tick progress, transcript sheet). */
    immersive: Boolean = false,
    /** Optional host hook for persisting/restoring the last listening position. */
    onSeekRequested: ((Int) -> Unit)? = null,
    /** Host hook for "Weiter entdecken": null hides the button — never a no-op. */
    onExploreThis: (() -> Unit)? = null,
    /**
     * Host hook for listening-workflow free responses (§11.4): fires with the
     * mission id, the mode name and the draft text when the learner leaves a
     * free-response mode with non-blank text (or the card leaves composition).
     * Responses are production evidence, never auto-graded. Null = drafts
     * stay local to the card (previous behavior).
     */
    onFreeResponse: ((missionId: String, mode: String, text: String) -> Unit)? = null,
    /** Render-test seam (3 Dec 2026, Instinct): shows this transcript instead of loading one. Null in production. */
    transcriptOverride: PublishedTranscript? = null,
    /** Render-test seam: forces the no-transcript state with this reason. */
    unavailableMessageOverride: String? = null
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val asr = remember { PodcastLocalAsrRepository(context) }

    var episodes by remember(mission.id) { mutableStateOf<List<PodcastEpisodeItem>>(emptyList()) }
    var feedLoading by remember(mission.id) { mutableStateOf(false) }
    var feedError by remember(mission.id) { mutableStateOf<String?>(null) }
    var feedRetryTick by remember(mission.id) { mutableIntStateOf(0) }
    var isOnline by remember { mutableStateOf(ConnectivityMonitor.isOnline(context)) }

    LaunchedEffect(mission.podcastFeedId, episodeOverride?.audioUrl, feedRetryTick) {
        if (episodeOverride != null) {
            episodes = emptyList()
            feedLoading = false
            feedError = null
        } else if (mission.podcastFeedId.isNotBlank()) {
            feedLoading = true
            feedError = null
            val onlineNow = ConnectivityMonitor.isOnline(context)
            isOnline = onlineNow
            PodcastRssClient.fetchEpisodes(
                context,
                mission.podcastFeedId,
                forceRefresh = feedRetryTick > 0
            ).fold(
                onSuccess = { episodes = it },
                onFailure = {
                    feedError = if (!onlineNow) {
                        "Keine Verbindung. Der RSS-Feed ist offline nicht erreichbar."
                    } else {
                        it.userFacingGerman("RSS-Feed nicht erreichbar.")
                    }
                }
            )
            isOnline = ConnectivityMonitor.isOnline(context)
            feedLoading = false
        }
    }

    val episode = episodeOverride ?: episodes.firstOrNull()
    // Hoisted once: each repeated `episode?.x` safe call adds K2 data-flow
    // implications to a ~1100-line body (FIR DFA blow-up, OOM after ~55 min).
    val episodeAudioUrl = episode?.audioUrl
    val episodeTitle = episode?.title
    val episodeSourceUrl = episode?.sourceUrl
    val episodeSourceName = episode?.sourceName
    val episodeDurationLabel = episode?.durationLabel
    val episodePubDate = episode?.pubDate
    val episodeFeedId = episode?.feedId
    val episodeArtworkUrl = episode?.artworkUrl
    val podKey = episode?.let { "pod_${it.audioUrl.hashCode()}" }
    val isActive = audioController.activeKey == podKey && podKey != null
    val isPlaying = isActive && audioController.isPlaying
    val positionMs = if (isActive) audioController.positionMs else 0
    val durationMs = if (isActive) audioController.durationMs else 0

    // Real amplitude from the platform Visualizer, sampled on the controller's
    // 250 ms position ticker. When permission/session is unavailable, no bars
    // are drawn and the honest cue timeline remains.
    val meter = remember { PlaybackAmplitudeMeter() }
    val sessionId = audioController.audioSessionId
    DisposableEffect(sessionId, isActive, context) {
        if (isActive && sessionId > 0) meter.attach(context, sessionId) else meter.release()
        onDispose { meter.release() }
    }
    val liveLevel = meter.level
    val meterActive = meter.active
    val liveSamples = remember(sessionId) { mutableStateListOf<Float>() }
    LaunchedEffect(positionMs, isPlaying, sessionId) {
        if (isPlaying && meterActive && sessionId > 0) {
            liveSamples.add(liveLevel.coerceIn(0f, 1f))
            while (liveSamples.size > 48) liveSamples.removeAt(0)
        }
    }

    var seekPositionMs by remember(episodeAudioUrl) { mutableFloatStateOf(0f) }
    var isSeeking by remember(episodeAudioUrl) { mutableStateOf(false) }
    // Seek queued while the duration is unknown (D-45); -1 = none. Keyed per
    // episode so a stale queue never fires into the next episode.
    var pendingSeekMs by remember(episodeAudioUrl) { mutableIntStateOf(-1) }
    var segmentLoopEndMs by rememberSaveable(episodeAudioUrl) { mutableIntStateOf(-1) }
    var workflowMode by rememberSaveable(episodeAudioUrl) { mutableIntStateOf(0) }
    // §04 LISTEN — two listen modes (29 Nov 2026): 0 = transcript-following
    // ("Transkript"), 1 = expression discovery ("Schlüsselstellen"). The
    // doc's literal labels ("Mit Text lernen" / "Ausdrücke entdecken") do
    // not exist anywhere in the repo (exact-phrase search at HEAD
    // e7f5700a: 0 hits), so the modes use the repo's own labels; the doc
    // wording is a content decision, not an implementation string. Keyed per
    // episode like workflowMode. expressionsRevealed is the ListeningSupport
    // key-phrase gate applied here: expressions are discovered after
    // listening, not given away before it.
    var listenMode by rememberSaveable(episodeAudioUrl) { mutableIntStateOf(0) }
    var expressionsRevealed by rememberSaveable(episodeAudioUrl) { mutableStateOf(false) }
    var mainIdeaDraft by rememberSaveable(episodeAudioUrl) { mutableStateOf("") }
    var summaryDraft by rememberSaveable(episodeAudioUrl) { mutableStateOf("") }
    var argumentDraft by rememberSaveable(episodeAudioUrl) { mutableStateOf("") }
    var evidenceDraft by rememberSaveable(episodeAudioUrl) { mutableStateOf("") }
    var counterDraft by rememberSaveable(episodeAudioUrl) { mutableStateOf("") }
    var responseDraft by rememberSaveable(episodeAudioUrl) { mutableStateOf("") }
    val selectedAnswers = remember(episodeAudioUrl) { mutableStateMapOf<Int, Int>() }
    val firstAnswers = remember(episodeAudioUrl) { mutableStateMapOf<Int, Int>() }
    var workflowQuizReported by rememberSaveable(episodeAudioUrl) { mutableStateOf(false) }

    // Free responses become learner evidence (§11.4, 1 Dec 2026): when the
    // learner leaves a free-response mode with text in its draft — or the
    // card leaves composition — the host is told once per distinct text.
    // No auto-grading happens anywhere in this path.
    val reportedResponseKeys = remember(episode?.audioUrl) { mutableStateOf(setOf<String>()) }
    val hostFreeResponse by androidx.compose.runtime.rememberUpdatedState(onFreeResponse)
    fun freeResponseDraftFor(mode: Int): Pair<String, String>? = when (mode) {
        0 -> "hauptaussage" to mainIdeaDraft
        3 -> "zusammenfassung" to summaryDraft
        4 -> "argumentation" to listOf(argumentDraft, evidenceDraft, counterDraft)
            .map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        5 -> "reaktion" to responseDraft
        else -> null
    }
    fun reportFreeResponse(mode: Int) {
        val host = hostFreeResponse ?: return
        val draft = freeResponseDraftFor(mode) ?: return
        val text = draft.second.trim()
        if (text.isEmpty()) return
        val key = "${draft.first}:${text.hashCode()}"
        if (key in reportedResponseKeys.value) return
        reportedResponseKeys.value = reportedResponseKeys.value + key
        host(mission.id, draft.first, text)
    }
    var previousWorkflowMode by remember(episode?.audioUrl) { mutableIntStateOf(workflowMode) }
    LaunchedEffect(workflowMode) {
        if (previousWorkflowMode != workflowMode) {
            reportFreeResponse(previousWorkflowMode)
            previousWorkflowMode = workflowMode
        }
    }
    DisposableEffect(episode?.audioUrl) {
        onDispose { reportFreeResponse(previousWorkflowMode) }
    }

    // Restore the last listening position when this episode is opened again.
    // The controller owns live playback; this map survives episode switches
    // inside the same screen without resetting learner data.
    val lastPositions = remember(mission.id) { mutableStateMapOf<String, Int>() }
    LaunchedEffect(episodeAudioUrl, positionMs) {
        episode?.let { ep -> if (isActive && positionMs > 0) lastPositions[ep.audioUrl] = positionMs }
    }
    // Resume across restarts (30 Nov 2026, Instinct): the in-memory map above
    // covers episode switches on this screen; DataStore covers process death
    // and re-entry days later. Load once per episode, write back every few
    // seconds while a newer position exists.
    LaunchedEffect(episodeAudioUrl) {
        val url = episodeAudioUrl ?: return@LaunchedEffect
        val stored = PodcastPlaybackPrefs.read(context.podcastDataStore, url).toInt()
        if (stored > 0 && (lastPositions[url] ?: 0) <= 0) lastPositions[url] = stored
    }
    LaunchedEffect(episodeAudioUrl) {
        val url = episodeAudioUrl ?: return@LaunchedEffect
        var lastWritten = -1
        while (true) {
            delay(3000)
            val value = lastPositions[url] ?: 0
            if (value > 0 && value != lastWritten) {
                lastWritten = value
                PodcastPlaybackPrefs.write(context.podcastDataStore, url, value.toLong())
            }
        }
    }
    val restoredPositionMs = episode?.let { lastPositions[it.audioUrl] }?.takeIf { it > 0 && !isActive } ?: 0

    var wordContextMs by rememberSaveable(episodeAudioUrl) { mutableIntStateOf(-1) }

    // Saved moment: this episode + position + the cue spoken there, persisted
    // in DataStore (PodcastMomentPrefs) so it survives re-entry. One moment
    // per episode; re-saving overwrites it. No moment exists until the
    // learner saves one — nothing is invented here.
    var savedMoment by remember(episodeAudioUrl) { mutableStateOf<PodcastSavedMoment?>(null) }
    LaunchedEffect(episodeAudioUrl) {
        val key = episodeAudioUrl ?: return@LaunchedEffect
        savedMoment = PodcastMomentPrefs.read(context.podcastDataStore, key)
    }

    // Sleep timer: a real deadline, not an animated countdown. One LaunchedEffect
    // owns the wait and is cancelled automatically on dispose or re-selection.
    var sleepTimer by rememberSaveable(episodeAudioUrl, stateSaver = sleepTimerSaver) { mutableStateOf<SleepTimerState?>(null) }
    var sleepNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var sleepNoticeDe by rememberSaveable(episodeAudioUrl) { mutableStateOf<String?>(null) }
    var showSleepPicker by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(sleepTimer?.deadlineMs) {
        val timer = sleepTimer ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            sleepNowMs = now
            val due = sleepTimerIsDue(now, timer.deadlineMs)
            if (due) {
                val pausedHere = sleepTimerShouldPause(due, isActive, audioController.isPlaying)
                if (pausedHere) audioController.pause()
                sleepNoticeDe = if (pausedHere) {
                    "Einschläfer-Timer: Wiedergabe pausiert."
                } else {
                    "Einschläfer-Timer beendet."
                }
                sleepTimer = null
                break
            }
            delay(1_000L)
        }
    }

    fun commitSeek(targetMs: Int) {
        val clamped = resolveSeekTarget(targetMs, durationMs)
        if (clamped == null) {
            // Duration unknown: queue the seek instead of clamping to 0 and
            // restarting the episode (D-45). The controller drops seeks
            // while unprepared, so an unclamped seek would silently vanish;
            // the duration effect below applies the queued seek once a real
            // duration arrives. The thumb holds the pending position.
            pendingSeekMs = targetMs.coerceAtLeast(0)
            isSeeking = true
            seekPositionMs = pendingSeekMs.toFloat()
            return
        }
        isSeeking = false
        segmentLoopEndMs = -1
        seekPositionMs = clamped.toFloat()
        audioController.seekToMs(clamped)
        onSeekRequested?.invoke(clamped)
    }

    fun playCueAt(startMs: Int) {
        episode?.let { audioController.playPodcastFrom(it, startMs) }
        onSeekRequested?.invoke(startMs)
    }

    LaunchedEffect(positionMs, isSeeking) {
        if (!isSeeking) seekPositionMs = positionMs.toFloat()
    }
    // Apply a seek queued while the duration was unknown (D-45).
    LaunchedEffect(durationMs) {
        if (pendingSeekMs >= 0 && durationMs > 0) {
            val target = pendingSeekMs
            pendingSeekMs = -1
            commitSeek(target)
        }
    }
    LaunchedEffect(isActive, isPlaying, positionMs, segmentLoopEndMs) {
        if (segmentLoopEndMs > 0 && isActive && positionMs >= segmentLoopEndMs) {
            segmentLoopEndMs = -1
            audioController.pause()
        }
    }

    var transcriptState by remember(episodeAudioUrl) { mutableStateOf<TranscriptUi>(TranscriptUi.Loading) }
    var reloadTick by remember { mutableIntStateOf(0) }
    // Transcript scroll + auto-follow live here, above the transcript `when`
    // (D-46): declared inside the Ready branch they were recreated on every
    // reload and the scroll position jumped back to the top. The list state
    // is keyed per episode (a new episode gets a fresh scroll position) and
    // saveable (survives process death, like rememberLazyListState);
    // autoFollow is keyed per mission, as before.
    val transcriptListState = rememberSaveable(
        episodeAudioUrl,
        saver = LazyListState.Saver
    ) { LazyListState() }
    var autoFollow by remember(mission.id) { mutableStateOf(true) }
    LaunchedEffect(episodeAudioUrl, reloadTick, showTranscript) {
        if (!showTranscript) return@LaunchedEffect
        val ep = episode ?: return@LaunchedEffect
        if (transcriptOverride != null) {
            transcriptState = TranscriptUi.Ready(transcriptOverride)
            return@LaunchedEffect
        }
        if (unavailableMessageOverride != null) {
            transcriptState = TranscriptUi.Unavailable(unavailableMessageOverride)
            return@LaunchedEffect
        }
        transcriptState = TranscriptUi.Loading
        transcriptState = asr.loadAvailable(ep).fold(
            onSuccess = { TranscriptUi.Ready(it) },
            onFailure = {
                TranscriptUi.Unavailable(
                    it.userFacingGerman("Für diese Folge ist kein Transkript verfügbar.")
                )
            }
        )
    }

    val asrStatus by asr.status.collectAsState()
    var modelReady by remember { mutableStateOf(asr.modelReady) }
    LaunchedEffect(asrStatus.phase) {
        modelReady = asr.modelReady
        if (asrStatus.phase == "READY" && asrStatus.audioUrl == episodeAudioUrl) reloadTick++
    }

    var showModelDownloadConfirm by rememberSaveable { mutableStateOf(false) }
    var createErrorDe by rememberSaveable(episodeAudioUrl) { mutableStateOf<String?>(null) }
    var autoTranscriptionStarted by remember(episodeAudioUrl) { mutableStateOf(false) }
    var transcriptionRetryTick by remember { mutableIntStateOf(0) }
    var asrJob by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(Unit) {
        onDispose { asrJob?.cancel() }
    }

    LaunchedEffect(
        episodeAudioUrl,
        showTranscript,
        transcriptState,
        modelReady,
        asrStatus.phase,
        transcriptionRetryTick
    ) {
        val ep = episode ?: return@LaunchedEffect
        val canStart = asrStatus.phase in setOf("IDLE", "READY", "FAILED", "CANCELLED")
        if (
            !showTranscript ||
            transcriptState !is TranscriptUi.Unavailable ||
            !modelReady ||
            !WhisperRecognizer.isNativeAvailable ||
            !canStart ||
            autoTranscriptionStarted
        ) return@LaunchedEffect

        autoTranscriptionStarted = true
        createErrorDe = null
        asrJob = scope.launch {
            try {
                asr.createLocalTranscript(ep).fold(
                    onSuccess = { transcriptState = TranscriptUi.Ready(it) },
                    onFailure = {
                        createErrorDe = it.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.")
                    }
                )
            } finally {
                asrJob = null
            }
        }
    }

    // Shared by the hero visualization and the transcript list: the currently
    // active cue is derived from real timestamps and the real playhead.
    val readyTranscript = transcriptState as? TranscriptUi.Ready
    val activeCueIndex = readyTranscript?.transcript?.cues?.indexOfFirst { cue ->
        val cueStart = cue.startMs
        val cueEnd = cue.endMs
        cueStart != null && cueEnd != null &&
            isActive && positionMs >= cueStart && positionMs < cueEnd
    } ?: -1

    // The workflow section grows well past a phone viewport. In bounded
    // standalone hosts a scrollable root keeps every control reachable; the
    // nested transcript LazyColumn has a bounded max height, so it remains
    // safe inside this scroll container. Scrolling hosts set
    // scrollableContent=false and the content flows into their scroller.
    if (immersive) {
        val b = com.example.ui.ds.PaletteB
        val tlMs = durationMs.takeIf { it > 0 } ?: parseDurationLabelMs(episodeDurationLabel.orEmpty())
        val shown = if (isSeeking) seekPositionMs.toInt() else positionMs
        val frac = if (tlMs > 0) (shown.toFloat() / tlMs).coerceIn(0f, 1f) else 0f
        val cues = readyTranscript?.transcript?.cues ?: emptyList()
        var sheetExpanded by remember { mutableStateOf(true) }
        var showSourceSheet by remember { mutableStateOf(false) }
        Box(modifier = modifier.testTag("podcast_immersive_root")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(b.BgTop, b.BgMid, b.BgBase)))
                .testTag("podcast_immersive"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    "PODCAST · ${(episodeSourceName ?: mission.sourceName).uppercase()}",
                    style = com.example.ui.ds.DaylightLabel,
                    color = b.TextSecondary.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 56.dp)
                )
                SourceInfoButton(
                    onClick = { showSourceSheet = true },
                    tag = "podcast_source_info",
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
                )
            }
            Text(
                episodeTitle ?: mission.title,
                style = com.example.ui.ds.daylightSerif(30.sp),
                color = b.TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp).padding(top = 6.dp).testTag("podcast_title")
            )
            MediaLens(
                photoModel = episodeArtworkUrl?.takeIf { it.isNotBlank() },
                progress = frac,
                playing = isPlaying,
                onToggle = {
                    val ep = episode
                    if (ep != null) {
                        if (!isActive && restoredPositionMs > 0) {
                            audioController.playPodcastFrom(ep, restoredPositionMs)
                            onSeekRequested?.invoke(restoredPositionMs)
                        } else {
                            audioController.togglePodcastStream(ep)
                        }
                    }
                },
                onScrub = { f ->
                    if (tlMs > 0) {
                        isSeeking = true
                        seekPositionMs = f * tlMs
                    }
                },
                onScrubDone = { if (isSeeking) commitSeek(seekPositionMs.toInt()) },
                fallbackTitle = episodeTitle ?: "",
                modifier = Modifier.fillMaxWidth(0.60f).padding(top = 12.dp)
            )
            Text(
                "${formatPlaybackTimeMs(shown)} / ${if (tlMs > 0) formatPlaybackTimeMs(tlMs) else "--:--"}",
                style = com.example.ui.ds.DaylightLabel,
                color = b.AccentVioletLight,
                modifier = Modifier.padding(top = 6.dp).testTag("podcast_time")
            )
            Row(
                Modifier.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkipDisc(10, false, {
                    segmentLoopEndMs = -1
                    audioController.seekByMs(-10_000)
                    onSeekRequested?.invoke(seekTargetMs(positionMs, -10_000, durationMs))
                }, "podcast_skip_back")
                MediaChip(formatSpeedLabel(audioController.playbackSpeed), {
                    val speeds = listOf(0.75f, 1f, 1.25f, 1.45f)
                    val ci = speeds.indexOfFirst { kotlin.math.abs(it - audioController.playbackSpeed) < 0.01f }
                    audioController.updateSpeed(speeds[(ci + 1) % speeds.size])
                }, "podcast_speed")
                SkipDisc(10, true, {
                    segmentLoopEndMs = -1
                    audioController.seekByMs(10_000)
                    onSeekRequested?.invoke(seekTargetMs(positionMs, 10_000, durationMs))
                }, "podcast_skip_forward")
                IconDisc(
                    com.example.ui.icons.AppIcon.TIMER,
                    if (sleepTimer == null) "Einschläfer" else "Einschläfer an",
                    { showSleepPicker = true },
                    "podcast_sleep_button",
                    armed = sleepTimer != null
                )
            }
            Spacer(Modifier.height(4.dp))
            val unavailable = transcriptState as? TranscriptUi.Unavailable
            TranscriptSheet(
                cues = cues,
                activeIndex = activeCueIndex,
                listState = transcriptListState,
                follow = autoFollow,
                onFollowChange = { autoFollow = it },
                expanded = sheetExpanded,
                onExpandedChange = { sheetExpanded = it },
                onSeek = { commitSeek(it) },
                onWordTapped = { w, s -> onWordTapped(w, s, episodeTitle ?: mission.title, episodeSourceUrl ?: episodeAudioUrl) },
                modifier = Modifier.weight(1f),
                emptyTitle = if (readyTranscript == null) "Kein Transkript" else null,
                emptyReason = unavailable?.messageDe ?: "Das Transkript wird geladen."
            )
        }
        if (showSourceSheet) {
            SourceSheet(
                lines = listOf(
                    "Quelle" to (episodeSourceName ?: mission.sourceName),
                    "Folge" to listOfNotNull(episode?.pubDate, episodeDurationLabel).filter { it.isNotBlank() }.joinToString(" · "),
                    "Bild" to "Cover des Anbieters: ${(episodeSourceName ?: mission.sourceName)}",
                    "Transkript" to when (transcriptState) {
                        is TranscriptUi.Ready -> "Vom Anbieter veröffentlicht oder lokal erstellt."
                        is TranscriptUi.Unavailable -> (transcriptState as TranscriptUi.Unavailable).messageDe
                        else -> ""
                    }
                ),
                onDismiss = { showSourceSheet = false },
                actionLabel = (episodeSourceUrl ?: episodeAudioUrl)?.takeIf { it.isNotBlank() }?.let { "Original öffnen" },
                actionTag = "podcast_open_original",
                onAction = { (episodeSourceUrl ?: episodeAudioUrl)?.let { uriHandler.openUri(it) } }
            )

        }
        }
    } else
    Column(
        modifier = if (scrollableContent && !pinnedLayout) modifier.verticalScroll(rememberScrollState()) else modifier,
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        // Immersive listening stage: real metadata is the artwork, real cue
        // timestamps are the visualization. No fabricated cover or waveform.
        DsCard(contentPadding = DsSpace.md) {
            val cueStartsMs = remember(readyTranscript) {
                readyTranscript?.transcript?.cues?.mapNotNull { it.startMs?.toInt() } ?: emptyList()
            }
            // Pre-playback the controller reports no duration yet; the RSS
            // duration label is the fallback so the strip and cue markers are
            // visible before the first play (0 when the label is not a
            // duration — then the strip stays empty, honestly).
            val timelineDurationMs = durationMs.takeIf { it > 0 }
                ?: parseDurationLabelMs(episodeDurationLabel.orEmpty())
            val cueWaveform = remember(readyTranscript, timelineDurationMs) {
                cueWaveformAmplitudes(
                    readyTranscript?.transcript?.cues ?: emptyList(),
                    timelineDurationMs
                )
            }
            val statusText = when {
                isActive && audioController.isLoading -> "Puffert …"
                isPlaying -> "Läuft"
                isActive -> "Pausiert"
                else -> "Bereit"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PODCAST · ${(episodeSourceName ?: mission.sourceName).uppercase()}",
                    style = DsKickerStyle,
                    color = palette.accentFor(DsMood.PRIMARY),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(DsSpace.sm))
                // Filled status chip, no outline (3 Dec 2026, Instinct): ember when playing,
                // charcoal otherwise. UNCOMPILED.
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (isPlaying) com.example.ui.ds.PaletteB.AccentViolet else com.example.ui.ds.PaletteB.ElevatedSurface)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("podcast_player_status")
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPlaying) com.example.ui.ds.PaletteB.CardSurface else com.example.ui.ds.PaletteB.TextPrimary,
                        maxLines = 1
                    )
                }
            }

            // Dominant square artwork (reference: the artwork IS the player):
            // one full-width 1:1 cover, title/meta/waveform/controls below it.
            // The old compact/wide split is gone — the square is the hero at
            // every width, so there is no second composition to keep in sync.
            Column(
                modifier = Modifier.testTag("podcast_hero"),
                verticalArrangement = Arrangement.spacedBy(DsSpace.md)
            ) {
                EditorialCoverPanel(
                    title = episodeTitle ?: mission.title,
                    pubDate = episodePubDate.orEmpty(),
                    durationLabel = episodeDurationLabel.orEmpty(),
                    artworkUrl = episodeArtworkUrl,
                    artworkPublisher = episodeSourceName ?: mission.sourceName,
                    modifier = Modifier.fillMaxWidth().aspectRatio(if (pinnedLayout) 16f / 9f else 1f) // pinned: compact 16:9 cover
                )
                if (!pinnedLayout) EpisodeMetaLine(
                    episode = episode,
                    isPlaying = isPlaying,
                    restoredPositionMs = restoredPositionMs
                )
            }

            // Feed-level access terms (e.g. BR no-archive) + official companion link
            val feedSpec = remember(episodeFeedId) {
                episode?.let { PodcastRssClient.feedForId(it.feedId) }
            }
            feedSpec?.accessNoteDe?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            feedSpec?.companionUrl?.let { url ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
                        .clickable { uriHandler.openUri(url) }
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = "Offizielles Archiv / Manuskripte ↗",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                }
            }
            when {
                feedLoading -> Column(
                    modifier = Modifier.testTag("podcast_feed_loading"),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    SkeletonBar(0.55f, 18.dp)
                    SkeletonBar(1f, 6.dp)
                    // No radius token (28 Nov 2026): 22.dp is half of this 44.dp bar (fully rounded), not a scale step.
                    SkeletonBar(1f, 44.dp, 22.dp)
                    Text(
                        text = "Folge wird geladen …",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                feedError != null -> Column(
                    modifier = Modifier.testTag("podcast_feed_error"),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Text(
                        text = feedError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accentFor(DsMood.DANGER)
                    )
                    if (!isOnline) {
                        Text(
                            text = "Offline: gespeicherte Transkripte bleiben lesbar. Der Feed braucht eine Verbindung.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    TextButton(
                        onClick = {
                            isOnline = ConnectivityMonitor.isOnline(context)
                            feedRetryTick++
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("podcast_feed_retry")
                    ) { Text("Erneut versuchen") }
                }
                episode != null -> {
                    val shownMs = if (isSeeking) seekPositionMs.toInt() else positionMs
                    // Primary action first (29 Nov 2026, G2 + directive §3.4
                    // HÖREN): play/pause sits directly under the hero, above
                    // the fold — the device test asserts "Abspielen" displayed
                    // at launch, and it was buried under timeline + slider +
                    // skip row. Controls stay reachable and quiet; the
                    // waveform below remains the episode's shape.
                    // 1 Dec 2026 (owner ref 1, player): the primary transport
                    // is one large centered circular play/pause button with a
                    // quiet caption, like the reference listening screen —
                    // the text button becomes the circle. Same click logic,
                    // same states; caption keeps the label visible and
                    // TalkBack gets an explicit description.
                    val playPauseLabel = when {
                        isPlaying -> "Pause"
                        isActive -> "Weiter hören"
                        else -> "Abspielen"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("podcast_play_pause"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (pinnedLayout) 52.dp else 76.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(com.example.ui.ds.PaletteB.AccentVioletLight)
                                .clickable(role = Role.Button) {
                                    if (!isActive && restoredPositionMs > 0) {
                                        audioController.playPodcastFrom(episode, restoredPositionMs)
                                        onSeekRequested?.invoke(restoredPositionMs)
                                    } else {
                                        audioController.togglePodcastStream(episode)
                                    }
                                }
                                .semantics { contentDescription = playPauseLabel }
                                .testTag("podcast_play_pause_circle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(26.dp)) {
                                val c = androidx.compose.ui.graphics.Color(
                                    palette.imprintStageBg.value
                                )
                                if (isPlaying) {
                                    val barW = size.width * 0.22f
                                    val gap = size.width * 0.18f
                                    val left = (size.width - 2 * barW - gap) / 2f
                                    drawRect(c, topLeft = Offset(left, 0f), size = androidx.compose.ui.geometry.Size(barW, size.height))
                                    drawRect(c, topLeft = Offset(left + barW + gap, 0f), size = androidx.compose.ui.geometry.Size(barW, size.height))
                                } else {
                                    val path = androidx.compose.ui.graphics.Path().apply {
                                        moveTo(size.width * 0.18f, size.height * 0.06f)
                                        lineTo(size.width * 0.86f, size.height * 0.5f)
                                        lineTo(size.width * 0.18f, size.height * 0.94f)
                                        close()
                                    }
                                    drawPath(path, c)
                                }
                            }
                        }
                        if (!pinnedLayout) Text(
                            text = playPauseLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    // Cue boundaries and playhead are real; live bars, when
                    // present, are real Visualizer RMS samples from this session.
                    // The seek Slider below still uses the real controller
                    // duration only; the timeline alone takes the label fallback.
                    // The waveform is the episode's shape (§3.4): prominent,
                    // labelled as the transcript sections it is — not a
                    // progress bar with decoration.
                    // Audit P2 (3 Dec 2026, Instinct, lane I): with no transcript cues,
                    // no waveform and no live samples the section drew one dot and an
                    // empty bar at "-:--", which read as broken. Say so honestly until
                    // metadata exists.
                    val hasWaveformData = cueStartsMs.isNotEmpty() || cueWaveform.isNotEmpty() || liveSamples.isNotEmpty()
                    if (hasWaveformData) {
                    Text(
                        text = "Wellenform · Transkript-Abschnitte",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("podcast_waveform_label")
                    )
                    ListeningTimeline(
                        positionMs = shownMs,
                        durationMs = timelineDurationMs,
                        cueStartsMs = cueStartsMs,
                        cueWaveform = cueWaveform,
                        liveSamples = liveSamples.toList(),
                        activeCueFraction = if (activeCueIndex >= 0) {
                            timelineFraction(
                                readyTranscript?.transcript?.cues?.getOrNull(activeCueIndex)?.startMs?.toInt() ?: 0,
                                durationMs
                            )
                        } else null
                    )
                    } else {
                    // Calm placeholder (Lane O 58, 3 Dec 2026, Instinct): soft bars, no dot, no empty track.
                    val phBar = palette.borderStroke
                    Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
                        val n = 36
                        val step = size.width / n
                        for (i in 0 until n) {
                            val frac = 0.25f + 0.55f * kotlin.math.abs(kotlin.math.sin(i * 0.55f))
                            val bh = size.height * frac
                            drawRoundRect(
                                color = phBar,
                                topLeft = androidx.compose.ui.geometry.Offset(i * step + step * 0.25f, (size.height - bh) / 2f),
                                size = androidx.compose.ui.geometry.Size(step * 0.5f, bh),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(step * 0.25f)
                            )
                        }
                    }
                    Text(
                        text = "Wellenform folgt beim Abspielen",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("podcast_waveform_pending")
                    )
                    }
                    Slider(
                        value = seekPositionMs.coerceIn(0f, durationMs.coerceAtLeast(0).toFloat()),
                        onValueChange = {
                            isSeeking = true
                            segmentLoopEndMs = -1
                            seekPositionMs = it
                        },
                        onValueChangeFinished = { commitSeek(seekPositionMs.toInt()) },
                        valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                        enabled = isActive && durationMs > 0,
                        // §7 a11y (30 Nov 2026, Instinct): the seek slider had
                        // no label — TalkBack read a bare percentage.
                        modifier = Modifier
                            .testTag("podcast_seek")
                            .semantics {
                                contentDescription = "Abspielposition"
                                stateDescription = "${formatPlaybackTimeMs(shownMs.toInt())} von ${if (durationMs > 0) formatPlaybackTimeMs(durationMs.toInt()) else "unbekannt"}"
                            }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatPlaybackTimeMs(shownMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.textSecondary,
                            modifier = Modifier.testTag("podcast_elapsed")
                        )
                        // §04 LISTEN — time as played / total ("08:42 / 22:16",
                        // 29 Nov 2026). The remaining time was the same
                        // information as a negative and is dropped; the total
                        // is honest (unknown duration still shows "–:––").
                        Text(
                            text = if (durationMs > 0) formatPlaybackTimeMs(durationMs) else "–:––",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.textSecondary,
                            modifier = Modifier.testTag("podcast_total")
                        )
                    }
                    // Lane J (3 Dec 2026 Berlin, Instinct, spec Lane O): filled Secondary buttons with icon + label;
                    // the sleep button turns Primary while a timer is armed.
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        val seekEnabled = isActive && durationMs > 0
                        com.example.ui.ds.DsButton(
                            text = if (pinnedLayout) "−10" else "−10 s",
                            onClick = {
                                if (seekEnabled) {
                                    segmentLoopEndMs = -1
                                    audioController.seekByMs(-10_000)
                                    onSeekRequested?.invoke(seekTargetMs(positionMs, -10_000, durationMs))
                                }
                            },
                            tone = com.example.ui.ds.DsButtonTone.Secondary,
                            tag = "podcast_skip_back",
                            leadingIcon = if (pinnedLayout) null else ({ ThemeIcon(icon = com.example.ui.icons.AppIcon.CHEVRON_LEFT, size = 18.dp, tint = com.example.ui.ds.DaylightColors.Ivory) })
                        )
                        com.example.ui.ds.DsButton(
                            text = if (pinnedLayout) "+10" else "+10 s",
                            onClick = {
                                if (seekEnabled) {
                                    segmentLoopEndMs = -1
                                    audioController.seekByMs(10_000)
                                    onSeekRequested?.invoke(seekTargetMs(positionMs, 10_000, durationMs))
                                }
                            },
                            tone = com.example.ui.ds.DsButtonTone.Secondary,
                            tag = "podcast_skip_forward",
                            leadingIcon = if (pinnedLayout) null else ({
                                ThemeIcon(
                                    icon = com.example.ui.icons.AppIcon.CHEVRON_LEFT,
                                    modifier = Modifier.graphicsLayer { rotationZ = 180f },
                                    size = 18.dp,
                                    tint = com.example.ui.ds.DaylightColors.Ivory
                                )
                            })
                        )
                        val speeds = listOf(0.75f, 1f, 1.25f, 1.45f)
                        com.example.ui.ds.DsButton(
                            text = if (pinnedLayout) formatSpeedLabel(audioController.playbackSpeed) else "Tempo ${formatSpeedLabel(audioController.playbackSpeed)}",
                            onClick = {
                                val currentIndex = speeds.indexOfFirst {
                                    kotlin.math.abs(it - audioController.playbackSpeed) < 0.01f
                                }.coerceAtLeast(0)
                                audioController.updateSpeed(speeds[(currentIndex + 1) % speeds.size])
                            },
                            tone = com.example.ui.ds.DsButtonTone.Secondary,
                            tag = "podcast_speed",
                            leadingIcon = { ThemeIcon(icon = com.example.ui.icons.AppIcon.PROGRESS, size = 18.dp, tint = com.example.ui.ds.DaylightColors.Ivory) }
                        )
                        com.example.ui.ds.DsButton(
                            text = if (pinnedLayout) "" else if (sleepTimer == null) "Einschläfer" else "Einschläfer · an",
                            onClick = { showSleepPicker = true },
                            tone = if (sleepTimer == null) com.example.ui.ds.DsButtonTone.Secondary else com.example.ui.ds.DsButtonTone.Primary,
                            tag = "podcast_sleep_button",
                            leadingIcon = {
                                ThemeIcon(
                                    icon = com.example.ui.icons.AppIcon.TIMER,
                                    size = 18.dp,
                                    tint = if (sleepTimer == null) com.example.ui.ds.DaylightColors.Ivory else com.example.ui.ds.DaylightColors.Ink
                                )
                            }
                        )
                    }
                    // Local val instead of sleepTimer!! (P2-9): the null check
                    // above does not smart-cast a mutable state delegate.
                    sleepTimer?.let { timer ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Timer: ${formatPlaybackTimeMs(sleepTimerRemainingMs(sleepNowMs, timer.deadlineMs).toInt())}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = palette.accentFor(DsMood.PRIMARY),
                                modifier = Modifier.testTag("podcast_sleep_remaining")
                            )
                            TextButton(
                                onClick = { sleepTimer = null; sleepNoticeDe = null },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("podcast_sleep_cancel")
                            ) { Text("Timer abbrechen") }
                        }
                    }
                    sleepNoticeDe?.let { notice ->
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier.testTag("podcast_sleep_notice")
                        )
                    }
                    // Reference actions, in the app's German: "Weiter entdecken"
                    // opens more from this source (host hook; hidden when the
                    // host cannot offer it) and "Moment speichern" persists
                    // this episode + position + spoken cue in DataStore.
                    // Pinned layout (3 Dec 2026, Instinct): the save-moment row is left out to give the transcript the room.
                    if (!pinnedLayout) Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        if (onExploreThis != null) {
                            DsGhostAction(
                                text = "Weiter entdecken",
                                onClick = onExploreThis,
                                modifier = Modifier.weight(1f),
                                testTag = "podcast_explore_this"
                            )
                        }
                        com.example.ui.ds.DsButton(
                            text = "Moment speichern",
                            tone = com.example.ui.ds.DsButtonTone.Secondary,
                            leadingIcon = { ThemeIcon(icon = com.example.ui.icons.AppIcon.PIN, size = 18.dp, tint = com.example.ui.ds.DaylightColors.Ivory) },
                            onClick = {
                                val ep = episode ?: return@DsButton
                                val cueText = readyTranscript?.transcript?.cues
                                    ?.getOrNull(activeCueIndex)?.text.orEmpty()
                                val momentMs = shownMs
                                scope.launch {
                                    PodcastMomentPrefs.write(
                                        context.podcastDataStore,
                                        ep.audioUrl,
                                        momentMs.toLong(),
                                        cueText
                                    )
                                    savedMoment = PodcastSavedMoment(
                                        positionMs = momentMs.toLong(),
                                        cueText = cueText,
                                        savedAtMs = System.currentTimeMillis()
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            tag = "podcast_save_moment"
                        )
                    }
                    savedMoment?.let { moment ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DsPill(
                                text = "Moment gespeichert bei ${formatPlaybackTimeMs(moment.positionMs.toInt())}",
                                mood = DsMood.GOLD,
                                modifier = Modifier.testTag("podcast_saved_moment")
                            )
                            TextButton(
                                onClick = { commitSeek(moment.positionMs.toInt()) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("podcast_saved_moment_seek")
                            ) { Text("Zum Moment") }
                        }
                    }
                    if (isActive && audioController.isLoading && !isPlaying) {
                        Row(
                            modifier = Modifier.testTag("podcast_buffering"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                        ) {
                            DsPill(text = "Puffert …", mood = DsMood.NEUTRAL)
                            Text(
                                text = "Audio wird vorbereitet …",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    if (segmentStartSec >= 0 && segmentEndSec > segmentStartSec) {
                        DsGlowButton(
                            text = "Ausschnitt abspielen ($segmentStartSec–$segmentEndSec s)",
                            onClick = {
                                segmentLoopEndMs = segmentEndSec * 1000
                                audioController.playPodcastFrom(episode, segmentStartSec * 1000)
                                onSeekRequested?.invoke(segmentStartSec * 1000)
                            },
                            mood = DsMood.SECONDARY
                        )
                        Text(
                            text = "Hör den definierten Ausschnitt so oft du brauchst — Wiederholen ist Strategie, kein Fehler.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    if (isActive && audioController.errorMessage != null) {
                        Column(
                            modifier = Modifier.testTag("podcast_audio_error"),
                            verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                        ) {
                            Text(
                                text = audioController.errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentFor(DsMood.DANGER)
                            )
                            TextButton(
                                onClick = { audioController.togglePodcastStream(episode) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Erneut versuchen") }
                        }
                    }
                }
            }
        }

        // Lane J (3 Dec 2026 Berlin, Instinct, spec Lane O): the transcript sits directly under the player card.
        Column(
            modifier = if (pinnedLayout) Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()) else Modifier,
            verticalArrangement = Arrangement.spacedBy(DsSpace.md)
        ) {
        if (showTranscript && (!showWorkflowControls || workflowMode == 2)) {
            DsCard {
                val ready = transcriptState as? TranscriptUi.Ready
                DsSectionHeader(
                    title = "Transkript",
                    trailing = {
                        when {
                            ready?.transcript?.provenance == "AI_GENERATED" ->
                                DsPill(text = "KI-generiert", mood = DsMood.GOLD)
                            ready != null -> DsPill(text = "Verlag", mood = DsMood.NEUTRAL)
                            else -> Unit
                        }
                    }
                )
                // §04 LISTEN — two listen modes (29 Nov 2026). "Transkript": the
                // transcript follows the audio and the current phrase is the
                // visual centre (centrepiece in the Ready branch below).
                // "Schlüsselstellen": expression discovery from the mission's
                // key collocations, gated behind the listening attempt like
                // ListeningSupport's key-phrase strip. The switch lives in this
                // card — not the workflow card — so both modes exist in every
                // host: the Entdecken host renders no workflow controls.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { listenMode = 0 }
                            .testTag("podcast_listen_mode_transcript")
                    ) {
                        DsPill(
                            text = "Transkript",
                            mood = if (listenMode == 0) DsMood.PRIMARY else DsMood.NEUTRAL
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { listenMode = 1 }
                            .testTag("podcast_listen_mode_expressions")
                    ) {
                        DsPill(
                            text = "Schlüsselstellen",
                            mood = if (listenMode == 1) DsMood.PRIMARY else DsMood.NEUTRAL
                        )
                    }
                }
                if (listenMode == 1) {
                    ListeningExpressionsMode(
                        keyPhrases = mission.keyCollocationsToCatch,
                        cues = ready?.transcript?.cues ?: emptyList(),
                        activeCueIndex = activeCueIndex,
                        revealed = expressionsRevealed,
                        onReveal = { expressionsRevealed = true },
                        onWordTapped = { word, sentence ->
                            // Snapshot the listening position BEFORE the host
                            // opens meaning/save actions, so context survives.
                            wordContextMs = positionMs
                            onWordTapped(
                                word,
                                sentence,
                                episodeTitle ?: mission.title,
                                episodeSourceUrl ?: episodeAudioUrl
                            )
                        },
                        onSeekToCue = { startMs -> playCueAt(startMs) },
                        highlightedWords = highlightedWords
                    )
                } else when (val state = transcriptState) {
                    TranscriptUi.Loading -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        SkeletonBar(1f, 12.dp)
                        SkeletonBar(0.92f, 12.dp)
                        SkeletonBar(0.7f, 12.dp)
                        Text(
                            text = "Transkript wird gesucht …",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    is TranscriptUi.Ready -> {
                        PodcastTranscriptReadyContent(
                            transcript = state.transcript,
                            activeCueIndex = activeCueIndex,
                            isActive = isActive,
                            transcriptListState = transcriptListState,
                            autoFollow = autoFollow,
                            onAutoFollowChanged = { autoFollow = it },
                            wordContextMs = wordContextMs,
                            onWordContextSeek = { commitSeek(it) },
                            onWordTapped = { word, sentence ->
                                wordContextMs = positionMs
                                onWordTapped(
                                    word,
                                    sentence,
                                    episodeTitle ?: mission.title,
                                    episodeSourceUrl ?: episodeAudioUrl
                                )
                            },
                            onSeekToCue = { playCueAt(it) },
                            highlightedWords = highlightedWords
                        )
                    }
                    is TranscriptUi.Unavailable -> {
                        // G11 (2 Dec 2026, Instinct): while a publisher check or local
                        // transcription runs for this episode, show only its progress
                        // below, not the "no transcript" dead-end line.
                        val transcriptionBusy = (asrStatus.audioUrl == null || asrStatus.audioUrl == episodeAudioUrl) &&
                            asrStatus.phase in setOf(
                                "MODEL_DOWNLOAD", "PUBLISHER_CHECK", "AUDIO_DOWNLOAD", "DECODING", "TRANSCRIBING"
                            )
                        if (!transcriptionBusy) {
                            // 3 Dec 2026 (Instinct, Lane J): two lines, headline then reason.
                            Column(
                                modifier = Modifier.testTag("podcast_no_transcript"),
                                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                            ) {
                                Text(
                                    text = "Kein Transkript",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = state.messageDe,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // ASR progress / failure for THIS episode
                        val forThisEpisode = asrStatus.audioUrl == null || asrStatus.audioUrl == episodeAudioUrl
                        if (forThisEpisode) {
                            when (asrStatus.phase) {
                                "MODEL_DOWNLOAD", "PUBLISHER_CHECK", "AUDIO_DOWNLOAD", "DECODING", "TRANSCRIBING" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
                                        ) {
                                            Text(
                                                text = when (asrStatus.phase) {
                                                    "MODEL_DOWNLOAD" -> "Sprachmodell wird geladen …"
                                                    "PUBLISHER_CHECK" -> "Verlagstranskript wird geprüft …"
                                                    "AUDIO_DOWNLOAD" -> "Audio wird geladen …"
                                                    "DECODING" -> "Audio wird vorbereitet …"
                                                    else -> "Transkript wird in kurzen Abschnitten erstellt …"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (asrJob?.isActive == true) {
                                                TextButton(onClick = { asrJob?.cancel() }) {
                                                    Text("Abbrechen")
                                                }
                                            }
                                        }
                                        asrStatus.progress?.let {
                                            DsLinearProgress(progress = it, mood = DsMood.PRIMARY)
                                        }
                                    }
                                }
                                "FAILED" -> Text(
                                    text = asrStatus.errorDe ?: "Transkript konnte nicht erstellt werden.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.accentFor(DsMood.DANGER)
                                )
                                "CANCELLED" -> Text(
                                    text = "Transkription abgebrochen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                else -> Unit
                            }
                        }
                        createErrorDe?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentFor(DsMood.DANGER)
                            )
                        }

                        // Model downloads require consent; an installed model handles missing transcripts locally.
                        if (episode != null) {
                            if (!WhisperRecognizer.isNativeAvailable) {
                                Text(
                                    text = "Lokale Transkription ist in diesem App-Build nicht enthalten.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            } else if (!modelReady) {
                                DsGlowButton(
                                    text = "Whisper-Modell herunterladen",
                                    onClick = { showModelDownloadConfirm = true },
                                    mood = DsMood.PRIMARY
                                )
                                Text(
                                    text = PodcastLocalAsrRepository.MODEL_LABEL_DE +
                                        ". Einmalig, bleibt auf diesem Gerät.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            } else {
                                Text(
                                    text = when {
                                        asrStatus.phase == "FAILED" && forThisEpisode ->
                                            "Whisper-Transkription fehlgeschlagen."
                                        asrStatus.phase == "CANCELLED" && forThisEpisode ->
                                            "Transkription abgebrochen; du kannst sie erneut starten."
                                        else ->
                                            "Kein Anbieter-Transkript verfügbar. Whisper erstellt ein lokales Transkript in kurzen Abschnitten."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                if (asrStatus.phase in setOf("FAILED", "CANCELLED") && forThisEpisode) {
                                    DsGlowButton(
                                        text = "Erneut versuchen",
                                        onClick = {
                                            autoTranscriptionStarted = false
                                            transcriptionRetryTick++
                                        },
                                        mood = DsMood.PRIMARY
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showWorkflowControls) {
            DsCard {
                DsSectionHeader(title = "Hörweg – frei wählbar")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                ) {
                    listOf("Hören", "Fragen", "Transkript", "Zusammenfassen", "Argumente", "Reagieren")
                        .forEachIndexed { index, label ->
                            TextButton(
                                onClick = { workflowMode = index },
                                modifier = androidx.compose.ui.Modifier
                                    .wrapContentWidth(align = Alignment.CenterHorizontally)
                                    .testTag("podcast_workflow_tab_$label")
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (workflowMode == index) {
                                        palette.accentFor(DsMood.PRIMARY)
                                    } else {
                                        palette.textSecondary
                                    }
                                )
                            }
                        }
                }
                when (workflowMode) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        Text(
                            "Höre zuerst ohne Transkript. Du kannst direkt springen, pausieren oder schwierige Ausschnitte wiederholen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        OutlinedTextField(
                            value = mainIdeaDraft,
                            onValueChange = { mainIdeaDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Hauptaussage nach dem ersten Hören") },
                            supportingText = { Text("Optional; wird nicht automatisch bewertet.") },
                            minLines = 2
                        )
                    }
                    1 -> {
                        PodcastWorkflowQuestionStage(
                            questions = workflowQuestions,
                            selectedAnswers = selectedAnswers,
                            firstAnswers = firstAnswers,
                            workflowQuizReported = workflowQuizReported,
                            onWorkflowQuizReported = { workflowQuizReported = true },
                            onWorkflowQuizResult = onWorkflowQuizResult
                        )
                    }
                    3 -> {
                        OutlinedTextField(
                            value = summaryDraft,
                            onValueChange = { summaryDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Kernaussage in eigenen Worten") },
                            supportingText = {
                                Text("Deine Zusammenfassung wird nicht automatisch bewertet.")
                            },
                            minLines = 3
                        )
                    }
                    4 -> Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        Text(
                            "Halte die Position, einen hörbaren Beleg und eine Gegenposition fest.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        OutlinedTextField(
                            value = argumentDraft,
                            onValueChange = { argumentDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Position oder Argument") },
                            minLines = 2
                        )
                        OutlinedTextField(
                            value = evidenceDraft,
                            onValueChange = { evidenceDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Beleg aus dem Gehörten") },
                            minLines = 2
                        )
                        OutlinedTextField(
                            value = counterDraft,
                            onValueChange = { counterDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Einwand oder Gegenposition") },
                            minLines = 2
                        )
                    }
                    5 -> {
                        OutlinedTextField(
                            value = responseDraft,
                            onValueChange = { responseDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Haltung erschließen und selbst antworten") },
                            supportingText = {
                                Text("Formuliere, woran du die Haltung erkennst und wie du darauf reagierst.")
                            },
                            minLines = 3
                        )
                    }
                }
            }
        }

        PodcastImmersionSelfCheck(mission)
        }

    }

    if (showSleepPicker) {
        AlertDialog(
            onDismissRequest = { showSleepPicker = false },
            title = { Text("Einschläfer-Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                    Text(
                        text = "Die Wiedergabe wird nach der gewählten Zeit automatisch pausiert.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    enumValues<SleepTimerOption>().forEach { option ->
                        TextButton(
                            onClick = {
                                val now = System.currentTimeMillis()
                                sleepTimer = SleepTimerState(option, sleepTimerDeadline(now, option))
                                sleepNowMs = now
                                sleepNoticeDe = null
                                showSleepPicker = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("podcast_sleep_option_${option.minutes}")
                        ) { Text(option.labelDe) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepPicker = false }) { Text("Abbrechen") }
            }
        )
    }

    if (showModelDownloadConfirm) {
        AlertDialog(
            onDismissRequest = { showModelDownloadConfirm = false },
            title = { Text("Sprachmodell herunterladen?") },
            text = {
                Text(
                    "${PodcastLocalAsrRepository.MODEL_LABEL_DE}. Einmaliger Download, WLAN empfohlen. " +
                        "Ohne Anbieter-Transkript erstellt Whisper nach dem Download eines."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showModelDownloadConfirm = false
                        asrJob = scope.launch {
                            try {
                                asr.downloadModelExplicitly()
                            } finally {
                                asrJob = null
                            }
                        }
                    }
                ) { Text("Herunterladen") }
            },
            dismissButton = {
                TextButton(onClick = { showModelDownloadConfirm = false }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun PodcastWorkflowQuestionStage(
    questions: List<MediaQuizQuestion>,
    selectedAnswers: MutableMap<Int, Int>,
    firstAnswers: MutableMap<Int, Int>,
    workflowQuizReported: Boolean,
    onWorkflowQuizReported: () -> Unit,
    onWorkflowQuizResult: (Map<Int, Boolean>) -> Unit
) {
    val palette = LocalVibePalette.current
    if (questions.isEmpty()) {
        Text(
            "Für diese Folge liegt keine redaktionell geprüfte Frage vor.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    } else {
        questions.forEachIndexed { questionIndex, question ->
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Text(
                    question.question,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                question.options.forEachIndexed { optionIndex, option ->
                    val chosen = selectedAnswers[questionIndex] == optionIndex
                    val correct = optionIndex == question.correctIndex
                    Surface(
                        shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                        color = when {
                            selectedAnswers[questionIndex] == null -> palette.elevatedSurface
                            correct -> palette.tertiaryAccent.copy(alpha = 0.18f)
                            chosen -> palette.warningRed.copy(alpha = 0.14f)
                            else -> palette.elevatedSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                selectedAnswers[questionIndex] == null -> palette.borderStroke
                                correct -> palette.tertiaryAccent
                                chosen -> palette.warningRed
                                else -> palette.borderStroke
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp))
                            .testTag("pilot_media_quiz_${questionIndex}_${optionIndex}")
                            .clickable {
                                if (selectedAnswers[questionIndex] == null) {
                                    selectedAnswers[questionIndex] = optionIndex
                                    firstAnswers[questionIndex] = optionIndex
                                    if (
                                        !workflowQuizReported &&
                                        firstAnswers.size == questions.size
                                    ) {
                                        onWorkflowQuizResult(
                                            firstAnswers.mapValues { (index, answer) ->
                                                answer == questions[index].correctIndex
                                            }
                                        )
                                        onWorkflowQuizReported()
                                    }
                                }
                            }
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                if (selectedAnswers[questionIndex] != null) {
                    Text(
                        question.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
        if (workflowQuizReported) {
            val correctCount = firstAnswers.entries.count { (questionIndex, answer) ->
                answer == questions[questionIndex].correctIndex
            }
            Text(
                text = "$correctCount von ${questions.size} Fragen richtig.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                modifier = Modifier.testTag("podcast_workflow_quiz_result")
            )
        }
    }
}

@Composable
private fun PodcastImmersionSelfCheck(mission: MediaImmersionMission) {
    if (mission.checkQuestionDe.isBlank() || mission.checkOptions.size < 2) return

    val palette = LocalVibePalette.current
    var selected by remember(mission.id) { mutableIntStateOf(-1) }
    var showSample by remember(mission.id) { mutableStateOf(false) }
    DsCard {
        DsSectionHeader(title = "Hör-Check")
        Text(
            text = mission.checkQuestionDe,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary
        )
        mission.checkOptions.forEachIndexed { index, option ->
            val chosen = selected == index
            Surface(
                shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                color = when {
                    selected < 0 -> palette.elevatedSurface
                    index == mission.correctOptionIndex -> palette.tertiaryAccent.copy(alpha = 0.18f)
                    chosen -> palette.warningRed.copy(alpha = 0.14f)
                    else -> palette.elevatedSurface
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        selected < 0 -> palette.borderStroke
                        index == mission.correctOptionIndex -> palette.tertiaryAccent
                        chosen -> palette.warningRed
                        else -> palette.borderStroke
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp))
                    .clickable { selected = index }
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
        if (selected >= 0) {
            if (mission.checkExplanationDe.isNotBlank()) {
                Text(
                    text = mission.checkExplanationDe,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            if (mission.activeReactionPromptDe.isNotBlank()) {
                Text(
                    text = mission.activeReactionPromptDe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
            if (mission.sampleSovereignReactionDe.isNotBlank()) {
                if (!showSample) {
                    Text(
                        text = "Eigenes Beispiel vorschlagen",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentFor(DsMood.PRIMARY),
                        modifier = Modifier.clickable { showSample = true }
                    )
                } else {
                    Text(
                        text = mission.sampleSovereignReactionDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PodcastTranscriptReadyContent(
    transcript: PublishedTranscript,
    activeCueIndex: Int,
    isActive: Boolean,
    transcriptListState: LazyListState,
    autoFollow: Boolean,
    onAutoFollowChanged: (Boolean) -> Unit,
    wordContextMs: Int,
    onWordContextSeek: (Int) -> Unit,
    onWordTapped: (String, String) -> Unit,
    onSeekToCue: (Int) -> Unit,
    highlightedWords: List<String>
) {
    val palette = LocalVibePalette.current
    Text(
        text = transcript.noticeDe,
        style = MaterialTheme.typography.labelSmall,
        color = palette.textSecondary
    )
    if (activeCueIndex >= 0) {
        val activeCue = transcript.cues.getOrNull(activeCueIndex)
        if (activeCue != null) {
            Column(
                modifier = Modifier.testTag("podcast_current_phrase"),
                verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
            ) {
                transcript.cues.getOrNull(activeCueIndex - 1)?.let { previous ->
                    Text(
                        text = previous.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TappableGermanText(
                    text = activeCue.text,
                    onWordTapped = onWordTapped,
                    modifier = Modifier.fillMaxWidth(),
                    style = DsArticleTitle,
                    color = palette.textPrimary,
                    highlightedWords = highlightedWords
                )
                transcript.cues.getOrNull(activeCueIndex + 1)?.let { next ->
                    Text(
                        text = next.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    val isDraggingTranscript by transcriptListState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDraggingTranscript) {
        if (isDraggingTranscript) onAutoFollowChanged(false)
    }
    LaunchedEffect(activeCueIndex, autoFollow, isActive) {
        if (autoFollow && isActive && activeCueIndex >= 0) {
            transcriptListState.animateScrollToItem(activeCueIndex)
        }
    }
    // 3 Dec 2026 (Instinct, Lane J): after the reader stops touching the list for
    // 6 s while audio plays, follow resumes by itself.
    LaunchedEffect(autoFollow, isDraggingTranscript, transcriptListState.isScrollInProgress, isActive) {
        if (!autoFollow && isActive && !isDraggingTranscript && !transcriptListState.isScrollInProgress) {
            kotlinx.coroutines.delay(6_000)
            onAutoFollowChanged(true)
        }
    }
    // null = automatic: full list while paused, compact 3 lines while playing.
    var userExpanded by remember { mutableStateOf<Boolean?>(null) }
    val expanded = userExpanded ?: !isActive

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!autoFollow && activeCueIndex >= 0) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { onAutoFollowChanged(true) }
                    .testTag("podcast_jump_current")
            ) { DsPill(text = "Zur aktuellen Zeile", mood = DsMood.PRIMARY) }
        }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { userExpanded = !expanded }
                .testTag("podcast_transcript_expand")
        ) { DsPill(text = if (expanded) "Kompakt" else "Alle Zeilen", mood = DsMood.NEUTRAL) }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { onAutoFollowChanged(!autoFollow) }
                .testTag("podcast_autofollow")
        ) {
            DsPill(
                text = if (autoFollow) "Mitfolgen: an" else "Mitfolgen: aus",
                mood = if (autoFollow) DsMood.PRIMARY else DsMood.NEUTRAL
            )
        }
    }
    Text(
        text = "Tippe ein Wort für Bedeutung, Beispiel und Satzübersetzung.",
        style = MaterialTheme.typography.labelSmall,
        color = palette.textSecondary
    )
    if (wordContextMs >= 0) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DsPill(
                text = "Wort bei ${formatPlaybackTimeMs(wordContextMs)}",
                mood = DsMood.GOLD,
                modifier = Modifier.testTag("podcast_word_context")
            )
            TextButton(
                onClick = { onWordContextSeek(wordContextMs) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("podcast_word_context_seek")
            ) { Text("Zur Stelle") }
        }
    }
    if (expanded) LazyColumn(
        state = transcriptListState,
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
    ) {
        itemsIndexed(
            items = transcript.cues,
            key = { _, cue -> "${cue.startMs}-${cue.text.hashCode()}" },
            contentType = { _, _ -> "transcript-cue" }
        ) { index, cue ->
            PodcastTranscriptCueRow(
                cue = cue,
                index = index,
                isActiveCue = index == activeCueIndex,
                onSeekToCue = onSeekToCue,
                onWordTapped = onWordTapped,
                highlightedWords = highlightedWords
            )
        }
    }
}

@Composable
private fun PodcastTranscriptCueRow(
    cue: PublishedTranscriptCue,
    index: Int,
    isActiveCue: Boolean,
    onSeekToCue: (Int) -> Unit,
    onWordTapped: (String, String) -> Unit,
    highlightedWords: List<String>
) {
    val palette = LocalVibePalette.current
    val startMs = cue.startMs
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
            .background(
                if (isActiveCue) {
                    palette.accentFor(DsMood.PRIMARY).copy(alpha = 0.14f)
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                }
            )
            .testTag("podcast_cue_$index")
            .padding(horizontal = DsSpace.sm, vertical = DsSpace.xs),
        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .size(width = 3.dp, height = 44.dp)
                .background(
                    if (isActiveCue) {
                        palette.accentFor(DsMood.PRIMARY)
                    } else {
                        androidx.compose.ui.graphics.Color.Transparent
                    },
                    RoundedCornerShape(palette.visualStyle.trackRadiusDp.dp)
                )
        )
        if (startMs != null) {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(palette.visualStyle.miniRadiusDp.dp))
                        .background(palette.accentFor(DsMood.PRIMARY).copy(alpha = 0.14f))
                        .clickable(role = Role.Button) { onSeekToCue(startMs.toInt()) }
                        .semantics {
                            contentDescription = "An ${formatPlaybackTimeMs(startMs.toInt())} abspielen"
                        }
                        .testTag("podcast_cue_seek_$index")
                ) {
                    Text(
                        text = "▶",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentFor(DsMood.PRIMARY)
                    )
                }
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(palette.visualStyle.miniRadiusDp.dp))
                        .clickable(role = Role.Button) { onSeekToCue(startMs.toInt()) }
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = formatPlaybackTimeMs(startMs.toInt()),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (isActiveCue) {
                            palette.accentFor(DsMood.PRIMARY)
                        } else {
                            palette.textSecondary
                        }
                    )
                }
            }
        }
        TappableGermanText(
            text = cue.text,
            onWordTapped = onWordTapped,
            modifier = Modifier
                .weight(1f)
                .testTag("podcast_cue_text_$index"),
            style = if (isActiveCue) {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = palette.textPrimary,
            highlightedWords = highlightedWords
        )
    }
}

/**
 * §04 LISTEN — "Ausdrücke entdecken" mode (29 Nov 2026). Expression
 * discovery from the mission's key collocations, gated behind the listening
 * attempt like the key-phrase strip in ListeningSupport: the gate text and
 * button are that strip's own strings, reused here.
 *
 * - A collocation that occurs in the loaded transcript seeks to where it is
 *   actually spoken ([firstCueIndexForPhrase] + the occurrence timestamp);
 *   one that does not occur renders as a plain row — no seek to nowhere.
 * - The active cue renders with tappable words, so expressions are
 *   discovered in what is being heard right now, without stopping playback.
 * - When the host carries no curated collocations (Entdecken and the
 *   session media beat both synthesise the mission with an empty list —
 *   see asLiveMediaMission) the current phrase is still the discovery
 *   surface; with neither collocations nor an active cue the honest empty
 *   state is shown instead of an invented list.
 */
@Composable
private fun ListeningExpressionsMode(
    keyPhrases: List<String>,
    cues: List<PublishedTranscriptCue>,
    activeCueIndex: Int,
    revealed: Boolean,
    onReveal: () -> Unit,
    onWordTapped: (String, String) -> Unit,
    onSeekToCue: (Int) -> Unit,
    highlightedWords: List<String>,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        if (!revealed) {
            Text(
                text = "Die wichtigsten Ausdrücke erscheinen erst, wenn du den Beitrag gehört hast.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            DsGlowButton(
                text = "Gehört — Schlüsselstellen zeigen",
                onClick = onReveal,
                mood = DsMood.PRIMARY
            )
            return@Column
        }
        val phrases = keyPhrases.filter { it.isNotBlank() }.distinct()
        if (phrases.isEmpty() && activeCueIndex < 0) {
            Text(
                text = "Keine Schlüsselstellen hinterlegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
            return@Column
        }
        phrases.forEach { phrase ->
            val cueIndex = firstCueIndexForPhrase(cues, phrase)
            val cueStartMs = cues.getOrNull(cueIndex)?.startMs?.toInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "• $phrase",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (cueIndex >= 0 && cueStartMs != null) {
                    Text(
                        text = formatPlaybackTimeMs(cueStartMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.textSecondary
                    )
                    TextButton(
                        onClick = { onSeekToCue(cueStartMs) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("podcast_expression_seek")
                    ) { Text("Zur Stelle") }
                }
            }
        }
        if (activeCueIndex >= 0) {
            cues.getOrNull(activeCueIndex)?.let { cue ->
                Text(
                    text = "Tippe ein Wort für Bedeutung, Beispiel und Satzübersetzung.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                TappableGermanText(
                    text = cue.text,
                    onWordTapped = onWordTapped,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("podcast_expression_cue_text"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    highlightedWords = highlightedWords
                )
            }
        }
    }
}

/**
 * Instance-scoped real playback meter: attaches a platform Visualizer to the
 * controller's audio session and exposes instantaneous RMS. Separate from the
 * session hero's singleton WaveformMeter so an embedded podcast card cannot
 * steal the same Visualizer. No permission ⇒ inactive and no bars rendered.
 */
private class PlaybackAmplitudeMeter {
    var level by mutableFloatStateOf(0f)
        private set
    var active by mutableStateOf(false)
        private set

    private var visualizer: Visualizer? = null

    fun attach(context: Context, sessionId: Int) {
        release()
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted || sessionId <= 0) return
        try {
            val range = Visualizer.getCaptureSizeRange() ?: IntArray(0)
            val viz = Visualizer(sessionId)
            viz.captureSize = if (range.size >= 2) range[1].coerceAtMost(1024) else 1024
            viz.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer, waveform: ByteArray, samplingRate: Int) {
                        if (waveform.isEmpty()) return
                        var sum = 0.0
                        for (b in waveform) {
                            val centered = (b.toInt() - 128) / 128.0
                            sum += centered * centered
                        }
                        level = sqrt(sum / waveform.size).toFloat().coerceIn(0f, 1f)
                    }

                    override fun onFftDataCapture(v: Visualizer, fft: ByteArray, samplingRate: Int) = Unit
                },
                Visualizer.getMaxCaptureRate() / 2,
                true,
                false
            )
            viz.enabled = true
            visualizer = viz
            active = true
        } catch (error: Exception) {
            android.util.Log.w("PodcastPlayerCard", "Visualizer unavailable", error)
            active = false
        }
    }

    fun release() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        active = false
        level = 0f
    }
}

/**
 * Editorial cover built from metadata the RSS feed actually supplies. Without
 * publisher artwork it is the app's own warm-light art — never a fabricated
 * photograph and never a claim that the publisher provided an image.
 */
@Composable
fun EditorialCoverPanel(
    title: String,
    pubDate: String,
    durationLabel: String,
    artworkUrl: String?,
    artworkPublisher: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val accent = com.example.ui.ds.PaletteB.AccentVioletLight // Lane J: ember, not theme gold
    val ember = accent
    var artworkLoaded by remember(artworkUrl) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(palette.visualStyle.optionRadiusDp.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        com.example.ui.ds.PaletteB.BgBase,
                        com.example.ui.ds.PaletteB.BgBase,
                        com.example.ui.ds.PaletteB.BgBase
                    )
                )
            )
            .auroraWash(
                base = com.example.ui.ds.PaletteB.BgBase,
                accent = com.example.ui.ds.PaletteB.BgBase,
                accentAlpha = 0f,
                fillBase = false
            )
            .testTag("podcast_cover")
    ) {
        artworkUrl?.let { url ->
            coil.compose.AsyncImage(
                model = url,
                contentDescription = "Cover der Podcastfolge: $title",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize().testTag(
                    if (artworkLoaded) "podcast_publisher_artwork_loaded" else "podcast_publisher_artwork"
                ),
                onSuccess = { result ->
                    artworkLoaded = result.result.drawable.intrinsicWidth > 0 &&
                        result.result.drawable.intrinsicHeight > 0
                },
                onError = { artworkLoaded = false }
            )
            if (artworkLoaded) {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.08f),
                            0.38f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.04f),
                            1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
                ImageCredit(
                    credit = "Cover: $artworkPublisher",
                    compact = true,
                    modifier = Modifier.align(Alignment.TopEnd).padding(DsSpace.sm)
                )
            }
        }
        if (artworkUrl == null) {
            // Lane J (3 Dec 2026 Berlin, Instinct): flat charcoal with one drawn ember
            // form (sound rings and a level line), no gradient wash, no brown.
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("podcast_cover_artwork")
            ) {
                val w = size.width
                val h = size.height
                val c = Offset(w * 0.84f, h * 0.15f) // 3 Dec 2026 Berlin (Instinct): rings stay in the top-right corner, clear of the headline
                for (i in 1..4) {
                    drawCircle(
                        color = ember.copy(alpha = 0.9f - i * 0.18f),
                        radius = w * 0.045f * i,
                        center = c,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (i == 1) 3.dp.toPx() else 2.dp.toPx())
                    )
                }
                drawCircle(color = ember, radius = 6.dp.toPx(), center = c)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(DsSpace.lg),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "HÖRSTÜCK",
                style = DsKickerStyle,
                color = accent,
                maxLines = 1
            )
            Text(
                text = title,
                style = DsArticleTitle,
                color = palette.textPrimary,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
            if (artworkUrl == null) {
                // 3 Dec 2026 Berlin (Instinct): the level bars are a layout row between headline and
                // date, so a long headline can never run over them (they used to sit at a fixed 80% height).
                val barColor = ember.copy(alpha = 0.8f)
                Canvas(Modifier.fillMaxWidth(0.5f).height(24.dp).testTag("podcast_cover_bars")) {
                    val bars = 14
                    val bw = size.width / bars
                    for (i in 0 until bars) {
                        val amp = 0.12f + 0.3f * kotlin.math.abs(kotlin.math.sin(i * 0.9f))
                        drawLine(
                            color = barColor,
                            start = Offset(i * bw + bw / 2f, size.height * (0.5f - amp)),
                            end = Offset(i * bw + bw / 2f, size.height * (0.5f + amp)),
                            strokeWidth = 3.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                }
            }
            val stamp = listOfNotNull(
                pubDate.takeIf { it.isNotBlank() }?.take(16),
                durationLabel.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (stamp.isNotBlank()) {
                Text(
                    text = stamp,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Real episode metadata beside the cover; no invented ratings or statistics. */
@Composable
private fun EpisodeMetaLine(
    episode: PodcastEpisodeItem?,
    isPlaying: Boolean,
    restoredPositionMs: Int
) {
    val palette = LocalVibePalette.current
    val publisher = episode?.sourceName.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
        if (publisher.isNotBlank()) {
            Text(
                text = publisher,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (restoredPositionMs > 0) {
            DsPill(
                text = "Fortsetzen bei ${formatPlaybackTimeMs(restoredPositionMs)}",
                mood = DsMood.GOLD,
                modifier = Modifier.testTag("podcast_restore_hint")
            )
        }
        if (isPlaying) {
            Text(
                text = "Du hörst gerade diese Folge.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentFor(DsMood.PRIMARY)
            )
        }
    }
}

/**
 * Timeline visualization — the waveform is the episode's shape (§3.4), not
 * a progress bar with decoration: cue bars draw amber behind the playhead
 * and muted ahead of it, so the waveform itself carries progress. Cue
 * boundaries and playhead come from real cue timestamps and playback
 * position. [liveSamples] are real Visualizer RMS samples from the active
 * audio session; when absent, no bars are drawn.
 */
@Composable
fun ListeningTimeline(
    positionMs: Int,
    durationMs: Int,
    cueStartsMs: List<Int>,
    activeCueFraction: Float?,
    liveSamples: List<Float> = emptyList(),
    /** Pre-rendered cue strip (cue durations, not audio amplitude). */
    cueWaveform: List<Float> = emptyList()
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    val fraction by animateFloatAsState(
        targetValue = timelineFraction(positionMs, durationMs),
        animationSpec = tween(Motion.FAST_MS),
        label = "podcastPlayhead"
    )
    val description = if (durationMs > 0) {
        "Zeitleiste: ${formatPlaybackTimeMs(positionMs)} von ${formatPlaybackTimeMs(durationMs)}" +
            if (cueWaveform.isNotEmpty()) " · Transkript-Abschnitte" else "" +
            if (liveSamples.isNotEmpty()) " · Live-Pegel der Wiedergabe" else ""
    } else {
        "Zeitleiste: Länge noch nicht bekannt"
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .testTag("podcast_timeline")
            .semantics { contentDescription = description }
    ) {
        val y = size.height * 0.5f
        // Pre-rendered strip from the transcript: cue durations, not audio
        // amplitude. Live bars overlay it in gold while playing.
        // The waveform IS the progress: a bar whose time slice is behind
        // the playhead draws in amber, a bar ahead stays muted — there is
        // no separate progress bar underneath it anymore (§3.4).
        if (cueWaveform.isNotEmpty()) {
            val cueBarStep = (size.width - 8.dp.toPx()) / cueWaveform.size.toFloat()
            cueWaveform.forEachIndexed { index, amplitude ->
                if (amplitude <= 0f) return@forEachIndexed
                val x = 4.dp.toPx() + index * cueBarStep
                val span = waveformBarSpan(size.height, amplitude)
                val played = durationMs > 0 &&
                    ((index + 0.5f) * durationMs / cueWaveform.size) <= positionMs
                drawLine(
                    color = if (played) accent else palette.textSecondary.copy(alpha = 0.5f),
                    start = Offset(x, span.start),
                    end = Offset(x, span.endInclusive),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        // Real RMS samples only. No bars at all when the meter is unavailable.
        if (liveSamples.isNotEmpty()) {
            val gold = palette.accentFor(DsMood.GOLD)
            val barStep = (size.width - 8.dp.toPx()) / 48f
            liveSamples.takeLast(48).forEachIndexed { index, amplitude ->
                val x = 4.dp.toPx() + index * barStep
                val span = waveformBarSpan(size.height, amplitude)
                drawLine(
                    color = gold.copy(alpha = 0.72f),
                    start = Offset(x, span.start),
                    end = Offset(x, span.endInclusive),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        // No separate progress track: the bars above carry progress (amber
        // behind the playhead, muted ahead). Only the cue ticks, the
        // active-cue marker and the playhead dot remain on the centre line.
        if (durationMs > 0) {
            cueStartsMs.forEach { cueMs ->
                val x = size.width * timelineFraction(cueMs, durationMs)
                drawLine(
                    color = palette.textSecondary.copy(alpha = 0.65f),
                    start = Offset(x, y - 7f),
                    end = Offset(x, y + 7f),
                    strokeWidth = 2f
                )
            }
            activeCueFraction?.let { active ->
                val x = size.width * active.coerceIn(0f, 1f)
                drawLine(
                    color = palette.accentFor(DsMood.GOLD),
                    start = Offset(x, y - 10f),
                    end = Offset(x, y + 10f),
                    strokeWidth = 3f
                )
            }
            drawCircle(
                color = accent,
                radius = 6f,
                center = Offset(size.width * fraction, y)
            )
        }
    }
}

/**
 * Vertical extent of one waveform bar, centred on the playhead line and kept
 * inside the canvas: the tallest sample reaches 42% of the height each way, so
 * a rounded cap never draws past the timeline's edges.
 */
fun waveformBarSpan(heightPx: Float, amplitude: Float) =
    (heightPx * 0.5f - (amplitude.coerceIn(0f, 1f) * heightPx * 0.42f))..
        (heightPx * 0.5f + (amplitude.coerceIn(0f, 1f) * heightPx * 0.42f))

/** Static placeholder bar (no infinite animation, so tests and low-end devices stay idle). */
@Composable
// No token (28 Nov 2026): default 6.dp equals miniRadiusDp, but a Dp parameter default cannot read the palette.
private fun SkeletonBar(fraction: Float, height: androidx.compose.ui.unit.Dp, radius: androidx.compose.ui.unit.Dp = 6.dp) {
    val palette = LocalVibePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(palette.elevatedSurface)
    ) {}
}
