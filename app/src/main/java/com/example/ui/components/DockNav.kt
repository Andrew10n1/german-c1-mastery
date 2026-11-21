package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ui.icons.AppIcon
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette

data class DockItem(
    val route: String,
    val icon: AppIcon,
    val label: String
)

@Composable
fun DockNav(
    items: List<DockItem>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val dockShape = RoundedCornerShape(28.dp)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = dockShape,
        color = palette.dockSurface,
        contentColor = palette.textPrimary,
        border = BorderStroke(1.dp, palette.surfaceBorderRim),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = selectedRoute == item.route
                val iconTint = if (selected) palette.primaryAccent else palette.textSecondary
                val labelColor = if (selected) palette.textPrimary else palette.textSecondary

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onSelect(item.route) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(width = 44.dp, height = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(width = 40.dp, height = 28.dp)
                                    .background(
                                        color = palette.primaryAccent.copy(alpha = 0.18f),
                                        shape = CircleShape
                                    )
                            )
                        }
                        ThemeIcon(icon = item.icon, tint = iconTint)
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = item.label,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DockNavPreview() {
    GermanC1Theme {
        DockNav(
            items = listOf(
                DockItem(route = "hub", icon = AppIcon.LEARN, label = "Learn"),
                DockItem(route = "explore", icon = AppIcon.EXPLORE, label = "Explore"),
                DockItem(route = "speak", icon = AppIcon.SPEAK, label = "Speak"),
                DockItem(route = "outcomes", icon = AppIcon.PROGRESS, label = "Progress")
            ),
            selectedRoute = "hub",
            onSelect = {}
        )
    }
}
