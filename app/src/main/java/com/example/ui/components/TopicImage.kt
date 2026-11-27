package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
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
    cornerRadius: Dp = 14.dp,
    contentDescription: String? = null,
    fallback: (@Composable () -> Unit)? = null
) {
    if (imageUrl.isNullOrBlank() || creditDe.isNullOrBlank()) {
        fallback?.invoke()
        return
    }
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AsyncImage(
            // Explicit cache key + memory/disk policy: repeated topics reuse the
            // decoded bitmap instead of refetching, and loading gets a crossfade.
            model = coil.request.ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .memoryCacheKey(imageUrl)
                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription ?: "Beitragsbild",
            contentScale = ContentScale.Crop,
            modifier = imageModifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(cornerRadius))
        )
        Text(
            text = "Bild: $creditDe",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            modifier = Modifier.clickable(enabled = !creditUrl.isNullOrBlank()) {
                creditUrl?.let(uriHandler::openUri)
            }
        )
    }
}
