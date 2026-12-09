package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.audio.PublishedTranscriptCue
import com.example.data.resource.YouTubeCaptionRepository
import com.example.ui.ds.DsGhostAction
import com.example.ui.theme.LocalVibePalette
import com.example.youtube.YouTubeCaptionParser
import com.example.youtube.YouTubeCaptionResult
import com.example.youtube.YouTubeEmbed
import kotlinx.coroutines.delay

/**
 * YouTube video in the app: official IFrame embed (youtube-nocookie.com) driven through the IFrame Player API for time and seek,
 * plus a synced, tap-a-word caption view when German captions could really be fetched ([YouTubeCaptionRepository]).
 *
 * Honest states: embedding disabled by the uploader (API error 101/150) or an embed that never becomes ready show
 * "Auf YouTube öffnen"; captions that cannot be fetched show the reason and no transcript is claimed.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeLearningPlayer(
    videoId: String,
    title: String,
    sourceName: String,
    modifier: Modifier = Modifier,
    onWordTapped: (word: String, sentence: String, sourceTitle: String, sourceUrl: String?) -> Unit = { _, _, _, _ -> },
    /** Test seam; production reads the public timedtext endpoint. */
    captionsSource: suspend (String) -> YouTubeCaptionResult = { YouTubeCaptionRepository.load(it) }
) {
    val palette = LocalVibePalette.current
    val context = LocalContext.current
    if (!YouTubeEmbed.isValidId(videoId)) {
        Text("Ungültige YouTube-Video-ID.", color = palette.textSecondary, modifier = modifier)
        return
    }
    var positionMs by remember(videoId) { mutableLongStateOf(0L) }
    var ready by remember(videoId) { mutableStateOf(false) }
    var error by remember(videoId) { mutableStateOf<YouTubeEmbed.PlayerError?>(null) }
    var timedOut by remember(videoId) { mutableStateOf(false) }
    var webViewRef by remember(videoId) { mutableStateOf<WebView?>(null) }
    val watchUrl = YouTubeEmbed.watchUrl(videoId)
    var openFailed by remember(videoId) { mutableStateOf(false) }

    LaunchedEffect(videoId) {
        delay(20_000)
        if (!ready) timedOut = true
    }
    DisposableEffect(videoId) { onDispose { webViewRef?.let { it.stopLoading(); it.destroy() }; webViewRef = null } }

    Column(modifier.fillMaxWidth().testTag("youtube_player"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val failed = error != null || (timedOut && !ready)
        if (!failed) {
            AndroidView(
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color.Black)
                    .testTag("youtube_webview"),
                factory = { ctx ->
                    val main = Handler(Looper.getMainLooper())
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        setBackgroundColor(android.graphics.Color.BLACK)
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(m: android.webkit.ConsoleMessage): Boolean {
                                android.util.Log.i("SonareYT", "console: ${m.message().take(300)}"); return true
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: android.webkit.WebResourceResponse) {
                                android.util.Log.i("SonareYT", "http ${errorResponse.statusCode} ${request.url.host}${request.url.path}")
                            }
                            override fun onReceivedError(view: WebView, request: WebResourceRequest, err: android.webkit.WebResourceError) {
                                android.util.Log.i("SonareYT", "webview error ${err.errorCode} ${err.description} ${request.url.host}")
                            }
                            // Stay inside YouTube's own hosts; anything else (ad links, channel links) is blocked.
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                val host = request.url.host?.lowercase().orEmpty()
                                val ok = request.url.scheme == "https" &&
                                    (host.endsWith("youtube-nocookie.com") || host.endsWith("youtube.com") || host.endsWith("ytimg.com") || host.endsWith("googlevideo.com"))
                                return !ok
                            }
                        }
                        addJavascriptInterface(object {
                            @JavascriptInterface fun onReady() { android.util.Log.i("SonareYT", "onReady v=$videoId"); main.post { ready = true } }
                            @JavascriptInterface fun onTime(seconds: Double) { if (seconds > 0.0 && (seconds * 4).toLong() % 8L == 0L) android.util.Log.i("SonareYT", "onTime v=$videoId s=$seconds"); main.post { positionMs = (seconds * 1000).toLong() } }
                            @JavascriptInterface fun onState(state: Int) { android.util.Log.i("SonareYT", "onState v=$videoId state=$state") }
                            @JavascriptInterface fun onDiag(json: String) { android.util.Log.i("SonareYT", "diag v=$videoId $json") }
                            @JavascriptInterface fun onError(code: Int) { android.util.Log.i("SonareYT", "onError v=$videoId code=$code"); if (code == 101 || code == 150) com.example.youtube.YouTubeEmbedBlocklist.add(context, videoId); main.post { error = YouTubeEmbed.errorFor(code) } }
                        }, "SonareYT")
                        loadDataWithBaseURL(YouTubeEmbed.BASE_URL, YouTubeEmbed.playerHtml(videoId), "text/html", "utf-8", null)
                        webViewRef = this
                    }
                }
            )
        } else {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp).testTag("youtube_unavailable"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    error?.reasonDe ?: "Der YouTube-Player hat nicht geladen. Prüfe die Verbindung.",
                    style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary
                )
                if (error?.opensOnYouTube != false) {
                    DsGhostAction(text = "Auf YouTube öffnen", testTag = "youtube_open_external", onClick = {
                        openFailed = !runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl))) }.isSuccess
                    })
                }
                if (openFailed) Text("Kein Programm zum Öffnen gefunden.", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
        }
        Text(
            "Quelle: $sourceName · YouTube-Player, das Video wird nicht gespeichert",
            style = MaterialTheme.typography.labelSmall, color = palette.textSecondary
        )
        YouTubeTranscriptView(
            videoId = videoId, title = title, positionMs = positionMs, captionsSource = captionsSource,
            onSeek = { ms -> webViewRef?.evaluateJavascript("seekTo(${ms / 1000.0})", null) },
            onWordTapped = onWordTapped
        )
        if (!failed) {
            DsGhostAction(text = "Auf YouTube öffnen", testTag = "youtube_open_external_always", onClick = {
                openFailed = !runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl))) }.isSuccess
            })
        }
    }
}

