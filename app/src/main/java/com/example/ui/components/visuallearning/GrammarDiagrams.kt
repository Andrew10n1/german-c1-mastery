package com.example.ui.components.visuallearning

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
 *   AppNotIdleException in full-suite runs). The animations are finite
 *   only: the `animateColorAsState` highlight fade in
 *   [TransformationCompare] and, in the §3.3 visualisations below,
 *   finite `AnimatedContent` transforms (a clause order changing, a
 *   focus shifting, a form morphing) plus one `animateFloatAsState`
 *   register marker — every one routed through
 *   [Motion.reducedDuration] with [LocalReducedMotion] read once per
 *   function, so reduced motion shows the final state instantly.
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

// ---------------------------------------------------------------------------
// Directive §3.3 visualisations (29 Nov 2026, worker W3) — GRAMMAR IS A
// DIAGRAM. Each pattern below is an interactive instrument, not a page of
// rules: the German sentence is the centrepiece (large, serif); the diagram
// serves the sentence; the learner touches the structure (tap a part to
// isolate it, toggle reality/hypothetical, reveal step by step).
//
// Content rule (same as the rest of this library): every model is plain
// data supplied by the caller from curriculum data — except
// [konjunktivIiForkDefault], whose two sentences are verbatim from the
// governing directive §3.3, so the default is quoted content, not
// invented content. No other example sentence is hard-coded here.
// Motion rule: every animation is finite, shows a linguistic
// transformation, and routes through [reducedDuration] with
// [LocalReducedMotion] read once per function — under reduced motion the
// end state renders instantly. There are no infinite animations in this
// file.
// ---------------------------------------------------------------------------

/** ContentTransform for a linguistic change: the new form slides in from the direction of the change. */
private fun AnimatedContentTransitionScope<*>.grammarTransform(reducedMotion: Boolean): ContentTransform {
    val ms = reducedDuration(reducedMotion, Motion.LAYOUT_MS)
    return (slideInHorizontally(animationSpec = tween(durationMillis = ms)) { it / 3 } +
        fadeIn(animationSpec = tween(durationMillis = ms))) togetherWith
        (slideOutHorizontally(animationSpec = tween(durationMillis = ms)) { -it / 3 } +
            fadeOut(animationSpec = tween(durationMillis = ms)))
}

/** One tappable word chip: role colour + role label, amber border when emphasised, dimmed when another part is isolated. */
@Composable
private fun DiagramWordChip(
    word: DiagramWord,
    dimmed: Boolean,
    emphasised: Boolean,
    onClick: (() -> Unit)?,
    testTag: String
) {
    val palette = LocalVibePalette.current
    val roleColor = grammarRoleColor(word.role)
    val content: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = word.text,
                style = DsReadingBody.copy(
                    fontWeight = if (emphasised || word.isFiniteVerb) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (emphasised) palette.primaryAccent else roleColor
            )
            Text(
                text = word.role.labelDe,
                style = MaterialTheme.typography.labelSmall,
                color = roleColor
            )
            if (word.isFiniteVerb) {
                Text(
                    text = "VERB",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryAccent
                )
            }
        }
    }
    val chipModifier = Modifier
        .alpha(if (dimmed) 0.75f else 1f)
        .testTag(testTag)
        .semantics {
            contentDescription = "${word.text}, Rolle: ${word.role.labelDe}" +
                if (word.isFiniteVerb) ", finites Verb" else "" +
                    if (emphasised) ", hervorgehoben" else ""
        }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = chipModifier,
            shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
            color = if (emphasised) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
            border = BorderStroke(
                if (emphasised) 1.5.dp else 1.dp,
                if (emphasised) palette.primaryAccent else palette.borderStroke
            )
        ) { content() }
    } else {
        Surface(
            modifier = chipModifier,
            shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
            color = if (emphasised) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
            border = BorderStroke(
                if (emphasised) 1.5.dp else 1.dp,
                if (emphasised) palette.primaryAccent else palette.borderStroke
            )
        ) { content() }
    }
}

/** Two-option toggle (e.g. Realität / Hypothetisch, Aktiv / Passiv): text + border, never colour alone. */
@Composable
private fun TwoWayToggle(
    firstLabel: String,
    secondLabel: String,
    firstSelected: Boolean,
    onSelectFirst: () -> Unit,
    onSelectSecond: () -> Unit,
    firstTestTag: String,
    secondTestTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TogglePill(
            label = firstLabel,
            selected = firstSelected,
            onClick = onSelectFirst,
            testTag = firstTestTag
        )
        TogglePill(
            label = secondLabel,
            selected = !firstSelected,
            onClick = onSelectSecond,
            testTag = secondTestTag
        )
    }
}

@Composable
private fun TogglePill(label: String, selected: Boolean, onClick: () -> Unit, testTag: String) {
    val palette = LocalVibePalette.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = label
                stateDescription = if (selected) "ausgewählt" else "nicht ausgewählt"
            },
        shape = DsShape.pill,
        color = if (selected) palette.primaryAccent.copy(alpha = 0.18f) else palette.elevatedSurface,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) palette.primaryAccent else palette.borderStroke
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (selected) palette.primaryAccent else palette.textSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

/**
 * Progressive reveal, step by step: the learner uncovers the structure one
 * labelled step at a time instead of receiving the whole diagram at once.
 * Dots + "Schritt X von N" + Zurück/Weiter; the caller decides what each
 * step reveals. The step labels are text, so the progression is readable
 * without colour or motion.
 */
