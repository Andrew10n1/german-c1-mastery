package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.MasterControlState
import com.example.domain.engine.ErrorPatternEngine
import com.example.data.local.SpeakingRecordingEntity
import com.example.data.local.LearningObservationEntity
import com.example.data.local.GeneratedContentVersionEntity
import com.example.domain.model.C1SkillDomain
import com.example.domain.model.ErrorArchetype
import com.example.ui.components.ThemeIcon
import com.example.ui.components.WeeklyActivityGraph
import com.example.ui.icons.AppIcon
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
    onOpenProfile: () -> Unit,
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
    val activeSkillEvidence = remember(controlState.skillEvidence) {
        controlState.skillEvidence.filter { it.assessmentCount > 0 }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "PROGRESS INTELLIGENCE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LocalVibePalette.current.primaryAccent
                )
                Text(
                    "Lernwirkung & Benchmark",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = LocalVibePalette.current.textPrimary
                )
            }
            IconButton(
                onClick = onOpenProfile,
                modifier = Modifier.semantics { contentDescription = "Einstellungen öffnen" }
            ) {
                ThemeIcon(
                    icon = AppIcon.SETTINGS,
                    tint = LocalVibePalette.current.primaryAccent
                )
            }
        }
        Text(
            "Kompetenz aus echten Antworten, Abruf und bewerteter Evidenz. Aktivitätsabschluss allein zählt nicht.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalVibePalette.current.textSecondary
        )

        val scoredObservations = remember(observations) {
            observations.filter { it.isValid && it.scorePercent != null }.sortedBy { it.createdAt }
        }
        val latestComparable = remember(scoredObservations) {
            scoredObservations
                .groupBy { it.taskType to it.itemVersion }
                .values
                .filter { it.size >= 2 }
                .maxByOrNull { group -> group.maxOf { it.createdAt } }
                ?.sortedBy { it.createdAt }
        }
        val latestScore = latestComparable?.lastOrNull()?.scorePercent
        val previousScore = latestComparable?.dropLast(1)?.lastOrNull()?.scorePercent
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = LocalVibePalette.current.imprintStageBg,
            border = BorderStroke(1.dp, LocalVibePalette.current.surfaceBorderRim.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "EVIDENCE PULSE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LocalVibePalette.current.heroSecondaryAccent
                        )
                        Text(
                            "Was sich gerade bewegt",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LocalVibePalette.current.imprintStageText
                        )
                    }
                    Text(
                        latestScore?.let { "$it% zuletzt" } ?: "Noch offen",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LocalVibePalette.current.primaryAccent
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsStat(
                        label = "BEWERTET",
                        value = scoredObservations.size.toString(),
                        accent = LocalVibePalette.current.heroSecondaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStat(
                        label = "Ø SCORE",
                        value = scoredObservations.mapNotNull { it.scorePercent }.average()
                            .takeIf { !it.isNaN() }?.toInt()?.let { "$it%" } ?: "—",
                        accent = LocalVibePalette.current.primaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsStat(
                        label = "DELTA",
                        value = if (latestScore != null && previousScore != null) {
                            "${if (latestScore >= previousScore) "+" else ""}${latestScore - previousScore} pp"
                        } else "—",
                        accent = LocalVibePalette.current.tertiaryAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                WeeklyActivityGraph(controlState.recentStudyDaysActive)
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = LocalVibePalette.current.cardSurface,
            border = BorderStroke(1.dp, LocalVibePalette.current.surfaceBorderRim.copy(alpha = 0.75f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProgressRingMetric(
                    label = "Interne Funktions-C1-Schätzung",
                    value = controlState.functionalC1ReadinessPercent.takeIf {
                        controlState.hasFunctionalReadinessEvidence
                    },
                    missingText = if (controlState.hasFunctionalReadinessEvidence) null
                    else "noch keine passende bewertete Evidenz",
                    icon = AppIcon.LEARN,
                    accent = LocalVibePalette.current.primaryAccent,
                    modifier = Modifier.weight(1f)
                )
                ProgressRingMetric(
                    label = "Interne Prüfungsbereitschafts-Schätzung",
                    value = controlState.examReadinessPercent.takeIf {
                        controlState.hasExamReadinessEvidence
                    },
                    missingText = if (controlState.hasExamReadinessEvidence) null
                    else "noch keine passende bewertete Evidenz",
                    icon = AppIcon.MISSION,
                    accent = LocalVibePalette.current.secondaryAccent,
                    modifier = Modifier.weight(1f)
                )
                ProgressRingMetric(
                    label = "Antwortzeitindex",
                    value = controlState.precisionTelemetry.automaticityIndexPercent,
                    missingText = if (controlState.precisionTelemetry.automaticityIndexPercent == null) {
                        "noch keine Daten"
                    } else {
                        null
                    },
                    icon = AppIcon.SPEAK,
                    accent = LocalVibePalette.current.tertiaryAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        activeSkillEvidence.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { skillEvidence ->
                    CategoryTile(
                        skill = skillEvidence.skill,
                        percent = skillEvidence.averageScorePercent,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        MasteryConstellation(controlState)
        ErrorDnaCard(controlState)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = LocalVibePalette.current.cardSurface,
            border = BorderStroke(1.dp, LocalVibePalette.current.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (controlState.hasScoredSkillEvidence) {
                    Text(
                        "Sprachband: ${controlState.cefrLevel}. Diese interne Schätzung ist keine CEFR-Zertifizierung.",
                        color = LocalVibePalette.current.textSecondary
                    )
                } else {
                    Text("Sprachband: noch nicht eingestuft")
                }
                Text(
                    "Median-Latenz: ${controlState.precisionTelemetry.medianResponseSeconds?.let { "${it}s" } ?: "noch keine Daten"}"
                )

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
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = LocalVibePalette.current.cardSurface,
            border = BorderStroke(1.dp, LocalVibePalette.current.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = LocalVibePalette.current.cardSurface,
            border = BorderStroke(1.dp, LocalVibePalette.current.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = LocalVibePalette.current.cardSurface,
            border = BorderStroke(1.dp, LocalVibePalette.current.borderStroke)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Warum der Controller entscheidet", style = MaterialTheme.typography.titleMedium)
                controlState.decisionFeed.take(6).forEach { decision ->
                    Text("${decision.titleDe}: ${decision.detailDe}")
                    Text("Evidenz: ${decision.metricBadge}")
                }
            }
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
private fun AnalyticsStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.imprintStageSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.imprintStageSubtext)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun ProgressRingMetric(
    label: String,
    value: Int?,
    missingText: String?,
    icon: AppIcon,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(68.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { value?.coerceIn(0, 100)?.div(100f) ?: 0f },
                modifier = Modifier.fillMaxSize(),
                color = accent,
                trackColor = palette.elevatedSurface,
                strokeWidth = 5.dp
            )
            Text(
                text = value?.let { "$it%" } ?: "—",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (value == null) palette.textSecondary else palette.textPrimary
            )
        }
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemeIcon(
                icon = icon,
                modifier = Modifier.size(14.dp),
                tint = accent
            )
            Text(
                text = label,
                modifier = Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        missingText?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryTile(
    skill: C1SkillDomain,
    percent: Int?,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val icon = iconForSkill(skill)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeIcon(icon = icon, modifier = Modifier.size(18.dp), tint = palette.primaryAccent)
                Text(
                    text = skill.labelDe,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = percent?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
            LinearProgressIndicator(
                progress = { percent?.coerceIn(0, 100)?.div(100f) ?: 0f },
                color = palette.primaryAccent,
                trackColor = palette.elevatedSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(99.dp))
            )
        }
    }
}

private fun iconForSkill(skill: C1SkillDomain): AppIcon = when (skill) {
    C1SkillDomain.LISTENING -> AppIcon.LISTENING
    C1SkillDomain.READING -> AppIcon.READING
    C1SkillDomain.SPEAKING -> AppIcon.SPEAK
    C1SkillDomain.WRITING -> AppIcon.WRITING
    C1SkillDomain.GRAMMAR -> AppIcon.GRAMMAR
    C1SkillDomain.VOCABULARY -> AppIcon.VOCABULARY
    C1SkillDomain.PRAGMATICS -> AppIcon.CONVERSATION
    C1SkillDomain.TRANSFER -> AppIcon.MISSION
    C1SkillDomain.RETENTION -> AppIcon.STREAK
}

@Composable
private fun MasteryConstellation(controlState: MasterControlState) {
    val palette = LocalVibePalette.current
    val evidence = remember(controlState.skillEvidence) {
        controlState.skillEvidence.filter { it.assessmentCount > 0 }
    }
    val skills = evidence.map { it.skill }
    val skillIndices = skills.mapIndexed { index, skill -> skill.id to index }.toMap()
    val hypotheses = ErrorPatternEngine.skillHypotheses.filter {
        it.fromSkillId in skillIndices && it.toSkillId in skillIndices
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
                "Deine Sprach-Konstellation",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                "Jeder Knoten beruht auf bewerteter Datenbank-Evidenz. Verbindungen sind kuratierte Hypothesen, keine Kausalbelege.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            if (skills.isEmpty()) {
                Text("Noch keine bewertete Fähigkeit für die Konstellation.")
            } else {
                val rows = skills.chunked(4)
                Box(
                    modifier = Modifier.fillMaxWidth().height((rows.size * 96).dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val points = skills.indices.map { index ->
                            val row = index / 4
                            val column = index % 4
                            androidx.compose.ui.geometry.Offset(
                                x = size.width * (column + 0.5f) / rows[row].size,
                                y = size.height * (row + 0.5f) / rows.size
                            )
                        }
                        hypotheses.forEach { edge ->
                            val from = skillIndices.getValue(edge.fromSkillId)
                            val to = skillIndices.getValue(edge.toSkillId)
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
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rows.forEach { rowSkills ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowSkills.forEach { skill ->
                                    SkillConstellationNode(
                                        skill,
                                        evidence.firstOrNull { it.skill == skill }
                                    )
                                }
                            }
                        }
                    }
                }
                hypotheses.forEach { edge -> Text(edge.label, style = MaterialTheme.typography.labelSmall) }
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
    val diagnoses = remember(controlState.errorPatternDiagnoses) {
        controlState.errorPatternDiagnoses.take(3)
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
            if (diagnoses.isEmpty()) {
                Text(
                    "Noch kein durch bewertete Antworten belegtes wiederkehrendes Fehlermuster.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                diagnoses.forEach { diagnosis ->
                    val archetype = ErrorArchetype.entries.firstOrNull {
                        it.id == diagnosis.archetypeId
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = archetype?.labelDe ?: diagnosis.archetypeId,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (diagnosis.observationCount > 1) palette.goldAccent else palette.textPrimary
                        )
                        Text(
                            text = diagnosis.statement,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = "Evidenz-IDs: ${diagnosis.evidenceObservationIds.joinToString()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        archetype?.let { found ->
                            Text(found.labelDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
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
