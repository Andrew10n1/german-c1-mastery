package com.example.ui.components

import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.ui.ds.DsGhostAction

private val APPROVED_PUBLISHER_HOSTS = setOf(
    "deutschlandfunkkultur.de",
    "swr.de",
    "dw.com",
    "zdf.de",
    "podigee.io",
    "youtube-nocookie.com"
)

private fun isPublisherUrl(uri: Uri): Boolean {
    val host = uri.host?.lowercase() ?: return false
    return uri.scheme == "https" && APPROVED_PUBLISHER_HOSTS.any {
        host == it || host.endsWith(".$it")
    }
}

private fun mediaUri(url: String): Uri? {
    val uri = Uri.parse(url)
    val host = uri.host?.lowercase()
    if (uri.scheme != "https") return null
    if (host in setOf("youtube.com", "www.youtube.com", "m.youtube.com")) {
        val videoId = uri.getQueryParameter("v") ?: return null
        if (!videoId.matches(Regex("[A-Za-z0-9_-]{11}"))) return null
        return Uri.parse("https://www.youtube-nocookie.com/embed/$videoId?playsinline=1&rel=0")
    }
    return uri.takeIf(::isPublisherUrl)
}

@Composable
fun PublisherMediaPage(
    url: String,
    title: String,
    modifier: Modifier = Modifier,
    height: Int = 280
) {
    val uri = remember(url) { mediaUri(url) }
    if (uri == null) {
        Text(
            text = "Für diese Quelle ist keine sichere In-App-Einbettung freigegeben.",
            modifier = modifier,
            style = MaterialTheme.typography.bodySmall
        )
        return
    }

    val context = LocalContext.current
    val webView = remember(url, context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                settings.safeBrowsingEnabled = true
            }
            setBackgroundColor(Color.BLACK)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    if (!request.isForMainFrame) return request.url.scheme != "https"
                    return !isPublisherUrl(request.url)
                }
            }
        }
    }
    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // N-B-06: a failed ACTION_VIEW used to vanish inside runCatching; say
        // so instead of leaving the tap with no visible effect.
        var openFailed by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Wiedergabe beim Anbieter",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            DsGhostAction(
                text = "Im Browser öffnen",
                onClick = {
                    openFailed = !runCatching {
                        context.startActivity(
                            android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                        )
                    }.isSuccess
                }
            )
        }
        if (openFailed) {
            Text(
                "Keine App zum Öffnen gefunden. Bitte den Link kopieren.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
        ) {
            AndroidView(
                factory = { webView },
                update = { view ->
                    if (view.url != uri.toString()) view.loadUrl(uri.toString())
                    view.contentDescription = title
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height.dp)
            )
        }
        Text(
            "Stream vom Verlag – Rechte und Datenschutz liegen beim Anbieter.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
