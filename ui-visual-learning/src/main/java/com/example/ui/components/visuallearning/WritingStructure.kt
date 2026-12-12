package com.example.ui.components.visuallearning

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingFeedbackCategory
import com.example.domain.model.WritingOriginalValidity
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.WritingTransformation
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.LocalVibePalette

/**
 * Visual writing structure (MASTER-SPEC §17).
 *
 * - Argument-structure planner: introduction / argument / evidence /
 *   conclusion blocks, derived from the [WritingPromptSpec] (or an
 *   [AdaptiveProductionPrompt] for lesson REFINE beats) — never invented.
 * - Cohesion markers: rendered only when the caller supplies them; an empty
 *   list renders no strip rather than invented connectors.
 * - Register transformation compare: informal → formal pairs come from the
 *   evaluator's [WritingTransformation]s (original → upgraded), with the
 *   changed span highlighted. The model answer is never shown before the
 *   learner's own attempt — the compare renders only once a diagnostic
 *   result exists.
 * - Revision checklist tied to the production rubric dimensions
 *   (c1-assessment-rubric-v2): grammar, lexical range, coherence, task
 *   achievement, naturalness. Scores come from
 *   [WritingDiagnosticResult.dimensionScores] when present; otherwise the
 *   five dimensions render unscored ("noch nicht bewertet").
 *
 * All content comes from the caller's data classes. Generic German UI
 * labels and generic C1 sentence starters are the only fixed strings.
 */

/** The four blocks of a C1 Stellungnahme / argumentative text. */
enum class ArgumentBlockKind(val labelDe: String) {
    INTRODUCTION("Einleitung"),
    ARGUMENT("Argument"),
    EVIDENCE("Beleg"),
    CONCLUSION("Schluss")
}

data class ArgumentBlock(
    val kind: ArgumentBlockKind,
    val headingDe: String,
    val promptDe: String,
    val starterDe: String
)

data class CohesionMarker(
    val markerDe: String,
    val functionDe: String
)

/** One informal → formal change, from an evaluator transformation. */
data class RegisterChange(
    val informalDe: String,
    val formalDe: String,
    /** The span inside [formalDe] that changed; highlighted in the UI. */
    val changedSpanDe: String,
    val noteDe: String
)

/** One rubric dimension (c1-assessment-rubric-v2). Null score = not yet assessed. */
data class RubricDimension(
    val id: String,
    val labelDe: String,
    val scorePercent: Int?,
    val noteDe: String
)

data class WritingStructureData(
    val topicDe: String,
    val promptDe: String,
    val requiredRegisterDe: String,
    val minWords: Int,
    val targetCollocations: List<String>,
    val blocks: List<ArgumentBlock>,
    val cohesionMarkers: List<CohesionMarker>,
    val registerChanges: List<RegisterChange>,
    val dimensions: List<RubricDimension>
)

/** The five production rubric dimensions, in checklist order. */
fun rubricDimensionIds(): List<Pair<String, String>> = listOf(
    "grammar" to "Grammatik",
    "lexical_range" to "Lexikalische Vielfalt",
    "coherence" to "Kohärenz und Aufbau",
    "task_achievement" to "Aufgabenerfüllung",
    "naturalness" to "Natürlichkeit"
)

/**
 * Map an evaluator's dimension-score map onto the five rubric dimensions.
 * Keys are matched case-insensitively against German and English aliases;
 * a dimension with no matching key renders unscored instead of guessing.
 */
