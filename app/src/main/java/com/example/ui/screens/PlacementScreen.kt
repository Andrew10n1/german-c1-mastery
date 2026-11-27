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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))
            Text("Dein C1-Grammatikprofil", style = MaterialTheme.typography.headlineSmall)
            Text(
                "${r.overallGrammarMastery.toInt()} / 100",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Orientierungsindex der sechs geprüften Grammatikbereiche. Keine GER-Gesamteinstufung.",
                style = MaterialTheme.typography.bodyMedium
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
        Text(item.promptDe, style = MaterialTheme.typography.titleMedium)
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
