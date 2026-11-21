package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AuthenticListeningMission
import com.example.ui.theme.LocalVibePalette

@Composable
fun ListeningWorkoutScreen(
    missions: List<AuthenticListeningMission>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val uriHandler = LocalUriHandler.current
    var missionIndex by remember { mutableIntStateOf(0) }
    var phase by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }
    val mission = missions.getOrNull(missionIndex)

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ECHTES HÖRVERSTEHEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
        Text("Mehrfachhören vor Textprüfung", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        mission?.let { current ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.imprintStageBg,
                border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(current.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageText)
                    Text("${current.sourceName} · ${current.difficulty}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text(
                        if (current.authenticityVerified) "Authentizität geprüft" else "Externe Quelle · Authentizität nicht unabhängig geprüft",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (current.authenticityVerified) palette.tertiaryAccent else palette.warningRed
                    )
                    Text("Sprechende: ${current.speakerCount} · Stimmen: ${current.voiceVariety}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    Text(current.listeningConditions, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Blindhören", "Mit Notizen", "Transkript").forEachIndexed { index, label ->
                    FilterChip(selected = phase == index, onClick = { phase = index }, label = { Text(label) })
                }
            }
            when (phase) {
                0 -> {
                    Text("Hören Sie zuerst einmal ohne Transkript. Erfassen Sie Thema, Sprecherrolle und 3 Belege.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Button(onClick = { runCatching { uriHandler.openUri(current.externalUrl) } }) { Text("Externe Audioquelle öffnen") }
                }
                1 -> {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Hauptpunkte, Unsicherheiten, Namen/Fristen") })
                    Text("Hören Sie erneut bei normaler Geschwindigkeit.", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Button(onClick = { runCatching { uriHandler.openUri(current.externalUrl) } }) { Text("Noch einmal hören") }
                }
                2 -> {
                    Text("Transkriptprüfung", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
                    Text(current.transcriptDe, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    current.comprehensionProbes.forEach { probe ->
                        Text(probe.promptDe, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        probe.options.forEachIndexed { index, option ->
                            Text("${if (index == probe.correctIndex) "✓" else "○"} $option", style = MaterialTheme.typography.bodySmall, color = if (index == probe.correctIndex) palette.tertiaryAccent else palette.textSecondary)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { if (missions.isNotEmpty()) missionIndex = (missionIndex - 1).mod(missions.size) }) { Text("Vorherige") }
            Button(onClick = { if (missions.isNotEmpty()) missionIndex = (missionIndex + 1).mod(missions.size) }) { Text("Nächste") }
        }
        Button(onClick = onBack) { Text("Zurück") }
    }
}
