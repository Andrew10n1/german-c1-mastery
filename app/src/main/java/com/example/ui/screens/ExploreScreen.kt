package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.resource.GermanLearningResource
import com.example.ui.ExploreUiState
import com.example.ui.theme.LocalVibePalette

@Composable
fun ExploreScreen(
    state: ExploreUiState,
    interestTopics: Set<String>,
    onRefresh: () -> Unit,
    onToggleSave: (GermanLearningResource) -> Unit,
    isSaved: (GermanLearningResource) -> Boolean,
    onGenerateExercise: (GermanLearningResource) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Deutsch-Quellen")
        Button(onClick = onRefresh) { Text("Aktualisieren") }
        if (state.isLoading) {
            CircularProgressIndicator()
        }
        state.report?.resources.orEmpty().forEach { resource ->
            Surface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(resource.title)
                    Text(resource.summaryDe)
                    Button(onClick = { onGenerateExercise(resource) }) { Text("Übung erzeugen") }
                    Button(onClick = { onToggleSave(resource) }) {
                        Text(if (isSaved(resource)) "Gespeichert" else "Speichern")
                    }
                }
            }
        }
        state.error?.let { Text(it, color = palette.warningRed) }
    }
}
