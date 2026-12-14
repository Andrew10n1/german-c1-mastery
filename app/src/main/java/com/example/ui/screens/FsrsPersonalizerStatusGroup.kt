package com.example.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.domain.engine.FsrsPersonalizationStatus
import com.example.ui.ds.DialogText
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.ImmersiveDialog
import com.example.ui.ds.SkillAccent
import com.example.ui.theme.LocalVibePalette
import androidx.compose.material3.MaterialTheme

/**
 * Profil / Einstellungen group: what the on-device FSRS personaliser has done, and the learner's
 * way back to the standard weights. Reset keeps the review log. [status] null renders nothing,
 * so hosts without the data (previews, older tests) are unchanged.
 */
@Composable
internal fun FsrsPersonalizerStatusGroup(
    status: FsrsPersonalizationStatus?,
    onReset: () -> Unit,
    onAllowFitting: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (status == null) return
    val palette = daylightNightPalette(LocalVibePalette.current)
    val lines = remember(status) { FsrsStatusText.format(status) }
    var confirmReset by remember { mutableStateOf(false) }
    // Weights, last run and held-out fit are for the curious: one tap deeper, not three lines up front.
    var showDetails by remember { mutableStateOf(false) }
    SettingsGroup(
        title = "Lernmodell (FSRS)",
        accent = SkillAccent.Lesen,
        modifier = modifier.testTag("fsrs_status_group"),
        subtitle = "Schätzt aus deinen Wiederholungen, wie schnell du vergisst. Nur auf diesem Gerät."
    ) {
        Text(
            lines.headline,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
            modifier = Modifier.testTag("fsrs_status_headline")
        )
        Text(lines.reviews, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("fsrs_status_reviews"))
        DsGhostAction(
            text = if (showDetails) "Details ausblenden" else "Details",
            onClick = { showDetails = !showDetails },
            testTag = "fsrs_status_details_toggle",
            background = palette.elevatedSurface
        )
        if (showDetails) {
            Text(lines.activeWeights, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("fsrs_status_active"))
            Text(lines.lastRun, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("fsrs_status_last_run"))
            lines.heldOut?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("fsrs_status_held_out"))
            }
        }
        if (status.canReset) {
            DsGhostAction(
                text = "Auf Standardwerte zurücksetzen",
                onClick = { confirmReset = true },
                testTag = "fsrs_reset_button",
                background = palette.elevatedSurface
            )
        }
        if (status.paused) {
            DsGhostAction(
                text = "Anpassung wieder zulassen",
                onClick = onAllowFitting,
                testTag = "fsrs_allow_button",
                background = palette.elevatedSurface
            )
        }
    }
    if (confirmReset) {
        ImmersiveDialog(
            title = "Auf Standardwerte zurücksetzen?",
            onDismiss = { confirmReset = false },
            tag = "fsrs_reset_dialog",
            confirmText = "Zurücksetzen",
            onConfirm = {
                confirmReset = false
                onReset()
            },
            dismissText = "Abbrechen",
            accent = SkillAccent.Lesen
        ) {
            DialogText(
                "Die Planung nutzt wieder die Standardwerte. Dein Wiederholungsprotokoll bleibt erhalten, " +
                    "bereits geplante Termine ändern sich nicht. Bis du die Anpassung wieder zulässt, " +
                    "wird nichts neu berechnet."
            )
        }
    }
}
