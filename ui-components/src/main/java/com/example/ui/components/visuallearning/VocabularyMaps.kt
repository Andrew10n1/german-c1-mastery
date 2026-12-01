package com.example.ui.components.visuallearning

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.vocabulary.CollocationEntry
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSpace
import com.example.ui.ds.accentFor
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Vocabulary visual-learning library (MASTER-SPEC §12–§14, §21, §47.16–§47.17).
 *
 * Three data-driven components, no lesson content hard-coded anywhere in this
 * file: every word, relation, collocation, example and morpheme is supplied by
 * the caller through the plain data classes below. Components render only
 * what the model supplies and show an honest empty state when data is absent
 * — nothing is invented, no example sentence is fabricated.
 *
 * Live anchors (main @ af0ecd5a, re-verified after HEAD moved c985596f ->
 * 22b1e3c4 -> af0ecd5a; all SHAs below are the af0ecd5a values):
 * - `C1VocabCard` (domain/model/C1Models.kt, SHA 5f3f0f9b): 11 fields —
 *   id, pillar, expression, grammarTag, register, meaningEn, exampleDe,
 *   trapWarning, visualHint, diagramType, isAiGenerated. Note: the audit
 *   shorthand "14-field items" (§14) was not found verbatim in the repo;
 *   the code model carries 11 fields, so this library does not claim 14.
 * - 6-stage ladder: `VocabularyMasteryStage`
 *   (domain/vocabulary/VocabularyMasteryPolicy.kt, SHA df5a8620):
 *   NEW / RECOGNIZED / RECALLED / USED_CORRECTLY / USED_NATURALLY / RETAINED.
 *   Stage is derived from persisted evidence, never from self-rating; this
 *   library displays a stage label only when the caller supplies one.
 * - Collocations: `CollocationRegistry.CollocationEntry`
 *   (SHA 34c0af3c): expression, typeDe (authored label, e.g.
 *   "Nomen-Verb-Verbindung", null when the source is untyped), domainDe,
 *   naturalExampleDe, clunkyEquivalentDe, sourceId, typed. Untyped strings
 *   stay honestly UNSPECIFIED instead of guessing a grammar category.
 * - Collocation bank: `app/src/main/assets/c1_collocations_bank.json`
 *   (SHA eff6fc50): 750 entries, fields id / pillar / expression /
 *   meaningEn / exampleDe / register (+ optional trapWarning); pillars
 *   NOMEN_VERB 376, ADJEKTIV_NOMEN 218, VERB_ADVERB 156; 10 registers;
 *   every entry has exampleDe and meaningEn (verified live).
 * - Theme tokens (ui/theme/Color.kt SHA a85292de, Type.kt SHA 1b236b3a):
 *   canvasBg #0E1116, cardSurface #1A1D20, elevatedSurface #262A2E,
 *   primaryAccent amber #E8A33D, textPrimary #ECEFF3, textSecondary
 *   #9BA1A5; Spectral serif (DsArticleTitle 24sp/30, DsReadingBody 17sp/28).
 * - Ds components (ui/ds/DesignSystem.kt, SHA 95dcbb4f): DsCard,
 *   DsPill, DsMood, DsSpace, DsKickerStyle, VibePalette.accentFor.
 *
 * Accessibility: no colour-alone encoding anywhere. Every relation is
 * identified by a text label AND a distinct node shape (circle / diamond /
 * square / triangle); selection is shown by border + text, never colour
 * alone. Interactive chips keep a 48 dp minimum touch height.
 */

// ---------------------------------------------------------------------------
// Semantic map
// ---------------------------------------------------------------------------

/**
 * A relation between the headword and a related word. The [shapeDe] word is
 * announced alongside the label so the encoding survives without colour.
 */
enum class SemanticRelation(val labelDe: String, val shapeDe: String) {
    SYNONYM("Synonym", "Kreis"),
    ANTONYM("Antonym", "Raute"),
    WORD_FAMILY("Wortfamilie", "Quadrat"),
    REGISTER("Register", "Dreieck")
}

