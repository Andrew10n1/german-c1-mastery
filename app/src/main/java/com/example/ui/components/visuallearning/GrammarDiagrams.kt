package com.example.ui.components.visuallearning

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.GrammarRole
import com.example.ui.components.grammarRoleColor
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsArticleTitle
import com.example.ui.theme.DsReadingBody
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import com.example.ui.theme.Motion
import com.example.ui.theme.reducedDuration

/**
 * Grammar visual-learning library — data-driven sentence diagrams, clause
 * structures and before/after transformations (MASTER-SPEC §18.3/§18.4:
 * "Authentic example, visual explanation, structure, comparison" and
 * "Sentence diagrams, highlighted structures, before/after, transformation,
 * comparison, spatial explanation, color coding").
 *
 * Design rules, all deliberate:
 * - Every composable here is driven by the plain data classes below. No
 *   lesson content is hard-coded: callers pass annotated sentences built
 *   from curriculum data (the 16 §18.1 topics are enumerated in
 *   [GrammarTopic]; a lesson wires one topic id to one model).
 * - Role colours are NOT re-invented here. They are the repo's single
 *   source of truth, [grammarRoleColor] from `ImprintRepoDiagrams.kt`
 *   (SUBJEKT #9EC1FF, PRAEDIKAT amber #E8A33D, OBJEKT #FFB4A2,
 *   ANGABE #8FE3B0, KONNEKTOR #FFD479, NOMINALSTIL #D7B4FF), so this
 *   library can never drift away from `SentenceSurgeryVisualCard` /
 *   `GrammarHighlight` / `GrammarRoleLegend`.
 * - Colour is never the only signal: every coloured word also carries its
 *   role label as text, every changed element also carries a "Geändert"
 *   badge and a border, and every clause also carries a text label.
 * - Motion: there are NO infinite animations in this file (the infinite
 *   1300 ms pulse in `NominalTransformDiagram` is what makes
 *   `ReusableLessonRolesTest` need a frozen test clock and causes
 *   AppNotIdleException in full-suite runs). The only animation is a
 *   finite `animateColorAsState` highlight fade, routed through
 *   [Motion.reducedDuration] so [LocalReducedMotion] collapses it to
 *   0 ms. Reduced motion therefore shows the final state instantly.
 * - This package (`...ui.components.visuallearning`) is intentionally
 *   separate from `...ui.components`, which already owns the lesson-role
 *   wrappers `SentenceBuilder` (delegates to `InteractiveClauseSnapCard`)
 *   and `SentenceTransformation` (delegates to `SentenceSurgeryVisualCard`).
 *   Nothing here replaces or edits those roles; the integration worker
 *   decides where these new, standalone visuals are wired in.
 */

// ---------------------------------------------------------------------------
// Data model — plain data, no Compose, no lesson content.
// ---------------------------------------------------------------------------

/** The 16 grammar topics of MASTER-SPEC §18.1. */
enum class GrammarTopic(val id: String, val labelDe: String) {
    WORD_ORDER("word-order", "Wortstellung"),
    NEBENSAETZE("nebensaetze", "Nebensätze"),
    RELATIVSAETZE("relativsaetze", "Relativsätze"),
    KONJUNKTIV_I("konjunktiv-i", "Konjunktiv I"),
    KONJUNKTIV_II("konjunktiv-ii", "Konjunktiv II"),
    PASSIV("passiv", "Passiv"),
    NOMINALISIERUNG("nominalisierung", "Nominalisierung"),
    PARTIZIPIALKONSTRUKTIONEN("partizipialkonstruktionen", "Partizipialkonstruktionen"),
    PRAEPOSITIONEN("praepositionen", "Präpositionen"),
    VERBEN_MIT_PRAEPOSITIONEN("verben-mit-praepositionen", "Verben mit Präpositionen"),
    ADJEKTIVDEKLINATION("adjektivdeklination", "Adjektivdeklination"),
    KONNEKTOREN("konnektoren", "Konnektoren"),
    TEMPORALE_STRUKTUREN("temporale-strukturen", "Temporale Strukturen"),
    KAUSALE_STRUKTUREN("kausale-strukturen", "Kausale Strukturen"),
    MODAL_EXPRESSIONS("modal-expressions", "Modale Ausdrücke"),
    IDIOMATIC_CONSTRUCTIONS("idiomatic-constructions", "Idiomatische Konstruktionen")
}

