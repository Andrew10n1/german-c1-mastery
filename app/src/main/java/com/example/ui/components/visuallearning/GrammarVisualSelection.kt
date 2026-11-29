package com.example.ui.components.visuallearning

import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.VisualSupportKind
import com.example.domain.model.C1Pillar
import com.example.domain.model.asReadingPassage

/**
 * Grammar-visual selection for the hosted deck slot (directive §3.3;
 * recon `files/innovation/recon-grammar-wiring.md` §5/§7).
 *
 * The deck host (`VisualLessonDeck`, `visualSupport` + `grammarVisual`)
 * already treats a null visual as "no hosted visual" and falls back to
 * the slide's own `ConceptVisual`. This selector honours that contract:
 * it returns a visualisation ONLY when the beat carries real data that
 * fills the model — never an authored model invented to fill the slot.
 *
 * Selection rule ([selectGrammarVisual]): a [GrammarVisualChoice] is
 * returned only when ALL of these hold:
 * - the beat is stamped `GRAMMAR_DIAGRAM` (the generator's stamp is the
 *   only claim that this beat is a grammar beat at all) — OR the beat
 *   is a rhetoric reading beat carrying a passage (`readingPassage !=
 *   null` with `targetPillar == RHETORIK`, or the remediation plan's
 *   target pillar is RHETORIK): a reading beat can never carry the
 *   stamp (the generator stamps reading beats with the reading support
 *   kind, not the grammar one), so requiring the stamp made the map
 *   unreachable in generated sessions — the reading beat is the only
 *   live path that carries an argument-bearing passage, and the
 *   passage's own markers (gate 4 below) are the honest evidence, not
 *   the stamp;
 * - the diagnostic points at rhetoric: `targetPillar == RHETORIK`, or the
 *   remediation plan's target pillar is RHETORIK (the pillar and the
 *   remediation evidence are the only per-learner grammar signals on the
 *   beat; `quizProbes[].archetype` selects nothing on its own — no
 *   archetype carries the structured sentence data a diagram needs);
 * - the beat's passage text yields a real argument map: at least two
 *   blocks (claim + argument) and at least one connector link, via
 *   [konnektorenModelForPassage].
 *
 * What is deliberately NOT selected, and the exact data each one needs
 * (recorded here so a follow-up can wire it in one step instead of
 * re-deriving the gap):
 * - `KonjunktivIiFork`: no beat field carries a reality / condition /
 *   consequence triple. Needs the learner's own Konjunktiv error (their
 *   reality sentence + the corrected condition/consequence), not the
 *   hard-coded default pair.
 * - `VerbToEndDiagram`: no beat field carries a main/subordinate clause
 *   pair as `DiagramWord` lists with the finite verb flagged, and no
 *   field carries the conjunction. Needs a tokenizer + finite-verb
 *   identification over the learner's own clause, or new authored
 *   per-slide data. The verb-travel animation itself is built
 *   (`GrammarDiagrams.kt`); the model to feed it is the missing part.
 * - `PrepositionMap`: no beat field carries prepositions at all, and no
 *   pillar selects it. Needs a per-learner preposition-error source
 *   (e.g. which preposition/axis the learner confuses).
 * - `PassivFocusShift`: no beat field carries an active/passive sentence
 *   pair. The surgery before/after is a general transformation, not
 *   necessarily active→passive, and it is authored unit content, not the
 *   learner's language. Needs the learner's own passive error.
 * - `NominalisierungMorph`: the surgery before/after are full sentences,
 *   not a base/noun word pair, and `baseKind` (VERB vs ADJECTIVE) is
 *   nowhere on the beat. A `NOMINALSTIL` span in the after-spans shows a
 *   nominalisation happened; it does not yield the base word, the noun
 *   word, or the base kind — so no morph model can be determined from the
 *   data, and none is built.
 * - `StructuralErrorDiagram`: NOT fed from live first-wrong evidence,
 *   because the model cannot be built honestly from it today.
 *   `DiagramWord.role` is non-nullable and `StructuralErrorWord`
 *   prints `role.labelDe` under every non-differing word
 *   (`GrammarDiagrams.kt`), so word-splitting a bare interaction string
 *   would print a false role label ("Angabe", "Subjekt", …) under the
 *   learner's words — none of the interaction payloads carries per-word
 *   roles (puzzle tiles/target are bare `List<String>`, quiz options are
 *   bare strings, writing phrases are bare strings). Pure word-order
 *   errors additionally have identical word multisets in the submitted
 *   and target forms, so no differing word text exists to mark. The
 *   hook points for the follow-up are: the clause-puzzle first-wrong
 *   callback (`onPilotPuzzleFirstWrong`, reported from
 *   `renderVisualLessonBeat` stage 0), the quiz first pick
 *   (`onSubmitQuizProbe` / deck first-tap), and the writing
 *   transformations (`onSaveWritingSubmission` in the production beat).
 *   Unblock needs per-word `GrammarRole` on those payloads, or a
 *   role-optional `StructuralErrorDiagram` rendering. Until then the
 *   selector returns null for first-wrong evidence rather than render a
 *   diagram that mislabels the learner's words.
 *
 * Renderer path (29 Nov 2026, deck-path fix): `renderVisualLessonBeat`
 * returns from the passage branch whenever a passage is attached
 * (`beat.readingPassage` or the repo unit's `asReadingPassage()`), so the
 * deck is only reached when no passage exists. The Konnektoren branch
 * therefore renders in the passage branch, beside the passage it
 * visualises (hidden during retrieval, exactly like the passage); the
 * deck slot covers module-only beats with no passage. `VisualSessionBeatTest`
 * pins both paths. (SUPERSEDED 29 Nov 2026 — the earlier "fires only once
 * a future path reaches the deck with a passage" limit no longer holds.)
 */
