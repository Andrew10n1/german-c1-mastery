package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Color
import com.example.ui.ds.DialogText
import com.example.ui.ds.Immersive
import com.example.ui.ds.ImmersiveDialog
import com.example.ui.ds.pressScale
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.example.ui.ds.SonareColor
import com.example.domain.engine.AiReportKind
import com.example.domain.engine.AiReportReason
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
fun AiContentReportDialog(
    onDismiss: () -> Unit,
    // 7 Dec 2026: optional presets so other screens can reuse this report path (e.g. "Frage melden" in Hören üben).
    // Defaults keep the Profil entry unchanged.
    initialKind: AiReportKind = AiReportKind.IMAGE,
    initialReason: AiReportReason = AiReportReason.INAPPROPRIATE,
    initialNote: String = ""
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf(initialKind) }
    var reason by remember { mutableStateOf(initialReason) }
    var note by remember { mutableStateOf(initialNote) }
    var submitted by remember { mutableStateOf<AiContentReport?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    // Busy guard (N-A-01): the save is an async DataStore transaction; ignore taps while it runs.
    var saving by remember { mutableStateOf(false) }

    // Restyled 4 Dec 2026 (worker 4, UNCOMPILED): Immersive dialog, glass chips, filled glass field,
    // white pill confirm, glass pill dismiss. Texts, tags and the save/share logic are unchanged.
    ImmersiveDialog(
        title = "KI-Inhalte melden",
        onDismiss = onDismiss,
        tag = "ai_report_dialog",
        confirmText = if (submitted == null) (if (saving) "Speichert…" else "Melden") else "Teilen",
        onConfirm = {
            val done = submitted
            if (done == null) {
                if (!saving) {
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
            } else {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Meldung: KI-Inhalte (Sonare)")
                    putExtra(Intent.EXTRA_TEXT, AiContentReport.toShareText(done))
                }
                context.startActivity(Intent.createChooser(share, "Meldung teilen"))
            }
        },
        dismissText = if (submitted == null) "Abbrechen" else "Fertig"
    ) {
        Column {
            if (submitted == null) {
                DialogText("Unpassender KI-Inhalt? Melde ihn hier. Die Meldung bleibt auf deinem Gerät, du kannst sie teilen.")
                Spacer(Modifier.height(16.dp))
                ReportLabel("Art des Inhalts")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiReportKind.entries.forEach { option ->
                        ReportChip(option.labelDe, kind == option) { kind = option }
                    }
                }
                Spacer(Modifier.height(16.dp))
                ReportLabel("Grund")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiReportReason.entries.forEach { option ->
                        ReportChip(option.labelDe, reason == option) { reason = option }
                    }
                }
                Spacer(Modifier.height(16.dp))
                TextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Hinweis (optional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SonareColor.Surface2,
                        unfocusedContainerColor = SonareColor.Surface2,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color.White.copy(alpha = 0.85f),
                        unfocusedLabelColor = Color.White.copy(alpha = 0.75f),
                        cursorColor = Color.White,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(text = it, color = SonareColor.ErrorText)
                }
            } else {
                DialogText("Danke — deine Meldung ist gespeichert.")
                Spacer(Modifier.height(8.dp))
                DialogText("Teile sie, damit sie uns erreicht — zum Beispiel per E-Mail.")
            }
        }
    }
}

@Composable
private fun ReportLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp), color = SonareColor.TextPrimary)
    Spacer(Modifier.height(8.dp))
}

/** Chip; selected = violet 16% fill with violet text (spec 5). 48dp touch target, no outline. */
@Composable
private fun ReportChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
            .background(if (selected) Immersive.Violet.copy(alpha = 0.16f) else Immersive.Surface2)
            .pressScale(onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
            color = if (selected) SonareColor.AccentText else SonareColor.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
