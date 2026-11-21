package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingPromptSpec

@Composable
fun WritingPracticeScreen(
    prompt: WritingPromptSpec,
    onDiagnose: (String) -> WritingDiagnosticResult,
    onComplete: (WritingDiagnosticResult) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(prompt.id) { mutableStateOf("") }
    var result by remember(prompt.id) { mutableStateOf<WritingDiagnosticResult?>(null) }
    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(prompt.topic)
        Text(prompt.promptDe)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().height(260.dp),
            label = { Text("Text") }
        )
        Button(onClick = {
            result = onDiagnose(text)
        }) { Text("Diagnose starten") }
        result?.let { diagnosis ->
            Surface(shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bewertung: ${diagnosis.c1Score}/100")
                    Text(diagnosis.diagnosticFeedback)
                    Button(onClick = { onComplete(diagnosis) }) { Text("Abschließen") }
                }
            }
        }
    }
}