data class SemanticMapNode(
    val word: String,
    val relation: SemanticRelation,
    /** Optional gloss shown under the word; null renders no gloss. */
    val note: String? = null
)

data class SemanticMapData(
    val headword: String,
    val headwordMeaning: String? = null,
    val nodes: List<SemanticMapNode> = emptyList()
)

/** Group related words by relation, in enum order, dropping empty groups. */
fun groupSemanticNodes(nodes: List<SemanticMapNode>): Map<SemanticRelation, List<SemanticMapNode>> =
    SemanticRelation.entries.associateWith { relation ->
        nodes.filter { it.relation == relation }
    }.filterValues { it.isNotEmpty() }

data class SemanticNodePlacement(
    val node: SemanticMapNode,
    val center: Offset,
    val radiusPx: Float
)

data class SemanticMapLayout(
    val center: Offset,
    val centerRadiusPx: Float,
    val placements: List<SemanticNodePlacement>
)

/**
 * Pure geometry for the node graph, testable without Compose. Each relation
 * owns a sector around the centre (SYNONYM upper-right, ANTONYM lower-right,
 * WORD_FAMILY lower-left, REGISTER upper-left); nodes inside a group spread
 * around their sector angle. All positions stay inside the canvas.
 */
fun semanticMapLayout(
    nodes: List<SemanticMapNode>,
    widthPx: Float,
    heightPx: Float
): SemanticMapLayout {
    val center = Offset(widthPx / 2f, heightPx / 2f)
    val minDim = min(widthPx, heightPx)
    val orbit = minDim * 0.36f
    val nodeRadius = minDim * 0.085f
    val sectorAngleDeg = mapOf(
        SemanticRelation.SYNONYM to -60.0,
        SemanticRelation.ANTONYM to 60.0,
        SemanticRelation.WORD_FAMILY to 120.0,
        SemanticRelation.REGISTER to -120.0
    )
    val grouped = groupSemanticNodes(nodes)
    val placements = mutableListOf<SemanticNodePlacement>()
    for ((relation, group) in grouped) {
        // P2-15 (29 Nov 2026): getValue() threw NoSuchElementException at
        // draw time if SemanticRelation ever grew a fifth value; an unknown
        // relation now falls back to the SYNONYM sector instead of crashing.
        val sector = sectorAngleDeg[relation] ?: -60.0
        group.forEachIndexed { index, node ->
            val spread = if (group.size == 1) 0.0 else (index - (group.size - 1) / 2.0) * 22.0
            val angleRad = (sector + spread) * PI / 180.0
            placements.add(
                SemanticNodePlacement(
                    node = node,
                    center = Offset(
                        center.x + orbit * cos(angleRad).toFloat(),
                        center.y + orbit * sin(angleRad).toFloat()
                    ),
                    radiusPx = nodeRadius
                )
            )
        }
    }
    return SemanticMapLayout(center, minDim * 0.13f, placements)
}

/**
 * Canvas node-graph: the headword sits in the centre, related words orbit
 * it grouped by relation, with labelled edges. The Canvas is the visual
 * graph; the grouped chips underneath are the accessible, tappable layer
 * (same data, real Text nodes) so TalkBack and tests never depend on pixels.
 */
