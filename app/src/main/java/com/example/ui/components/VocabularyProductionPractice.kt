package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.C1VocabCard
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.vocabulary.VocabularyMasteryStage
import com.example.ui.theme.LocalVibePalette

/** Instinct, 2026-11-23. Independent evidence is separate from reveal/self-rating. */
@Composable
fun VocabularyProductionPractice(
    card: C1VocabCard,
    stage: VocabularyMasteryStage,
    onAssess: (C1VocabCard, String, String, (Result<AdaptiveProductionAssessment>) -> Unit) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalVibePalette.current
    var contextIndex by rememberSaveable(card.id) { mutableIntStateOf(0) }
    val contexts = listOf(
        "Erkläre einem Kollegen eine begründete Entscheidung im Arbeitsalltag.",
        "Widersprich in einer öffentlichen Diskussion höflich einer verallgemeinerten Behauptung.",
        "Erkläre einem Freund eine unerwartete Änderung eines gemeinsamen Plans."
    )
    var response by rememberSaveable(card.id, contextIndex) { mutableStateOf("") }
    var loading by remember(card.id) { mutableStateOf(false) }
    var feedback by remember(card.id, contextIndex) { mutableStateOf<String?>(null) }
    var error by remember(card.id, contextIndex) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Eigenständig verwenden", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text("Belegter Stand: ${stage.labelDe}. Selbstbewertungen zählen nicht als unabhängiger Verwendungsnachweis.", color = palette.textSecondary)
        Text("Ausdruck: ${card.expression}", color = palette.textPrimary)
        Text(contexts[contextIndex], color = palette.textPrimary)
        Text("Formuliere zwei eigene Sätze. Keine Musterlösung wird angezeigt. KI-Bewertung benötigt eine eingerichtete Verbindung; ohne sie bleibt dein Text hier erhalten.", color = palette.textSecondary)
        OutlinedTextField(response, { response = it; feedback = null; error = null }, label = { Text("Deine eigene Formulierung") }, modifier = Modifier.fillMaxWidth(), minLines = 3, enabled = !loading)
        Button(onClick = {
            loading = true
            error = null
            onAssess(card, "vocab-context-$contextIndex", response) { result ->
                loading = false
                result.fold(onSuccess = { feedback = it.feedbackDe + "\n" + it.nextStepDe }, onFailure = { error = it.localizedMessage ?: "Bewertung fehlgeschlagen. Dein Text bleibt erhalten." })
            }
        }, enabled = !loading && response.trim().split(Regex("\\s+")).size >= 8 && feedback == null) {
            Text(if (loading) "Wird bewertet …" else "Eigenständige Verwendung bewerten")
        }
        feedback?.let { Text("KI-Bewertung\n$it", color = palette.textPrimary) }
        error?.let { Text(it, color = palette.warningRed) }
        TextButton(onClick = { contextIndex = (contextIndex + 1) % contexts.size }, enabled = !loading) { Text("Anderer Transferkontext") }
        TextButton(onClick = onClose, enabled = !loading) { Text("Zurück zur Wortkarte") }
    }
}
