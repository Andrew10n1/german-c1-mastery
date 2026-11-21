package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.DailyBeatType
import com.example.domain.engine.MasterControlState
import com.example.data.resource.ResourceOrigin
import com.example.ui.ExploreUiState
import com.example.ui.theme.LocalVibePalette
import kotlin.math.roundToInt

/**
 * Transparent Real-Time Diagnostic Decision Log Card:
 * Shows *why* the Controller ordered Sector 1..N, detected latency / translation risk,
 * local SRS forgetting-curve reviews, and mistake/pruner ROI.
 */
@Composable
fun VisibleControllerFeedbackCard(
    controlState: MasterControlState,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val pt = controlState.precisionTelemetry
    val isCommander = controlState.commanderConfig.commanderEnabled

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("visible_controller_feedback_card"),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = BorderStroke(
            width = 1.3.dp,
            color = if (isCommander) palette.primaryAccent.copy(alpha = 0.72f) else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = (if (isCommander) palette.primaryAccent else palette.secondaryAccent).copy(alpha = 0.16f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCommander) Icons.Rounded.Bolt else Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = if (isCommander) palette.primaryAccent else palette.secondaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isCommander) "CONTROLLER LOG · COMMANDER AKTIV" else "LIVE CONTROLLER FEEDBACK",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isCommander) palette.primaryAccent else palette.secondaryAccent
                        )
                        Text(
                            text = "${controlState.dailySessionQueue.size} aktive Sektoren · ${controlState.cognitiveLoad.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (pt.medianResponseSeconds == null) palette.textSecondary.copy(alpha = 0.14f)
                    else if (pt.translationRiskDetected) palette.warningRed.copy(alpha = 0.14f)
                    else palette.tertiaryAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = when {
                            pt.medianResponseSeconds == null -> "Keine RT-Daten"
                            pt.translationRiskDetected -> "⚠ ${pt.medianResponseSeconds}s lange RT"
                            else -> "${pt.medianResponseSeconds}s Antwortzeit"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            pt.medianResponseSeconds == null -> palette.textSecondary
                            pt.translationRiskDetected -> palette.warningRed
                            else -> palette.tertiaryAccent
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Visible 4-row decision feed computed by DiagnosticController
            controlState.decisionFeed.forEachIndexed { idx, event ->
                val accent = when {
                    event.isOverride -> palette.primaryAccent
                    idx == 0 -> palette.goldAccent
                    idx == 1 && pt.translationRiskDetected -> palette.warningRed
                    idx == 2 -> palette.secondaryAccent
                    else -> palette.tertiaryAccent
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (event.isOverride) accent.copy(alpha = 0.11f) else palette.elevatedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (event.isOverride) accent.copy(alpha = 0.55f) else palette.borderStroke
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = event.titleDe,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = event.detailDe,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = event.metricBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Compact EV/min Sector Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                controlState.dailySessionQueue.forEach { beat ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.imprintStageBg,
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "S${beat.sectorNumber} ${beat.beatType.shortSectorLabel} · ${beat.evPerMinute.roundToInt()} EV/m",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.imprintStageText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SessionQueueEditorDeck(
    controlState: MasterControlState,
    onMove: (DailyBeatType, Int) -> Unit,
    onRemove: (DailyBeatType) -> Unit,
    onAdd: (DailyBeatType) -> Unit,
    onReset: () -> Unit,
    onRegenerate: () -> Unit
) {
    val palette = LocalVibePalette.current
    val queue = controlState.dailySessionQueue
    val present = queue.map { it.beatType }.toSet()
    // Authentic lesson stages stay an ordered unit: no per-stage add/remove/move
    val alternatives = controlState.availableSessionBeats.filter { it.beatType !in present && it.authenticLessonId == null }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("session_queue_editor"),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nächste Session bearbeiten", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(
                "Reihenfolge ändern, Schritte entfernen oder verfügbare Schritte ergänzen. Änderungen gelten nur bis zum Session-Abschluss oder App-Neustart; laufende Sessions zuerst verlassen.",
                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary
            )
            Text(
                if (controlState.manualSessionQueueActive) "Manuelle Auswahl · Inhalte können sich bei neuen Lerndaten ändern."
                else "Automatische Auswahl · ${queue.sumOf { it.estimatedMinutes }} Min. geschätzt",
                style = MaterialTheme.typography.labelSmall, color = palette.primaryAccent
            )
            if (queue.isEmpty()) {
                Text("Zurzeit sind keine Schritte verfügbar.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            queue.forEachIndexed { index, beat ->
                Column(Modifier.fillMaxWidth()) {
                    Text("${index + 1}. ${beat.beatType.shortSectorLabel}: ${beat.title}", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    if (beat.authenticLessonId != null) {
                        Text(
                            "ca. ${beat.estimatedMinutes} Min. · Lektion: Reihenfolge und Auswahl fest",
                            color = palette.textSecondary, style = MaterialTheme.typography.labelSmall
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ca. ${beat.estimatedMinutes} Min.", modifier = Modifier.weight(1f), color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { onMove(beat.beatType, -1) }, enabled = index > 0,
                                modifier = Modifier.testTag("queue_up_${beat.beatType.name}")) { Text("↑") }
                            TextButton(onClick = { onMove(beat.beatType, 1) }, enabled = index < queue.lastIndex,
                                modifier = Modifier.testTag("queue_down_${beat.beatType.name}")) { Text("↓") }
                            TextButton(onClick = { onRemove(beat.beatType) }, enabled = queue.size > 1,
                                modifier = Modifier.testTag("queue_remove_${beat.beatType.name}")) { Text("Entfernen") }
                        }
                    }
                }
            }
            if (alternatives.isNotEmpty()) {
                Text("Verfügbare Schritte ergänzen", color = palette.textPrimary, style = MaterialTheme.typography.labelMedium)
                alternatives.forEach { beat ->
                    TextButton(onClick = { onAdd(beat.beatType) }, modifier = Modifier.testTag("queue_add_${beat.beatType.name}")) {
                        Text("+ ${beat.beatType.shortSectorLabel}: ${beat.title}")
                    }
                }
            } else {
                Text("Keine weiteren Schritte unter den aktuellen Einstellungen verfügbar.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onReset, enabled = controlState.manualSessionQueueActive, modifier = Modifier.testTag("queue_reset")) { Text("Auto-Auswahl") }
                TextButton(onClick = onRegenerate, modifier = Modifier.testTag("queue_regenerate")) { Text("Neu zusammenstellen") }
            }
            Text(
                "Neu zusammenstellen rotiert vorhandene Inhalte, erzeugt keine neuen Aufgaben. Entfernte adaptive Aufgaben bleiben offen; Fortschritt und Bewertungen werden nicht gelöscht. Wenn ein Schritt nicht mehr verfügbar ist, entfällt er; bei leerer Auswahl gilt die automatische Auswahl.",
                color = palette.textSecondary, style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun ControllerResourceDeck(state: ExploreUiState, onRefresh: () -> Unit) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    var openError by remember { mutableStateOf<String?>(null) }
    val resources = state.report?.resources.orEmpty()
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("controller_resource_deck"),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Passende Quellen entdecken", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text("Lädt RSS-Metadaten nach deinem aktiven Lernfokus und deinen Interessen. Quellen werden nicht automatisch in die Session eingefügt.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            OutlinedButton(onClick = onRefresh, enabled = !state.isLoading, modifier = Modifier.testTag("controller_refresh_resources")) {
                if (state.isLoading) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Quellen werden geladen …")
                } else Text("Quellen jetzt aktualisieren")
            }
            state.error?.let { Text("Abruf eingeschränkt: $it", color = palette.warningRed, style = MaterialTheme.typography.bodySmall) }
            openError?.let { Text(it, color = palette.warningRed, style = MaterialTheme.typography.bodySmall) }
            if (resources.isEmpty() && !state.isLoading) {
                Text("Keine Quellen verfügbar. Bitte später erneut versuchen.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
            resources.take(5).forEach { resource ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(resource.title, color = palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                    val origin = when (resource.origin) {
                        ResourceOrigin.CURATED -> "Kuratiertes Verzeichnis"
                        ResourceOrigin.LIVE_FEED -> "Aktuell abgerufener Feed"
                        ResourceOrigin.CACHED_FEED -> "Feed-Cache"
                        ResourceOrigin.STALE_FEED -> "Älterer Feed-Cache"
                    }
                    Text("${resource.sourceName} · $origin${resource.publishedAt?.let { " · $it" }.orEmpty()}\n${resource.accessNoteDe}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                    if (resource.summaryDe.isNotBlank()) Text(resource.summaryDe, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        openError = null
                        runCatching { uriHandler.openUri(resource.url) }.onFailure {
                            openError = "Quelle konnte nicht geöffnet werden. Bitte Browser und Verbindung prüfen."
                        }
                    }) { Text("Originalquelle öffnen") }
                }
            }
            Text("Feed-Titel und Zusammenfassungen stammen vom Anbieter und sind nicht unabhängig geprüft. Externe Inhalte können kostenpflichtig oder offline nicht erreichbar sein. KI-Ausgaben sind trotz Qualitätsprüfung nicht verifiziert.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}