@Composable
private fun YouTubeTranscriptView(
    videoId: String,
    title: String,
    positionMs: Long,
    captionsSource: suspend (String) -> YouTubeCaptionResult,
    onSeek: (Long) -> Unit,
    onWordTapped: (String, String, String, String?) -> Unit
) {
    val palette = LocalVibePalette.current
    val result by produceState<YouTubeCaptionResult?>(null, videoId) { value = captionsSource(videoId) }
    when (val r = result) {
        null -> Text("Transkript wird gesucht …", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.testTag("youtube_transcript_loading"))
        is YouTubeCaptionResult.Unavailable -> Text(
            "Kein Transkript: ${r.reasonDe}",
            style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, modifier = Modifier.testTag("youtube_transcript_unavailable")
        )
        is YouTubeCaptionResult.Available -> {
            val cues = r.transcript.cues
            val active = YouTubeCaptionParser.activeIndex(cues, positionMs)
            val listState = rememberLazyListState()
            LaunchedEffect(active) { if (active >= 0) listState.animateScrollToItem((active - 1).coerceAtLeast(0)) }
            Column(Modifier.testTag("youtube_transcript"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(r.transcript.kind.labelDe.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                Text(r.transcript.kind.noticeDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().height(220.dp)) {
                    itemsIndexed(cues) { index, cue: PublishedTranscriptCue ->
                        val isActive = index == active
                        Column(
                            Modifier.fillMaxWidth().clickable { cue.startMs?.let(onSeek) }.padding(vertical = 6.dp)
                                .testTag("youtube_cue_$index")
                        ) {
                            TappableGermanText(
                                text = cue.text,
                                onWordTapped = { word, sentence -> onWordTapped(word, sentence, title, YouTubeEmbed.watchUrl(videoId)) },
                                color = if (isActive) palette.textPrimary else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
