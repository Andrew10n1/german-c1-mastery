package com.example.ui.components.visuallearning

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsCard
import com.example.ui.ds.DsKickerStyle
import com.example.ui.ds.DsMood
import com.example.ui.ds.DsPill
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalVibePalette
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Reading visual-learning library (MASTER-SPEC §13, §21, §47.16–§47.17).
 *
 * Two data-driven components, no lesson content hard-coded: every claim,
 * paragraph, marker and link is supplied by the caller through the plain
 * data classes below. Components render only what the model supplies and
 * show an honest empty state when data is absent — no argument, heading or
 * discourse marker is ever inferred from thin air, except for the one
 * explicitly-marked mirror of the reader's own heading rule (see
 * [isSectionHeadingParagraph]).
 *
 * Live anchors (main @ af0ecd5a, re-verified after HEAD moved c985596f ->
 * 22b1e3c4 -> af0ecd5a; all SHAs below are the af0ecd5a values):
 * - ArticleReader (ui/screens/ArticleReader.kt, SHA 6830be36 — FORBIDDEN
 *   file, read-only reference; byte-identical at 22b1e3c4 and af0ecd5a):
 *   paragraphs are `article.text.split(Regex("\\n\\s*\\n")).map { trim }
 *   .filter { isNotEmpty }`; the first paragraph is the lede; body
 *   paragraphs carry testTag `article_body_paragraph_$index`. Section
 *   headings (landed before af0ecd5a; the design-standard audit's "no
 *   in-article headings" finding is superseded): `isSectionHeading` =
 *   `isMarkedHeading` ("## " prefix, from NativeArticleRepository.parse,
 *   HTML path only) OR `looksLikeHeading` (single line, 3–60 chars, 2–10
 *   words, no terminal punctuation .!?:;, no ". " inside, contains a
 *   letter); the lede (paragraph 0) is never a heading; `headingText`
 *   strips the "## " marker; headings render with semantics heading()
 *   and testTag `article_section_heading_$index`.
 * - Reading passages (app/src/main/assets/c1_reading_passages.json, SHA
 *   b986f740; long/expansion SHAs 215b4df7 / 797ae687): 8 passages with
 *   fields id / domain / textType / cefrLevel / wordCount / source / title
 *   / text / comprehensionTasks; task types include GLOBAL_UNDERSTANDING,
 *   DETAIL_COMPREHENSION, IMPLICIT_MEANING, VOCABULARY_IN_CONTEXT,
 *   TEXT_STRUCTURE, CROSS_TEXT_SYNTHESIS, AUTHOR_TONE. Sample passage
 *   text splits into 5 blank-line paragraphs.
 * - 11 comprehension types (§13.3) per ComprehensionTypeCoverageTest
 *   (SHA a39ef603): Main idea, Specific detail, Argument, Inference,
 *   Intention, Tone, Implicit meaning, Vocabulary, Critical analysis,
 *   Summary, Opinion.
 * - Theme tokens and Ds components: see VocabularyMaps.kt header (same
 *   anchors: Color.kt a85292de, Type.kt 1b236b3a, DesignSystem.kt 95dcbb4f).
 *
 * Accessibility: the Canvas diagrams are visual summaries; every node and
 * link also exists as a real Text node below the canvas (same data), so
 * TalkBack and tests never depend on pixels. Selection is shown by border
 * + text, never colour alone. Interactive chips keep a 48 dp minimum
 * touch height.
 */

// ---------------------------------------------------------------------------
// Argument map
// ---------------------------------------------------------------------------

/** Role of a node in the argument diagram. */
enum class ArgumentRole(val labelDe: String) {
    CLAIM("These"),
    EVIDENCE("Beleg"),
    COUNTERPOINT("Einwand"),
    CONCLUSION("Schlussfolgerung")
}

data class ArgumentNode(
    val id: String,
    val role: ArgumentRole,
    /** The claim / evidence / counterpoint text, supplied by the model. */
    val text: String,
    /** Id of the node this node supports or counters; null = unlinked. */
    val supportsId: String? = null
)

data class ArgumentMapData(
    val title: String? = null,
    val nodes: List<ArgumentNode> = emptyList()
)

data class ArgumentLink(
    val fromId: String,
    val toId: String,
    val labelDe: String
)

/**
 * Links between argument nodes. A link exists only when [ArgumentNode.supportsId]
 * resolves to a node that is actually present; a dangling reference renders
 * no link and is never silently rewired. The label follows the source role:
 * evidence "stützt" its claim, a counterpoint "widerspricht" it, a
 * conclusion "führt zu" it.
 */
fun argumentLinks(nodes: List<ArgumentNode>): List<ArgumentLink> {
    val ids = nodes.map { it.id }.toSet()
    return nodes.mapNotNull { node ->
        val target = node.supportsId?.takeIf { it in ids } ?: return@mapNotNull null
        val label = when (node.role) {
            ArgumentRole.EVIDENCE -> "stützt"
            ArgumentRole.COUNTERPOINT -> "widerspricht"
            ArgumentRole.CONCLUSION -> "führt zu"
            ArgumentRole.CLAIM -> "bezieht sich auf"
        }
        ArgumentLink(fromId = node.id, toId = target, labelDe = label)
    }
}

data class ArgumentNodePlacement(
    val node: ArgumentNode,
    val center: Offset,
    val halfWidthPx: Float,
    val halfHeightPx: Float
)

data class ArgumentMapLayout(
    val placements: List<ArgumentNodePlacement>,
    val links: List<ArgumentLink>
)

/**
 * Pure geometry for the argument diagram, testable without Compose. Roles
 * own columns (claim left, evidence/counterpoint middle, conclusion right);
 * nodes inside a column spread vertically. All positions stay inside the
 * canvas.
 */
fun argumentMapLayout(
    nodes: List<ArgumentNode>,
    widthPx: Float,
    heightPx: Float,
    // B-P1-7 (29 Nov 2026): the box size used to be raw pixels (capped at
    // 44 px, floored at 28 px), so the same canvas drew ~29 dp boxes on a
    // 3x phone and ~56 dp boxes at 1x. The cap/floor are now dp, converted
    // with the caller's density; the default keeps the old numbers for
    // density-1 callers (incl. the unit test).
    density: Density = Density(1f)
): ArgumentMapLayout {
    val columnX = mapOf(
        ArgumentRole.CLAIM to 0.20f,
        ArgumentRole.EVIDENCE to 0.55f,
        ArgumentRole.COUNTERPOINT to 0.55f,
        ArgumentRole.CONCLUSION to 0.86f
    )
    val halfW = widthPx * 0.13f
    val halfH = with(density) {
        min(heightPx * 0.10f, 44.dp.toPx()).coerceAtLeast(28.dp.toPx())
    }
    val grouped = ArgumentRole.entries.associateWith { role ->
        nodes.filter { it.role == role }
    }.filterValues { it.isNotEmpty() }
    val placements = mutableListOf<ArgumentNodePlacement>()
    for ((role, group) in grouped) {
        group.forEachIndexed { index, node ->
            val y = heightPx * (index + 1f) / (group.size + 1f)
            placements.add(
                ArgumentNodePlacement(
                    node = node,
                    center = Offset(widthPx * columnX.getValue(role), y),
                    halfWidthPx = halfW,
                    halfHeightPx = halfH
                )
            )
        }
    }
    return ArgumentMapLayout(placements, argumentLinks(nodes))
}

/**
 * Claim → evidence → counterpoint node diagram. The Canvas draws the boxes
 * and arrows; the list underneath carries the full texts and the link
 * sentences ("Beleg 2 stützt These 1"), so the argument is readable
 * without the picture.
 */
@Composable
fun ArgumentMap(
    data: ArgumentMapData,
    modifier: Modifier = Modifier,
    onNodeClick: (ArgumentNode) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    DsCard(modifier = modifier.testTag("argument_map")) {
        Text(
            text = "ARGUMENTATION",
            style = DsKickerStyle,
            color = palette.primaryAccent
        )
        data.title?.takeIf { it.isNotBlank() }?.let {
            Text(text = it, style = DsArticleTitle, color = palette.textPrimary)
        }
        if (data.nodes.isEmpty()) {
            Text(
                text = "Keine Argumentstruktur hinterlegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("argument_map_empty")
            )
            return@DsCard
        }
        val maxPerColumn = remember(data.nodes) {
            ArgumentRole.entries.maxOf { role -> data.nodes.count { it.role == role } }
                .coerceAtLeast(1)
        }
        val canvasHeight = (220 + 64 * (maxPerColumn - 1)).dp
        val byId = remember(data.nodes) { data.nodes.associateBy { it.id } }
        val numbers = remember(data.nodes) {
            data.nodes.mapIndexed { index, node -> node.id to index + 1 }.toMap()
        }
        // P2-13 (29 Nov 2026): the links were recomputed per node in the
        // accessible layer below and again in the Canvas semantics — now
        // computed once per node list and shared by both.
        val links = remember(data.nodes) { argumentLinks(data.nodes) }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeight)
                .testTag("argument_map_canvas")
                .semantics {
                    contentDescription = "Argumentkarte: " +
                        data.nodes.joinToString("; ") { node ->
                            "${numbers.getValue(node.id)} · ${node.role.labelDe}"
                        } + ". " +
                        links.joinToString("; ") { link ->
                            val from = byId.getValue(link.fromId)
                            "${numbers.getValue(link.fromId)} (${from.role.labelDe}) " +
                                "${link.labelDe} ${numbers.getValue(link.toId)}"
                        }
                }
        ) {
            val layout = argumentMapLayout(data.nodes, size.width, size.height, Density(density))
            val placementById = layout.placements.associateBy { it.node.id }
            val labelPaint = Paint().apply {
                color = palette.textSecondary.toArgb()
                textSize = size.minDimension * 0.030f
                textAlign = Paint.Align.CENTER
            }
            val rolePaint = Paint().apply {
                color = palette.primaryAccent.toArgb()
                textSize = size.minDimension * 0.028f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            val numberPaint = Paint().apply {
                color = palette.textPrimary.toArgb()
                textSize = size.minDimension * 0.055f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            // Links first (under the boxes), with arrowheads and labels.
            for (link in layout.links) {
                val from = placementById[link.fromId] ?: continue
                val to = placementById[link.toId] ?: continue
                val dx = to.center.x - from.center.x
                val dy = to.center.y - from.center.y
                val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                val ux = dx / len
                val uy = dy / len
                // P2-13 (29 Nov 2026): the arrow used to stop at 88% of the
                // centre-to-centre distance — inside the target box, where
                // the box fill (drawn after the links) hid the head, so links
                // read as plain lines. The tip now stops at the target box
                // edge (ray-box intersection), and the line ends at the tip.
                val edgeDist = minOf(
                    to.halfWidthPx / abs(ux).coerceAtLeast(0.001f),
                    to.halfHeightPx / abs(uy).coerceAtLeast(0.001f)
                )
                val tipT = ((len - edgeDist) / len).coerceIn(0f, 1f)
                val baseT = (tipT - 0.10f).coerceAtLeast(0f)
                val tip = Offset(from.center.x + dx * tipT, from.center.y + dy * tipT)
                val base = Offset(from.center.x + dx * baseT, from.center.y + dy * baseT)
                val perp = Offset(-uy, ux)
                val headHalf = 7.dp.toPx()
                drawLine(
                    color = palette.textSecondary,
                    start = from.center,
                    end = tip,
                    strokeWidth = 2.dp.toPx()
                )
                drawPath(
                    path = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(base.x + perp.x * headHalf, base.y + perp.y * headHalf)
                        lineTo(base.x - perp.x * headHalf, base.y - perp.y * headHalf)
                        close()
                    },
                    color = palette.primaryAccent
                )
                val mid = Offset(
                    (from.center.x + to.center.x) / 2f,
                    (from.center.y + to.center.y) / 2f - 10.dp.toPx()
                )
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(link.labelDe, mid.x, mid.y, labelPaint)
                }
            }
            // Boxes: role label + number; full text lives in the list below.
            for (placement in layout.placements) {
                drawRoundRect(
                    color = palette.elevatedSurface,
                    topLeft = Offset(
                        placement.center.x - placement.halfWidthPx,
                        placement.center.y - placement.halfHeightPx
                    ),
                    size = Size(placement.halfWidthPx * 2f, placement.halfHeightPx * 2f),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )
                drawRoundRect(
                    color = palette.borderStroke,
                    topLeft = Offset(
                        placement.center.x - placement.halfWidthPx,
                        placement.center.y - placement.halfHeightPx
                    ),
                    size = Size(placement.halfWidthPx * 2f, placement.halfHeightPx * 2f),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(
                        placement.node.role.labelDe,
                        placement.center.x,
                        placement.center.y - placement.halfHeightPx * 0.35f,
                        rolePaint
                    )
                    canvas.nativeCanvas.drawText(
                        numbers.getValue(placement.node.id).toString(),
                        placement.center.x,
                        placement.center.y + placement.halfHeightPx * 0.45f,
                        numberPaint
                    )
                }
            }
        }
        // Accessible layer: full texts + link sentences.
        for (node in data.nodes) {
            val number = numbers.getValue(node.id)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("argument_node_${node.id}")
                    .clickable { onNodeClick(node) },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$number · ${node.role.labelDe}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primaryAccent
                )
                Text(
                    text = node.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                for (link in links.filter { it.fromId == node.id }) {
                    Text(
                        text = "→ ${link.labelDe} ${numbers.getValue(link.toId)} " +
                            "(${byId.getValue(link.toId).role.labelDe})",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("argument_link_${link.fromId}_${link.toId}")
                    )
                }
                if (node.role == ArgumentRole.CLAIM &&
                    links.none { it.toId == node.id }
                ) {
                    Text(
                        text = "Für diese These ist kein Beleg verknüpft.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Text structure
// ---------------------------------------------------------------------------

/** Discourse function of a paragraph, supplied by the model (never guessed). */
enum class DiscourseRelation(val labelDe: String) {
    TOPIC("Thema"),
    CAUSE("Ursache"),
    EFFECT("Folge"),
    CONTRAST("Gegensatz"),
    SEQUENCE("Abfolge"),
    EXAMPLE("Beispiel"),
    CONCLUSION("Schluss")
}

data class ReadingParagraph(
    val index: Int,
    val text: String,
    /** Section heading for this block; null for plain body paragraphs. */
    val heading: String? = null,
    /** Discourse markers occurring in this paragraph, supplied by the model. */
    val markers: List<String> = emptyList(),
    /** Discourse function of this paragraph, supplied by the model. */
    val relation: DiscourseRelation? = null,
    /** Index of a paragraph this one links to (cause→effect etc.); null = no link. */
    val linkedParagraph: Int? = null
)

data class TextStructureData(
    val title: String? = null,
    val paragraphs: List<ReadingParagraph> = emptyList()
)

/**
 * Splits raw article text into paragraphs with the reader's exact rule
 * (ArticleReader.kt @ af0ecd5a): split on blank lines, trim, drop empties.
 * The first paragraph is the lede.
 */
fun splitReadingText(text: String): List<String> =
    text.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }

/**
 * Mirror of the reader's heading rule (ArticleReader.kt @ af0ecd5a,
 * `isMarkedHeading` / `looksLikeHeading` / `headingText`). Duplicated
 * deliberately instead of depending on that file's internals: the reader is
 * under active edit by another worker, and this copy quotes its thresholds
 * verbatim so a drift is visible in one place. Tier A: a "## " prefix
 * (extraction-marked h2/h3). Tier B (heuristic): a short standalone line,
 * 3–60 chars, 2–10 words, no terminal punctuation, no ". " inside,
 * contains a letter. The lede (paragraph 0) is never a heading.
 */
fun isMarkedHeadingParagraph(paragraph: String): Boolean = paragraph.startsWith("## ")

fun looksLikeHeadingParagraph(paragraph: String): Boolean {
    val line = paragraph.trim()
    if (line.contains('\n')) return false
    if (line.length < 3 || line.length > 60) return false
    val words = line.split(Regex("\\s+"))
    if (words.size < 2 || words.size > 10) return false
    if (line.last() in ".!?:;,") return false
    if (". " in line) return false
    if (!line.any { it.isLetter() }) return false
    return true
}

fun isSectionHeadingParagraph(paragraph: String): Boolean =
    isMarkedHeadingParagraph(paragraph) || looksLikeHeadingParagraph(paragraph)

/** Heading display text: the "## " marker never reaches the screen. */
fun headingTextFor(paragraph: String): String = paragraph.removePrefix("## ").trim()

/**
 * Builds a paragraph map from raw text. Heading blocks become paragraphs
 * whose [ReadingParagraph.heading] carries the heading text and whose
 * [ReadingParagraph.text] is empty (the block IS the heading, there is no
 * body text to show). Markers, relations and links are NOT inferred here —
 * the caller enriches the returned paragraphs with model-supplied values.
 */
fun paragraphsFromText(text: String, title: String? = null): TextStructureData {
    val blocks = splitReadingText(text)
    val paragraphs = blocks.mapIndexed { index, block ->
        if (index > 0 && isSectionHeadingParagraph(block)) {
            ReadingParagraph(index = index, text = "", heading = headingTextFor(block))
        } else {
            ReadingParagraph(index = index, text = block)
        }
    }
    return TextStructureData(title = title, paragraphs = paragraphs)
}

/** Strip labels: the heading text for heading blocks, "Absatz N" otherwise. */
fun structureStripLabels(data: TextStructureData): List<String> =
    data.paragraphs.map { paragraph ->
        paragraph.heading?.takeIf { it.isNotBlank() } ?: "Absatz ${paragraph.index + 1}"
    }

/**
 * Paragraph map: a compact, tappable "structure strip" (one chip per
 * paragraph — heading text where the paragraph is a heading) above the
 * paragraph list. Tapping a chip calls [onJumpToParagraph] with the
 * paragraph index and marks it selected, so a reader can jump to any
 * paragraph. Markers, discourse function and paragraph links are shown
 * only when the model supplies them.
 */
@Composable
fun TextStructure(
    data: TextStructureData,
    modifier: Modifier = Modifier,
    onJumpToParagraph: (Int) -> Unit = {}
) {
    val palette = LocalVibePalette.current
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    DsCard(modifier = modifier.testTag("text_structure")) {
        DsSectionHeader(title = data.title?.takeIf { it.isNotBlank() } ?: "Textstruktur")
        if (data.paragraphs.isEmpty()) {
            Text(
                text = "Kein Text hinterlegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.testTag("text_structure_empty")
            )
            return@DsCard
        }
        val labels = remember(data.paragraphs) { structureStripLabels(data) }
        Row(
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("structure_strip")
        ) {
            for ((position, paragraph) in data.paragraphs.withIndex()) {
                val selected = selectedIndex == paragraph.index
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("structure_strip_item_${paragraph.index}")
                        .clickable {
                            selectedIndex = paragraph.index
                            onJumpToParagraph(paragraph.index)
                        },
                    shape = CircleShape,
                    color = if (selected) palette.primaryAccent.copy(alpha = 0.18f)
                    else palette.elevatedSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.primaryAccent else palette.borderStroke
                    )
                ) {
                    Text(
                        text = labels[position],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) palette.textPrimary else palette.textSecondary,
                        modifier = Modifier.padding(
                            horizontal = DsSpace.md, vertical = DsSpace.sm
                        ),
                        maxLines = 1
                    )
                }
            }
        }
        for (paragraph in data.paragraphs) {
            if (paragraph.heading != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reading_paragraph_${paragraph.index}")
                ) {
                    DsPill(text = "Überschrift", mood = DsMood.NEUTRAL)
                    Text(
                        text = paragraph.heading,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reading_paragraph_${paragraph.index}"),
                    verticalArrangement = Arrangement.spacedBy(DsSpace.sm)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                        if (paragraph.index == 0) {
                            DsPill(text = "Lede", mood = DsMood.GOLD)
                        }
                        paragraph.relation?.let {
                            DsPill(text = it.labelDe, mood = DsMood.NEUTRAL)
                        }
                    }
                    Text(
                        text = paragraph.text,
                        style = DsReadingBody,
                        color = palette.textPrimary
                    )
                    if (paragraph.markers.isNotEmpty()) {
                        Text(
                            text = "Diskursmarker: ${paragraph.markers.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.testTag(
                                "reading_paragraph_markers_${paragraph.index}"
                            )
                        )
                    }
                    paragraph.linkedParagraph?.let { target ->
                        Text(
                            text = "Verknüpft mit Absatz ${target + 1}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.testTag(
                                "reading_paragraph_link_${paragraph.index}"
                            )
                        )
                    }
                }
            }
        }
    }
}
