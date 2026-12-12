package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * In-app fallback for articles whose publisher refuses the plain-text fetch
 * (e.g. HTTP 403 for non-browser clients). The page opens inside the app in a
 * WebView, which is a real browser engine and is accepted by those hosts.
 * Navigation stays on the article's own host; anything else is ignored, so
 * the reader never becomes a general browser. HTTPS only.
 */
/**
 * 3 Dec 2026 (Instinct): switch for the embedded WebView. Always on in the app.
 * Unit tests turn it off: a real WebView.loadUrl on a Robolectric main looper
 * starts asynchronous page loading that keeps Compose non-idle intermittently
 * (ArticleReaderInteractionTest failedState_* shard hangs).
 */
val LocalInAppWebArticleEnabled = staticCompositionLocalOf { true }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppWebArticle(
    url: String,
    modifier: Modifier = Modifier,
    height: Dp = 560.dp
) {
    val uri = remember(url) { Uri.parse(url) }
    val host = uri.host?.lowercase().orEmpty()
    if (uri.scheme != "https" || host.isEmpty()) return
    if (!LocalInAppWebArticleEnabled.current) return
    fun sameSite(h: String?): Boolean {
        val x = h?.lowercase() ?: return false
        val root = host.removePrefix("www.")
        return x == host || x == root || x.endsWith(".$root")
    }
    // Bug sweep 12 Dec 2026 (BA-14): the WebView was a plain local, so a new url disposed (destroyed) the old view
    // while AndroidView kept showing it and never loaded the new page. Hold it per url and rebuild the view per url.
    val webViewHolder = androidx.compose.runtime.remember(url) { arrayOfNulls<WebView>(1) }
    // 7 Dec 2026: offline, the WebView showed Chromium's raw "Webpage not available" page. A main-frame
    // load error now covers it with a plain German message instead.
    var failed by androidx.compose.runtime.remember(url) { androidx.compose.runtime.mutableStateOf(false) }
    DisposableEffect(url) { onDispose { webViewHolder[0]?.destroy(); webViewHolder[0] = null } }
    Box(modifier = modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(16.dp))) {
        androidx.compose.runtime.key(url) { AndroidView(
            modifier = Modifier.fillMaxWidth().height(height),
            factory = { ctx ->
                WebView(ctx).also { wv ->
                    webViewHolder[0] = wv
                    wv.setBackgroundColor(Color.parseColor("#141210"))
                    wv.settings.javaScriptEnabled = true
                    wv.settings.domStorageEnabled = true
                    wv.settings.allowFileAccess = false
                    wv.settings.allowContentAccess = false
                    wv.webViewClient = object : WebViewClient() {
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                            if (request.isForMainFrame) failed = true
                        }

                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val target = request.url
                            return !(target.scheme == "https" && sameSite(target.host))
                        }
                    }
                    wv.loadUrl(url)
                }
            }
        ) }
        if (failed) {
            Box(
                modifier = Modifier.fillMaxWidth().height(height).background(androidx.compose.ui.graphics.Color(0xFF141210)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Die Seite lässt sich gerade nicht laden. Prüfe deine Verbindung und versuche es später noch einmal.",
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp).testTag("web_article_offline")
                )
            }
        }
    }
}
