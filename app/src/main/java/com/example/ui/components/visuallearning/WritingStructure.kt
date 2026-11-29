package com.example.ui.components.visuallearning

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdaptiveProductionPrompt
import com.example.domain.model.WritingDiagnosticResult
import com.example.domain.model.WritingPromptSpec
import com.example.domain.model.WritingTransformation
import com.example.ui.ds.DsCard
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

/** Argument-structure planner: the four blocks in order, with starters. */
@Composable
fun WritingArgumentPlanner(data: WritingStructureData, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("writing_argument_planner")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "AUFBAU — VIER BLÖCKE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(DsMood.PRIMARY)
            )
            Text(text = data.topicDe, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            if (data.requiredRegisterDe.isNotBlank()) {
                DsPill(text = data.requiredRegisterDe, mood = DsMood.NEUTRAL)
            }
            if (data.minWords > 0) {
                Text(text = "Mindestens ${data.minWords} Wörter", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            }
            data.blocks.forEachIndexed { index, block ->
                Column {
                    Text(
                        text = "${index + 1}. ${block.kind.labelDe.uppercase()} — ${block.headingDe}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    if (block.promptDe.isNotBlank()) {
                        Text(text = block.promptDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Text(text = block.starterDe, style = MaterialTheme.typography.bodyMedium, color = palette.accentFor(DsMood.PRIMARY))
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
 * highlighted). Renders only when [changes] is non-empty — i.e. only after
 * an evaluation produced transformations, never before the attempt.
 */
@Composable
fun RegisterCompareCard(changes: List<RegisterChange>, modifier: Modifier = Modifier) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("writing_register_compare")) {
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Text(
                text = "REGISTER — VORHER / NACHHER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentFor(DsMood.PRIMARY)
            )
            if (changes.isEmpty()) {
                Text(
                    text = "Nach der Bewertung erscheinen hier Register-Vergleiche aus deinem Text — vorher wird keine Musterlösung gezeigt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            } else {
                changes.forEach { change ->
                    Column {
                        Text(text = "Vorher: ${change.informalDe}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Text(
                            text = highlightedText(change.formalDe, change.changedSpanDe, palette.accentFor(DsMood.PRIMARY)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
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
        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ÜBERARBEITUNG — RUBRIK-PRÜFUNG",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentFor(DsMood.PRIMARY),
                    modifier = Modifier.weight(1f)
                )
                DsPill(text = "${checkedIds.size}/${dimensions.size}", mood = if (progress >= 1f) DsMood.SUCCESS else DsMood.NEUTRAL)
            }
            dimensions.forEach { dimension ->
                val checked = dimension.id in checkedIds
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { checkedIds = if (checked) checkedIds - dimension.id else checkedIds + dimension.id }
                        .padding(vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        DsPill(
                            text = if (checked) "Geprüft" else "Offen",
                            mood = if (checked) DsMood.SUCCESS else DsMood.NEUTRAL
                        )
                        Text(
                            text = dimension.labelDe + (dimension.scorePercent?.let { " — $it %" } ?: " — noch nicht bewertet"),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (dimension.noteDe.isNotBlank()) {
                        Text(text = dimension.noteDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Text(
                        text = if (checked) "Tippen: wieder als offen markieren" else "Tippen: als geprüft markieren",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = 2.dp)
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
 */
@Composable
fun WritingStructureCard(
    data: WritingStructureData,
    diagnostic: WritingDiagnosticResult? = null,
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
        RegisterCompareCard(changes = changes)
        WritingRevisionChecklist(dimensions = dimensions)
    }
}