fun rubricDimensionsFromScores(dimensionScores: Map<String, Int>): List<RubricDimension> {
    val byLower = dimensionScores.entries.associate { (key, value) -> key.lowercase() to value }
    fun lookup(vararg aliases: String): Int? = aliases.firstNotNullOfOrNull { byLower[it] }
    return listOf(
        RubricDimension("grammar", "Grammatik", lookup("grammar", "grammatik"), "Korrektheit von Satzbau, Kasus und Modus."),
        RubricDimension("lexical_range", "Lexikalische Vielfalt", lookup("lexical range", "lexical_range", "lexikalik", "wortschatz", "lexical"), "Präzise, abwechslungsreiche C1-Wortwahl statt Wiederholung."),
        RubricDimension("coherence", "Kohärenz und Aufbau", lookup("coherence", "kohärenz", "kohäsion", "structure", "struktur"), "Logischer Aufbau, Verknüpfung und roter Faden."),
        RubricDimension("task_achievement", "Aufgabenerfüllung", lookup("task achievement", "task_achievement", "aufgabenerfüllung", "task"), "Alle Teilaufgaben beantwortet, Textsorte und Adressat getroffen."),
        RubricDimension("naturalness", "Natürlichkeit", lookup("naturalness", "natürlichkeit"), "Idiomatisch und natürlich — kein übersetztes Deutsch.")
    )
}

/** Evaluator transformations become register comparisons (original → upgraded). */
/**
 * The changed span inside [upgraded]: the middle part that differs from
 * [original], by longest common prefix/suffix (B-P1-5, 29 Nov 2026). The
 * old code set the span to the whole upgraded phrase, so the register
 * compare highlighted everything — i.e. nothing. Identical phrases have
 * no changed span (""), so no misleading highlight renders; a fully
 * rewritten phrase diffs to the whole upgraded text, as before.
 */
fun changedSpanBetween(original: String, upgraded: String): String {
    if (original == upgraded) return ""
    var prefix = 0
    while (prefix < original.length && prefix < upgraded.length &&
        original[prefix] == upgraded[prefix]
    ) prefix++
    var suffix = 0
    while (suffix < original.length - prefix && suffix < upgraded.length - prefix &&
        original[original.length - 1 - suffix] == upgraded[upgraded.length - 1 - suffix]
    ) suffix++
    return upgraded.substring(prefix, upgraded.length - suffix)
}

fun registerChangesFromTransformations(transformations: List<WritingTransformation>): List<RegisterChange> =
    transformations.filter { it.originalPhrase.isNotBlank() && it.upgradedPhrase.isNotBlank() }
        .map { transformation ->
            RegisterChange(
                informalDe = transformation.originalPhrase,
                formalDe = transformation.upgradedPhrase,
                changedSpanDe = changedSpanBetween(transformation.originalPhrase, transformation.upgradedPhrase),
                noteDe = listOf(transformation.ruleTag, transformation.explanation)
                    .filter { it.isNotBlank() }.joinToString(" — ")
            )
        }

/**
 * Split [text] around the first occurrence of [span]: (before, match, after).
 * Returns (text, "", "") when the span is blank or absent — never crashes
 * on evaluator output that does not contain the claimed span.
 */
fun splitAroundSpan(text: String, span: String): Triple<String, String, String> {
    if (span.isBlank()) return Triple(text, "", "")
    val index = text.indexOf(span)
    if (index < 0) return Triple(text, "", "")
    return Triple(text.substring(0, index), span, text.substring(index + span.length))
}

/** Revision progress as a 0..1 fraction; 0 when there is nothing to check. */
fun revisionProgress(checkedIds: Set<String>, total: Int): Float =
    if (total <= 0) 0f else (checkedIds.size.toFloat() / total).coerceIn(0f, 1f)

