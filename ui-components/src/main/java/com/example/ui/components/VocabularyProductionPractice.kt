package com.example.ui.components

import com.example.domain.model.userFacingGerman
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.domain.model.C1VocabCard
import com.example.domain.model.AdaptiveProductionAssessment
import com.example.domain.vocabulary.VocabularyMasteryStage
import com.example.ui.theme.LocalVibePalette
import com.example.data.settings.DraftPrefs
import com.example.data.settings.draftsDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Instinct, 2026-11-23. Independent evidence is separate from reveal/self-rating. */
@Composable
fun VocabularyProductionPractice(
    card: C1VocabCard,
    stage: VocabularyMasteryStage,
    onAssess: (C1VocabCard, String, String, (Result<AdaptiveProductionAssessment>) -> Unit) -> Unit,
    onClose: () -> Unit,
    independentRecall: Boolean = false
) {
    val palette = LocalVibePalette.current
    var contextIndex by rememberSaveable(card.id) { mutableIntStateOf(0) }
    val contexts = listOf(
        "Erkläre einem Kollegen eine begründete Entscheidung im Arbeitsalltag.",
        "Widersprich in einer öffentlichen Diskussion höflich einer verallgemeinerten Behauptung.",
        "Erkläre einem Freund eine unerwartete Änderung eines gemeinsamen Plans."
    )
    var recallMode by rememberSaveable(card.id) { mutableStateOf(independentRecall) }
    var targetRevealed by rememberSaveable(card.id) { mutableStateOf(!independentRecall) }
    val appContext = LocalContext.current.applicationContext
    val draftsDataStore = appContext.draftsDataStore
    val scope = rememberCoroutineScope()
    val draftKey = remember(card.id, contextIndex, recallMode) { card.id + ":" + if (recallMode) "recall" else "context-$contextIndex" }
    var response by remember(draftKey) { mutableStateOf(if (independentRecall && !targetRevealed) "" else "") }
    var responseEdited by remember(draftKey) { mutableStateOf(false) }
    var saveError by remember(draftKey) { mutableStateOf(false) }
    LaunchedEffect(draftKey) {
        saveError = false
        val savedDraft = try {
            DraftPrefs.readDraft(draftsDataStore, draftKey)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            saveError = true
            ""
        }
        // Never let a slow disk read replace text entered after this key loaded.
        if (!responseEdited) response = savedDraft
    }
    LaunchedEffect(card.id, recallMode, targetRevealed) {
        if (!recallMode || targetRevealed) {
            try {
                DraftPrefs.writeSeen(draftsDataStore, card.id, System.currentTimeMillis())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                saveError = true
            }
        }
    }
    var loading by remember(card.id) { mutableStateOf(false) }
    var feedback by remember(draftKey) { mutableStateOf<String?>(null) }
    var error by remember(draftKey) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Eigenständig verwenden", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text("Belegter Stand: ${stage.labelDe}. Selbstbewertungen zählen nicht als unabhängiger Verwendungsnachweis.", color = palette.textSecondary)
        if (!independentRecall || targetRevealed) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !recallMode, onClick = { if (!loading) recallMode = false }, label = { Text("Verwenden") })
            FilterChip(selected = recallMode, onClick = { if (!loading) recallMode = true }, label = { Text("Ohne Vorlage abrufen") })
        }
        if (recallMode) {
            Text("Bedeutung: ${card.meaningEn.ifBlank { card.visualHint }}", color = palette.textPrimary)
            Text(if (independentRecall && !targetRevealed) "Verzögerter Abruf: seit 48+ Stunden nicht gezeigt. Antworte ohne Vorlage." else "Die Wortkarte war zuvor sichtbar. Dieser gestützte Abruf ist noch kein unabhängiger Gedächtnisnachweis.", color = palette.textSecondary)
            if (independentRecall && !targetRevealed) com.example.ui.ds.DsButton(text = "Ausdruck zeigen · nur Übung", onClick = { targetRevealed = true; recallMode = false }, tone = com.example.ui.ds.DsButtonTone.Text, enabled = !loading)
        } else {
            Text("Ausdruck: ${card.expression}", color = palette.textPrimary)
            Text(contexts[contextIndex], color = palette.textPrimary)
        }
        Text(if (recallMode) "Schreibe den Ausdruck aus dem Gedächtnis. KI-Bewertung braucht eine Verbindung." else "Formuliere zwei eigene Sätze. Ohne Verbindung bleibt dein Text gespeichert.", color = palette.textSecondary)
        OutlinedTextField(response, {
            responseEdited = true
            response = it.take(5000)
            val draft = response
            scope.launch {
                try {
                    DraftPrefs.writeDraft(draftsDataStore, draftKey, draft)
                    saveError = false
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    saveError = true
                }
            }
            feedback = null
            error = null
        }, label = { Text("Deine eigene Formulierung") }, modifier = Modifier.fillMaxWidth(), minLines = 3, enabled = !loading)
        com.example.ui.ds.DsButton(
            text = if (loading) "Wird bewertet …" else if (recallMode) "Abruf bewerten" else "Eigenständige Verwendung bewerten",
            onClick = {
            loading = true
            error = null
            onAssess(card, if (recallMode && independentRecall && !targetRevealed) "vocab-delayed-recall" else if (recallMode) "vocab-recall" else "vocab-context-$contextIndex", response) { result ->
                loading = false
                result.fold(onSuccess = { feedback = it.feedbackDe + "\n" + it.nextStepDe }, onFailure = { error = it.userFacingGerman("Das hat gerade nicht geklappt. Versuch es gleich nochmal.") })
            }
            },
            tone = com.example.ui.ds.DsButtonTone.Primary,
            enabled = !loading && (if (recallMode) response.isNotBlank() else response.trim().split(Regex("\\s+")).size >= 8) && feedback == null
        )
        if (saveError) Text("Dein Text ist noch nicht gespeichert. Kopiere ihn, bevor du schließt.", color = palette.warningRed)
        feedback?.let { Text("KI-Bewertung\n$it", color = palette.textPrimary) }
        error?.let { Text(it, color = palette.warningRed) }
        if (!recallMode) com.example.ui.ds.DsButton(text = "Anderer Transferkontext", onClick = { contextIndex = (contextIndex + 1) % contexts.size }, tone = com.example.ui.ds.DsButtonTone.Text, enabled = !loading)
        com.example.ui.ds.DsButton(text = "Zurück zur Wortkarte", onClick = onClose, tone = com.example.ui.ds.DsButtonTone.Text, enabled = !loading)
    }
}
