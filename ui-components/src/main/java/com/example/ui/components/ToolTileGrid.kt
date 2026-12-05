package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.ds.SkillAccent
import com.example.ui.ds.pressScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One tool: an icon and a short one-line label. [tag] becomes the test tag. */
data class ToolTile(val tag: String, val label: String, val icon: ImageVector, val detail: String? = null)

/**
 * Icon tiles in a fixed-column grid (4 Dec 2026, Instinct): one clear icon and a one-line label per
 * tile, no descriptions, no arrows, no outline. Flat tinted tiles, no card inside a card.
 * Icons: Material Icons (Apache 2.0), via androidx material-icons-extended.
 */
@Composable
fun ToolTileGrid(
    tiles: List<ToolTile>,
    onClick: (ToolTile) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 2,
) {
    // 5 Dec 2026 (worker 3, audit D2): one accent for every tile (violet), neutral surface, hairline border.
    val accent = SkillAccent.Schreiben
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(columns).forEach { rowTiles ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowTiles.forEach { tile ->
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 104.dp)
                            .clip(shape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
                            .pressScale { onClick(tile) }
                            .testTag(tile.tag),
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Box(
                                Modifier.size(28.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Icon(tile.icon, contentDescription = null, tint = accent.glow, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.size(14.dp))
                            Text(
                                text = tile.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 17.sp),
                                color = Color.White,
                                maxLines = 2,
                                softWrap = true,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (tile.detail != null) {
                                Text(
                                    text = tile.detail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                // A lone last tile fills the row (no empty half).
            }
        }
    }
}
