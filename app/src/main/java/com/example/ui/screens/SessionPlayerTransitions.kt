package com.example.ui.screens

import com.example.domain.engine.PilotSessionRetention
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
}
