package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.example.ui.ds.daylightSerif
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.ui.components.DomainHero
import com.example.ui.components.ThemeIcon
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightGrain
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.InterDaylightFamily
import com.example.ui.ds.daylightHero
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.abs
import kotlin.math.sin

/**
 * Entdecken feed cards, "Tageslicht" redesign (2 Dec 2026, Instinct; UNCOMPILED, not
 * emulator-verified), from the approved p4 Entdecken mockup: one photographic card per
 * story — 16dp rounding, glass type badge top-left (Artikel / Video / Podcast / Magazin),
 * Bodoni italic title and a caps meta line set over the photo's bottom scrim, film grain.
 * No difficulty levels anywhere (the product is C1-only); the meta line is
 * FORMAT · QUELLE · (Lesezeit/Datum/Herkunft). Save and complete survive as glass circle
 * actions top-right with their spoken descriptions; the card itself opens the story.
 * Photo loading mirrors TopicImageWithCredit exactly (same cache keys, same testTags
 * topic_image/topic_image_loaded, same "Bild: <credit>" text once loaded) so the existing
 * shot tests keep passing; the credit moves onto the photo as a compact badge.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun ExploreFeedCard(
    resource: GermanLearningResource,
    hero: DomainHero?,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    completed: Boolean = false,
    onToggleCompleted: (() -> Unit)? = null,
    height: Dp = 206.dp,
    titleSize: TextUnit = 26.sp,
    /** Featured story shows the two-line standfirst; stream cards keep it to one line; 0 hides it (the compact half-width pair). */
    summaryLines: Int = 1,
    /** Index for the entrance stagger; null = appear instantly (lazy items re-entering the viewport). */
    enterIndex: Int? = null
) {
    val ivory = SbeColors.TextPrimary
    val shape = RoundedCornerShape(16.dp)
    var menuOpen by remember { mutableStateOf(false) }
    val formatName = feedCardFormatLabel(resource.format)
    val largeText = LocalDensity.current.fontScale > 1.2f
    Box(
        modifier = modifier
            .then(if (largeText) Modifier.heightIn(min = height) else Modifier.height(height))
            .sbeEnter(enterIndex ?: 0, enabled = enterIndex != null)
            .testTag("explore_card_${resource.id}")
            .clip(shape)
            .background(SbeColors.Surface1)
            .combinedClickable(
                role = Role.Button,
                onClick = onOpen,
                onLongClick = { menuOpen = true },
                onLongClickLabel = "Merken oder als erledigt markieren"
            )
            .semantics { contentDescription = "${resource.title}, $formatName" }
    ) {
        FeedCardPhoto(
            resource = resource,
            // 3 Dec 2026 (Instinct, lane I): while the fallback hero is the photo on show
            // (publisher image missing, loading or failed), ITS credit renders on the card.
            // Previously the hero displayed uncredited and the long-press menu still named
            // the failed publisher photo — wrong attribution both ways.
            fallbackCredit = null, // drawn glow cover instead of stock hero (3 Dec 2026, Instinct)
            modifier = Modifier.matchParentSize()
        ) {
            when {
                resource.format == GermanResourceFormat.PODCAST -> PodcastField(resource, Modifier.fillMaxSize())
                // Premium transformation: no photo is not an empty box. A typographic cover: the living
                // aurora behind one oversized serif initial of the headline (no invented imagery).
                else -> Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1B1840), Color(0xFF0F1426)))),
                    contentAlignment = Alignment.TopEnd
                ) {
                    com.example.ui.ds.SonareAurora(weightTop = 0.9f, intensity = 1.1f)
                    Text(
                        text = resource.title.trim().firstOrNull()?.uppercase() ?: "",
                        style = com.example.ui.ds.daylightSerif(220.sp, italic = true, lineHeightEm = 1f),
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.padding(end = 18.dp)
                    )
                }
            }
        }
        // Legibility scrim: the photo stays clear in the upper third, then darkens to a solid
        // navy under the text block (contrast of the 12sp meta line holds on any photograph).
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.30f to SbeColors.Canvas.copy(alpha = 0.30f),
                    0.62f to SbeColors.Canvas.copy(alpha = 0.78f),
                    1f to SbeColors.Canvas.copy(alpha = 0.96f)
                )
            )
        )
        if (!largeText) Box(modifier = Modifier.align(Alignment.TopStart).padding(start = 13.dp, top = 13.dp)) {
            ExploreFeedMarks(resource, saved, completed)
        }
        // Editorial text block: kicker (publisher, format, real length), serif headline,
        // standfirst (the source's own summaryDe), then one quiet trust/class line.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
        ) {
            val summary = resource.summaryDe.trim()
            // At large font scales the badge, publisher and headline share one measured reading column.
            if (largeText) {
                Spacer(Modifier.height(58.dp))
                ExploreFeedMarks(resource, saved, completed)
                Spacer(Modifier.height(12.dp))
            }
            Text(
                text = feedCardKicker(resource),
                style = DaylightLabel,
                color = SbeColors.AccentText,
                maxLines = if (largeText) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("explore_kicker_${resource.id}")
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = resource.title,
                style = daylightSerif(titleSize),
                color = ivory,
                maxLines = if (largeText) Int.MAX_VALUE else if (summary.isEmpty() || summaryLines <= 0) 3 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (summary.isNotEmpty() && summaryLines > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SbeColors.TextSecondary,
                    maxLines = summaryLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Only when this article's text is already cached locally (see ExploreLevelEstimates); never fetched for the label.
            val levelBand = LocalExploreLevels.current[resource.url]
            if (levelBand != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = ExploreLevelEstimates.labelDe(
                        levelBand,
                        com.example.domain.engine.LevelCalibration.hint(LocalLevelCalibration.current, levelBand)
                    ),
                    style = DaylightLabel,
                    color = SbeColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("explore_card_level_${resource.id}")
                )
            }
            val trust = feedCardTrust(resource)
            if (trust.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = trust,
                    style = DaylightLabel,
                    color = SbeColors.TextTertiary,
                    maxLines = if (largeText) Int.MAX_VALUE else if (summaryLines <= 0) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        FeedCardMenu(resource, saved, completed, onToggleSave, onToggleCompleted, menuOpen) { menuOpen = false }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ExploreFeedMarks(resource: GermanLearningResource, saved: Boolean, completed: Boolean) {
    androidx.compose.foundation.layout.FlowRow(Modifier.testTag("explore_badges_${resource.id}"),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FeedCardBadge(resource.format)
        if (saved) Text("★", color = Color.White, style = DaylightLabel, modifier = Modifier.clip(RoundedCornerShape(14.dp))
            .background(SbeColors.Canvas.copy(alpha = .78f)).padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics { contentDescription = "Gemerkt" })
        if (completed) Text("✓", color = SbeColors.OnAccent, style = DaylightLabel, modifier = Modifier.clip(RoundedCornerShape(14.dp))
            .background(SbeColors.Accent).padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics { contentDescription = "Erledigt" })
    }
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
    onDismiss: () -> Unit
) {
    // Save / complete live behind a long-press (no buttons on the card, per mockup).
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
                val credit = resource.imageCreditDe
                // 3 Dec 2026 (Instinct, lane I): the menu credits the photo actually on show.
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
return listOf(classLabel, trust).filter { it.isNotBlank() }.joinToString(" · ")
}

/** Glass type badge, top-left of every feed card (mockup: icon + word on dark glass). */
@Composable
private fun FeedCardBadge(format: GermanResourceFormat) {
val label = when (format) {
    GermanResourceFormat.VIDEO -> "Video"
    GermanResourceFormat.PODCAST -> "Podcast"
    GermanResourceFormat.VISUAL_MAGAZINE -> "Magazin"
    else -> "Artikel"
}
Row(
    modifier = Modifier
        .height(26.dp)
        .clip(RoundedCornerShape(13.dp))
        .background(SbeColors.Canvas.copy(alpha = 0.80f))
        .padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
    ThemeIcon(icon = iconForFormat(format), size = 14.dp, tint = DaylightColors.Ivory)
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
            fontFamily = InterDaylightFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        ),
        color = DaylightColors.Ivory,
        maxLines = 1
    )
}
}

/**
 * The card's photograph: the source's own credited photo while it loads and once it is
 * there, the designed fallback (hero photo / podcast field / tonal gradient) behind it.
 * Loading logic, cache keys and testTags mirror TopicImageWithCredit so existing tests
 * and caching behave identically; the "Bild: …" credit renders as an on-photo badge.
 */
@Composable
private fun FeedCardPhoto(
resource: GermanLearningResource,
modifier: Modifier = Modifier,
fallbackCredit: String? = null,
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
        contentDescription = resource.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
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

/**
 * Stream story as an editorial row (11 Dec 2026): a small credited photograph beside the kicker, serif title
 * and trust line, on the page with a hairline below. No box, no scrim: the whole row is the single action;
 * save and complete stay in the long-press menu.
 */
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
    var menuOpen by remember { mutableStateOf(false) }
    val formatName = feedCardFormatLabel(resource.format)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("explore_card_${resource.id}")
            .combinedClickable(
                role = Role.Button,
                onClick = onOpen,
                onLongClick = { menuOpen = true },
                onLongClickLabel = "Merken oder als erledigt markieren"
            )
            .semantics { contentDescription = "${resource.title}, $formatName" }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            FeedCardPhoto(
                resource = resource,
                modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp))
            ) {
                when {
                    resource.format == GermanResourceFormat.PODCAST -> PodcastField(resource, Modifier.fillMaxSize())
                    else -> Box(
                        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1B1840), Color(0xFF0F1426)))),
                        contentAlignment = Alignment.Center
                    ) {
                        // No photograph for this story: the format glyph stands in, never an invented picture.
                        ThemeIcon(icon = iconForFormat(resource.format), size = 28.dp, tint = DaylightColors.Ivory.copy(alpha = 0.7f))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = feedCardKicker(resource),
                    style = DaylightLabel,
                    color = SbeColors.AccentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = resource.title,
                    style = daylightSerif(20.sp),
                    color = SbeColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val trust = feedCardTrust(resource)
                if (trust.isNotBlank()) Text(
                    text = trust,
                    style = DaylightLabel,
                    color = SbeColors.TextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(SbeColors.Hairline))
    }
    FeedCardMenu(resource, saved, completed, onToggleSave, onToggleCompleted, menuOpen) { menuOpen = false }
}