sealed interface GrammarVisualChoice {
    /** Argument map built from the beat's own passage text. */
    data class Konnektoren(val model: KonnektorenModel) : GrammarVisualChoice
}

/**
 * Selects the hosted grammar visual for a beat, or null when no honest
 * mapping exists. Null is the honest answer: the deck renders the slide's
 * own `ConceptVisual` instead of a fabricated grammar model.
 */
fun selectGrammarVisual(beat: DailySessionBeat): GrammarVisualChoice? {
    val passage = beat.readingPassage ?: beat.repoUnit?.unit?.asReadingPassage()
    val hasPassage = passage?.text?.isNotBlank() == true
    val isRhetoric = beat.targetPillar == C1Pillar.RHETORIK ||
        beat.remediationPlan?.targetPillar == C1Pillar.RHETORIK
    // Gate 1 — stamp OR rhetoric reading beat. A reading beat can never
    // carry the GRAMMAR_DIAGRAM stamp (the generator stamps reading beats
    // with the reading support kind), so the stamp alone made this map
    // unreachable in generated sessions: the reading beat is the only live
    // path that carries an argument-bearing passage. A rhetoric reading
    // beat with a passage is the same honest evidence — the passage's own
    // markers (gate 4) decide whether a map exists, not the stamp.
    val stamped = beat.visualSupport == VisualSupportKind.GRAMMAR_DIAGRAM
    if (!stamped && !(isRhetoric && hasPassage)) return null
    if (!isRhetoric) return null
    val text = passage?.text.orEmpty()
    if (text.isBlank()) return null
    val model = konnektorenModelForPassage(passage?.title, text) ?: return null
    return GrammarVisualChoice.Konnektoren(model)
}

/**
 * Adapts the existing passage derivation ([argumentMapForPassage] /
 * [enrichTextStructure]) into a [KonnektorenModel]: connectors as links
 * between argument blocks, so the learner sees the argument's structure,
 * not a connector table (directive §3.3).
 *
 * Rules, all derived from the passage's own text — nothing invented:
 * - Paragraph 0 (lede) is the CLAIM block ("These"); its text is its
 *   first sentence, verbatim.
 * - A later paragraph with an argument-bearing relation becomes a block:
 *   CAUSE / EFFECT / EXAMPLE → EVIDENCE ("Beleg"), CONTRAST →
 *   COUNTERPOINT ("Einwand"), CONCLUSION → CONCLUSION
 *   ("Schlussfolgerung"). Paragraphs with only SEQUENCE markers or none
 *   get no block (mirrors [argumentMapForPassage]).
 * - Blocks chain in paragraph order. The link into each argument block
 *   carries that paragraph's first argument-bearing marker as the
 *   connector (e.g. "deshalb", "allerdings") and its relation label
 *   (e.g. "Folge", "Gegensatz"). A paragraph whose relation has no
 *   marker yields no link (its block still renders — the map never
 *   renders a broken link).
 * - Returns null when the passage yields fewer than two blocks or no
 *   link at all: a lone claim with no connectors is not a Konnektoren
 *   map.
 */
fun konnektorenModelForPassage(title: String?, text: String): KonnektorenModel? {
    if (text.isBlank()) return null
    val enriched = enrichTextStructure(paragraphsFromText(text, title))
    val paragraphs = enriched.paragraphs
    val claim = paragraphs.firstOrNull {
        it.index == 0 && it.heading == null && it.text.isNotBlank()
    } ?: return null
    val blocks = mutableListOf(
        KonnektorenBlock(
            id = "claim_0",
            labelDe = ArgumentRole.CLAIM.labelDe,
            text = firstSentence(claim.text)
        )
    )
    val argumentParagraphs = mutableListOf<ReadingParagraph>()
    for (paragraph in paragraphs) {
        if (paragraph.index == 0 || paragraph.heading != null || paragraph.text.isBlank()) continue
        val relation = paragraph.relation ?: continue
        val role = when (relation) {
            DiscourseRelation.CAUSE,
            DiscourseRelation.EFFECT,
            DiscourseRelation.EXAMPLE -> ArgumentRole.EVIDENCE
            DiscourseRelation.CONTRAST -> ArgumentRole.COUNTERPOINT
            DiscourseRelation.CONCLUSION -> ArgumentRole.CONCLUSION
            else -> null
        } ?: continue
        blocks += KonnektorenBlock(
            id = "arg_${paragraph.index}",
            labelDe = role.labelDe,
            text = firstSentence(paragraph.text)
        )
        argumentParagraphs += paragraph
    }
    if (blocks.size < 2) return null
    val links = mutableListOf<KonnektorenLink>()
    for ((position, paragraph) in argumentParagraphs.withIndex()) {
        val relation = paragraph.relation ?: continue
        val connector = paragraph.markers.firstOrNull { marker ->
            catalogueEntry(marker)?.relation == relation
        } ?: continue
        links += KonnektorenLink(
            fromId = blocks[position].id,
            toId = blocks[position + 1].id,
            connector = connector,
            relationLabel = relation.labelDe
        )
    }
    if (links.isEmpty()) return null
    return KonnektorenModel(blocks = blocks, links = links)
}
