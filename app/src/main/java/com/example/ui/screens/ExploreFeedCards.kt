package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import com.example.ui.ds.daylightSerif
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.ResourceOrigin
import com.example.ui.components.DomainHero
import com.example.ui.components.ThemeIcon
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import kotlin.math.abs
import kotlin.math.sin

/** Lead story: publisher artwork above text, with no fixed height for the headline or source. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun ExploreFeedCard(
    resource: GermanLearningResource,
    @Suppress("UNUSED_PARAMETER") hero: DomainHero? = null,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    completed: Boolean = false,
    onToggleCompleted: (() -> Unit)? = null,
    height: Dp = 288.dp,
    titleSize: TextUnit = 32.sp,
    summaryLines: Int = 2,
    enterIndex: Int? = null
) {
    var menuOpen by remember(resource.url) { mutableStateOf(false) }
    var actualPhotoLoaded by remember(resource.imageUrl) { mutableStateOf(false) }
    Column(
        modifier = modifier
            .sbeEnter(enterIndex ?: 0, enabled = enterIndex != null)
            .testTag("explore_card_${resource.id}")
            .combinedClickable(
                role = Role.Button,
                onClickLabel = "Beitrag öffnen",
                onClick = onOpen,
                onLongClick = { menuOpen = true },
                onLongClickLabel = "Beitragsoptionen anzeigen"
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Bring the first story into view when it has no artwork, rather than fill a rail with a generic icon.
        val hasArt = !resource.imageUrl.isNullOrBlank() || resource.format == GermanResourceFormat.PODCAST
        if (hasArt) FeedCardPhoto(
            resource = resource,
            modifier = Modifier.fillMaxWidth().height(height * 0.50f).clip(RoundedCornerShape(12.dp)),
            reportLoaded = { actualPhotoLoaded = it },
        ) {
            if (resource.format == GermanResourceFormat.PODCAST) {
                PodcastField(resource, Modifier.fillMaxSize())
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(listOf(SbeColors.Surface3, SbeColors.Surface1))
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    ThemeIcon(icon = iconForFormat(resource.format), size = 48.dp, tint = SbeColors.AccentText)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(feedCardKicker(resource), Modifier.weight(1f), color = SbeColors.AccentText, style = DaylightLabel)
            FeedStoryOptions(resource, onClick = { menuOpen = true })
        }
        Text(resource.title, style = daylightSerif(titleSize), color = SbeColors.TextPrimary)
        resource.summaryDe.trim().takeIf { it.isNotEmpty() && summaryLines > 0 }?.let { summary ->
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = SbeColors.TextSecondary,
                maxLines = summaryLines,
                overflow = TextOverflow.Ellipsis
            )
        }
        val levelBand = LocalExploreLevels.current[resource.url]
        if (levelBand != null) {
            Text(
                text = ExploreLevelEstimates.labelDe(
                    levelBand,
                    com.example.domain.engine.LevelCalibration.hint(LocalLevelCalibration.current, levelBand)
                ),
                style = DaylightLabel,
                color = SbeColors.TextSecondary,
                modifier = Modifier.testTag("explore_card_level_${resource.id}")
            )
        }
        FeedStoryTrust(resource, saved, completed)
        Box(Modifier.fillMaxWidth().height(1.dp).background(SbeColors.Hairline))
    }
    FeedCardMenu(resource, saved, completed, onToggleSave, onToggleCompleted, menuOpen, actualPhotoLoaded) { menuOpen = false }
}

@Composable
private fun FeedStoryOptions(resource: GermanLearningResource, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp).testTag("explore_card_options_${resource.id}")) {
        Icon(Icons.Rounded.MoreVert, contentDescription = "Optionen für ${resource.title}", tint = SbeColors.TextSecondary)
    }
}

@Composable
private fun FeedStoryTrust(resource: GermanLearningResource, saved: Boolean, completed: Boolean) {
    val details = listOfNotNull(
        feedCardTrust(resource).takeIf { it.isNotBlank() },
        "Gemerkt".takeIf { saved },
        "Abgeschlossen".takeIf { completed }
    ).joinToString(" · ")
    if (details.isNotEmpty()) Text(details, style = DaylightLabel, color = SbeColors.TextSecondary,
        modifier = Modifier.testTag("explore_card_trust_${resource.id}"))
}

/** Long-press menu shared by feed cards and story rows: save, complete, credit. */
@Composable
private fun FeedCardMenu(
    resource: GermanLearningResource,
    saved: Boolean,
    completed: Boolean,
    onToggleSave: () -> Unit,
    onToggleCompleted: (() -> Unit)?,
    open: Boolean,
    actualPhotoLoaded: Boolean,
    onDismiss: () -> Unit
) {
    // The options button and long-press open the same menu.
    if (open) {
        com.example.ui.ds.ImmersiveModalSheet(
            title = resource.title,
            onDismiss = onDismiss,
            tag = "explore_card_menu_${resource.id}"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                com.example.ui.ds.ImmersiveMenuRow(
                    label = if (saved) "Nicht mehr merken" else "Für später merken",
                    onClick = { onDismiss(); onToggleSave() },
                    tag = "explore_card_save_${resource.id}"
                )
                if (onToggleCompleted != null) {
                    com.example.ui.ds.ImmersiveMenuRow(
                        label = if (completed) "Erledigt-Markierung entfernen" else "Als abgeschlossen markieren",
                        onClick = { onDismiss(); onToggleCompleted() },
                        tag = "explore_card_complete_${resource.id}"
                    )
                }
                val credit = resource.imageCreditDe.takeIf { actualPhotoLoaded }
                // Credit only the publisher artwork actually displayed, never a failed image.
                if (!credit.isNullOrBlank()) {
                    com.example.ui.ds.ImmersiveMenuRow(
                        label = "Bild: $credit",
                        onClick = onDismiss,
                        tag = "explore_card_credit_${resource.id}"
                    )
                }
            }
        }
    }
}

