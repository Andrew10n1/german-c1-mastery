package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.domain.model.ClauseSnapPuzzle
import com.example.domain.model.GrammarRole
import com.example.domain.model.MentalDiagramArchetype
import com.example.domain.model.SentenceRoleSpan
import com.example.domain.model.SentenceSurgeryItem
import com.example.domain.model.UnitVisualDeck
import com.example.domain.model.UnitVisualMotionSpec
import com.example.domain.model.VisualDiagramType
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette

/**
 * Reusable Role 1: ConceptVisual
 * Shared concept diagram entry point supporting both unit mental-model relationship maps
 * ([ImprintMentalModelCanvas]) and slide grammar infographics ([VisualConceptInfographic]).
 */
@Composable
fun ConceptVisual(
    diagramType: MentalDiagramArchetype,
    modelTitle: String,
    visualHook: String,
    nodes: List<String>,
    highlightIndex: Int,
    motionSpec: UnitVisualMotionSpec,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ImprintMentalModelCanvas(
        diagramType = diagramType,
        modelTitle = modelTitle,
        visualHook = visualHook,
        nodes = nodes,
        highlightIndex = highlightIndex,
        motionSpec = motionSpec,
        accent = accent,
        modifier = modifier
    )
}

@Composable
fun ConceptVisual(
    diagramType: VisualDiagramType,
    formulaBefore: String,
    formulaAfter: String,
    highlightRule: String,
    modifier: Modifier = Modifier
) {
    VisualConceptInfographic(
        diagramType = diagramType,
        formulaBefore = formulaBefore,
        formulaAfter = formulaAfter,
        highlightRule = highlightRule,
        modifier = modifier
    )
}

/**
 * Reusable Role 2: SentenceBuilder
 * Interactive clause/sentence assembly component shared across session puzzle beats
 * and unit review flows.
 */
@Composable
fun SentenceBuilder(
    puzzle: ClauseSnapPuzzle,
    onSolved: () -> Unit,
    modifier: Modifier = Modifier,
    onFirstWrongCheck: ((submittedOrder: List<String>) -> Unit)? = null
) {
    InteractiveClauseSnapCard(
        puzzle = puzzle,
        onSolved = onSolved,
        modifier = modifier,
        onFirstWrongCheck = onFirstWrongCheck
    )
}

/**
 * Reusable Role 3: SentenceTransformation
 * Interactive before/after sentence surgery component showing diagnostic breakdown,
 * step-by-step transformations, and role-colored spans.
 */
@Composable
fun SentenceTransformation(
    surgery: SentenceSurgeryItem,
    modifier: Modifier = Modifier
) {
    SentenceSurgeryVisualCard(
        surgery = surgery,
        modifier = modifier
    )
}

/**
 * Reusable Role 4: GrammarHighlight
 * Inline grammar/phrase highlight text and role-color legend shared across sentence surgery,
 * lesson example stages, and role-annotated previews.
 */
@Composable
fun GrammarHighlight(
    text: String,
    spans: List<SentenceRoleSpan>,
    emphasis: Set<String>? = null,
    quoted: Boolean = true,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = LocalVibePalette.current.textPrimary,
    modifier: Modifier = Modifier
) {
    val annotated = remember(text, spans, emphasis, quoted) {
        roleHighlightedSentence(text, spans, emphasis, quoted)
    }
    Text(text = annotated, style = style, color = color, modifier = modifier)
}

