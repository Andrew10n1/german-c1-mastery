package com.example.ui.ds

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.SpectralReadingFamily

/**
 * Shared editorial grammar (2 Dec 2026, Instinct; UNVERIFIED until CI). Every screen
 * draws its cards, section headers and stage scrims from these tokens so Heute,
 * Entdecken, Hören, Sprechen and Lesen read as one publication: 12dp corners, a brass
 * kicker over a serif headline, one bottom scrim, the stage ivory on obsidian.
 */
object EditorialTokens {
    val cardRadius = 12.dp
    val cardMinHeight = 168.dp
    val contentPadding = 16.dp

    /** Bottom scrim shared by every image-first surface. */
    @Composable
    fun scrim(): Brush {
        val obsidian = LocalVibePalette.current.imprintStageBg
        return Brush.verticalGradient(
            0f to Color.Transparent,
            0.45f to obsidian.copy(alpha = 0.35f),
            1f to obsidian.copy(alpha = 0.94f)
        )
    }
}

/** Section header in the editorial voice: brass kicker over a serif title. */
@Composable
fun EditorialSectionHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = kicker, style = DsKickerStyle, color = palette.goldAccent, maxLines = adaptiveMaxLines(1), overflow = TextOverflow.Ellipsis)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = SpectralReadingFamily,
                fontWeight = FontWeight.Medium
            ),
            color = palette.textPrimary,
            maxLines = adaptiveMaxLines(2),
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Image-first story card (2 Dec 2026, Instinct; UNVERIFIED until CI): the photograph
 * carries the card, the kicker and serif headline sit on a bottom gradient. Static,
 * no animation. Presentation only: all strings come from the caller. The photo is
 * decorative here (the headline names the item), so it has no content description.
 */
@Composable
fun EditorialStoryCard(
    @DrawableRes imageRes: Int,
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    minHeight: androidx.compose.ui.unit.Dp = EditorialTokens.cardMinHeight
) {
    val palette = LocalVibePalette.current
    val obsidian = palette.imprintStageBg
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(EditorialTokens.cardRadius))
            .background(obsidian)
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(EditorialTokens.scrim())
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = EditorialTokens.contentPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = kicker,
                style = DsKickerStyle,
                // Over a photo the medium violet (goldAccent = Ember 8B5CF6) reads too
                // dark; the light violet token keeps the accent identity with contrast.
                color = com.example.ui.ds.PaletteB.AccentVioletLight,
                maxLines = adaptiveMaxLines(1),
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = SpectralReadingFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.imprintStageText,
                maxLines = adaptiveMaxLines(3),
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