private fun feedCardFormatLabel(format: GermanResourceFormat): String = when (format) {
GermanResourceFormat.VIDEO -> "Video"
GermanResourceFormat.PODCAST -> "Podcast"
GermanResourceFormat.VISUAL_MAGAZINE -> "Magazin"
else -> "Artikel"
}

/** QUELLE · FORMAT · real length: "DW · ARTIKEL · 6 MIN LESEN", "ZDF · VIDEO · 4:20". The publisher is the
 *  resource's own sourceName; a length is shown only when the resource carries one (durationSeconds /
 *  wordCount); never estimated from the summary. */
internal fun feedCardKicker(resource: GermanLearningResource): String {
val label = feedCardFormatLabel(resource.format)
val seconds = resource.durationSeconds?.takeIf { it > 0 }
val words = resource.wordCount?.takeIf { it > 0 }
val length = when (resource.format) {
    GermanResourceFormat.VIDEO -> seconds?.let { "%d:%02d".format(it / 60, it % 60) }
    GermanResourceFormat.PODCAST -> seconds?.let { "${maxOf(1, (it + 30) / 60)} Min" }
    else -> words?.let { "${maxOf(1, (it + 199) / 200)} Min Lesen" }
}
val source = resource.sourceName.takeIf { it.isNotBlank() }
return listOfNotNull(source, label, length).joinToString(" · ").uppercase()
}

/** "IN DER APP · ÖFFENTLICH-RECHTLICH · GEPRÜFT": render-time class leads, then the trust line. */
internal fun feedCardTrust(resource: GermanLearningResource): String {
val classLabel = exploreClassLabelDe(exploreResourceClass(resource)).uppercase()
val trust = exploreTrustLine(resource).uppercase()
val cache = when (resource.origin) {
    ResourceOrigin.CACHED_FEED, ResourceOrigin.STALE_FEED -> "ZWISCHENSPEICHER"
    else -> ""
}
return listOf(classLabel, trust, cache).filter { it.isNotBlank() }.joinToString(" · ")
}

@Composable
private fun FeedCardPhoto(
resource: GermanLearningResource,
modifier: Modifier = Modifier,
fallbackCredit: String? = null,
reportLoaded: (Boolean) -> Unit = {},
fallback: @Composable () -> Unit
) {
val imageUrl = resource.imageUrl
if (imageUrl.isNullOrBlank()) { // original image first even without a credit string (3 Dec 2026, Instinct)
    Box(modifier = modifier) {
        fallback()
        FeedCardFallbackCredit(fallbackCredit)
    }
    return
}
var imageFailed by remember(imageUrl) { mutableStateOf(false) }
var imageLoaded by remember(imageUrl) { mutableStateOf(false) }
if (imageFailed) {
    Box(modifier = modifier) {
        fallback()
        FeedCardFallbackCredit(fallbackCredit)
    }
    return
}
Box(modifier = modifier) {
    if (!imageLoaded) fallback()
    coil.compose.AsyncImage(
        model = coil.request.ImageRequest.Builder(LocalContext.current)
            .data(imageUrl)
            .memoryCacheKey(imageUrl)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .build(),
        contentDescription = null, // The surrounding story already names the image subject.
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (imageLoaded) "topic_image_loaded" else "topic_image"),
        onSuccess = { success ->
            val drawable = success.result.drawable
            if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                imageLoaded = true
                reportLoaded(true)
            } else {
                imageFailed = true
                reportLoaded(false)
            }
        },
        onError = { imageFailed = true; reportLoaded(false) }
    )
    if (!imageLoaded) FeedCardFallbackCredit(fallbackCredit)
}
}

