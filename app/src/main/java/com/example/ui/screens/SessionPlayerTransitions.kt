package com.example.ui.screens

import com.example.domain.engine.DailySessionBeat
import com.example.domain.engine.PilotSessionRetention
import com.example.domain.model.VisualLessonModule
import com.example.domain.model.VisualSceneType
import com.example.ui.sound.FocusStageSoundManager

/**
 * Pure session-transition decisions extracted from SessionPlayerScreen /
 * VisualSessionBeat (Phase 3 controller-split slice).
 *
 * Plain Kotlin, no Compose dependencies — same pattern as SessionController —
 * so these decisions are unit-testable without rendering. The composables keep
 * owning the effects themselves (LaunchedEffect / DisposableEffect /
 * BackHandler / Crossfade); only the *decisions* live here.
 */
object SessionPlayerTransitions {

    /**
     * Ambience cue for the active beat's visual scene, or null when the scene
     * has no ambience. Moved verbatim from SessionPlayerScreen's
     * DisposableEffect(Unit) ambience block.
     */
    fun ambienceCueFor(sceneType: VisualSceneType?): FocusStageSoundManager.Cue? =
        when (sceneType) {
            VisualSceneType.FUNINO_PITCH_SPLIT,
            VisualSceneType.TOWN_HALL -> FocusStageSoundManager.Cue.AMBIENCE_PLATZ
            VisualSceneType.ACADEMIC_PODIUM,
            VisualSceneType.LITERATURHAUS -> FocusStageSoundManager.Cue.AMBIENCE_UNI
            VisualSceneType.RECEIPT_REGISTER_MORPH,
            VisualSceneType.MULTI_SPEAKER_TABLE -> FocusStageSoundManager.Cue.AMBIENCE_KANTINE
            null -> null
            else -> FocusStageSoundManager.Cue.AMBIENCE_BUERO
        }

    /**
     * Initial pilot stage for a unit lesson. Moved verbatim from
     * renderVisualLessonBeat: an explicit initial stage wins; otherwise a
     * persisted checkpoint restarts the flow at the highest stage reached
     * (coerced into 1..STAGE_RECALL, so a finished flow re-opens at recall
     * and never auto-completes); otherwise the visual deck starts at 0,
     * or at 1 when there is no deck.
     */
    fun resolvePilotStage(
        pilotInitialStage: Int?,
        pilotResumeStage: Int?,
        hasVisualDeck: Boolean
    ): Int {
        val resumeStage = pilotResumeStage?.coerceIn(1, PilotSessionRetention.STAGE_RECALL)
        return pilotInitialStage ?: resumeStage ?: if (hasVisualDeck) 0 else 1
    }

    /** Preview the authored recognition prompt instead of an unrelated example. */
    fun coverPreviewCheckpoint(beat: DailySessionBeat, module: VisualLessonModule?): String? =
        module?.slides?.firstOrNull()?.checkpoint?.takeIf {
            SessionStepTitles.usesGrammarDeckLabel(beat) &&
                it.assessedSkill == com.example.domain.model.C1SkillDomain.PRAGMATICS
        }?.prompt?.takeIf { it.isNotBlank() }

    /** An inherited source objective does not describe a beat that isn't linked to that source. */
    fun visibleBeatObjective(beat: DailySessionBeat): String? =
        beat.sessionObjectiveDe?.takeIf { it.isNotBlank() }?.takeIf {
            !SessionStepTitles.usesGrammarDeckLabel(beat) &&
                (beat.sessionAnchorId.isNullOrBlank() || beat.sessionAnchorId == beat.sourceLinkedAnchorId)
        }

    fun visibleBeatReason(beat: DailySessionBeat): String? =
        if (SessionStepTitles.usesGrammarDeckLabel(beat)) {
            "Du übst mit den Grammatikkarten zu ${beat.targetPillar.shortLabel}."
        } else beat.controllerReason.takeIf { it.isNotBlank() }

    /**
     * Hero sentence for the weakness-led session cover (29 Nov 2026,
     * innovation run — recon `files/innovation/recon-opening-motion.md`
     * §A2/A4.3). The lesson's real German sentence, never a generic
     * greeting, in this priority:
     * 1. reading passage: first sentence of `passage.text`
     * 2. listening mission: `listeningMissionDe`
     * 3. grammar module: first slide's `microExampleDe`, then `germanSubtitle`
     * 4. cold-start fallback: `beat.title`, then `sessionObjectiveDe`.
     * A beat whose type-specific payload is not loaded yet (cold start)
     * falls through to the always-available title / objective.
     */
    fun coverHeroSentence(beat: DailySessionBeat, module: VisualLessonModule?): String {
        // 5 Dec 2026 (round 2 audit D3): the beat's own passage or mission comes first. A
        // pillar-matched module slide used to win and printed a grammar sentence over a
        // Tagesschau objective. The module sentence now only fronts beats without their own text.
        beat.readingPassage?.text?.let { firstSentenceOf(it) }?.let { return it }
        beat.authenticListeningMission?.listeningMissionDe?.takeIf { it.isNotBlank() }?.let { return it }
        val firstSlide = module?.slides?.firstOrNull()
        coverPreviewCheckpoint(beat, module)?.let { return it }
        firstSlide?.microExampleDe?.takeIf { it.isNotBlank() }?.let { return it }
        module?.germanSubtitle?.takeIf { it.isNotBlank() }?.let { return it }
        beat.title.takeIf { it.isNotBlank() }?.let { return SessionStepTitles.display(beat.beatType, it) }
        return visibleBeatObjective(beat) ?: ""
    }

    /**
     * First sentence of a passage text: up to and including the first
     * sentence terminator (`.`, `!`, `?`) that ends a word boundary.
     * A terminator that belongs to an abbreviation ("z.", "Dr.") does not
     * end the sentence. Returns null when the text has no sentence
     * terminator, so the caller falls through to the next hero candidate
     * instead of showing a truncated fragment.
     */
    private fun firstSentenceOf(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return null
        var searchFrom = 0
        while (searchFrom < trimmed.length) {
            val terminator = trimmed.indexOfAny(charArrayOf('.', '!', '?'), searchFrom)
            if (terminator == -1) return null
            val after = trimmed.getOrNull(terminator + 1)
            val endsSentence = after == null || after.isWhitespace()
            if (endsSentence && !isAbbreviationToken(trimmed, terminator)) {
                return trimmed.substring(0, terminator + 1).trim()
            }
            searchFrom = terminator + 1
        }
        return null
    }

    /**
     * Whether the terminator at [terminator] belongs to an abbreviation
     * ("z.", "Dr.", "Nr.") rather than ending a sentence: the token ending
     * there is a single letter or a known German abbreviation.
     */
    private fun isAbbreviationToken(text: String, terminator: Int): Boolean {
        var start = terminator - 1
        while (start >= 0 && text[start].isLetter()) start--
        if (start == terminator - 1) return false // Follows a non-letter (e.g. a year) — a real end.
        val token = text.substring(start + 1, terminator).lowercase()
        return token.length <= 1 || token in GERMAN_ABBREVIATIONS
    }

    /** German abbreviations whose period never ends a sentence. */
    private val GERMAN_ABBREVIATIONS = setOf(
        "b", "bzw", "ca", "d", "dr", "etc", "evtl", "fr", "h", "hr",
        "mio", "mrd", "nr", "prof", "s", "st", "u", "usw", "vgl", "z"
    )
}