/** Argument blocks derived from a real writing prompt. */
fun writingStructureFromPrompt(prompt: WritingPromptSpec): WritingStructureData {
    val blocks = listOf(
        ArgumentBlock(
            kind = ArgumentBlockKind.INTRODUCTION,
            headingDe = "Einleitung — Thema und These",
            promptDe = prompt.promptDe,
            starterDe = "In diesem Text geht es um „${prompt.topic}“. Zunächst ist festzuhalten, dass …"
        ),
        ArgumentBlock(
            kind = ArgumentBlockKind.ARGUMENT,
            headingDe = "Argument — eigene Position",
            promptDe = "Formuliere deine These zu „${prompt.topic}“ und begründe sie in eigenen Worten.",
            starterDe = "Meiner Ansicht nach … / Zwar …, allerdings …"
        ),
        ArgumentBlock(
            kind = ArgumentBlockKind.EVIDENCE,
            headingDe = "Beleg — Beispiele und Kollokationen",
            promptDe = if (prompt.targetCollocations.isNotEmpty()) {
                "Stütze dein Argument mit einem konkreten Beispiel und diesen Ausdrücken: ${prompt.targetCollocations.joinToString(" · ")}."
            } else {
                "Stütze dein Argument mit einem konkreten Beispiel aus eigener Erfahrung."
            },
            starterDe = "Ein Beispiel dafür ist … / Das zeigt sich etwa daran, dass …"
        ),
        ArgumentBlock(
            kind = ArgumentBlockKind.CONCLUSION,
            headingDe = "Schluss — Fazit und Ausblick",
            promptDe = "Fasse deine Position zusammen, ohne neue Argumente einzuführen.",
            starterDe = "Zusammenfassend lässt sich sagen, dass …"
        )
    )
    return WritingStructureData(
        topicDe = prompt.topic,
        promptDe = prompt.promptDe,
        requiredRegisterDe = prompt.requiredRegister,
        minWords = prompt.minWords,
        targetCollocations = prompt.targetCollocations,
        blocks = blocks,
        cohesionMarkers = emptyList(),
        registerChanges = emptyList(),
        dimensions = rubricDimensionIds().map { (id, label) -> RubricDimension(id, label, null, "") }
    )
}

/** Argument blocks derived from a lesson production prompt (REFINE beats). */
fun writingStructureFromProductionPrompt(prompt: AdaptiveProductionPrompt): WritingStructureData {
    val blocks = listOf(
        ArgumentBlock(
            kind = ArgumentBlockKind.INTRODUCTION,
            headingDe = "Einleitung — Thema und These",
            promptDe = prompt.contextDe,
            starterDe = "In diesem Text geht es um das Thema der Aufgabe."
        ),
        ArgumentBlock(
            kind = ArgumentBlockKind.ARGUMENT,
            headingDe = "Argument — eigene Position",
            promptDe = prompt.instructionDe,
            starterDe = "Meiner Ansicht nach … / Zwar …, allerdings …"
        ),
        ArgumentBlock(
            kind = ArgumentBlockKind.EVIDENCE,
            headingDe = "Beleg — Beispiele",
            promptDe = prompt.targetObjectiveDe,
            starterDe = "Ein Beispiel dafür ist … / Das zeigt sich etwa daran, dass …"
        ),
        ArgumentBlock(
            kind = ArgumentBlockKind.CONCLUSION,
            headingDe = "Schluss — Fazit",
            promptDe = "Fasse deine Position zusammen, ohne neue Argumente einzuführen.",
            starterDe = "Zusammenfassend lässt sich sagen, dass …"
        )
    )
    return WritingStructureData(
        topicDe = prompt.titleDe,
        promptDe = prompt.instructionDe,
        requiredRegisterDe = "",
        minWords = 0,
        targetCollocations = emptyList(),
        blocks = blocks,
        cohesionMarkers = emptyList(),
        registerChanges = emptyList(),
        dimensions = rubricDimensionIds().map { (id, label) -> RubricDimension(id, label, null, "") }
    )
}

/** Build an annotated string with [span] highlighted in [accent]. */
fun highlightedText(text: String, span: String, accent: Color): AnnotatedString {
    val (before, match, after) = splitAroundSpan(text, span)
    return buildAnnotatedString {
        append(before)
        if (match.isNotEmpty()) {
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) { append(match) }
        }
        append(after)
    }
}

