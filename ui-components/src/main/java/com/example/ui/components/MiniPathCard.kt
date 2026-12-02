package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MiniPathDay
import com.example.domain.engine.ThemedMiniPath
import com.example.domain.engine.ThemedMiniPathCatalog
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette

/** Five-day themed path over already-authored content (feature review #5). */
@Composable
fun MiniPathCard(
    path: ThemedMiniPath,
    completedUnitIds: Set<String>,
    completedStoryIds: Set<String>,
    onStartDay: (MiniPathDay) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val next = ThemedMiniPathCatalog.nextDayIndex(path, completedUnitIds, completedStoryIds)
    DsCard(modifier = modifier.testTag("mini_path_${path.id}")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            DsSectionHeader(title = path.titleDe)
            Text(path.subtitleDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                path.days.forEachIndexed { index, day ->
                    val done = ThemedMiniPathCatalog.dayDone(day, completedUnitIds, completedStoryIds)
                    val isNext = index == next
                    val color = when {
                        done -> palette.accentFor(DsMood.SUCCESS)
                        isNext -> palette.primaryAccent
                        else -> palette.borderStroke
                    }
                    Box(
                        modifier = Modifier
                            .size(if (isNext) 30.dp else 24.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable(enabled = isNext, role = Role.Button) { onStartDay(day) }
                            .testTag("mini_path_node_${day.contentId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (done) "✓" else "${index + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (done || isNext) palette.canvasBg else palette.textSecondary
                        )
                    }
                }
            }
            val current = path.days.getOrNull(next)
            current?.let {
                DsPill(
                    text = "Tag ${next + 1}/5 · ${it.titleDe}",
                    mood = DsMood.PRIMARY,
                    modifier = Modifier.padding(top = DsSpace.xs)
                )
            }
        }
    }
}
