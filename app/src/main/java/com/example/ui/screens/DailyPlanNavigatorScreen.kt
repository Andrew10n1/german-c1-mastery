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
import com.example.domain.engine.MasterControlState

@Composable
fun DailyPlanNavigatorScreen(
    controlState: MasterControlState,
    onStartSession: () -> Unit,
    onBackToCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tagesplan")
        Text(controlState.directive.headline)
        controlState.dailySessionQueue.forEachIndexed { index, beat ->
            Surface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${index + 1}. ${beat.title}")
                    Text(beat.controllerReason)
                }
            }
        }
        Button(onClick = onStartSession, modifier = Modifier.fillMaxWidth()) { Text("Sitzung starten") }
        Button(onClick = onBackToCoach, modifier = Modifier.fillMaxWidth()) { Text("Zurück") }
    }
}