/**
 * The block's own title without the repeated kind label: the data headings
 * read "Einleitung — Thema und These", but the kind already shows as the
 * step chip, so the planner renders only "Thema und These". Headings with no
 * separator (or that would become empty) render unchanged.
 */
fun blockTitleDe(block: ArgumentBlock): String {
    val heading = block.headingDe.trim()
    val separator = " — "
    val idx = heading.indexOf(separator)
    if (idx < 0) return heading
    val head = heading.substring(0, idx)
    val rest = heading.substring(idx + separator.length).trim()
    return if (head.equals(block.kind.labelDe, ignoreCase = true) && rest.isNotEmpty()) {
        rest.replaceFirstChar { it.uppercaseChar() }
    } else heading
}

/**
 * Argument-structure planner: a vertical outline of numbered steps joined by
 * a thin spine. Each step has a kind chip (Einleitung / Argument / Beleg /
 * Schluss), its own short title, the task prompt, and the sentence starter
 * set apart as a violet-edged quote. Static by design (no motion while the
 * learner is reading to plan).
 */
@Composable
fun WritingArgumentPlanner(data: WritingStructureData, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    DsCard(modifier = modifier.testTag("writing_argument_planner")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Text(
                text = "Dein Aufbau",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Text(
                text = "${data.blocks.size} Schritte, von der These bis zum Fazit",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(DsSpace.sm))
            // Topic, register and minimum length live in the room header and counter above; not repeated here.
            data.blocks.forEachIndexed { index, block ->
                val isLast = index == data.blocks.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .testTag("writing_planner_step_${index + 1}"),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    // Spine: numbered node plus a connector down to the next step.
                    Column(modifier = Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .width(2.dp)
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.22f))
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else DsSpace.lg),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.xs)
                    ) {
                        DsPill(text = block.kind.labelDe, mood = DsMood.PRIMARY)
                        Text(
                            text = blockTitleDe(block),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        if (block.promptDe.isNotBlank()) {
                            Text(
                                text = block.promptDe,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = DsSpace.xs)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.08f))
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(accent)
                            )
                            Text(
                                text = block.starterDe,
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = DsSpace.md, vertical = DsSpace.sm)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Cohesion markers strip. Renders nothing when no markers were supplied. */
@Composable
fun WritingCohesionStrip(markers: List<CohesionMarker>, modifier: Modifier = Modifier) {
    if (markers.isEmpty()) return
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("writing_cohesion")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "KOHÄSION — VERKNÜPFUNGEN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(DsMood.PRIMARY)
            )
            markers.forEach { marker ->
                Column {
                    Text(text = marker.markerDe, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text(text = marker.functionDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }
    }
}

/**
 * Register transformation compare (informal → formal, changed span
 * highlighted). Before an evaluation produced transformations it shows a
 * calm empty state; after it, each change is a Vorher / Nachher pair.
 */
@Composable
fun RegisterCompareCard(changes: List<RegisterChange>, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    DsCard(modifier = modifier.testTag("writing_register_compare")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Text(
                text = "Register",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Text(
                text = "Vorher und nachher im Vergleich",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(DsSpace.sm))
            if (changes.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.06f))
                        .padding(horizontal = DsSpace.md, vertical = DsSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent.copy(alpha = 0.55f)))
                    Text(
                        text = "Nach der Bewertung zeigen wir dir hier, wie formeller Ausdruck deinen Text verändert.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            } else {
                changes.forEachIndexed { index, change ->
                    if (index > 0) Spacer(Modifier.height(DsSpace.sm))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.06f))
                            .padding(DsSpace.md),
                        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                    ) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            DsPill(text = "Vorher", mood = DsMood.NEUTRAL)
                            Text(text = change.informalDe, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, modifier = Modifier.weight(1f))
                        }
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            DsPill(text = "Nachher", mood = DsMood.PRIMARY)
                            Text(
                                text = highlightedText(change.formalDe, change.changedSpanDe, accent),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (change.noteDe.isNotBlank()) {
                            Text(text = change.noteDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

/** Revision checklist tied to the five rubric dimensions. Owns its checked state. */
@Composable
fun WritingRevisionChecklist(dimensions: List<RubricDimension>, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    // P2-4 (29 Nov 2026): the revision checklist survives rotation; the
    // set is saved as a list (sets have no default saveable support).
    // Compile fix (29 Nov 2026): this must be `stateSaver`, not `saver`.
    // In runtime-saveable 1.7.x (Compose BOM 2024.10.01) the overload whose
    // init returns MutableState<T> takes its custom saver as `stateSaver`;
    // `saver` binds the plain-value overload instead, so T was inferred as
    // MutableState<Set<String>> and the listSaver lambdas (written for the
    // Set<String> value) no longer type-checked (errors 93-98). The
    // explicit <Set<String>, String> pins the saver to the value type.
    var checkedIds by rememberSaveable(
        stateSaver = listSaver<Set<String>, String>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet<String>()) }
    val progress = revisionProgress(checkedIds, dimensions.size)
    DsCard(modifier = modifier.testTag("writing_revision_checklist")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.xs)) {
            Text(
                text = "Überarbeitung",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Text(
                text = "Geh die Kriterien durch. Tippe eine Zeile, um sie als geprüft zu markieren.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(DsSpace.sm))
            Text(
                text = "${checkedIds.size} von ${dimensions.size} geprüft",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (checkedIds.isEmpty()) palette.textSecondary else accent
            )
            Box(
                modifier = Modifier
                    .padding(top = DsSpace.xs)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
            ) {
                if (progress > 0f) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
            Spacer(Modifier.height(DsSpace.xs))
            dimensions.forEachIndexed { index, dimension ->
                val checked = dimension.id in checkedIds
                if (index > 0) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(palette.textSecondary.copy(alpha = 0.12f)))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { checkedIds = if (checked) checkedIds - dimension.id else checkedIds + dimension.id }
                        .padding(vertical = DsSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.md)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = dimension.labelDe,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        dimension.scorePercent?.let {
                            Text(text = "Bewertung: $it %", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        if (dimension.noteDe.isNotBlank()) {
                            Text(text = dimension.noteDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                    DsPill(
                        text = if (checked) "Geprüft" else "Offen",
                        mood = if (checked) DsMood.PRIMARY else DsMood.NEUTRAL
                    )
                }
            }
        }
    }
}

/**
 * Full writing structure: planner, cohesion strip (when supplied), register
 * compare (after evaluation only) and rubric revision checklist.
 * When [diagnostic] is present, register changes and dimension scores come
 * from it; otherwise the prompt-derived data is used.
 *
 * [showRegisterCompare] exists for the §07 WRITE inline-annotation
 * surface (29 Nov 2026): where the feedback already renders as inline
 * annotations ([WritingAnnotatedDraft]), the compare would list the same
 * transformations a second time, so the call site suppresses it. Every
 * other call site keeps the default.
 */
@Composable
fun WritingStructureCard(
    data: WritingStructureData,
    diagnostic: WritingDiagnosticResult? = null,
    showRegisterCompare: Boolean = true,
    modifier: Modifier = Modifier
) {
    val changes = diagnostic?.let { registerChangesFromTransformations(it.transformations) }
        ?: data.registerChanges
    val dimensions = diagnostic?.let { rubricDimensionsFromScores(it.dimensionScores) }
        ?: data.dimensions
    Column(
        modifier = modifier.testTag("writing_structure"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.md)
    ) {
        WritingArgumentPlanner(data = data)
        WritingCohesionStrip(markers = data.cohesionMarkers)
        if (showRegisterCompare) {
            RegisterCompareCard(changes = changes)
        }
        WritingRevisionChecklist(dimensions = dimensions)
    }
}

// ---------------------------------------------------------------------------
// Inline writing annotations — §07 WRITE (29 Nov 2026)
// ---------------------------------------------------------------------------
//
// Feedback lives IN the text, not in a correction box. The evaluator's
// suggestions render as tappable underlined spans in the learner's own
// draft, each with accept / reject / understand — using the existing
// correction data ([WritingDiagnosticResult.transformations]). Accepting a
// suggestion edits that span in place; rejecting dismisses it; "Verstehen"
// shows the reasoning ("WARUM DAS STIMMT" + the evaluator's explanation).
// The full corrected text ([WritingDiagnosticResult.upgradedText]) is
// deliberately never rendered anywhere: the AI teaches revision, not
// replacement.
//
// Span anchors — the honest minimum, stated plainly: the correction model
// carries NO span data ([C1Models.kt] `WritingTransformation` has only
// `originalPhrase` / `upgradedPhrase` / `ruleTag` / `explanation` /
// `originalValidity` / `category` — no offsets, no sentence index). The
// anchor is therefore the first exact occurrence of `originalPhrase` in
// the draft. A suggestion whose phrase does not occur in the current draft
// (the evaluator quoted loosely, or the learner already edited the text)
// is NOT dropped and NOT given an invented span: it lists below the draft
// against its own phrase, with the same three actions (Annehmen only when
// the phrase is present in the text — otherwise there is nothing to edit
// in place). There is no sentence-level anchor in the data, so no
// suggestion can be listed "against the sentence it belongs to" — that
// needs a span/sentence field on the evaluator output first (see
// write-notes.md, "Deliberately NOT done").

/** Where a suggestion anchors in the learner's draft. */
sealed interface WritingSpanAnchor {
    /** The phrase occurs in the draft at this character offset. */
    data class Anchored(val startIndex: Int) : WritingSpanAnchor

    /** The phrase does not occur in the current draft text. Listed against
     * its own phrase below the draft; never dropped, never given an
     * invented span. */
    data object Unanchored : WritingSpanAnchor
}

/** One evaluator suggestion, anchored (or honestly unanchored) to the draft. */
data class WritingSuggestion(
    val id: Int,
    val originalPhrase: String,
    val upgradedPhrase: String,
    val ruleTag: String,
    val explanation: String,
    val category: WritingFeedbackCategory,
    val validity: WritingOriginalValidity,
    val anchor: WritingSpanAnchor
) {
    /** The reasoning line shown by "Verstehen": rule + explanation, joined
     * exactly as the register compare already joins them
     * ([RegisterChange.noteDe]). */
    val noteDe: String
        get() = listOf(ruleTag, explanation).filter { it.isNotBlank() }.joinToString(" — ")

    val isAnchored: Boolean get() = anchor is WritingSpanAnchor.Anchored
}

/**
 * Map an evaluator result onto anchored suggestions for [draftText].
 * Skipped, never invented: blank originals (the same guard as
 * [registerChangesFromTransformations]) and pairs where nothing changes
 * (`original == upgraded` — e.g. a strength the evaluator restated
 * verbatim, where there is no span to revise).
 */
fun writingSuggestionsFromResult(
    result: WritingDiagnosticResult,
    draftText: String
): List<WritingSuggestion> =
    result.transformations.mapIndexedNotNull { index, transformation ->
        if (transformation.originalPhrase.isBlank()) return@mapIndexedNotNull null
        if (transformation.originalPhrase == transformation.upgradedPhrase) return@mapIndexedNotNull null
        val startIndex = draftText.indexOf(transformation.originalPhrase)
        WritingSuggestion(
            id = index,
            originalPhrase = transformation.originalPhrase,
            upgradedPhrase = transformation.upgradedPhrase,
            ruleTag = transformation.ruleTag,
            explanation = transformation.explanation,
            category = transformation.category,
            validity = transformation.originalValidity,
            anchor = if (startIndex >= 0) WritingSpanAnchor.Anchored(startIndex) else WritingSpanAnchor.Unanchored
        )
    }

/**
 * Accept a suggestion: replace the anchored span in place and return the
 * new text; the rest of the draft is untouched. An unanchored suggestion
 * falls back to its first occurrence in [text] when one exists; when the
 * phrase is absent the text is returned unchanged — callers only offer
 * "Annehmen" when the phrase is present (see [WritingAnnotatedDraft]).
 * A stale anchor (the text changed since anchoring) is guarded by
 * [String.regionMatches]: a span that no longer holds the original phrase
 * is never replaced.
 */
fun applySuggestionToText(text: String, suggestion: WritingSuggestion): String {
    val startIndex = when (val anchor = suggestion.anchor) {
        is WritingSpanAnchor.Anchored -> anchor.startIndex
        WritingSpanAnchor.Unanchored -> text.indexOf(suggestion.originalPhrase)
    }
    if (startIndex < 0) return text
    if (startIndex + suggestion.originalPhrase.length > text.length) return text
    if (!text.regionMatches(startIndex, suggestion.originalPhrase, 0, suggestion.originalPhrase.length)) return text
    return text.substring(0, startIndex) + suggestion.upgradedPhrase +
        text.substring(startIndex + suggestion.originalPhrase.length)
}

/**
 * The draft as reading text: open (not yet accepted/rejected) anchored
 * suggestions are underlined; the selected span is tinted in the accent.
 * Overlapping spans keep the earliest — the later suggestion still lists
 * below the draft, anchored to the same words.
 */
fun annotatedDraftText(
    text: String,
    suggestions: List<WritingSuggestion>,
    selectedId: Int?,
    accent: Color
): AnnotatedString {
    val anchored = suggestions
        .filter { it.isAnchored }
        .sortedBy { (it.anchor as WritingSpanAnchor.Anchored).startIndex }
    return buildAnnotatedString {
        var cursor = 0
        for (suggestion in anchored) {
            val start = (suggestion.anchor as WritingSpanAnchor.Anchored).startIndex
            val end = (start + suggestion.originalPhrase.length).coerceAtMost(text.length)
            if (start < cursor || start >= text.length || end <= start) continue
            if (start > cursor) append(text.substring(cursor, start))
            pushStringAnnotation(tag = "writing-suggestion", annotation = suggestion.id.toString())
            withStyle(
                SpanStyle(
                    textDecoration = TextDecoration.Underline,
                    color = if (suggestion.id == selectedId) accent else Color.Unspecified,
                    background = if (suggestion.id == selectedId) accent.copy(alpha = 0.16f) else Color.Unspecified,
                    fontWeight = if (suggestion.id == selectedId) FontWeight.Bold else FontWeight.Normal
                )
            ) { append(text.substring(start, end)) }
            pop()
            cursor = end
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
}

/**
 * The learner's draft as the interface: the evaluated text with the
 * evaluator's suggestions as tappable underlined spans, and the selected
 * suggestion's annotation directly beneath it — original → proposed change
 * (changed span highlighted, as in the register compare), reasoning on
 * "Verstehen", accept / reject / understand.
 *
 * State is keyed on the diagnostic [result]: a new evaluation round resets
 * selections and dismissals, while accepting a suggestion only changes the
 * draft text, so dismissals survive across accepts. Accepted suggestions
 * leave the open list (their phrase is gone from the text); rejected ones
 * are unmarked and never re-listed for this result.
 *
 * The three action labels reuse words already in the repo ("Annehmen" /
 * "Ablehnen" / "Verstehen" — attested in repo content; see write-notes.md).
 * All three render as [DsGhostAction]s, not a second [com.example.ui.ds.DsGlowButton]:
 * the design system allows at most one loud button per screen and the
 * writing beat already has one ("Entwurf bewerten" / "Jetzt eigenständig
 * überarbeiten"); "Annehmen" sits on an opaque pill so it still reads as
 * the primary of the three.
 */
@Composable
fun WritingAnnotatedDraft(
    draftText: String,
    result: WritingDiagnosticResult,
    onApplySuggestion: (WritingSuggestion, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val accent = palette.accentFor(DsMood.PRIMARY)
    var selectedId by rememberSaveable(result) { mutableStateOf<Int?>(null) }
    var rejectedIds by rememberSaveable(
        result,
        stateSaver = listSaver<Set<Int>, Int>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet<Int>()) }
    var acceptedIds by rememberSaveable(
        result,
        stateSaver = listSaver<Set<Int>, Int>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet<Int>()) }
    var understoodIds by rememberSaveable(
        result,
        stateSaver = listSaver<Set<Int>, Int>(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) { mutableStateOf(emptySet<Int>()) }

    val all = remember(draftText, result) { writingSuggestionsFromResult(result, draftText) }
    val open = all.filter { it.id !in acceptedIds && it.id !in rejectedIds }
    val anchored = open.filter { it.isAnchored }
    val unanchored = open.filter { !it.isAnchored }
    val selected = open.firstOrNull { it.id == selectedId }
    val annotated = remember(draftText, open, selectedId) {
        annotatedDraftText(draftText, anchored, selectedId, accent)
    }

    Column(
        modifier = modifier.testTag("writing_annotated_draft"),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
    ) {
        if (draftText.isNotBlank()) {
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                modifier = Modifier.fillMaxWidth().testTag("writing_annotated_text"),
                onClick = { offset ->
                    val hit = annotated.getStringAnnotations(
                        tag = "writing-suggestion",
                        start = offset,
                        end = offset
                    ).firstOrNull()
                    selectedId = hit?.item?.toIntOrNull()
                }
            )
        }
        // Suggestions the evaluator quoted but this draft does not contain:
        // listed against their own phrase (the only anchor the data has),
        // never dropped, never given an invented span. Tapping one selects
        // it into the same annotation panel below.
        unanchored.forEach { suggestion ->
            Text(
                text = suggestion.originalPhrase,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (suggestion.id == selectedId) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (suggestion.id == selectedId) accent else palette.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedId = suggestion.id }
                    .testTag("writing_suggestion_unanchored_${suggestion.id}")
            )
        }
        if (selected != null) {
            // Annotation panel for the selected suggestion, directly under
            // the text — a ruled section, not a card.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.borderStroke)
            )
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                if (selected.ruleTag.isNotBlank()) {
                    Text(
                        text = selected.ruleTag,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
                Text(
                    text = "Vorher: ${selected.originalPhrase}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Text(
                    text = highlightedText(
                        selected.upgradedPhrase,
                        changedSpanBetween(selected.originalPhrase, selected.upgradedPhrase),
                        accent
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                if (selected.id in understoodIds && selected.noteDe.isNotBlank()) {
                    Text(
                        text = "WARUM DAS STIMMT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                    Text(
                        text = selected.noteDe,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // "Annehmen" only when the phrase is present in the
                    // current text — otherwise there is nothing to edit in
                    // place and the tap would be a silent no-op.
                    if (draftText.contains(selected.originalPhrase)) {
                        DsGhostAction(
                            text = "Annehmen",
                            onClick = {
                                val newText = applySuggestionToText(draftText, selected)
                                acceptedIds = acceptedIds + selected.id
                                selectedId = null
                                onApplySuggestion(selected, newText)
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "writing_suggestion_accept_${selected.id}",
                            background = palette.elevatedSurface
                        )
                    }
                    DsGhostAction(
                        text = "Ablehnen",
                        onClick = {
                            rejectedIds = rejectedIds + selected.id
                            selectedId = null
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "writing_suggestion_reject_${selected.id}"
                    )
                    DsGhostAction(
                        text = "Verstehen",
                        onClick = {
                            understoodIds =
                                if (selected.id in understoodIds) understoodIds - selected.id
                                else understoodIds + selected.id
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "writing_suggestion_understand_${selected.id}"
                    )
                }
            }
        }
    }
}
