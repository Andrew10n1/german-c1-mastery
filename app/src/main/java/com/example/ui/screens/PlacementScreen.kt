package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PlacementEngine
import com.example.ui.MainViewModel
import com.example.ui.ds.DsSpace
import com.example.ui.theme.SpectralReadingFamily

/**
 * Pre-course placement (master-spec §1). Short adaptive-feeling quiz over the six C1
 * pillars; the result seeds real starting mastery and sets diagnosticCalibrated, so
 * the session composer adapts from a measurement instead of fixed priors.
 */
@Composable
fun PlacementScreen(
    viewModel: MainViewModel,
    onFinished: () -> Unit
) {
    val items by viewModel.placementItems.collectAsState()
    val result by viewModel.placementResult.collectAsState()

    val r = result
    if (r != null) {
        // §3.5 (29 Nov 2026, W6a): the result is a STARTING POINT for Heute's
        // dynamic composition, not a trophy screen. No centred display number:
        // the headline says what the result IS FOR, the index is a quiet line,
        // and the per-pillar rows are the detail Heute composes from.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Dein Startpunkt für Heute",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpectralReadingFamily)
            )
            Text(
                "Heute stellt sich nach diesen sechs Bereichen zusammen — was hier schwach ist, steht morgen zuerst auf deiner Route. Die Einstufung ist ein Ausgangspunkt, keine Note.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Orientierungsindex: ${r.overallGrammarMastery.toInt()} / 100 · Keine GER-Gesamteinstufung.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!r.calibrated) {
                Text(
                    "Das Profil ist vorläufig. Jeder der sechs Grammatikbereiche braucht mindestens zwei beantwortete Aufgaben. Hören, Lesen, Sprechen und Schreiben werden dadurch nicht eingestuft.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            r.placedPillars.forEach { p ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(p.pillar.name.lowercase().replaceFirstChar { it.uppercase() })
                    Text("${p.masteryScore.toInt()} / 100")
                }
            }
            Button(onClick = onFinished, modifier = Modifier.fillMaxWidth()) {
                Text("Lernen beginnen")
            }
        }
        return
    }

    var index by remember { mutableStateOf(0) }
    val answers = remember { mutableStateListOf<PlacementEngine.PlacementAnswer>() }

    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(DsSpace.xxl), contentAlignment = Alignment.Center) {
            com.example.ui.ds.DsSkeletonLines(Modifier.fillMaxWidth(0.7f), lineCount = 4)
        }
        return
    }

    val item = items[index]
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LinearProgressIndicator(
            progress = { (index + 1f) / items.size },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Einstufung · Aufgabe ${index + 1} von ${items.size}",
            style = MaterialTheme.typography.labelMedium
        )
        // §3.5 (29 Nov 2026, W6a): one question, one focus — the German
        // question is the centrepiece (Spectral, large); the pillar is a
        // quiet kicker above it, not a badge beside it.
        Text(
            item.pillar.name.lowercase().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            item.promptDe,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpectralReadingFamily)
        )
        item.options.forEachIndexed { i, option ->
            OutlinedButton(
                onClick = {
                    answers += PlacementEngine.PlacementAnswer(
                        itemId = item.id,
                        pillar = item.pillar,
                        difficultyTier = item.difficultyTier,
                        correct = i == item.correctIndex
                    )
                    if (index + 1 < items.size) index++ else viewModel.submitPlacement(answers.toList())
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(option) }
        }
        Text(
            "Diese Kurzeinstufung prüft sechs deutsche C1-Grammatikbereiche im Multiple-Choice-Format. Sie misst keine produktive Grammatik und bewertet Hören, Lesen, Sprechen oder Schreiben nicht.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
