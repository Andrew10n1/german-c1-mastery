package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVibePalette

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
    val palette = LocalVibePalette.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { rowTiles ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowTiles.forEach { tile ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(palette.elevatedSurface, RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp))
                            .clickable(role = Role.Button) { onClick(tile) }
                            .heightIn(min = 88.dp)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag(tile.tag),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(tile.icon, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = tile.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (tile.detail != null) {
                            Text(
                                text = tile.detail,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                repeat(columns - rowTiles.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
