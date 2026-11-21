package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.LearningObservationEntity
import com.example.domain.engine.MasterControlState

@Composable
fun CoachHomeScreen(
    openSubScreen: (String) -> Unit = {},
    controlState: MasterControlState,
    learningObservations: List<LearningObservationEntity>,
    onStartSession: (Int) -> Unit,
    onOpenProfile: () -> Unit = {},
    isAdaptiveTaskPreparing: Boolean = false,
    adaptiveTaskPreparationError: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(controlState.directive.headline)
        Text(controlState.directive.rationale)
        adaptiveTaskPreparationError?.let { Text(it) }
        if (isAdaptiveTaskPreparing) Text("Adaptive Aufgabe wird vorbereitet...")
        Surface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("C1-Index: ${controlState.overallC1Index.toInt()}")
                Text("Niveau: ${controlState.cefrLevel}")
                Text("Heute: ${controlState.minutesToday}/${controlState.dailyGoalMinutes} Minuten")
            }
        }
        Button(onClick = { onStartSession(controlState.dailyGoalMinutes) }, modifier = Modifier.fillMaxWidth()) {
            Text("Sitzung starten")
        }
        Button(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) { Text("Profil") }
    }
}
