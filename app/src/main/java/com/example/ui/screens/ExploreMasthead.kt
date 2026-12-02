package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ds.DsKickerStyle
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily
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
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val obsidian = palette.imprintStageBg
    Box(
        modifier = modifier
            .bleedWidth(18.dp)
            .height(520.dp)
            .clip(RoundedCornerShape(0.dp))
            .background(obsidian)
    ) {
        Image(
            painter = painterResource(R.drawable.photo_disc_blackforest),
            contentDescription = "Schwarzwald, Nationalpark",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to obsidian.copy(alpha = 0.35f),
                    0.38f to obsidian.copy(alpha = 0.18f),
                    0.68f to obsidian.copy(alpha = 0.58f),
                    1f to obsidian.copy(alpha = 0.98f)
                )
            )
        )
        Text(
            text = "Ä",
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = SpectralReadingFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.goldAccent,
            modifier = Modifier.align(Alignment.TopStart).padding(horizontal = 22.dp, vertical = 16.dp)
        )
        Text(
            text = if (isLoading) "AKTUALISIERT …" else "NEUE GESCHICHTEN",
            style = DsKickerStyle,
            color = palette.imprintStageText,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .heightIn(min = 48.dp)
                .clickable(enabled = !isLoading, role = Role.Button, onClick = onRefresh)
                .padding(horizontal = 22.dp, vertical = 16.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 26.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("SONARE  /  EDITION 01", style = DsKickerStyle, color = palette.goldAccent)
            Text("ENTDECKEN", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 3.sp), color = palette.imprintStageSubtext)
            Text(
                text = "Geschichten,\nMenschen, Perspektiven.",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 44.sp
                ),
                color = palette.imprintStageText
            )
            Text(
                text = "Foto: Smilla Heckel · CC BY-SA 4.0",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = palette.imprintStageSubtext
            )
        }
    }
}

// Only use a photograph where its subject has a defensible relation to the tag.
// Other tags deliberately use a typographic tile rather than a random image/credit.
private val TopicPhotos: Map<String, Pair<Int, String>> = mapOf(
    "GENERAL_COLLOQUIAL" to (R.drawable.photo_speak_munich to "Bahnfrend · CC BY-SA 4.0"),
    "NEWS" to (R.drawable.photo_disc_berlin to "Michielverbeek · CC BY 4.0"),
    "NATIVE_GERMAN" to (R.drawable.photo_disc_blackforest to "Smilla Heckel · CC BY-SA 4.0")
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
        Text("THEMENWELTEN", style = DsKickerStyle, color = palette.textSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(topics.take(8)) { (tag, label) ->
                val i = topics.indexOf(tag to label).coerceAtLeast(0)
                val photo = TopicPhotos[tag]
                val on = selected == tag
                Box(
                    modifier = Modifier
                        .width(if (i % 2 == 0) 170.dp else 140.dp)
                        .height(if (i % 2 == 0) 220.dp else 190.dp)
                        .padding(top = if (i % 2 == 0) 0.dp else 30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { onPick(tag) }
                        .semantics { this.selected = on }
                        .testTag("explore_topic_$tag")
                        .background(Color(0xFF282725))
                ) {
                    if (photo != null) {
                        Image(
                            painter = painterResource(photo.first),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color(0x22121010),
                                0.48f to Color(if (on) 0x66705A2C else 0x22302F2B),
                                1f to Color(if (on) 0xF2705A2C else 0xE6121010)
                            )
                        )
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        Text(
                            text = "THEMA  /  ${(i + 1).toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color(0xFFD2A452)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SpectralReadingFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(0xFFF7F1E6),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (photo != null) {
                            Text(
                                text = photo.second,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = Color(0xB3F7F1E6),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