@Composable
private fun RevealStepper(
    steps: List<String>,
    current: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Column(modifier = modifier.testTag("grammar_reveal_stepper"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Schritt ${current + 1} von ${steps.size}: ${steps[current]}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                steps.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .size(if (i == current) 10.dp else 8.dp)
                            .background(
                                if (i <= current) palette.primaryAccent else palette.borderStroke,
                                DsShape.pill
                            )
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (current > 0) {
                Surface(
                    onClick = { onStep(current - 1) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = DsShape.pill,
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, palette.borderStroke)
                ) {
                    Text(
                        text = "Zurück",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            if (current < steps.lastIndex) {
                Surface(
                    onClick = { onStep(current + 1) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = DsShape.pill,
                    color = palette.primaryAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, palette.primaryAccent)
                ) {
                    Text(
                        text = "Weiter",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Konjunktiv II — reality-vs-hypothetical fork (directive §3.3).
// ---------------------------------------------------------------------------

enum class KonjunktivBranch { REALITY, HYPOTHETICAL }

enum class ForkPart { CONDITION, CONSEQUENCE }

/**
 * The Konjunktiv II fork. The two sentences are the directive's own
 * verbatim pair — reality against hypothetical — with the condition and
 * the hypothetical consequence as structurally separate, labelled blocks
 * on the hypothetical track. The learner sees which part is the
 * condition and which is the consequence without reading an explanation
 * first: the fork drawing splits one line into two tracks, each block
 * carries its label as text, and tapping a block isolates it.
 */
data class KonjunktivIiForkModel(
    val realitySentence: String,
    val conditionText: String,
    val consequenceText: String,
    val realityLabel: String = "Realität",
    val hypotheticalLabel: String = "Hypothetische Situation",
    val conditionLabel: String = "Bedingung",
    val consequenceLabel: String = "Hypothetische Folge"
)

/** Verbatim from directive §3.3 — quoted content, not invented content. */
fun konjunktivIiForkDefault(): KonjunktivIiForkModel = KonjunktivIiForkModel(
    realitySentence = "Ich habe keine Zeit.",
    conditionText = "Wenn ich Zeit hätte",
    consequenceText = "würde ich mitkommen."
)

/**
 * Two tracks, one fork. Toggle switches which track is in focus (the other
 * dims); tapping the condition or the consequence isolates that block;
 * progressive reveal walks Realität → Gabelung → Bedingung → Folge.
 *
 * Test tags: `konjunktiv_fork`, `konjunktiv_toggle_reality`,
 * `konjunktiv_toggle_hypothetical`, `konjunktiv_reality`,
 * `konjunktiv_condition`, `konjunktiv_consequence`.
 */
@Composable
fun KonjunktivIiFork(
    model: KonjunktivIiForkModel = konjunktivIiForkDefault(),
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var branch by rememberSaveable { mutableStateOf(KonjunktivBranch.REALITY) }
    var isolated by rememberSaveable { mutableStateOf<ForkPart?>(null) }
    var revealed by rememberSaveable { mutableStateOf(0) }
    val steps = listOf(
        "Die Wirklichkeit: Was ist?",
        "Die Gabelung: Was wäre, wenn …?",
        "Die Bedingung: Was müsste anders sein?",
        "Die Folge: Was würde dann passieren?"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("konjunktiv_fork")
            .semantics { contentDescription = "Konjunktiv II: Wirklichkeit gegen Möglichkeit" },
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
            Text(text = "KONJUNKTIV II", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Wirklichkeit oder Möglichkeit?", style = DsArticleTitle, color = palette.textPrimary)
            TwoWayToggle(
                firstLabel = model.realityLabel,
                secondLabel = model.hypotheticalLabel,
                firstSelected = branch == KonjunktivBranch.REALITY,
                onSelectFirst = { branch = KonjunktivBranch.REALITY },
                onSelectSecond = { branch = KonjunktivBranch.HYPOTHETICAL },
                firstTestTag = "konjunktiv_toggle_reality",
                secondTestTag = "konjunktiv_toggle_hypothetical"
            )

            // Reality track — the single line that is actually true.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (branch == KonjunktivBranch.HYPOTHETICAL) 0.75f else 1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = model.realityLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                Text(
                    text = model.realitySentence,
                    style = DsArticleTitle,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("konjunktiv_reality")
                )
                if (branch == KonjunktivBranch.HYPOTHETICAL) {
                    Text(
                        text = "So ist es — nicht so, wie es sein könnte.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            if (revealed >= 1) {
                // The fork: one line splitting into two tracks.
                ForkDrawing(color = palette.primaryAccent)
                // Hypothetical track: condition and consequence as separate, labelled blocks.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (branch == KonjunktivBranch.REALITY) 0.75f else 1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = model.hypotheticalLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryAccent
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ForkBlock(
                            label = model.conditionLabel,
                            text = model.conditionText,
                            isolated = isolated == ForkPart.CONDITION,
                            dimmed = isolated == ForkPart.CONSEQUENCE,
                            emphasised = revealed >= 2,
                            onClick = { isolated = if (isolated == ForkPart.CONDITION) null else ForkPart.CONDITION },
                            testTag = "konjunktiv_condition",
                            modifier = Modifier.weight(1f)
                        )
                        ForkBlock(
                            label = model.consequenceLabel,
                            text = model.consequenceText,
                            isolated = isolated == ForkPart.CONSEQUENCE,
                            dimmed = isolated == ForkPart.CONDITION,
                            emphasised = revealed >= 3,
                            onClick = { isolated = if (isolated == ForkPart.CONSEQUENCE) null else ForkPart.CONSEQUENCE },
                            testTag = "konjunktiv_consequence",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = when (isolated) {
                            ForkPart.CONDITION -> "Die Bedingung steht im Konjunktiv II („hätte“) — sie ist nicht wahr."
                            ForkPart.CONSEQUENCE -> "Die Folge steht mit „würde“ — sie passiert nur, wenn die Bedingung gilt."
                            null -> "Tippe auf einen Baustein, um ihn allein zu sehen."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            RevealStepper(steps = steps, current = revealed, onStep = { revealed = it })
        }
    }
}

/** The fork itself: one horizontal line splitting into an upper and a lower track. */
@Composable
private fun ForkDrawing(color: Color, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val midY = size.height / 2f
        val splitX = size.width * 0.3f
        val stroke = 2.dp.toPx()
        drawLine(color, Offset(0f, midY), Offset(splitX, midY), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(splitX, midY), Offset(size.width, 4.dp.toPx()), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(splitX, midY), Offset(size.width, size.height - 4.dp.toPx()), strokeWidth = stroke, cap = StrokeCap.Round)
        // Arrowheads on both branches.
        val head = 8.dp.toPx()
        drawLine(color, Offset(size.width, 4.dp.toPx()), Offset(size.width - head, 4.dp.toPx() + head * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(size.width, size.height - 4.dp.toPx()), Offset(size.width - head, size.height - 4.dp.toPx() - head * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun ForkBlock(
    label: String,
    text: String,
    isolated: Boolean,
    dimmed: Boolean,
    emphasised: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .alpha(if (dimmed) 0.75f else 1f)
            .testTag(testTag)
            .semantics {
                contentDescription = "$label: $text" + if (isolated) ", isoliert" else ""
                stateDescription = if (isolated) "isoliert" else "nicht isoliert"
            },
        shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
        color = if (emphasised || isolated) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
        border = BorderStroke(
            if (emphasised || isolated) 1.5.dp else 1.dp,
            if (emphasised || isolated) palette.primaryAccent else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            Text(
                text = text,
                style = DsReadingBody.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Nebensatz word order — verb-to-end animation (directive §3.3).
// ---------------------------------------------------------------------------

/**
 * The verb-to-end model. The caller supplies both clause orders as
 * [DiagramWord] lists (the finite verb flagged with `isFiniteVerb`) and
 * the subordinating conjunction; the diagram shows the verb travelling
 * from its V2 slot to the end of the clause when the conjunction appears.
 */
data class VerbToEndModel(
    val verbText: String,
    val mainClause: List<DiagramWord>,
    val subordinateClause: List<DiagramWord>,
    val conjunction: String,
    /** e.g. "„dass“ schickt das finite Verb ans Satzende." */
    val ruleDe: String? = null
)

/**
 * The motion IS the lesson: revealing step 2 shows the subordinate clause
 * with the finite verb as ONE travelling chip — it starts at the V2 slot
 * (measured on the word sitting there) and glides to the end slot over
 * `Motion.LAYOUT_MS`, along the drawn arrow that stays as the path
 * underneath; the verb stays amber in both states. Under reduced motion
 * the chip renders instantly in its end slot (no travel, no flash of the
 * start state). Tapping a word isolates it.
 *
 * Test tag for the travelling chip: `verb_to_end_travelling_verb`.
 *
 * Test tags: `verb_to_end`, `verb_to_end_main`, `verb_to_end_subordinate`,
 * `verb_to_end_arrow`, `verb_to_end_word_<index>`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerbToEndDiagram(
    model: VerbToEndModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    var revealed by rememberSaveable { mutableStateOf(0) }
    // The isolation index belongs to one clause only: keying it on the clause
    // switch clears it when the learner moves main -> subordinate (B-P1-11),
    // so it can never dim the wrong word in the other clause.
    val subordinateShown = revealed >= 1
    var isolatedIndex by rememberSaveable(subordinateShown) { mutableStateOf<Int?>(null) }
    // Real verb travel (29 Nov 2026): the finite verb is one chip that
    // travels from its V2 slot to the end slot when the subordinate clause
    // is revealed. The two slots are measured in the subordinate layout
    // (the V2 slot is the word sitting at index 1, where the verb stood
    // in the main clause); the chip's own rest position is the end slot.
    // Keyed on subordinateShown so the travel replays every time the
    // subordinate clause is revealed.
    val verbIndex = model.subordinateClause.indexOfFirst { it.isFiniteVerb }
    val startSlotIndex = if (model.subordinateClause.size >= 2 && verbIndex != 1) 1 else -1
    var verbEndCentre by remember(subordinateShown) { mutableStateOf<Offset?>(null) }
    var verbStartCentre by remember(subordinateShown) { mutableStateOf<Offset?>(null) }
    var travelTarget by remember(subordinateShown) { mutableStateOf(0f) }
    val travelProgress by animateFloatAsState(
        targetValue = travelTarget,
        animationSpec = tween(
            durationMillis = reducedDuration(reducedMotion, Motion.LAYOUT_MS),
            easing = Motion.easeEnter
        ),
        label = "verbTravel"
    )
    LaunchedEffect(verbStartCentre, verbEndCentre) {
        if (verbStartCentre != null && verbEndCentre != null) travelTarget = 1f
    }
    val steps = listOf(
        "Der Hauptsatz: Das Verb steht an zweiter Stelle.",
        "Die Konjunktion erscheint — das Verb wandert ans Ende.",
        "Die Regel: Im Nebensatz steht das finite Verb am Satzende."
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("verb_to_end")
            .semantics { contentDescription = "Verbstellung: Das Verb wandert im Nebensatz ans Ende" },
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
            Text(text = "NEBENSATZ · VERBENDSTELLUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Das Verb wandert ans Ende", style = DsArticleTitle, color = palette.textPrimary)

            AnimatedContent(
                targetState = subordinateShown,
                transitionSpec = { grammarTransform(reducedMotion) },
                label = "verbToEnd"
            ) { subordinate ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!subordinate) {
                        Text(
                            text = "HAUPTSATZ",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textSecondary
                        )
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verb_to_end_main"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            model.mainClause.forEachIndexed { index, word ->
                                DiagramWordChip(
                                    word = word,
                                    dimmed = isolatedIndex != null && isolatedIndex != index,
                                    emphasised = word.isFiniteVerb,
                                    onClick = { isolatedIndex = if (isolatedIndex == index) null else index },
                                    testTag = "verb_to_end_word_$index"
                                )
                            }
                        }
                        Text(
                            text = "Das finite Verb „${model.verbText}“ steht an zweiter Stelle (V2).",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "NEBENSATZ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.textSecondary
                            )
                            Surface(
                                shape = DsShape.pill,
                                color = palette.primaryAccent,
                                border = BorderStroke(1.dp, palette.primaryAccent)
                            ) {
                                Text(
                                    text = model.conjunction,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onPrimaryAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "Konnektor",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primaryAccent
                            )
                        }
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verb_to_end_subordinate"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            model.subordinateClause.forEachIndexed { index, word ->
                                val chip: @Composable () -> Unit = {
                                    DiagramWordChip(
                                        word = word,
                                        dimmed = isolatedIndex != null && isolatedIndex != index,
                                        emphasised = word.isFiniteVerb,
                                        onClick = { isolatedIndex = if (isolatedIndex == index) null else index },
                                        testTag = "verb_to_end_word_$index"
                                    )
                                }
                                when {
                                    index == verbIndex -> {
                                        // The outer Box stays at the verb's end slot: its
                                        // measured centre IS the travel destination. The
                                        // inner chip translates from the V2 slot to here;
                                        // the outer position never moves, so the delta
                                        // cannot feed back into the measurement.
                                        Box(
                                            modifier = Modifier
                                                .onGloballyPositioned { coordinates ->
                                                    verbEndCentre = coordinates.positionInRoot() +
                                                        Offset(
                                                            coordinates.size.width / 2f,
                                                            coordinates.size.height / 2f
                                                        )
                                                }
                                                .testTag("verb_to_end_travelling_verb")
                                        ) {
                                            Box(
                                                modifier = Modifier.graphicsLayer {
                                                    val start = verbStartCentre
                                                    val end = verbEndCentre
                                                    if (start != null && end != null) {
                                                        translationX = (1f - travelProgress) * (start.x - end.x)
                                                        translationY = (1f - travelProgress) * (start.y - end.y)
                                                        alpha = 1f
                                                    } else {
                                                        // Unmeasured: invisible but laid out in
                                                        // its end slot, so the clause never
                                                        // reflows and the first measured frame
                                                        // starts the travel from the V2 slot
                                                        // instead of flashing the end state.
                                                        alpha = 0f
                                                    }
                                                }
                                            ) { chip() }
                                        }
                                    }
                                    index == startSlotIndex -> {
                                        // Measurement only: the word sitting in the V2
                                        // slot marks where the verb travels from.
                                        Box(
                                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                                verbStartCentre = coordinates.positionInRoot() +
                                                    Offset(
                                                        coordinates.size.width / 2f,
                                                        coordinates.size.height / 2f
                                                    )
                                            }
                                        ) { chip() }
                                    }
                                    else -> chip()
                                }
                            }
                        }
                        // The verb's path: drawn arrow from the V2 slot to the end slot.
                        VerbTravelArrow(
                            color = palette.primaryAccent,
                            modifier = Modifier.testTag("verb_to_end_arrow")
                        )
                        Text(
                            text = "Das finite Verb „${model.verbText}“ ist ans Satzende gewandert.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryAccent
                        )
                    }
                }
            }

            if (revealed >= 2) {
                Text(
                    text = model.ruleDe
                        ?: "Die unterordnende Konjunktion „${model.conjunction}“ schickt das finite Verb ans Satzende — das ist das Zeichen eines Nebensatzes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
            RevealStepper(steps = steps, current = revealed, onStep = { revealed = it })
        }
    }
}

/** Schematic travel path: a horizontal arrow from the verb's old slot to the end slot. */
@Composable
private fun VerbTravelArrow(color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val y = size.height / 2f
            val stroke = 2.dp.toPx()
            val startX = size.width * 0.12f
            val endX = size.width * 0.95f
            drawLine(color, Offset(startX, y), Offset(endX, y), strokeWidth = stroke, cap = StrokeCap.Round)
            val head = 8.dp.toPx()
            drawLine(color, Offset(endX, y), Offset(endX - head, y - head * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(endX, y), Offset(endX - head, y + head * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawCircle(color, radius = 4.dp.toPx(), center = Offset(startX, y))
        }
        Text(
            text = "Verb wandert ans Ende →",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

// ---------------------------------------------------------------------------
// Präpositionen — space–time–cause map (directive §3.3).
// ---------------------------------------------------------------------------

/** The three axes a preposition can sit on: position in space, in time, or in a causal chain. */
enum class PrepositionAxis(val labelDe: String, val questionDe: String) {
    SPACE("Raum", "Wo?"),
    TIME("Zeit", "Wann?"),
    CAUSE("Grund", "Warum?")
}

/** One preposition on the map. The example is caller-supplied; null renders no example, never an invented one. */
data class PrepositionEntry(
    val preposition: String,
    val axis: PrepositionAxis,
    val exampleDe: String? = null,
    val note: String? = null
)

data class PrepositionMapModel(val entries: List<PrepositionEntry>)

/**
 * Prepositions as positions, not a list: three labelled lanes (Raum / Zeit /
 * Grund). Tapping an axis isolates that lane; tapping a preposition shows
 * its authored example. A preposition can sit on more than one axis — the
 * model carries one entry per use, so "an" the place and "an" the time are
 * two honest positions, not one blurred chip.
 *
 * Test tags: `preposition_map`, `preposition_axis_<NAME>`,
 * `preposition_chip_<preposition>_<axis>`, `preposition_detail`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrepositionMap(
    model: PrepositionMapModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var isolatedAxis by rememberSaveable { mutableStateOf<PrepositionAxis?>(null) }
    // The entry is saved as "preposition|axis" — a preposition alone is not
    // unique across axes ("an" the place vs "an" the time are two entries).
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selected: PrepositionEntry? = selectedKey?.let { key ->
        model.entries.firstOrNull { "${it.preposition}|${it.axis.name}" == key }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("preposition_map")
            .semantics { contentDescription = "Präpositionen-Karte: Raum, Zeit, Grund" },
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
            Text(text = "PRÄPOSITIONEN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Wo? Wann? Warum?", style = DsArticleTitle, color = palette.textPrimary)
            Text(
                text = "Eine Präposition ist eine Position — im Raum, in der Zeit oder in einer Begründung. Tippe auf eine Achse, um sie allein zu sehen.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TogglePill(
                    label = "Alle Achsen",
                    selected = isolatedAxis == null,
                    onClick = { isolatedAxis = null },
                    testTag = "preposition_axis_ALL"
                )
                PrepositionAxis.entries.forEach { axis ->
                    TogglePill(
                        label = "${axis.labelDe} · ${axis.questionDe}",
                        selected = isolatedAxis == axis,
                        onClick = { isolatedAxis = if (isolatedAxis == axis) null else axis },
                        testTag = "preposition_axis_${axis.name}"
                    )
                }
            }
            if (model.entries.isEmpty()) {
                Text(
                    text = "Keine Präpositionen hinterlegt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.testTag("preposition_map_empty")
                )
            }
            PrepositionAxis.entries.forEach { axis ->
                val lane = model.entries.filter { it.axis == axis }
                if (isolatedAxis != null && isolatedAxis != axis) return@forEach
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = axis.labelDe.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryAccent
                        )
                        Text(text = axis.questionDe, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Text(text = "· ${lane.size}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    if (lane.isEmpty()) {
                        Text(
                            text = "Keine Präpositionen für diese Achse hinterlegt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lane.forEach { entry ->
                                val isSelected = selected == entry
                                Surface(
                                    onClick = { selectedKey = if (isSelected) null else "${entry.preposition}|${entry.axis.name}" },
                                    shape = DsShape.pill,
                                    color = if (isSelected) palette.primaryAccent.copy(alpha = 0.18f) else palette.elevatedSurface,
                                    border = BorderStroke(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        if (isSelected) palette.primaryAccent else palette.borderStroke
                                    ),
                                    modifier = Modifier
                                        .testTag("preposition_chip_${entry.preposition}_${axis.name}")
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Präposition ${entry.preposition}, Achse: ${axis.labelDe}"
                                            stateDescription = if (isSelected) "ausgewählt" else "nicht ausgewählt"
                                        }
                                ) {
                                    Text(
                                        text = entry.preposition,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            selected?.let { entry ->
                Surface(
                    shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                    color = palette.elevatedSurface,
                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preposition_detail")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "„${entry.preposition}“ · ${entry.axis.labelDe} (${entry.axis.questionDe})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        if (entry.exampleDe.isNullOrBlank()) {
                            Text(
                                text = "Kein Beispielsatz hinterlegt.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        } else {
                            Text(text = "„${entry.exampleDe}“", style = DsReadingBody, color = palette.textPrimary)
                        }
                        entry.note?.takeIf { it.isNotBlank() }?.let {
                            Text(text = it, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Passiv — focus shift (directive §3.3).
// ---------------------------------------------------------------------------

/**
 * The same event, re-framed. The caller supplies the active and the
 * passive sentence plus which word texts are the agent and which are the
 * patient; the diagram shows what moves into focus (the patient) and what
 * drops out (the agent). The agent is never silently deleted: in the
 * passive state it is shown struck through with a "fällt weg" label.
 */
data class PassivFocusModel(
    val active: AnnotatedSentence,
    val passive: AnnotatedSentence,
    val agentTexts: Set<String> = emptySet(),
    val patientTexts: Set<String> = emptySet()
)

/**
 * Toggle Aktiv / Passiv; the sentence swaps with a slide in the direction
 * of the change (gated on reduced motion). In the passive state the
 * patient is amber + "im Fokus", the agent is struck through + "fällt weg".
 *
 * Test tags: `passiv_shift`, `passiv_toggle_active`, `passiv_toggle_passive`,
 * `passiv_sentence`, `passiv_patient_<index>`, `passiv_agent_<index>`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PassivFocusShift(
    model: PassivFocusModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    var passive by rememberSaveable { mutableStateOf(false) }
    // Keyed on the sentence switch (B-P1-11): the index belongs to one
    // sentence only, so switching active <-> passive clears the isolation.
    var isolatedIndex by rememberSaveable(passive) { mutableStateOf<Int?>(null) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("passiv_shift")
            .semantics { contentDescription = "Passiv: Der Fokus wechselt vom Handelnden zum Betroffenen" },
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
            Text(text = "PASSIV", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Wer handelt — und wer steht im Fokus?", style = DsArticleTitle, color = palette.textPrimary)
            TwoWayToggle(
                firstLabel = "Aktiv",
                secondLabel = "Passiv",
                firstSelected = !passive,
                onSelectFirst = { passive = false },
                onSelectSecond = { passive = true },
                firstTestTag = "passiv_toggle_active",
                secondTestTag = "passiv_toggle_passive"
            )
            AnimatedContent(
                targetState = passive,
                transitionSpec = { grammarTransform(reducedMotion) },
                label = "passivShift"
            ) { isPassive ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isPassive) "PASSIV" else "AKTIV",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPassive) palette.primaryAccent else palette.textSecondary
                    )
                    val sentence = if (isPassive) model.passive else model.active
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passiv_sentence"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sentence.flatWords.forEachIndexed { index, word ->
                            val isAgent = word.text in model.agentTexts
                            val isPatient = word.text in model.patientTexts
                            val dimmed = isolatedIndex != null && isolatedIndex != index
                            if (isPassive && isAgent) {
                                // The agent drops out — shown struck through, never silently deleted.
                                Surface(
                                    modifier = Modifier
                                        .alpha(0.75f)
                                        .testTag("passiv_agent_$index")
                                        .semantics { contentDescription = "Agens ${word.text}, fällt im Passiv weg" },
                                    shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
                                    color = palette.elevatedSurface,
                                    border = BorderStroke(1.dp, palette.borderStroke)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = word.text,
                                            style = DsReadingBody.copy(textDecoration = TextDecoration.LineThrough),
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = "fällt weg",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.warningRed
                                        )
                                    }
                                }
                            } else {
                                DiagramWordChip(
                                    word = word,
                                    dimmed = dimmed,
                                    emphasised = isPassive && isPatient,
                                    onClick = { isolatedIndex = if (isolatedIndex == index) null else index },
                                    testTag = if (isPassive && isPatient) "passiv_patient_$index" else "passiv_word_$index"
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isPassive) {
                            "Im Passiv steht das Betroffene (Patiens) im Mittelpunkt — der Handelnde (Agens) kann wegfallen."
                        } else {
                            "Im Aktiv handelt der Agens — das Betroffene steht hinten."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Nominalisierung — morph with register shift (directive §3.3).
// ---------------------------------------------------------------------------

enum class NominalBaseKind(val labelDe: String) {
    VERB("Verb"),
    ADJECTIVE("Adjektiv")
}

/**
 * Verb/adjective → noun. The caller supplies both forms; the diagram
 * morphs between them and makes the register shift visible on a scale
 * from spoken to written/formal — the marker travels the scale when the
 * form changes, so the register shift is a movement, not a footnote.
 */
data class NominalisierungModel(
    val baseForm: String,
    val baseKind: NominalBaseKind,
    val nounForm: String,
    val registerFrom: String = "gesprochen",
    val registerTo: String = "geschrieben · formell"
)

/**
 * Toggle between the base form and the noun; the register marker animates
 * along its scale (gated on reduced motion — instant under reduced motion).
 *
 * Test tags: `nominalisierung_morph`, `nominalisierung_base`,
 * `nominalisierung_noun`, `nominalisierung_register`.
 */
@Composable
fun NominalisierungMorph(
    model: NominalisierungModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val reducedMotion = LocalReducedMotion.current
    var nominalised by rememberSaveable { mutableStateOf(false) }
    // Marker position on the register scale: 0 = spoken, 1 = written/formal.
    val markerFraction by animateFloatAsState(
        targetValue = if (nominalised) 1f else 0f,
        animationSpec = tween(durationMillis = reducedDuration(reducedMotion, Motion.LAYOUT_MS)),
        label = "registerMarker"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nominalisierung_morph")
            .semantics { contentDescription = "Nominalisierung: ${model.baseKind.labelDe} wird zum Nomen, Register wechselt" },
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
            Text(text = "NOMINALISIERUNG", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Aus dem ${model.baseKind.labelDe} wird ein Nomen", style = DsArticleTitle, color = palette.textPrimary)
            TwoWayToggle(
                firstLabel = "${model.baseKind.labelDe}: ${model.baseForm}",
                secondLabel = "Nomen: ${model.nounForm}",
                firstSelected = !nominalised,
                onSelectFirst = { nominalised = false },
                onSelectSecond = { nominalised = true },
                firstTestTag = "nominalisierung_base",
                secondTestTag = "nominalisierung_noun"
            )
            AnimatedContent(
                targetState = nominalised,
                transitionSpec = { grammarTransform(reducedMotion) },
                label = "nominalMorph"
            ) { isNoun ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isNoun) model.nounForm else model.baseForm,
                        style = DsArticleTitle,
                        color = if (isNoun) palette.primaryAccent else palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isNoun) "Nomen" else model.baseKind.labelDe,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textSecondary
                    )
                }
            }
            // Register scale: the marker travels from spoken to written/formal.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nominalisierung_register"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(markerFraction.coerceIn(0.02f, 0.98f)))
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(palette.primaryAccent, DsShape.pill)
                            .semantics {
                                contentDescription = if (nominalised) "Register: ${model.registerTo}" else "Register: ${model.registerFrom}"
                            }
                    )
                    Spacer(Modifier.weight((1f - markerFraction).coerceIn(0.02f, 0.98f)))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(palette.borderStroke, DsShape.pill)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = model.registerFrom,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (!nominalised) FontWeight.Bold else FontWeight.Normal),
                        color = if (!nominalised) palette.textPrimary else palette.textSecondary
                    )
                    Text(
                        text = model.registerTo,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (nominalised) FontWeight.Bold else FontWeight.Normal),
                        color = if (nominalised) palette.primaryAccent else palette.textSecondary
                    )
                }
                Text(
                    text = if (nominalised) {
                        "Nominalisiert klingt der Satz schriftlicher und formeller — das ist der Registerwechsel."
                    } else {
                        "Die Grundform klingt gesprochener und direkter."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Konnektoren — argument links (directive §3.3).
// ---------------------------------------------------------------------------

/** One block of an argument: a claim, a reason, a concession — caller-supplied text. */
data class KonnektorenBlock(
    val id: String,
    val labelDe: String,
    val text: String
)

/** One connector as a link between two blocks: the connector IS the link, not a table row. */
data class KonnektorenLink(
    val fromId: String,
    val toId: String,
    val connector: String,
    val relationLabel: String
)

data class KonnektorenModel(
    val blocks: List<KonnektorenBlock>,
    val links: List<KonnektorenLink>
)

/**
 * Connectors as links between argument blocks. Blocks stack in argument
 * order; a link pill with a drawn arrow joins the two blocks it connects.
 * Tapping a connector isolates exactly the two blocks it links — the rest
 * dims — so the learner sees the argument's structure, not a connector
 * table. Links naming unknown block ids are skipped, never rendered broken.
 *
 * Test tags: `konnektoren_map`, `konnektoren_block_<id>`,
 * `konnektoren_link_<connector>`.
 */
@Composable
fun KonnektorenArgumentMap(
    model: KonnektorenModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    val blockIds = model.blocks.map { it.id }.toSet()
    val validLinks = model.links.filter { it.fromId in blockIds && it.toId in blockIds }
    // The link is saved as "fromId|toId" and resolved against the valid links,
    // so a stale key simply deselects instead of restoring a broken link.
    var selectedLinkKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedLink: KonnektorenLink? = selectedLinkKey?.let { key ->
        validLinks.firstOrNull { "${it.fromId}|${it.toId}" == key }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("konnektoren_map")
            .semantics { contentDescription = "Argumentations-Karte: Konnektoren verbinden die Bausteine" },
        shape = RoundedCornerShape(palette.visualStyle.mediumRadiusDp.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.borderStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "KONNEKTOREN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryAccent)
            Text(text = "Wie hängt das Argument zusammen?", style = DsArticleTitle, color = palette.textPrimary)
            if (model.blocks.isEmpty()) {
                Text(
                    text = "Keine Argument-Bausteine hinterlegt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.testTag("konnektoren_map_empty")
                )
            }
            model.blocks.forEachIndexed { index, block ->
                val linkedIds = selectedLink?.let { setOf(it.fromId, it.toId) }
                val dimmed = linkedIds != null && block.id !in linkedIds
                val highlighted = linkedIds != null && block.id in linkedIds
                KonnektorenBlockCard(
                    block = block,
                    dimmed = dimmed,
                    highlighted = highlighted,
                    modifier = Modifier.testTag("konnektoren_block_${block.id}")
                )
                // Link to the next block, if one connects these two.
                if (index < model.blocks.lastIndex) {
                    val next = model.blocks[index + 1]
                    val link = validLinks.firstOrNull { it.fromId == block.id && it.toId == next.id }
                    if (link != null) {
                        KonnektorenLinkRow(
                            link = link,
                            selected = selectedLink == link,
                            onClick = { selectedLinkKey = if (selectedLink == link) null else "${link.fromId}|${link.toId}" }
                        )
                    }
                }
            }
            selectedLink?.let { link ->
                val from = model.blocks.first { it.id == link.fromId }
                val to = model.blocks.first { it.id == link.toId }
                Text(
                    text = "„${link.connector}“ verbindet ${from.labelDe} und ${to.labelDe} — ${link.relationLabel}.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .testTag("konnektoren_link_detail")
                )
            } ?: Text(
                text = "Tippe auf einen Konnektor, um die zwei Bausteine zu sehen, die er verbindet.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun KonnektorenBlockCard(
    block: KonnektorenBlock,
    dimmed: Boolean,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (dimmed) 0.75f else 1f),
        shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp),
        color = if (highlighted) palette.primaryAccent.copy(alpha = 0.14f) else palette.elevatedSurface,
        border = BorderStroke(
            if (highlighted) 1.5.dp else 1.dp,
            if (highlighted) palette.primaryAccent else palette.borderStroke
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = block.labelDe.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlighted) palette.primaryAccent else palette.textSecondary
            )
            Text(text = block.text, style = DsReadingBody, color = palette.textPrimary)
        }
    }
}

@Composable
private fun KonnektorenLinkRow(link: KonnektorenLink, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalVibePalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(24.dp)
                .height(28.dp)
        ) {
            val x = size.width / 2f
            val stroke = 2.dp.toPx()
            drawLine(palette.textSecondary, Offset(x, 0f), Offset(x, size.height - 8.dp.toPx()), strokeWidth = stroke, cap = StrokeCap.Round)
            val head = 6.dp.toPx()
            drawLine(palette.textSecondary, Offset(x, size.height), Offset(x - head, size.height - head), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(palette.textSecondary, Offset(x, size.height), Offset(x + head, size.height - head), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        Surface(
            onClick = onClick,
            shape = DsShape.pill,
            color = if (selected) palette.primaryAccent.copy(alpha = 0.18f) else palette.elevatedSurface,
            border = BorderStroke(
                if (selected) 1.5.dp else 1.dp,
                if (selected) palette.primaryAccent else palette.borderStroke
            ),
            modifier = Modifier
                .testTag("konnektoren_link_${link.connector}")
                .semantics {
                    contentDescription = "Konnektor ${link.connector}, ${link.relationLabel}"
                    stateDescription = if (selected) "ausgewählt" else "nicht ausgewählt"
                }
        ) {
            Text(
                text = link.connector,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
        Text(
            text = link.relationLabel,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary
        )
    }
}

// ---------------------------------------------------------------------------
// Structural-error visualisation (lane B push 2): the learner's wrong form
// against the correct form, the differing element marked.
// ---------------------------------------------------------------------------

/**
 * A wrong sentence against the right one. The caller supplies both
 * [AnnotatedSentence]s plus which word texts differ; the diagram marks the
 * differing element on BOTH sides (warning red + "Falsch" on the learner's
 * form, amber + "Richtig" on the correct form) and names the fault in
 * words, so the learner sees WHAT is different, not just THAT it is wrong.
 * Tapping a differing word isolates the differing pair.
 */
data class StructuralErrorModel(
    val wrong: AnnotatedSentence,
    val correct: AnnotatedSentence,
    val differingWrongTexts: Set<String> = emptySet(),
    val differingCorrectTexts: Set<String> = emptySet(),
    val faultNote: String
)

/**
 * Test tags: `structural_error`, `structural_error_wrong`,
 * `structural_error_correct`, `structural_error_fault`,
 * `structural_error_diff_wrong_<index>`,
 * `structural_error_diff_correct_<index>`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StructuralErrorDiagram(
    model: StructuralErrorModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalVibePalette.current
    var isolatedSide by rememberSaveable { mutableStateOf<String?>(null) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("structural_error")
            .semantics { contentDescription = "Fehlerbild: Falsche Form gegen richtige Form, Unterschied markiert" },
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
            Text(text = "FEHLERBILD", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.warningRed)
            Text(text = "Was ist hier falsch?", style = DsArticleTitle, color = palette.textPrimary)

            Text(
                text = "DEINE FORM · FALSCH",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.warningRed
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("structural_error_wrong"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                model.wrong.flatWords.forEachIndexed { index, word ->
                    val differing = word.text in model.differingWrongTexts
                    val dimmed = isolatedSide != null && isolatedSide != "wrong"
                    StructuralErrorWord(
                        word = word,
                        differing = differing,
                        dimmed = dimmed,
                        differingColor = palette.warningRed,
                        differingLabel = "Falsch",
                        differingSuffix = "hier liegt der Fehler",
                        testTag = if (differing) "structural_error_diff_wrong_$index" else "structural_error_wrong_word_$index",
                        onClick = if (differing) {
                            { isolatedSide = if (isolatedSide == "wrong") null else "wrong" }
                        } else {
                            null
                        }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(palette.visualStyle.tileRadiusDp.dp),
                color = palette.warningRed.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, palette.warningRed.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("structural_error_fault")
            ) {
                Text(
                    text = "Fehler: ${model.faultNote}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Text(
                text = "RICHTIG",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.tertiaryAccent
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("structural_error_correct"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                model.correct.flatWords.forEachIndexed { index, word ->
                    val differing = word.text in model.differingCorrectTexts
                    val dimmed = isolatedSide != null && isolatedSide != "correct"
                    StructuralErrorWord(
                        word = word,
                        differing = differing,
                        dimmed = dimmed,
                        differingColor = palette.primaryAccent,
                        differingLabel = "Richtig",
                        differingSuffix = "so ist es richtig",
                        testTag = if (differing) "structural_error_diff_correct_$index" else "structural_error_correct_word_$index",
                        onClick = if (differing) {
                            { isolatedSide = if (isolatedSide == "correct") null else "correct" }
                        } else {
                            null
                        }
                    )
                }
            }
            Text(
                text = "Tippe auf das markierte Wort, um den Unterschied allein zu sehen.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

/** One word of the structural-error diagram: only the differing word is tappable (the rest is plain text, never a no-op button). */
@Composable
private fun StructuralErrorWord(
    word: DiagramWord,
    differing: Boolean,
    dimmed: Boolean,
    differingColor: Color,
    differingLabel: String,
    differingSuffix: String,
    testTag: String,
    onClick: (() -> Unit)?
) {
    val palette = LocalVibePalette.current
    val content: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = word.text,
                style = DsReadingBody.copy(fontWeight = if (differing) FontWeight.Bold else FontWeight.Normal),
                color = if (differing) differingColor else palette.textPrimary
            )
            Text(
                text = if (differing) differingLabel else word.role.labelDe,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (differing) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (differing) differingColor else palette.textSecondary
            )
        }
    }
    val chipModifier = Modifier
        .alpha(if (dimmed && !differing) 0.75f else 1f)
        .testTag(testTag)
        .semantics {
            contentDescription = "${word.text}, Rolle: ${word.role.labelDe}" +
                if (differing) ", $differingSuffix" else ""
        }
    val shape = RoundedCornerShape(palette.visualStyle.smallRadiusDp.dp)
    val color = if (differing) differingColor.copy(alpha = 0.16f) else palette.elevatedSurface
    val border = BorderStroke(
        if (differing) 1.5.dp else 1.dp,
        if (differing) differingColor else palette.borderStroke
    )
    if (onClick != null) {
        Surface(onClick = onClick, modifier = chipModifier, shape = shape, color = color, border = border) { content() }
    } else {
        Surface(modifier = chipModifier, shape = shape, color = color, border = border) { content() }
    }
}
