package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.domain.model.C1QuizItem
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle
import com.example.ui.ds.DsSpace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Restore persisted first choices before presenting any options. Only the reviewed answer can unlock continue. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReviewedRepairProbeCard(
    items: List<C1QuizItem>,
    loadChoice: suspend (C1QuizItem) -> Int?,
    onChoice: suspend (C1QuizItem, Int, Long, Boolean) -> Int?,
    onDone: () -> Unit
) {
    if (items.isEmpty()) return
    val keys = items.map { it.id to it.repairReview?.revision }
    var cursor by remember(keys) { mutableIntStateOf(0) }
    var reload by remember(keys) { mutableIntStateOf(0) }
    var loaded by remember(keys) { mutableStateOf(false) }
    var saving by remember(keys) { mutableStateOf(false) }
    var error by remember(keys) { mutableStateOf(false) }
    val answers = remember(keys) { mutableStateMapOf<Int, Int>() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(keys, reload) {
        try {
            items.forEachIndexed { index, item -> loadChoice(item)?.let { answers[index] = it } }
            val nextUnanswered = items.indices.firstOrNull { it !in answers }
            // A saved rationale is not skipped on reopen, even when further questions remain.
            cursor = (nextUnanswered?.minus(1) ?: items.lastIndex).coerceAtLeast(0)
            loaded = true
            error = false
        } catch (ex: CancellationException) {
            throw ex
        } catch (_: Exception) {
            error = true
        }
    }
    Column(Modifier.fillMaxWidth().padding(DsSpace.lg).testTag("reviewed_repair_card"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
        if (!loaded) {
            if (error) AppButton("Gespeicherte Antwort erneut laden", { reload++ }, tag = "reviewed_repair_reload")
            else Text("Antwort wird geladen …")
        } else {
            val item = items[cursor]
            val answered = answers[cursor]
            val shownAt = remember(item.id) { SystemClock.elapsedRealtime() }
            val rationale = remember(item.id) { BringIntoViewRequester() }
            Text(item.repairReview?.operation?.titleDe.orEmpty(), style = MaterialTheme.typography.titleMedium)
            if (item.contextSnippet.isNotBlank()) Text(item.contextSnippet, style = MaterialTheme.typography.bodyMedium)
            Text(item.promptDe, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.testTag("reviewed_repair_prompt"))
            item.options.forEachIndexed { index, option ->
                val name = if (answered == index) "Gewählt: $option" else option
                AppButton(name, {
                    if (!saving && answered == null) {
                        saving = true
                        error = false
                        scope.launch {
                            try {
                                val saved = onChoice(item, index, SystemClock.elapsedRealtime() - shownAt, cursor == items.lastIndex)
                                if (saved == null) error = true else answers[cursor] = saved
                            } catch (ex: CancellationException) {
                                throw ex
                            } catch (_: Exception) {
                                error = true
                            } finally {
                                saving = false
                            }
                        }
                    }
                }, style = AppButtonStyle.Secondary, enabled = !saving && answered == null, tag = "reviewed_repair_option_$index")
            }
            if (error) Text("Die Antwort konnte nicht gespeichert werden. Versuch es noch einmal.",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("reviewed_repair_save_error"))
            if (answered != null) {
                LaunchedEffect(item.id, answered) {
                    withFrameNanos { }
                    rationale.bringIntoView()
                }
                Column(Modifier.bringIntoViewRequester(rationale).testTag("reviewed_repair_feedback"),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                    Text("Passende Antwort: ${item.options[item.correctIndex]}", style = MaterialTheme.typography.titleSmall)
                    Text(item.explanationDe, style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    AppButton("Weiter", { if (cursor == items.lastIndex) onDone() else cursor++ }, tag = "reviewed_repair_continue")
                }
            }
        }
    }
}
