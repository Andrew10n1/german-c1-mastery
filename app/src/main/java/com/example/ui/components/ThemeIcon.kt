package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.icons.AppIcon
import com.example.ui.theme.LocalVibePalette

@Composable
fun ThemeIcon(
    icon: AppIcon,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalVibePalette.current.primaryAccent,
    contentDescription: String? = null
) {
    val palette = LocalVibePalette.current
    val vector = palette.iconSet.icons.getValue(icon)
    Icon(
        imageVector = vector,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint
    )
}

@Preview(showBackground = true, widthDp = 480)
@Composable
private fun ThemeIconPreview() {
    val palette = LocalVibePalette.current
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppIcon.entries.forEach { icon ->
            ThemeIcon(icon = icon, tint = palette.textPrimary)
        }
    }
}
