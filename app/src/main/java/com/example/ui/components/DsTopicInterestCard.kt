package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import com.example.ui.theme.tactilePressScale

private val topicImages = mapOf(
    "Technologie" to R.drawable.topic_technologie,
    "Wissenschaft" to R.drawable.img_reader_hero_science,
    "Gesellschaft" to R.drawable.topic_gesellschaft,
    "Wirtschaft" to R.drawable.img_reader_hero_business,
    "Kultur" to R.drawable.img_reader_hero_culture,
    "Umwelt" to R.drawable.img_reader_hero_environment,
    "Sport" to R.drawable.topic_sport
)

/**
 * Premium selectable image card for a content interest: full-bleed topic photo,
 * dark scrim for contrast, accent check chip when selected. Selected cards get
 * an accent border; every card keeps the photo edge-to-edge so the row reads as
 * a gallery, not a settings list.
 */
@Composable
fun DsTopicInterestCard(
    topic: String,
    selected: Boolean,
    palette: VibePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imageRes = topicImages[topic] ?: R.drawable.topic_gesellschaft
    val interaction = remember { MutableInteractionSource() }
    val corner = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp)
    val borderColor = if (selected) palette.primaryAccent else palette.borderStroke

    Column(
        modifier = modifier
            .width(132.dp)
            .clip(corner)
            .background(palette.cardSurface)
            .border(1.5.dp, borderColor, corner)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Checkbox,
                onClickLabel = if (selected) "$topic abwählen" else "$topic auswählen",
                onClick = onClick
            )
            .tactilePressScale(interactionSource = interaction)
            .semantics { this.selected = selected }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(corner)
        ) {
            Image(
                painter = painterResource(imageRes),
                contentDescription = topic,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(DsSpace.sm)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        // 28 Nov 2026 (worker A): the check sits on the accent
                        // circle, so its ink is the ink-on-accent token — under
                        // the revised Zinnober #F0705F the token is the dark ink
                        // #090B0F (6.74:1), where the old hard-coded Black was
                        // only the same by accident.
                        tint = palette.onPrimaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = topic,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = DsSpace.sm, vertical = DsSpace.xs)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DsSpace.sm, vertical = DsSpace.sm),
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = if (selected) "Aktiv" else "Antippen",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) palette.primaryAccent else palette.textSecondary
            )
        }
    }
}