/**
 * 3 Dec 2026 (Instinct, lane I): the fallback photograph's credit, bottom-end over the
 * card's scrim. Renders only while the fallback is the photo on show (no publisher
 * image, or it is loading / failed) — once the publisher photo loads, its own credit
 * lives in the long-press menu instead. 11sp minimum per the daylight type rules.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.FeedCardFallbackCredit(credit: String?) {
if (credit.isNullOrBlank()) return
Text(
    text = credit,
    style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 12.sp),
    color = DaylightColors.Ivory.copy(alpha = 0.75f),
    maxLines = 1,
    modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 12.dp, bottom = 10.dp)
)
}

/**
 * The podcast card's designed field when no photograph exists (mockup: navy-violet gradient
 * with a white waveform). Bar heights derive deterministically from the resource id,
 * same rule as the old WaveformHint — a hint, never the episode's real waveform.
 */
@Composable
private fun PodcastField(resource: GermanLearningResource, modifier: Modifier = Modifier) {
val seed = resource.id.hashCode()
Box(
    modifier = modifier.background(
        Brush.verticalGradient(
            0f to Color(0xFF0F1426),
            0.5f to Color(0xFF2A2468),
            1f to Color(0xFF0B1020)
        )
    )
) {
    // Thin contour lines, ~15% alpha.
    androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
        for (i in 0 until 7) {
            val y = size.height * (0.12f + i * 0.13f)
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, y)
                cubicTo(size.width * 0.3f, y - 28f - i * 3f, size.width * 0.65f, y + 34f, size.width, y - 10f)
            }
            drawPath(path, Color.White.copy(alpha = 0.15f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
        }
    }
    // 30 bars, 2.7dp wide, 4.8dp pitch (144dp), max 59dp tall, centred at ~59% down.
    androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
        val pitch = 4.8.dp.toPx()
        val barW = 2.7.dp.toPx()
        val maxH = 52.dp.toPx()
        val startX = (size.width - 30 * pitch) / 2f + (pitch - barW) / 2f
        val cy = size.height * 0.55f
        for (index in 0 until 30) {
            val fraction = 0.2f + 0.8f * abs(sin(index * 0.9f + seed * 0.013f))
            val h = maxH * fraction
            drawRoundRect(
                color = Color(0xFFC9C2FF).copy(alpha = 0.9f),
                topLeft = androidx.compose.ui.geometry.Offset(startX + index * pitch, cy - h / 2f),
                size = androidx.compose.ui.geometry.Size(barW, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f)
            )
        }
    }
}
}

/** A compact index entry. Focus and touch can open the story or its separate options. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun ExploreStoryRow(
    resource: GermanLearningResource,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    completed: Boolean = false,
    onToggleCompleted: (() -> Unit)? = null
) {
    var menuOpen by remember(resource.url) { mutableStateOf(false) }
    var actualPhotoLoaded by remember(resource.imageUrl) { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("explore_card_${resource.id}")
            .combinedClickable(
                role = Role.Button,
                onClickLabel = "Beitrag öffnen",
                onClick = onOpen,
                onLongClick = { menuOpen = true },
                onLongClickLabel = "Beitragsoptionen anzeigen"
            )
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        FeedCardPhoto(
            resource = resource,
            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)),
            reportLoaded = { actualPhotoLoaded = it },
        ) {
            Box(Modifier.fillMaxSize().background(SbeColors.Surface2), contentAlignment = Alignment.Center) {
                ThemeIcon(icon = iconForFormat(resource.format), size = 24.dp, tint = SbeColors.AccentText)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(feedCardKicker(resource), style = DaylightLabel, color = SbeColors.AccentText)
            Text(resource.title, style = daylightSerif(22.sp), color = SbeColors.TextPrimary)
            FeedStoryTrust(resource, saved, completed)
        }
        FeedStoryOptions(resource, onClick = { menuOpen = true })
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(SbeColors.Hairline))
    FeedCardMenu(resource, saved, completed, onToggleSave, onToggleCompleted, menuOpen, actualPhotoLoaded) { menuOpen = false }
}