/** Where the finite verb sits — the single most teachable fact of German word order. */
enum class VerbPosition(val labelDe: String, val explanationDe: String) {
    V2(
        "Verb · Position 2",
        "Das finite Verb steht an zweiter Stelle (V2). Das Vorfeld davor kann fast alles sein."
    ),
    VERB_FINAL(
        "Verb · Endstellung",
        "Das finite Verb steht am Satzende — das Zeichen eines Nebensatzes."
    ),
    VERB_FIRST(
        "Verb · Position 1",
        "Das finite Verb steht an erster Stelle — Frage oder Imperativ."
    )
}

enum class ClauseKind(val labelDe: String) {
    MAIN("Hauptsatz"),
    SUBORDINATE("Nebensatz"),
    RELATIVE("Relativsatz")
}

enum class Voice(val labelDe: String) {
    ACTIVE("Aktiv"),
    PASSIVE("Passiv")
}

enum class Mood(val labelDe: String) {
    INDICATIVE("Indikativ"),
    KONJUNKTIV_I("Konjunktiv I"),
    KONJUNKTIV_II("Konjunktiv II")
}

/**
 * One word (or multi-word chunk, e.g. "hat … gelesen" is two chunks) with
 * its grammatical role. [isFiniteVerb] marks the finite verb so the
 * verb-position marker can point at it; [note] is an optional per-word
 * teaching note, e.g. "Relativpronomen" or "trennbares Präfix".
 */
data class DiagramWord(
    val text: String,
    val role: GrammarRole,
    val isFiniteVerb: Boolean = false,
    val note: String? = null
)

/** One clause: a labelled, bracketed block of [DiagramWord]s. */
data class DiagramClause(
    val kind: ClauseKind,
    val words: List<DiagramWord>,
    val verbPosition: VerbPosition,
    /** Free-form teaching note for this clause, e.g. "Relativpronomen „die“ leitet ein". */
    val note: String? = null
)

/** A whole sentence as an ordered list of clauses (usually one or two). */
data class AnnotatedSentence(
    val clauses: List<DiagramClause>,
    val title: String? = null
) {
    companion object {
        fun singleClause(
            words: List<DiagramWord>,
            verbPosition: VerbPosition,
            kind: ClauseKind = ClauseKind.MAIN,
            note: String? = null,
            title: String? = null
        ) = AnnotatedSentence(
            clauses = listOf(DiagramClause(kind, words, verbPosition, note)),
            title = title
        )
    }

    /** Flat word list, in reading order — used by [TransformationCompare]. */
    val flatWords: List<DiagramWord> get() = clauses.flatMap { it.words }
}

/**
 * Clause-structure model: the sentence plus the voice/mood markers that
 * describe it. [voice] and [mood] are always shown as labelled chips, so
 * a passive or Konjunktiv sentence is recognisable without colour.
 */
data class ClauseStructureModel(
    val sentence: AnnotatedSentence,
    val voice: Voice = Voice.ACTIVE,
    val mood: Mood = Mood.INDICATIVE,
    val explanation: String? = null
)

/**
 * A before/after transformation pair. [changedBeforeTexts] /
 * [changedAfterTexts] name the word texts that change (matched by exact
 * text, so the caller — not this library — decides what counts as
 * "changed"). Changed words are highlighted with colour AND a "Geändert"
 * badge AND a border; unchanged words are rendered dimmed-neutral.
 */
