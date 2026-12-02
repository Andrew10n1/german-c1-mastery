package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import coil.compose.AsyncImage
import com.example.ui.theme.LocalVibePalette

/**
 * Topic imagery with mandatory attribution (the visual rule: real topic
 * images, never stock, never silent). Renders ONLY when both the image and
 * its German credit exist; otherwise the caller's honest fallback renders.
 * The credit line links to the original URL when one is known.
 */
@Composable
fun TopicImageWithCredit(
    imageUrl: String?,
    creditDe: String?,
    creditUrl: String?,
    imageModifier: Modifier = Modifier,
    // No token (28 Nov 2026): default equals chipRadiusDp (14.dp) but a Dp parameter default cannot read the palette; the shape use itself is already parameterised.
    cornerRadius: Dp = 14.dp,
    contentDescription: String? = null,
    fallback: (@Composable () -> Unit)? = null
) {
    if (imageUrl.isNullOrBlank() || creditDe.isNullOrBlank()) {
        fallback?.invoke()
        return
    }
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }
    var imageLoaded by remember(imageUrl) { mutableStateOf(false) }
    if (imageFailed) {
        fallback?.invoke()
        return
    }
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = imageModifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(cornerRadius))
        ) {
            // Show a locally available, credited topic photo while the source
            // image loads. Once the publisher image succeeds, remove the entire
            // fallback (including its credit) so attribution cannot be mixed.
            if (!imageLoaded) fallback?.invoke()
            AsyncImage(
                // Explicit cache key + memory/disk policy: repeated topics reuse
                // the decoded bitmap instead of refetching.
                model = coil.request.ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .memoryCacheKey(imageUrl)
                    .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                    .build(),
                contentDescription = contentDescription ?: "Beitragsbild",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(cornerRadius))
                    .testTag(if (imageLoaded) "topic_image_loaded" else "topic_image"),
                onSuccess = { success ->
                    val drawable = success.result.drawable
                    if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                        imageLoaded = true
                    } else {
                        imageFailed = true
                    }
                },
                onError = { imageFailed = true }
            )
        }
        if (imageLoaded) {
            Text(
                text = "Bild: $creditDe",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                modifier = Modifier.clickable(enabled = !creditUrl.isNullOrBlank(), role = Role.Button) {
                    creditUrl?.let(uriHandler::openUri)
                }
            )
        }
    }
}
