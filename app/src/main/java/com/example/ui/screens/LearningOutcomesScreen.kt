package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MasterControlState
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ErrorArchetype
import com.example.ui.theme.LocalVibePalette

@Composable
fun LearningOutcomesScreen(
    controlState: MasterControlState,
    recordings: List<SpeakingRecordingEntity>,
    observations: List<LearningObservationEntity>,
    generatedContentVersions: List<GeneratedContentVersionEntity>,
    recordingActionError: String?,
    generatedContentActionError: String?,
    onDeleteRecording: (String) -> Unit,
    onRejectGeneratedContentVersion: (String) -> Unit,
    onSaveBenchmark: (
        String, String, String, String, Int, Int, Int, String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    var recordingId by remember { mutableStateOf("") }
    var promptId by remember { mutableStateOf("") }
    var transcript by remember { mutableStateOf("") }
    var raterId by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var fluency by remember { mutableFloatStateOf(3f) }
    var pronunciation by remember { mutableFloatStateOf(3f) }
    var interaction by remember { mutableFloatStateOf(3f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Lernwirkung & Benchmark", style = MaterialTheme.typography.headlineSmall)
        Text("Diese Kennzahlen nutzen tatsächliche Antworten statt Aktivitätsabschluss.")
        MasteryConstellation(controlState)
        ErrorDnaCard(controlState)
        if (controlState.hasFunctionalReadinessEvidence) {
            Text("Interne Funktions-C1-Schätzung: ${controlState.functionalC1ReadinessPercent}%")
        } else {
            Text("Funktions-C1-Schätzung: noch keine passende bewertete Evidenz")
        }
        if (controlState.hasExamReadinessEvidence) {
            Text("Interne Prüfungsbereitschafts-Schätzung: ${controlState.examReadinessPercent}%")
        } else {
            Text("Prüfungsbereitschaft: noch keine passende bewertete Evidenz")
        }
        if (controlState.hasScoredSkillEvidence) {
            Text(
                "Sprachband: ${controlState.cefrLevel}. Diese interne Schätzung ist keine CEFR-Zertifizierung.",
                color = LocalVibePalette.current.textSecondary
            )
        } else {
            Text("Sprachband: noch nicht eingestuft")
        }
        Text("Antwortzeitindex: ${controlState.precisionTelemetry.automaticityIndexPercent?.let { "$it%" } ?: "noch keine Daten"}")
        Text("Median-Latenz: ${controlState.precisionTelemetry.medianResponseSeconds?.let { "${it}s" } ?: "noch keine Daten"}")

        Text("Deine persönliche Baseline & Lernverläufe", style = MaterialTheme.typography.titleMedium)
        Text(
            "Der erste gültige Wert je Aufgabenformat ist dein persönlicher Ausgangspunkt; spätere Werte stammen aus neuen Aufgaben.",
            style = MaterialTheme.typography.bodySmall,
            color = LocalVibePalette.current.textSecondary
        )
        val comparableGroups = observations
            .filter { it.isValid && it.scorePercent != null }
            .groupBy { it.taskType to it.itemVersion }
            .entries
            .sortedByDescending { entry -> entry.value.minOfOrNull { it.createdAt } ?: Long.MAX_VALUE }
            .take(6)
        if (comparableGroups.isEmpty()) {
            Text("Deine Baseline entsteht mit den ersten bewerteten Aufgaben.")
        } else {
            comparableGroups.forEach { (key, group) ->
                val ordered = group.sortedBy { it.createdAt }
                val firstScore = ordered.first().scorePercent ?: return@forEach
                val latestScore = ordered.last().scorePercent ?: return@forEach
                Text("${key.first} · ${key.second}", style = MaterialTheme.typography.labelLarge)
                Text("Baseline: $firstScore%")
                if (ordered.size == 1) {
                    Text("Noch kein späterer Vergleich vorhanden.")
                } else {
                    Text(
                        "${ordered.size} gültige Bewertungen · zuletzt $latestScore% " +
                            "(${if (latestScore >= firstScore) "+" else ""}${latestScore - firstScore} pp seit Baseline)"
                    )
                    ordered.groupBy { it.createdAt / 604_800_000L }
                        .toSortedMap()
                        .entries
                        .toList()
                        .takeLast(4)
                        .forEach { (week, weekly) ->
                            val average = weekly.mapNotNull { it.scorePercent }.average().toInt()
                            val weekStart = java.util.Date(week * 604_800_000L)
                            val weekLabel = java.text.SimpleDateFormat(
                                "yyyy-MM-dd",
                                java.util.Locale.getDefault()
                            ).format(weekStart)
                            Text("Woche ab $weekLabel: $average% (${weekly.size} Bewertungen)")
                        }
                }
            }
        }

        Text("Generierte Inhalte & Qualität", style = MaterialTheme.typography.titleMedium)
        Text(
            "Geprüfte adaptive Inhalte werden versioniert. Fehler melden setzt eine frühere freigegebene Version zurück oder deaktiviert den Inhalt.",
            style = MaterialTheme.typography.bodySmall,
            color = LocalVibePalette.current.textSecondary
        )
        generatedContentActionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val activeGeneratedContent = generatedContentVersions
            .filter { it.isActive && it.qualityStatus == "APPROVED" }
            .take(8)
        if (activeGeneratedContent.isEmpty()) {
            Text("Noch keine versionierten adaptiven Inhalte vorhanden.")
        } else {
            activeGeneratedContent.forEach { version ->
                val hasFallback = generatedContentVersions.any {
                    it.contentKey == version.contentKey &&
                        it.versionId != version.versionId &&
                        it.qualityStatus == "APPROVED"
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "${version.contentType} · v${version.versionNumber} · ${version.modelVersion}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        "Prompt ${version.promptVersion} · ${version.qualityStatus}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    version.sourceResourceTitle?.let { title ->
                        version.sourceResourceUrl?.let { url ->
                            TextButton(onClick = { uriHandler.openUri(url) }) {
                                Text("Quelle: $title")
                            }
                        }
                    }
                    TextButton(onClick = { onRejectGeneratedContentVersion(version.versionId) }) {
                        Text(
                            if (hasFallback) "Fehler melden & vorherige Version wiederherstellen"
                            else "Fehler melden & Inhalt deaktivieren"
                        )
                    }
                    HorizontalDivider()
                }
            }
        }

        Text("Sprechverlauf (${recordings.size})", style = MaterialTheme.typography.titleMedium)
        recordingActionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        recordings.take(12).forEach { recording ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${recording.promptId} · ${recording.createdAt}")
                Text(recording.transcript)
                Text(if (recording.audioUri == null) "Nur Transkript gespeichert" else "Audio lokal gespeichert")
                TextButton(onClick = { onDeleteRecording(recording.recordingId) }) {
                    Text("Aufnahme und Bewertung löschen")
                }
                HorizontalDivider()
            }
        }

        Text("Warum der Controller entscheidet", style = MaterialTheme.typography.titleMedium)
        controlState.decisionFeed.take(6).forEach { decision ->
            Text("${decision.titleDe}: ${decision.detailDe}")
            Text("Evidenz: ${decision.metricBadge}")
        }

        Text("Menschlich geratetes Sprech-Benchmark", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(recordingId, { recordingId = it }, Modifier.fillMaxWidth(), label = { Text("Aufnahme-ID") })
        OutlinedTextField(promptId, { promptId = it }, Modifier.fillMaxWidth(), label = { Text("Prompt-ID") })
        OutlinedTextField(raterId, { raterId = it }, Modifier.fillMaxWidth(), label = { Text("Rater-ID") })
        OutlinedTextField(transcript, { transcript = it }, Modifier.fillMaxWidth(), label = { Text("Transkript") })
        RatingSlider("Flüssigkeit", fluency) { fluency = it }
        RatingSlider("Aussprache", pronunciation) { pronunciation = it }
        RatingSlider("Interaktion", interaction) { interaction = it }
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notizen") })
        Button(
            onClick = {
                onSaveBenchmark(
                    recordingId.trim(), transcript.trim(), promptId.trim(), raterId.trim(),
                    fluency.toInt(), pronunciation.toInt(), interaction.toInt(), notes.trim()
                )
            },
            enabled = recordingId.isNotBlank() && promptId.isNotBlank() && raterId.isNotBlank()
        ) {
            Text("Benchmark speichern")
        }
    }
}

@Composable
private fun MasteryConstellation(controlState: MasterControlState) {
    val palette = LocalVibePalette.current
    val bySkill = remember(controlState.skillEvidence) {
        controlState.skillEvidence.associateBy { it.skill }
    }
    val skills = C1SkillDomain.entries
    val connections = listOf(
        0 to 1, 1 to 2, 2 to 3, 4 to 5, 5 to 6, 6 to 7,
        0 to 4, 1 to 5, 2 to 6, 3 to 7, 0 to 5, 2 to 7
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.cardSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Deine Sprach-Konstellation",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                "Farbe zeigt den letzten evidenzbasierten Stand; Grau bedeutet: noch nicht bewertet.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Box(
                modifier = Modifier.fillMaxWidth().height(188.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val points = skills.indices.map { index ->
                        androidx.compose.ui.geometry.Offset(
                            x = size.width * ((index % 4) + 0.5f) / 4f,
                            y = size.height * (if (index < 4) 0.25f else 0.75f)
                        )
                    }
                    connections.forEach { (from, to) ->
                        drawLine(
                            color = palette.borderStroke.copy(alpha = 0.75f),
                            start = points[from],
                            end = points[to],
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(2) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(4) { column ->
                                val skill = skills[row * 4 + column]
                                SkillConstellationNode(skill, bySkill[skill])
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillConstellationNode(
    skill: C1SkillDomain,
    evidence: com.example.domain.model.SkillEvidenceSnapshot?
) {
    val palette = LocalVibePalette.current
    val score = evidence?.averageScorePercent
    val color = when {
        score == null -> palette.textSecondary
        score >= 82 -> palette.tertiaryAccent
        score >= 65 -> palette.goldAccent
        else -> palette.warningRed
    }
    Column(
        modifier = Modifier.size(width = 74.dp, height = 82.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier.size(43.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { (score ?: 0).coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxSize(),
                color = color,
                trackColor = palette.elevatedSurface,
                strokeWidth = 3.dp
            )
            Surface(
                modifier = Modifier.size(31.dp),
                shape = CircleShape,
                color = if (score == null) palette.elevatedSurface else color.copy(alpha = 0.16f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = score?.let { "$it" } ?: "—",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (score == null) palette.textSecondary else color
                    )
                }
            }
        }
        Text(
            text = skill.labelDe,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
            maxLines = 1
        )
        Text(
            text = evidence?.let { "${it.assessmentCount} Belege" } ?: "Offen",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ErrorDnaCard(controlState: MasterControlState) {
    val palette = LocalVibePalette.current
    val recurringPatterns = remember(controlState.unresolvedMistakes) {
        controlState.unresolvedMistakes
            .groupBy { it.archetypeId }
            .mapValues { (_, mistakes) -> mistakes.sumOf { it.occurrences } }
            .toList()
            .sortedByDescending { it.second }
            .take(3)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.cardSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Deine Sprachmuster",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            if (recurringPatterns.isEmpty()) {
                Text(
                    "Noch kein wiederkehrendes Fehlermuster erkannt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                recurringPatterns.forEach { (id, count) ->
                    val archetype = ErrorArchetype.entries.firstOrNull { it.id == id }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = archetype?.labelDe ?: id,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (count > 1) palette.goldAccent else palette.textPrimary
                        )
                        Text(
                            text = "${count}× beobachtet · ${archetype?.diagnosticTip.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Text("$label: ${value.toInt()}/5", modifier = Modifier.weight(1f))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 1f..5f,
            steps = 3,
            modifier = Modifier.weight(2f)
        )
    }
}
