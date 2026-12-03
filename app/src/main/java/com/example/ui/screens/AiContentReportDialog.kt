package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import com.example.data.settings.ContentPrefs
import com.example.data.settings.contentDataStore
import com.example.domain.engine.AiContentReport
import com.example.domain.engine.AiReportKind
import com.example.domain.engine.AiReportReason
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.VibePalette
import kotlinx.coroutines.launch

/**
 * In-app report for AI-generated content (Play requirement), opened from
 * Profil → Rechtliches → "KI-Inhalte melden". The learner picks the content
 * kind and a reason, optionally adds a note, and the report is stored
 * on-device in DataStore (ContentPrefs.AI_CONTENT_REPORTS, same encoding as
 * CoachFeedbackRequest). After submitting, the share sheet forwards the
 * report text — there is no backend and no developer e-mail in the app yet
 * (the Impressum contact is still the "[E-Mail wird ergänzt]" placeholder);
 * once the owner provides it, the share should become a mailto: to that
 * address. A failed save fails closed with an honest message, never a
 * silent drop.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiContentReportDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalVibePalette.current
    var kind by remember { mutableStateOf(AiReportKind.IMAGE) }
    var reason by remember { mutableStateOf(AiReportReason.INAPPROPRIATE) }
    var note by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf<AiContentReport?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    // Busy guard (N-A-01): the save is an async DataStore transaction, so a
    // double tap used to append the same report twice. Disable "Melden" while
    // the write is in flight.
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        modifier = Modifier.testTag("ai_report_dialog"),
        onDismissRequest = onDismiss,
        title = { Text("KI-Inhalte melden") },
        text = {
            Column {
                if (submitted == null) {
                    Text(
                        text = "Unpassender KI-Inhalt? Melde ihn hier. Die Meldung bleibt auf deinem Gerät, du kannst sie teilen."
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Art des Inhalts",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiReportKind.entries.forEach { option ->
                            ReportChip(
                                label = option.labelDe,
                                selected = kind == option,
                                palette = palette,
                                onClick = { kind = option }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Grund",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiReportReason.entries.forEach { option ->
                            ReportChip(
                                label = option.labelDe,
                                selected = reason == option,
                                palette = palette,
                                onClick = { reason = option }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Hinweis (optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Text(text = "Danke — deine Meldung ist gespeichert.")
                    Spacer(Modifier.height(8.dp))
                    Text(text = "Teile sie, damit sie uns erreicht — zum Beispiel per E-Mail.")
                }
            }
        },
        confirmButton = {
            if (submitted == null) {
                com.example.ui.ds.DsButton(
                    text = if (saving) "Speichert…" else "Melden",
                    tone = com.example.ui.ds.DsButtonTone.Primary,
                    enabled = !saving,
                    onClick = {
                        if (saving) return@DsButton
                        saving = true
                        val report = AiContentReport.create(kind, reason, note.trim())
                        scope.launch {
                            try {
                                context.applicationContext.contentDataStore.edit { prefs ->
                                    val current = AiContentReport.decodeAll(prefs[ContentPrefs.AI_CONTENT_REPORTS])
                                    prefs[ContentPrefs.AI_CONTENT_REPORTS] = AiContentReport.encodeAll(current + report)
                                }
                                submitted = report
                                errorMessage = null
                            } catch (e: Exception) {
                                errorMessage = "Das hat gerade nicht geklappt. Versuch es gleich nochmal."
                            } finally {
                                saving = false
                            }
                        }
                    }
                )
            } else {
                val report = submitted
                com.example.ui.ds.DsButton(
                    text = "Teilen",
                    tone = com.example.ui.ds.DsButtonTone.Secondary,
                    enabled = report != null,
                    onClick = {
                        report?.let {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Meldung: KI-Inhalte (Sonare)")
                                putExtra(Intent.EXTRA_TEXT, AiContentReport.toShareText(it))
                            }
                            context.startActivity(Intent.createChooser(share, "Meldung teilen"))
                        }
                    }
                )
            }
        },
        dismissButton = {
            com.example.ui.ds.DsButton(text = if (submitted == null) "Abbrechen" else "Fertig", onClick = onDismiss, tone = com.example.ui.ds.DsButtonTone.Text)
        }
    )
}

/** Same pill idiom as ProfileScreen's private SelectablePill (not shared). */
@Composable
private fun ReportChip(label: String, selected: Boolean, palette: VibePalette, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
        color = if (selected) palette.primaryAccent else palette.elevatedSurface,
        border = BorderStroke(1.dp, if (selected) palette.primaryAccent else palette.borderStroke)
    ) {
        Box(
            // N-A-09: the chip was ~36 dp tall, below the 48 dp touch target.
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 13.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) palette.onPrimaryAccent else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
