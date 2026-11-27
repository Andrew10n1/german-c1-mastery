package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.view.ViewGroup
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.engine.VideoPlayerState
import com.example.domain.engine.VideoSourcePolicy
import com.example.domain.engine.VideoTranscriptIngestion
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.theme.LocalVibePalette

/**
 * Purpose-built video learning surface (Task 3).
 *
 * Native playback is used only when the provider exposes a permitted direct
 * media URL. Approved publisher pages are embedded with honest labelling;
 * everything else gets a truthful external fallback. Captions are described
 * only from the reviewed curated transcript bank — never fabricated.
 */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun VideoLearningPlayer(
    resourceUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    directVideoUrl: String? = null,
    transcriptOutcome: VideoTranscriptIngestion.StudyOutcome? = null,
    onWordTapped: (String, String) -> Unit = { _, _ -> },
    onOpenOriginal: () -> Unit = {}
) {
    val palette = LocalVibePalette.current
    val decision = remember(resourceUrl, directVideoUrl) {
        VideoSourcePolicy.decide(resourceUrl, directVideoUrl)
    }
    val captionLabel = transcriptOutcome?.let { VideoSourcePolicy.captionLabel(it) }

    var playerState by remember(decision.playbackUrl) {
        mutableStateOf(VideoPlayerState.forSource(decision.playbackUrl ?: "external"))
    }
    val videoView: MutableState<VideoView?> = remember(decision.playbackUrl) { mutableStateOf(null) }
    val mediaPlayer: MutableState<MediaPlayer?> = remember(decision.playbackUrl) { mutableStateOf(null) }
    var showFullscreen by remember { mutableStateOf(false) }

    DisposableEffect(decision.playbackUrl) {
        onDispose {
            mediaPlayer.value = null
            videoView.value?.stopPlayback()
            videoView.value = null
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DsPill(
                text = when (decision.mode) {
                    VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT -> "Native Wiedergabe"
                    VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED -> "Player beim Anbieter"
                    VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK -> "Externe Quelle"
                },
                mood = DsMood.SECONDARY
            )
            captionLabel?.let { DsPill(text = it, mood = DsMood.NEUTRAL) }
        }

        when (decision.mode) {
            VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT -> {
                NativeVideoStage(
                    url = decision.playbackUrl!!,
                    videoView = videoView,
                    mediaPlayer = mediaPlayer,
                    state = playerState,
                    onStateChange = { playerState = it },
                    modifier = Modifier.fillMaxWidth()
                )
                PlaybackControls(
                    state = playerState,
                    videoView = videoView,
                    mediaPlayer = mediaPlayer,
                    onStateChange = { playerState = it },
                    onFullscreen = { showFullscreen = true }
                )
            }
            VideoSourcePolicy.PlaybackMode.PUBLISHER_EMBED -> {
                PublisherMediaPage(url = decision.playbackUrl!!, title = title, height = 260)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DsGhostAction(text = "Vollbild", onClick = { showFullscreen = true }, modifier = Modifier.weight(1f))
                    DsGhostAction(text = "Im Browser öffnen", onClick = onOpenOriginal, modifier = Modifier.weight(1f))
                }
            }
            VideoSourcePolicy.PlaybackMode.EXTERNAL_FALLBACK -> {
                Text(decision.reasonDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                DsGhostAction(text = "Beim Anbieter öffnen", onClick = onOpenOriginal)
            }
        }

        // Reviewed transcript: timestamp navigation + contextual word capture.
        val served = transcriptOutcome as? VideoTranscriptIngestion.StudyOutcome.Served
        if (served != null) {
            DsCard {
                Text(
                    "Geprüftes Transkript · Tippe ein Wort für Übersetzung und Wortschatz",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primaryAccent
                )
                served.study.transcript.cues.forEach { cue ->
                    val canSeek = decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT && cue.startMs != null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canSeek) {
                                cue.startMs?.let { start ->
                                    val target = start.toInt()
                                    videoView.value?.seekTo(target)
                                    playerState = VideoPlayerState.seek(playerState, target)
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cue.startMs?.let { ms ->
                            Text(
                                "%d:%02d".format(ms / 60000, (ms % 60000) / 1000),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActiveCue(playerState.positionMs, cue.startMs, cue.endMs)) palette.primaryAccent else palette.textSecondary
                            )
                        }
                        TappableGermanText(
                            text = cue.text,
                            onWordTapped = { word, sentence -> onWordTapped(word, sentence) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else if (transcriptOutcome is VideoTranscriptIngestion.StudyOutcome.NotServed) {
            Text(transcriptOutcome.reasonDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }

        if (decision.mode == VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT) {
            Text(decision.reasonDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Color.Black)
                    .padding(8.dp)
            ) {
                Column {
                    when (decision.mode) {
                        VideoSourcePolicy.PlaybackMode.NATIVE_DIRECT -> {
                            NativeVideoStage(
                                url = decision.playbackUrl!!,
                                videoView = videoView,
                                mediaPlayer = mediaPlayer,
                                state = playerState.copy(isFullscreen = true),
                                onStateChange = { playerState = it.copy(isFullscreen = true) },
                                startAtMs = playerState.positionMs,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PlaybackControls(
                                state = playerState,
                                videoView = videoView,
                                mediaPlayer = mediaPlayer,
                                onStateChange = { playerState = it.copy(isFullscreen = true) },
                                onFullscreen = { showFullscreen = false },
                                fullscreenExit = true
                            )
                        }
                        else -> PublisherMediaPage(url = decision.playbackUrl ?: resourceUrl, title = title, height = 520)
                    }
                }
            }
        }
    }
}

private fun isActiveCue(positionMs: Int, startMs: Long?, endMs: Long?): Boolean =
    startMs != null && endMs != null && positionMs >= startMs && positionMs < endMs

@Composable
private fun NativeVideoStage(
    url: String,
    videoView: MutableState<VideoView?>,
    mediaPlayer: MutableState<MediaPlayer?>,
    state: VideoPlayerState,
    onStateChange: (VideoPlayerState) -> Unit,
    modifier: Modifier = Modifier,
    startAtMs: Int = 0
) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(if (state.isFullscreen) 520.dp else 240.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
        factory = {
            VideoView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                )
                videoView.value = this
                setVideoURI(Uri.parse(url))
                setOnPreparedListener { mp ->
                    mediaPlayer.value = mp
                    onStateChange(VideoPlayerState.withDuration(state, mp.duration))
                    if (startAtMs > 0) mp.seekTo(startAtMs)
                    runCatching { mp.playbackParams = mp.playbackParams.setSpeed(VideoPlayerState.speedAt(state.speedIndex)) }
                    mp.start()
                    onStateChange(VideoPlayerState.onPlay(state))
                }
                setOnInfoListener { _, what, _ ->
                    if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) onStateChange(VideoPlayerState.onBuffering(state))
                    if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END) onStateChange(VideoPlayerState.onRecovered(state))
                    false
                }
                setOnErrorListener { _, what, _ ->
                    onStateChange(VideoPlayerState.onError(state, "Video fehlgeschlagen (Code $what). Erneut versuchen oder Anbieter öffnen."))
                    true
                }
                setOnCompletionListener { onStateChange(VideoPlayerState.onPause(state)) }
            }
        },
        update = { /* position and speed are applied by PlaybackControls through the shared reference */ }
    )
}

@Composable
private fun PlaybackControls(
    state: VideoPlayerState,
    videoView: MutableState<VideoView?>,
    mediaPlayer: MutableState<MediaPlayer?>,
    onStateChange: (VideoPlayerState) -> Unit,
    onFullscreen: () -> Unit,
    fullscreenExit: Boolean = false
) {
    val palette = LocalVibePalette.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Slider(
            value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.coerceAtLeast(1).toFloat()),
            onValueChange = { target ->
                val ms = target.toInt()
                videoView.value?.seekTo(ms)
                onStateChange(VideoPlayerState.seek(state, ms))
            },
            valueRange = 0f..state.durationMs.coerceAtLeast(1).toFloat(),
            enabled = state.durationMs > 0 && state.errorMessage == null
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            DsGhostAction(
                text = if (state.isPlaying) "Pause" else "Abspielen",
                onClick = {
                    if (state.isPlaying) {
                        videoView.value?.pause()
                        onStateChange(VideoPlayerState.onPause(state))
                    } else {
                        videoView.value?.start()
                        onStateChange(VideoPlayerState.onPlay(state))
                    }
                },
                modifier = Modifier.weight(1f)
            )
            DsGhostAction(
                text = "Tempo ${VideoPlayerState.speedAt(state.speedIndex)}×",
                onClick = {
                    val next = VideoPlayerState.cycleSpeed(state)
                    runCatching {
                        mediaPlayer.value?.let { mp -> mp.playbackParams = mp.playbackParams.setSpeed(VideoPlayerState.speedAt(next.speedIndex)) }
                    }
                    onStateChange(next)
                },
                modifier = Modifier.weight(1f)
            )
            DsGhostAction(text = if (fullscreenExit) "Vollbild schließen" else "Vollbild", onClick = onFullscreen, modifier = Modifier.weight(1f))
            state.errorMessage?.let {
                DsGhostAction(
                    text = "Erneut",
                    onClick = {
                        onStateChange(VideoPlayerState.onRecovered(state))
                        videoView.value?.resume()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        state.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary) }
    }
}
