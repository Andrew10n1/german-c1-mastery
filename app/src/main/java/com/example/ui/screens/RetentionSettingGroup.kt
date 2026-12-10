package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.SkillAccent
import com.example.ui.theme.LocalVibePalette
import kotlin.math.roundToInt

/**
 * Profil / Einstellungen group (10 Dec 2026, owner-approved 20/10 item 4): the learner's desired retention, the chance of still
 * remembering a card when it comes up again. It was a fixed 0.90 in the UI; the setting existed only as a view-model function.
 * Presets are inside the scheduler's supported band (0.72 to 0.97); [onChange] gets the chosen fraction. A value set elsewhere that
 * is not a preset is shown as "Eigener Wert" so nothing is silently rewritten.
 */
@Composable
internal fun RetentionSettingGroup(
    retention: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = daylightNightPalette(LocalVibePalette.current)
    val percent = (retention * 100f).roundToInt()
    val preset = RETENTION_PRESETS.firstOrNull { (it.first * 100f).roundToInt() == percent }
    SettingsGroup(title = "Wiederholungs-Ziel", accent = SkillAccent.Lesen, modifier = modifier.testTag("retention_group")) {
        Text(
            "Ziel: $percent % Erinnerung",
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            modifier = Modifier.testTag("retention_headline")
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RETENTION_PRESETS.forEach { (value, label) ->
                val selected = preset?.first == value
                AppButton(
                    text = label,
                    onClick = { onChange(value) },
                    modifier = Modifier.weight(1f),
                    style = if (selected) AppButtonStyle.Primary else AppButtonStyle.Secondary,
                    tag = "retention_preset_${(value * 100f).roundToInt()}",
                    haptics = false
                )
            }
        }
        Text(
            preset?.let { "${it.third}" } ?: "Eigener Wert: $percent %. Die Voreinstellungen liegen bei 80 bis 95 %.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.testTag("retention_note")
        )
        Text(
            "Höher heißt: du wiederholst früher und öfter und vergisst weniger. Niedriger heißt: weniger Wiederholungen pro Tag, " +
                "dafür vergisst du mehr. Gilt für neue Termine; bereits geplante ändern sich nicht.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}

/** (fraction, button label, explanation of that preset). All inside the scheduler's 0.72 to 0.97 band. */
internal val RETENTION_PRESETS: List<Triple<Float, String, String>> = listOf(
    Triple(0.80f, "80 %", "Entspannt: deutlich weniger Wiederholungen, du vergisst etwa jede fünfte Karte."),
    Triple(0.85f, "85 %", "Leicht: etwas weniger Wiederholungen als der Standard."),
    Triple(0.90f, "90 %", "Standard: ausgewogen zwischen Aufwand und Behalten."),
    Triple(0.95f, "95 %", "Gründlich: mehr Wiederholungen, du vergisst nur etwa jede zwanzigste Karte.")
)