data class TransformationPair(
    val label: String,
    val rule: String,
    val before: AnnotatedSentence,
    val after: AnnotatedSentence,
    val changedBeforeTexts: Set<String> = emptySet(),
    val changedAfterTexts: Set<String> = emptySet()
) {
    /** Human-readable "was sich ändert" summary, e.g. "wird → würde". */
    val changeSummary: String
        get() {
            val beforePart = changedBeforeTexts.joinToString(" + ")
            val afterPart = changedAfterTexts.joinToString(" + ")
            return if (beforePart.isEmpty() && afterPart.isEmpty()) "" else "$beforePart → $afterPart"
        }
}

// ---------------------------------------------------------------------------
// SentenceDiagram — colour-coded roles, clause brackets, verb-position
// markers, conjunction highlighting.
// ---------------------------------------------------------------------------

/**
 * Renders [sentence] as bracketed clause blocks. Each clause gets:
 * - a drawn bracket above its words with a text label (kind + verb position),
 * - every word in its [grammarRoleColor] with its role label printed
 *   underneath (never colour alone),
 * - a position number above every word, so V2 / verb-final is countable,
 *   with the finite verb's number picked out in amber,
 * - conjunctions (role KONNEKTOR) as amber pills with a "Konnektor" label.
 *
 * Test tags: `grammar_diagram`, `grammar_diagram_clause_<index>`,
 * `grammar_diagram_word_<flatIndex>`, `grammar_diagram_verb_marker`.
 */
@Composable
fun SentenceDiagram(
    sentence: AnnotatedSentence,
    modifier: Modifier = Modifier,
    showLegend: Boolean = true,
    showPositionNumbers: Boolean = true
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("grammar_diagram")
            .semantics { contentDescription = "Satzdiagramm" },
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            sentence.title?.let {
                Text(
                    text = it,
                    style = DsArticleTitle,
                    color = palette.textPrimary
                )
            }
            var flatIndex = 0
            sentence.clauses.forEachIndexed { clauseIndex, clause ->
                DiagramClauseBlock(
                    clause = clause,
                    clauseIndex = clauseIndex,
                    flatStartIndex = flatIndex,
                    showPositionNumbers = showPositionNumbers,
                    modifier = Modifier.testTag("grammar_diagram_clause_$clauseIndex")
                )
                flatIndex += clause.words.size
            }
            if (showLegend) {
                GrammarRoleKey(
                    roles = sentence.flatWords.map { it.role }.distinct(),
                    modifier = Modifier.testTag("grammar_diagram_legend")
                )
            }
        }
    }
}

@Composable
private fun DiagramClauseBlock(
    clause: DiagramClause,
    clauseIndex: Int,
    flatStartIndex: Int,
    showPositionNumbers: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Bracket label row: kind + verb position as text (not colour alone).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = DsShape.pill,
                color = palette.primaryAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f))
            ) {
                Text(
                    text = clause.kind.labelDe,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = clause.verbPosition.labelDe,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary
            )
        }
        // Drawn bracket: horizontal line with end ticks, spanning the clause.
        ClauseBracket(color = palette.textSecondary)
        // Words, each with position number / word / role label stacked.
        DiagramWordFlow(
            words = clause.words,
            flatStartIndex = flatStartIndex,
            showPositionNumbers = showPositionNumbers
        )
        Text(
            text = clause.verbPosition.explanationDe,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        clause.note?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
        }
    }
}

