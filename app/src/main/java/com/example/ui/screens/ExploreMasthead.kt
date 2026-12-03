package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DaylightColors
import com.example.ui.ds.DaylightLabel
import com.example.ui.ds.daylightHero
import com.example.ui.theme.LocalVibePalette
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected

/**
 * Entdecken masthead (30 Nov 2026, Instinct; UNVERIFIED until a build
 * installs): a full-bleed photographic opening and a strip of photographic
 * topic worlds built from the real source tags of the current feed. Filtering
 * stays in ExploreScreen; this file only presents and reports taps.
 */
@Composable
internal fun ExploreHero(
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    searchOpen: Boolean = false,
    searchQuery: String = "",
    onToggleSearch: () -> Unit = {},
    onSearchQuery: (String) -> Unit = {}
) {
    // "Tageslicht" masthead (2 Dec 2026, Instinct; UNCOMPILED, not emulator-verified), from the
    // approved p4 Entdecken mockup: navy-to-plum gradient with a plum glow top right (no photo), giant Bodoni word.
    val ivory = DaylightColors.Ivory
    val heroSize = with(androidx.compose.ui.platform.LocalDensity.current) {
        // Narrow or large-text screens: "Neu heute" must not run off the right edge.
        val w = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val fit = if (isLargeText() || w < 340) minOf(78f, (w - 44) / 4.1f) else 78f
        fit.dp.toSp()
    }
    Box(
        modifier = modifier
            .bleedWidth(18.dp)
            .then(if (isLargeText()) Modifier.heightIn(min = 170.dp) else Modifier.height(170.dp))
            .background(DaylightColors.Night)
    ) {
        com.example.ui.ds.DaylightPhoto(
            imageRes = com.example.ui.ds.DaylightPlaces.berlin,
            focusY = 0.45f,
            wash = listOf(0f to com.example.ui.ds.PaletteB.BgMid, 1f to com.example.ui.ds.PaletteB.BgTop),
            scrim = listOf(
                0f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.55f),
                0.6f to com.example.ui.ds.PaletteB.BgMid.copy(alpha = 0.55f),
                1f to com.example.ui.ds.PaletteB.BgBase.copy(alpha = 0.95f)
            ),
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to com.example.ui.ds.PaletteB.BgBase,
                    0.6f to com.example.ui.ds.PaletteB.BgMid,
                    1f to com.example.ui.ds.PaletteB.BgBase
                )
            )
        )
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.radialGradient(
                    colors = listOf(com.example.ui.ds.PaletteB.BgTop.copy(alpha = 0.55f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f),
                    radius = 900f
                )
            )
        )
        Text(
            text = "ENTDECKEN",
            style = DaylightLabel.cappedScale(1.3f),
            color = ivory,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 54.dp)
        )
        Text(
            text = if (searchOpen) "SCHLIESSEN" else "SUCHE",
            style = DaylightLabel.cappedScale(1.3f),
            color = ivory.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 6.dp, top = 38.dp)
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onToggleSearch)
                .testTag("explore_search_toggle")
                .padding(horizontal = 18.dp, vertical = 16.dp)
        )
        Text(
            text = "Neu heute",
            style = daylightHero(heroSize),
            color = ivory,
            maxLines = adaptiveMaxLines(1),
            softWrap = false,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 22.dp, top = 70.dp)
        )
    }
}

// Only use a photograph where its subject has a defensible relation to the tag.
// Other tags deliberately use a typographic tile rather than a random image/credit.
private val TopicPhotos: Map<String, Pair<Int, String>> = mapOf(
    "GENERAL_COLLOQUIAL" to (R.drawable.photo_speak_munich to "Bahnfrend · CC BY-SA 4.0 · bearbeitet"),
    "NEWS" to (R.drawable.photo_disc_berlin to "Michielverbeek · CC BY 4.0"),
    "NATIVE_GERMAN" to (R.drawable.photo_disc_blackforest to "Smilla Heckel · CC BY-SA 4.0")
)

private val TopicFallbackPhotos: List<Int> = listOf(
    R.drawable.photo_disc_quedlinburg,
    R.drawable.photo_listen_speicherstadt,
    R.drawable.photo_write_hall
)

/** Photographic topic worlds. [topics] are (tag, German label) pairs from the feed. */
@Composable
internal fun ExploreTopicStrip(
    topics: List<Pair<String, String>>,
    selected: String?,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (topics.isEmpty()) return
    val palette = LocalVibePalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("THEMENWELTEN", style = DaylightLabel, color = DaylightColors.Ivory.copy(alpha = 0.85f))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(topics) { (tag, label) ->
                val i = topics.indexOf(tag to label).coerceAtLeast(0)
                val photo = TopicPhotos[tag]
                // Tags without a defensible subject photo still get a real photograph
                // (no black tiles); the credit line is only shown for the mapped ones.
                val fallbackRes = TopicFallbackPhotos[i % TopicFallbackPhotos.size]
                val on = selected == tag
                Box(
                    modifier = Modifier
                        .width(if (i % 2 == 0) 170.dp else 140.dp)
                        .height(if (i % 2 == 0) 220.dp else 190.dp)
                        .padding(top = if (i % 2 == 0) 0.dp else 30.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(role = Role.Button) { onPick(tag) }
                        .semantics { this.selected = on }
                        .testTag("explore_topic_$tag")
                        .background(DaylightColors.Night)
                ) {
                    run {
                        Image(
                            painter = painterResource(photo?.first ?: fallbackRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to DaylightColors.Night.copy(alpha = 0.10f),
                                0.48f to DaylightColors.Night.copy(alpha = 0.25f),
                                1f to DaylightColors.Night.copy(alpha = 0.92f)
                            )
                        )
                    )
                    if (on) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .border(2.dp, com.example.ui.ds.PaletteB.AccentVioletLight, RoundedCornerShape(24.dp))
                        )
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                        Text(
                            text = "THEMA  /  ${(i + 1).toString().padStart(2, '0')}",
                            style = DaylightLabel,
                            color = DaylightColors.Ivory.copy(alpha = 0.8f)
                        )
                        Text(
                            text = label,
                            style = com.example.ui.ds.daylightSerif(22.sp, italic = true),
                            color = DaylightColors.Ivory,
                            maxLines = adaptiveMaxLines(2),
                            overflow = TextOverflow.Ellipsis
                        )
                        if (photo != null) {
                            Text(
                                text = photo.second,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = DaylightColors.Ivory.copy(alpha = 0.7f),
                                maxLines = adaptiveMaxLines(1)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Search field shown under the masthead while SUCHE is open. Filters the feed live. */
@Composable
internal fun ExploreSearchField(
    query: String,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.text.BasicTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        textStyle = com.example.ui.ds.daylightSerif(20.sp, italic = true).copy(color = DaylightColors.Ivory),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(DaylightColors.Ivory),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(DaylightColors.Night, androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("explore_search_field"),
        decorationBox = { inner ->
            if (query.isEmpty()) {
                Text(
                    text = "Titel, Quelle oder Thema",
                    style = com.example.ui.ds.daylightSerif(20.sp, italic = true),
                    color = DaylightColors.Ivory.copy(alpha = 0.5f)
                )
            }
            inner()
        }
    )
}
