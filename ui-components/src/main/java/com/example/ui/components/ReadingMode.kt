package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.settings.ReadingModeStore
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.theme.VibePalette
import com.example.ui.theme.paperVibePalette

/**
 * Sepia/AMOLED reading modes (10 Dec 2026, item 10, lane S). Self-contained: every color is defined
 * here, nothing reads or edits AccentStyle, PaletteB, Theme or the design system. Reader screens
 * provide [LocalReadingModeColors] around their text content and fall back to their current colors
 * when the value is null (standard mode, or a screen that has not adopted the modes yet).
 */
data class ReadingModeColors(
    val background: Color,
    val surface: Color,
    val text: Color,
    val textMuted: Color
)

val LocalReadingModeColors = compositionLocalOf<ReadingModeColors?> { null }

/** Palettes for the three modes. Standard returns null so screens keep their existing colors. */
fun readingModeColors(mode: Int): ReadingModeColors? = when (mode) {
    ReadingModeStore.MODE_SEPIA -> ReadingModeColors(
        background = Color(0xFFF4ECD8),
        surface = Color(0xFFEDE2C8),
        text = Color(0xFF433422),
        // Merge-lane review (10 Dec 2026): #7A6A50 computed to ~4.4:1 on the sepia paper,
        // just under the 4.5:1 AA bar; #756050 sits at ~5.0:1 on background and ~4.6:1 on surface.
        textMuted = Color(0xFF756050)
    )
    ReadingModeStore.MODE_AMOLED -> ReadingModeColors(
        background = Color(0xFF000000),
        surface = Color(0xFF141414),
        text = Color(0xFFD8D8D8),
        textMuted = Color(0xFF8F8F8F)
    )
    else -> null
}

/**
 * Reader palette per mode. Sepia reuses the contrast-tested paper palette (ThemeContrastTest);
 * AMOLED keeps every token of the dark palette and only deepens the surfaces to true black, so
 * every existing text-on-surface contrast can only improve. Standard returns null: the screen
 * renders with its current palette, unchanged.
 */
fun readingModeVibePalette(mode: Int, base: VibePalette): VibePalette? = when (mode) {
    ReadingModeStore.MODE_SEPIA -> paperVibePalette()
    ReadingModeStore.MODE_AMOLED -> base.copy(
        canvasBg = Color(0xFF000000),
        cardSurface = Color(0xFF141414),
        elevatedSurface = Color(0xFF1C1C1C),
        imprintStageBg = Color(0xFF000000),
        imprintStageSurface = Color(0xFF141414)
    )
    else -> null
}

internal fun readingModeLabelDe(mode: Int): String = when (mode) {
    ReadingModeStore.MODE_SEPIA -> "Sepia"
    ReadingModeStore.MODE_AMOLED -> "Nacht (AMOLED)"
    else -> "Standard"
}

/**
 * Mode chooser for the top of a reading screen. Three honest options, the active one is primary;
 * the choice persists through [onMode] (the caller stores it via ReadingModeStore).
 */
@Composable
fun ReadingModeChooser(mode: Int, onMode: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.testTag("reading_mode_chooser"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Lesemodus",
            style = MaterialTheme.typography.labelMedium,
            color = LocalReadingModeColors.current?.textMuted ?: MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.align(androidx.compose.ui.Alignment.CenterVertically)
        )
        ReadingModeStore.ALL_MODES.forEach { m ->
            AppButton(
                text = readingModeLabelDe(m),
                onClick = { onMode(m) },
                style = if (m == mode) AppButtonStyle.Primary else AppButtonStyle.Secondary,
                tag = "reading_mode_${m}"
            )
        }
    }
}
