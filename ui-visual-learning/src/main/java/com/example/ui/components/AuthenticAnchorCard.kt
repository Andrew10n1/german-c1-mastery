package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.AuthenticReadingLoader
import com.example.domain.model.AuthenticAnchorAvailability
import com.example.domain.model.AuthenticReadingAnchor
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsGlowButton
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalVibePalette

/**
 * Authentic-content-first curriculum (owner directive, 1 Dec 2026).
 *
 * The unit's verified authentic source leads the reading experience; the
 * AI-generated unit text is demoted to explicitly labeled support
 * ("KI-Lerntext"). Provenance, availability and fallback are always visible —
 * no source is ever implied to be publisher content when it is not.
 */

/** Visible label stamped on every AI-generated learning text. */
const val AI_LERNTEXT_LABEL = "KI-LERNTEXT · ÜBUNGSFASSUNG · KEIN VERLAGSTEXT"

@Composable
fun AuthenticAnchorCard(
    anchor: AuthenticReadingAnchor,
    accent: Color,
    onOpenOriginal: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFallback: (() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val source = anchor.primary
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxWidth().testTag("authentic_anchor_card")) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            Text(
                text = "AUTHENTISCHE QUELLE · ${anchor.anchorType.uppercase()} · ${source.publisher.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            Text(
                text = source.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                modifier = Modifier.testTag("authentic_anchor_title")
            )
            val metaLine = buildString {
                append(source.publisher)
                source.publishedAt?.let { append(" · $it") }
                if (source.wordCount > 0) append(" · ≈${source.wordCount} Wörter")
            }
            Text(metaLine, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            if (anchor.summaryDe.isNotBlank()) {
                Text(
                    anchor.summaryDe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
            when (anchor.availability) {
                AuthenticAnchorAvailability.VERIFIED, AuthenticAnchorAvailability.PARTIAL ->
                    DsGlowButton(
                        text = "Im Original lesen",
                        onClick = onOpenOriginal,
                        modifier = Modifier.testTag("authentic_anchor_open")
                    )
                AuthenticAnchorAvailability.PAYWALLED ->
                    DsGhostAction(
                        text = "Original beim Anbieter öffnen",
                        testTag = "authentic_anchor_open_external",
                        onClick = onOpenOriginal
                    )
                AuthenticAnchorAvailability.UNRESOLVED ->
                    Text(
                        "Die authentische Quelle für diese Einheit wird noch kuratiert. Der Text unten ist ein KI-Lerntext und keine Verlagslektüre.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("authentic_anchor_unresolved")
                    )
            }
            Text(
                text = AuthenticReadingLoader.toLearningResource(anchor).accessNoteDe,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.testTag("authentic_anchor_access_note")
            )
            // 3 Dec 2026, Instinct (lane A): passage first. The summary and the open button lead;
            // the goals are collapsed behind one toggle, the access note sits below the button.
            if (anchor.objectives.isNotEmpty()) {
                var goalsOpen by rememberSaveable(anchor.unitId) { mutableStateOf(false) }
                Text(
                    text = if (goalsOpen) "LERNZIELE AUSBLENDEN" else "LERNZIELE ANZEIGEN (${anchor.objectives.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { goalsOpen = !goalsOpen }
                        .wrapContentHeight(Alignment.CenterVertically)
                        .testTag("authentic_anchor_objectives_label")
                )
                if (goalsOpen) {
                    anchor.objectives.forEachIndexed { index, objective ->
                        Text(
                            text = "— $objective",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            modifier = Modifier.testTag("authentic_anchor_objective_$index")
                        )
                    }
                }
            }
            anchor.fallback?.let {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Alternative Quelle: ${it.title} · ${it.publisher}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("authentic_anchor_fallback")
                    )
                    if (onOpenFallback != null) {
                        DsGhostAction(
                            text = "Alternative Quelle öffnen",
                            testTag = "authentic_anchor_open_fallback",
                            onClick = onOpenFallback
                        )
                    }
                }
            }
        }
    }
}

/**
 * Comprehension tasks written at research time and grounded in the extracted
 * source text. Renders only items that passed structural validation; results
 * flow back through the same reading-evidence callback as unit passages.
 */
@Composable
fun SourceComprehensionSection(
    anchor: AuthenticReadingAnchor,
    accent: Color,
    onFinished: (firstChoiceCorrect: Map<Int, Boolean>, total: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (anchor.comprehension.isEmpty()) return
    val palette = LocalVibePalette.current
    var taskIndex by rememberSaveable(anchor.unitId) { mutableIntStateOf(0) }
    var selected by rememberSaveable(anchor.unitId) { mutableStateOf<Int?>(null) }
    val firstChoice = remember(anchor.unitId) { mutableStateMapOf<Int, Boolean>() }
    val task = anchor.comprehension.getOrNull(taskIndex) ?: return
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxWidth().testTag("source_comprehension")) {
        InteractiveExercise(
            kicker = "ZUM ORIGINALTEXT · ${taskIndex + 1}/${anchor.comprehension.size} · ${task.type}",
            kickerColor = palette.textSecondary,
            prompt = task.question,
            options = task.options,
            correctIndex = task.correctIndex,
            selectedIndex = selected,
            explanation = task.explanationDe,
            lockAfterSelection = false,
            showLetterPrefixes = true,
            correctMessagePrefix = "Warum das stimmt · ",
            wrongMessagePrefix = "Nicht ganz · Richtig ist: „${task.options.getOrNull(task.correctIndex) ?: ""}“ · ",
            onSelect = { index ->
                if (taskIndex !in firstChoice) firstChoice[taskIndex] = (index == task.correctIndex)
                selected = index
            },
            footer = {
                if (selected != null) {
                    DsGlowButton(
                        text = if (taskIndex < anchor.comprehension.lastIndex) "Nächste Frage" else "Quellenaufgaben abschließen",
                        onClick = {
                            if (taskIndex < anchor.comprehension.lastIndex) {
                                taskIndex++
                                selected = null
                            } else {
                                onFinished(firstChoice.toMap(), anchor.comprehension.size)
                            }
                        },
                        modifier = Modifier.testTag("source_comprehension_next")
                    )
                }
            }
        )
    }
}

/**
 * Target C1 expressions from the source, each with its short verbatim context.
 * Tapping one runs the same lookup -> meaning sheet -> save flow as tapping a
 * word in the reader, so source vocabulary enters the real SRS with its
 * original context, source title and URL preserved.
 */
@Composable
fun SourceVocabularySection(
    anchor: AuthenticReadingAnchor,
    accent: Color,
    modifier: Modifier = Modifier,
    onTermTapped: (expression: String, contextSentence: String) -> Unit = { _, _ -> }
) {
    if (anchor.vocabulary.isEmpty()) return
    val palette = LocalVibePalette.current
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxWidth().testTag("source_vocabulary")) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DsSpace.md),
            verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
        ) {
            Text(
                "WORTSCHATZ AUS DEM ORIGINALTEXT · TIPPEN ZUM SPEICHERN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            anchor.vocabulary.forEachIndexed { index, item ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTermTapped(item.expression, item.contextSentenceDe) }
                        .testTag("source_vocab_$index")
                ) {
                    Text(
                        item.expression,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        "„${item.contextSentenceDe}“",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        item.meaningDe + if (item.registerDe.isNotBlank()) " · ${item.registerDe}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}