@Composable
fun SemanticMap(
    data: SemanticMapData,
    modifier: Modifier = Modifier,
    onNodeClick: (SemanticMapNode) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("semantic_map")) {
        Text(
            text = "WORTNETZ",
            style = DsKickerStyle,
            color = palette.primaryAccent
        )
        Text(
            text = data.headword,
            style = DsArticleTitle,
            color = palette.textPrimary
        )
        data.headwordMeaning?.takeIf { it.isNotBlank() }?.let {
            Text(text = it, style = DsReadingBody, color = palette.textSecondary)
        }
        if (data.nodes.isEmpty()) {
            Text(
                text = "Keine verwandten Wörter hinterlegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("semantic_map_empty")
            )
            return@DsCard
        }
        val grouped = remember(data.nodes) { groupSemanticNodes(data.nodes) }
        // P2-15 (29 Nov 2026): the three Paints used to be allocated inside
        // the draw lambda on every draw. They are created once per palette
        // here; only textSize (which needs the canvas size) is set per draw.
        val edgePaint = remember(palette) {
            Paint().apply {
                color = palette.textSecondary.toArgb()
                textAlign = Paint.Align.CENTER
            }
        }
        val centrePaint = remember(palette) {
            Paint().apply {
                color = palette.onPrimaryAccent.toArgb()
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
        }
        val wordPaint = remember(palette) {
            Paint().apply {
                color = palette.textPrimary.toArgb()
                textAlign = Paint.Align.CENTER
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .testTag("semantic_map_canvas")
                .semantics {
                    contentDescription = "Wortnetz für ${data.headword}: " +
                        grouped.entries.joinToString("; ") { (relation, group) ->
                            "${relation.labelDe}: ${group.joinToString(", ") { it.word }}"
                        }
                }
        ) {
            val layout = semanticMapLayout(data.nodes, size.width, size.height)
            edgePaint.textSize = size.minDimension * 0.032f
            centrePaint.textSize = size.minDimension * 0.045f
            wordPaint.textSize = size.minDimension * 0.038f
            // Edges first, then shapes on top; edges carry the relation label.
            for (placement in layout.placements) {
                drawLine(
                    color = palette.textSecondary,
                    start = layout.center,
                    end = placement.center,
                    strokeWidth = 2f
                )
                val mid = Offset(
                    (layout.center.x + placement.center.x) / 2f,
                    (layout.center.y + placement.center.y) / 2f
                )
                drawIntoCanvas { canvas ->
                    // P2-15 (29 Nov 2026): the label used to sit ON the edge
                    // line, so the line struck through its own text. A small
                    // surface chip behind the text keeps it readable.
                    val label = placement.node.relation.labelDe
                    val labelWidth = edgePaint.measureText(label)
                    drawRoundRect(
                        color = palette.elevatedSurface,
                        topLeft = Offset(
                            mid.x - labelWidth / 2f - 4f,
                            mid.y - edgePaint.textSize * 0.75f
                        ),
                        size = Size(labelWidth + 8f, edgePaint.textSize * 1.1f),
                        cornerRadius = CornerRadius(4f)
                    )
                    canvas.nativeCanvas.drawText(
                        label, mid.x, mid.y, edgePaint
                    )
                }
            }
            // Centre: amber disc with the headword (truncated, never clipped).
            drawCircle(color = palette.primaryAccent, radius = layout.centerRadiusPx, center = layout.center)
            drawIntoCanvas { canvas ->
                // P2-15 (29 Nov 2026): drawText positions the BASELINE, so
                // the headword used to render half a text height too low.
                canvas.nativeCanvas.drawText(
                    data.headword.take(18), layout.center.x,
                    layout.center.y + centrePaint.textSize * 0.35f, centrePaint
                )
            }
            // Related words: one shape per relation, word underneath.
            for (placement in layout.placements) {
                val node = placement.node
                val c = placement.center
                val r = placement.radiusPx
                when (node.relation) {
                    SemanticRelation.SYNONYM -> drawCircle(
                        color = palette.elevatedSurface, radius = r, center = c
                    )
                    SemanticRelation.ANTONYM -> drawPath(
                        path = Path().apply {
                            moveTo(c.x, c.y - r); lineTo(c.x + r, c.y)
                            lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close()
                        },
                        color = palette.elevatedSurface
                    )
                    SemanticRelation.WORD_FAMILY -> drawRoundRect(
                        color = palette.elevatedSurface,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        cornerRadius = CornerRadius(r * 0.25f)
                    )
                    SemanticRelation.REGISTER -> drawPath(
                        path = Path().apply {
                            moveTo(c.x, c.y - r); lineTo(c.x + r, c.y + r * 0.8f)
                            lineTo(c.x - r, c.y + r * 0.8f); close()
                        },
                        color = palette.elevatedSurface
                    )
                }
                drawCircle(
                    color = palette.borderStroke,
                    radius = r,
                    center = c,
                    style = Stroke(width = 2f)
                )
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(
                        node.word.take(16), c.x, c.y + r + size.minDimension * 0.045f, wordPaint
                    )
                }
            }
        }
        // Accessible layer: grouped chips, labelled by relation + shape.
        for ((relation, group) in grouped) {
            Text(
                text = "${relation.labelDe} · ${relation.shapeDe} · ${group.size}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("semantic_map_relation_${relation.name}")
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                for (node in group) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("semantic_map_node_${node.word}")
                            .clickable { onNodeClick(node) },
                        shape = RoundedCornerShape(DsSpace.md),
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Box(
                            modifier = Modifier.padding(
                                horizontal = DsSpace.md, vertical = DsSpace.sm
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = node.word,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            val notes = group.mapNotNull { it.note?.takeIf { note -> note.isNotBlank() } }
            if (notes.isNotEmpty()) {
                Text(
                    text = notes.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Collocation web
// ---------------------------------------------------------------------------

/**
 * Collocation pattern groups. The labels are the German pattern names used
 * across the curriculum; grouping never invents a pattern for an entry.
 */
enum class CollocationPattern(val labelDe: String) {
    VERB_NOUN("Verb + Nomen"),
    ADJECTIVE_NOUN("Adjektiv + Nomen"),
    VERB_ADVERB("Verb + Adverb"),
    OTHER("Weitere Verbindung");

    companion object {
        /**
         * Maps the collocation bank's own `pillar` values
         * (c1_collocations_bank.json: NOMEN_VERB 376, ADJEKTIV_NOMEN 218,
         * VERB_ADVERB 156 of 750). Anything else is honestly OTHER.
         */
        fun fromPillar(pillar: String): CollocationPattern = when (pillar.trim().uppercase()) {
            "NOMEN_VERB" -> VERB_NOUN
            "ADJEKTIV_NOMEN" -> ADJECTIVE_NOUN
            "VERB_ADVERB" -> VERB_ADVERB
            else -> OTHER
        }

        /**
         * Normalises an authored `typeDe` label from [CollocationEntry]
         * (e.g. "Nomen-Verb-Verbindung"). Unknown or null labels are OTHER;
         * the raw label is preserved on the node as [CollocationWebNode.patternLabel]
         * and shown verbatim, never rewritten.
         */
        fun fromTypeDe(typeDe: String?): CollocationPattern {
            val label = typeDe?.trim()?.lowercase() ?: return OTHER
            return when {
                "nomen-verb" in label || "nomen_verb" in label ||
                    "verb-nomen" in label || "verb_nomen" in label -> VERB_NOUN
                "adjektiv" in label -> ADJECTIVE_NOUN
                // B-P1-4 (29 Nov 2026): verb-first labels ("Verb-Nomen-…")
                // contain a noun component, so they are VERB_NOUN — the old
                // startsWith("verb") fallback misfiled them as VERB_ADVERB.
                "nomen" in label && label.startsWith("verb") -> VERB_NOUN
                label.startsWith("verb") -> VERB_ADVERB
                else -> OTHER
            }
        }
    }
}

data class CollocationWebNode(
    val expression: String,
    val pattern: CollocationPattern,
    /** Authored example sentence; null renders no example, never a made-up one. */
    val exampleDe: String?,
    /** Authored English gloss; null renders no gloss. */
    val meaningEn: String?,
    /** Authored pattern label shown verbatim when present (e.g. "Nomen-Verb-Verbindung"). */
    val patternLabel: String? = null,
    /** Provenance, e.g. the CollocationEntry sourceId ("repo_bundle:…" / "mission:…"). */
    val sourceLabel: String? = null
)

/**
 * Adapter from the repo's unified collocation model. The pattern comes only
 * from the authored [CollocationEntry.typeDe]; untyped entries land in OTHER
 * (shown as "Weitere Verbindung", never a guessed pattern) — the registry's
 * own honesty rule (untyped stays UNSPECIFIED, never guessed).
 */
fun CollocationEntry.toWebNode(): CollocationWebNode = CollocationWebNode(
    expression = expression,
    pattern = CollocationPattern.fromTypeDe(typeDe),
    exampleDe = naturalExampleDe,
    meaningEn = null,
    patternLabel = typeDe,
    sourceLabel = sourceId
)

/** Group collocation nodes by pattern, in enum order, dropping empty groups. */
fun groupCollocationsByPattern(
    nodes: List<CollocationWebNode>
): Map<CollocationPattern, List<CollocationWebNode>> =
    CollocationPattern.entries.associateWith { pattern ->
        nodes.filter { it.pattern == pattern }
    }.filterValues { it.isNotEmpty() }

/**
 * Collocation web: collocation nodes orbit the headword, grouped by pattern.
 * Tapping a node reveals its authored example usage (and gloss, when the
 * model supplies one). Nodes without an example say so instead of showing
 * an invented sentence.
 */
@Composable
fun CollocationWeb(
    headword: String,
    nodes: List<CollocationWebNode>,
    modifier: Modifier = Modifier,
    onNodeClick: (CollocationWebNode) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    var expandedExpression by rememberSaveable { mutableStateOf<String?>(null) }
    DsCard(modifier = modifier.testTag("collocation_web")) {
        Text(
            text = "KOLLOKATIONEN",
            style = DsKickerStyle,
            color = palette.primaryAccent
        )
        Text(
            text = headword,
            style = DsArticleTitle,
            color = palette.textPrimary
        )
        if (nodes.isEmpty()) {
            Text(
                text = "Keine Kollokationen hinterlegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("collocation_web_empty")
            )
            return@DsCard
        }
        val grouped = remember(nodes) { groupCollocationsByPattern(nodes) }
        for ((pattern, group) in grouped) {
            Text(
                text = "${pattern.labelDe} · ${group.size}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("collocation_group_${pattern.name}")
            )
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                for (node in group) {
                    val expanded = expandedExpression == node.expression
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("collocation_node_${node.expression}")
                            .clickable {
                                expandedExpression = if (expanded) null else node.expression
                                onNodeClick(node)
                            },
                        shape = RoundedCornerShape(DsSpace.md),
                        color = palette.elevatedSurface,
                        border = BorderStroke(
                            1.dp,
                            if (expanded) palette.primaryAccent else palette.borderStroke
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = DsSpace.md, vertical = DsSpace.sm
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = node.expression,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                                DsPill(
                                    text = node.patternLabel?.takeIf { it.isNotBlank() }
                                        ?: pattern.labelDe,
                                    mood = DsMood.NEUTRAL
                                )
                                node.sourceLabel?.takeIf { it.isNotBlank() }?.let {
                                    DsPill(text = "Quelle: $it", mood = DsMood.NEUTRAL)
                                }
                            }
                            if (expanded) {
                                if (node.exampleDe.isNullOrBlank()) {
                                    Text(
                                        text = "Kein Beispielsatz hinterlegt.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier.testTag(
                                            "collocation_example_${node.expression}"
                                        )
                                    )
                                } else {
                                    Text(
                                        text = "„${node.exampleDe}“",
                                        style = DsReadingBody,
                                        color = palette.textPrimary,
                                        modifier = Modifier.testTag(
                                            "collocation_example_${node.expression}"
                                        )
                                    )
                                }
                                node.meaningEn?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Word formation
// ---------------------------------------------------------------------------

enum class MorphemeKind(val labelDe: String) {
    PREFIX("Präfix"),
    ROOT("Wortstamm"),
    SUFFIX("Suffix")
}

data class Morpheme(
    val text: String,
    val kind: MorphemeKind,
    /** Meaning of this morpheme, supplied by the model; null shows no meaning. */
    val meaningDe: String?,
    /** Other words sharing this morpheme, supplied by the model (never guessed). */
    val sharedWords: List<String> = emptyList()
)

data class WordFormationData(
    val word: String,
    val morphemes: List<Morpheme> = emptyList()
)

/**
 * Honesty guard: the decomposition is complete only when the morphemes
 * reassemble the word exactly. The UI says so when they do not, instead of
 * silently presenting a partial split as the whole word.
 */
fun decompositionIsComplete(data: WordFormationData): Boolean =
    data.morphemes.isNotEmpty() &&
        data.morphemes.joinToString("") { it.text } == data.word

/**
 * Prefix / suffix / root decomposition chips. Tapping a morpheme reveals its
 * meaning and other words sharing it — both strictly from the supplied
 * model. Morphemes are coloured by kind AND labelled by kind text, so the
 * encoding is never colour-alone.
 */
@Composable
fun WordFormation(
    data: WordFormationData,
    modifier: Modifier = Modifier,
    onMorphemeClick: (Morpheme) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    // P2-4 (29 Nov 2026): Morpheme is not saveable, so the saved state is
    // the selected morpheme's text (also the chip testTag identity); the
    // object is derived back from the data on each composition.
    var selectedText by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = data.morphemes.firstOrNull { it.text == selectedText }
    DsCard(modifier = modifier.testTag("word_formation")) {
        Text(
            text = "WORTBILDUNG",
            style = DsKickerStyle,
            color = palette.primaryAccent
        )
        Text(
            text = data.word,
            style = DsArticleTitle,
            color = palette.textPrimary
        )
        if (data.morphemes.isEmpty()) {
            Text(
                text = "Keine Wortbildung hinterlegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("word_formation_empty")
            )
            return@DsCard
        }
        if (!decompositionIsComplete(data)) {
            Text(
                text = "Zerlegung unvollständig — nur die hinterlegten Teile sind gezeigt.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.testTag("word_formation_incomplete")
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            for (morpheme in data.morphemes) {
                val isSelected = selected == morpheme
                val mood = when (morpheme.kind) {
                    MorphemeKind.PREFIX -> DsMood.PRIMARY
                    MorphemeKind.ROOT -> DsMood.GOLD
                    MorphemeKind.SUFFIX -> DsMood.SECONDARY
                }
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("morpheme_chip_${morpheme.text}")
                        .clickable {
                            selectedText = if (isSelected) null else morpheme.text
                            onMorphemeClick(morpheme)
                        },
                    shape = RoundedCornerShape(DsSpace.md),
                    color = palette.accentFor(mood).copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) palette.primaryAccent
                        else palette.accentFor(mood).copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = DsSpace.md, vertical = DsSpace.sm
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = morpheme.text,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = morpheme.kind.labelDe,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentFor(mood)
                        )
                    }
                }
            }
        }
        selected?.let { morpheme ->
            Column(
                modifier = Modifier.testTag("morpheme_detail"),
                verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
            ) {
                Text(
                    text = "${morpheme.text} · ${morpheme.kind.labelDe}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                if (morpheme.meaningDe.isNullOrBlank()) {
                    Text(
                        text = "Keine Bedeutung hinterlegt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    Text(
                        text = morpheme.meaningDe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
                if (morpheme.sharedWords.isEmpty()) {
                    Text(
                        text = "Keine weiteren Wörter mit diesem Baustein hinterlegt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                } else {
                    Text(
                        text = "Weitere Wörter mit „${morpheme.text}“:",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        for (word in morpheme.sharedWords) {
                            DsPill(
                                text = word,
                                mood = DsMood.NEUTRAL,
                                modifier = Modifier.testTag("morpheme_shared_word_$word")
                            )
                        }
                    }
                }
            }
        }
    }
}