/** A ┌───────┐ bracket drawn above a clause's words. */
@Composable
private fun ClauseBracket(color: Color, modifier: Modifier = Modifier) {
    val bracketColor = color
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val y = size.height - 1.dp.toPx()
        val tick = 6.dp.toPx()
        drawLine(bracketColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(0f, y), Offset(0f, y - tick), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(size.width, y), Offset(size.width, y - tick), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagramWordFlow(
    words: List<DiagramWord>,
    flatStartIndex: Int,
    showPositionNumbers: Boolean
) {
    val palette = LocalVibePalette.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        words.forEachIndexed { index, word ->
            val roleColor = grammarRoleColor(word.role)
            val isConjunction = word.role == GrammarRole.KONNEKTOR
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .testTag("grammar_diagram_word_${flatStartIndex + index}")
                    .semantics {
                        contentDescription =
                            "Wort ${flatStartIndex + index + 1}: ${word.text}, Rolle: ${word.role.labelDe}" +
                                if (word.isFiniteVerb) ", finites Verb" else ""
                    }
            ) {
                if (showPositionNumbers) {
                    Text(
                        text = "${flatStartIndex + index + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (word.isFiniteVerb) palette.primaryAccent else palette.textSecondary
                    )
                }
                if (isConjunction) {
                    Surface(
                        shape = DsShape.pill,
                        color = palette.primaryAccent,
                        border = BorderStroke(1.dp, palette.primaryAccent)
                    ) {
                        Text(
                            text = word.text,
                            style = DsReadingBody.copy(fontWeight = FontWeight.Bold),
                            color = palette.onPrimaryAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = word.text,
                        style = DsReadingBody.copy(fontWeight = if (word.isFiniteVerb) FontWeight.Bold else FontWeight.Normal),
                        color = roleColor
                    )
                }
                // Role label under every word: colour is never the only signal.
                Text(
                    text = word.role.labelDe,
                    style = MaterialTheme.typography.labelSmall,
                    color = roleColor
                )
                if (word.isFiniteVerb) {
                    Text(
                        text = "VERB",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent,
                        modifier = Modifier.testTag("grammar_diagram_verb_marker")
                    )
                }
                word.note?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// GrammarRoleKey — the legend. Named "Key" (not "Legend") to avoid confusion
// with the existing GrammarRoleLegend role in ...ui.components.
// ---------------------------------------------------------------------------

/** Legend chips: coloured dot + role label text for each role in use. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrammarRoleKey(
    roles: List<GrammarRole>,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        roles.forEach { role ->
            val color = grammarRoleColor(role)
            Surface(
                shape = DsShape.pill,
                color = palette.elevatedSurface,
                border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .semantics { contentDescription = "Rolle: ${role.labelDe}" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(color, DsShape.pill)
                    )
                    Text(
                        text = role.labelDe,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// ClauseStructure — main vs subordinate vs relative clause, Konjunktiv I/II
// and passive markers.
// ---------------------------------------------------------------------------

/**
 * Renders [model]: voice and mood as labelled marker chips first (Passiv /
 * Konjunktiv I / Konjunktiv II are text, with a distinct border and label —
 * never colour alone), then the sentence as [SentenceDiagram] clause blocks,
 * then the optional explanation.
 *
 * Test tags: `grammar_clause_structure`, `grammar_clause_voice_<AKTIV|PASSIV>`,
 * `grammar_clause_mood_<INDIKATIV|KONJUNKTIV_I|KONJUNKTIV_II>`.
 */
@Composable
fun ClauseStructure(
    model: ClauseStructureModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("grammar_clause_structure")
            .semantics { contentDescription = "Satzstruktur: ${model.voice.labelDe}, ${model.mood.labelDe}" },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MarkerChip(
                label = model.voice.labelDe,
                color = if (model.voice == Voice.PASSIVE) palette.goldAccent else palette.tertiaryAccent,
                filled = model.voice == Voice.PASSIVE,
                testTag = "grammar_clause_voice_${model.voice.name}"
            )
            MarkerChip(
                label = model.mood.labelDe,
                color = when (model.mood) {
                    Mood.INDICATIVE -> palette.tertiaryAccent
                    Mood.KONJUNKTIV_I -> palette.secondaryAccent
                    Mood.KONJUNKTIV_II -> palette.primaryAccent
                },
                filled = model.mood != Mood.INDICATIVE,
                testTag = "grammar_clause_mood_${model.mood.name}"
            )
        }
        SentenceDiagram(sentence = model.sentence, showLegend = true)
        model.explanation?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
private fun MarkerChip(label: String, color: Color, filled: Boolean, testTag: String) {
    val palette = LocalVibePalette.current
    Surface(
        shape = DsShape.pill,
        color = if (filled) color.copy(alpha = 0.18f) else palette.elevatedSurface,
        border = BorderStroke(if (filled) 1.5.dp else 1.dp, color)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (filled) color else palette.textSecondary,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag(testTag)
                .semantics { contentDescription = "Markierung: $label" }
        )
    }
}

// ---------------------------------------------------------------------------
// TransformationCompare — before/after with the changed element highlighted.
// ---------------------------------------------------------------------------

/**
 * Renders [pair] as two labelled sentence blocks ("Vorher" / "Nachher")
 * joined by an arrow carrying the rule. Words listed in
 * [TransformationPair.changedBeforeTexts] / `changedAfterTexts` are
 * highlighted with an amber background AND a "Geändert" badge AND a
 * border; unchanged words stay in their role colour at reduced emphasis.
 * A "Was sich ändert" summary line names the change in words, so the
 * difference is readable even with colour switched off.
 *
 * Test tags: `grammar_transform`, `grammar_transform_before`,
 * `grammar_transform_after`, `grammar_transform_changed_after_<index>`,
 * `grammar_transform_summary`.
 */
@Composable
fun TransformationCompare(
    pair: TransformationPair,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    // Finite highlight fade only; under reduced motion it is instant.
    val highlightAlpha by animateColorAsState(
        targetValue = palette.primaryAccent.copy(alpha = 0.20f),
        animationSpec = tween(durationMillis = reducedDuration(reducedMotion, Motion.FEEDBACK_MS)),
        label = "transformHighlight"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("grammar_transform")
            .semantics { contentDescription = "Umformung: ${pair.label}" },
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = pair.label, style = DsArticleTitle, color = palette.textPrimary)
            Text(text = pair.rule, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)

            Text(
                text = "VORHER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            AnnotatedSentenceLine(
                sentence = pair.before,
                changedTexts = pair.changedBeforeTexts,
                highlightColor = highlightAlpha,
                sideTestTag = "grammar_transform_before",
                changedTestTagPrefix = "grammar_transform_changed_before"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "wird zu",
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = pair.rule,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryAccent
                )
            }

            Text(
                text = "NACHHER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            AnnotatedSentenceLine(
                sentence = pair.after,
                changedTexts = pair.changedAfterTexts,
                highlightColor = highlightAlpha,
                sideTestTag = "grammar_transform_after",
                changedTestTagPrefix = "grammar_transform_changed_after"
            )

            if (pair.changeSummary.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                    color = palette.primaryAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Was sich ändert: ${pair.changeSummary}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        modifier = Modifier
                            .padding(10.dp)
                            .testTag("grammar_transform_summary")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnnotatedSentenceLine(
    sentence: AnnotatedSentence,
    changedTexts: Set<String>,
    highlightColor: Color,
    sideTestTag: String,
    changedTestTagPrefix: String
) {
    val palette = LocalVibePalette.current
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(sideTestTag),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sentence.flatWords.forEachIndexed { index, word ->
            val changed = word.text in changedTexts
            val roleColor = grammarRoleColor(word.role)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                    color = if (changed) highlightColor else Color.Transparent,
                    border = if (changed) BorderStroke(1.5.dp, palette.primaryAccent) else null
                ) {
                    Text(
                        text = word.text,
                        style = DsReadingBody.copy(
                            fontWeight = if (changed || word.isFiniteVerb) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = roleColor,
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .then(
                                if (changed) {
                                    Modifier
                                        .testTag("${changedTestTagPrefix}_$index")
                                        .semantics { contentDescription = "Geändert: ${word.text}, Rolle: ${word.role.labelDe}" }
                                } else {
                                    Modifier.semantics {
                                        contentDescription = "${word.text}, Rolle: ${word.role.labelDe}"
                                    }
                                }
                            )
                    )
                }
                if (changed) {
                    Text(
                        text = "Geändert",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                } else {
                    Text(
                        text = word.role.labelDe,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}