@Composable
fun GrammarHighlight(
    text: String,
    highlightPhrase: String,
    accent: Color = LocalVibePalette.current.primaryAccent,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = LocalVibePalette.current.textPrimary,
    modifier: Modifier = Modifier
) {
    val annotated = remember(text, highlightPhrase, accent) {
        buildAnnotatedString {
            val at = if (highlightPhrase.isBlank()) -1 else text.indexOf(highlightPhrase, ignoreCase = true)
            if (at < 0) {
                append(text)
            } else {
                append(text.substring(0, at))
                withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) {
                    append(text.substring(at, at + highlightPhrase.length))
                }
                append(text.substring(at + highlightPhrase.length))
            }
        }
    }
    Text(text = annotated, style = style, color = color, modifier = modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrammarRoleLegend(
    roles: List<GrammarRole>,
    modifier: Modifier = Modifier
) {
    if (roles.isEmpty()) return
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        roles.distinct().forEach { role ->
            val roleColor = grammarRoleColor(role)
            Surface(
                shape = DsShape.pill,
                color = roleColor.copy(alpha = 0.14f),
                border = null
            ) {
                Text(
                    text = role.labelDe,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = roleColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Reusable Role 5: InteractiveExercise
 * Shared multiple-choice exercise renderer used across lesson decks, unit recall exercises,
 * reading comprehension retrieval checks, and media comprehension quizzes.
 */
@Composable
fun InteractiveExercise(
    prompt: String,
    options: List<String>,
    correctIndex: Int,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    kickerColor: Color = LocalVibePalette.current.textSecondary,
    subtitle: String? = null,
    explanation: String? = null,
    lockAfterSelection: Boolean = false,
    showOutcomeIcons: Boolean = false,
    showLetterPrefixes: Boolean = false,
    correctMessagePrefix: String = "Richtig · ",
    wrongMessagePrefix: String = "Noch prüfen · ",
    optionTestTagPrefix: String? = null,
    onRetry: (() -> Unit)? = null,
    footer: @Composable (ColumnScope.() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val answered = selectedIndex != null

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!kicker.isNullOrBlank()) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = kickerColor
            )
        }
        Text(
            text = prompt,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        options.forEachIndexed { index, option ->
            val picked = selectedIndex == index
            val isCorrect = index == correctIndex
            // Immersive pass (4 Dec 2026, worker 1): no outlines. State shows through a flat fill only.
            val bgColor = when {
                answered && isCorrect -> Color(0xFF22C58B).copy(alpha = 0.34f)
                picked && !isCorrect -> Color(0xFFE5446D).copy(alpha = 0.34f)
                else -> Color.White.copy(alpha = 0.10f)
            }
            val itemModifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp))
                .clickable(enabled = !lockAfterSelection || !answered, role = Role.Button) { onSelect(index) }
                .let { base ->
                    if (optionTestTagPrefix != null) base.testTag("${optionTestTagPrefix}$index") else base
                }

            Surface(
                shape = RoundedCornerShape(palette.visualStyle.chipRadiusDp.dp),
                color = bgColor,
                border = null,
                modifier = itemModifier
            ) {
                if (showLetterPrefixes) {
                    val status = if (!answered) "" else when {
                        isCorrect -> " · RICHTIGE ANTWORT"
                        picked -> " · DEINE ANTWORT"
                        else -> ""
                    }
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${('A'.code + index).toChar()}$status",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(option, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                        }
                        if (answered && (isCorrect || picked)) {
                            androidx.compose.material3.Icon(
                                if (isCorrect) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = if (isCorrect) "Richtig" else "Nicht richtig",
                                tint = palette.textPrimary,
                                modifier = Modifier.padding(start = 10.dp).size(22.dp)
                            )
                        }
                    }
                } else {
                    val displayOption = when {
                        showOutcomeIcons && answered && isCorrect -> "✓ $option"
                        showOutcomeIcons && answered && picked -> "✗ $option"
                        else -> option
                    }
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(displayOption, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                        // State is never colour alone: icon plus a short word on the answered rows.
                        if (answered && (isCorrect || picked)) {
                            androidx.compose.material3.Icon(
                                if (isCorrect) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.padding(start = 10.dp).size(18.dp)
                            )
                            Text(
                                if (isCorrect) "Richtig" else "Nicht richtig",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        if (answered && !explanation.isNullOrBlank()) {
            val isCorrect = selectedIndex == correctIndex
            Text(
                text = if (isCorrect) "$correctMessagePrefix$explanation" else "$wrongMessagePrefix$explanation",
                style = MaterialTheme.typography.bodySmall,
                color = if (isCorrect) palette.tertiaryAccent else palette.warningRed
            )
        }
        if (answered && selectedIndex != correctIndex && onRetry != null) {
            com.example.ui.ds.AppButton(
                "Noch einmal versuchen", onRetry, Modifier.heightIn(min = 48.dp),
                com.example.ui.ds.AppButtonStyle.Secondary, fullWidth = false
            )
        }
        if (footer != null) {
            footer()
        }
    }
}

/**
 * Reusable Role 6: ReadingContext
 * Shared reading context surface combining passage header metadata, inline highlighted
 * [TappableGermanText] word lookup targets, and optional curated/supplementary footer content.
 * Used in both the unit reading beat and the magazine [ArticleReaderOverlay].
 */
@Composable
fun ReadingContext(
    title: String,
    bodyParagraphs: List<String>,
    onWordTapped: (word: String, sentence: String) -> Unit,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    kickerColor: Color = LocalVibePalette.current.primaryAccent,
    sourceLine: String? = null,
    highlightedWords: List<String> = emptyList(),
    textTestTag: String? = null,
    bodyStyle: TextStyle = DsReadingBody,
    titleStyle: TextStyle = DsArticleTitle,
    wrapInStageSurface: Boolean = true,
    /** False when the headline already sits on the article's photo stage. */
    showTitle: Boolean = true,
    headerExtra: @Composable (ColumnScope.() -> Unit)? = null,
    footerExtra: @Composable (ColumnScope.() -> Unit)? = null
) {
    val palette = LocalVibePalette.current
    val content: @Composable ColumnScope.() -> Unit = {
        if (!kicker.isNullOrBlank()) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = kickerColor
            )
        }
        if (showTitle) {
            Text(text = title, style = titleStyle, color = if (wrapInStageSurface) palette.imprintStageText else palette.textPrimary)
        }
        if (!sourceLine.isNullOrBlank()) {
            Text(text = sourceLine, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        }
        if (headerExtra != null) headerExtra()
        bodyParagraphs.forEachIndexed { idx, paragraph ->
            val textMod = if (idx == 0 && textTestTag != null) Modifier.testTag(textTestTag) else Modifier
            TappableGermanText(
                text = paragraph,
                onWordTapped = onWordTapped,
                style = bodyStyle,
                color = palette.textPrimary,
                highlightedWords = highlightedWords,
                modifier = textMod
            )
        }
        if (footerExtra != null) footerExtra()
    }

    if (wrapInStageSurface) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(palette.visualStyle.stageRadiusDp.dp),
            color = palette.imprintStageBg,
            border = null
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/**
 * Reusable Role 7: LessonSummaryVisual
 * Shared end-of-unit / post-recall visual synthesis component combining the unit's
 * mental-model summary diagram ([ConceptVisual]), structured key takeaways, and an
 * optional on-demand [SentenceTransformation] surgery comparison.
 */
@Composable
fun LessonSummaryVisual(
    deck: UnitVisualDeck,
    accent: Color,
    modifier: Modifier = Modifier,
    kicker: String = "MUSTERLÖSUNG ZUM ABGLEICH",
    visualTestTag: String? = null
) {
    val palette = LocalVibePalette.current
    var showSurgeryComparison by rememberSaveable(deck.unitId) { mutableStateOf(false) }
    val summaryNodes = remember(deck) {
        deck.summaryNodes.ifEmpty { deck.steps.lastOrNull()?.nodes.orEmpty() }
    }
    val recallPoints = remember(deck) {
        deck.recallPoints.ifEmpty { deck.steps.map { it.title } }
    }
    val hasSurgery = deck.surgery.before.isNotBlank() && deck.surgery.after.isNotBlank()

    // Lane J (3 Dec 2026 Berlin, Instinct): flat summary, no card around the diagram; neutral kicker;
    // the model title is shown once, inside the diagram.
    run {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            if (summaryNodes.isNotEmpty()) {
                val boxMod = if (visualTestTag != null) Modifier.testTag(visualTestTag) else Modifier
                Box(modifier = boxMod) {
                    ConceptVisual(
                        diagramType = deck.diagramType,
                        modelTitle = deck.modelTitle,
                        visualHook = deck.visualHook,
                        nodes = summaryNodes,
                        highlightIndex = -1,
                        motionSpec = deck.motionSpec,
                        accent = accent
                    )
                }
            }
            // Lane J (3 Dec 2026 Berlin, Instinct): bullets dropped, the numbered nodes already say it.
            if (hasSurgery) {
                com.example.ui.ds.DsGhostAction(
                    text = if (showSurgeryComparison) "Satz-Chirurgie ausblenden" else "Satz-Chirurgie zum Abgleich",
                    testTag = "summary_toggle_surgery",
                    onClick = { showSurgeryComparison = !showSurgeryComparison }
                )
                if (showSurgeryComparison) {
                    SentenceTransformation(surgery = deck.surgery)
                }
            }
        }
    }
}
