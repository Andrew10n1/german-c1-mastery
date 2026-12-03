package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.domain.model.ContextTrack
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ds.PaletteB

/** Heute: the active field mix as one quiet line, so a changed profile is visible (3 Dec 2026, Instinct). */
@Composable
fun PersonalisationStrip(mixLabel: String, modifier: Modifier = Modifier, sceneLine: String = "") {
    if (mixLabel.isBlank()) return
    Text(
        text = "Dein Mix  ·  $mixLabel",
        style = MaterialTheme.typography.labelLarge,
        color = PaletteB.AccentVioletLight,
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("heute_personalisation_strip")
    )
    if (sceneLine.isNotBlank()) {
        Text(
            text = "Szene des Tages  ·  $sceneLine",
            style = MaterialTheme.typography.bodyMedium,
            color = PaletteB.TextPrimary,
            modifier = modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("heute_scene_of_day")
        )
    }
}

/** Context track of the user's leading Fachgebiet; Entdecken missions read it instead of GENERAL. */
val LocalFieldContextTrack = compositionLocalOf { ContextTrack.GENERAL }
